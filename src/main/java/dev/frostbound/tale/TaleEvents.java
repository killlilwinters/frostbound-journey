package dev.frostbound.tale;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModFluids;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the fairy-tale biomes do to those who walk through them: bells that notice, pollen that sticks, charms that work, and water that is bottled hot. */
public final class TaleEvents {
    private static final TagKey<EntityType<?>> ICE_MOBS = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("ice_mobs"));
    private static final int BELL_RANGE = 6, BLOSSOM_RANGE = 12;

    private TaleEvents() {}

    public static void install(IEventBus bus) {
        bus.addListener(TaleEvents::onPlayerTick);
        bus.addListener(TaleEvents::onEntityTick);
        bus.addListener(TaleEvents::onBottle);
        bus.addListener(TaleEvents::onWakeUp);
        bus.addListener(TaleEvents::onSpawnCheck);
        bus.addListener(TaleEvents::onSheep);
        bus.addListener(TaleEvents::onLearning);
        bus.addListener(TaleEvents::onSpyglass);
        bus.addListener(TaleEvents::onBlow);
        CrystalCutting.install(bus);
        Reliquary.install(bus);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        grip(event.getEntity());
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        ServerLevel level = player.level();
        int time = player.tickCount + player.getId() * 7;
        Vec3 before = new Vec3(player.xOld, player.yOld, player.zOld);
        boolean moving = player.position().distanceToSqr(before) > 0.002;
        if (time % 8 == 0 && moving) {
            stirBells(level, player.blockPosition(), level.getRandom());
            if (beneathBlossom(level, player.blockPosition())) player.addEffect(new MobEffectInstance(ModEffects.STARLIGHT_STEP, 20 * 20, 0, true, false, true));
        }
        if (time % 5 == 0 && moving && player.onGround() && player.hasEffect(ModEffects.STARLIGHT_STEP)) {
            level.sendParticles(ModParticles.AURORA_GLINT.get(), player.getX(), player.getY() + 0.12, player.getZ(), 3, 0.18, 0.04, 0.18, 0);
        }
        MidnightBell.tick(level, player);
        if (time % 90 == 45 && level.getRandom().nextInt(3) > 0) MournerBlock.stir(level, player);
        if (time % 40 == 0) {
            if (beforeOpenBook(level, player.blockPosition())) {
                player.addEffect(new MobEffectInstance(ModEffects.FOCUSED_MIND, 20 * 180, 0, true, false, true));
                WarmthManager.add(player, 1.6F);
            }
            if (player.hasEffect(ModEffects.FROST_SIGHT)) {
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(28), m -> m.typeHolder().is(ICE_MOBS))) {
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false, false));
                }
            }
            if (time % 80 == 0 && WarmthManager.get(player) > 60 && player.getHealth() < player.getMaxHealth() && TaleItems.carries(player, TaleItems.CHARM_OF_THE_BLOOM)) {
                player.heal(1.0F);
            }
            if (player.isUnderWater() && TaleItems.carries(player, TaleItems.ABYSSAL_FROST_CHARM)) {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 13, 0, true, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 13, 0, true, false, false));
            }
            if (level.getMaxLocalRawBrightness(player.blockPosition()) < 5 && TaleItems.carries(player, TaleItems.CHARM_OF_SNOWLIGHT)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 13, 0, true, false, false));
            }
        }
    }

    /** With mint in the legs nobody slides: ice holds the boots like any other ground. Reckoned on both sides, for a player's steps are the client's. */
    private static void grip(Player player) {
        AttributeInstance friction = player.getAttribute(Attributes.FRICTION_MODIFIER);
        if (friction == null) return;
        double needed = 0;
        if (player.onGround() && (player.hasEffect(ModEffects.CRISP_AIR) || TaleItems.carries(player, TaleItems.ABYSSAL_FROST_CHARM))) {
            BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
            float slip = player.level().getBlockState(below).getFriction(player.level(), below, player);
            if (slip > 0.61F && slip < 1.0F) needed = 0.4 / (1 - slip) - 1;
        }
        AttributeModifier now = friction.getModifier(GRIP);
        if (now == null ? needed == 0 : Math.abs(now.amount() - needed) < 1.0E-3) return;
        friction.removeModifier(GRIP);
        if (needed != 0) friction.addTransientModifier(new AttributeModifier(GRIP, needed, AttributeModifier.Operation.ADD_VALUE));
    }

    private static final Identifier GRIP = Frostbound.id("effect.crisp_air.grip");

    /** An open book on a lectern and a burning candle beside it. */
    private static boolean beforeOpenBook(ServerLevel level, BlockPos at) {
        boolean book = false, light = false;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 2, 4))) {
            BlockState state = level.getBlockState(p);
            if (state.is(Blocks.LECTERN)) book |= state.getValue(LecternBlock.HAS_BOOK);
            else if (state.is(BlockTags.CANDLES)) light |= state.getValue(CandleBlock.LIT);
            else if (state.is(CandleBlocks.EVERBURNING_HEARTH_CANDLE.get()) || state.is(CandleBlocks.TAPER_CANDLE_SAPLING.get())) light = true;
            if (book && light) return true;
        }
        return false;
    }

    /** A clear head keeps more of what it learns. */
    private static void onLearning(PlayerXpEvent.PickupXp event) {
        if (!event.getEntity().hasEffect(ModEffects.FOCUSED_MIND) || !(event.getEntity().level() instanceof ServerLevel level)) return;
        float more = event.getOrb().getValue() * 0.15F;
        int whole = (int) more + (level.getRandom().nextFloat() < more % 1 ? 1 : 0);
        if (whole > 0) event.getEntity().giveExperiencePoints(whole);
    }

    /** Bells and crystals near a passer-by stir now and then, each on its own. */
    private static void stirBells(ServerLevel level, BlockPos at, RandomSource random) {
        int rung = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-BELL_RANGE, 0, -BELL_RANGE), at.offset(BELL_RANGE, BELL_RANGE + 2, BELL_RANGE))) {
            if (!mayHold(level, p, s -> s.getBlock() instanceof SleighBellBlock || s.getBlock() instanceof NoteChimeBlock || s.getBlock() instanceof PotionChimeBlock)) continue;
            BlockState state = level.getBlockState(p);
            if (state.is(TaleBlocks.BRASS_SLEIGH_BELL.get()) && random.nextInt(4) == 0 && SleighBellBlock.ring(level, p.immutable(), state, 0.45F) && ++rung == 2) return;
            if (state.getBlock() instanceof NoteChimeBlock chime && random.nextInt(9) == 0) {
                chime.ring(level, p.immutable(), 0.5F);
                if (++rung == 2) return;
            }
            if (state.getBlock() instanceof PotionChimeBlock && random.nextInt(9) == 0) {
                PotionChimeBlock.clink(level, p.immutable(), 0.45F);
                if (++rung == 2) return;
            }
        }
    }

    private static boolean beneathBlossom(ServerLevel level, BlockPos at) {
        for (int up = 2; up <= BLOSSOM_RANGE; up++) {
            BlockState state = level.getBlockState(at.above(up));
            if (state.getBlock() instanceof BlossomBlock) return true;
            if (!state.isAir()) return false;
        }
        return false;
    }

    /** False when the whole section of the world has none of this block, which spares looking at each of its cells. */
    static boolean mayHold(ServerLevel level, BlockPos p, Predicate<BlockState> block) {
        if (!level.isInsideBuildHeight(p.getY())) return false;
        var chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(p.getX()), SectionPos.blockToSectionCoord(p.getZ()));
        if (chunk == null) return false;
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(p.getY()));
        return !section.hasOnlyAir() && section.maybeHas(block);
    }

    /** The alarm: whatever is hostile and passes beneath a bell sets it ringing, loud enough to be heard indoors. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Enemy) || event.getEntity().tickCount % 10 != 0 || !(event.getEntity().level() instanceof ServerLevel level)) return;
        BlockPos at = event.getEntity().blockPosition();
        for (int up = 1; up <= 5; up++) {
            BlockPos p = at.above(up);
            BlockState state = level.getBlockState(p);
            if (state.is(TaleBlocks.BRASS_SLEIGH_BELL.get())) {
                SleighBellBlock.ring(level, p, state, 2.2F);
                return;
            }
        }
    }

    /** Who slept under a quilt gets up warm and stays so for a while. */
    private static void onWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.wakeImmediately()) return;
        if (!player.getSleepingPos().map(p -> player.level().getBlockState(p).is(WoolBlocks.COZY_QUILTED_BED.get())).orElse(false)) return;
        WarmthManager.set(player, WarmthManager.MAX);
        player.addEffect(new MobEffectInstance(ModEffects.WELL_RESTED_WARMTH, 20 * 60 * 8, 0, true, false, true));
    }

    /** Whoever stands on a star chart by night with a spyglass has the telescope beside it line up the stars. */
    private static void onSpyglass(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.SPYGLASS) || !(event.getLevel() instanceof ServerLevel level) || !level.getBlockState(event.getEntity().getOnPos()).is(MOSAIC) || level.isBrightOutside()) return;
        BlockPos at = event.getEntity().blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-14, -4, -14), at.offset(14, 8, 14))) {
            if (level.getBlockEntity(p) instanceof TelescopeBlock.Sky sky) {
                if (sky.until() < level.getGameTime()) TelescopeBlock.consult(level, p.immutable(), event.getEntity());
                return;
            }
        }
    }

    private static final TagKey<Block> MOSAIC = TagKey.create(Registries.BLOCK, Frostbound.id("star_mosaic"));

    /** The relic of the crypt takes the edge off whatever ice deals out. */
    private static void onBlow(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof LivingEntity foe && foe.typeHolder().is(ICE_MOBS) && TaleItems.carries(player, TaleItems.GILDED_RELIC)) {
            event.setAmount(event.getAmount() * 0.85F);
        }
    }

    /** Nothing made of ice comes up beneath a burning waxwood, and nothing hostile at all beside a candle shrine. */
    private static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getEntity() instanceof Enemy && event.getSpawnType() == EntitySpawnReason.NATURAL && HallowedGround.at(event.getLevel().getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            return;
        }
        if (event.getEntity().typeHolder().is(ICE_MOBS) && event.getSpawnType() == EntitySpawnReason.NATURAL
                && WaxwoodShelter.at(event.getLevel().getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /** The flocks of the downs wear the colours of the quilts they graze on. */
    private static void onSheep(FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof Sheep sheep) || event.isCanceled()) return;
        EntitySpawnReason reason = event.getSpawnType();
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION || !event.getLevel().getBiome(sheep.blockPosition()).is(FrostboundBiomes.PATCHWORK_DOWNS)) return;
        event.setCanceled(true);                                    // the game's own choice of a colour would come after ours
        event.setSpawnData(sheep.finalizeSpawn(event.getLevel(), event.getDifficulty(), reason, event.getSpawnData()));
        sheep.setColor(FLOCK[sheep.getRandom().nextInt(FLOCK.length)]);
    }

    private static final DyeColor[] FLOCK = {DyeColor.WHITE, DyeColor.WHITE, DyeColor.RED, DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE, DyeColor.YELLOW, DyeColor.CYAN};

    /** A glass bottle dipped into a thermal spring, or into one of the green pools of the bog, whose water needs no nether wart any more. */
    private static void onBottle(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (!stack.is(Items.GLASS_BOTTLE)) return;
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = event.getLevel().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(player.blockInteractionRange())),
            ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        FluidState fluid = event.getLevel().getFluidState(hit.getBlockPos());
        boolean cauldron = fluid.is(ModFluids.CAULDRON_SPRING_WATER.get());
        if (!cauldron && !fluid.is(ModFluids.THERMAL_SPRING_WATER.get())) return;
        BottleItem.playGlassBottleFillSound(event.getLevel(), player);
        if (!event.getLevel().isClientSide()) {
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player,
                    cauldron ? PotionContents.createItemStack(Items.POTION, Potions.AWKWARD) : new ItemStack(TaleItems.BOTTLED_SPRING_STEAM.get())));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}

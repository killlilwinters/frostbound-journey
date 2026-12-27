package dev.frostbound.survival;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.keeper.Hush;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.registry.ModDataMaps;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModFluids;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.registry.ModTags;
import dev.frostbound.skill.ColdSkills;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.TrailSkills;
import dev.frostbound.skill.WinterSkill;
import dev.frostbound.tale.HallowedGround;
import dev.frostbound.tale.WaxwoodShelter;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.tale.world.Minster;
import dev.frostbound.works.WorksKeeper;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Warmth and frostbite (spec section 7). Every player carries a warmth value from 0 to 100 that the cold drains and
 * hearths, cocoa, comfort food and shelter restore. Clothing insulates (the {@code frostbound:insulation} data map).
 * Below 30 the vanilla powder-snow frost creeps over the screen; below 15 the hearts freeze; at 0 frostbite bites.
 *
 * <p>What a player has learned ({@link WinterSkill}) takes a part of the cold off. Rates are per second. Unprotected under a cursed night blizzard you hit 0 in about a minute and a half; a full
 * fur-lined outfit stretches that to five or six minutes; indoors next to a fire you warm back up.
 */
public final class WarmthManager {
    public static final float MAX = 100.0F;
    public static final float CHILLY = 50.0F;
    public static final float COLD = 30.0F;
    public static final float FREEZING = 15.0F;
    /** Insulation points that count as a complete winter outfit. */
    public static final float FULL_OUTFIT = 20.0F;

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private WarmthManager() {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener(WarmthManager::onPlayerTick);
        gameBus.addListener(WarmthManager::onFinishUsing);
    }

    // ---------------------------------------------------------------------------------------------------------- API
    public static float get(Player player) {
        return player.getData(ModAttachments.WARMTH);
    }

    public static void set(Player player, float warmth) {
        float clamped = Math.clamp(warmth, 0.0F, MAX);
        if (Math.abs(clamped - get(player)) >= 0.01F) {
            player.setData(ModAttachments.WARMTH, clamped);
        }
    }

    public static void add(Player player, float amount) {
        set(player, get(player) + amount);
    }

    // ------------------------------------------------------------------------------------------------------ ticking
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean immuneMode = player.isCreative() || player.isSpectator() || !FrostboundConfig.SERVER.warmthEnabled.get();
        if (immuneMode) {
            if (player.tickCount % 20 == 0 && get(player) < MAX) set(player, MAX);
            return;
        }

        float warmth = get(player);
        applyFrostVisual(player, warmth);
        if (player.tickCount % 20 != 0) return;

        warmth = Math.clamp(warmth + perSecondDelta(player), 0.0F, MAX);
        set(player, warmth);

        if (warmth <= 0.0F) {
            boolean fierce = BlizzardManager.isFierce(player.level().getServer()) && Exposure.isOutdoors(player.level(), player);
            if (player.tickCount % (fierce ? 30 : 40) < 20) {
                ServerLevel level = player.level();
                player.hurtServer(level, level.damageSources().freeze(), 1.0F);
                level.playSound(null, player.blockPosition(), ModSounds.FROSTBITE.get(), SoundSource.PLAYERS, 0.7F,
                    0.9F + level.getRandom().nextFloat() * 0.2F);
            }
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 0, true, false, true));
        }
    }

    /**
     * Borrow the vanilla powder-snow frost overlay. It stays one tick short of "fully frozen" so vanilla never deals
     * its own freeze damage; frostbite damage is ours.
     */
    private static void applyFrostVisual(ServerPlayer player, float warmth) {
        if (warmth >= COLD || player.isInPowderSnow) return;
        int required = player.getTicksRequiredToFreeze();
        int target = Math.round((1.0F - warmth / COLD) * (required - 1));
        // Vanilla thaws 2 ticks per tick outside powder snow; top it back up after that.
        player.setTicksFrozen(Math.min(required - 1, Math.max(player.getTicksFrozen(), target)));
    }

    /** Public for the tests of the skills. */
    public static float perSecondDelta(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        float exposure = Exposure.of(level, player);
        FrostboundWorldData data = FrostboundWorldData.get(level.getServer());

        boolean sheltered = exposure > 0.0F && (WaxwoodShelter.at(level, pos) || HallowedGround.at(level, pos));
        float cold = ambientCold(level, pos, exposure);
        if (level.dimension() == Level.OVERWORLD && data.blizzardActive() && !sheltered) {
            cold += exposure * (data.isSantaRescued() ? 0.2F : 0.9F) * (level.getBiome(pos).is(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE) ? 0.3F : 1);      // the glade holds the storm off
        }
        if (player.isInWater() && !dev.frostbound.isle.IsleModule.wearsTricorn(player) && !Skills.has(player, WinterSkill.ICE_BATHER)) cold += 1.0F;
        cold = Math.max(0.0F, cold) * FrostboundConfig.SERVER.warmthDrainMultiplier.get().floatValue();

        float loss = cold * (1.0F - insulation(player));
        if (WinterGear.carriesWinterCharm(player)) loss *= WinterGear.CHARM_LOSS_FACTOR;
        if (player.hasEffect(ModEffects.SANTAS_BLESSING)) loss *= 0.5F;
        if (player.hasEffect(ModEffects.WELL_RESTED_WARMTH)) loss *= 0.4F;
        loss *= 1.0F - 0.03F * Math.min(16, frostWard(player));
        loss *= (1.0F - Skills.share(player, WinterSkill.THICK_SKIN)) * ColdSkills.huddled(player);
        if (TrailSkills.saddled(player)) loss *= 1.0F - WinterSkill.WARM_SADDLE.worth / 100.0F;
        float heat = heat(level, player, exposure);
        if (ColdSkills.ember(player, heat >= FIRE) || ColdSkills.hidden(player)) loss = 0.0F;
        heat += ColdSkills.stove(player);
        heat *= 1.0F + Skills.share(player, WinterSkill.WARM_BLOOD);
        if (sheltered) heat += 0.5F;
        if (ambientCold(level, pos, 1.0F) < 0.0F) heat += 0.6F; // warm climates thaw you

        if (player.hasEffect(ModEffects.COZY_REGENERATION)) {
            loss = 0.0F;
            heat += 0.5F;
        }
        if (player.hasEffect(ModEffects.FROST_RESISTANCE) || player.hasEffect(ModEffects.STEAMING_VIGOR)) {
            // Like Fire Resistance for lava: the cold is simply ignored, and a frozen drinker slowly thaws.
            loss = 0.0F;
            heat = Math.max(heat, 0.5F);
        }
        return heat - loss;
    }

    /** Base warmth loss per second from climate, before wind, water and clothing. Negative means a warm climate. */
    static float ambientCold(ServerLevel level, BlockPos pos, float exposure) {
        if (level.dimension() == Level.NETHER) return FrostboundConfig.SERVER.netherCold.get().floatValue();
        Biome biome = level.getBiome(pos).value();
        float t = biome.getBaseTemperature();
        if (t >= 0.9F) return -1.0F;
        if (t >= 0.5F) return 0.0F;
        float cold = Math.clamp((0.5F - t) * 0.35F, 0.05F, 0.45F);
        if (level.getBiome(pos).is(ModTags.Biomes.EXTREME_COLD)) cold += 0.08F;
        if (level.dimensionType().hasSkyLight()) {
            long tod = Math.floorMod(level.getOverworldClockTime(), 24_000L);
            if (tod >= BlizzardManager.DUSK && tod < BlizzardManager.DAWN) cold *= 1.5F;
        }
        if (pos.getY() > 140) cold += (pos.getY() - 140) / 100.0F * 0.2F;
        // Out of the wind the cold bites far less.
        cold *= 0.35F + 0.65F * exposure;
        return cold + Hush.BITE * (float) Minster.chill(level, pos) * (0.6F + 0.4F * exposure) + WorksKeeper.chill(level, pos);
    }

    /** The levels of Frost-Ward on everything the player wears. */
    private static int frostWard(ServerPlayer player) {
        var ward = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(FROST_WARD).orElse(null);
        if (ward == null) return 0;
        int levels = 0;
        for (EquipmentSlot slot : ARMOR) levels += player.getItemBySlot(slot).getEnchantmentLevel(ward);
        return levels;
    }

    private static final ResourceKey<Enchantment> FROST_WARD = ResourceKey.create(Registries.ENCHANTMENT, Frostbound.id("frost_ward"));

    /** 0 = no protection, 0.9 = a complete winter outfit, 1 = the full Aurora-Infused set (blizzard-proof). */
    public static float insulation(Player player) {
        if (WinterGear.wearsFullAuroraSet(player)) return 1.0F;
        float points = 0.0F;
        for (EquipmentSlot slot : ARMOR) {
            points += insulationOf(player.getItemBySlot(slot));
        }
        return 0.9F * Math.min(points, FULL_OUTFIT) / FULL_OUTFIT;
    }

    public static float insulationOf(ItemStack stack) {
        if (stack.isEmpty()) return 0.0F;
        Float value = stack.typeHolder().getData(ModDataMaps.INSULATION);
        return value == null ? 0.0F : value;
    }

    /** So much heat is that of a fire one stands at. */
    private static final float FIRE = 1.0F;

    public static boolean atFire(ServerPlayer player) { return heat(player.level(), player, Exposure.of(player.level(), player)) >= FIRE; }

    /** Heat per second from hearths, mild lights, cocoa springs and enclosed heated rooms. */
    static float heat(ServerLevel level, Player player, float exposure) {
        BlockPos center = player.blockPosition();
        float heat = 0.0F, embers = 0.0F;
        boolean hearthNearby = false, tapestry = false;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int radius = exposure < 0.25F ? 6 : 4;
        boolean dying = level.dimension() == Level.NETHER;   // the Frost King took the heat out of the Nether's lava
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 3; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) continue;
                    if (state.is(WoolBlocks.QUILTED_TAPESTRY.get())) tapestry = true;
                    boolean hearth = state.is(ModTags.Blocks.WARMTH_SOURCES);
                    boolean mild = !hearth && state.is(ModTags.Blocks.MILD_WARMTH_SOURCES);
                    if (!hearth && !mild) continue;
                    if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) continue;
                    float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dying && (state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK))) {
                        embers = Math.max(embers, 0.6F * (1.0F - dist / 6.0F));   // a whole sea warms no more than one pool
                    } else if (hearth) {
                        hearthNearby = true;
                        heat += 2.5F * Math.max(0.0F, 1.0F - dist / 5.5F);
                    } else {
                        heat += 0.4F * Math.max(0.0F, 1.0F - dist / 4.0F);
                    }
                }
            }
        }
        heat = Math.min(heat + embers, 4.0F);
        if (hearthNearby && exposure < 0.25F) {
            heat += 1.0F; // an enclosed, heated room
            if (tapestry) heat *= 2.0F; // and no draught comes through its walls
        }
        if (level.getFluidState(center).is(ModFluids.HOT_COCOA.get())) heat += 5.0F;
        return heat;
    }

    // ------------------------------------------------------------------------------------------------ comfort food
    private static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Float warmth = event.getItem().typeHolder().getData(ModDataMaps.WARMING_FOOD);
        if (warmth == null || warmth == 0.0F) return;
        add(player, warmth > 0.0F ? warmth * (1.0F + Skills.share(player, WinterSkill.WARM_BLOOD)) : warmth);
        if (warmth > 0.0F) player.removeEffect(ModEffects.FLASH_FREEZE); // a hot mug thaws you at once
    }
}

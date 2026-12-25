package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Lucky Gift event engine (spec §5.8): every unwrapping rolls good / goofy / hostile with the config weights
 * scaled by the gift's tier, then picks one curated event of that kind.
 */
public final class LuckyGifts {
    public enum Kind { GOOD, GOOFY, HOSTILE }

    @FunctionalInterface
    private interface Action {
        Component run(ServerLevel level, BlockPos pos, Player player, GiftTier tier, RandomSource random);
    }

    private record GiftEvent(String id, Kind kind, int weight, Set<GiftTier> tiers, Action action) {}

    private static final Set<GiftTier> ALL = EnumSet.allOf(GiftTier.class);
    private static final List<GiftEvent> EVENTS = new ArrayList<>();

    static {
        // ---- GOOD -----------------------------------------------------------------------------
        add("loot", Kind.GOOD, 50, ALL, LuckyGifts::lootFountain);
        add("gear", Kind.GOOD, 14, ALL, (l, p, pl, t, r) -> {
            popLoot(l, p, pl, t.lootTable("gear"), 1);
            return Component.translatable("gift.frostbound.enchanted");
        });
        add("xp", Kind.GOOD, 12, ALL, (l, p, pl, t, r) -> {
            int total = 25 + r.nextInt(40) + (t == GiftTier.GOLD ? 60 : 0);
            for (int i = 0; i < 6; i++) {
                int delay = i * 3;
                ServerTasks.schedule(delay + 1, () -> ExperienceOrb.award(l, Vec3.atCenterOf(p).add(0, 0.5, 0), total / 6));
            }
            return Component.translatable("gift.frostbound.wisdom");
        });
        add("blessing", Kind.GOOD, 10, ALL, (l, p, pl, t, r) -> {
            int secs = t == GiftTier.GOLD ? 300 : 120;
            pl.addEffect(new MobEffectInstance(MobEffects.LUCK, secs * 20, 0));
            pl.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
            pl.addEffect(new MobEffectInstance(MobEffects.SPEED, secs * 20, 0));
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER, pl.getX(), pl.getY() + 1, pl.getZ(), 30, 0.6, 0.8, 0.6, 0.1);
            return Component.translatable("gift.frostbound.spirit");
        });
        add("igloo", Kind.GOOD, 7, EnumSet.of(GiftTier.RED, GiftTier.GREEN, GiftTier.GOLD), LuckyGifts::igloo);
        add("jackpot", Kind.GOOD, 25, EnumSet.of(GiftTier.GOLD), (l, p, pl, t, r) -> {
            popLoot(l, p, pl, t.lootTable("good"), 3);
            fireworks(l, p, r, 4);
            l.playSound(null, p, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0f, 0.8f);
            return Component.translatable("gift.frostbound.jackpot");
        });

        // ---- GOOFY ----------------------------------------------------------------------------
        add("jingle", Kind.GOOFY, 15, ALL, LuckyGifts::jingle);
        add("sheep", Kind.GOOFY, 14, ALL, (l, p, pl, t, r) -> {
            int n = 4 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                Sheep sheep = EntityTypes.SHEEP.create(l, EntitySpawnReason.EVENT);
                if (sheep == null) continue;
                sheep.setColor(DyeColor.values()[r.nextInt(DyeColor.values().length)]);
                if (i == 0) sheep.setCustomName(Component.literal("jeb_"));
                spawnAround(l, sheep, p, r, 2.5);
            }
            confetti(l, p, r);
            return Component.translatable("gift.frostbound.sheep");
        });
        add("snowball_rain", Kind.GOOFY, 12, ALL, (l, p, pl, t, r) -> {
            for (int i = 0; i < 36; i++) {
                ServerTasks.schedule(1 + i * 2, () -> {
                    Snowball ball = new Snowball(EntityTypes.SNOWBALL, l);
                    ball.snapTo(pl.getX() + (r.nextDouble() - 0.5) * 8, pl.getY() + 10 + r.nextDouble() * 4,
                        pl.getZ() + (r.nextDouble() - 0.5) * 8);
                    ball.setDeltaMovement(0, -0.4, 0);
                    l.addFreshEntity(ball);
                });
            }
            return Component.translatable("gift.frostbound.snowballs");
        });
        add("sleigh_ride", Kind.GOOFY, 10, ALL, (l, p, pl, t, r) -> {
            pl.setDeltaMovement(pl.getDeltaMovement().x, 1.6, pl.getDeltaMovement().z);
            pl.needsSync = true;
            pl.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 10, 0));
            for (int i = 0; i < 6; i++) {
                float pitch = 0.9f + i * 0.1f;
                ServerTasks.schedule(1 + i * 4, () -> l.playSound(null, pl.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(),
                    SoundSource.PLAYERS, 0.8f, pitch));
            }
            return Component.translatable("gift.frostbound.lift");
        });
        add("cookies", Kind.GOOFY, 12, ALL, (l, p, pl, t, r) -> {
            pop(l, p, new ItemStack(Items.COOKIE, 8 + r.nextInt(9)));
            pop(l, p, new ItemStack(Items.MILK_BUCKET));
            return Component.translatable("gift.frostbound.cookies");
        });
        add("nested", Kind.GOOFY, 8, ALL, (l, p, pl, t, r) -> {
            Block next = switch (r.nextInt(4)) {
                case 0 -> ModBlocks.RED_GIFT_BLOCK.get();
                case 1 -> ModBlocks.GREEN_GIFT_BLOCK.get();
                case 2 -> ModBlocks.BLUE_GIFT_BLOCK.get();
                default -> ModBlocks.GOLD_GIFT_BLOCK.get();
            };
            ServerTasks.schedule(2, () -> {
                if (l.getBlockState(p).isAir()) l.setBlockAndUpdate(p, next.defaultBlockState());
            });
            return Component.translatable("gift.frostbound.nested");
        });
        add("coal", Kind.GOOFY, 7, ALL, (l, p, pl, t, r) -> {
            pop(l, p, new ItemStack(Items.COAL, 3));
            l.playSound(null, p, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.0f, 1.0f);
            return Component.translatable("gift.frostbound.coal");
        });
        add("party_chickens", Kind.GOOFY, 8, ALL, (l, p, pl, t, r) -> {
            for (int i = 0; i < 5; i++) {
                Mob chicken = EntityTypes.CHICKEN.create(l, EntitySpawnReason.EVENT);
                if (chicken == null) continue;
                chicken.setCustomName(Component.translatable("gift.frostbound.party_chicken"));
                spawnAround(l, chicken, p, r, 2.0);
            }
            fireworks(l, p, r, 2);
            return Component.translatable("gift.frostbound.party_chickens");
        });
        add("blink", Kind.GOOFY, 12, EnumSet.of(GiftTier.BLUE), (l, p, pl, t, r) -> {
            for (int attempt = 0; attempt < 16; attempt++) {
                double x = pl.getX() + (r.nextDouble() - 0.5) * 24;
                double z = pl.getZ() + (r.nextDouble() - 0.5) * 24;
                double y = Math.min(pl.getY() + 8, l.getMaxY() - 1);
                if (pl.randomTeleport(x, y, z, true, state -> false)) break;
            }
            return Component.translatable("gift.frostbound.teleport");
        });

        // ---- HOSTILE --------------------------------------------------------------------------
        add("ambush", Kind.HOSTILE, 40, ALL, (l, p, pl, t, r) -> {
            int n = 3 + r.nextInt(2) + (t == GiftTier.BLUE ? 2 : 0);
            for (int i = 0; i < n; i++) {
                Entity mob = ModEntities.SNOWBALL_GOBLIN.get().create(l, EntitySpawnReason.EVENT);
                if (mob != null) spawnAround(l, mob, p, r, 3.5);
            }
            l.playSound(null, p, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 0.8f, 1.6f);
            return Component.translatable("gift.frostbound.goblins");
        });
        add("mini_blizzard", Kind.HOSTILE, 30, ALL, (l, p, pl, t, r) -> {
            pl.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 10, 1));
            pl.setTicksFrozen(Math.max(pl.getTicksFrozen(), 240));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 2 || r.nextInt(3) == 0) continue;
                    BlockPos at = pl.blockPosition().offset(dx, 0, dz);
                    if (l.getBlockState(at).isAir() && l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP)) {
                        l.setBlockAndUpdate(at, Blocks.POWDER_SNOW.defaultBlockState());
                    }
                }
            }
            for (int i = 0; i < 8; i++) {
                ServerTasks.schedule(1 + i * 5, () -> l.sendParticles(ParticleTypes.SNOWFLAKE, pl.getX(), pl.getY() + 1.5,
                    pl.getZ(), 80, 2.5, 1.5, 2.5, 0.15));
            }
            place(l, p, SoundEvents.POWDER_SNOW, 1.0f, 0.6f);
            return Component.translatable("gift.frostbound.blizzard");
        });
        add("mimic", Kind.HOSTILE, 15, ALL, (l, p, pl, t, r) -> {
            EntityType<?> mimicType = BuiltInRegistries.ENTITY_TYPE.getOptional(Frostbound.id("gift_mimic")).orElse(null);
            if (mimicType != null) {
                Entity mimic = mimicType.create(l, EntitySpawnReason.EVENT);
                if (mimic != null) spawnAround(l, mimic, p, r, 0.0);
            } else {
                for (int i = 0; i < 4; i++) {
                    Mob gremlin = EntityTypes.SILVERFISH.create(l, EntitySpawnReason.EVENT);
                    if (gremlin == null) continue;
                    gremlin.setCustomName(Component.translatable("gift.frostbound.gremlin"));
                    spawnAround(l, gremlin, p, r, 1.0);
                }
            }
            return Component.translatable("gift.frostbound.mimic");
        });
        add("ice_trap", Kind.HOSTILE, 15, ALL, (l, p, pl, t, r) -> {
            BlockPos base = pl.blockPosition();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean shell = dx != 0 || dz != 0 || dy == -1 || dy == 2;
                        if (!shell) continue;
                        BlockPos at = base.offset(dx, dy, dz);
                        if (l.getBlockState(at).canBeReplaced()) l.setBlockAndUpdate(at, Blocks.PACKED_ICE.defaultBlockState());
                    }
                }
            }
            place(l, base, SoundEvents.GLASS, 1.0f, 0.5f);
            return Component.translatable("gift.frostbound.frozen");
        });
    }

    private LuckyGifts() {}

    private static void add(String id, Kind kind, int weight, Set<GiftTier> tiers, Action action) {
        EVENTS.add(new GiftEvent(id, kind, weight, tiers, action));
    }

    /** Unwrap a gift at {@code pos}. Called on the server after the block is broken. */
    public static void open(ServerLevel level, BlockPos pos, Player player, GiftTier tier) {
        open(level, pos, player, tier, false);
    }

    /** @param blessed it grew on a living ribbon: there is nothing bad in it, and twice as much of the good */
    public static void open(ServerLevel level, BlockPos pos, Player player, GiftTier tier, boolean blessed) {
        RandomSource random = level.getRandom();
        unwrapEffects(level, pos, tier, random);
        Kind kind = blessed ? Kind.GOOD : rollKind(player, tier, random);
        if (blessed) popLoot(level, pos, player, tier.lootTable("good"), 1);
        GiftEvent event = pick(kind, tier, random);
        if (event == null) return;
        Component text = event.action().run(level, pos, player, tier, random);
        player.sendOverlayMessage(Component.translatable("gift.frostbound.tier." + tier.id).withStyle(tier.colour).append(text));
        Frostbound.LOGGER.debug("Lucky gift {} -> {} ({})", tier, event.id(), kind);
    }

    /** Whoever has been good this year finds fewer nasty surprises. */
    public static Kind rollKind(Player player, GiftTier tier, RandomSource random) {
        Kind kind = rollKind(tier, random);
        return kind == Kind.HOSTILE && random.nextFloat() < Skills.share(player, WinterSkill.BEEN_GOOD) ? Kind.GOOD : kind;
    }

    public static Kind rollKind(GiftTier tier, RandomSource random) {
        FrostboundConfig.Server c = FrostboundConfig.SERVER;
        double good = c.giftGoodWeight.get() * tier.goodScale;
        double goofy = c.giftGoofyWeight.get() * tier.goofyScale;
        double hostile = c.giftHostileWeight.get() * tier.hostileScale;
        double roll = random.nextDouble() * (good + goofy + hostile);
        if (roll < good) return Kind.GOOD;
        if (roll < good + goofy) return Kind.GOOFY;
        return Kind.HOSTILE;
    }

    private static GiftEvent pick(Kind kind, GiftTier tier, RandomSource random) {
        int total = 0;
        for (GiftEvent e : EVENTS) if (e.kind() == kind && e.tiers().contains(tier)) total += e.weight();
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (GiftEvent e : EVENTS) {
            if (e.kind() != kind || !e.tiers().contains(tier)) continue;
            roll -= e.weight();
            if (roll < 0) return e;
        }
        return null;
    }

    // ---- event helpers --------------------------------------------------------------------------

    private static void unwrapEffects(ServerLevel level, BlockPos pos, GiftTier tier, RandomSource random) {
        Vec3 c = Vec3.atCenterOf(pos);
        level.sendParticles(new DustParticleOptions(tier.rgb, 1.2F), c.x, c.y, c.z, 40, 0.4, 0.4, 0.4, 0.05);
        level.sendParticles(new DustParticleOptions(0xFFFFFF, 1.0F), c.x, c.y, c.z, 20, 0.4, 0.4, 0.4, 0.05);
        level.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 0.3, c.z, 12, 0.2, 0.2, 0.2, 0.12);
        SoundEvents.WOOL.breakSound().ifPresent(h -> level.playSound(null, pos, h.value(), SoundSource.BLOCKS, 1.0f, 1.3f));
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.2f + random.nextFloat() * 0.4f);
    }

    private static Component lootFountain(ServerLevel level, BlockPos pos, Player player, GiftTier tier, RandomSource random) {
        popLoot(level, pos, player, tier.lootTable("good"), tier == GiftTier.GREEN ? 2 : 1);
        return Component.translatable("gift.frostbound.loot." + tier.id);
    }

    private static void popLoot(ServerLevel level, BlockPos pos, Player player, net.minecraft.resources.ResourceKey<LootTable> key, int rolls) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.THIS_ENTITY, player)
            .withLuck(player.getLuck())
            .create(LootContextParamSets.CHEST);
        for (int i = 0; i < rolls; i++) {
            table.getRandomItems(params).forEach(stack -> pop(level, pos, stack));
        }
    }

    private static void pop(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        RandomSource r = level.getRandom();
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack);
        item.setDeltaMovement((r.nextDouble() - 0.5) * 0.25, 0.3 + r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.25);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private static void place(ServerLevel level, BlockPos pos,
                              net.minecraft.world.level.block.sounds.BlockSoundCollection<java.util.Optional<net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>>> set,
                              float volume, float pitch) {
        set.placeSound().ifPresent(h -> level.playSound(null, pos, h.value(), SoundSource.BLOCKS, volume, pitch));
    }

    private static void spawnAround(ServerLevel level, Entity entity, BlockPos pos, RandomSource r, double radius) {
        double angle = r.nextDouble() * Math.PI * 2;
        double x = pos.getX() + 0.5 + Math.cos(angle) * radius;
        double z = pos.getZ() + 0.5 + Math.sin(angle) * radius;
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        if (Math.abs(y - pos.getY()) > 4) y = pos.getY();
        entity.snapTo(x, y, z, r.nextFloat() * 360f, 0f);
        level.addFreshEntity(entity);
        level.sendParticles(ParticleTypes.POOF, x, y + 0.5, z, 6, 0.2, 0.3, 0.2, 0.02);
    }

    private static void confetti(ServerLevel level, BlockPos pos, RandomSource r) {
        int[] colours = {0xE0303A, 0x2FA84F, 0x3D7BE0, 0xF2C230, 0xFFFFFF};
        for (int col : colours) {
            level.sendParticles(new DustParticleOptions(col, 1.0F), pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                15, 1.2, 0.8, 1.2, 0.1);
        }
    }

    private static void fireworks(ServerLevel level, BlockPos pos, RandomSource r, int count) {
        int[] colours = {0xE0303A, 0x2FA84F, 0x3D7BE0, 0xF2C230, 0xFFFFFF};
        for (int i = 0; i < count; i++) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            FireworkExplosion boom = new FireworkExplosion(
                FireworkExplosion.Shape.values()[r.nextInt(FireworkExplosion.Shape.values().length)],
                IntList.of(colours[r.nextInt(colours.length)], colours[r.nextInt(colours.length)]),
                IntList.of(0xFFFFFF), r.nextBoolean(), true);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(boom)));
            int delay = 1 + i * 6;
            ServerTasks.schedule(delay, () -> level.addFreshEntity(new FireworkRocketEntity(level,
                pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 3, pos.getY() + 1, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 3, rocket)));
        }
    }

    /** "Jingle Bells" opening phrase on note-block bells, with drifting notes and confetti. */
    private static Component jingle(ServerLevel level, BlockPos pos, Player player, GiftTier tier, RandomSource random) {
        // Semitones relative to F#3 (note-block pitch 0.5 .. 2.0). E E E | E E E | E G C D E
        int[] notes = {10, 10, 10, 10, 10, 10, 10, 13, 6, 8, 10};
        int[] beats = {0, 4, 8, 16, 20, 24, 32, 36, 40, 46, 52};
        for (int i = 0; i < notes.length; i++) {
            float pitch = (float) Math.pow(2.0, (notes[i] - 12) / 12.0);
            int n = notes[i];
            ServerTasks.schedule(1 + beats[i], () -> {
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 1.2f, pitch);
                level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, n / 24.0, 0, 0, 1);
            });
        }
        confetti(level, pos, random);
        return Component.translatable("gift.frostbound.jingle");
    }

    /** A cosy snow igloo pops up around the gift spot, with a stocked chest and a warm campfire. */
    private static Component igloo(ServerLevel level, BlockPos pos, Player player, GiftTier tier, RandomSource random) {
        BlockPos floor = pos;
        int r = 3;
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = 0; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz);
                    BlockPos at = floor.offset(dx, dy, dz);
                    if (d <= r + 0.5 && d > r - 0.6) {
                        if (level.getBlockState(at).canBeReplaced()) level.setBlockAndUpdate(at, snow);
                    } else if (d <= r - 0.6 && !at.equals(floor)) {
                        if (!level.getBlockState(at).isAir() && level.getBlockState(at).canBeReplaced()) {
                            level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        // Doorway facing the player.
        Direction door = Direction.getApproximateNearest(player.getX() - pos.getX(), 0, player.getZ() - pos.getZ());
        if (door.getAxis().isVertical()) door = Direction.SOUTH;
        for (int i = r - 1; i <= r + 1; i++) {
            level.setBlockAndUpdate(floor.relative(door, i), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(floor.relative(door, i).above(), Blocks.AIR.defaultBlockState());
        }
        BlockPos chestPos = floor.relative(door.getOpposite(), 2);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, door));
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(tier.lootTable("good"), random.nextLong());
        }
        level.setBlockAndUpdate(floor, Blocks.CAMPFIRE.defaultBlockState());
        place(level, pos, SoundEvents.SNOW, 1.0f, 0.8f);
        return Component.translatable("gift.frostbound.igloo");
    }
}

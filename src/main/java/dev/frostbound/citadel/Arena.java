package dev.frostbound.citadel;

import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.golem.NutcrackerGolem;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.realm.CitadelSite;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Great Hall as a battlefield: where the pylons rise, who comes through the side arches, what the blizzard does to
 * the people in it and what is left of the lamps. All places come from {@link SantaCitadel}, measured from {@code centre}.
 */
public final class Arena {
    /** Entity tag of everything the king calls to his side. */
    static final String GUARD = "frostbound.kings_guard";
    private static final double BRAZIER_REACH = 7.0;
    private static final int MOST_CRACKS = 260;

    private final BlockPos centre;
    /** Seconds each fighter has stood in the storm without a fire. */
    private final Map<UUID, Integer> cold = new HashMap<>();
    /** Warm lamps of the hall that the last stand turns cold, found when it begins. */
    private List<BlockPos> lamps;
    private int cracks;

    public Arena(BlockPos centre) {
        this.centre = centre.immutable();
    }

    public BlockPos centre() { return centre; }

    /** The lamps that were warm before the last stand. The king keeps them with him: other lamps of the hall are cold as long as he reigns. */
    List<BlockPos> warmLamps() { return lamps == null ? List.of() : lamps; }

    void warmLamps(List<BlockPos> lamps) { this.lamps = new ArrayList<>(lamps); }

    public BlockPos at(int[] local) { return centre.offset(local[0], local[1], local[2]); }

    public AABB hall() { return AABB.encapsulatingFullBlocks(at(SantaCitadel.HALL_MIN), at(SantaCitadel.HALL_MAX)); }

    /** The real one, with Santa in it. */
    public boolean isCitadel(ServerLevel level) {
        return level.dimension() == dev.frostbound.realm.RealmModule.REALM && centre.equals(CitadelSite.CENTRE);
    }

    boolean holds(Entity entity) { return holds(entity.position()); }

    boolean holds(Vec3 spot) { return hall().inflate(1.5).contains(spot); }

    // --------------------------------------------------------------------------------------------------------- people
    /** Everyone in the hall who can win or die. */
    public List<ServerPlayer> fighters(ServerLevel level) {
        return level.getPlayers(p -> fights(p) && hall().contains(p.position()));
    }

    /** Everyone within {@code range} of the throne who came to fight. */
    List<ServerPlayer> nearby(ServerLevel level, double range) {
        Vec3 king = Vec3.atBottomCenterOf(at(SantaCitadel.KING));
        return level.getPlayers(p -> fights(p) && p.position().closerThan(king, range));
    }

    private static boolean fights(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    // ----------------------------------------------------------------------------------------------------- the guard
    /** Ice Walkers and Ice Archers, or in the last stand Frost Brutes, march in through both side arches. */
    void callGuard(ServerLevel level, LivingEntity target, int headCount, boolean brutes) {
        int standing = level.getEntitiesOfClass(LegionMob.class, hall().inflate(4.0), FrostKing::isGuard).size();
        List<String> wave = new ArrayList<>();
        if (brutes) {
            for (int i = 0; i < 1 + headCount / 3; i++) wave.add("frost_brute");
            for (int i = 0; i < headCount / 2; i++) wave.add("ice_walker");
        } else {
            for (int i = 0; i < 2 + headCount / 2; i++) wave.add("ice_walker");
            for (int i = 0; i < 1 + headCount / 3; i++) wave.add("ice_archer");
        }
        int room = 4 + 2 * headCount - standing;
        for (int i = 0; i < Math.min(room, wave.size()); i++) {
            int side = i % 2;
            BlockPos arch = at(SantaCitadel.ARCHES[side]).offset(side == 0 ? 1 : -1, 0, (i / 2) * 2 - 1);
            FrostSpawns.spawn(level, wave.get(i), arch, side == 0 ? -90.0F : 90.0F, EntitySpawnReason.EVENT, true, e -> {
                e.addTag(GUARD);
                if (e instanceof Mob mob) mob.setTarget(target);
                level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1.0, e.getZ(), 24, 0.4, 0.8, 0.4, 0.04);
            });
        }
        for (int[] arch : SantaCitadel.ARCHES) {
            level.playSound(null, at(arch), dev.frostbound.entity.MobSounds.WAR_HORN.get(), SoundSource.HOSTILE, 1.2F, 0.8F);
        }
    }

    /** A brass fanfare, the doors fly open and Santa's Nutcracker Golems charge down the carpet. */
    void charge(ServerLevel level, FrostKing king, int headCount) {
        BlockPos gate = at(SantaCitadel.CAVALRY);
        level.playSound(null, gate, CitadelSounds.FANFARE.get(), SoundSource.NEUTRAL, 6.0F, 1.0F);
        level.playSound(null, gate, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.CLOUD, gate.getX() + 0.5, gate.getY() + 1.5, gate.getZ() + 0.5, 60, 2.5, 1.5, 0.5, 0.08);
        List<LegionMob> foes = level.getEntitiesOfClass(LegionMob.class, hall().inflate(4.0), m -> m != king && m.isAlive());
        int golems = Math.clamp(1 + headCount, 2, 4);
        for (int i = 0; i < golems; i++) {
            Mob foe = foes.isEmpty() ? king : foes.get(i % foes.size());
            BlockPos spot = gate.offset(i % 2 == 0 ? -2 : 2, 0, -2 * (i / 2));
            FrostSpawns.spawn(level, "nutcracker_golem", spot, 0.0F, EntitySpawnReason.EVENT, true, e -> {
                if (!(e instanceof NutcrackerGolem golem)) return;
                golem.salute();
                golem.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false));
                golem.setTarget(foe);
                // They were sent to fight here, not to look for a village.
                golem.setHomeTo(at(SantaCitadel.KING), 40);
            });
        }
        for (ServerPlayer player : fighters(level)) player.sendOverlayMessage(Component.translatable("frostbound.king.cavalry"));
    }

    // -------------------------------------------------------------------------------------------------- the blizzard
    void raisePylons(ServerLevel level, int headCount) {
        cold.clear();
        for (int[] spot : SantaCitadel.PYLONS) {
            BlockPos pos = at(spot);
            FrostSpawns.spawn(level, "permafrost_pylon", pos, 0.0F, EntitySpawnReason.EVENT, true, e -> {
                if (e instanceof PermafrostPylon pylon) pylon.feed(at(SantaCitadel.KING), headCount);
                level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1.0, e.getZ(), 50, 0.6, 1.0, 0.6, 0.12);
            });
            level.playSound(null, pos, CitadelSounds.NOVA.get(), SoundSource.HOSTILE, 2.0F, 1.3F);
        }
        for (ServerPlayer player : fighters(level)) player.sendOverlayMessage(Component.translatable("frostbound.king.blizzard"));
    }

    List<PermafrostPylon> pylons(ServerLevel level) {
        return level.getEntitiesOfClass(PermafrostPylon.class, hall().inflate(6.0), Entity::isAlive);
    }

    /** One second of the whiteout. Whoever stands by a burning brazier is spared. */
    void freeze(ServerLevel level, FrostKing king, int time) {
        for (ServerPlayer player : fighters(level)) {
            if (nearFire(level, player)) {
                cold.remove(player.getUUID());
                continue;
            }
            int seconds = cold.merge(player.getUUID(), 1, Integer::sum);
            if (player.hasEffect(ModEffects.FROST_RESISTANCE)) continue;
            WarmthManager.add(player, -3.0F);
            ChilledEffect.apply(player, 5, Math.min(3, seconds / 6), king);
            if (seconds > 10 && seconds % 2 == 0) player.hurtServer(level, level.damageSources().freeze(), 1.0F);
        }
    }

    private boolean nearFire(ServerLevel level, Entity entity) {
        for (int[] spot : SantaCitadel.BRAZIERS) if (burns(level, at(spot)) && warms(at(spot), entity)) return true;
        return false;
    }

    private static boolean burns(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof HearthBrazierBlock && state.getValue(HearthBrazierBlock.LIT);
    }

    private static boolean warms(BlockPos fire, Entity entity) {
        return entity.position().closerThan(Vec3.atBottomCenterOf(fire), BRAZIER_REACH);
    }

    /** A stoked brazier thaws everyone around it and lends their weapons its heat. */
    void tendBraziers(ServerLevel level, int time) {
        if (time % 10 != 0) return;
        for (int[] spot : SantaCitadel.BRAZIERS) {
            BlockPos fire = at(spot);
            if (!burns(level, fire)) continue;
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * (i + level.getRandom().nextDouble()) / 20;
                level.sendParticles(ParticleTypes.SMALL_FLAME, fire.getX() + 0.5 + Math.cos(a) * BRAZIER_REACH, fire.getY() + 0.1,
                    fire.getZ() + 0.5 + Math.sin(a) * BRAZIER_REACH, 1, 0.0, 0.05, 0.0, 0.004);
            }
            for (ServerPlayer player : fighters(level)) {
                if (!warms(fire, player)) continue;
                player.removeEffect(ModEffects.CHILLED);
                player.removeEffect(ModEffects.FLASH_FREEZE);
                player.setTicksFrozen(0);
                WarmthManager.add(player, 4.0F);
                MobEffectInstance heat = player.getEffect(ModEffects.HEARTHFIRE);
                if (heat == null) level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
                if (heat == null || heat.getDuration() < 380) player.addEffect(new MobEffectInstance(ModEffects.HEARTHFIRE, 400));
            }
        }
    }

    /** The storm is over. */
    void thaw(ServerLevel level) {
        cold.clear();
        for (ServerPlayer player : fighters(level)) player.sendOverlayMessage(Component.translatable("frostbound.king.stunned"));
    }

    // ------------------------------------------------------------------------------------------------ the last stand
    /** Lamps flicker and go cold one after another while frost cracks creep over the floor. */
    void crumble(ServerLevel level, int time) {
        RandomSource random = level.getRandom();
        if (lamps == null) lamps = lamps(level, ModBlocks.STAR_LANTERN.get());
        if (time % 3 == 0 && !lamps.isEmpty()) {
            BlockPos lamp = lamps.get(random.nextInt(lamps.size()));
            BlockState now = level.getBlockState(lamp);
            if (now.is(ModBlocks.STAR_LANTERN)) relight(level, lamp, now, ModBlocks.ICE_LANTERN.get());
            else if (now.is(ModBlocks.ICE_LANTERN) && random.nextInt(4) == 0) relight(level, lamp, now, ModBlocks.STAR_LANTERN.get());
        }
        if (time % 4 == 0 && cracks < MOST_CRACKS) {
            double far = 4.0 + cracks * 0.11, a = random.nextDouble() * Math.PI * 2;
            BlockPos spot = at(SantaCitadel.KING).offset((int) Math.round(Math.cos(a) * far), 0, (int) Math.round(Math.sin(a) * far));
            for (int i = 0; i < 6 && !level.getBlockState(spot).isAir(); i++) spot = spot.above();
            BlockPos below = spot.below();
            if (hall().contains(Vec3.atCenterOf(spot)) && level.getBlockState(spot).isAir()
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                level.setBlock(spot, CitadelModule.FROST_CRACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                if (cracks % 5 == 0) level.playSound(null, spot, CitadelSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 0.4F, 0.5F);
            }
            cracks++;
        }
    }

    private static void relight(ServerLevel level, BlockPos pos, BlockState now, Block lamp) {
        level.setBlock(pos, lamp.defaultBlockState().setValue(BlockStateProperties.HANGING, now.getValue(BlockStateProperties.HANGING)),
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    private List<BlockPos> lamps(ServerLevel level, Block kind) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at(SantaCitadel.HALL_MIN), at(SantaCitadel.HALL_MAX))) {
            if (level.getBlockState(pos).is(kind)) out.add(pos.immutable());
        }
        return out;
    }

    /** Puts the hall in order again. After a victory every lamp in it burns warm, even those the king had frozen before. */
    void restore(ServerLevel level, boolean victory) {
        cold.clear();
        for (PermafrostPylon pylon : pylons(level)) pylon.discard();
        for (Entity e : level.getEntities((Entity) null, hall().inflate(8.0), e -> e instanceof IceFissure || e instanceof FrostNova)) e.discard();
        for (LegionMob guard : level.getEntitiesOfClass(LegionMob.class, new AABB(centre).inflate(Liberation.CITADEL), FrostKing::isGuard)) dissolve(level, guard);
        for (BlockPos pos : lamps(level, CitadelModule.FROST_CRACK.get())) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        List<BlockPos> dark = victory ? lamps(level, ModBlocks.ICE_LANTERN.get()) : lamps == null ? List.of() : lamps;
        for (BlockPos pos : dark) {
            BlockState now = level.getBlockState(pos);
            if (now.is(ModBlocks.ICE_LANTERN)) relight(level, pos, now, ModBlocks.STAR_LANTERN.get());
        }
        if (victory) {
            // The gloom lifts: the unseen lights between the beams shine at full strength.
            for (int[] spot : SantaCitadel.unseenLights()) {
                BlockPos air = at(spot);
                if (level.isEmptyBlock(air) || level.getBlockState(air).is(Blocks.LIGHT)) level.setBlock(air, Blocks.LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int[] spot : SantaCitadel.BRAZIERS) {
                BlockState brazier = level.getBlockState(at(spot));
                if (brazier.getBlock() instanceof HearthBrazierBlock) level.setBlockAndUpdate(at(spot), brazier.setValue(HearthBrazierBlock.LIT, true));
            }
        }
        lamps = null;
        cracks = 0;
    }

    /** A soldier of the king falls apart into harmless snow. */
    static void dissolve(ServerLevel level, LivingEntity mob) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY(0.5), mob.getZ(), 30, mob.getBbWidth() / 2, mob.getBbHeight() / 3, mob.getBbWidth() / 2, 0.05);
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5), mob.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, mob.blockPosition(), CitadelSounds.vanilla("block.snow.break"), SoundSource.HOSTILE, 1.0F, 0.8F);
        mob.discard();
    }
}

package dev.frostbound.haunt;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundCommands;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.network.MusicCue;
import dev.frostbound.outpost.OutpostModule;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Who is visited by the Buried, when, and where. Rare, or it stops working: every player has a clock of their own that runs only where the ice people are at home, and nobody is visited in a fight, before
 * their own eyes, or twice in one place.
 */
public final class Haunts {
    /** Lands and buildings where somebody may lie under the ground. The caverns of the Nether and the labyrinths of the outposts need no list. */
    static final TagKey<Biome> LANDS = TagKey.create(Registries.BIOME, Frostbound.id("haunted"));
    static final TagKey<Structure> PLACES = TagKey.create(Registries.STRUCTURE, Frostbound.id("haunted"));
    /** Floors that nothing comes through: boards, wool, glass, whatever is a machine or a chest. */
    static final TagKey<Block> TIGHT = TagKey.create(Registries.BLOCK, Frostbound.id("buried_cannot_break"));

    private static final int STEP = 20;
    private static final double APART = 24.0;
    private static final Map<UUID, Dread> DREAD = new HashMap<>();

    /** What is left of somebody's peace, in ticks, and where it was broken before. */
    private static final class Dread {
        int left;
        final Deque<Vec3> places = new ArrayDeque<>();

        Dread(int left) { this.left = left; }
    }

    private Haunts() {}

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % STEP != 0) return;
        if (!FrostboundConfig.SERVER.buriedEnabled.get() || player.isSpectator() || player.isCreative() || player.level().getDifficulty() == Difficulty.PEACEFUL) return;
        if (!haunted(player)) return;
        Dread dread = DREAD.computeIfAbsent(player.getUUID(), id -> new Dread(pause(player.getRandom(), 0.25, 0.7)));
        if (dread.left > 0) {
            dread.left -= STEP;
            return;
        }
        if (!atEase(player)) return;
        for (Vec3 before : dread.places) if (before.distanceToSqr(player.position()) < APART * APART) return;
        BlockPos spot = behind(player);
        if (spot == null) return;
        rise(player.level(), spot, player, player.getRandom().nextBoolean() ? BuriedOne.Way.SCREAM : BuriedOne.Way.BELLS);
        dread.left = pause(player.getRandom(), 0.6, 1.7);
        dread.places.addLast(player.position());
        if (dread.places.size() > 12) dread.places.removeFirst();
    }

    static void leave(PlayerEvent.PlayerLoggedOutEvent event) { DREAD.remove(event.getEntity().getUUID()); }

    private static int pause(RandomSource random, double least, double most) {
        return (int) (FrostboundConfig.SERVER.buriedMinutes.get() * 1200 * Mth.lerp(random.nextDouble(), least, most));
    }

    static boolean haunted(ServerPlayer player) {
        ServerLevel level = player.level();
        if (level.dimension() == Level.NETHER) return true;
        BlockPos at = player.blockPosition();
        return level.getBiome(at).is(LANDS) || level.structureManager().getStructureWithPieceAt(at, PLACES) != null || OutpostModule.cue(player) == MusicCue.LABYRINTH;
    }

    /** Nobody fights, falls, rides, sleeps or freezes just now. */
    public static boolean atEase(ServerPlayer player) {
        if (!player.onGround() || player.isPassenger() || player.isSleeping() || player.isInWater() || player.hurtTime > 0 || player.getHealth() < player.getMaxHealth() * 0.35F) return false;
        if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < 200 || player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() < 160) return false;
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20, 8, 20), mob -> mob.getTarget() == player || mob instanceof BuriedOne).isEmpty();
    }

    // ------------------------------------------------------------------------- where
    /** Ground right behind somebody's back that can be crawled out of, or null. */
    static @Nullable BlockPos behind(ServerPlayer player) {
        RandomSource random = player.getRandom();
        ServerLevel level = player.level();
        for (int t = 0; t < 30; t++) {
            double a = Math.toRadians(player.getYHeadRot() + 180 + (random.nextDouble() - 0.5) * 70), r = 2.5 + random.nextDouble() * 1.5;
            int x = Mth.floor(player.getX() - Math.sin(a) * r), z = Mth.floor(player.getZ() + Math.cos(a) * r);
            for (int d = 1; d >= -2; d--) {
                BlockPos air = new BlockPos(x, player.blockPosition().getY() + d, z);
                if (!opens(level, air)) continue;
                Vec3 chest = Vec3.atBottomCenterOf(air).add(0, 1.3, 0);
                if (level.clip(new ClipContext(player.getEyePosition(), chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return air;
                break;
            }
        }
        return null;
    }

    /** Solid ground two deep, nothing man-made that would have to break, and room to rise. */
    private static boolean opens(ServerLevel level, BlockPos air) {
        for (int k = 0; k < 3; k++) {
            BlockState s = level.getBlockState(air.above(k));
            if (!s.getCollisionShape(level, air.above(k)).isEmpty() || !s.getFluidState().isEmpty()) return false;
        }
        for (int k = 1; k <= 2; k++) {
            BlockState s = level.getBlockState(air.below(k));
            if (s.is(TIGHT) || s.hasBlockEntity() || !s.isFaceSturdy(level, air.below(k), Direction.UP) || !s.canOcclude()) return false;
        }
        return true;
    }

    /** It comes up here, its face towards whoever it is about. */
    static @Nullable BuriedOne rise(ServerLevel level, BlockPos at, ServerPlayer player, BuriedOne.Way way) {
        BuriedOne one = ModEntities.BURIED_ONE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (one == null) return null;
        Vec3 p = Vec3.atBottomCenterOf(at), to = player.position().subtract(p);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        one.snapTo(p.x, p.y, p.z, yaw, 0);
        one.setYBodyRot(yaw);
        one.setYHeadRot(yaw);
        one.choose(way);
        level.addFreshEntity(one);
        level.playSound(null, p.x, p.y + 0.5, p.z, HauntModule.sound(way), SoundSource.HOSTILE, 1.0F, 1.0F);
        return one;
    }

    /** Somebody has sent for one of them. False when there is no ground to come out of, or when they are switched off. */
    public static boolean visit(ServerPlayer player) {
        BlockPos spot = FrostboundConfig.SERVER.buriedEnabled.get() ? behind(player) : null;
        return spot != null && rise(player.level(), spot, player, player.getRandom().nextBoolean() ? BuriedOne.Way.SCREAM : BuriedOne.Way.BELLS) != null;
    }

    /** For operators, and for whoever wants to frighten a friend. */
    public static Component call(ServerPlayer player, boolean screams) {
        BlockPos spot = behind(player);
        if (spot == null) return FrostboundCommands.text("buried.none");
        rise(player.level(), spot, player, screams ? BuriedOne.Way.SCREAM : BuriedOne.Way.BELLS);
        return FrostboundCommands.text("buried.called");
    }
}

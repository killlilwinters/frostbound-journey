package dev.frostbound.sweet;

import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The trains of the sweet lands are full of presents, and word of that has got round: from the fourth day on raiders lie in wait up on the pipes of the gorge and on the ledges and timbers of the pass, until Santa is free. */
final class PipeAmbush {
    private static final int CHECK = 200, FIRST_DAY = 4;
    private static final float CHANCE = 0.055F;

    private PipeAmbush() {}

    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % CHECK != 77 || !LegionSpawns.marching(server) || FrostboundServerEvents.currentDay(server) < FIRST_DAY) return;
        ServerLevel level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isCreative() || player.isSpectator() || level.getRandom().nextFloat() >= CHANCE || !level.getBiome(player.blockPosition()).is(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE) && !rails(level, player)) continue;
            if (level.getEntitiesOfClass(LegionMob.class, player.getBoundingBox().inflate(56)).size() < 4) lay(level, player, 16, 36, rails(level, player));
        }
    }

    private static boolean rails(ServerLevel level, ServerPlayer player) {
        return level.getBiome(player.blockPosition()).is(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS);
    }

    /** Two to four raiders on the pipes above, or with {@code rails} on ledges and trestles, between {@code min} and {@code max} blocks away. A crossbow clicking overhead is all the warning there is. Returns how many came. */
    static int lay(ServerLevel level, ServerPlayer player, int min, int max, boolean rails) {
        RandomSource random = level.getRandom();
        BlockPos perch = null;
        for (int t = 0; t < 260 && perch == null; t++) {
            double turn = random.nextDouble() * Math.PI * 2, far = Mth.lerp(random.nextDouble(), min, max);
            BlockPos column = BlockPos.containing(player.getX() + Math.cos(turn) * far, player.getY(), player.getZ() + Math.sin(turn) * far);
            if (!level.isLoaded(column)) continue;
            for (int up = 28; up >= 4 && perch == null; up--) if (perch(level, column.above(up), rails)) perch = column.above(up);
        }
        if (perch == null) return 0;
        List<BlockPos> places = new ArrayList<>(List.of(perch));
        int wanted = 2 + random.nextInt(3);
        for (int t = 0; t < 160 && places.size() < wanted; t++) {
            BlockPos p = perch.offset(random.nextInt(13) - 6, random.nextInt(5) - 2, random.nextInt(13) - 6);
            if (perch(level, p, rails) && places.stream().noneMatch(q -> q.closerThan(p, 1.8))) places.add(p);
        }
        int came = 0;
        for (BlockPos p : places) {
            float yaw = (float) Math.toDegrees(Mth.atan2(player.getZ() - p.getZ() - 0.5, player.getX() - p.getX() - 0.5)) - 90;
            if (FrostSpawns.spawn(level, came % 2 == 0 ? "frost_pillager" : "ice_archer", p, yaw, EntitySpawnReason.PATROL, false, e -> {}) != null) came++;
        }
        if (came > 0) level.playSound(null, perch, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
        return came;
    }

    /** On a timber of a bridge, or where the ground breaks off at least three blocks deep. */
    private static boolean ledge(ServerLevel level, BlockPos p, BlockState under) {
        if (under.is(SweetBlocks.TRESTLE_SPRUCE_BEAM)) return true;
        if (!under.isFaceSturdy(level, p.below(), Direction.UP)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(d).below()).isAir() && level.getBlockState(p.relative(d).below(2)).isAir() && level.getBlockState(p.relative(d).below(3)).isAir()) return true;
        return false;
    }

    /** On top of a pipe or a joint, or on a ledge, with room to stand. */
    private static boolean perch(ServerLevel level, BlockPos p, boolean rails) {
        BlockState under = level.getBlockState(p.below());
        return (rails ? ledge(level, p, under) : under.is(SweetBlocks.COPPER_PIPE_JOINT) || under.is(SweetBlocks.GLASS_FLUID_PIPE)) && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty();
    }
}

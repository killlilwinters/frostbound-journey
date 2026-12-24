package dev.frostbound.sweet;

import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Whoever forages in the chocolate valley or camps in the basin is watched. Now and then goblins crouch behind a heap of marshmallow, where nobody sees them come, and somebody giggles. */
final class GoblinHide {
    private static final int CHECK = 200;
    private static final float CHANCE = 0.05F;

    private GoblinHide() {}

    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % CHECK != 141 || !LegionSpawns.marching(server)) return;
        ServerLevel level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isCreative() || player.isSpectator() || level.getRandom().nextFloat() >= CHANCE) continue;
            var land = level.getBiome(player.blockPosition());
            if (!land.is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY) && !land.is(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS)) continue;
            if (level.getEntitiesOfClass(SnowballGoblin.class, player.getBoundingBox().inflate(48)).isEmpty()) crouch(level, player, 8, 20);
        }
    }

    /** Two or three of them behind marshmallow, between {@code min} and {@code max} blocks away and out of sight. Returns how many came. */
    static int crouch(ServerLevel level, ServerPlayer player, int min, int max) {
        RandomSource random = level.getRandom();
        List<BlockPos> places = new ArrayList<>();
        int wanted = 2 + random.nextInt(2);
        for (int t = 0; t < 900 && places.size() < wanted; t++) {
            double turn = random.nextDouble() * Math.PI * 2, far = Mth.lerp(random.nextDouble(), min, max);
            BlockPos p = places.isEmpty() ? BlockPos.containing(player.getX() + Math.cos(turn) * far, player.getY() + random.nextInt(13) - 5, player.getZ() + Math.sin(turn) * far)
                : places.getFirst().offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
            if (level.isLoaded(p) && !places.contains(p) && hidden(level, player, p)) places.add(p);
        }
        int came = 0;
        for (BlockPos p : places) {
            float yaw = (float) Math.toDegrees(Mth.atan2(player.getZ() - p.getZ() - 0.5, player.getX() - p.getX() - 0.5)) - 90;
            Entity goblin = FrostSpawns.spawn(level, "snowball_goblin", p, yaw, EntitySpawnReason.PATROL, false, e -> {});
            if (goblin == null) continue;
            SoundEvent giggle = MobSounds.voice(goblin, "ambient");
            if (came++ == 0 && giggle != null) level.playSound(null, p, giggle, SoundSource.HOSTILE, 0.8F, 1.35F);
        }
        return came;
    }

    /** Ground to stand on, marshmallow within reach, and nothing of them to be seen, neither the cap nor the feet. */
    private static boolean hidden(ServerLevel level, ServerPlayer player, BlockPos p) {
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()
            || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return false;
        boolean soft = false;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 1, 2))) soft |= level.getBlockState(q).getBlock() instanceof CushionBlock;
        if (!soft) return false;
        for (double up : new double[] {0.2, 1.1}) {
            Vec3 to = Vec3.atBottomCenterOf(p).add(0, up, 0);
            if (level.clip(new ClipContext(player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return false;
        }
        return true;
    }
}

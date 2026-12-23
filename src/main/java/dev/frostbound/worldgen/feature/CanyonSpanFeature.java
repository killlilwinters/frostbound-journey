package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A natural bridge from one canyon wall to the other: starting at the canyon floor it looks for the direction in which the walls stand
 * closest, picks a height both of them reach, and sweeps a thick tube across. Striped it is a colossal candy cane, plain it is an ice arch.
 */
public record CanyonSpanFeature(Holder<BlockStateProvider> main, Holder<BlockStateProvider> stripe, boolean striped, float radius, float rise,
                                int floorBelow) implements Feature {
    public static final MapCodec<CanyonSpanFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("main").forGetter(CanyonSpanFeature::main),
        BlockStateProvider.CODEC.fieldOf("stripe").forGetter(CanyonSpanFeature::stripe),
        Codec.BOOL.fieldOf("striped").forGetter(CanyonSpanFeature::striped),
        Codec.floatRange(0.8F, 4).fieldOf("radius").forGetter(CanyonSpanFeature::radius),
        Codec.floatRange(0, 1).fieldOf("rise").forGetter(CanyonSpanFeature::rise),
        Codec.INT.fieldOf("floor_below").forGetter(CanyonSpanFeature::floorBelow)
    ).apply(i, CanyonSpanFeature::new));
    private static final double STRIPE = 5;
    private static final int[] HEIGHTS = {36, 31, 27, 23, 19, 16, 13};

    @Override
    public MapCodec<CanyonSpanFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos floor = FeatureUtil.ground(level, origin);
        if (floor == null || floor.getY() >= floorBelow) return false;
        int first = random.nextInt(4);
        for (int h = first; h < HEIGHTS.length; h++) {
            int y = floor.getY() + HEIGHTS[h];
            double best = 99, angle = 0;
            int left = 0, right = 0;
            for (int a = 0; a < 8; a++) {
                double rad = Math.PI * a / 8;
                int plus = wall(level, floor, Math.cos(rad), Math.sin(rad), y), minus = wall(level, floor, -Math.cos(rad), -Math.sin(rad), y);
                if (plus < 0 || minus < 0 || plus + minus < 9 || plus + minus >= best) continue;
                best = plus + minus;
                angle = rad;
                right = plus;
                left = minus;
            }
            if (best < 99) {
                sweep(level, random, floor, angle, -left - 2, right + 2, y);
                return true;
            }
        }
        return false;
    }

    /** How far the rock wall is in this direction, or -1 if there is none within reach. */
    private int wall(WorldGenLevel level, BlockPos floor, double dx, double dz, int y) {
        int margin = Mth.ceil(radius) + 1;
        for (int s = 2; s <= 30; s++) {
            int x = floor.getX() + (int) Math.round(dx * s), z = floor.getZ() + (int) Math.round(dz * s);
            int ex = floor.getX() + (int) Math.round(dx * (s + 2)), ez = floor.getZ() + (int) Math.round(dz * (s + 2));
            if (!CanyonWalls.reach(floor, ex, ez, margin)) return -1;
            if (FeatureUtil.groundY(level, x, z) >= y) return s;
        }
        return -1;
    }

    private void sweep(WorldGenLevel level, RandomSource random, BlockPos floor, double angle, int from, int to, int y0) {
        double ux = Math.cos(angle), uz = Math.sin(angle), span = to - from, lift = span * (rise * (.75 + random.nextDouble() * .5));
        double r = radius + random.nextFloat() * .5;
        int box = Mth.ceil(r) + 1, steps = (int) (span * 5);
        Map<Long, double[]> paint = new HashMap<>();
        double arc = 0, before = 0;
        for (int k = 0; k <= steps; k++) {
            double t = k / (double) steps, along = from + span * t, up = lift * Math.sin(Math.PI * t);
            if (k > 0) arc += Math.hypot(span / steps, up - before);
            before = up;
            double slope = lift * Math.PI * Math.cos(Math.PI * t), len = Math.hypot(span, slope), tx = span / len, ty = slope / len;
            double fat = striped ? r : r * (.82 + .5 * Math.pow(Math.abs(t * 2 - 1), 2));        // ice is thicker where it grew from the wall
            double wx = floor.getX() + .5 + ux * along, wy = y0 + up, wz = floor.getZ() + .5 + uz * along;
            for (int dx = -box; dx <= box; dx++) for (int dy = -box; dy <= box; dy++) for (int dz = -box; dz <= box; dz++) {
                int bx = Mth.floor(wx) + dx, by = Mth.floor(wy) + dy, bz = Mth.floor(wz) + dz;
                double vx = bx + .5 - wx, vy = by + .5 - wy, vz = bz + .5 - wz;
                double a = vx * ux + vz * uz, across = -vx * uz + vz * ux, vt = a * tx + vy * ty, vn = -a * ty + vy * tx;
                double dist = Math.sqrt(vn * vn + across * across + vt * vt);
                if (dist > fat) continue;
                double phase = (arc + Math.atan2(across, vn) / (2 * Math.PI) * STRIPE) / (STRIPE / 2);
                double[] old = paint.get(BlockPos.asLong(bx, by, bz));
                if (old == null || dist < old[0]) paint.put(BlockPos.asLong(bx, by, bz), new double[] {dist, Math.floorMod((long) Math.floor(phase), 2L)});
            }
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, double[]> e : paint.entrySet()) {
            m.set(e.getKey());
            boolean second = striped ? e.getValue()[1] == 1 : random.nextInt(4) == 0;
            FeatureUtil.setForce(level, m.immutable(), FeatureUtil.pick(second ? stripe : main, level, random, m));
        }
        if (striped) return;
        for (Long key : paint.keySet()) {
            m.set(key);
            BlockPos below = m.below();
            if (random.nextInt(3) == 0 && level.getBlockState(below).isAir()) FeatureUtil.hangIcicle(level, below, 1 + random.nextInt(4));
        }
    }
}

package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A colossal natural candy-cane arch: a thick tube swept along a sine arc, painted with a true spiral stripe
 * (the stripe phase follows both arc length and the angle around the tube), with legs reaching down to the ground.
 */
public record CandyCaneArchFeature(IntProvider span, float tubeRadius, Holder<BlockStateProvider> red, Holder<BlockStateProvider> white)
    implements Feature {
    public static final MapCodec<CandyCaneArchFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(8, 30).fieldOf("span").forGetter(CandyCaneArchFeature::span),
        Codec.floatRange(0.6f, 3.0f).fieldOf("tube_radius").forGetter(CandyCaneArchFeature::tubeRadius),
        BlockStateProvider.CODEC.fieldOf("red").forGetter(CandyCaneArchFeature::red),
        BlockStateProvider.CODEC.fieldOf("white").forGetter(CandyCaneArchFeature::white)
    ).apply(i, CandyCaneArchFeature::new));

    private static final double STRIPE_PERIOD = 5.0;

    @Override
    public MapCodec<CandyCaneArchFeature> codec() {
        return CODEC;
    }

    private record Paint(double dist, boolean red) {}

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int s = span.sample(random);
        boolean alongX = random.nextBoolean();
        int ax = alongX ? 1 : 0, az = alongX ? 0 : 1, half = (s + 1) / 2 + (int) Math.ceil(tubeRadius + 0.4f) + 1;
        origin = FeatureUtil.inside(origin, alongX ? Direction.Axis.X : Direction.Axis.Z, -half, half);       // or a foot would be cut off where the last chunk ends
        BlockPos a = origin.offset(-ax * s / 2, 0, -az * s / 2);
        BlockPos b = origin.offset(ax * s / 2, 0, az * s / 2);
        int ya = FeatureUtil.groundY(level, a.getX(), a.getZ());
        int yb = FeatureUtil.groundY(level, b.getX(), b.getZ());
        if (ya == Integer.MIN_VALUE || yb == Integer.MIN_VALUE || Math.abs(ya - yb) > 10) return false;
        double r = tubeRadius + random.nextFloat() * 0.4f;
        int baseY = Math.max(ya, yb);
        double height = s * (0.5 + random.nextDouble() * 0.15);
        int steps = s * 10;
        Map<Long, Paint> paint = new HashMap<>();
        double arc = 0;
        double px = 0, py = 0;
        int rr = (int) Math.ceil(r);
        for (int k = 0; k <= steps; k++) {
            double t = k / (double) steps;
            double cx = -s / 2.0 + s * t;
            double cy = height * Math.sin(Math.PI * t);
            if (k > 0) arc += Math.hypot(cx - px, cy - py);
            px = cx;
            py = cy;
            // Tangent in the (along, up) plane.
            double tx = s, ty = height * Math.PI * Math.cos(Math.PI * t);
            double tl = Math.hypot(tx, ty);
            tx /= tl;
            ty /= tl;
            // Normal (in-plane, perpendicular to tangent) and binormal (horizontal, across the arch).
            double nx = -ty, ny = tx;
            double wx = origin.getX() + ax * cx, wy = baseY + 1 + cy, wz = origin.getZ() + az * cx;
            for (int dx = -rr - 1; dx <= rr + 1; dx++) {
                for (int dy = -rr - 1; dy <= rr + 1; dy++) {
                    for (int dz = -rr - 1; dz <= rr + 1; dz++) {
                        int bx = (int) Math.floor(wx) + dx, by = (int) Math.floor(wy) + dy, bz = (int) Math.floor(wz) + dz;
                        double vx = bx + 0.5 - wx, vy = by + 0.5 - wy, vz = bz + 0.5 - wz;
                        double along = vx * ax + vz * az;
                        double across = vx * az + vz * ax;
                        double vt = along * tx + vy * ty;
                        double vn = along * nx + vy * ny;
                        double dist = Math.sqrt(vn * vn + across * across + vt * vt);
                        if (dist > r) continue;
                        double angle = Math.atan2(across, vn);
                        double phase = (arc + angle / (2 * Math.PI) * STRIPE_PERIOD) / (STRIPE_PERIOD / 2.0);
                        boolean isRed = Math.floorMod((long) Math.floor(phase), 2L) == 0;
                        long key = BlockPos.asLong(bx, by, bz);
                        Paint old = paint.get(key);
                        if (old == null || dist < old.dist()) paint.put(key, new Paint(dist, isRed));
                    }
                }
            }
        }
        // Legs: extend each foot straight down to the ground so the arch is planted.
        for (int end = 0; end < 2; end++) {
            BlockPos foot = end == 0 ? a : b;
            int groundAt = end == 0 ? ya : yb;
            for (int y = groundAt - 1; y <= baseY + 1; y++) {
                for (int dx = -rr; dx <= rr; dx++) {
                    for (int dz = -rr; dz <= rr; dz++) {
                        double d = Math.hypot(dx, dz);
                        if (d > r) continue;
                        double angle = Math.atan2(dz, dx);
                        double phase = (y + angle / (2 * Math.PI) * STRIPE_PERIOD) / (STRIPE_PERIOD / 2.0);
                        paint.putIfAbsent(BlockPos.asLong(foot.getX() + dx, y, foot.getZ() + dz),
                            new Paint(d, Math.floorMod((long) Math.floor(phase), 2L) == 0));
                    }
                }
            }
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, Paint> e : paint.entrySet()) {
            m.set(e.getKey());
            BlockState state = FeatureUtil.pick(e.getValue().red() ? red : white, level, random, m);
            BlockState here = level.getBlockState(m);
            if (FeatureUtil.isOpen(here) || FeatureUtil.isFoliage(here) || m.getY() <= baseY) {
                FeatureUtil.setForce(level, m.immutable(), state);
            }
        }
        return true;
    }
}

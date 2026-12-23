package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A colossal half-buried cogwheel from Santa's ancient machinery: toothed rim, spokes, brass hub and axle,
 * embedded into the terrain (it carves through whatever it is buried in), with icicles under the exposed teeth. With {@code on_walls} it
 * looks for a cliff and is set into that, flat against the rock or jutting out of it.
 */
public record GiantGearFeature(Holder<BlockStateProvider> rim, Holder<BlockStateProvider> hub, IntProvider radius, boolean onWalls) implements Feature {
    public static final MapCodec<GiantGearFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("rim").forGetter(GiantGearFeature::rim),
        BlockStateProvider.CODEC.fieldOf("hub").forGetter(GiantGearFeature::hub),
        net.minecraft.util.valueproviders.IntProviders.codec(3, 11).fieldOf("radius").forGetter(GiantGearFeature::radius),
        com.mojang.serialization.Codec.BOOL.optionalFieldOf("on_walls", false).forGetter(GiantGearFeature::onWalls)
    ).apply(i, GiantGearFeature::new));

    @Override
    public MapCodec<GiantGearFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int r = radius.sample(random);
        boolean normalX;
        BlockPos c;
        if (onWalls) {
            CanyonWalls.Spot wall = CanyonWalls.find(level, random, origin, 12, 16);
            if (wall == null || OutpostModule.claims(level, wall.open())) return false;
            r = Math.min(r, wall.height() / 2 + 1);
            boolean flat = random.nextInt(3) > 0;
            normalX = flat == (wall.out().getAxis() == Direction.Axis.X);
            c = wall.open().atY(wall.foot() + Math.round(wall.height() * (.3F + random.nextFloat() * .5F)));
            if (flat) c = wall.out().getAxisDirection() == Direction.AxisDirection.POSITIVE ? c.relative(wall.out(), -1) : c;
            if (!CanyonWalls.reach(origin, c.getX(), c.getZ(), r + 3)) return false;
        } else {
            BlockPos ground = FeatureUtil.ground(level, origin);
            if (ground == null || OutpostModule.claims(level, ground)) return false;
            normalX = random.nextBoolean();
            c = ground.above(random.nextInt(Math.max(1, r / 2)) - r / 4);
        }
        BlockState patina = FeatureUtil.pick(rim, level, random, c), hubState = FeatureUtil.pick(hub, level, random, c);     // one gear, one age
        int teeth = Math.max(8, Math.round(r * 1.7f));
        int spokes = 4 + random.nextInt(3);
        double rot = random.nextDouble() * Math.PI * 2;
        int thickness = r >= 6 ? 2 : 1;
        double hubR = Math.max(1.5, r * 0.28);
        for (int u = -r - 2; u <= r + 2; u++) {
            for (int v = -r - 2; v <= r + 2; v++) {
                double d = Math.sqrt(u * u + v * v);
                double ang = Math.atan2(v, u) + rot;
                double toothPhase = (ang / (2 * Math.PI)) * teeth;
                boolean tooth = d > r + 0.3 && d <= r + 1.7 && (toothPhase - Math.floor(toothPhase)) < 0.45;
                boolean rimRing = d <= r + 0.3 && d > r - 1.4;
                boolean hubDisk = d <= hubR;
                double spokePhase = (ang / (2 * Math.PI)) * spokes;
                double spokeOffset = Math.abs(spokePhase - Math.round(spokePhase)) * (2 * Math.PI / spokes) * d;
                boolean spoke = d <= r - 1.4 && spokeOffset < 0.85;
                if (!(tooth || rimRing || hubDisk || spoke)) continue;
                for (int w = 0; w < thickness; w++) {
                    BlockPos p = normalX ? c.offset(w, v, u) : c.offset(u, v, w);
                    BlockState state = hubDisk ? hubState : random.nextInt(6) == 0 ? FeatureUtil.pick(rim, level, random, p) : patina;
                    FeatureUtil.setForce(level, p, state);
                }
            }
        }
        // Axle through the hub.
        BlockState axle = ModBlocks.BRASS_PIPE.get().defaultBlockState()
            .setValue(RotatedPillarBlock.AXIS, normalX ? Direction.Axis.X : Direction.Axis.Z);
        for (int w = -2; w < thickness + 2; w++) {
            BlockPos p = normalX ? c.offset(w, 0, 0) : c.offset(0, 0, w);
            if (w < 0 || w >= thickness) FeatureUtil.setIfOpen(level, p, axle);
            else FeatureUtil.setForce(level, p, axle);
        }
        // Icicles beneath exposed teeth.
        for (int u = -r - 2; u <= r + 2; u++) {
            for (int w = 0; w < thickness; w++) {
                for (int v = -r - 2; v <= r + 2; v++) {
                    BlockPos p = normalX ? c.offset(w, v, u) : c.offset(u, v, w);
                    if (random.nextInt(5) != 0) continue;
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir() && level.getBlockState(p.below()).isAir() && level.getBlockState(p.below(2)).isAir()) {
                        FeatureUtil.hangIcicle(level, p.below(), 1 + random.nextInt(2));
                    }
                }
            }
        }
        return true;
    }
}

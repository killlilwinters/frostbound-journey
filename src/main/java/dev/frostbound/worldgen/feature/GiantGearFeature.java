package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.castle.Cogwheel;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A colossal half-buried cogwheel from Santa's ancient machinery, one of the wheels of {@link Cogwheel}: embedded into the terrain (it carves through whatever it is
 * buried in), with icicles under the exposed teeth. With {@code on_walls} it looks for a cliff and is set into that, flat against the rock or jutting out of it.
 */
public record GiantGearFeature(Holder<BlockStateProvider> metal, IntProvider size, boolean onWalls) implements Feature {
    public static final MapCodec<GiantGearFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BlockStateProvider.CODEC.fieldOf("metal").forGetter(GiantGearFeature::metal),
        net.minecraft.util.valueproviders.IntProviders.codec(3, 12).fieldOf("size").forGetter(GiantGearFeature::size),
        com.mojang.serialization.Codec.BOOL.optionalFieldOf("on_walls", false).forGetter(GiantGearFeature::onWalls)
    ).apply(i, GiantGearFeature::new));

    @Override
    public MapCodec<GiantGearFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int r = Cogwheel.fitting(size.sample(random));
        boolean normalX;
        BlockPos c;
        if (onWalls) {
            CanyonWalls.Spot wall = CanyonWalls.find(level, random, origin, 12, 16);
            if (wall == null || OutpostModule.claims(level, wall.open())) return false;
            r = Cogwheel.fitting(Math.min(r, wall.height() / 2 + 2));
            boolean flat = random.nextInt(3) > 0;
            normalX = flat == (wall.out().getAxis() == Direction.Axis.X);
            c = wall.open().atY(wall.foot() + Math.round(wall.height() * (.3F + random.nextFloat() * .5F)));
            if (flat) c = wall.out().getAxisDirection() == Direction.AxisDirection.POSITIVE ? c.relative(wall.out(), -1) : c;
            if (!CanyonWalls.reach(origin, c.getX(), c.getZ(), r + 2)) return false;
        } else {
            BlockPos ground = FeatureUtil.ground(level, origin);
            if (ground == null || OutpostModule.claims(level, ground)) return false;
            normalX = random.nextBoolean();
            c = ground.above(random.nextInt(Math.max(1, r / 2)) - r / 4);
        }
        BlockState metal = FeatureUtil.pick(this.metal, level, random, c), brass = ModBlocks.BRASS_BLOCK.get().defaultBlockState(), beam = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        int thickness = r >= 6 ? 2 : 1;
        Direction.Axis across = normalX ? Direction.Axis.Z : Direction.Axis.X;
        boolean flatX = normalX;
        BlockPos middle = c;
        Cogwheel.draw(r, (u, v, part) -> {
            BlockState state = switch (part) {
                case HUB -> brass;
                case SPOKE -> beam.setValue(RotatedPillarBlock.AXIS, u == 0 ? Direction.Axis.Y : across);
                default -> random.nextInt(6) == 0 ? FeatureUtil.pick(this.metal, level, random, middle) : metal;                    // one gear, one age, and a few mended teeth
            };
            for (int w = 0; w < thickness; w++) FeatureUtil.setForce(level, flatX ? middle.offset(w, v, u) : middle.offset(u, v, w), state);
        });
        // Axle through the hub.
        BlockState axle = ModBlocks.BRASS_PIPE.get().defaultBlockState()
            .setValue(RotatedPillarBlock.AXIS, normalX ? Direction.Axis.X : Direction.Axis.Z);
        for (int w = -2; w < thickness + 2; w++) {
            BlockPos p = normalX ? c.offset(w, 0, 0) : c.offset(0, 0, w);
            if (w < 0 || w >= thickness) FeatureUtil.setIfOpen(level, p, axle);
            else FeatureUtil.setForce(level, p, axle);
        }
        // Icicles beneath exposed teeth.
        for (int u = -r; u <= r; u++) {
            for (int w = 0; w < thickness; w++) {
                for (int v = -r; v <= r; v++) {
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

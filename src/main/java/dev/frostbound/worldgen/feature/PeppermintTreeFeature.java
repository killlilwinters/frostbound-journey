package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Peppermint trees: a striped trunk under wide, flat storeys of pink frosted leaves that hang over at the rim, with iron lanterns on
 * chains below. Small ones have one straight trunk, great ones a trunk two blocks thick and boughs with storeys of their own.
 */
public record PeppermintTreeFeature(float great) implements Feature {
    public static final MapCodec<PeppermintTreeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.floatRange(0, 1).fieldOf("great_chance").forGetter(PeppermintTreeFeature::great)).apply(i, PeppermintTreeFeature::new));

    @Override
    public MapCodec<PeppermintTreeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        boolean big = random.nextFloat() < great;
        int h = big ? 9 + random.nextInt(6) : 5 + random.nextInt(4);
        for (int y = 1; y <= h + 1; y++) if (!FeatureUtil.isOpen(level.getBlockState(ground.above(y)))) return false;
        // Neighbours keep their distance, so that the storeys do not grow into one roof.
        for (Direction d : Direction.Plane.HORIZONTAL) for (int s = 1; s <= (big ? 4 : 2); s++) {
            if (level.getBlockState(ground.above(3).relative(d, s)).is(ModBlocks.PEPPERMINT_LOG.get())) return false;
        }
        int wide = big ? 2 : 1;
        for (int y = -2; y <= h; y++) for (int x = 0; x < wide; x++) for (int z = 0; z < wide; z++) log(level, ground.offset(x, y, z), Direction.Axis.Y);
        BlockPos crown = ground.above(h);
        if (big) {
            Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int boughs = 2 + random.nextInt(3);
            for (int k = 0; k < boughs; k++) {
                Direction d = first;
                for (int turn = 0; turn < k; turn++) d = d.getClockWise();
                BlockPos p = ground.above(h / 2 + random.nextInt(Math.max(1, h / 2 - 2))).relative(d, d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
                int reach = 2 + random.nextInt(2);
                for (int s = 0; s < reach; s++) {
                    p = p.relative(d);
                    log(level, p, d.getAxis());
                    if (s > 0) {
                        p = p.above();
                        log(level, p, d.getAxis());
                    }
                }
                storeys(level, random, p.above(), 2 + random.nextInt(2), 2);
            }
            storeys(level, random, crown, 5 + random.nextInt(2), 4);
        } else {
            storeys(level, random, crown, 3 + random.nextInt(2), 3);
        }
        return true;
    }

    private static void log(WorldGenLevel level, BlockPos p, Direction.Axis axis) {
        BlockState here = level.getBlockState(p);
        if (FeatureUtil.isOpen(here) || FeatureUtil.isFoliage(here)) {
            FeatureUtil.set(level, p, ModBlocks.PEPPERMINT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
        }
    }

    /** Flat layers of leaves from the bottom up: a broad one, one like it, then smaller ones. */
    private static void storeys(WorldGenLevel level, RandomSource random, BlockPos centre, int r, int count) {
        for (int k = 0; k < count; k++) {
            int radius = k < 2 ? r - k % 2 * random.nextInt(2) : r - k;
            if (radius < 1) break;
            layer(level, random, centre.above(k - 1), radius, k == 0);
        }
    }

    private static void layer(WorldGenLevel level, RandomSource random, BlockPos centre, int r, boolean lowest) {
        BlockState leaves = ModBlocks.PEPPERMINT_LEAVES.get().defaultBlockState();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int far = Math.max(Math.abs(dx), Math.abs(dz)), sum = Math.abs(dx) + Math.abs(dz);
                if (sum > r + r * 2 / 3 || sum == r + r * 2 / 3 && random.nextInt(3) == 0) continue;           // a square without its corners
                BlockPos p = centre.offset(dx, 0, dz);
                FeatureUtil.setIfOpen(level, p, leaves);
                if (!lowest || !level.getBlockState(p).is(leaves.getBlock())) continue;
                if (far == r && random.nextInt(4) == 0) {
                    for (int drop = 1 + random.nextInt(2), k = 1; k <= drop; k++) FeatureUtil.setIfOpen(level, p.below(k), leaves);
                } else if (far == r - 1 && random.nextInt(11) == 0) {
                    int chain = 1 + random.nextInt(2);
                    if (!level.getBlockState(p.below(chain + 1)).isAir() || !level.getBlockState(p.below(chain + 2)).isAir()) continue;
                    for (int k = 1; k <= chain; k++) FeatureUtil.setIfOpen(level, p.below(k), Blocks.IRON_CHAIN.defaultBlockState());
                    FeatureUtil.setIfOpen(level, p.below(chain + 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
        }
    }
}

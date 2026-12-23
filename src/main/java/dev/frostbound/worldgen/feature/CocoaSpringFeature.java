package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A steaming Hot Cocoa Spring: an oval pool at the foot of the slope, flush with the low side of its surroundings. A wide wafer floor runs round
 * it and climbs the slope behind in terraces, where often the arch of a ruined chocolate house still stands.
 */
public record CocoaSpringFeature(IntProvider radius) implements Feature {
    public static final MapCodec<CocoaSpringFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(2, 8).fieldOf("radius").forGetter(CocoaSpringFeature::radius)
    ).apply(i, CocoaSpringFeature::new));

    @Override
    public MapCodec<CocoaSpringFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int r = radius.sample(random);
        double rx = r + random.nextDouble(), rz = r + random.nextDouble() * 1.5;
        for (int dx = -14; dx <= 14; dx += 2) {
            for (int dz = -14; dz <= 14; dz += 2) {
                if (level.getBlockState(level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, ground.offset(dx, 0, dz)).below()).is(ModBlocks.HOT_COCOA.get())) return false;
            }
        }
        // The pool lies as low as the lowest ground around it, so that nothing of it sticks out of the slope.
        int low = ground.getY(), high = low;
        Direction uphill = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int far : new int[]{r + 1, r + 3}) {
                int y = FeatureUtil.groundY(level, ground.getX() + d.getStepX() * far, ground.getZ() + d.getStepZ() * far);
                if (y == Integer.MIN_VALUE) return false;
                low = Math.min(low, y);
                if (y > high) {
                    high = y;
                    uphill = d;
                }
            }
        }
        if (high - low > 6) return false;
        BlockState cocoa = ModBlocks.HOT_COCOA.get().defaultBlockState(), seal = ModBlocks.GINGERBREAD_STONE.get().defaultBlockState();
        BlockState wafer = ModBlocks.WAFER_BLOCK.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);     // the waffle side up
        int ext = (int) Math.ceil(Math.max(rx, rz)) + 5;
        for (int dx = -ext; dx <= ext; dx++) {
            for (int dz = -ext; dz <= ext; dz++) {
                double e = Math.sqrt((dx * dx) / (rx * rx) + (dz * dz) / (rz * rz));
                double beyond = (e - 1) * r;                                             // about how many blocks from the brim
                int x = ground.getX() + dx, z = ground.getZ() + dz;
                BlockPos col = new BlockPos(x, low, z);
                if (!level.ensureCanWrite(col)) continue;
                if (beyond <= 0) {
                    int depth = e < 0.67 ? 3 : 2;
                    clear(level, col, 7);
                    for (int k = 0; k < depth; k++) FeatureUtil.setForce(level, col.below(k), cocoa);
                    FeatureUtil.setForce(level, col.below(depth), seal);
                } else if (beyond < 4.6 - random.nextDouble() * 1.2) {
                    int here = FeatureUtil.groundY(level, x, z);
                    if (here < low - 3) continue;
                    int terrace = low + Math.clamp((int) Math.floor((beyond - 1.4) / 1.2), 0, Math.max(0, here - low));
                    clear(level, col.atY(terrace), Math.max(3, here - terrace + 1));
                    for (int y = terrace; y >= Math.min(here, low - 1); y--) FeatureUtil.setForce(level, col.atY(y), y == terrace && random.nextInt(7) != 0 ? wafer : seal);
                    if (beyond > 1.5 && random.nextInt(14) == 0) FeatureUtil.setIfOpen(level, col.atY(terrace + 1), ModBlocks.WHITE_ICING_BLOCK.get().defaultBlockState());
                }
            }
        }
        if (random.nextInt(3) != 0) arch(level, random, new BlockPos(ground.getX(), low, ground.getZ()).relative(uphill, r + 4), uphill.getClockWise(), random.nextBoolean() ? 1 : -1);
        return true;
    }

    private static void clear(WorldGenLevel level, BlockPos floor, int height) {
        for (int k = 1; k <= height; k++) FeatureUtil.setForce(level, floor.above(k), Blocks.AIR.defaultBlockState());
    }

    private static final String[] ARCH = {
        "....###....",
        "...#####...",
        "...##.##...",
        "#..#...#...",
        "##.#...#.#.",
        "####...####"};

    /** What is left of a chocolate house: the arch of its door between two broken walls. */
    private static void arch(WorldGenLevel level, RandomSource random, BlockPos middle, Direction along, int side) {
        int floor = FeatureUtil.groundY(level, middle.getX(), middle.getZ());
        if (floor == Integer.MIN_VALUE) return;
        for (int i = 0; i < 11; i++) {
            BlockPos foot = middle.atY(floor).relative(along, (i - 5) * side);
            int ground = FeatureUtil.groundY(level, foot.getX(), foot.getZ());
            if (ground < floor - 4) continue;
            for (int y = Math.min(ground, floor); y <= floor + 6; y++) {
                boolean brick = y <= floor || ARCH[floor + 6 - y].charAt(i) == '#';
                if (brick) FeatureUtil.setForce(level, foot.atY(y), (random.nextInt(4) == 0 ? ModBlocks.CRACKED_CHOCOLATE_BRICKS : ModBlocks.CHOCOLATE_BRICKS).get().defaultBlockState());
                else if (i > 3 && i < 7) FeatureUtil.setForce(level, foot.atY(y), Blocks.AIR.defaultBlockState());
            }
        }
    }
}

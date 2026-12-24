package dev.frostbound.tale.world;

import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** The rivers of the sweet lands. The land is dug as any other, and vanilla fills it with water; before anything else is built, this pours out the water and fills in what belongs there. */
final class SweetWaters {
    private SweetWaters() {}

    /** What the rivers and pools of a land are filled with, or null where water is water. */
    static BlockState of(Holder<Biome> land) {
        Block fluid = land.is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY) || land.is(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS) ? SweetBlocks.LIQUID_CHOCOLATE.get()
            : land.is(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE) || land.is(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS) ? SweetBlocks.LIQUID_CARAMEL.get()
            : land.is(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS) ? SweetBlocks.PEPPERMINT_SPRING_WATER.get() : null;
        return fluid == null ? null : fluid.defaultBlockState();
    }

    static boolean pour(Brush b) {
        WorldGenLevel level = b.level();
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
            if (!level.getFluidState(p).is(FluidTags.WATER)) continue;
            BlockState fill = of(level.getBiome(p));
            if (fill == null) continue;
            // where another land begins, a bank keeps the two apart: else the first block that is touched there would set them flowing into each other
            BlockState bank = null;
            for (Direction d : Direction.Plane.HORIZONTAL) if (of(level.getBiome(p.relative(d))) != fill) bank = Blocks.PACKED_MUD.defaultBlockState();
            int top = p.getY();
            for (; p.getY() > top - 40 && level.getFluidState(p).is(FluidTags.WATER); p.move(Direction.DOWN)) level.setBlock(p, bank == null ? fill : p.getY() == top ? Blocks.SNOW_BLOCK.defaultBlockState() : bank, 2);
            any = true;
        }
        return mend(level, x0, z0) | caves(level, x0, z0) | any;
    }

    /** What stands in the hollows behind the cliffs, where no river reaches, is of the same kind as the river outside. */
    private static boolean caves(WorldGenLevel level, int x0, int z0) {
        BlockState here = of(level.getBiome(new BlockPos(x0 + 8, 70, z0 + 8)));
        if (here == null || here.is(SweetBlocks.PEPPERMINT_SPRING_WATER)) return false;
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) for (int y = 84; y > 54; y--) {
            if (!level.getFluidState(p.set(x, y, z)).is(FluidTags.WATER)) continue;
            BlockState fill = of(level.getBiome(p));
            if (fill == null) continue;
            boolean edge = false;
            for (Direction d : Direction.Plane.HORIZONTAL) edge |= of(level.getBiome(p.relative(d))) != fill;
            level.setBlock(p, edge ? wall(level.getBiome(p)) : fill, 2);
            any = true;
        }
        return any;
    }

    /** What holds a pool together where a cave has eaten its side. */
    private static BlockState wall(Holder<Biome> land) {
        return land.is(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS) ? SweetBlocks.GRAHAM_WAFER_STONE.get().defaultBlockState()
            : land.is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY) ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /** A cave that opens in the bed would swallow the river as soon as anybody stirs it. Its mouth is filled like the rest, on a floor of mud, and wherever the river meets a hole in its side there is mud too. */
    private static boolean mend(WorldGenLevel level, int x0, int z0) {
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, CocoaValley.LEVEL, z);
            BlockState fill = top > CocoaValley.LEVEL ? null : of(level.getBiome(p));
            if (fill == null || !level.getBlockState(p).isAir() && level.getBlockState(p) != fill) continue;
            BlockState mud = wall(level.getBiome(p));
            for (int y = CocoaValley.LEVEL; y > CocoaValley.LEVEL - 8; y--) {
                BlockState s = level.getBlockState(p.setY(y));
                if (s.isAir()) level.setBlock(p, y > CocoaValley.LEVEL - 5 ? fill : mud, 2);
                else if (s != fill) break;
                any = true;
                if (y <= CocoaValley.LEVEL - 5) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos side = p.relative(d);
                    if (level.getBlockState(side).isAir() && level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, side.getX(), side.getZ()) - 1 > CocoaValley.LEVEL) level.setBlock(side, mud, 2);
                }
            }
        }
        return any;
    }
}

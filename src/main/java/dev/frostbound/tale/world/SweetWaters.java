package dev.frostbound.tale.world;

import dev.frostbound.sweet.RiverFrostBlock;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** The rivers of the sweet lands. The land is dug as any other, and vanilla fills it with water; before anything else is built, this pours out the water and fills in what belongs there. */
final class SweetWaters {
    /** Where along the banks the cold gets a hold. */
    private static final SimplexNoise COLD = new SimplexNoise(new LegacyRandomSource(5170L));

    private SweetWaters() {}

    /** What the rivers and pools of a land are filled with, or null where water is water. */
    static BlockState of(Holder<Biome> land) {
        Block fluid = land.is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY) || land.is(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS) ? SweetBlocks.LIQUID_CHOCOLATE.get()
            : land.is(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE) || land.is(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS) ? SweetBlocks.LIQUID_CARAMEL.get()
            : land.is(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS) ? SweetBlocks.PEPPERMINT_SPRING_WATER.get()
            : land.is(FrostboundBiomes.COTTON_CANDY_ORCHARD) ? SweetBlocks.PINK_LEMONADE.get() : null;
        return fluid == null ? null : fluid.defaultBlockState();
    }

    /** The skin of frost along the banks of the chocolate river: in long pieces with gaps between them, a step or two wide, and never in the middle. Comes last, so that docks and bridges stand in it. */
    static boolean frost(Brush b) {
        WorldGenLevel level = b.level();
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        List<BlockPos> laid = new ArrayList<>();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            BlockPos p = new BlockPos(x, CocoaValley.LEVEL + 1, z);
            if (!open(level, p) || !level.getBiome(p).is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY)) continue;
            double cold = COLD.get(x * 0.075, z * 0.075) + 0.35 * COLD.get(x * 0.31 + 90, z * 0.31);
            if (cold < -0.12) continue;
            int bank = 3;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (level.getFluidState(p.offset(dx, -1, dz)).isEmpty()) bank = Math.min(bank, Math.abs(dx) + Math.abs(dz));
            if (bank == 1 || bank == 2 && cold > 0.22) laid.add(p);
        }
        RiverFrostBlock skin = SweetBlocks.RIVER_FROST.get();
        for (BlockPos p : laid) level.setBlock(p, skin.defaultBlockState(), 2);
        for (BlockPos p : laid) level.setBlock(p, skin.at(level, p), 2);
        // the frost of the chunks next door, which could not know of this one
        for (int k = 0; k < 16; k++) for (BlockPos p : new BlockPos[] {new BlockPos(x0 - 1, CocoaValley.LEVEL + 1, z0 + k), new BlockPos(x0 + 16, CocoaValley.LEVEL + 1, z0 + k),
            new BlockPos(x0 + k, CocoaValley.LEVEL + 1, z0 - 1), new BlockPos(x0 + k, CocoaValley.LEVEL + 1, z0 + 16)}) if (level.getBlockState(p).is(skin)) level.setBlock(p, skin.at(level, p), 2);
        return !laid.isEmpty();
    }

    private static boolean open(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p).isAir() && level.getBlockState(p.below()).is(SweetBlocks.LIQUID_CHOCOLATE) && level.getFluidState(p.below()).isSource();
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
            : land.is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY) ? Blocks.PACKED_MUD.defaultBlockState()
            : land.is(FrostboundBiomes.COTTON_CANDY_ORCHARD) ? Blocks.CALCITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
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

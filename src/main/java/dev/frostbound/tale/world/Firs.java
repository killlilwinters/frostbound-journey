package dev.frostbound.tale.world;

import dev.frostbound.tale.CandleBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tall dark firs with boughs in tiers. */
final class Firs {
    private static final BlockState SPRUCE = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private Firs() {}

    static boolean dark(Brush b) {
        return fir(b, SPRUCE, b.in(9, 16));
    }

    static boolean crimson(Brush b) {
        return fir(b, CandleBlocks.CRIMSON_FIR_LEAVES.get().defaultBlockState(), b.in(8, 13));
    }

    private static boolean fir(Brush b, BlockState leaves, int h) {
        BlockPos foot = b.at();
        for (int y = 0; y < 4; y++) if (b.get(foot.below(y)).is(net.minecraft.tags.BlockTags.ICE)) return false;            // nor on snow that lies on a floe
        for (int y = 1; y <= h; y++) if (!b.isOpen(foot.above(y))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-2, 2, -2), foot.offset(2, 3, 2))) if (!b.isOpen(p)) return false;
        b.force(foot, Blocks.DIRT.defaultBlockState());
        tiers(b, foot, h, h > 12 ? 4 : 3, b.in(2, 3), leaves);
        for (int y = 1; y < h; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        return true;
    }

    /** Boughs from {@code from} to the tip: each tier starts wide and closes in two steps, and every tier is narrower than the one below. */
    static void tiers(Brush b, BlockPos foot, int h, int widest, int from, BlockState leaves) {
        int tier = Math.max(3, (h - from) / Math.max(3, widest)), y = from;
        while (y < h) {
            double r = widest * (1 - (double) (y - from) / (h - from + 1)) + 0.6;
            for (int k = 0; k < tier && y < h; k++, y++) {
                layer(b, foot.above(y), Math.max(k == tier - 1 ? 0 : 1, r - k * 0.95), leaves);
            }
        }
        b.open(foot.above(h), leaves);
        b.open(foot.above(h + 1), leaves);
    }

    static void layer(Brush b, BlockPos c, double r, BlockState leaves) {
        int e = (int) Math.ceil(r);
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d <= r - 0.3 || d <= r + 0.35 && b.chance(0.7)) b.open(c.offset(x, 0, z), leaves);
        }
    }
}

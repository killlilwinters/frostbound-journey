package dev.frostbound.tale.world;

import dev.frostbound.block.Crowns;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.tale.TaleBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tall dark firs with boughs in tiers. */
final class Firs {
    static final BlockState SPRUCE = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private Firs() {}

    static boolean dark(Brush b) {
        return fir(b, SPRUCE, b.in(9, 16));
    }

    /** A fir as old as the cathedral: a trunk of five blocks and boughs six wide. */
    static boolean ancient(Brush b) {
        int h = b.in(20, 30);
        BlockPos foot = b.at();
        if (b.unevenness(2) > 3 || b.get(foot).is(net.minecraft.tags.BlockTags.ICE)) return false;
        for (int y = 2; y <= h; y += 3) for (int x = -2; x <= 2; x += 2) for (int z = -2; z <= 2; z += 2) if (!b.isOpen(foot.offset(x, y, z))) return false;
        int bare = b.in(5, 8);
        tiers(b, foot, h, 6, bare, SPRUCE);
        for (int y = 0; y < h; y++) {
            b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            if (y < h * 0.6) for (Direction d : Direction.Plane.HORIZONTAL) b.force(foot.relative(d).above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.footing(foot.relative(d), 5, () -> Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            if (b.chance(0.7)) b.open(foot.relative(d, 2).above(), Brush.pillar(() -> Blocks.SPRUCE_LOG, d.getAxis()));
        }
        settle(b, foot, 8, h);
        return true;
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
        settle(b, foot, 6, h);
        return true;
    }

    /** Tells the needles of a finished spruce how far they are from its trunk, so that they wither when it is felled. */
    static void settle(Brush b, BlockPos foot, int wide, int h) {
        Crowns.settle(foot.offset(-wide, 1, -wide), foot.offset(wide, h + 3, wide), b::get, b::force);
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

    /** A pale pine with snow on every bough, {@code h} blocks high. */
    static boolean frosted(Brush b, int h) {
        BlockPos foot = b.at();
        for (int y = 1; y <= h; y++) if (!b.isOpen(foot.above(y))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-2, 2, -2), foot.offset(2, 4, 2))) if (!b.isOpen(p)) return false;
        b.force(foot, Blocks.DIRT.defaultBlockState());
        BlockState needles = TaleBlocks.SNOW_DUSTED_BONSAI_LEAVES.get().defaultBlockState();
        double widest = h > 9 ? 3.4 : 2.7;
        for (int y = b.in(2, 3); y < h; y += 3) {
            double r = Math.max(1.2, widest * (1 - 0.8 * y / h));
            layer(b, foot.above(y), r + 0.3, needles);
            layer(b, foot.above(y + 1), Math.max(1.0, r - 0.9), needles);
            if (y > h * 0.4) layer(b, foot.above(y + 2), 1.0, needles);                                    // toward the tip no trunk shows any more
        }
        for (int y = 1; y < h; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        b.open(foot.above(h), needles);
        b.open(foot.above(h + 1), needles);
        return true;
    }

    static void layer(Brush b, BlockPos c, double r, BlockState leaves) {
        int e = (int) Math.ceil(r);
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d <= r - 0.3 || d <= r + 0.35 && b.chance(0.7)) b.open(c.offset(x, 0, z), leaves);
        }
    }
}

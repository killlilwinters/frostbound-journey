package dev.frostbound.tale.world;

import dev.frostbound.block.HangingDecorBlock;
import dev.frostbound.tale.SleighBellBlock;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** What is left of a tree when its trunk stood where something was built: branches that nothing holds up any more. */
final class Boughs {
    private static final int OUT = 8;

    private Boughs() {}

    /** Takes away every crown in the box that hangs in the air. Whatever leads out of sight is taken to stand on something there.
     *  @param adrift only those that touch nothing at all; otherwise also those whose trunk is gone but which lean on a wall */
    static void prune(Brush b, int x0, int z0, int x1, int z1, int low, int high, boolean adrift, Predicate<BlockState> crown) {
        Set<BlockPos> seen = new HashSet<>();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = low + 1, top = Math.min(high, b.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1); y < top; y++) {
            BlockPos first = new BlockPos(x, y, z);
            if (seen.contains(first) || !b.reach(first) || !crown.test(b.get(first))) continue;
            List<BlockPos> tree = new ArrayList<>(List.of(first));
            seen.add(first);
            boolean held = false, leaves = false;
            for (int i = 0; i < tree.size(); i++) {
                BlockPos at = tree.get(i);
                BlockState under = b.get(at.below());
                held |= b.get(at).is(BlockTags.LOGS) && FeatureUtil.isGround(under) && !crown.test(under);
                leaves |= FeatureUtil.isFoliage(b.get(at));
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                    if (seen.contains(q)) continue;
                    BlockState near = b.get(q);
                    if (!crown.test(near)) {
                        held |= adrift && !FeatureUtil.isOpen(near) && !hangs(near) && !(near.getBlock() instanceof SnowLayerBlock);
                        continue;
                    }
                    if (q.getX() < x0 - OUT || q.getX() > x1 + OUT || q.getZ() < z0 - OUT || q.getZ() > z1 + OUT || q.getY() < low || q.getY() > high || !b.reach(q)) {
                        held = true;
                        continue;
                    }
                    BlockPos next = q.immutable();
                    seen.add(next);
                    tree.add(next);
                }
            }
            if (held || !leaves && !adrift) continue;
            for (BlockPos q : tree) {
                b.force(q, Brush.AIR);
                if (b.get(q.above()).getBlock() instanceof SnowLayerBlock) b.force(q.above(), Brush.AIR);
            }
            for (BlockPos q : tree) for (BlockPos p = q.below(); hangs(b.get(p)); p = p.below()) b.force(p, Brush.AIR);
        }
    }

    private static boolean hangs(BlockState s) {
        return s.getBlock() instanceof ChainBlock || s.getBlock() instanceof LanternBlock || s.getBlock() instanceof SleighBellBlock || s.getBlock() instanceof HangingDecorBlock;
    }
}

package dev.frostbound.tale.world;

import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.TaleBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A crown hangs on its trunk: it stands as long as that stands, and no longer. */
final class CrownTests {
    private static final int X = 9000, Z = 10400;

    private static int leaves(GameTestHelper t, int x, int z) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(x - 1, 4, z - 1, x + 1, 6, z + 1)) if (t.getBlockState(p).is(TaleBlocks.FROSTED_BIRCH_LEAVES)) n++;
        return n;
    }

    /** Two trees with our own leaves and a hedge at the trunk of the first. */
    static void felled(GameTestHelper t) {
        BlockState leaf = TaleBlocks.FROSTED_BIRCH_LEAVES.get().defaultBlockState();
        for (int at : new int[]{4, 11}) {
            t.setBlock(new BlockPos(at, 0, at), Blocks.DIRT);
            for (BlockPos p : BlockPos.betweenClosed(at - 1, 4, at - 1, at + 1, 6, at + 1)) t.setBlock(p, leaf);
            for (int y = 1; y < 6; y++) t.setBlock(new BlockPos(at, y, at), TaleBlocks.SILVER_BIRCH_LOG.get());
        }
        for (int x = 5; x < 8; x++) t.setBlock(new BlockPos(x, 1, 4), leaf.setValue(DecorLeavesBlock.PERSISTENT, true));
        int whole = leaves(t, 11, 11);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(3, 1, 2))));
        player.gameMode.destroyBlock(t.absolutePos(new BlockPos(4, 1, 4)));
        t.startSequence()
            .thenExecuteAfter(100, () -> t.assertTrue(leaves(t, 4, 4) == whole, "One log is gone, four are left, and the crown withers"))
            .thenExecute(() -> { for (int y = 2; y < 6; y++) player.gameMode.destroyBlock(t.absolutePos(new BlockPos(4, y, 4))); })
            .thenExecuteAfter(20, () -> t.assertTrue(leaves(t, 4, 4) > whole / 2, "The crown vanishes at one stroke"))
            .thenExecuteAfter(1500, () -> {
                t.assertTrue(leaves(t, 4, 4) == 0, leaves(t, 4, 4) + " leaves hang in the air");
                t.assertTrue(leaves(t, 11, 11) == whole, "The neighbor withers with it");
                for (int x = 5; x < 8; x++) t.assertTrue(t.getBlockState(new BlockPos(x, 1, 4)).is(TaleBlocks.FROSTED_BIRCH_LEAVES), "The hedge is gone");
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    private static List<BlockPos> find(ServerLevel level, net.minecraft.tags.TagKey<Block> what) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(X - 12, ParishTests.GROUND + 1, Z - 12, X + 12, ParishTests.GROUND + 38, Z + 12)) if (level.getBlockState(p).is(what)) all.add(p.immutable());
        return all;
    }

    /** Needles of the fir alone, without the hedge beside it. */
    private static List<BlockPos> needles(ServerLevel level) {
        return find(level, BlockTags.LEAVES).stream().filter(p -> p.getX() < X + 9).toList();
    }

    /** Firs that have just grown carry the right numbers, and those that grew before they had any get them when they are felled. */
    static void firs(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ParishTests.held(level, X, Z, true);
        ServerPlayer[] player = new ServerPlayer[1];
        BlockPos foot = new BlockPos(X, ParishTests.GROUND, Z);
        t.startSequence().thenIdle(25).thenWaitUntil(() -> ParishTests.awake(t, X, Z)).thenExecute(() -> {
            List<String> faults = new ArrayList<>();
            for (int k = 0; k < 120; k++) {
                ParishTests.plate(level, X, Z);
                Brush b = new Brush(level, level.getRandom(), foot);
                boolean old = k % 2 == 0;
                if (!(old ? Firs.ancient(b) : Firs.dark(b))) faults.add("fir " + k + " does not grow");
                b.finish();
                int bad = 0;
                for (BlockPos p : find(level, BlockTags.LEAVES)) if (level.getBlockState(p).getValue(LeavesBlock.PERSISTENT) || level.getBlockState(p).getValue(LeavesBlock.DISTANCE) > 6) bad++;
                if (bad > 0) faults.add("fir " + k + (old ? " (old)" : "") + " has " + bad + " needles that never fall or fall at once");
            }
            t.assertTrue(faults.isEmpty(), String.join("; ", faults));
            // one from a world of before
            player[0] = CitadelTests.fighter(t, new Vec3(X + 14, ParishTests.GROUND + 1, Z));
            for (BlockPos p : find(level, BlockTags.LEAVES)) level.setBlock(p, Firs.SPRUCE, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            // with a lone needle that touches the tip only with an edge
            BlockPos tip = needles(level).stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
            level.setBlock(tip.offset(1, 1, 0), Firs.SPRUCE, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            // snow has fallen on it since
            for (BlockPos p : needles(level)) if (level.getBlockState(p.above()).isAir()) level.setBlockAndUpdate(p.above(), Blocks.SNOW.defaultBlockState());
            // and somebody has planted a hedge at a post
            level.setBlockAndUpdate(new BlockPos(X + 10, ParishTests.GROUND + 1, Z), Blocks.SPRUCE_LOG.defaultBlockState());
            for (int z = -10; z <= 10; z++) for (int y = 1; y < 3; y++) if (z != 0) level.setBlockAndUpdate(new BlockPos(X + 10, ParishTests.GROUND + y, Z + z), Firs.SPRUCE);
        }).thenExecuteAfter(30, () -> {
            t.assertTrue(find(level, BlockTags.LEAVES).stream().allMatch(p -> level.getBlockState(p).getValue(LeavesBlock.PERSISTENT)), "It begins to wither by itself");
            t.assertTrue(needles(level).stream().anyMatch(p -> level.getBlockState(p).getValue(LeavesBlock.DISTANCE) < 7), "The snow has not made the game count anew, so this shows nothing");
            // only the trunk and the post: the branches have to come down by themselves
            for (BlockPos p : find(level, BlockTags.LOGS)) if (level.getBlockState(p).getValueOrElse(RotatedPillarBlock.AXIS, Direction.Axis.Y) == Direction.Axis.Y) player[0].gameMode.destroyBlock(p);
            t.assertTrue(find(level, BlockTags.LOGS).isEmpty(), "It cannot be felled, or leaves its branches in the air: " + find(level, BlockTags.LOGS));
        }).thenExecuteAfter(60, () -> {
            List<BlockPos> all = needles(level);
            long stay = all.stream().filter(p -> level.getBlockState(p).getValue(LeavesBlock.PERSISTENT) || level.getBlockState(p).getValue(LeavesBlock.DISTANCE) < 7).count();
            t.assertTrue(all.size() > 40 && stay == 0, stay + " of " + all.size() + " needles stay without a trunk");
            long hedge = find(level, BlockTags.LEAVES).stream().filter(p -> p.getX() == X + 10 && level.getBlockState(p).getValue(LeavesBlock.PERSISTENT)).count();
            t.assertTrue(hedge == 40, "Of the 40 leaves of the hedge only " + hedge + " stay");
            CitadelTests.leave(player[0]);
            ParishTests.plate(level, X, Z);
            ParishTests.held(level, X, Z, false);
        }).thenSucceed();
    }

    private CrownTests() {}
}

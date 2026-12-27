package dev.frostbound.tale.world;

import dev.frostbound.worldgen.feature.FeatureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** What the builders of the towns leave behind when one of them builds against the work of another. */
final class HelperTests {
    private HelperTests() {}

    static void helpers(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(1, 2, 1));
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(8, 4, 2))) level.setBlock(p, (p.getY() < at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);

        // a fence that was here first notices a post of the next builder, and lets go again when it is taken away
        brush(level, at, b -> b.force(at, Blocks.SPRUCE_FENCE.defaultBlockState()));
        brush(level, at, b -> b.force(at.east(), Blocks.SPRUCE_LOG.defaultBlockState()));
        t.assertTrue(level.getBlockState(at).getValue(CrossCollisionBlock.EAST), "the fence does not join the post that came later");
        brush(level, at, b -> b.force(at.east(), Brush.AIR));
        t.assertTrue(!level.getBlockState(at).getValue(CrossCollisionBlock.EAST), "the fence still reaches for a post that is gone");

        // a chest under a whole block becomes a barrel with the same things in it; one with a free lid stays
        BlockPos shut = at.east(4), free = at.east(6);
        brush(level, at, b -> {
            for (BlockPos p : new BlockPos[] {shut, free}) {
                b.force(p, Blocks.CHEST.defaultBlockState());
                b.stock(p, "parish_cellar");
            }
            b.force(shut.above(), Blocks.WOOL.pick(DyeColor.RED).defaultBlockState());
        });
        t.assertTrue(level.getBlockState(shut).is(Blocks.BARREL) && level.getBlockState(free).is(Blocks.CHEST), level.getBlockState(shut) + " and " + level.getBlockState(free));
        t.assertTrue(level.getBlockEntity(shut) instanceof RandomizableContainerBlockEntity box && box.getLootTable() != null && box.getLootTable().identifier().getPath().endsWith("parish_cellar"), "the barrel is empty");

        // no snow stays in the air over a block that is taken away
        BlockPos under = at.south(2).east();
        FeatureUtil.set(level, under, Blocks.STONE.defaultBlockState());
        FeatureUtil.set(level, under.above(), Blocks.SNOW.defaultBlockState());
        FeatureUtil.set(level, under, Brush.AIR);
        t.assertTrue(level.getBlockState(under.above()).isAir(), "snow in the air");

        // a wide shape fits into the three chunks that may be written, wherever in its chunk it starts
        for (int x = -32; x < 32; x++) for (int half = 0; half <= 23; half++) {
            int moved = FeatureUtil.inside(new BlockPos(x, 70, 5), Direction.Axis.X, -half, half).getX(), first = (x & ~15) - 16;
            t.assertTrue(moved - half >= first && moved + half <= first + 47, x + " with " + half + " on both sides goes to " + moved);
        }
        t.succeed();
    }

    private static void brush(ServerLevel level, BlockPos at, java.util.function.Consumer<Brush> work) {
        Brush b = new Brush(level, RandomSource.create(5), at);
        work.accept(b);
        b.finish();
    }
}

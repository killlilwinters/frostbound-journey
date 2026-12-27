package dev.frostbound.wild.candycane;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/candy_cane_canyon.py as well. */
public final class CandyCaneTrials {
    private CandyCaneTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_candycane_crane", () -> CandyCaneTrials::crane);
        tests.register("wild_candycane_crane_no_way", () -> CandyCaneTrials::craneNoWay);
    }

    /** It walks round a wall to the syrup, and nothing of the scene begins before it is there. */
    private static void crane(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(11, 1, 7), ModBlocks.CHERRY_SYRUP_ICE.get());
        for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        CaneCrane crane = t.spawn(CandyCaneLife.CANE_CRANE.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crane.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(crane.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> {
                t.assertTrue(crane.acts().busy(), "It is still on its way");
                t.assertTrue(crane.acts().is(CaneCrane.STAND) && t.getLevel().getBlockState(crane.getOnPos()).is(ModBlocks.CHERRY_SYRUP_ICE), "It began at " + t.relativePos(crane.blockPosition()).toShortString());
            })
            .thenWaitUntil(() -> t.assertTrue(crane.acts().is(CaneCrane.TUG), "It never gets stuck"))
            .thenWaitUntil(() -> t.assertTrue(crane.acts().is(CaneCrane.LOOK), "It never comes off"))
            .thenWaitUntil(() -> t.assertTrue(!crane.acts().busy(), "It never gets up again"))
            .thenSucceed();
    }

    /** Syrup behind glass all round: it does not even try. */
    private static void craneNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(10, 1, 7), ModBlocks.CHERRY_SYRUP_ICE.get());
        for (int x = 9; x <= 11; x++) for (int z = 6; z <= 8; z++) for (int y = 2; y <= 5; y++) if (x != 10 || z != 7) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        CaneCrane crane = t.spawn(CandyCaneLife.CANE_CRANE.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crane.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(crane.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(crane.acts().busy() || crane.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }
}

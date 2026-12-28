package dev.frostbound.wild.candycane;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/candy_cane_canyon.py as well. */
public final class CandyCaneTrials {
    private CandyCaneTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_candycane_crane", () -> CandyCaneTrials::crane);
        tests.register("wild_candycane_crane_no_way", () -> CandyCaneTrials::craneNoWay);
        tests.register("wild_candycane_crook_catches", () -> CandyCaneTrials::catches);
        tests.register("wild_candycane_crook_sticks", () -> CandyCaneTrials::sticks);
        tests.register("wild_candycane_crook_misses", () -> CandyCaneTrials::misses);
        tests.register("wild_candycane_crook_let_go", () -> CandyCaneTrials::letGo);
        tests.register("wild_candycane_crook_dies", () -> CandyCaneTrials::dies);
        tests.register("wild_candycane_crook_ledge", () -> CandyCaneTrials::ledge);
        tests.register("wild_candycane_crane_syrup_gone", () -> CandyCaneTrials::craneSyrupGone);
        tests.register("wild_candycane_crook_second", () -> CandyCaneTrials::second);
        tests.register("wild_candycane_crook_ledge_syrup", () -> CandyCaneTrials::ledgeSyrup);
        tests.register("wild_candycane_crook_wall_gone", () -> CandyCaneTrials::wallGone);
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
            .thenExecute(() -> {
                Vec3 off = t.relativeVec(crane.position()).subtract(new Vec3(11.5, 2, 7.5));
                t.assertTrue(off.horizontalDistance() < 0.1 && off.y < 0.1, "Its foot is not in the middle of the syrup but " + off);
            })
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

    // ------------------------------------------------------------------------------------------- the crook
    /** Somebody who goes nowhere of its own accord but can be pushed, and who bears a little more than a pig does. */
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    private static Crookback shepherd(GameTestHelper t, Vec3 at, Pig prey) {
        Crookback one = t.spawn(CandyCaneLife.CROOKBACK.get(), at);
        one.setTarget(prey);
        return one;
    }

    private static GameTestSequence thrown(GameTestHelper t, Crookback shepherd) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(shepherd.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(shepherd.perform(t.getLevel()), "He does not throw it"));
    }

    private static void hangs(GameTestHelper t, Crookback shepherd, Pig pig) { t.assertTrue(shepherd.crook() != null && shepherd.crook().caught().contains(pig), "Nobody hangs on the crook"); }

    /** One is caught, a second one stands beside the way back and is taken along. Both arrive, and it is never too much. */
    private static void catches(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig far = somebody(t, new Vec3(11.5, 2, 7.5)), near = somebody(t, new Vec3(7.5, 2, 6.4));                          // on his left: the crook leaves from his right hand
        Crookback shepherd = shepherd(t, new Vec3(2.5, 2, 7.5), far);
        near.setTarget(shepherd);
        t.onEachTick(() -> {
            for (Pig one : List.of(far, near)) {
                t.assertTrue(one.getHealth() >= 32, "That is too much: " + (40 - one.getHealth()));
                t.assertFalse(one.isInWall(), "Somebody is inside a block");
            }
        });
        thrown(t, shepherd)
            .thenWaitUntil(() -> hangs(t, shepherd, far))
            .thenWaitUntil(() -> hangs(t, shepherd, near))
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.COUNT), "They never arrive"))
            .thenExecute(() -> t.assertTrue(far.distanceTo(shepherd) < 3.4, "It is still far away: " + far.distanceTo(shepherd)))
            .thenWaitUntil(() -> t.assertTrue(far.hasEffect(ModEffects.CHILLED) && near.hasEffect(ModEffects.CHILLED), "They have not been counted"))
            .thenWaitUntil(() -> t.assertTrue(!shepherd.acts().busy() && shepherd.crook() == null, "He is never done"))
            .thenSucceed();
    }

    /** The right thing to do: a step to the side with a wall behind one. Then he has empty hands for a while, and feels everything half as much again. */
    private static void sticks(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(12, y, z), Blocks.STONE);
        Pig pig = somebody(t, new Vec3(10.5, 2, 7.5));
        Crookback shepherd = shepherd(t, new Vec3(3.5, 2, 7.5), pig);
        thrown(t, shepherd)
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.THROW) && shepherd.acts().gone() > Crookback.AIM, "He is still aiming"))
            .thenExecute(() -> pig.setPos(pig.position().add(t.absoluteVec(new Vec3(0, 0, 2.5)).subtract(t.absoluteVec(Vec3.ZERO)))))
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.STUCK) && shepherd.crook() != null && shepherd.crook().isStuck(), "It is not stuck"))
            .thenExecute(() -> {
                float before = shepherd.getHealth();
                shepherd.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - shepherd.getHealth() - 6) < 0.1, "It cost him " + (before - shepherd.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(shepherd.crook() == null && !shepherd.acts().busy(), "He never gets it out"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurt all the same"))
            .thenSucceed();
    }

    /** A step to the side and nothing behind one: it comes back empty. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 8.5));
        Crookback shepherd = shepherd(t, new Vec3(2.2, 2, 2.2), pig);
        thrown(t, shepherd)
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.THROW) && shepherd.acts().gone() > Crookback.AIM, "He is still aiming"))
            .thenExecute(() -> pig.setPos(pig.position().add(t.absoluteVec(new Vec3(-2, 0, 2)).subtract(t.absoluteVec(Vec3.ZERO)))))
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.HAUL), "He does not haul it in"))
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.CATCH), "He does not take it out of the air"))
            .thenWaitUntil(() -> t.assertTrue(shepherd.crook() == null && !shepherd.acts().busy(), "It never comes back"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurt all the same"))
            .thenSucceed();
    }

    /** Three blows on the crook, from whoever is near, and it lets go. */
    private static void letGo(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(11.5, 2, 7.5));
        Crookback shepherd = shepherd(t, new Vec3(2.5, 2, 7.5), pig);
        Player friend = t.makeMockPlayer(GameType.SURVIVAL);
        t.onEachTick(() -> t.assertFalse(shepherd.acts().is(Crookback.COUNT), "He has got somebody after all"));
        thrown(t, shepherd)
            .thenWaitUntil(() -> hangs(t, shepherd, pig))
            .thenIdle(5)
            .thenExecute(() -> {
                for (int k = 0; k < 3; k++) {
                    hangs(t, shepherd, pig);
                    shepherd.crook().hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 1);
                }
                t.assertTrue(shepherd.crook().caught().isEmpty(), "It does not let go");
            })
            .thenWaitUntil(() -> t.assertTrue(shepherd.crook() == null && !shepherd.acts().busy(), "It never comes back"))
            .thenSucceed();
    }

    /** When he dies nobody hangs on anything. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(11.5, 2, 7.5));
        Crookback shepherd = shepherd(t, new Vec3(2.5, 2, 7.5), pig);
        Vec3[] left = {Vec3.ZERO};
        thrown(t, shepherd)
            .thenWaitUntil(() -> hangs(t, shepherd, pig))
            .thenIdle(5)
            .thenExecute(() -> {
                FlungCrook crook = shepherd.crook();
                shepherd.kill(t.getLevel());
                t.assertTrue(crook.isRemoved(), "The crook is still there");
            })
            .thenIdle(15)
            .thenExecute(() -> left[0] = pig.position())
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(pig.position().distanceTo(left[0]) < 0.05, "Something still pulls"))
            .thenSucceed();
    }

    /** Between him and his victim the ground is missing: he lets it go before it falls. */
    private static void ledge(GameTestHelper t) { ledge(t, Blocks.SNOW_BLOCK); }

    private static void ledge(GameTestHelper t, Block of) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, x < 6 || x > 7 ? 2 : 0, z), x < 6 || x > 7 ? of : Blocks.AIR);
        Pig pig = somebody(t, new Vec3(11.5, 3, 7.5));
        Crookback shepherd = shepherd(t, new Vec3(3.5, 3, 7.5), pig);
        double floor = pig.getY();
        t.onEachTick(() -> t.assertTrue(pig.getY() > floor - 0.5, "It has fallen"));
        thrown(t, shepherd)
            .thenWaitUntil(() -> hangs(t, shepherd, pig))
            .thenWaitUntil(() -> t.assertTrue(shepherd.crook() == null || shepherd.crook().caught().isEmpty(), "He does not let go"))
            .thenExecute(() -> t.assertFalse(shepherd.acts().is(Crookback.COUNT), "It came across"))
            .thenIdle(30)
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- what it takes is taken away
    /** The syrup is dug away while its foot is frozen to it. */
    private static void craneSyrupGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(9, 1, 7), ModBlocks.CHERRY_SYRUP_ICE.get());
        CaneCrane crane = t.spawn(CandyCaneLife.CANE_CRANE.get(), new BlockPos(4, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crane.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(crane.perform(t.getLevel()), "It does not find the syrup"))
            .thenWaitUntil(() -> t.assertTrue(crane.acts().is(CaneCrane.TUG), "It never gets stuck"))
            .thenExecute(() -> t.setBlock(new BlockPos(9, 1, 7), Blocks.SNOW_BLOCK))
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(crane.acts().busy(), "It is stuck to nothing"))
            .thenSucceed();
    }

    /** Two hang on it, and between the second one and the crook the ground is missing. That one is let go before it falls, and the first one is hauled in all the same. */
    private static void second(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 2, z), Blocks.SNOW_BLOCK);
        Pig far = somebody(t, new Vec3(11.5, 3, 7.5)), near = somebody(t, new Vec3(7.5, 3, 6.4));
        Crookback shepherd = shepherd(t, new Vec3(2.5, 3, 7.5), far);
        near.setTarget(shepherd);
        double floor = near.getY();
        t.onEachTick(() -> t.assertTrue(near.getY() > floor - 0.5 && far.getY() > floor - 0.5, "Somebody has fallen"));
        thrown(t, shepherd)
            .thenWaitUntil(() -> {
                hangs(t, shepherd, far);
                hangs(t, shepherd, near);
            })
            .thenExecute(() -> {
                for (int x = 1; x < 14; x++) for (int z = 5; z <= 6; z++) for (int y = 0; y <= 2; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                near.setPos(t.absoluteVec(new Vec3(t.relativeVec(shepherd.crook().position()).x + 0.2, 3, 5)));
            })
            .thenIdle(3)
            .thenExecute(() -> {
                hangs(t, shepherd, far);
                t.assertFalse(shepherd.crook().caught().contains(near), "He does not let it go");
            })
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.COUNT), "The other one never arrives"))
            .thenSucceed();
    }

    /** On frozen syrup one slides. He stops them before he lets them go. */
    private static void ledgeSyrup(GameTestHelper t) { ledge(t, ModBlocks.CHERRY_SYRUP_ICE.get()); }

    /** The wall it is stuck in is taken away: then it is not stuck. */
    private static void wallGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(12, y, z), Blocks.STONE);
        Pig pig = somebody(t, new Vec3(10.5, 2, 7.5));
        Crookback shepherd = shepherd(t, new Vec3(3.5, 2, 7.5), pig);
        thrown(t, shepherd)
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.THROW) && shepherd.acts().gone() > Crookback.AIM, "He is still aiming"))
            .thenExecute(() -> pig.setPos(pig.position().add(t.absoluteVec(new Vec3(0, 0, 2.5)).subtract(t.absoluteVec(Vec3.ZERO)))))
            .thenWaitUntil(() -> t.assertTrue(shepherd.acts().is(Crookback.STUCK) && shepherd.crook() != null && shepherd.crook().isStuck(), "It is not stuck"))
            .thenExecute(() -> { for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(12, y, z), Blocks.AIR); })
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!shepherd.acts().is(Crookback.STUCK) && (shepherd.crook() == null || !shepherd.crook().isStuck()), "It is stuck in the air"))
            .thenWaitUntil(() -> t.assertTrue(shepherd.crook() == null, "It never comes back"))
            .thenSucceed();
    }
}

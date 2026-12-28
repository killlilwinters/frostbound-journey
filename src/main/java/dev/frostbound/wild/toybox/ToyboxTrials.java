package dev.frostbound.wild.toybox;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/frozen_toybox_valley.py as well. */
public final class ToyboxTrials {
    /** Whoever has only just joined cannot be hurt for three seconds. A blow that misses them would prove nothing. */
    private static final int FRESH = 70;

    private ToyboxTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_toybox_duck", () -> ToyboxTrials::duck);
        tests.register("wild_toybox_duck_no_way", () -> ToyboxTrials::duckNoWay);
        tests.register("wild_toybox_tune", () -> ToyboxTrials::tune);
        tests.register("wild_toybox_still", () -> ToyboxTrials::still);
        tests.register("wild_toybox_spring", () -> ToyboxTrials::spring);
        tests.register("wild_toybox_aside", () -> ToyboxTrials::aside);
        tests.register("wild_toybox_wall", () -> ToyboxTrials::behindWall);
        tests.register("wild_toybox_unwound", () -> ToyboxTrials::unwound);
        tests.register("wild_toybox_back_under", () -> ToyboxTrials::backUnder);
    }

    private static ServerPlayer fighter(GameTestHelper t, double x, double z) { return CitadelTests.fighter(t, t.absoluteVec(new Vec3(x, 2, z))); }

    private static void put(GameTestHelper t, ServerPlayer who, double x, double z) {
        Vec3 at = t.absoluteVec(new Vec3(x, 2, z));
        who.setPos(at.x, at.y, at.z);
    }

    private static DriftJack jack(GameTestHelper t, int x, int z) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        return t.spawn(ToyboxLife.JACK_IN_THE_DRIFT.get(), new BlockPos(x, 2, z));
    }

    /** She walks round a wall to where the run begins, and it is a straight one. Close beside it stands another wall: whoever does not start in the middle gets caught on it. */
    private static void duck(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z < 14; z++) {
            t.setBlock(new BlockPos(11, 1, z), Blocks.PACKED_ICE);
            for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(12, y, z), Blocks.STONE);
        }
        for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        PullAlongDuck duck = t.spawn(ToyboxLife.PULL_ALONG_DUCK.get(), new BlockPos(3, 2, 7));
        Vec3[] from = {null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(duck.onGround() && duck.perform(t.getLevel()), "She finds nowhere to run"))
            .thenWaitUntil(() -> t.assertTrue(duck.acts().is(PullAlongDuck.COUNT), "She is still on her way"))
            .thenWaitUntil(() -> t.assertTrue(duck.acts().is(PullAlongDuck.DASH), "She counts and counts"))        // until then she still shuffles into the middle of the run
            .thenExecute(() -> from[0] = duck.position())
            .thenWaitUntil(() -> t.assertTrue(duck.acts().is(PullAlongDuck.PILEUP), "Nobody runs into anybody: " + duck.acts().now()))
            .thenExecute(() -> {
                Vec3 ran = duck.position().subtract(from[0]);
                t.assertTrue(ran.horizontalDistance() > 4.5 && Math.min(Math.abs(ran.x), Math.abs(ran.z)) < 0.2, "She has run " + ran);
                t.assertTrue(t.getLevel().noCollision(duck), "She has run into something");
            })
            .thenWaitUntil(() -> t.assertTrue(duck.acts().is(PullAlongDuck.SORT), "They stay in a heap"))
            .thenWaitUntil(() -> t.assertFalse(duck.acts().busy(), "It never ends"))
            .thenSucceed();
    }

    /** Between four walls there is no run. */
    private static void duckNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int k = 3; k <= 11; k++) for (int y = 2; y <= 4; y++) {
            for (int side : new int[] {3, 11}) {
                t.setBlock(new BlockPos(k, y, side), Blocks.GLASS);
                t.setBlock(new BlockPos(side, y, k), Blocks.GLASS);
            }
        }
        PullAlongDuck duck = t.spawn(ToyboxLife.PULL_ALONG_DUCK.get(), new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(duck.onGround(), "She hangs in the air"))
            .thenExecute(() -> t.assertFalse(duck.perform(t.getLevel()), "She thinks she can roll through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(duck.acts().busy() || duck.errand().busy(), "She runs all the same"))
            .thenSucceed();
    }

    /** Somebody walks up and down beside it until it has played to the end. */
    private static void tune(GameTestHelper t) {
        DriftJack jack = jack(t, 4, 7);
        ServerPlayer walks = fighter(t, 8.5, 5.5);
        int[] n = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenExecute(() -> t.assertTrue(jack.getBbHeight() < 1, "It lies there " + jack.getBbHeight() + " blocks high"))
            .thenWaitUntil(() -> {
                n[0]++;
                put(t, walks, 8.5, 5.5 + Math.abs(n[0] % 40 - 20) * 0.2);
                t.assertTrue(jack.acts().is(DriftJack.HUSH), "After " + n[0] + " steps it has played " + jack.tune() + " notes");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.POP), "It does not spring"))
            .thenWaitUntil(() -> t.assertTrue(!jack.acts().busy() && jack.getBbHeight() > 2, "It does not stay out"))
            .thenExecute(() -> CitadelTests.leave(walks))
            .thenSucceed();
    }

    /** Whoever stops hears the tune stop, and it runs back. Whoever goes on tiptoe never hears it. */
    private static void still(GameTestHelper t) {
        DriftJack jack = jack(t, 4, 7);
        ServerPlayer walks = fighter(t, 8.5, 5.5);
        int[] n = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenWaitUntil(() -> {
                n[0]++;
                put(t, walks, 8.5, 5.5 + Math.abs(n[0] % 40 - 20) * 0.2);
                t.assertTrue(jack.tune() >= 5, "It hears nothing");
            })
            .thenIdle(8)
            .thenExecute(() -> n[0] = jack.tune())
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(jack.tune() == n[0], "It plays on by itself: " + jack.tune() + " after " + n[0]))
            .thenWaitUntil(() -> t.assertTrue(jack.tune() == 0, "It does not run back"))
            .thenExecute(() -> walks.setShiftKeyDown(true))
            .thenExecuteFor(60, () -> put(t, walks, 8.5, 5.5 + Math.abs(n[0]++ % 40 - 20) * 0.08))
            .thenExecute(() -> {
                t.assertTrue(jack.tune() == 0 && jack.acts().is(DriftJack.SHUT), "It hears tiptoes: " + jack.tune());
                CitadelTests.leave(walks);
            })
            .thenSucceed();
    }

    private static boolean thrown(ServerPlayer who) { return who.hasEffect(MobEffects.SLOW_FALLING); }

    private static void spring(GameTestHelper t) {
        DriftJack jack = jack(t, 3, 7);
        ServerPlayer stands = fighter(t, 8.5, 7.5), beside = fighter(t, 8.5, 10.5);
        float[] yaw = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenIdle(FRESH)
            .thenExecute(() -> {
                jack.setTarget(stands);
                t.assertTrue(jack.perform(t.getLevel()), "It does not want to");
            })
            .thenExecute(() -> yaw[0] = jack.getYRot())
            .thenExecuteFor(22, () -> {
                float turned = Math.abs(Mth.wrapDegrees(jack.getYRot() - yaw[0]));
                yaw[0] = jack.getYRot();
                t.assertTrue(turned <= DriftJack.TURNS + 1, "It jumps round by " + turned + " degrees");
                t.assertFalse(thrown(stands), "It gives nobody time");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.POP) && jack.acts().gone() > 6, "It does not spring"))
            .thenExecute(() -> {
                t.assertTrue(thrown(stands), "It misses whoever stands there");
                t.assertFalse(thrown(beside), "It hits somebody three blocks aside");
                CitadelTests.leave(stands);
                CitadelTests.leave(beside);
            })
            .thenSucceed();
    }

    /** When the tune has ended it has made up its mind: a step aside is enough. */
    private static void aside(GameTestHelper t) {
        DriftJack jack = jack(t, 3, 7);
        ServerPlayer steps = fighter(t, 8.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenIdle(FRESH)
            .thenExecute(() -> {
                jack.setTarget(steps);
                t.assertTrue(jack.perform(t.getLevel()), "It does not want to");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.HUSH) && jack.acts().gone() >= 12, "It is not silent"))
            .thenExecute(() -> put(t, steps, 8.5, 9.3))
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.POP) && jack.acts().gone() > 6, "It does not spring"))
            .thenExecute(() -> {
                t.assertFalse(thrown(steps), "It hits whoever has stepped aside");
                CitadelTests.leave(steps);
            })
            .thenSucceed();
    }

    private static void behindWall(GameTestHelper t) {
        DriftJack jack = jack(t, 3, 7);
        for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        ServerPlayer hides = fighter(t, 8, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenIdle(FRESH)
            .thenExecute(() -> {
                jack.setTarget(hides);
                t.assertTrue(jack.perform(t.getLevel()), "It does not want to");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.POP) && jack.acts().gone() > 6, "It does not spring"))
            .thenExecute(() -> {
                t.assertFalse(thrown(hides), "It goes through a wall");
                t.assertTrue(jack.sprung() < 2.6, "The spring goes on for " + jack.sprung() + " blocks behind the wall");
                CitadelTests.leave(hides);
            })
            .thenSucceed();
    }

    /** Three times back, and it hangs over the rim. Afterward it lies down again. */
    private static void unwound(GameTestHelper t) {
        DriftJack jack = jack(t, 7, 7);
        ServerPlayer hand = fighter(t, 9, 7.5);
        hand.setShiftKeyDown(true);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenExecute(() -> { for (int k = 0; k < 3; k++) t.assertTrue(jack.mobInteract(hand, InteractionHand.MAIN_HAND).consumesAction(), "The crank does not turn"); })
            .thenExecute(() -> t.assertTrue(jack.acts().is(DriftJack.LIMP), "There is still a spring in it"))
            .thenExecute(() -> t.assertTrue(jack.back() == 3, "The crank has moved " + jack.back() + " times"))
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(thrown(hand), "It springs all the same"))
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down again"))
            .thenExecute(() -> CitadelTests.leave(hand))
            .thenSucceed();
    }

    /** Ten seconds it hops after people, no longer, also when somebody stays within its reach all the time. */
    private static void backUnder(GameTestHelper t) {
        DriftJack jack = jack(t, 7, 7);
        ServerPlayer stays = fighter(t, 10.5, 7.5);
        int[] out = {0, 0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.SHUT), "It does not lie down"))
            .thenIdle(FRESH)
            .thenExecute(() -> {
                jack.setTarget(stays);
                t.assertTrue(jack.perform(t.getLevel()), "It does not want to");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(DriftJack.POP), "It does not spring"))
            .thenWaitUntil(() -> {
                put(t, stays, jack.getX() - t.absolutePos(BlockPos.ZERO).getX() + 2, jack.getZ() - t.absolutePos(BlockPos.ZERO).getZ());
                out[0]++;
                if (jack.acts().is(DriftJack.HOP) || jack.acts().is(DriftJack.LASH)) out[1]++;
                t.assertTrue(jack.acts().is(DriftJack.SHUTTING), "It is still out after " + out[0] + " ticks");
            })
            .thenExecute(() -> {
                t.assertTrue(out[0] < 280, "It has been out for " + out[0] + " ticks");
                t.assertTrue(out[1] > 20, "It does nothing out there");
                CitadelTests.leave(stays);
            })
            .thenSucceed();
    }
}

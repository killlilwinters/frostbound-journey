package dev.frostbound.wild.clockwork;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/clockwork_frostwood_gorge.py as well. */
public final class ClockworkTrials {
    private ClockworkTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_clockwork_hare", () -> ClockworkTrials::hare);
        tests.register("wild_clockwork_hare_alone", () -> ClockworkTrials::hareAlone);
        tests.register("wild_clockwork_hare_by_hand", () -> ClockworkTrials::hareByHand);
        tests.register("wild_clockwork_hours", () -> ClockworkTrials::hours);
        tests.register("wild_clockwork_hours_let_go", () -> ClockworkTrials::hoursLetGo);
        tests.register("wild_clockwork_beat", () -> ClockworkTrials::beat);
    }

    private static ServerPlayer fighter(GameTestHelper t, double x, double y, double z) { return CitadelTests.fighter(t, t.absoluteVec(new Vec3(x, y, z))); }

    private static void wall(GameTestHelper t, Block of, int x, int from, int to) { for (int z = from; z <= to; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), of); }

    private static void cell(GameTestHelper t, BlockPos round) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 3; y++) if (x != 0 || z != 0 || y == 3) t.setBlock(round.offset(x, y, z), Blocks.GLASS);
    }

    /** One runs down; the other walks round a wall to it, and only when it is there does it turn the key. Then it is the other way round. */
    private static void hare(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        wall(t, Blocks.STONE, 8, 4, 10);
        WindUpHare one = t.spawn(ClockworkLife.WIND_UP_HARE.get(), new BlockPos(4, 2, 7)), two = t.spawn(ClockworkLife.WIND_UP_HARE.get(), new BlockPos(11, 2, 7));
        double[] high = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no room for three hops"))
            .thenWaitUntil(() -> {
                high[0] = Math.max(high[0], one.getY() - t.absolutePos(BlockPos.ZERO).getY() - 2);
                t.assertTrue(one.acts().is(WindUpHare.STUCK), "It does not run down");
            })
            .thenExecute(() -> t.assertTrue(high[0] > 0.15, "It hops only " + high[0] + " blocks high"))
            .thenWaitUntil(() -> {
                t.assertTrue(one.acts().is(WindUpHare.WOUND), "Nobody winds it up: the other is at " + t.relativePos(two.blockPosition()).toShortString());
                t.assertTrue(two.acts().is(WindUpHare.WIND) && two.distanceTo(one) < 2, "It is wound up from " + two.distanceTo(one) + " blocks away");
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(WindUpHare.SPRING), "It does not jump: " + one.acts().now()))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(two.acts().is(WindUpHare.SPENT), "The helper has not run down: " + two.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(WindUpHare.REWOUND) && one.acts().is(WindUpHare.WIND) && two.distanceTo(one) < 2, "The favor is not returned: " + one.acts().now() + ", " + two.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(WindUpHare.CHEER) && two.acts().is(WindUpHare.BOUND), "Nobody is glad: " + one.acts().now() + ", " + two.acts().now()))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy() || two.acts().busy(), "It never ends"))
            .thenSucceed();
    }

    /** The other sits behind glass: it does not try. And in a hole there is no room to begin at all. */
    private static void hareAlone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos shut = new BlockPos(11, 2, 11);
        cell(t, shut);
        WindUpHare one = t.spawn(ClockworkLife.WIND_UP_HARE.get(), new BlockPos(5, 2, 5)), two = t.spawn(ClockworkLife.WIND_UP_HARE.get(), shut);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertFalse(two.perform(t.getLevel()), "It thinks it can hop through glass"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no room for three hops"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(WindUpHare.STUCK), "It does not run down"))
            .thenIdle(120)
            .thenExecute(() -> t.assertTrue(one.acts().is(WindUpHare.STUCK) && !two.acts().busy() && !two.errand().busy(), "Something happens all the same: " + one.acts().now() + ", " + two.acts().now()))
            .thenSucceed();
    }

    private static void hareByHand(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        WindUpHare hare = t.spawn(ClockworkLife.WIND_UP_HARE.get(), new BlockPos(7, 2, 7));
        ServerPlayer hand = fighter(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hare.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(hare.perform(t.getLevel()), "It finds no room for three hops"))
            .thenWaitUntil(() -> t.assertTrue(hare.acts().is(WindUpHare.STUCK), "It does not run down"))
            .thenExecute(() -> t.assertTrue(hare.mobInteract(hand, InteractionHand.MAIN_HAND).consumesAction() && hare.acts().is(WindUpHare.WOUND), "The key does not turn"))
            .thenWaitUntil(() -> t.assertTrue(hare.acts().is(WindUpHare.SPRING), "It does not jump"))
            .thenWaitUntil(() -> t.assertFalse(hare.acts().busy(), "It never ends"))
            .thenExecute(() -> CitadelTests.leave(hand))
            .thenSucceed();
    }

    private static boolean held(LivingEntity who) { return who.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(Ringing.BETWEEN_BEATS); }

    /** Whoever stands there is met and can only move on the beat; whoever is in the air is not, and nobody behind a wall. */
    private static void hours(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        wall(t, Blocks.STONE, 4, 1, 13);
        FrozenJack jack = t.spawn(ClockworkLife.FROZEN_JACK.get(), new BlockPos(8, 2, 7));
        ServerPlayer stands = fighter(t, 12.5, 2, 7.5), jumps = fighter(t, 8.5, 2.9, 11.5), hides = fighter(t, 2.5, 2, 7.5);
        jumps.setNoGravity(true);
        List<String> faults = new ArrayList<>();
        boolean[] seen = new boolean[2];
        boolean[] looked = {false};
        float[] yaw = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.onGround(), "He hangs in the air"))
            .thenExecute(() -> jack.setNoAi(true))                                                                 // or he begins by himself while everybody is still waiting
            .thenIdle(70)                                                                                         // whoever has only just joined cannot be hurt for three seconds
            .thenExecute(() -> {
                jack.setNoAi(false);
                jack.setTarget(stands);
                t.assertTrue(jack.perform(t.getLevel()), "He does not want to");
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(FrozenJack.HOURS), "He misses his beat"))
            .thenExecute(() -> t.assertTrue(jack.acts().gone() < 2 && Math.floorMod(t.getLevel().getGameTime(), FrozenJack.BEAT) < 2, "He begins beside the beat: " + t.getLevel().getGameTime() % FrozenJack.BEAT))
            .thenExecute(() -> yaw[0] = jack.yBodyRot)
            .thenExecuteFor(23, () -> {
                float turned = Math.abs(Mth.wrapDegrees(jack.yBodyRot - yaw[0]));
                yaw[0] = jack.yBodyRot;
                if (turned > 37) faults.add("he jumps round by " + turned + " degrees");
                if (Ringing.rings(stands)) faults.add("He strikes before the third beat");
                LivingEntity meant = jack.getTarget();                                                             // of two who stand equally near he may choose the other one
                if (jack.acts().gone() != FrozenJack.BEAT - 3) return;
                looked[0] = meant != null;
                if (meant == null) return;
                Vec3 to = meant.position().subtract(jack.position());
                float off = Math.abs(Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - jack.yBodyRot));
                if (off > 10) faults.add("he looks " + off + " degrees past " + (meant == stands ? "whoever stands there" : meant == jumps ? "whoever jumps" : "whoever hides"));
            })
            .thenExecuteFor(70, () -> {
                if (Ringing.rings(stands)) seen[held(stands) ? 1 : 0] = true;
                if (Ringing.rings(jumps)) faults.add("the ring reaches whoever is in the air");
                if (Ringing.rings(hides)) faults.add("the ring goes through a wall");
            })
            .thenExecute(() -> {
                t.assertTrue(faults.isEmpty(), String.join(", ", faults));
                t.assertTrue(looked[0], "He turns to nobody");
                t.assertTrue(seen[0] && seen[1], "Whoever stands there is not met, or is not held between two beats: " + seen[0] + " " + seen[1]);
            })
            .thenWaitUntil(() -> t.assertTrue(jack.acts().is(FrozenJack.HEAVE), "The hammer does not freeze fast"))
            .thenExecute(jack::discard)
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertFalse(held(stands), "He is gone, and somebody is still held");
                for (ServerPlayer one : List.of(stands, jumps, hides)) CitadelTests.leave(one);
            })
            .thenSucceed();
    }

    /** It ends with his death, by a friend's hand, and by itself. */
    private static void hoursLetGo(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        FrozenJack jack = t.spawn(ClockworkLife.FROZEN_JACK.get(), new BlockPos(3, 2, 3));
        jack.setNoAi(true);
        ServerPlayer rings = fighter(t, 10.5, 2, 10.5), friend = fighter(t, 11.5, 2, 10.5);
        t.startSequence()
            .thenExecute(() -> Ringing.strike(rings, jack))
            .thenWaitUntil(() -> t.assertTrue(held(rings), "Nobody is held"))
            .thenExecute(() -> friend.interactOn(rings, InteractionHand.MAIN_HAND, Vec3.ZERO))
            .thenExecute(() -> t.assertFalse(held(rings) || Ringing.rings(rings), "A hand does not silence it"))
            .thenExecute(() -> Ringing.strike(rings, jack))
            .thenIdle(4 * FrozenJack.BEAT + 2)
            .thenExecute(() -> t.assertFalse(held(rings) || Ringing.rings(rings), "It does not end"))
            .thenExecute(() -> Ringing.strike(rings, jack))
            .thenWaitUntil(() -> t.assertTrue(held(rings), "Nobody is held the third time"))
            .thenExecute(() -> jack.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertFalse(held(rings) || Ringing.rings(rings), "It outlives him");
                CitadelTests.leave(rings);
                CitadelTests.leave(friend);
            })
            .thenSucceed();
    }

    /** He comes nearer, and between two beats he stands. */
    private static void beat(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        FrozenJack jack = t.spawn(ClockworkLife.FROZEN_JACK.get(), new BlockPos(2, 2, 7));
        ServerPlayer prey = fighter(t, 13, 2, 7.5);
        Vec3[] last = {null, null};
        List<String> faults = new ArrayList<>();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(jack.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                jack.setTarget(prey);
                last[1] = jack.position();
            })
            .thenExecuteFor(48, () -> {
                long phase = Math.floorMod(t.getLevel().getGameTime(), FrozenJack.BEAT);
                if (last[0] != null && phase >= FrozenJack.BEAT - 2 && jack.position().subtract(last[0]).horizontalDistance() > 0.02) faults.add("he walks at " + phase);
                last[0] = jack.position();
            })
            .thenExecute(() -> {
                t.assertTrue(faults.isEmpty(), String.join(", ", faults));
                t.assertTrue(jack.position().distanceTo(last[1]) > 1, "He does not get anywhere: " + jack.position().distanceTo(last[1]));
                CitadelTests.leave(prey);
            })
            .thenSucceed();
    }
}

package dev.frostbound.wild.sleighbell;

import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/sleigh_bell_woods.py as well. */
public final class SleighBellTrials {
    private SleighBellTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_sleighbell_owl", () -> SleighBellTrials::owl);
        tests.register("wild_sleighbell_owl_no_way", () -> SleighBellTrials::owlNoWay);
        tests.register("wild_sleighbell_owl_watched", () -> SleighBellTrials::owlWatched);
        tests.register("wild_sleighbell_hounds", () -> SleighBellTrials::hounds);
        tests.register("wild_sleighbell_hounds_no_way", () -> SleighBellTrials::houndsNoWay);
        tests.register("wild_sleighbell_hounds_jump", () -> SleighBellTrials::houndsJump);
        tests.register("wild_sleighbell_hounds_snag", () -> SleighBellTrials::houndsSnag);
        tests.register("wild_sleighbell_hounds_widow", () -> SleighBellTrials::houndsWidow);
        tests.register("wild_sleighbell_fallen", () -> SleighBellTrials::fallen);
    }

    // ------------------------------------------------------------------------- the owl
    private static ServerPlayer reader(GameTestHelper t, Vec3 at) {
        ServerPlayer one = t.makeMockServerPlayerInLevel();
        one.snapTo(t.absoluteVec(at));
        return one;
    }

    private static void home(GameTestHelper t, ServerPlayer one) { t.getLevel().getServer().getPlayerList().remove(one); }

    /** A wall up to the ceiling with one gap. It flies through the gap and sits down in full view, and nothing begins before that. */
    private static void owl(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 8; y++) if (z < 8 || y > 5) t.setBlock(new BlockPos(4, y, z), Blocks.STONE);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 3.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 3));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(owl.perform(t.getLevel()), "It does not find the way through the gap"))
            .thenWaitUntil(() -> {
                t.assertTrue(owl.acts().busy(), "It is still on its way");
                t.assertTrue(owl.acts().is(PostalOwl.WATCH) && one.hasLineOfSight(owl), "It began where nobody sees it: " + t.relativeVec(owl.position()));
            })
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.OPEN) && owl.onGround(), "It does not open the letter"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.READ), "It does not read it"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.SHOCK), "It is not shocked"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.SEAL), "It does not seal it again"))
            .thenWaitUntil(() -> t.assertFalse(owl.acts().busy(), "It never stops"))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    /** In a cage of glass: it does not even try. */
    private static void owlNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 3; x++) for (int z = 2; z <= 4; z++) for (int y = 2; y <= 4; y++) if (x != 2 || z != 3 || y == 4) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 7.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 3));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(owl.perform(t.getLevel()), "It thinks it can fly through glass"))
            .thenExecute(() -> home(t, one))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(owl.acts().busy() || owl.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody reads along. */
    private static void owlWatched(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 7.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(owl.perform(t.getLevel()), "It does not find a place"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.READ) && owl.acts().gone() > 12, "It does not read"))
            .thenExecute(() -> one.snapTo(owl.position().add(1.2, 0, 0)))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(owl.acts().is(PostalOwl.SHOCK), "It has not noticed: " + owl.acts().now()))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the hounds
    private record Pack(TraceHound a, TraceHound b, Villager one) {
        TraceHound first() { return a.leads() ? a : b; }
        boolean both(dev.frostbound.wild.Act act) { return a.acts().is(act) && b.acts().is(act); }
        String now() { return a.acts().now() + " and " + b.acts().now(); }
    }

    private static Pack pack(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TraceHound a = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(2, 2, 2)), b = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(2, 2, 4));
        a.pair(b);
        Villager one = t.spawn(EntityTypes.VILLAGER, new Vec3(8.5, 2, 9));
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return new Pack(a, b, one);
    }

    private static net.minecraft.gametest.framework.GameTestSequence begin(GameTestHelper t, Pack p) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(p.a.onGround() && p.b.onGround() && p.one.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                p.a.setTarget(p.one);
                p.b.setTarget(p.one);
                t.assertTrue(p.first().perform(t.getLevel()), "They do not find a way to where they begin");
            })
            .thenWaitUntil(() -> {
                t.assertFalse(p.a.acts().is(TraceHound.RUN) || p.b.acts().is(TraceHound.RUN), "One of them runs before the other one is there");
                t.assertTrue(p.both(TraceHound.BRACE), "They do not take their places: " + p.now());
                double apart = p.a.distanceTo(p.b), far = p.a.position().add(p.b.position()).scale(0.5).distanceTo(p.one.position());
                t.assertTrue(apart > 2 && apart < 5 && far > 5, "They begin " + apart + " blocks apart and " + far + " away");
            });
    }

    /** Round a wall to their places, both at once, and whoever stands still is off their feet, once. */
    private static void hounds(GameTestHelper t) {
        Pack p = pack(t);
        for (int y = 2; y <= 4; y++) for (int z = 1; z <= 2; z++) t.setBlock(new BlockPos(4, y, z), Blocks.STONE);
        Vec3 before = p.one.position();
        begin(t, p)
            .thenWaitUntil(() -> t.assertTrue(p.both(TraceHound.RUN), "They do not run: " + p.now()))
            .thenWaitUntil(() -> t.assertTrue(p.one.getHealth() < p.one.getMaxHealth(), "The rope goes through them: " + p.now()))
            .thenWaitUntil(() -> t.assertFalse(p.a.acts().is(TraceHound.RUN) || p.b.acts().is(TraceHound.RUN), "They never stop"))
            .thenExecute(() -> {
                t.assertTrue(p.one.getHealth() >= p.one.getMaxHealth() - 3.6, "It has hit them more than once: " + p.one.getHealth());
                t.assertTrue(p.one.position().distanceTo(before) > 0.8, "They have not been dragged");
                t.assertFalse(p.a.acts().is(TraceHound.STUNNED), "They have got caught on nothing");
            })
            .thenSucceed();
    }

    /** One of them is behind glass: they do not even try, neither of them. */
    private static void houndsNoWay(GameTestHelper t) {
        Pack p = pack(t);
        for (int x = 1; x <= 3; x++) for (int z = 3; z <= 5; z++) for (int y = 2; y <= 3; y++) if (x != 2 || z != 4) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(p.a.onGround() && p.b.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                p.a.setTarget(p.one);
                p.b.setTarget(p.one);
                t.assertFalse(p.first().perform(t.getLevel()), "They think they can walk through glass");
                t.assertFalse(p.a.errand().busy() || p.b.errand().busy(), "One of them sets out all the same");
            })
            .thenSucceed();
    }

    /** Whoever has jumped has the rope under their feet. */
    private static void houndsJump(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenWaitUntil(() -> t.assertTrue(p.both(TraceHound.RUN), "They do not run: " + p.now()))
            .thenExecute(() -> {
                p.one.setNoGravity(true);
                p.one.setDeltaMovement(Vec3.ZERO);
                p.one.snapTo(p.one.position().add(0, 0.8, 0));
            })
            .thenWaitUntil(() -> t.assertFalse(p.a.acts().is(TraceHound.RUN), "They never stop"))
            .thenExecute(() -> t.assertTrue(p.one.getHealth() == p.one.getMaxHealth(), "The rope has hit somebody who was above it"))
            .thenSucceed();
    }

    /** A tree in the way of the rope. */
    private static void houndsSnag(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenWaitUntil(() -> t.assertTrue(p.a.acts().gone() > 14, "They do not wait"))
            .thenExecute(() -> {
                Vec3 middle = t.relativeVec(p.a.position().add(p.b.position()).scale(0.5).lerp(p.one.position(), 0.5));
                for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos((int) middle.x, y, (int) middle.z), Blocks.SPRUCE_LOG);
            })
            .thenWaitUntil(() -> t.assertTrue(p.both(TraceHound.STUNNED), "The rope goes through a tree: " + p.now()))
            .thenExecute(() -> {
                t.assertTrue(p.a.getHealth() < p.a.getMaxHealth() && p.b.getHealth() < p.b.getMaxHealth(), "It does not hurt them");
                t.assertTrue(p.one.getHealth() == p.one.getMaxHealth(), "It has hit somebody behind a tree");
            })
            .thenSucceed();
    }

    /** One dies in the middle of it. Nothing is left of the attack; the other one howls, and takes up with the next one that is alone. */
    private static void houndsWidow(GameTestHelper t) {
        Pack p = pack(t);
        TraceHound[] third = {null};
        begin(t, p)
            .thenExecute(() -> p.a.kill(t.getLevel()))
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(p.b.acts().is(TraceHound.HOWL) && p.b.partner() == null, "It does not howl: " + p.now());
                p.one.discard();
                third[0] = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(11, 2, 11));
            })
            .thenWaitUntil(() -> t.assertTrue(p.b.partner() == third[0] && third[0].partner() == p.b, "It stays alone"))
            .thenSucceed();
    }

    /** Whoever has been tripped lies for a moment and gets up again by themselves. */
    private static void fallen(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = reader(t, new Vec3(7.5, 2, 7.5));
        Fallen.lay(one, TraceHound.LIES);
        t.assertTrue(one.getForcedPose() == Pose.SWIMMING && Fallen.lies(one), "They do not fall");
        for (int k = 0; k < TraceHound.LIES; k++) Fallen.tick(one);
        t.assertTrue(one.getForcedPose() == null && !Fallen.lies(one), "They never get up");
        home(t, one);
        t.succeed();
    }
}

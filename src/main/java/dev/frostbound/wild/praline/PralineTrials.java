package dev.frostbound.wild.praline;

import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/praline_caramel_badlands.py as well. */
public final class PralineTrials {
    private PralineTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_praline_duel", () -> PralineTrials::duel);
        tests.register("wild_praline_alone", () -> PralineTrials::alone);
        tests.register("wild_praline_no_line", () -> PralineTrials::noLine);
        tests.register("wild_praline_partner_dies", () -> PralineTrials::partnerDies);
        tests.register("wild_praline_both_faint", () -> PralineTrials::bothFaint);
        tests.register("wild_praline_watcher", () -> PralineTrials::watcher);
        tests.register("wild_praline_won", () -> PralineTrials::won);
        tests.register("wild_praline_early", () -> PralineTrials::early);
        tests.register("wild_praline_late", () -> PralineTrials::late);
        tests.register("wild_praline_lag", () -> PralineTrials::lag);
        tests.register("wild_praline_declined", () -> PralineTrials::declined);
        tests.register("wild_praline_rude", () -> PralineTrials::rude);
        tests.register("wild_praline_bell", () -> PralineTrials::bell);
        tests.register("wild_praline_dodge", () -> PralineTrials::dodge);
        tests.register("wild_praline_ends", () -> PralineTrials::ends);
        tests.register("wild_praline_settled", () -> PralineTrials::settled);
        tests.register("wild_praline_range", () -> PralineTrials::range);
        tests.register("wild_praline_ground", () -> PralineTrials::ground);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    private static ServerPlayer player(GameTestHelper t, double x, double z) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(x, 2, z)));
        p.removeAllEffects();
        lives(t, () -> p);
        return p;
    }

    /** Nobody sits behind these players: their connection is never asked for anything, and so nobody tells them that a moment has passed, or that there is a floor under them. */
    private static void lives(GameTestHelper t, Supplier<ServerPlayer> who) {
        t.onEachTick(() -> {
            ServerPlayer p = who.get();
            if (p == null || p.isRemoved() || !p.isAlive()) return;
            p.setOnGround(true);
            p.doTick();
        });
    }

    // ------------------------------------------------------------------------- the hares
    private static Jackalope hare(GameTestHelper t, int x, int z) { return t.spawn(PralineLife.JACKALOPE.get(), new BlockPos(x, 2, z)); }

    private static GameTestSequence meet(GameTestHelper t, Jackalope a, Jackalope b) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(a.onGround() && b.onGround(), "They hang in the air"))
            .thenWaitUntil(() -> t.assertTrue(a.meeting() != null || a.perform(t.getLevel()), "They do not meet"));
    }

    private static void stage(GameTestHelper t, Jackalope a, Meeting.Stage which) { t.assertTrue(a.meeting() != null && a.meeting().stage() == which, "It is " + (a.meeting() == null ? "over" : a.meeting().stage()) + " and not " + which); }

    /** All of it, in its order: ten hops that leave the ground, the same distance for both of them, and at the end two hares in good health. */
    private static void duel(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 3, 7), b = hare(t, 11, 7);
        int[] air = {0, 0}, rose = {0, 0};
        float health = a.getHealth();
        t.onEachTick(() -> {
            if (a.acts().is(Jackalope.UP)) rose[0]++;
            if (b.acts().is(Jackalope.UP)) rose[1]++;
            if (a.meeting() == null || a.meeting().stage() != Meeting.Stage.HOPS) return;
            if (!a.onGround()) air[0]++;
            if (!b.onGround()) air[1]++;
        });
        Meeting[] its = {null};
        meet(t, a, b)
            .thenExecute(() -> {
                its[0] = a.meeting();
                its[0].follows = false;
                t.assertTrue(b.meeting() == its[0], "Only one of them knows");
            })
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.BACK))
            .thenExecute(() -> {
                double apart = a.position().subtract(b.position()).horizontalDistance();
                t.assertTrue(Math.abs(apart - 2 * Meeting.APART) < 0.35, "They bow at a distance of " + apart);
            })
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.STARE))
            .thenExecute(() -> {
                double apart = a.position().subtract(b.position()).horizontalDistance(), whole = 2 * (Meeting.BACKS + Meeting.HOPS * Meeting.STEP);
                t.assertTrue(rose[0] >= 6 && rose[1] >= 6, "They bow before they stand upright: " + rose[0] + " and " + rose[1]);
                t.assertTrue(its[0].hop() == Meeting.HOPS && Math.abs(apart - whole) < 0.3, its[0].hop() + " hops, " + apart + " blocks and not " + whole);
                t.assertTrue(air[0] >= 40 && air[1] >= 40, "They slide: " + air[0] + " and " + air[1] + " ticks in the air");
                Vec3 to = b.position().subtract(a.position()).multiply(1, 0, 1).normalize();
                t.assertTrue(to.dot(Vec3.directionFromRotation(0, a.yBodyRot)) > 0.97 && to.reverse().dot(Vec3.directionFromRotation(0, b.yBodyRot)) > 0.97, "They do not look at each other");
            })
            .thenWaitUntil(() -> t.assertTrue(its[0].faint().acts().is(Jackalope.GONE), "Nobody faints"))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.FAN))
            .thenExecute(() -> t.assertTrue(a.distanceTo(b) < 2.2, "It fans from " + a.distanceTo(b)))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.THANKS))
            .thenExecute(() -> t.assertTrue(a.distanceTo(b) < 1.9, "They have moved apart already: " + a.distanceTo(b)))
            .thenIdle(14)
            .thenExecute(() -> t.assertTrue(a.distanceTo(b) > 2 * Meeting.APART - 0.35, "Their antlers get caught: " + a.distanceTo(b)))
            .thenWaitUntil(() -> t.assertTrue(its[0].isOver() && a.meeting() == null && b.meeting() == null && !a.acts().busy() && !b.acts().busy(), "It never ends"))
            .thenExecute(() -> t.assertTrue(a.getHealth() == health && b.getHealth() == health, "Somebody was hurt"))
            .thenSucceed();
    }

    private static void alone(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 7, 7), young = hare(t, 9, 7);
        young.setBaby(true);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(a.onGround() && young.onGround(), "They hang in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(a.perform(t.getLevel()) || young.perform(t.getLevel()), "It settles it with nobody, or with a child"); })
            .thenIdle(5)
            .thenExecute(() -> t.assertFalse(a.acts().busy() || a.errand().busy(), "It has begun all the same"))
            .thenSucceed();
    }

    /** Stones everywhere, each a knight's move from the next: no row and no diagonal has more than four blocks free. */
    private static void noLine(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) if ((x + 2 * z) % 5 == 0) t.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        Jackalope a = hare(t, 5, 6), b = hare(t, 9, 6);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(a.onGround() && b.onGround(), "They hang in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(a.perform(t.getLevel()), "They think that is a free line"); })
            .thenExecute(() -> t.assertFalse(a.errand().busy() || b.errand().busy(), "They set out all the same"))
            .thenSucceed();
    }

    /** In the middle of the hops one of them is no more. And before that somebody puts a stone in the way of two others. */
    private static void partnerDies(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 3, 7), b = hare(t, 11, 7);
        meet(t, a, b)
            .thenWaitUntil(() -> t.assertTrue(a.meeting() != null && a.meeting().hop() == 4, "They do not hop"))
            .thenExecute(() -> {
                Vec3 on = a.position().add(a.position().subtract(b.position()).multiply(1, 0, 1).normalize().scale(1.6));
                t.getLevel().setBlockAndUpdate(BlockPos.containing(on.x, a.getY() + 0.2, on.z), Blocks.STONE.defaultBlockState());
            })
            .thenWaitUntil(() -> t.assertTrue(a.meeting() == null && b.meeting() == null && !a.acts().busy() && !b.acts().busy(), "They hop into a stone"))
            .thenExecute(() -> { for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 2; y < 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR); })
            .thenWaitUntil(() -> t.assertTrue(a.meeting() != null || a.perform(t.getLevel()), "They do not meet again"))
            .thenWaitUntil(() -> t.assertTrue(a.meeting() != null && a.meeting().hop() == 3, "They do not hop"))
            .thenExecute(() -> b.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(a.meeting() == null && !a.acts().busy(), "It goes on alone"))
            .thenSucceed();
    }

    /** They stare at each other, and somebody digs away the ground under one of them. */
    private static void ground(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 3, 7), b = hare(t, 11, 7);
        meet(t, a, b)
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.STARE))
            .thenExecute(() -> { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) t.getLevel().setBlockAndUpdate(a.blockPosition().offset(x, -1, z), Blocks.AIR.defaultBlockState()); })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(a.meeting() == null && b.meeting() == null && !a.acts().busy() && !b.acts().busy(), "It goes on in the hole"))
            .thenSucceed();
    }

    private static void bothFaint(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 3, 7), b = hare(t, 11, 7);
        meet(t, a, b)
            .thenExecute(() -> a.meeting().follows = true)
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.FOLLOW))
            .thenWaitUntil(() -> t.assertTrue(a.acts().is(Jackalope.GONE) && b.acts().is(Jackalope.GONE), "They do not both lie there"))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.THANKS))
            .thenWaitUntil(() -> t.assertTrue(a.meeting() == null && !a.acts().busy() && !b.acts().busy(), "It never ends"))
            .thenSucceed();
    }

    /** It is meant for the one with the carrot. They duck, and are fanned from both sides. */
    private static void watcher(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        Jackalope a = hare(t, 4, 5), b = hare(t, 10, 5);
        ServerPlayer p = player(t, 7.5, 11.5);
        meet(t, a, b)
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.HOPS))
            .thenExecute(() -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT)))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.AT_YOU))
            .thenIdle(14)
            .thenExecute(() -> p.setShiftKeyDown(true))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.SORRY))
            .thenExecute(() -> p.setShiftKeyDown(false))
            .thenWaitUntil(() -> stage(t, a, Meeting.Stage.FAN))
            .thenExecute(() -> t.assertTrue(a.distanceTo(p) < 2.6 && b.distanceTo(p) < 2.6 && Advances.has(p, "ten_hops"), "They do not come: " + a.distanceTo(p) + ", " + b.distanceTo(p)))
            .thenWaitUntil(() -> t.assertTrue(a.meeting() == null && !a.acts().busy() && !b.acts().busy(), "It never ends"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the Stranger
    private static TheStranger stranger(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_MUD);
        return t.spawn(PralineLife.THE_STRANGER.get(), new BlockPos(3, 2, 7));
    }

    /** He has taken them, and has begun to count. */
    private static GameTestSequence challenged(GameTestHelper t, TheStranger he, ServerPlayer p) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(he.challenged() == p || !he.acts().busy() && he.perform(t.getLevel()) && he.challenged() == p, "He challenges nobody"))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.COUNT), "He does not count: " + he.acts().now()))
            .thenExecute(() -> t.assertTrue(he.noon() != null && he.noon().isAddedToLevel() && all(t, StrangerNoon.class).size() == 1, "There is no clock"));
    }

    private static void swing(ServerPlayer p) { p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false); }

    private static void untilNoon(GameTestHelper t, TheStranger he) { t.assertTrue(he.acts().is(TheStranger.DRAW), "It is never noon"); }

    private static void noClock(GameTestHelper t) { t.assertTrue(all(t, StrangerNoon.class).isEmpty() && all(t, CaramelShard.class).isEmpty(), "Something of it is left"); }

    /** With an empty hand. A shield held up before does not count, and he is open afterwards. */
    private static void won(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5);
        float[] before = {0, 0};
        challenged(t, he, p)
            .thenIdle(12)
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                p.startUsingItem(InteractionHand.OFF_HAND);
            })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(he.acts().is(TheStranger.COUNT), "A shield is no weapon");
                p.stopUsingItem();
                before[0] = he.getHealth();
                before[1] = p.getHealth();
            })
            .thenWaitUntil(() -> untilNoon(t, he))
            .thenIdle(10)
            .thenExecute(() -> swing(p))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.BEATEN), "That was quick enough"))
            .thenExecute(() -> {
                t.assertTrue(Math.abs(before[0] - he.getHealth() - 8) < 0.5 && he.wins() == 1 && Advances.has(p, "high_noon"), "It costs him " + (before[0] - he.getHealth()));
                float now = he.getHealth();
                he.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 4);
                t.assertTrue(Math.abs(now - he.getHealth() - 6) < 0.1, "He is not open: " + (now - he.getHealth()));
            })
            .thenIdle(32)
            .thenExecute(() -> {
                List<StrangerNoon> clocks = all(t, StrangerNoon.class);
                t.assertTrue(clocks.size() == 1 && clocks.getFirst().shown() == StrangerNoon.GO + TheStranger.BEATS, "Twelve has rung out, and it does not sink with its hands up");
            })
            .thenIdle(28)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == before[1], "He threw all the same");
                noClock(t);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A bow that is bent before the bell. */
    private static void early(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5);
        float[] before = {0};
        challenged(t, he, p)
            .thenIdle(30)
            .thenExecute(() -> {
                before[0] = p.getHealth();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
                p.startUsingItem(InteractionHand.MAIN_HAND);
            })
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.FOUL), "He has not noticed"))
            .thenWaitUntil(() -> t.assertTrue(p.getHealth() < before[0], "He does not mind"))
            .thenExecute(() -> {
                float hurt = before[0] - p.getHealth();
                t.assertTrue(hurt > 2.5 && hurt <= 8, "It hurts by " + hurt);
                t.assertTrue(he.wins() == 0 && !Advances.has(p, "high_noon"), "That was no victory");
            })
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(he.challenged() != p || he.acts().busy(), "He never gets over it");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** They stand there and do nothing. */
    private static void late(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5);
        int[] at = {-1, -1};
        float[] before = {0};
        challenged(t, he, p)
            .thenExecute(() -> before[0] = p.getHealth())
            .thenWaitUntil(() -> {
                if (at[0] < 0 && he.acts().is(TheStranger.DRAW)) at[0] = (int) t.getTick();
                t.assertTrue(p.getHealth() < before[0], "He does not throw");
            })
            .thenExecute(() -> {
                at[1] = (int) t.getTick();
                float hurt = before[0] - p.getHealth();
                t.assertTrue(at[1] - at[0] >= TheStranger.THROW, "He is too quick: " + (at[1] - at[0]) + " ticks");
                t.assertTrue(hurt > 1.5 && hurt <= 5, "It hurts by " + hurt);
                CitadelTests.leave(p);
            })
            .thenWaitUntil(() -> noClock(t))
            .thenSucceed();
    }

    /** Four ticks on the way there and back, and a slow hand: 24 ticks after the bell is still in time. */
    private static void lag(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5);
        challenged(t, he, p)
            .thenWaitUntil(() -> untilNoon(t, he))
            .thenIdle(24)
            .thenExecute(() -> {
                Snowball ball = new Snowball(t.getLevel(), p, new ItemStack(Items.SNOWBALL));                 // thrown, and so it is a throw that counts and not the arm
                ball.shootFromRotation(p, -60, 90, 0, 1, 0);
                t.getLevel().addFreshEntity(ball);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(he.acts().is(TheStranger.BEATEN) && he.wins() == 1, "Too late, he says");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** They walk out of the ring; and later on they hold up a watch. Neither is held against them. */
    private static void declined(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 8.5, 7.5), other = player(t, 8.5, 10.5);
        other.setItemInHand(InteractionHand.OFF_HAND, PralineLife.STOPPED_WATCH.toStack());
        boolean[] greeted = {false};
        t.onEachTick(() -> {
            if (he.acts().is(TheStranger.GREET)) greeted[0] = true;
            for (StrangerNoon clock : all(t, StrangerNoon.class)) t.assertTrue(clock.shown() < StrangerNoon.GO || he.noon() != clock, "It leaves while he still counts");
        });
        challenged(t, he, p)
            .thenExecute(() -> p.teleportTo(p.getX() + TheStranger.RING + 0.5, p.getY(), p.getZ()))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.TIP_HAT) && he.challenged() == null, "He insists"))
            .thenWaitUntil(() -> t.assertFalse(he.acts().busy(), "He stands there for ever"))
            .thenExecute(() -> {
                t.assertFalse(he.canAttack(p), "He bears a grudge");
                for (int k = 0; k < 5; k++) t.assertFalse(he.perform(t.getLevel()), "He asks again");
            })
            .thenIdle(60)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == p.getMaxHealth() && other.getHealth() == other.getMaxHealth() && he.getTarget() == null && !he.canAttack(other), "He does not leave them alone");
                t.assertTrue(greeted[0], "He has greeted nobody whose watch stands still, or has pulled out his own for it");
                he.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 1);
                t.assertTrue(he.canAttack(p) && he.isAngry(), "He lets himself be beaten");
                noClock(t);
                CitadelTests.leave(p);
                CitadelTests.leave(other);
            })
            .thenSucceed();
    }

    /** It is not their duel. */
    private static void rude(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5), friend = player(t, 7.5, 11.5);
        friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        float[] before = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.COUNT) || !he.acts().busy() && he.perform(t.getLevel()) && he.acts().is(TheStranger.COUNT), "He does not count"))
            .thenExecute(() -> {
                ServerPlayer third = he.challenged() == p ? friend : p;
                before[0] = third.getHealth();
                he.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(third), 1);
                t.assertTrue(he.acts().is(TheStranger.FOUL) && he.challenged() == null && he.isAngry() && he.getTarget() == third, "He does not mind");
            })
            .thenWaitUntil(() -> t.assertTrue(p.getHealth() + friend.getHealth() < p.getMaxHealth() + friend.getMaxHealth(), "He lets it pass"))
            .thenExecute(() -> {
                ServerPlayer third = he.getTarget() == p ? p : friend;
                t.assertTrue(third.getHealth() < before[0] && before[0] - third.getHealth() <= 8, "It hurts by " + (before[0] - third.getHealth()));
                CitadelTests.leave(p);
                CitadelTests.leave(friend);
            })
            .thenWaitUntil(() -> noClock(t))
            .thenSucceed();
    }

    /** Somebody rings a bell while he counts. A bell of the game, struck as one strikes it. */
    private static void bell(GameTestHelper t) {
        TheStranger he = stranger(t);
        BlockPos hangs = new BlockPos(7, 2, 12);
        t.setBlock(hangs, Blocks.BELL);
        ServerPlayer p = player(t, 9.5, 7.5);
        challenged(t, he, p)
            .thenIdle(20)
            .thenExecute(() -> ((BellBlock) Blocks.BELL).attemptToRing(t.getLevel(), t.absolutePos(hangs), Direction.NORTH))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.FOOLED), "He has not heard it"))
            .thenIdle(40)
            .thenExecute(() -> swing(p))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.BEATEN) && he.wins() == 1, "He was not looking"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** A step aside when his arm comes up. */
    private static void dodge(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 10.5, 7.5);
        challenged(t, he, p)
            .thenWaitUntil(() -> untilNoon(t, he))
            .thenIdle(TheStranger.THROW - 2)
            .thenExecute(() -> p.teleportTo(p.getX(), p.getY(), p.getZ() + 1.6))
            .thenWaitUntil(() -> t.assertFalse(all(t, CaramelShard.class).isEmpty(), "He does not throw"))
            .thenWaitUntil(() -> t.assertTrue(all(t, CaramelShard.class).isEmpty(), "It flies for ever"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == p.getMaxHealth(), "It flies round corners");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** They leave the game while he counts. Later he is gone himself, and takes his clock with him. */
    private static void ends(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5), next = player(t, 9.5, 5.5);
        ServerPlayer[] first = {null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.COUNT) || !he.acts().busy() && he.perform(t.getLevel()) && he.acts().is(TheStranger.COUNT), "He does not count"))
            .thenExecute(() -> CitadelTests.leave(first[0] = he.challenged()))
            .thenWaitUntil(() -> t.assertTrue(he.challenged() == null && !he.acts().busy(), "He counts for nobody"))
            .thenWaitUntil(() -> noClock(t))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.COUNT) || !he.acts().busy() && he.perform(t.getLevel()) && he.acts().is(TheStranger.COUNT), "He does not count again"))
            .thenExecute(() -> {
                t.assertTrue(he.challenged() != first[0], "He counts for somebody who is not there");
                he.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                noClock(t);
                CitadelTests.leave(first[0] == p ? next : p);
            })
            .thenSucceed();
    }

    /** Twice. The second time he has had what he was waiting for: he leaves his things and goes, and is not killed. */
    private static void settled(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 9.5, 7.5);
        challenged(t, he, p)
            .thenWaitUntil(() -> untilNoon(t, he))
            .thenIdle(5)
            .thenExecute(() -> swing(p))
            .thenWaitUntil(() -> t.assertTrue(he.wins() == 1 && !he.acts().busy(), "He does not get up again"))
            .thenExecute(() -> p.teleportTo(t.absoluteVec(new Vec3(10.5, 2, 7.5)).x, p.getY(), p.getZ()))
            .thenWaitUntil(() -> t.assertTrue(he.challenged() == p || !he.acts().busy() && he.perform(t.getLevel()), "Once is enough for him"))
            .thenWaitUntil(() -> untilNoon(t, he))
            .thenIdle(5)
            .thenExecute(() -> swing(p))
            .thenWaitUntil(() -> t.assertTrue(he.acts().is(TheStranger.SETTLED), "He wants a third one"))
            .thenExecute(() -> {
                float now = he.getHealth();
                he.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 100);
                t.assertTrue(he.getHealth() == now, "Nobody strikes him now");
            })
            .thenWaitUntil(() -> t.assertTrue(he.isRemoved() && he.isAlive() == false && he.getHealth() > 0, "He stays"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** Too near, too far, up in the air, behind a wall, or no room for a clock: he does not ask. */
    private static void range(GameTestHelper t) {
        TheStranger he = stranger(t);
        ServerPlayer p = player(t, 5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(he.onGround() && p.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                he.setPos(t.absoluteVec(new Vec3(3.5, 2, 7.5)));
                t.assertFalse(he.perform(t.getLevel()), "They stand on his feet");
                p.setPos(t.absoluteVec(new Vec3(9.5, 2, 7.5)));
                for (int z = 1; z < 14; z++) for (int y = 2; y < 7; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
                t.assertFalse(he.perform(t.getLevel()), "He sees through a wall");
                for (int z = 1; z < 14; z++) for (int y = 2; y < 7; y++) t.setBlock(new BlockPos(6, y, z), Blocks.AIR);
                for (int x = 1; x < 6; x++) for (int z = 1; z < 14; z++) if (z != 7) t.setBlock(new BlockPos(x, 2, z), Blocks.STONE_BRICK_WALL);
                for (int x = 1; x < 3; x++) t.setBlock(new BlockPos(x, 2, 7), Blocks.STONE_BRICK_WALL);
                t.assertFalse(he.perform(t.getLevel()), "His clock stands in a wall");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }
}

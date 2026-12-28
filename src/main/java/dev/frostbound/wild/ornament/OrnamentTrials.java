package dev.frostbound.wild.ornament;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/shattered_ornament_peaks.py as well. */
public final class OrnamentTrials {
    private OrnamentTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_ornament_swap", () -> OrnamentTrials::swap);
        tests.register("wild_ornament_swap_no_way", () -> OrnamentTrials::swapNoWay);
        tests.register("wild_ornament_swap_broken_off", () -> OrnamentTrials::swapBrokenOff);
        tests.register("wild_ornament_swap_bauble_gone", () -> OrnamentTrials::swapBaubleGone);
        tests.register("wild_ornament_swap_place_gone", () -> OrnamentTrials::swapPlaceGone);
        tests.register("wild_ornament_ring_nobody", () -> OrnamentTrials::ringNobody);
        tests.register("wild_ornament_ring_floor_gone", () -> OrnamentTrials::ringFloorGone);
        tests.register("wild_ornament_ring_hits", () -> OrnamentTrials::ringHits);
        tests.register("wild_ornament_ring_way_out", () -> OrnamentTrials::ringWayOut);
        tests.register("wild_ornament_ring_found_out", () -> OrnamentTrials::ringFoundOut);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    private static BaubleHermit hermit(GameTestHelper t, int x, Bauble color) {
        BaubleHermit one = t.spawn(OrnamentLife.BAUBLE_HERMIT.get(), new BlockPos(x, 2, 7));
        one.color(color);
        return one;
    }

    // ------------------------------------------------------------------------- the hermits
    /** There is a wall between them. They meet all the same, and each of them goes away in what the other one has come in. */
    private static void swap(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        BaubleHermit one = hermit(t, 4, Bauble.GOLD), other = hermit(t, 10, Bauble.RED);
        Vec3[] left = new Vec3[2];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "They do not find each other"))
            .thenWaitUntil(() -> {
                t.assertTrue(one.acts().busy() || other.acts().busy(), "They are still on their way: " + t.relativeVec(one.position()) + ", " + t.relativeVec(other.position()) + (one.swapping() ? "" : ", and have given up"));
                t.assertTrue(one.acts().is(BaubleHermit.SHOW) && other.acts().is(BaubleHermit.TAP) && one.distanceTo(other) < 2.2, "They began too early, " + one.distanceTo(other) + " apart");
            })
            .thenWaitUntil(() -> t.assertTrue(one.isBare() && other.isBare() && all(t, HermitBauble.class).size() == 2, "They do not get out"))
            .thenExecute(() -> {
                List<HermitBauble> shells = all(t, HermitBauble.class);
                boolean first = shells.get(0).distanceTo(one) < shells.get(1).distanceTo(one);
                left[0] = shells.get(first ? 0 : 1).position();
                left[1] = shells.get(first ? 1 : 0).position();
            })
            .thenWaitUntil(() -> t.assertTrue(!one.isBare() && !other.isBare(), "They do not get in again"))
            .thenExecute(() -> t.assertTrue(one.position().distanceTo(left[1]) < 0.3 && other.position().distanceTo(left[0]) < 0.3, "They have hopped beside it, " + one.position().distanceTo(left[1]) + " and " + other.position().distanceTo(left[0]) + " away"))
            .thenExecute(() -> t.assertTrue(one.color() == Bauble.RED && other.color() == Bauble.GOLD && all(t, HermitBauble.class).isEmpty(), "That was no swap: " + one.color() + ", " + other.color()))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(BaubleHermit.LOOK_BACK) && other.acts().is(BaubleHermit.LOOK_BACK), "Neither of them regrets it"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && !other.acts().busy() && !one.swapping() && !other.swapping(), "They never stop looking"))
            .thenSucceed();
    }

    private static void swapNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 9; x <= 11; x++) for (int z = 6; z <= 8; z++) for (int y = 2; y <= 5; y++) if (x != 10 || z != 7) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        BaubleHermit one = hermit(t, 3, Bauble.GOLD), other = hermit(t, 10, Bauble.RED);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertFalse(one.perform(t.getLevel()), "They think they can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(one.swapping() || other.swapping() || one.acts().busy() || one.errand().busy() || other.errand().busy(), "They set out all the same"))
            .thenSucceed();
    }

    /** One of them is hurt when both have nothing on. Then it is over, but nobody stays like that, and nothing stays behind. */
    private static void swapBrokenOff(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BaubleHermit one = hermit(t, 5, Bauble.GREEN), other = hermit(t, 9, Bauble.PINK);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "They do not find each other"))
            .thenWaitUntil(() -> t.assertTrue(one.isBare() && other.isBare(), "They do not get out"))
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertFalse(one.swapping() || other.swapping(), "They go on as if nothing had happened");
            })
            .thenWaitUntil(() -> t.assertTrue(!one.isBare() && !other.isBare() && all(t, HermitBauble.class).isEmpty(), "Somebody still has nothing on"))
            .thenSucceed();
    }

    /** Somebody breaks one of the two baubles while nobody is in it. That is no swap any more, and in the end both have something on again. */
    private static void swapBaubleGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BaubleHermit one = hermit(t, 5, Bauble.GREEN), other = hermit(t, 9, Bauble.PINK);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "They do not find each other"))
            .thenWaitUntil(() -> t.assertTrue(one.isBare() && other.isBare() && one.acts().is(BaubleHermit.BASHFUL), "They do not get out"))
            .thenExecute(() -> all(t, HermitBauble.class).getFirst().hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(t.makeMockPlayer(GameType.SURVIVAL)), 1))
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(one.swapping() || other.swapping() || one.acts().is(BaubleHermit.BASHFUL) || other.acts().is(BaubleHermit.BASHFUL), "They swap what is not there"))
            .thenWaitUntil(() -> t.assertTrue(!one.isBare() && !other.isBare() && all(t, HermitBauble.class).isEmpty(), "Somebody still has nothing on"))
            .thenSucceed();
    }

    private static void swapPlaceGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BaubleHermit one = hermit(t, 5, Bauble.GREEN), other = hermit(t, 9, Bauble.PINK);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "They do not find each other"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(BaubleHermit.TAP), "They do not begin"))
            .thenExecute(() -> t.getLevel().destroyBlock(one.getOnPos(), false))
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(one.swapping() || other.swapping() || one.acts().busy() || other.acts().busy(), "They go on over a hole"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the ring
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(7.5, 2, 7.5)));
        p.removeAllEffects();
        return p;
    }

    private static List<TheShattered> images(GameTestHelper t) { return all(t, TheShattered.class).stream().filter(TheShattered::isImage).toList(); }

    /** It waits until it is told: left alone it might begin by itself, and there would be a ring already. */
    private static TheShattered shattered(GameTestHelper t) {
        TheShattered it = t.spawn(OrnamentLife.THE_SHATTERED.get(), new BlockPos(3, 2, 7));
        it.setNoAi(true);
        return it;
    }

    private static void begin(GameTestHelper t, TheShattered it, ServerPlayer p) {
        it.setNoAi(false);
        p.setHealth(20);
        it.setTarget(p);
        t.assertTrue(it.acts().is(TheShattered.SPLIT) || it.perform(t.getLevel()), "It finds no room for the ring");
    }

    /** Whoever stays in the middle is hit, once, and not too hard. */
    private static void ringHits(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        TheShattered it = shattered(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheShattered.RISE) && images(t).size() == 4, "It does not put itself together again"))
            .thenExecute(() -> t.assertTrue(it.isInvisible() && images(t).stream().allMatch(TheShattered::isInvisible), "One sees which of them has been there before: it is " + (it.isInvisible() ? "hidden" : "seen") + " after " + it.acts().gone() + ", of the pictures " + images(t).stream().filter(i -> !i.isInvisible()).count() + " are seen"))
            .thenWaitUntil(() -> t.assertTrue(it.circles() && images(t).size() == 4, "There are " + images(t).size() + " pictures of it"))
            .thenExecute(() -> t.assertTrue(!it.isInvisible() && images(t).stream().allMatch(i -> !i.isInvisible() && i.acts().is(it.acts().is(TheShattered.RING) ? TheShattered.RING_BACK : TheShattered.RING)), "A picture does not step as in a mirror"))
            .thenExecute(() -> p.setHealth(20))
            .thenWaitUntil(() -> t.assertTrue(it.ring() == null, "The ring stays for ever"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() < 17 && p.getHealth() >= 12, "It has taken " + (20 - p.getHealth()));
                t.assertTrue(images(t).isEmpty() && !it.isInvisible() && it.isAlive(), "Something of the ring is left");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Out on one side is in on the other. A broken picture cuts. Close to the glass one is safe at the end. */
    private static void ringWayOut(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        TheShattered it = shattered(t);
        Vec3 middle = t.absoluteVec(new Vec3(7.5, 2, 7.5));
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.circles() && it.acts().gone() > 8, "No ring"))
            .thenExecute(() -> {
                p.setHealth(20);
                p.setPos(middle.add(MirrorRing.RADIUS + 0.6, 0, 0));
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(p.getX() < middle.x - 2 && p.getX() > middle.x - 3.4, "The mirror leads to " + p.position().subtract(middle));
                TheShattered image = images(t).getFirst();
                p.setPos(image.position().lerp(middle, 0.4));
                image.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 1);
                t.assertTrue(image.isRemoved() && images(t).size() == 3, "A picture that does not break");
                t.assertTrue(p.getHealth() < 19 && p.getHealth() > 17, "The glass has cut for " + (20 - p.getHealth()));
                p.setHealth(20);
                p.setPos(middle.add(2.9, 0, 0));
            })
            .thenWaitUntil(() -> t.assertTrue(it.ring() == null, "The ring stays for ever"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20, "Not even at the edge is one safe: " + (20 - p.getHealth()));
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Whoever it was meant for is far away. */
    private static void ringNobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        TheShattered it = shattered(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.circles() && it.acts().gone() > 8, "No ring"))
            .thenExecute(() -> p.setPos(t.absoluteVec(new Vec3(7.5, 2, 7.5)).add(0, 12, 0)))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(it.ring() == null && !it.circles() && images(t).isEmpty() && !it.isInvisible(), "It goes round nobody");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** No picture hangs over a hole, and where it was there is a way out. */
    private static void ringFloorGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        TheShattered it = shattered(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.circles() && it.acts().gone() > 8, "No ring"))
            .thenExecute(() -> {
                BlockPos under = images(t).getFirst().getOnPos();
                for (BlockPos q : BlockPos.betweenClosed(under.offset(-1, -3, -1), under.offset(1, 0, 1))) t.getLevel().setBlockAndUpdate(q, Blocks.AIR.defaultBlockState());
            })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(images(t).size() < 4 && images(t).stream().noneMatch(i -> t.getLevel().noCollision(i, i.getBoundingBox().move(0, -0.2, 0))), "A picture hangs in the air");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Hit the right one, and it is over at once. Kill it, and it is over as well. */
    private static void ringFoundOut(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        TheShattered it = shattered(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.circles() && it.acts().gone() > 10, "No ring"))
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 2);
                t.assertTrue(it.acts().is(TheShattered.BROKEN) && it.ring() == null && images(t).isEmpty() && !it.isInvisible(), "It does not mind being found out");
                p.setPos(t.absoluteVec(new Vec3(7.5, 2, 7.5)));
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It never recovers"))
            .thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> t.assertTrue(it.circles(), "No second ring"))
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 900))
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(!it.isAlive() && images(t).isEmpty(), "Its pictures outlive it");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }
}

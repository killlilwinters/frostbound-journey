package dev.frostbound.wild.musicbox;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/music_box_glade.py as well. */
public final class MusicBoxTrials {
    private MusicBoxTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_musicbox_concert", () -> MusicBoxTrials::concert);
        tests.register("wild_musicbox_concert_no_way", () -> MusicBoxTrials::concertNoWay);
        tests.register("wild_musicbox_concert_hurt", () -> MusicBoxTrials::concertHurt);
        tests.register("wild_musicbox_concert_hush", () -> MusicBoxTrials::concertHush);
        tests.register("wild_musicbox_concert_missing", () -> MusicBoxTrials::concertMissing);
        tests.register("wild_musicbox_prima", () -> MusicBoxTrials::prima);
        tests.register("wild_musicbox_prima_miss", () -> MusicBoxTrials::primaMiss);
        tests.register("wild_musicbox_prima_no_way", () -> MusicBoxTrials::primaNoWay);
        tests.register("wild_musicbox_prima_throws_back", () -> MusicBoxTrials::primaThrowsBack);
        tests.register("wild_musicbox_prima_arrow", () -> MusicBoxTrials::primaArrow);
        tests.register("wild_musicbox_prima_run_down", () -> MusicBoxTrials::primaRunDown);
        tests.register("wild_musicbox_prima_wound", () -> MusicBoxTrials::primaWound);
        tests.register("wild_musicbox_prima_wall", () -> MusicBoxTrials::primaWall);
        tests.register("wild_musicbox_prima_edge", () -> MusicBoxTrials::primaEdge);
    }

    // ------------------------------------------------------------------------- the concert
    /** So many of them, half of them on the other side of a wall one can walk round. */
    private static List<FiddleCricket> band(GameTestHelper t, int many) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        for (int z = 1; z <= 10; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        List<FiddleCricket> all = new ArrayList<>();
        BlockPos[] at = {new BlockPos(8, 2, 5), new BlockPos(3, 2, 4), new BlockPos(11, 2, 8), new BlockPos(3, 2, 8)};
        for (int k = 0; k < many; k++) all.add(t.spawn(MusicBoxLife.FIDDLE_CRICKET.get(), at[k]));
        return all;
    }

    private static String acts(List<FiddleCricket> all) {
        StringBuilder text = new StringBuilder();
        for (FiddleCricket one : all) text.append(one.isLate() ? " late:" : " ").append(one.acts().now() == null ? one.errand().busy() ? "on its way" : "nothing" : one.acts().now().animation());
        return text.toString();
    }

    /** All four of them gather, each on its place, one of them with the triangle; the piece runs from the tuning to the last bow; and then they are what they were before. */
    private static void concert(GameTestHelper t) {
        List<FiddleCricket> all = band(t, 4);
        FiddleCricket first = all.getFirst();
        Set<Act> seen = new HashSet<>();
        Concert[] concert = {null};
        int[] put = {0};
        t.onEachTick(() -> {
            for (FiddleCricket one : all) if (one.acts().now() != null) seen.add(one.acts().now());
            Concert now = concert[0];
            if (now != null && now.part() != Concert.Part.GATHER && now.part() != Concert.Part.BOW && now.band.size() == 4 && all.stream().anyMatch(one -> !one.acts().busy())) put[0]++;
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(FiddleCricket::onGround), "They hang in the air"))
            .thenExecute(() -> {
                t.assertTrue(first.perform(t.getLevel()), "They do not find a place");
                concert[0] = first.concert;
                t.assertTrue(concert[0] != null && concert[0].band.size() == 4 && concert[0].part() == Concert.Part.GATHER, "Not all of them come");
                t.assertFalse(all.stream().anyMatch(one -> one.acts().busy()), "They begin before they are there");
            })
            .thenWaitUntil(() -> t.assertTrue(concert[0].part() == Concert.Part.TUNE, "They do not come together:" + acts(all)))
            .thenExecute(() -> {
                t.assertTrue(all.stream().filter(FiddleCricket::isLate).count() == 1 && all.stream().allMatch(one -> one.concert == concert[0]), "Who has the triangle?" + acts(all));
                for (FiddleCricket one : all) for (FiddleCricket other : all) t.assertTrue(one == other || one.distanceTo(other) > 0.7, "Two of them stand in one place");
            })
            .thenWaitUntil(() -> t.assertTrue(concert[0].part() == Concert.Part.SILENCE, "They do not play:" + acts(all)))
            .thenWaitUntil(() -> t.assertTrue(concert[0].part() == Concert.Part.TING, "Nobody wakes the late one:" + acts(all)))
            .thenExecute(() -> t.assertTrue(all.stream().allMatch(one -> one.acts().is(one.isLate() ? FiddleCricket.TING : FiddleCricket.LOOK)), "They do not wait for it:" + acts(all)))
            .thenWaitUntil(() -> t.assertTrue(concert[0].part() == Concert.Part.BOW, "They do not end:" + acts(all)))
            .thenWaitUntil(() -> t.assertTrue(all.stream().noneMatch(one -> one.acts().busy() || one.concert != null), "They never stop bowing:" + acts(all)))
            .thenExecute(() -> {
                for (Act act : new Act[] {FiddleCricket.TUNE, FiddleCricket.PLAY, FiddleCricket.LOOK, FiddleCricket.LAST, FiddleCricket.BOW, FiddleCricket.TUNE_LATE, FiddleCricket.COUNT, FiddleCricket.DREAM,
                    FiddleCricket.START, FiddleCricket.SECOND, FiddleCricket.BASS, FiddleCricket.TING, FiddleCricket.PROUD, FiddleCricket.BOW_LATE}) t.assertTrue(seen.contains(act), "Nobody has done " + act.animation());
                t.assertFalse(seen.contains(FiddleCricket.HUSH), "Somebody has frightened them");
                t.assertTrue(put[0] == 0, "They put their fiddles away in the middle of it, for " + put[0] + " ticks");
                t.assertFalse(first.inTheMood(), "They cannot get enough of it");
            })
            .thenSucceed();
    }

    /** One on each side of a glass wall: there is no band. */
    private static void concertNoWay(GameTestHelper t) {
        List<FiddleCricket> all = band(t, 2);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(5, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(FiddleCricket::onGround), "They hang in the air"))
            .thenExecute(() -> t.assertFalse(all.getFirst().perform(t.getLevel()), "They think they can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(all.stream().anyMatch(one -> one.acts().busy() || one.errand().busy() || one.concert != null), "They play all the same:" + acts(all)))
            .thenSucceed();
    }

    /** Somebody hits one of them in the middle of the piece: it is over for all. */
    private static void concertHurt(GameTestHelper t) {
        List<FiddleCricket> all = band(t, 3);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(FiddleCricket::onGround), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(all.getFirst().perform(t.getLevel()), "They do not find a place"))
            .thenWaitUntil(() -> t.assertTrue(all.stream().anyMatch(one -> one.acts().is(FiddleCricket.PLAY)), "They do not play:" + acts(all)))
            .thenIdle(20)
            .thenExecute(() -> all.get(1).hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenIdle(2)
            .thenExecute(() -> t.assertFalse(all.stream().anyMatch(one -> one.acts().busy() || one.concert != null), "They play on:" + acts(all)))
            .thenSucceed();
    }

    /** Whoever walks about stops them. When it is quiet they go on. */
    private static void concertHush(GameTestHelper t) {
        List<FiddleCricket> all = band(t, 3);
        FiddleCricket first = all.getFirst();
        ServerPlayer one = t.makeMockServerPlayerInLevel();
        one.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
        double[] x = {0};
        Runnable walk = () -> {
            x[0] = x[0] > 1 ? 0 : x[0] + 0.2;
            one.snapTo(first.concert.seat(first).add(x[0], 0, 2.5));
        };
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(FiddleCricket::onGround), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(first.perform(t.getLevel()), "They do not find a place"))
            .thenWaitUntil(() -> t.assertTrue(first.concert != null && first.concert.part() == Concert.Part.PLAY, "They do not play:" + acts(all)))
            .thenIdle(30)
            .thenExecuteFor(10, walk)
            .thenExecute(() -> t.assertTrue(first.concert != null && first.concert.hushed() && all.stream().allMatch(c -> c.acts().is(FiddleCricket.HUSH) || c.acts().is(FiddleCricket.HUSH_LATE)),
                "They do not notice:" + acts(all)))
            .thenWaitUntil(() -> t.assertTrue(first.concert != null && !first.concert.hushed() && first.concert.part() == Concert.Part.PLAY, "They do not go on:" + acts(all)))
            .thenExecuteFor(230, () -> { if (first.concert != null) walk.run(); })
            .thenExecute(() -> {
                t.getLevel().getServer().getPlayerList().remove(one);
                t.assertTrue(all.stream().allMatch(c -> c.concert == null && !c.acts().busy()), "They wait for ever:" + acts(all));
            })
            .thenSucceed();
    }

    /** One of three cannot get there after all. The other two play. */
    private static void concertMissing(GameTestHelper t) {
        List<FiddleCricket> all = band(t, 3);
        FiddleCricket first = all.getFirst(), lost = all.get(1);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(FiddleCricket::onGround), "They hang in the air"))
            .thenExecute(() -> {
                t.assertTrue(first.perform(t.getLevel()) && first.concert != null && first.concert.band.size() == 3, "They do not find a place");
                BlockPos at = t.relativePos(lost.blockPosition());
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++) if (x != 0 || z != 0) t.setBlock(at.offset(x, y, z), Blocks.GLASS);
            })
            .thenWaitUntil(() -> t.assertTrue(first.concert != null && first.concert.part() == Concert.Part.PLAY, "They wait for it for ever:" + acts(all)))
            .thenExecute(() -> t.assertTrue(first.concert.band.size() == 2 && lost.concert == null && !lost.acts().busy(), "It plays from afar:" + acts(all)))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the prima
    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static FrozenPrima stage(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        return t.spawn(MusicBoxLife.FROZEN_PRIMA.get(), new BlockPos(4, 2, 7));
    }

    /** She announces it, turns, hits whoever stands in her way, but not too often, runs down, and winds herself up. */
    private static void prima(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        float[] before = {0};
        prima.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.START), "She does not begin"))
            .thenExecute(() -> before[0] = one.getHealth())
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.SPIN), "She does not turn: " + prima.acts().now()))
            .thenExecute(() -> t.assertTrue(one.getHealth() == before[0], "She has hit them before she turned"))
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.DOWN) && !prima.isWound(), "She never runs down: " + prima.acts().now()))
            .thenExecute(() -> t.assertTrue(one.isAlive() && one.getHealth() < before[0] && one.getHealth() >= before[0] - 8, "They have " + one.getHealth() + " left of " + before[0]))
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.WIND), "She stays as she is: " + prima.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(prima.isWound() && !prima.acts().is(FrozenPrima.WIND), "The key does not turn"))
            .thenSucceed();
    }

    /** Whoever gets out of her way is not hit. She is slower than anybody who walks. */
    private static void primaMiss(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        float[] before = {0};
        prima.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.START), "She does not begin"))
            .thenExecute(() -> before[0] = one.getHealth())
            .thenExecuteFor(156, () -> {
                Vec3 middle = t.absoluteVec(new Vec3(7.5, 2, 7.5)), to = middle.add(one.position().subtract(middle).multiply(1, 0, 1).normalize().yRot(0.3F).scale(5.5)),
                    step = to.subtract(one.position()).multiply(1, 0, 1);
                Vec3 next = t.relativeVec(one.position().add(step.length() > 0.2 ? step.normalize().scale(0.21) : step));                // in a circle, at the pace of a walk
                one.snapTo(t.absoluteVec(new Vec3(Math.clamp(next.x, 1.6, 13.4), 2, Math.clamp(next.z, 1.6, 13.4))));
            })
            .thenExecute(() -> t.assertTrue(one.getHealth() == before[0] && prima.acts().is(FrozenPrima.DOWN), "She has got them: " + one.getHealth() + ", " + prima.acts().now()))
            .thenSucceed();
    }

    /** A wall between them. */
    private static void primaNoWay(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        prima.setTarget(one);
        t.startSequence()
            .thenExecuteFor(120, () -> t.assertFalse(prima.acts().is(FrozenPrima.START) || prima.turns(), "She turns behind a wall"))
            .thenSucceed();
    }

    /** She turns, there and then, with nobody she is after. */
    private static void turn(GameTestHelper t, FrozenPrima prima) {
        prima.acts().start(FrozenPrima.SPIN);
        t.assertTrue(prima.turns(), "She does not turn");
    }

    /** The hardest blow comes back, but not harder than hers; and nothing of it gets at her. */
    private static void primaThrowsBack(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        Villager one = person(t, new Vec3(5.4, 2, 7.5));
        float[] left = {0};
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                turn(t, prima);
                one.setHealth(20);
                prima.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(one), 100);
                left[0] = one.getHealth();
                t.assertTrue(prima.getHealth() == prima.getMaxHealth(), "The blow has got through");
                t.assertTrue(left[0] < 20 && left[0] >= 16, "It has cost them " + (20 - left[0]));
                prima.acts().start(FrozenPrima.DOWN);
                prima.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(one), 6);
                t.assertTrue(prima.getHealth() < prima.getMaxHealth() - 6 && one.getHealth() == left[0], "She is not defenseless: " + prima.getHealth());
            })
            .thenSucceed();
    }

    /** So does an arrow, and it finds the one who has shot it. */
    private static void primaArrow(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        Villager one = person(t, new Vec3(10.5, 2, 7.5));
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                turn(t, prima);
                Arrow arrow = new Arrow(t.getLevel(), one, new ItemStack(Items.ARROW), null);
                arrow.setCritArrow(true);
                Vec3 to = prima.position().add(0, 1.2, 0).subtract(arrow.position());
                arrow.shoot(to.x, to.y, to.z, 3, 0);
                t.getLevel().addFreshEntity(arrow);
            })
            .thenWaitUntil(() -> t.assertTrue(one.getHealth() < one.getMaxHealth(), "It does not come back"))
            .thenExecute(() -> t.assertTrue(one.getHealth() >= one.getMaxHealth() - 4.5F && prima.getHealth() == prima.getMaxHealth(),
                "It has cost them " + (one.getMaxHealth() - one.getHealth()) + ", and her " + (prima.getMaxHealth() - prima.getHealth())))
            .thenSucceed();
    }

    /** Enough blows while the key turns, and the spring runs back. Then she has to begin again. */
    private static void primaWound(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        LivingEntity one = person(t, new Vec3(12.5, 2, 12.5));
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                prima.wound(false);
                t.assertTrue(prima.perform(t.getLevel()) && prima.acts().is(FrozenPrima.WIND), "She does not wind herself up");
            })
            .thenIdle(12)
            .thenExecute(() -> prima.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(one), FrozenPrima.LOOSE + 1))
            .thenExecute(() -> t.assertTrue(prima.acts().is(FrozenPrima.RATTLE) && !prima.isWound(), "The spring holds"))
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.WIND), "She does not try again: " + prima.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(prima.isWound() && !prima.acts().busy(), "The key does not turn"))
            .thenSucceed();
    }

    /** With nobody near she turns on the spot, runs down all the same, and stays on her feet. */
    private static void primaRunDown(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> turn(t, prima))
            .thenWaitUntil(() -> t.assertTrue(prima.turns() && prima.acts().gone() >= FrozenPrima.PLAYS, "She does not get slower"))
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.DOWN) && !prima.isWound(), "She does not run down"))
            .thenWaitUntil(() -> t.assertTrue(prima.isWound() && !prima.acts().busy() && prima.onGround(), "She never recovers: " + prima.acts().now()))
            .thenSucceed();
    }

    /** She follows somebody behind a tree, and the tree is the end of the tune. */
    private static void primaWall(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        for (int z = 6; z <= 8; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.SPRUCE_LOG);
        Villager one = person(t, new Vec3(10.5, 2, 7.5));
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                turn(t, prima);
                prima.face(one);
                prima.setTarget(one);
            })
            .thenWaitUntil(() -> t.assertTrue(prima.acts().is(FrozenPrima.DOWN), "Nothing stops her: " + prima.acts().now()))
            .thenExecute(() -> t.assertTrue(prima.tickCount < 70 && !prima.isWound(), "She has turned to the end: " + prima.tickCount))
            .thenSucceed();
    }

    /** She does not follow anybody over an edge. */
    private static void primaEdge(GameTestHelper t) {
        FrozenPrima prima = stage(t);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 2; y <= 4; y++) if (x < 8 || x > 11) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
        prima.snapTo(t.absoluteVec(new Vec3(4.5, 5, 7.5)));
        Villager one = person(t, new Vec3(12.5, 5, 7.5));
        t.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                turn(t, prima);
                prima.face(one);
                prima.setTarget(one);
            })
            .thenWaitUntil(() -> {
                Vec3 at = t.relativeVec(prima.position());
                t.assertTrue(prima.acts().is(FrozenPrima.DOWN), "She turns for ever, at " + at);
            })
            .thenExecute(() -> t.assertTrue(t.relativeVec(prima.position()).y > 4.9, "She has fallen down, to " + t.relativeVec(prima.position())))
            .thenSucceed();
    }
}

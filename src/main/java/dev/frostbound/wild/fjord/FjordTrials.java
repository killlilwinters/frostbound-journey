package dev.frostbound.wild.fjord;

import static dev.frostbound.wild.glacier.GlacierTrials.all;
import static dev.frostbound.wild.glacier.GlacierTrials.blocks;
import static dev.frostbound.wild.glacier.GlacierTrials.somebody;
import static dev.frostbound.wild.glacier.GlacierTrials.unchanged;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/frozen_lantern_fjord.py as well. */
public final class FjordTrials {
    private FjordTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_fjord_show", () -> t -> show(t, false));
        tests.register("wild_fjord_show_falls", () -> t -> show(t, true));
        tests.register("wild_fjord_show_alone", () -> FjordTrials::alone);
        tests.register("wild_fjord_show_no_way", () -> FjordTrials::noWay);
        tests.register("wild_fjord_show_broken_off", () -> FjordTrials::brokenOff);
        tests.register("wild_fjord_show_no_stage", () -> t -> noGround(t, true));
        tests.register("wild_fjord_show_no_seat", () -> t -> noGround(t, false));
        tests.register("wild_fjord_ticket", () -> FjordTrials::ticket);
        tests.register("wild_fjord_seats", () -> FjordTrials::seats);
        tests.register("wild_fjord_snow", () -> FjordTrials::snow);
        tests.register("wild_fjord_song_sweeps", () -> FjordTrials::sweeps);
        tests.register("wild_fjord_song_holds", () -> FjordTrials::holds);
        tests.register("wild_fjord_song_wall", () -> FjordTrials::wall);
        tests.register("wild_fjord_song_edge", () -> FjordTrials::edge);
        tests.register("wild_fjord_song_broken_off", () -> FjordTrials::songBrokenOff);
        tests.register("wild_fjord_song_no_ice", () -> FjordTrials::noIce);
        tests.register("wild_fjord_song_dies", () -> FjordTrials::dies);
    }

    // ------------------------------------------------------------------------- seals
    private static List<BosunSeal> seals(GameTestHelper t, int... xz) {
        List<BosunSeal> all = new ArrayList<>();
        for (int k = 0; k < xz.length; k += 2) all.add(t.spawn(FjordLife.BOSUN_SEAL.get(), new BlockPos(xz[k], 2, xz[k + 1])));
        return all;
    }

    private static void pipes(GameTestHelper t, BosunSeal bosun) {
        t.assertTrue(bosun.onGround(), "It hangs in the air");
        if (bosun.show == null) t.assertTrue(bosun.perform(t.getLevel()), "It finds no place for it, or not everybody can get there");
    }

    /** Four of them, two behind a wall. Nothing begins before all of them sit there; then the whole piece, with one ending or the other. */
    private static void show(GameTestHelper t, boolean falls) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 1; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(9, y, z), Blocks.STONE);
        List<BosunSeal> all = seals(t, 4, 6, 3, 10, 12, 3, 12, 6);
        BosunSeal bosun = all.getFirst();
        Map<BlockPos, BlockState> before = blocks(t);
        Show[] show = {null};
        Set<Show.Part> seen = EnumSet.noneOf(Show.Part.class);
        t.onEachTick(() -> {
            if (show[0] == null || bosun.show == null) return;
            if (seen.add(show[0].part()) && show[0].part() == Show.Part.FETCH) for (BosunSeal one : all) {
                double far = one.position().distanceTo(show[0].stage);
                t.assertTrue(one == bosun ? far < 0.9 : far > 2.4 && far < 4.6, "It began while one of them was " + far + " away");
                t.assertTrue(one == bosun || one.acts().is(BosunSeal.WATCH), "It began while one of them was not looking");
            }
        });
        t.startSequence()
            .thenWaitUntil(() -> pipes(t, bosun))
            .thenExecute(() -> {
                show[0] = bosun.show;
                show[0].falls = falls;
            })
            .thenWaitUntil(() -> t.assertTrue(bosun.show == null, "It is still going on: " + show[0].part()))
            .thenExecute(() -> {
                t.assertTrue(seen.contains(Show.Part.APPLAUSE) && seen.contains(falls ? Show.Part.LAST : Show.Part.OVATION) && seen.contains(Show.Part.SILENCE) == falls, "Something was left out: " + seen);
                for (BosunSeal one : all) t.assertTrue(one.show == null && !one.acts().busy() && !one.errand().busy(), "One of them is still sitting there");
                unchanged(t, before);
            })
            .thenSucceed();
    }

    private static void never(GameTestHelper t, BosunSeal bosun) {
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bosun.onGround(), "It hangs in the air"))
            .thenExecuteFor(40, () -> t.assertFalse(bosun.perform(t.getLevel()), "It begins all the same" + where(t, bosun)))
            .thenExecute(() -> t.assertFalse(bosun.acts().busy() || bosun.errand().busy() || bosun.show != null, "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Who is to sit where, for whoever has to find out why. */
    private static String where(GameTestHelper t, BosunSeal bosun) {
        if (bosun.show == null) return "";
        StringBuilder all = new StringBuilder(": it is at " + t.relativeVec(bosun.position()) + ", the stage at " + t.relativeVec(bosun.show.stage));
        for (int k = 0; k < bosun.show.crowd.size(); k++) all.append(", from ").append(t.relativeVec(bosun.show.crowd.get(k).position())).append(" to ").append(t.relativeVec(bosun.show.seat(k)));
        return all.toString();
    }

    /** Without an audience it is only a seal with a glass float. */
    private static void alone(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        never(t, seals(t, 7, 7).getFirst());
    }

    /** There is somebody, but behind a wall from one side to the other. */
    private static void noWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 1; z < 14; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(10, y, z), Blocks.STONE);
        never(t, seals(t, 5, 7, 12, 7).getFirst());
    }

    /** Wherever they come from, no two of them have to cross on the way to their seats. */
    private static void seats(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<BosunSeal> all = seals(t, 4, 7, 9, 3, 11, 7, 11, 12, 6, 12);
        BosunSeal bosun = all.getFirst();
        t.startSequence()
            .thenWaitUntil(() -> pipes(t, bosun))
            .thenExecute(() -> {
                List<BosunSeal> crowd = bosun.show.crowd;
                t.assertTrue(crowd.size() == 4 && new java.util.HashSet<>(crowd).size() == 4, "Somebody has no seat, or two");
                for (int a = 0; a < crowd.size(); a++) for (int b = 0; b < a; b++) {
                    Vec3 p = crowd.get(a).position(), q = bosun.show.seat(a), u = crowd.get(b).position(), v = bosun.show.seat(b);
                    t.assertFalse(side(p, q, u) * side(p, q, v) < 0 && side(u, v, p) * side(u, v, q) < 0, "Two of them cross");
                }
            })
            .thenSucceed();
    }

    /** On which side of the line from a to b? */
    private static double side(Vec3 a, Vec3 b, Vec3 c) { return (b.x - a.x) * (c.z - a.z) - (b.z - a.z) * (c.x - a.x); }

    /** Half of it is ice and half of it snow: it hides nothing in the ice. */
    private static void snow(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int x = 1; x <= 6; x++) for (int z = 1; z <= 13; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
        BosunSeal bosun = seals(t, 10, 7, 12, 7, 12, 9).getFirst();
        t.startSequence()
            .thenWaitUntil(() -> pipes(t, bosun))
            .thenExecute(() -> t.assertTrue(t.getLevel().getBlockState(BlockPos.containing(bosun.show.stage.add(bosun.show.front.scale(1.1)).add(0, -0.5, 0))).is(Blocks.SNOW_BLOCK), "It digs in the ice"))
            .thenSucceed();
    }

    private static Player withFloat(GameTestHelper t) {
        Player guest = t.makeMockPlayer(GameType.SURVIVAL);
        guest.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FjordLife.GLASS_FLOAT.get(), 2));
        return guest;
    }

    private static void lend(GameTestHelper t, BosunSeal bosun, Player guest) {
        t.assertTrue(bosun.onGround(), "It hangs in the air");
        if (!bosun.owes()) bosun.mobInteract(guest, InteractionHand.MAIN_HAND);
        t.assertTrue(bosun.owes() && bosun.show != null, "It does not want it");
        t.assertTrue(guest.getMainHandItem().getCount() == 1, "It has taken " + (2 - guest.getMainHandItem().getCount()));
    }

    private static long floats(GameTestHelper t) { return all(t, ItemEntity.class).stream().filter(e -> e.getItem().is(FjordLife.GLASS_FLOAT)).count(); }

    /** One of the audience is hurt in the middle of it. It is over for all, and what was lent is given back. */
    private static void brokenOff(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<BosunSeal> all = seals(t, 5, 7, 9, 5, 9, 9);
        BosunSeal bosun = all.getFirst();
        Player guest = withFloat(t);
        t.startSequence()
            .thenWaitUntil(() -> lend(t, bosun, guest))
            .thenWaitUntil(() -> t.assertTrue(bosun.show != null && bosun.show.part() == Show.Part.BALANCE, "It never begins"))
            .thenExecute(() -> all.getLast().hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1))
            .thenExecute(() -> { for (BosunSeal one : all) t.assertTrue(one.show == null && !one.acts().busy(), "One of them goes on"); })
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!bosun.owes() && floats(t) == 1, "The float is gone: " + floats(t)))
            .thenSucceed();
    }

    /** Somebody breaks the ice under the bosun, or under one of those who watch. It is over for all, and what was lent is given back. */
    private static void noGround(GameTestHelper t, boolean stage) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<BosunSeal> all = seals(t, 5, 7, 9, 5, 9, 9);
        BosunSeal bosun = all.getFirst();
        Player guest = withFloat(t);
        t.startSequence()
            .thenWaitUntil(() -> lend(t, bosun, guest))
            .thenWaitUntil(() -> t.assertTrue(bosun.show != null && bosun.show.part() == Show.Part.BALANCE, "It never begins"))
            .thenExecute(() -> t.getLevel().removeBlock(BlockPos.containing(stage ? bosun.show.stage : bosun.show.seat(0)).below(), false))
            .thenIdle(7)
            .thenExecute(() -> { for (BosunSeal one : all) t.assertTrue(one.show == null && !one.acts().busy(), "One of them goes on"); })
            .thenExecute(() -> t.assertTrue(!bosun.owes() && floats(t) == 1, "The float is gone: " + floats(t)))
            .thenSucceed();
    }

    /** A float from somebody's hand: it begins at once, and if nothing is broken they get it back. */
    private static void ticket(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        BosunSeal bosun = seals(t, 5, 7, 9, 5, 9, 9).getFirst();
        Player guest = withFloat(t);
        t.startSequence()
            .thenWaitUntil(() -> lend(t, bosun, guest))
            .thenExecute(() -> bosun.show.falls = false)
            .thenWaitUntil(() -> t.assertTrue(bosun.show != null && bosun.show.part() == Show.Part.OVATION, "It never bows"))
            .thenExecute(() -> t.assertTrue(!bosun.owes() && floats(t) == 1, "It has not given it back: " + floats(t)))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- heavy weather
    private static GameTestSequence sings(GameTestHelper t, Figurehead she) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(she.onGround(), "She hangs in the air"))
            .thenExecute(() -> t.assertTrue(she.perform(t.getLevel()), "She does not sing"));
    }

    private static Figurehead she(GameTestHelper t, Vec3 at, Pig prey) {
        Figurehead one = t.spawn(FjordLife.THE_FIGUREHEAD.get(), at);
        one.setTarget(prey);
        return one;
    }

    private static void calm(GameTestHelper t, Figurehead she) { t.assertTrue(!she.acts().is(Figurehead.SONG) && !she.acts().is(Figurehead.ROLL) && !she.acts().is(Figurehead.BREAKER) && all(t, Breaker.class).isEmpty(), "It is not over yet"); }

    private static double aside(GameTestHelper t, Pig pig, double x, double z) { return t.relativeVec(pig.position()).distanceTo(new Vec3(x, 2, z)); }

    /** Whoever simply stands there slides, first to one side and then to the other, and then comes the sea. It is not too much, and afterwards everything is as it was. */
    private static void sweeps(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7, 2, 7.5));
        Figurehead she = she(t, new Vec3(3, 2, 7.5), pig);
        Map<BlockPos, BlockState> before = blocks(t);
        double[] far = {0};
        t.onEachTick(() -> {
            if (she.acts().is(Figurehead.ROLL)) far[0] = Math.max(far[0], aside(t, pig, 7, 7.5));
            t.assertTrue(pig.getHealth() >= 32, "That is too much: " + (40 - pig.getHealth()));
            t.assertFalse(pig.isInWall(), "Somebody is inside a block");
        });
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(she.acts().is(Figurehead.ROLL), "She does not finish her song"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40 && aside(t, pig, 7, 7.5) < 0.5, "The song alone does something"))
            .thenWaitUntil(() -> t.assertTrue(she.acts().is(Figurehead.BREAKER), "The deck rolls for ever"))
            .thenExecute(() -> t.assertTrue(far[0] > 1.2, "It has slid only " + far[0]))
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() < 37 && pig.hasEffect(ModEffects.CHILLED), "The sea has not come"))
            .thenWaitUntil(() -> calm(t, she))
            .thenExecute(() -> unchanged(t, before))
            .thenSucceed();
    }

    /** One crouches, one stands beside that one, one stands at a fence. All three stay where they are and get half of it at most. */
    private static void holds(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        t.setBlock(new BlockPos(9, 2, 10), Blocks.SPRUCE_FENCE);
        Pig low = somebody(t, new Vec3(8.5, 2, 7)), near = somebody(t, new Vec3(8.5, 2, 5.8)), rail = somebody(t, new Vec3(8.5, 2, 10.5));
        low.setShiftKeyDown(true);
        Figurehead she = she(t, new Vec3(3, 2, 7.5), low);
        for (Pig one : List.of(near, rail)) one.setTarget(she);
        t.onEachTick(() -> {
            for (Pig one : List.of(low, near, rail)) t.assertTrue(one.getHealth() >= 38, "It costs as much as without a hold: " + (40 - one.getHealth()));
            t.assertTrue(aside(t, low, 8.5, 7) < 0.6 && aside(t, near, 8.5, 5.8) < 0.6 && aside(t, rail, 8.5, 10.5) < 0.6, "Somebody has lost their hold");
        });
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(low.getHealth() < 40, "The sea has not come"))
            .thenWaitUntil(() -> calm(t, she))
            .thenSucceed();
    }

    /** Behind a wall one stays dry. */
    private static void wall(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int y = 2; y <= 4; y++) for (int k = 0; k < 3; k++) {
            t.setBlock(new BlockPos(7, y, 6 + k), Blocks.STONE);
            t.setBlock(new BlockPos(8 + k, y, 6), Blocks.STONE);
            t.setBlock(new BlockPos(8 + k, y, 8), Blocks.STONE);
        }
        Pig pig = somebody(t, new Vec3(8.6, 2, 7.5));
        Figurehead she = she(t, new Vec3(3, 2, 7.5), pig);
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(she.sea() != null, "There is no sea"))
            .thenWaitUntil(() -> calm(t, she))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It comes through the wall"))
            .thenSucceed();
    }

    /** A jetty three blocks wide, and nothing on either side or at its end. Nobody leaves it. */
    private static void edge(GameTestHelper t) {
        for (int x = 1; x < 11; x++) for (int z = 6; z <= 8; z++) t.setBlock(new BlockPos(x, 4, z), Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7.5, 5, 7.5));
        Figurehead she = she(t, new Vec3(3, 5, 7.5), pig);
        t.onEachTick(() -> t.assertTrue(t.relativeVec(pig.position()).y > 4.9, "Somebody has gone overboard"));
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() < 40, "The sea has not come"))
            .thenWaitUntil(() -> calm(t, she))
            .thenIdle(40)
            .thenSucceed();
    }

    /** Hit her while she sings and there is no storm. Then she lies aground, and feels everything half as much again. */
    private static void songBrokenOff(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7, 2, 7.5));
        Figurehead she = she(t, new Vec3(3, 2, 7.5), pig);
        t.onEachTick(() -> t.assertFalse(she.acts().is(Figurehead.ROLL), "The storm comes all the same"));
        sings(t, she)
            .thenIdle(12)
            .thenExecute(() -> {
                she.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), Figurehead.SILENCED);
                t.assertTrue(she.acts().is(Figurehead.AGROUND), "She goes on singing");
            })
            .thenIdle(25)
            .thenExecute(() -> {
                float before = she.getHealth();
                she.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - she.getHealth() - 6) < 0.1, "It cost her " + (before - she.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(!she.acts().busy(), "She never gets off again"))
            .thenSucceed();
    }

    /** The ice breaks under her while the deck heels. She is in the water, and nobody slides any farther. */
    private static void noIce(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7, 2, 7.5));
        Figurehead she = she(t, new Vec3(3.5, 2, 7.5), pig);
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(she.acts().is(Figurehead.ROLL) && she.acts().gone() >= 9, "She does not finish her song"))
            .thenExecute(() -> { for (int x = 2; x <= 4; x++) for (int z = 6; z <= 8; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.WATER); })
            .thenIdle(9)
            .thenExecute(() -> {
                t.assertFalse(she.acts().still(), "She goes on: " + she.acts().now());
                t.assertTrue(pig.getDeltaMovement().horizontalDistance() < 0.08, "The guest slides on: " + pig.getDeltaMovement());
                t.assertTrue(all(t, Breaker.class).isEmpty(), "There is a sea");
            })
            .thenSucceed();
    }

    /** She goes down while her sea is still running. It runs out, and nothing is left of it. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(10, 2, 7.5));
        Figurehead she = she(t, new Vec3(3, 2, 7.5), pig);
        Map<BlockPos, BlockState> before = blocks(t);
        Vec3[] left = {Vec3.ZERO};
        sings(t, she)
            .thenWaitUntil(() -> t.assertTrue(she.sea() != null && !she.sea().isRemoved(), "There is no sea"))
            .thenExecute(() -> she.kill(t.getLevel()))
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(all(t, Breaker.class).isEmpty(), "The sea is still there");
                left[0] = pig.position();
            })
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(pig.position().distanceTo(left[0]) < 0.05, "Something still pulls");
                unchanged(t, before);
            })
            .thenSucceed();
    }
}

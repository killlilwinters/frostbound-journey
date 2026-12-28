package dev.frostbound.wild.glacier;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/aurora_glacier.py as well. */
public final class GlacierTrials {
    private GlacierTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_glacier_slide", () -> GlacierTrials::slide);
        tests.register("wild_glacier_slide_flat", () -> GlacierTrials::slideFlat);
        tests.register("wild_glacier_slide_no_way", () -> GlacierTrials::slideNoWay);
        tests.register("wild_glacier_slide_broken_off", () -> GlacierTrials::slideBrokenOff);
        tests.register("wild_glacier_serac_falls", () -> GlacierTrials::falls);
        tests.register("wild_glacier_serac_misses", () -> GlacierTrials::misses);
        tests.register("wild_glacier_serac_curling", () -> GlacierTrials::curling);
        tests.register("wild_glacier_serac_dies", () -> GlacierTrials::dies);
        tests.register("wild_glacier_serac_no_room", () -> GlacierTrials::noRoom);
        tests.register("wild_glacier_serac_edge", () -> GlacierTrials::edge);
        tests.register("wild_glacier_slide_dug_away", () -> GlacierTrials::slideDugAway);
        tests.register("wild_glacier_serac_walled", () -> GlacierTrials::walled);
    }

    // ------------------------------------------------------------------------- for the tests of the fjord as well
    /** Every block of the arena, to compare it with afterwards. */
    public static Map<BlockPos, BlockState> blocks(GameTestHelper t) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (int x = 0; x < 15; x++) for (int y = 0; y < 8; y++) for (int z = 0; z < 15; z++) all.put(new BlockPos(x, y, z), t.getBlockState(new BlockPos(x, y, z)));
        return all;
    }

    public static void unchanged(GameTestHelper t, Map<BlockPos, BlockState> before) {
        before.forEach((p, state) -> t.assertTrue(t.getBlockState(p) == state, "A block has changed at " + p.toShortString() + ": " + t.getBlockState(p)));
    }

    /** Somebody who goes nowhere of its own accord but can be pushed, and who bears a little more than a pig does. */
    public static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    public static Vec3 way(GameTestHelper t, double x, double z) { return t.absoluteVec(new Vec3(x, 0, z)).subtract(t.absoluteVec(Vec3.ZERO)); }

    public static <T extends Entity> List<T> all(GameTestHelper t, Class<T> kind) { return t.getLevel().getEntitiesOfClass(kind, t.getBounds().inflate(4)); }

    // ------------------------------------------------------------------------- penguins
    /** Level at the top, three blocks down in steps of one, and level again. */
    private static void slope(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 1; y <= (x <= 4 ? 4 : x <= 6 ? 3 : x <= 8 ? 2 : 1); y++) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
    }

    private static List<TobogganPenguin> three(GameTestHelper t, int x, int... z) {
        List<TobogganPenguin> all = new ArrayList<>();
        for (int k : z) all.add(t.spawn(GlacierLife.TOBOGGAN_PENGUIN.get(), new BlockPos(x, 2, k)));
        return all;
    }

    private static Party party(List<TobogganPenguin> all) { return all.getFirst().party; }

    private static void setOut(GameTestHelper t, List<TobogganPenguin> all) {
        t.assertTrue(all.getFirst().onGround(), "It hangs in the air");
        if (party(all) == null) t.assertTrue(all.getFirst().perform(t.getLevel()), "They find no slope, or no way to it");
    }

    /** From behind a wall up to the top; nothing begins before the last one stands there; then all of them down, on the ground and never in it, and at the end they stand at the bottom. */
    private static void slide(GameTestHelper t) {
        slope(t);
        for (int z = 1; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(10, y, z), Blocks.STONE);
        List<TobogganPenguin> all = three(t, 12, 3, 5, 7);
        Map<BlockPos, BlockState> before = blocks(t);
        Party[] party = {null};
        boolean[] begun = {false}, met = {false};
        t.onEachTick(() -> {
            for (TobogganPenguin one : all) {
                t.assertFalse(one.isInWall(), "One of them is in the snow at " + t.relativeVec(one.position()));
                t.assertTrue(one.getHealth() == one.getMaxHealth(), "It hurts");
            }
            if (party[0] == null) return;
            TobogganPenguin bowled = party[0].line.get(all.size() - 2), last = party[0].line.getLast();
            if (!met[0] && bowled.acts().is(TobogganPenguin.BOWLED)) {
                met[0] = true;
                t.assertTrue(bowled.position().distanceTo(last.position()) < 1, "It falls over although the other one is still " + bowled.position().distanceTo(last.position()) + " away");
            }
            if (begun[0] || party[0].part() == Party.Part.GATHER) return;
            begun[0] = true;
            for (int k = 0; k < all.size(); k++) {
                double off = party[0].line.get(k).position().distanceTo(party[0].slope.at(-k * Slope.ROOM));
                t.assertTrue(off < 0.9, "It began while number " + k + " was " + off + " away");
            }
        });
        t.startSequence()
            .thenWaitUntil(() -> setOut(t, all))
            .thenExecute(() -> party[0] = party(all))
            .thenWaitUntil(() -> {
                t.assertTrue(party(all) != null || party[0].seen(), "They have given up in " + party[0].part());
                t.assertTrue(party[0].part() == Party.Part.ALONE, "They are not down yet");
            })
            .thenExecute(() -> t.assertTrue(t.relativeVec(party[0].line.getLast().position()).y > 4.5, "The one who pushed is down already"))
            .thenWaitUntil(() -> {
                t.assertTrue(party(all) != null || party[0].seen(), "They have given up in " + party[0].part());
                t.assertTrue(party[0].seen() && party(all) == null, "The last one is not down yet");
            })
            .thenExecute(() -> {
                t.assertTrue(met[0], "Nobody has been bowled over");
                for (TobogganPenguin one : all) t.assertTrue(t.relativeVec(one.position()).y < 2.2 && one.onGround() && !one.acts().busy(), "One of them has stayed at " + t.relativeVec(one.position()));
                unchanged(t, before);
            })
            .thenSucceed();
    }

    /** No slope, no scene. */
    private static void slideFlat(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        never(t, three(t, 7, 4, 7, 10));
    }

    /** There is a slope, but a wall all round them. */
    private static void slideNoWay(GameTestHelper t) {
        slope(t);
        for (int y = 2; y <= 6; y++) for (int k = 1; k <= 4; k++) {
            t.setBlock(new BlockPos(9, y, k), Blocks.STONE);
            t.setBlock(new BlockPos(9 + k, y, 4), Blocks.STONE);
        }
        never(t, three(t, 11, 1, 2, 3));
    }

    private static void never(GameTestHelper t, List<TobogganPenguin> all) {
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.getFirst().onGround(), "It hangs in the air"))
            .thenExecuteFor(40, () -> t.assertFalse(all.getFirst().perform(t.getLevel()), "They set out all the same"))
            .thenExecute(() -> { for (TobogganPenguin one : all) t.assertFalse(one.acts().busy() || one.errand().busy() || one.party != null, "It plays its scene all the same"); })
            .thenSucceed();
    }

    /** Somebody hits one of them on the way down: all get up where they are, and none of them is stuck in anything. */
    private static void slideBrokenOff(GameTestHelper t) {
        slope(t);
        List<TobogganPenguin> all = three(t, 11, 4, 7, 10);
        t.startSequence()
            .thenWaitUntil(() -> setOut(t, all))
            .thenWaitUntil(() -> t.assertTrue(party(all) != null && party(all).part() == Party.Part.SLIDE, "They do not slide"))
            .thenIdle(12)
            .thenExecute(() -> party(all).line.getFirst().hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1))
            .thenExecute(() -> { for (TobogganPenguin one : all) t.assertTrue(one.party == null && !one.acts().busy(), "One of them goes on"); })
            .thenIdle(40)
            .thenExecute(() -> { for (TobogganPenguin one : all) t.assertTrue(one.isAlive() && !one.isInWall() && one.getHealth() >= 7, "One of them has come to harm"); })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the serac
    private static Serac tower(GameTestHelper t, Vec3 at, Pig prey) {
        Serac one = t.spawn(GlacierLife.SERAC.get(), at);
        one.setTarget(prey);
        return one;
    }

    private static GameTestSequence topples(GameTestHelper t, Serac tower) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(tower.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(tower.perform(t.getLevel()), "It does not fall"));
    }

    private static void nothingLeft(GameTestHelper t) { t.assertTrue(all(t, Growler.class).isEmpty() && all(t, GlacierCrack.class).isEmpty(), "Something is left lying about"); }

    /** Whoever stays where they are gets it on the head; and when it has put itself together again nothing shows that anything has happened. */
    private static void falls(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7.5, 2, 6.5));
        Serac tower = tower(t, new Vec3(4.5, 2, 6.5), pig);
        Map<BlockPos, BlockState> before = blocks(t);
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() >= 32, "That is too much: " + (40 - pig.getHealth()));
            t.assertFalse(pig.isInWall(), "Somebody is inside a block");
        });
        topples(t, tower)
            .thenWaitUntil(() -> t.assertTrue(tower.crack() != null && tower.acts().is(Serac.TOPPLE), "There is no crack"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurts before it falls"))
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() <= 35.5F && pig.hasEffect(ModEffects.CHILLED), "It has not hit anybody"))
            .thenExecute(() -> t.assertTrue(tower.standing() == 0 && tower.loose().size() == 3, "It is not in pieces: " + tower.loose().size()))
            .thenWaitUntil(() -> t.assertTrue(tower.standing() == Serac.ALL && !tower.acts().busy(), "It is not whole again: " + tower.standing()))
            .thenWaitUntil(() -> nothingLeft(t))
            .thenExecute(() -> unchanged(t, before))
            .thenSucceed();
    }

    /** It has made up its mind and the crack runs. Then one goes round behind it. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(9, 2, 7.5));
        Serac tower = tower(t, new Vec3(6.5, 2, 7.5), pig);
        topples(t, tower)
            .thenWaitUntil(() -> t.assertTrue(tower.acts().gone() > Serac.AIM, "It is still aiming"))
            .thenExecute(() -> pig.setPos(tower.position().add(way(t, -2, 0))))
            .thenWaitUntil(() -> t.assertTrue(tower.loose().size() == 3, "It does not burst"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurt all the same"))
            .thenSucceed();
    }

    /** One of the pieces is struck straight back at the foot. That one does not come back, it costs more than the blow alone, and the tower is shorter. */
    private static void curling(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(9.5, 2, 7.5));
        Serac tower = tower(t, new Vec3(6.5, 2, 7.5), pig);
        Player friend = t.makeMockPlayer(GameType.SURVIVAL);
        float[] had = {0};
        Growler[] stone = {null};
        boolean[] shaken = {false};
        t.onEachTick(() -> shaken[0] |= tower.acts().is(Serac.STRUCK));
        topples(t, tower)
            .thenWaitUntil(() -> t.assertTrue(tower.acts().is(Serac.ALONE) && tower.loose().size() == 3, "It does not burst"))
            .thenIdle(6)
            .thenExecute(() -> {
                pig.discard();
                stone[0] = tower.loose().getLast();
                Vec3 to = tower.position().subtract(stone[0].position());
                friend.setPos(stone[0].position().subtract(to.normalize()));
                friend.setXRot(0);
                friend.setYRot((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90);
                had[0] = tower.getHealth();
                t.assertTrue(stone[0].hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 1), "It cannot be struck");
            })
            .thenWaitUntil(() -> t.assertTrue(stone[0].isRemoved(), "It does not burst"))
            .thenExecute(() -> t.assertTrue(had[0] - tower.getHealth() >= Serac.LOSS + Serac.OWN_GOAL, "It cost it only " + (had[0] - tower.getHealth())))
            .thenWaitUntil(() -> t.assertTrue(tower.loose().isEmpty() && !tower.acts().busy(), "The others do not come back"))
            .thenExecute(() -> t.assertTrue(shaken[0], "It does not notice that it has been hit"))
            .thenExecute(() -> t.assertTrue(tower.standing() != Serac.ALL && Serac.tall(tower.standing()) < Serac.tall(Serac.ALL), "It is as tall as before"))
            .thenSucceed();
    }

    /** One dies while its pieces are under way, the other is gone from one tick to the next while the crack is open, as if its chunk had been unloaded. Nothing stays behind of either. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7.5, 2, 4)), other = somebody(t, new Vec3(7.5, 2, 11));
        Serac first = tower(t, new Vec3(4.5, 2, 4), pig);
        Serac[] second = {null};
        Map<BlockPos, BlockState> before = blocks(t);
        topples(t, first)
            .thenWaitUntil(() -> t.assertTrue(first.loose().size() == 3, "It does not burst"))
            .thenIdle(5)
            .thenExecute(() -> {
                first.kill(t.getLevel());
                second[0] = tower(t, new Vec3(4.5, 2, 11), other);
            })
            .thenWaitUntil(() -> t.assertTrue(second[0].onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(second[0].perform(t.getLevel()), "The other one does not fall"))
            .thenWaitUntil(() -> t.assertTrue(second[0].crack() != null && second[0].acts().gone() > 20, "There is no crack"))
            .thenExecute(() -> second[0].discard())
            .thenWaitUntil(() -> nothingLeft(t))
            .thenExecute(() -> unchanged(t, before))
            .thenSucceed();
    }

    /** With its back to the wall and a wall before it. It knows that. */
    private static void noRoom(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 1; z < 14; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(8, y, z), Blocks.STONE);
        Serac tower = tower(t, new Vec3(6.5, 2, 7.5), somebody(t, new Vec3(9.5, 2, 7.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(tower.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(tower.perform(t.getLevel()), "It falls through a wall"))
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(tower.acts().busy(), "It falls all the same"))
            .thenSucceed();
    }

    /** On a ridge three blocks wide with nothing on either side. It may hurt, but nobody goes over the edge. */
    private static void edge(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 6; z <= 8; z++) t.setBlock(new BlockPos(x, 3, z), Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7.2, 4, 7.9));
        Serac tower = tower(t, new Vec3(4.5, 4, 7.5), pig);
        tower.stands(0b0110);                                                                                     // the arena is not high enough up here for all of it
        t.onEachTick(() -> t.assertTrue(t.relativeVec(pig.position()).y > 3.9, "Somebody has been pushed over the edge"));
        topples(t, tower)
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() < 40, "It has not hit anybody"))
            .thenIdle(80)
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- what they need is taken away
    /** They are on their way down and somebody digs the slope away: nobody glides on over the hole. */
    private static void slideDugAway(GameTestHelper t) {
        slope(t);
        List<TobogganPenguin> all = three(t, 11, 4, 7, 10);
        t.startSequence()
            .thenWaitUntil(() -> setOut(t, all))
            .thenWaitUntil(() -> t.assertTrue(party(all) != null && party(all).part() == Party.Part.SLIDE, "They do not slide"))
            .thenIdle(12)
            .thenExecute(() -> { for (int x = 5; x <= 8; x++) for (int z = 1; z < 14; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR); })
            .thenIdle(10)
            .thenExecute(() -> { for (TobogganPenguin one : all) t.assertTrue(one.party == null && !one.acts().busy() && !one.errand().busy(), "One of them goes on: " + one.acts().now()); })
            .thenIdle(20)
            .thenWaitUntil(() -> {
                for (TobogganPenguin one : all) t.assertTrue(one.onGround() && !one.isInWall() && one.getHealth() == one.getMaxHealth(), "One of them has come to harm at " + t.relativeVec(one.position()));
            })
            .thenSucceed();
    }

    /** The crack runs, and somebody puts up a wall across it: it stays where it is, whole, and the crack closes. */
    private static void walled(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(7.5, 2, 6.5));
        Serac tower = tower(t, new Vec3(4.5, 2, 6.5), pig);
        topples(t, tower)
            .thenWaitUntil(() -> t.assertTrue(tower.crack() != null && tower.acts().gone() > Serac.AIM, "There is no crack"))
            .thenExecute(() -> { for (int z = 5; z <= 8; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE); })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(!tower.acts().is(Serac.TOPPLE) && tower.standing() == Serac.ALL && tower.crack() == null, "It falls all the same");
                nothingLeft(t);
                t.assertTrue(pig.getHealth() == 40, "It hurt all the same");
            })
            .thenSucceed();
    }
}

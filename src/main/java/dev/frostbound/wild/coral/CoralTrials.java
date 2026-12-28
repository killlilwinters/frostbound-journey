package dev.frostbound.wild.coral;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/frost_coral_caverns.py as well. */
public final class CoralTrials {
    private CoralTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_coral_chandelier", () -> CoralTrials::chandelier);
        tests.register("wild_coral_chandelier_four", () -> CoralTrials::four);
        tests.register("wild_coral_chandelier_alone", () -> CoralTrials::tooFew);
        tests.register("wild_coral_chandelier_low", () -> CoralTrials::tooLow);
        tests.register("wild_coral_chandelier_hurt", () -> CoralTrials::hurt);
        tests.register("wild_coral_jelly_bounces", () -> CoralTrials::bounces);
        tests.register("wild_coral_lure_catches", () -> CoralTrials::catches);
        tests.register("wild_coral_lure_cover", () -> CoralTrials::cover);
        tests.register("wild_coral_lure_behind", () -> CoralTrials::behind);
        tests.register("wild_coral_lure_fed", () -> CoralTrials::fed);
        tests.register("wild_coral_lure_chokes", () -> CoralTrials::chokes);
        tests.register("wild_coral_lure_ledge", () -> CoralTrials::ledge);
        tests.register("wild_coral_lure_dies", () -> CoralTrials::dies);
        tests.register("wild_coral_lure_guest", () -> CoralTrials::guest);
        tests.register("wild_coral_lure_no_way", () -> CoralTrials::noWay);
        tests.register("wild_coral_lure_place", () -> CoralTrials::place);
        tests.register("wild_coral_chandelier_ground_gone", () -> CoralTrials::groundGone);
        tests.register("wild_coral_lure_unloaded", () -> CoralTrials::unloaded);
        tests.register("wild_coral_lure_stands_still", () -> CoralTrials::standsStill);
        tests.register("wild_coral_lure_taken_away", () -> CoralTrials::takenAway);
        tests.register("wild_coral_lure_leaves", () -> CoralTrials::leaves);
        tests.register("wild_coral_lure_prey_gone", () -> CoralTrials::preyGone);
    }

    // ------------------------------------------------------------------------------------------- the chandelier
    private static List<ChandelierJelly> jellies(GameTestHelper t, int many) {
        List<ChandelierJelly> all = new ArrayList<>();
        for (int k = 0; k < many; k++) all.add(t.spawn(CoralLife.CHANDELIER_JELLY.get(), new Vec3(2.5 + k % 2 * 1.4, 2.6 + k * 0.6, 4.5 + k * 1.3)));
        return all;
    }

    /** Null if it has not even begun: a step that fails does not keep the next one from being tried. */
    private static boolean is(@Nullable Chandelier one, Chandelier.Part part) { return one != null && one.part() == part; }

    private static boolean floats(ChandelierJelly one) { return one.isAlive() && !one.onGround(); }

    /** A wall stands between them and the only place where there is room. They go round it; nobody lights before all are there; the last one is late; and in the end nothing is left of it. */
    private static void chandelier(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        List<ChandelierJelly> all = jellies(t, 5);
        Chandelier[] one = {null};
        t.onEachTick(() -> {
            if (one[0] == null || one[0].part() != Chandelier.Part.GATHER) return;
            for (ChandelierJelly j : all) t.assertTrue(!j.isLit() && j.place() == ChandelierJelly.ALONE && (!j.acts().busy() || j.acts().is(ChandelierJelly.WAIT)), "It has begun, and not everybody is there");
        });
        t.startSequence()
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(all.getFirst().perform(t.getLevel()), "They find no place for it");
                one[0] = all.getFirst().chandelier;
            })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.JOIN), "They never get together"))
            .thenExecute(() -> { for (ChandelierJelly j : all) t.assertTrue(j.position().distanceTo(one[0].place(j)) < 0.12, "One is not in its place: " + j.position().distanceTo(one[0].place(j))); })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.DUD), "They never light"))
            .thenExecute(() -> t.assertTrue(all.stream().filter(ChandelierJelly::isLit).count() == 4 && !one[0].late().isLit(), "It should be the last one that does not light"))
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.POKE), "Nobody helps it"))
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.SHINE), "It never lights"))
            .thenExecute(() -> {
                t.assertTrue(all.stream().allMatch(ChandelierJelly::isLit), "One of them is dark");
                t.assertTrue(all.stream().filter(j -> j.place() == ChandelierJelly.RING).count() == 3 && all.stream().filter(j -> j.place() == ChandelierJelly.LOW).count() == 1, "They do not hold on to each other");
            })
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(j -> j.chandelier == null), "It is never over"))
            .thenExecute(() -> t.assertTrue(all.stream().noneMatch(j -> j.isLit() || j.acts().busy() || j.place() != ChandelierJelly.ALONE), "Something is left of it"))
            .thenSucceed();
    }

    /** Four are only two in the ring, and those hang opposite each other: whoever goes over to the other one goes round all the same, and not through the string in the middle. */
    private static void four(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<ChandelierJelly> all = jellies(t, 4);
        Chandelier[] one = {null};
        double[] near = {9}, step = {0};
        Vec3[] last = {null};
        t.onEachTick(() -> {
            if (!is(one[0], Chandelier.Part.OVER) && !is(one[0], Chandelier.Part.POKE) && !is(one[0], Chandelier.Part.BACK)) return;
            Vec3 at = one[0].all.get(2).position();
            near[0] = Math.min(near[0], at.subtract(one[0].all.getFirst().position()).horizontalDistance());
            if (last[0] != null) step[0] = Math.max(step[0], at.distanceTo(last[0]));
            last[0] = at;
        });
        t.startSequence()
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(all.getFirst().perform(t.getLevel()), "They find no place for it");
                one[0] = all.getFirst().chandelier;
            })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.POKE), "Nobody helps it"))
            .thenExecute(() -> {
                double far = one[0].all.get(2).position().distanceTo(one[0].late().position());
                t.assertTrue(far > 0.8 && far < 1.1, "It pokes from " + far);
            })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.SHINE), "It never lights"))
            .thenExecute(() -> t.assertTrue(near[0] > 1.6 && step[0] < 0.25, "It came as near to the middle as " + near[0] + ", and " + step[0] + " in one tick"))
            .thenSucceed();
    }

    private static void tooFew(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<ChandelierJelly> all = jellies(t, 3);
        t.startSequence().thenIdle(5).thenExecute(() -> t.assertFalse(all.getFirst().perform(t.getLevel()), "Three do not make a chandelier")).thenSucceed();
    }

    /** Under a low ceiling there is no room for it. */
    private static void tooLow(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 6, z), Blocks.STONE);
        List<ChandelierJelly> all = new ArrayList<>();
        for (int k = 0; k < 5; k++) all.add(t.spawn(CoralLife.CHANDELIER_JELLY.get(), new Vec3(3.5 + k * 1.5, 3, 7.5)));
        t.startSequence().thenIdle(5).thenExecute(() -> t.assertFalse(all.getFirst().perform(t.getLevel()) || all.stream().anyMatch(j -> j.chandelier != null || j.errand().busy()), "They want to hang through the ceiling")).thenSucceed();
    }

    /** One of them is hurt, and none of them stays behind. */
    private static void hurt(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<ChandelierJelly> all = jellies(t, 5);
        Chandelier[] one = {null};
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                t.assertTrue(all.getFirst().perform(t.getLevel()), "They find no place for it");
                one[0] = all.getFirst().chandelier;
            })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.DUD), "They never light"))
            .thenExecute(() -> {
                all.get(2).hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1);
                t.assertTrue(all.stream().allMatch(j -> j.chandelier == null && !j.isLit() && !j.acts().busy() && j.place() == ChandelierJelly.ALONE), "Some go on as if nothing had happened");
            })
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(all.stream().allMatch(CoralTrials::floats), "One has fallen down"))
            .thenSucceed();
    }

    /** Down on it, up again, and it does not hurt to come down beside it either. */
    private static void bounces(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        ChandelierJelly jelly = t.spawn(CoralLife.CHANDELIER_JELLY.get(), new Vec3(7.5, 2.4, 7.5));
        jelly.setNoAi(true);
        Pig pig = somebody(t, new Vec3(7.5, 5.5, 7.5));
        double[] top = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(pig.getDeltaMovement().y > 0.5, "It does not bounce"))
            .thenExecute(jelly::discard)
            .thenExecuteFor(12, () -> top[0] = Math.max(top[0], pig.getY()))
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "It never comes down"))
            .thenExecute(() -> {
                t.assertTrue(top[0] - t.absoluteVec(new Vec3(0, 3.3, 0)).y > 1.8, "That was not high");
                t.assertTrue(pig.getHealth() == 40, "It has hurt itself");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the lure
    /** Somebody who goes nowhere of its own accord but can be pushed, and who bears a little more than a pig does. */
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    private static TheLure lure(GameTestHelper t, Vec3 at, Pig prey) {
        TheLure one = t.spawn(CoralLife.THE_LURE.get(), at);
        one.setTarget(prey);
        return one;
    }

    private static GameTestSequence opened(GameTestHelper t, TheLure lure) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lure.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                t.assertTrue(lure.isHidden() && !lure.bait().isEmpty(), "One can see it, or it has nothing to show");
                t.assertTrue(lure.perform(t.getLevel()), "It does not open");
            });
    }

    /** Whoever stands still is swallowed, bitten once and spat out. It never takes long, it is never too much, and afterward it is out of breath. */
    private static void catches(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(8, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        int[] held = {0};
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() >= 34, "That is too much: " + (40 - pig.getHealth()));
            t.assertFalse(pig.isInWall(), "It is inside a block");
            if (lure.acts().is(TheLure.CHOMP) || lure.acts().is(TheLure.SPIT) && lure.acts().gone() < 8) held[0]++;
        });
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP), "It gets nobody"))
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() < 40, "It does not bite"))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.GASP), "It is not out of breath"))
            .thenExecute(() -> t.assertTrue(held[0] <= 30, "It holds them too long: " + held[0]))
            .thenWaitUntil(() -> t.assertTrue(pig.onGround() && pig.distanceTo(lure) > 2, "It does not let go"))
            .thenExecute(() -> {
                float before = lure.getHealth();
                lure.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - lure.getHealth() - 6) < 0.1, "It cost it " + (before - lure.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(lure.isHidden(), "It does not go back into the ice"))
            .thenSucceed();
    }

    private static boolean asItWas(Pig pig) { return !pig.isInvisible() && Math.abs(pig.getScale() - 1) < 0.01 && pig.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Curious); }

    /** A pig sees it past the end of a wall and comes on its own legs, puts its nose to the thing, and only then the mouth opens. It is swallowed, comes out again as it was, and goes its way. Nothing of it hurts. */
    private static void guest(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 1; z <= 4; z++) t.setBlock(new BlockPos(7, 2, z), Blocks.STONE);
        Pig pig = t.spawn(EntityTypes.PIG, new Vec3(10.5, 2, 4.5));
        TheLure lure = t.spawn(CoralLife.THE_LURE.get(), new Vec3(3.5, 2, 7.5));
        boolean[] gone = {false};
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "It has hurt a guest");
            t.assertFalse(pig.isInWall(), "It is inside a block");
            if (lure.isHidden() && !gone[0]) t.assertTrue(asItWas(pig) || lure.guest() != null, "Something is wrong with it before anything has happened");
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lure.onGround() && pig.onGround() && lure.perform(t.getLevel()), "Nobody is curious"))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.OPEN), "It does not open: " + lure.guest().part() + " " + pig.distanceTo(lure)))
            .thenExecute(() -> {
                gone[0] = true;
                t.assertTrue(pig.distanceTo(lure) < 2.2, "It has opened, and nobody was there: " + pig.distanceTo(lure));
            })
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.INHALE), "It does not breathe in"))
            .thenExecute(() -> t.assertTrue(pig.distanceTo(lure) > 2.2, "It does not run"))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP) && pig.isInvisible() && pig.getScale() < 0.6, "It is not swallowed: " + lure.acts().now() + " " + pig.distanceTo(lure)))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.GASP) && !pig.isInvisible() && pig.getScale() == 1, "It is not given back"))
            .thenWaitUntil(() -> t.assertTrue(pig.onGround() && pig.distanceTo(lure) > 2.5, "It is not thrown out"))
            .thenWaitUntil(() -> t.assertTrue(asItWas(pig) && lure.guest() == null, "It never has enough of it"))
            .thenSucceed();
    }

    /** From behind a wall without a gap nobody comes, and nothing begins. */
    private static void noWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int z = 0; z <= 14; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.GLASS);
        Pig pig = t.spawn(EntityTypes.PIG, new Vec3(10.5, 2, 7.5));
        TheLure lure = t.spawn(CoralLife.THE_LURE.get(), new Vec3(3.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lure.onGround() && pig.onGround(), "They hang in the air"))
            .thenExecuteFor(20, () -> t.assertFalse(lure.perform(t.getLevel()) || lure.acts().busy(), "It calls somebody who cannot come"))
            .thenSucceed();
    }

    /** Behind a wall there is no wind. */
    private static void cover(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(8, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        opened(t, lure)
            .thenExecute(() -> { for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE); })
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.GASP), "It never stops"))
            .thenExecute(() -> {
                t.assertTrue(pig.getHealth() == 40, "It hurt all the same");
                t.assertTrue(pig.position().distanceTo(t.absoluteVec(new Vec3(8, 2, 7.5))) < 0.3, "It pulls through walls: " + t.relativeVec(pig.position()));
            })
            .thenSucceed();
    }

    /** It has only one mouth. */
    private static void behind(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(10, 2, 7.5));
        TheLure lure = lure(t, new Vec3(6.5, 2, 7.5), pig);
        Vec3 back = t.absoluteVec(new Vec3(3.5, 2, 7.5));
        opened(t, lure)
            .thenExecute(() -> pig.setPos(back))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.GASP), "It never stops"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40 && pig.position().distanceTo(back) < 0.3, "It got it from behind"))
            .thenSucceed();
    }

    /** One loaf is all it wants. The others are still there, and it leaves everybody alone. */
    private static void fed(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(8.4, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        ItemEntity[] bread = {null};
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.INHALE), "It does not breathe in"))
            .thenExecute(() -> {
                bread[0] = t.spawnItem(Items.BREAD, new Vec3(5.6, 2.6, 7.5));
                bread[0].setItem(new ItemStack(Items.BREAD, 3));
            })
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.FED), "It does not want it"))
            .thenExecute(() -> t.assertTrue(bread[0].isAlive() && bread[0].getItem().getCount() == 2, "It has eaten " + (3 - bread[0].getItem().getCount())))
            .thenWaitUntil(() -> t.assertTrue(lure.isHidden() && !lure.acts().busy(), "It does not go back into the ice"))
            .thenExecute(() -> {
                t.assertTrue(pig.getHealth() == 40, "It hurt all the same");
                t.assertFalse(lure.ready(pig), "It has not had enough");
            })
            .thenSucceed();
    }

    /** Whatever else flies into its mouth gets stuck there, and comes out again as it was. */
    private static void chokes(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(8.4, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        ItemEntity[] thing = {null};
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.INHALE), "It does not breathe in"))
            .thenExecute(() -> thing[0] = t.spawnItem(Items.COBBLESTONE, new Vec3(5.6, 2.6, 7.5)))
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOKE), "It does not choke"))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(thing[0].isAlive() && thing[0].getItem().is(Items.COBBLESTONE) && thing[0].getItem().getCount() == 1, "The stone is gone");
                t.assertTrue(pig.getHealth() == 40, "It hurt all the same");
            })
            .thenSucceed();
    }

    /** Between the two the ground is missing. Nobody falls into the hole. */
    private static void ledge(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, x < 5 || x > 6 ? 5 : 1, z), x < 5 || x > 6 ? Blocks.PACKED_ICE : Blocks.LAVA);
        Pig pig = somebody(t, new Vec3(8.2, 6, 7.5));
        TheLure lure = lure(t, new Vec3(3.4, 6, 7.5), pig);
        double floor = pig.getY();
        t.onEachTick(() -> t.assertTrue(pig.getY() > floor - 0.5, "It has fallen"));
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.GASP), "It never stops"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It came across"))
            .thenSucceed();
    }

    /** It dies with somebody in its mouth. They are free, and what it had on the thread lies there. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);                                                                              // not on ice: there one slides on by oneself
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        ItemStack[] bait = {ItemStack.EMPTY};
        Vec3[] left = {Vec3.ZERO};
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP), "It gets nobody"))
            .thenExecute(() -> {
                bait[0] = lure.bait().copy();
                lure.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 500);
                t.assertTrue(lure.isDeadOrDying(), "It cannot be killed");
            })
            .thenIdle(12)
            .thenExecute(() -> {
                left[0] = pig.position();
                t.assertItemEntityPresent(bait[0].getItem());
            })
            .thenIdle(15)
            .thenExecute(() -> t.assertTrue(pig.position().distanceTo(left[0]) < 0.05, "Something still pulls"))
            .thenSucceed();
    }

    /** Ice, coral or rock under it, level all round, a roof over it: and the light of the reef does not keep it away. */
    private static void place(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 7, z), Blocks.STONE);
        t.setBlock(new BlockPos(10, 1, 10), Blocks.OAK_PLANKS);
        t.setBlock(new BlockPos(3, 2, 10), Blocks.STONE);
        Block shining = ReefBlocks.LUMINOUS_KELP_PILLAR.get();
        for (BlockPos p : List.of(new BlockPos(7, 2, 4), new BlockPos(4, 2, 7))) t.setBlock(p, shining);
        t.setBlock(new BlockPos(10, 1, 5), ReefBlocks.CORAL.get(ReefBlocks.Hue.CYAN).get());
        BlockPos good = new BlockPos(7, 2, 7);
        t.startSequence()
            .thenWaitUntil(() -> t.assertFalse(List.of(good, new BlockPos(10, 2, 5), new BlockPos(10, 2, 10), new BlockPos(4, 2, 10)).stream().anyMatch(p -> t.getLevel().canSeeSky(t.absolutePos(p))), "The roof throws no shadow"))                 // light takes its time
            .thenExecute(() -> {
                BlockPos at = t.absolutePos(good);
                t.assertTrue(TheLure.bed(t.getLevel(), at), "It does not want to lie there");
                t.assertTrue(TheLure.bed(t.getLevel(), t.absolutePos(new BlockPos(10, 2, 5))), "It does not want to lie in coral");
                t.assertTrue(TheLure.canLurk(CoralLife.THE_LURE.get(), t.getLevel(), EntitySpawnReason.SPAWNER, at, t.getLevel().getRandom()), "The game does not let it");
                t.assertFalse(TheLure.bed(t.getLevel(), t.absolutePos(new BlockPos(10, 2, 10))), "It lies under the boards of somebody's floor");
                t.assertFalse(TheLure.bed(t.getLevel(), t.absolutePos(new BlockPos(4, 2, 10))), "It lies against a step");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- what it takes is taken away
    /** The ground under the chandelier is dug away. It is over for all of them. */
    private static void groundGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        List<ChandelierJelly> all = jellies(t, 5);
        Chandelier[] one = {null};
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                t.assertTrue(all.getFirst().perform(t.getLevel()), "They find no place for it");
                one[0] = all.getFirst().chandelier;
            })
            .thenWaitUntil(() -> t.assertTrue(is(one[0], Chandelier.Part.DUD), "They never light"))
            .thenExecute(() -> {
                Vec3 crown = t.relativeVec(one[0].place(one[0].all.getFirst()));
                t.setBlock(BlockPos.containing(crown.x, 1.5, crown.z), Blocks.AIR);
            })
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(all.stream().allMatch(j -> j.chandelier == null && !j.isLit() && !j.acts().busy() && j.place() == ChandelierJelly.ALONE), "They hang there as if nothing had happened"))
            .thenSucceed();
    }

    private static boolean small(LivingEntity one) { return one.getScale() < 0.6; }

    private static GameTestSequence swallowed(GameTestHelper t, TheLure lure, Pig pig) { return opened(t, lure).thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP) && small(pig), "It gets nobody")); }

    /** It is unloaded with somebody in its mouth: nobody stays small, and everybody can be seen. */
    private static void unloaded(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(6.5, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        swallowed(t, lure, pig)
            .thenExecute(() -> lure.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK))
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(asItWas(pig), "It has stayed in there: " + pig.getScale()))
            .thenSucceed();
    }

    /** Somebody is taken away from there, and with nobody near it the lure no longer moves: it is still there, but it never opens its mouth. */
    private static void standsStill(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(6.5, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        swallowed(t, lure, pig)
            .thenExecute(() -> lure.setNoAi(true))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(asItWas(pig), "It has stayed in there: " + pig.getScale()))
            .thenSucceed();
    }

    /** Whoever is somewhere else before the mouth is shut is not bitten, and it has nothing to chew. */
    private static void takenAway(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(6.5, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP), "It gets nobody"))
            .thenExecute(() -> pig.setPos(t.absoluteVec(new Vec3(11.5, 2, 7.5))))
            .thenIdle(9)
            .thenExecute(() -> {
                t.assertTrue(pig.getHealth() == 40 && asItWas(pig), "It bites from afar: " + pig.getHealth());
                t.assertFalse(lure.acts().is(TheLure.CHOMP) || lure.acts().is(TheLure.SPIT), "It chews on nothing");
            })
            .thenSucceed();
    }

    /** A player leaves the game in its mouth. They are as large as ever, and nothing of it is saved with them. */
    private static void leaves(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        TheLure lure = t.spawn(CoralLife.THE_LURE.get(), new Vec3(3.5, 2, 7.5));
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(8, 2, 7.5)));
        lure.setTarget(p);
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.INHALE), "It does not breathe in"))
            .thenExecute(() -> p.setPos(t.absoluteVec(new Vec3(4.4, 2, 7.5))))                                          // nobody at the other end of this connection lets themselves be drawn there
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.CHOMP) && small(p), "It gets nobody"))
            .thenExecute(() -> {
                t.assertTrue(p.getAttribute(Attributes.SCALE).getPermanentModifiers().isEmpty(), "It is saved with them");
                CitadelTests.leave(p);
                t.assertTrue(p.getScale() == 1 && !p.isInvisible(), "They have left as they were in there: " + p.getScale());
            })
            .thenIdle(9)
            .thenExecute(() -> t.assertFalse(lure.acts().is(TheLure.CHOMP) || lure.acts().is(TheLure.SPIT), "It chews on nothing"))
            .thenSucceed();
    }

    /** Nobody is there any more: it stops breathing in. */
    private static void preyGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.PACKED_ICE);
        Pig pig = somebody(t, new Vec3(8, 2, 7.5));
        TheLure lure = lure(t, new Vec3(3.5, 2, 7.5), pig);
        lure.targetSelector.removeAllGoals(goal -> true);
        opened(t, lure)
            .thenWaitUntil(() -> t.assertTrue(lure.acts().is(TheLure.INHALE), "It does not breathe in"))
            .thenExecute(pig::discard)
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(lure.acts().is(TheLure.INHALE), "It breathes in and nobody is there"))
            .thenWaitUntil(() -> t.assertTrue(lure.isHidden(), "It does not go back into the ice"))
            .thenSucceed();
    }
}

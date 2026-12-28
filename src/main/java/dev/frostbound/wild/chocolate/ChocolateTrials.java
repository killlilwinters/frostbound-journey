package dev.frostbound.wild.chocolate;

import dev.frostbound.wild.Act;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/chocolate_river_valley.py as well. */
public final class ChocolateTrials {
    private ChocolateTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_chocolate_pig", () -> ChocolateTrials::pig);
        tests.register("wild_chocolate_pig_no_river", () -> ChocolateTrials::noRiver);
        tests.register("wild_chocolate_pig_robbed", () -> ChocolateTrials::robbed);
        tests.register("wild_chocolate_unset_casts", () -> ChocolateTrials::casts);
        tests.register("wild_chocolate_unset_misses", () -> ChocolateTrials::misses);
        tests.register("wild_chocolate_unset_snowball", () -> ChocolateTrials::snowball);
        tests.register("wild_chocolate_unset_fire", () -> ChocolateTrials::fire);
        tests.register("wild_chocolate_unset_seeps", () -> ChocolateTrials::seeps);
        tests.register("wild_chocolate_unset_powder_snow", () -> ChocolateTrials::powderSnow);
        tests.register("wild_chocolate_unset_pickaxe", () -> ChocolateTrials::pickaxe);
        tests.register("wild_chocolate_cast_opens", () -> ChocolateTrials::opens);
        tests.register("wild_chocolate_unset_dies", () -> ChocolateTrials::dies);
        tests.register("wild_chocolate_pig_dug_away", () -> t -> disturbed(t, TrufflePig.DIG));
        tests.register("wild_chocolate_pig_drained", () -> t -> disturbed(t, TrufflePig.ROLL));
        tests.register("wild_chocolate_unset_softens", () -> ChocolateTrials::softens);
    }

    // ------------------------------------------------------------------------------------------- the pig
    /** A bank with the river along it. */
    private static void river(GameTestHelper t) {
        WildTests.floor(t, SweetBlocks.MINT_SUGAR_GRASS.get());
        for (int x = 11; x <= 12; x++) for (int z = 2; z <= 12; z++) t.setBlock(new BlockPos(x, 1, z), SweetBlocks.LIQUID_CHOCOLATE.get());
    }

    /** Round a wall to the bank, and then one thing after the other. The ground is the same afterward. */
    private static void pig(GameTestHelper t) {
        river(t);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        TrufflePig pig = t.spawn(ChocolateLife.TRUFFLE_PIG.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(pig.perform(t.getLevel()), "It smells nothing"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().busy(), "It is still on its way"))
            .thenExecute(() -> {
                BlockPos at = t.relativePos(pig.blockPosition());
                t.assertTrue(pig.acts().is(TrufflePig.DIG) && at.getX() == 10, "It begins at " + at.toShortString());
                t.assertFalse(pig.lies(), "The truffle lies there before it has been dug up");
            })
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.ROLL), "It does not bathe"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.SET) && pig.lies(), "It does not set"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.CRACK), "It never gets out of it"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.EAT), "It does not eat"))
            .thenWaitUntil(() -> t.assertTrue(!pig.acts().busy(), "It is never done"))
            .thenExecute(() -> {
                for (int x = 1; x < 11; x++) for (int z = 1; z < 14; z++) t.assertBlockPresent(SweetBlocks.MINT_SUGAR_GRASS.get(), new BlockPos(x, 1, z));
            })
            .thenSucceed();
    }

    private static void noRiver(GameTestHelper t) {
        WildTests.floor(t, SweetBlocks.MINT_SUGAR_GRASS.get());
        TrufflePig pig = t.spawn(ChocolateLife.TRUFFLE_PIG.get(), new BlockPos(5, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(pig.perform(t.getLevel()) || pig.errand().busy(), "It wants to bathe in grass"))
            .thenSucceed();
    }

    /** Somebody takes the truffle while it cannot move. There is one, and none again today. */
    private static void robbed(GameTestHelper t) {
        river(t);
        TrufflePig pig = t.spawn(ChocolateLife.TRUFFLE_PIG.get(), new BlockPos(8, 2, 7));
        Player thief = t.makeMockPlayer(GameType.SURVIVAL);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(pig.perform(t.getLevel()), "It smells nothing"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.SET) && pig.acts().gone() > 10, "It does not set"))
            .thenExecute(() -> {
                for (int k = 0; k < 3; k++) pig.mobInteract(thief, InteractionHand.MAIN_HAND);
                t.assertTrue(thief.getInventory().countItem(ChocolateLife.SNOW_TRUFFLE.get()) == 1, "That makes " + thief.getInventory().countItem(ChocolateLife.SNOW_TRUFFLE.get()));
                t.assertTrue(pig.isRobbed() && !pig.lies(), "It still lies there");
            })
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(TrufflePig.ROBBED), "It does not mind"))
            .thenWaitUntil(() -> t.assertTrue(!pig.acts().busy(), "It is never done"))
            .thenExecute(() -> t.assertFalse(pig.perform(t.getLevel()), "It digs up another one on the same day"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the unset
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    private static TheUnset unset(GameTestHelper t, Vec3 at, Pig prey) {
        TheUnset one = t.spawn(ChocolateLife.THE_UNSET.get(), at);
        one.setTarget(prey);
        return one;
    }

    private static GameTestSequence sunk(GameTestHelper t, TheUnset one) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It keeps its shape"));
    }

    /** Whoever stands still stands in it. He gets up hard beside them. It passes, and it is never too much. */
    private static void casts(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 6; z <= 8; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        Pig pig = somebody(t, new Vec3(9.5, 2, 7.5));
        TheUnset one = unset(t, new Vec3(2.5, 2, 7.5), pig);
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() >= 32, "That is too much: " + (40 - pig.getHealth()));
            t.assertFalse(one.acts().is(TheUnset.GATHER), "The puddle does not find its way round a wall: " + t.relativeVec(one.position()));
            t.assertFalse(pig.isInWall() || one.isInWall() && one.acts().is(TheUnset.FLOW), "Somebody is inside a block");
        });
        sunk(t, one)
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.FLOW) && one.getBbHeight() < 0.5, "It does not run"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.SPREAD), "It gets nowhere"))
            .thenExecute(() -> t.assertFalse(ChocolateCast.holds(pig), "It is caught before it could do anything"))
            .thenWaitUntil(() -> t.assertTrue(ChocolateCast.holds(pig), "It is not caught"))
            .thenExecute(() -> t.assertTrue(one.isCold() && one.acts().is(TheUnset.RISE) && pig.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0, "He does not get up, or it can walk"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().is(TheUnset.RISE), "He never stands"))
            .thenExecute(() -> t.assertTrue(one.distanceTo(pig) > 1 && one.getBbHeight() > 1.5, "He stands inside it: " + one.distanceTo(pig)))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.SMASH) && one.acts().gone() >= 17, "He does nothing with it: " + one.acts().now()))
            .thenExecute(() -> t.assertTrue(pig.position().subtract(one.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, one.yBodyRot)) > 0.9, "He strikes past it"))
            .thenWaitUntil(() -> t.assertTrue(!ChocolateCast.holds(pig) && pig.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.1, "It never gets out"))
            .thenSucceed();
    }

    /** A few steps to the side, and he has set for nobody. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        TheUnset one = unset(t, new Vec3(4.5, 2, 7.5), pig);
        sunk(t, one)
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.SPREAD), "It gets nowhere"))
            .thenExecute(() -> pig.setPos(t.absoluteVec(new Vec3(12, 2, 11.5))))
            .thenWaitUntil(() -> t.assertTrue(one.stuck() && one.isCold(), "He is not stuck"))
            .thenExecute(() -> {
                t.assertFalse(ChocolateCast.holds(pig), "It is caught all the same");
                float before = one.getHealth();
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 3);
                t.assertTrue(Math.abs(before - one.getHealth() - 6) < 0.1, "It cost him " + (before - one.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && one.isCold(), "He never gets up"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurt all the same"))
            .thenSucceed();
    }

    /** A snowball in the puddle, and it goes nowhere any more. */
    private static void snowball(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(12, 2, 7.5));
        TheUnset one = unset(t, new Vec3(2.5, 2, 7.5), pig);
        t.onEachTick(() -> t.assertFalse(ChocolateCast.holds(pig), "It is caught all the same"));
        sunk(t, one)
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.FLOW) && one.acts().gone() > 4, "It does not run"))
            .thenExecute(() -> {
                Snowball ball = t.spawn(EntityTypes.SNOWBALL, t.relativeVec(one.position().add(0, 1.2, 0)));
                ball.setDeltaMovement(0, -0.6, 0);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.STUCK) && one.isCold(), "It runs on"))
            .thenSucceed();
    }

    /** A fire makes him soft, and then it makes him run. */
    private static void fire(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheUnset one = t.spawn(ChocolateLife.THE_UNSET.get(), new Vec3(7.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                one.freeze(t.getLevel());
                t.assertTrue(one.isCold(), "He does not set");
                for (int x = 6; x <= 8; x++) for (int z = 6; z <= 8; z++) if (x != 7 || z != 7) t.setBlock(new BlockPos(x, 2, z), Blocks.CAMPFIRE);
            })
            .thenWaitUntil(() -> t.assertTrue(!one.isCold() && one.acts().is(TheUnset.THAW), "A fire does nothing to him, or one does not see it"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.MELT), "He does not run"))
            .thenExecute(() -> {
                for (int x = 6; x <= 8; x++) for (int z = 6; z <= 8; z++) if (x != 7 || z != 7) t.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.MELT) && one.acts().gone() > 30, "He is hard again too soon"))      // what the fire did has to be over
            .thenExecute(() -> {
                float before = one.getHealth();
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 2);
                t.assertTrue(Math.abs(before - one.getHealth() - 3) < 0.1, "It cost him " + (before - one.getHealth()));
            })
            .thenSucceed();
    }

    /** Whoever leads the puddle past a fire has got rid of it: it boils, and it is only a puddle that does. */
    private static void seeps(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(12, 2, 7.5));
        TheUnset one = unset(t, new Vec3(2.5, 2, 7.5), pig);
        t.onEachTick(() -> t.assertFalse(ChocolateCast.holds(pig), "It is caught all the same"));
        sunk(t, one)
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.FLOW) && one.acts().gone() > 2, "It does not run"))
            .thenExecute(() -> { for (int z = 5; z <= 9; z += 4) t.setBlock(new BlockPos(7, 2, z), Blocks.CAMPFIRE); })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheUnset.SEEP) && one.melts(), "The fire does nothing to it: " + one.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy(), "He never pulls himself together"))
            .thenSucceed();
    }

    private static void powderSnow(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheUnset one = t.spawn(ChocolateLife.THE_UNSET.get(), new Vec3(7.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.setBlock(new BlockPos(7, 2, 7), Blocks.POWDER_SNOW))
            .thenWaitUntil(() -> t.assertTrue(one.isCold(), "Powder snow does nothing to him"))
            .thenSucceed();
    }

    /** Soft, a blade goes through him. Hard, a pickaxe does what it does to stone. */
    private static void pickaxe(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheUnset one = t.spawn(ChocolateLife.THE_UNSET.get(), new Vec3(7.5, 2, 7.5));
        Player friend = t.makeMockPlayer(GameType.SURVIVAL);
        float[] cost = new float[3];
        Consumer<Integer> blow = k -> {
            one.setHealth(one.getMaxHealth());
            one.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 6);
            cost[k] = one.getMaxHealth() - one.getHealth();
        };
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                blow.accept(0);
            })
            .thenIdle(22)
            .thenExecute(() -> {
                one.freeze(t.getLevel());
                blow.accept(1);
            })
            .thenIdle(22)
            .thenExecute(() -> {
                friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                blow.accept(2);
                t.assertTrue(cost[0] > 0 && cost[1] > cost[0] * 2.5 && cost[2] > cost[1] * 1.4, "Soft " + cost[0] + ", hard " + cost[1] + ", with a pickaxe " + cost[2]);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the cast
    /** Three blows, or one with a pickaxe, or a torch. */
    private static void opens(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheUnset one = t.spawn(ChocolateLife.THE_UNSET.get(), new Vec3(3.5, 2, 3.5));
        one.setNoAi(true);
        Pig a = somebody(t, new Vec3(10.5, 2, 4.5)), b = somebody(t, new Vec3(10.5, 2, 7.5)), c = somebody(t, new Vec3(10.5, 2, 10.5));
        Player friend = t.makeMockPlayer(GameType.SURVIVAL);
        friend.setPos(t.absoluteVec(new Vec3(2.5, 2, 11.5)));
        ChocolateCast[] casts = new ChocolateCast[3];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(a.onGround() && b.onGround() && c.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                casts[0] = ChocolateCast.on(t.getLevel(), a, one);
                casts[1] = ChocolateCast.on(t.getLevel(), b, one);
                casts[2] = ChocolateCast.on(t.getLevel(), c, one);
                t.assertTrue(ChocolateCast.on(t.getLevel(), a, one) == null, "One stands in two of them");
            })
            .thenIdle(3)
            .thenExecute(() -> {
                var fist = t.getLevel().damageSources().playerAttack(friend);
                for (int k = 0; k < 3; k++) {
                    t.assertTrue(ChocolateCast.holds(a), "It opens after " + k);
                    casts[0].hurtServer(t.getLevel(), fist, 1);
                }
                t.assertFalse(ChocolateCast.holds(a), "It does not open");
                friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_PICKAXE));
                casts[1].hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 1);
                t.assertFalse(ChocolateCast.holds(b), "The pickaxe does not open it");
                friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
                casts[2].interact(friend, InteractionHand.MAIN_HAND, casts[2].position());
                t.assertTrue(ChocolateCast.holds(c), "It melts at once");
                t.setBlock(new BlockPos(11, 2, 10), Blocks.TORCH);
            })
            .thenWaitUntil(() -> t.assertFalse(ChocolateCast.holds(c), "The torch does not melt it"))
            .thenExecute(() -> t.assertTrue(casts[2].tickCount < 40, "That took as long as waiting"))
            .thenSucceed();
    }

    /** When he falls apart everybody is free. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        TheUnset one = unset(t, new Vec3(4.5, 2, 7.5), pig);
        sunk(t, one)
            .thenWaitUntil(() -> t.assertTrue(ChocolateCast.holds(pig), "It is not caught"))
            .thenExecute(() -> one.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!ChocolateCast.holds(pig) && t.getLevel().getEntitiesOfClass(ChocolateCast.class, pig.getBoundingBox().inflate(3)).isEmpty(), "It still stands in it"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- what they need is taken away
    /** The ground before its nose while it digs, or the river while it bathes. */
    private static void disturbed(GameTestHelper t, Act when) {
        river(t);
        TrufflePig pig = t.spawn(ChocolateLife.TRUFFLE_PIG.get(), new BlockPos(8, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(pig.perform(t.getLevel()), "It smells nothing"))
            .thenWaitUntil(() -> t.assertTrue(pig.acts().is(when) && pig.acts().gone() > 5, "It never comes to that"))
            .thenExecute(() -> {
                BlockPos at = t.relativePos(pig.blockPosition());
                for (int z = 2; z <= 12; z++) {
                    if (when == TrufflePig.ROLL) t.setBlock(new BlockPos(11, 1, z), Blocks.STONE);
                    else if (z != at.getZ()) t.setBlock(new BlockPos(at.getX(), 1, z), Blocks.AIR);
                }
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(pig.acts().busy() || pig.lies(), "It goes on: " + pig.acts().now()))
            .thenSucceed();
    }

    /** Somebody stays within his reach all the time. He gets soft again all the same. */
    private static void softens(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pig pig = somebody(t, new Vec3(9, 2, 7.5));
        TheUnset one = unset(t, new Vec3(7.5, 2, 7.5), pig);
        int[] struck = {0};
        long[] since = {0};
        t.onEachTick(() -> {
            if (!one.isAlive()) return;
            pig.setHealth(40);
            pig.setPos(one.position().add(Vec3.directionFromRotation(0, one.yBodyRot).scale(1.4)));
            if (one.acts().is(TheUnset.SMASH) && one.acts().gone() == 22) struck[0]++;
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                one.freeze(t.getLevel());
                since[0] = t.getTick();
            })
            .thenWaitUntil(() -> t.assertTrue(struck[0] >= 2, "He does not strike"))
            .thenWaitUntil(() -> t.assertTrue(!one.isCold(), "He stays hard as long as somebody is there"))
            .thenExecute(() -> t.assertTrue(t.getTick() - since[0] < TheUnset.HARD + 45, "He has stayed hard for " + (t.getTick() - since[0])))      // the last blow he finishes
            .thenSucceed();
    }
}

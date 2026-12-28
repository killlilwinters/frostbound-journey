package dev.frostbound.wild.patchwork;

import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/patchwork_downs.py as well. */
public final class PatchworkTrials {
    private PatchworkTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_patchwork_lamb", () -> PatchworkTrials::lamb);
        tests.register("wild_patchwork_lamb_no_way", () -> PatchworkTrials::lambNoWay);
        tests.register("wild_patchwork_lamb_helped", () -> PatchworkTrials::lambHelped);
        tests.register("wild_patchwork_lamb_bush_gone", () -> PatchworkTrials::lambBushGone);
        tests.register("wild_patchwork_lies_ahead", () -> PatchworkTrials::liesAhead);
        tests.register("wild_patchwork_tossed", () -> PatchworkTrials::tossed);
        tests.register("wild_patchwork_ceiling", () -> PatchworkTrials::ceiling);
        tests.register("wild_patchwork_stepped_off", () -> PatchworkTrials::steppedOff);
        tests.register("wild_patchwork_steers_aside", () -> PatchworkTrials::steersAside);
        tests.register("wild_patchwork_corner", () -> PatchworkTrials::corner);
        tests.register("wild_patchwork_friend", () -> PatchworkTrials::friend);
        tests.register("wild_patchwork_shears", () -> PatchworkTrials::shears);
        tests.register("wild_patchwork_dies", () -> PatchworkTrials::dies);
        tests.register("wild_patchwork_not_level", () -> PatchworkTrials::notLevel);
        tests.register("wild_patchwork_dug_away", () -> PatchworkTrials::dugAway);
        tests.register("wild_patchwork_lamb_hurt", () -> PatchworkTrials::lambHurt);
        tests.register("wild_patchwork_rests", () -> PatchworkTrials::rests);
    }

    // ------------------------------------------------------------------------------------------- the lamb
    private static Block post() { return WoolBlocks.PAINTED_FENCES.get(2).get(); }

    private static PatchworkLamb fenced(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        t.setBlock(new BlockPos(3, 2, 7), post());
        return t.spawn(PatchworkLife.PATCHWORK_LAMB.get(), new BlockPos(10, 2, 7));
    }

    /** The fence stands behind a wall. It walks there, and only there it catches; then it walks a real way and comes back the same one, to the very place. */
    private static void lamb(GameTestHelper t) {
        PatchworkLamb lamb = fenced(t);
        Vec3[] at = new Vec3[2];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lamb.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(lamb.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(lamb.acts().busy(), "It is still on its way"))
            .thenExecute(() -> {
                t.assertTrue(lamb.acts().is(PatchworkLamb.SNAG) && lamb.anchor() != null, "It begins with something else");
                t.assertTrue(lamb.position().distanceTo(Vec3.atBottomCenterOf(lamb.anchor())) < 1.9, "It is too far from the fence for a thread to catch");
                at[0] = lamb.position();
            })
            .thenWaitUntil(() -> t.assertTrue(lamb.acts().is(PatchworkLamb.NOTICE), "It never notices"))
            .thenExecute(() -> {
                at[1] = lamb.position();
                t.assertTrue(at[1].distanceTo(at[0]) > 3, "It has hardly gone anywhere: " + at[1].distanceTo(at[0]));
                t.assertTrue(lamb.anchor() != null, "The thread is gone");
                double last = 0;
                for (int k = 1; k < lamb.trail().size(); k++) last = Math.max(last, lamb.trail().get(k).distanceTo(lamb.trail().get(k - 1)));
                t.assertTrue(last < 0.6, "There is a gap in the thread: " + last);
                double end = lamb.trail().getLast().distanceTo(lamb.trail().get(lamb.trail().size() - 2));
                t.assertTrue(end < 0.075, "It stops dead: its last step was " + end);
            })
            .thenWaitUntil(() -> t.assertTrue(lamb.acts().is(PatchworkLamb.WRONG), "It never gets wound up"))
            .thenExecute(() -> t.assertTrue(lamb.position().distanceTo(at[0]) < 0.6 && lamb.anchor() == null, "It is not where the thread began: " + lamb.position().distanceTo(at[0])))
            .thenWaitUntil(() -> t.assertTrue(!lamb.acts().busy() && lamb.misfit(), "No patch is in the wrong place"))
            .thenSucceed();
    }

    /** A fence behind glass all round is no fence for it. */
    private static void lambNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(10, 2, 7), post());
        for (int x = 8; x <= 12; x++) for (int z = 5; z <= 9; z++) for (int y = 2; y <= 5; y++) if (x == 8 || x == 12 || z == 5 || z == 9) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        PatchworkLamb lamb = t.spawn(PatchworkLife.PATCHWORK_LAMB.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lamb.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(lamb.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(lamb.acts().busy() || lamb.errand().busy() || lamb.anchor() != null, "It plays its scene all the same"))
            .thenSucceed();
    }

    private static GameTestSequence undone(GameTestHelper t, PatchworkLamb lamb) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lamb.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(lamb.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(lamb.acts().is(PatchworkLamb.NOTICE), "It never notices"));
    }

    private static void lambHelped(GameTestHelper t) {
        PatchworkLamb lamb = fenced(t);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STRING, 2));
        undone(t, lamb)
            .thenExecute(() -> {
                lamb.mobInteract(player, InteractionHand.MAIN_HAND);
                t.assertTrue(lamb.acts().is(PatchworkLamb.MENDED) && lamb.anchor() == null && player.getMainHandItem().getCount() == 1, "String does not help it");
            })
            .thenWaitUntil(() -> t.assertFalse(lamb.acts().busy(), "It is never done"))
            .thenExecute(() -> t.assertFalse(lamb.misfit(), "There is a patch in the wrong place all the same"))
            .thenSucceed();
    }

    /** What it hangs on is taken away: no thread hangs on nothing. */
    private static void lambBushGone(GameTestHelper t) {
        PatchworkLamb lamb = fenced(t);
        undone(t, lamb)
            .thenExecute(() -> t.setBlock(new BlockPos(3, 2, 7), Blocks.AIR))
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(lamb.anchor() == null && !lamb.acts().is(PatchworkLamb.NOTICE), "The thread hangs on nothing"))
            .thenWaitUntil(() -> t.assertFalse(lamb.acts().busy(), "It is never done"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the blanket
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    /** It lies in the middle of the arena, and has been there for a long time. */
    private static Coverlet spread(GameTestHelper t) {
        Coverlet one = t.spawn(PatchworkLife.COVERLET.get(), new Vec3(7.5, 2, 7.5));
        t.assertTrue(Coverlet.fits(t.getLevel(), t.absolutePos(new BlockPos(7, 2, 7))), "This is no place for it");
        one.targetSelector.removeAllGoals(goal -> true);                                                            // it is told whom to look at: somebody in the next arena is none of its business
        one.lie(t.absolutePos(new BlockPos(7, 2, 7)));
        return one;
    }

    private static double up(Coverlet blanket, LivingEntity one) { return one.getY() - blanket.getY(); }
    private static void shift(GameTestHelper t, LivingEntity one, double x, double z) { one.setPos(one.position().add(t.absoluteVec(new Vec3(x, 0, z)).subtract(t.absoluteVec(Vec3.ZERO)))); }

    /** Rolled up behind a wall it comes round, and lies down a few steps from its prey, on level ground, in line with the blocks. */
    private static void liesAhead(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        for (int z = 4; z <= 13; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(9, y, z), Blocks.STONE);
        Pig pig = somebody(t, new Vec3(3.5, 2, 9.5));
        Coverlet blanket = t.spawn(PatchworkLife.COVERLET.get(), new BlockPos(12, 2, 12));
        blanket.rise();
        blanket.setTarget(pig);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(blanket.perform(t.getLevel()), "It finds no place"))
            .thenExecute(() -> t.assertFalse(blanket.flat(), "It lies down where it is"))
            .thenWaitUntil(() -> t.assertTrue(blanket.flat(), "It never lies down"))
            .thenExecute(() -> {
                Vec3 at = t.relativeVec(blanket.position());
                t.assertTrue(at.x < 8.6 && Math.abs(at.x % 1 - 0.5) < 0.01 && Math.abs(at.z % 1 - 0.5) < 0.01, "It lies at " + at);
                t.assertTrue(Coverlet.fits(t.getLevel(), blanket.blockPosition()), "It does not lie level");
                t.assertTrue(blanket.getYRot() % 90 == 0 && blanket.getBbWidth() > 2.8F, "It lies askew");
            })
            .thenSucceed();
    }

    /** Whoever stays on it goes up three times, higher every time, is folded in, and gets out again. It never costs more than eight. */
    private static void tossed(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.8, 2, 7.3));
        blanket.setTarget(pig);
        double[] high = new double[3];
        float[] health = {40};
        boolean[] limp = new boolean[1];
        StringBuilder blows = new StringBuilder();
        t.onEachTick(() -> {
            if (pig.getHealth() < health[0]) blows.append(' ').append(health[0] - pig.getHealth()).append(" in ").append(blanket.acts().now() == null ? "nothing" : blanket.acts().now().animation()).append(" by ").append(pig.getLastDamageSource());
            health[0] = pig.getHealth();
            limp[0] |= blanket.acts().is(Coverlet.LIMP);
            t.assertTrue(pig.getHealth() >= 32, "That is too much:" + blows);
            t.assertFalse(pig.isInWall(), "It is inside a block");
            int k = blanket.acts().is(Coverlet.THROW) ? 0 : blanket.acts().is(Coverlet.HIGH) ? 1 : blanket.acts().is(Coverlet.HIGHER) ? 2 : -1;
            if (k >= 0) high[k] = Math.max(high[k], up(blanket, pig));
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.THROW), "It does not mind anybody standing on it"))
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.HELD), "It never folds it in"))
            .thenExecute(() -> {
                t.assertTrue(blanket.partner() == pig, "Somebody else is in there");
                t.assertTrue(high[0] > 1.5 && high[1] > high[0] + 0.3 && high[2] > high[1] + 0.3, "It went up " + high[0] + ", " + high[1] + ", " + high[2]);
            })
            .thenWaitUntil(() -> t.assertTrue(blanket.partner() == null && !blanket.flat() && !blanket.acts().busy(), "It never lets go"))
            .thenExecute(() -> {
                Vec3 off = pig.position().subtract(blanket.position());
                t.assertTrue(pig.getHealth() < 40 && pig.distanceTo(blanket) < 4, "Nothing has happened to it");
                t.assertTrue(Math.max(Math.abs(off.x), Math.abs(off.z)) > 1.2, "It has rolled itself up under somebody's feet: " + off);
                t.assertTrue(limp[0], "It gives nobody the time to strike at it");
            })
            .thenSucceed();
    }

    /** Three blocks of air: nobody bumps their head. */
    private static void ceiling(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        boolean[] flew = new boolean[1];
        t.onEachTick(() -> {
            t.assertFalse(pig.verticalCollision && !pig.onGround() && !pig.isPassenger(), "It has bumped its head");
            flew[0] |= up(blanket, pig) > 0.8;
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.HELD), "It never folds it in"))
            .thenExecute(() -> t.assertTrue(flew[0], "It never flew"))
            .thenSucceed();
    }

    /** The hem comes up, and whoever goes at once is off it. */
    private static void steppedOff(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.TENSE) && blanket.acts().gone() > 8, "It does not mind anybody standing on it"))
            .thenExecute(() -> shift(t, pig, 2.4, 0))
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.LIMP), "It throws all the same"))
            .thenExecute(() -> {
                float before = blanket.getHealth();
                blanket.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - blanket.getHealth() - 6) < 0.1, "It cost it " + (before - blanket.getHealth()));
                t.assertTrue(pig.getHealth() == 40, "It hurt all the same");
            })
            .thenWaitUntil(() -> t.assertFalse(blanket.flat(), "It never gets up"))
            .thenSucceed();
    }

    /** Up once, to the side in the air, and down beside it. */
    private static void steersAside(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        Vec3 aside = t.absoluteVec(new Vec3(0.17, 0, 0)).subtract(t.absoluteVec(Vec3.ZERO));
        t.onEachTick(() -> { if (blanket.acts().is(Coverlet.HIGH) && up(blanket, pig) > 0.3) pig.setDeltaMovement(aside.x, pig.getDeltaMovement().y, aside.z); });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.HIGH), "It never flies"))
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.LIMP), "It gets it all the same"))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(pig.onGround() && pig.getHealth() >= 37, "Coming down hurt: " + (40 - pig.getHealth())))
            .thenSucceed();
    }

    /** Somebody else stands on a corner of it. */
    private static void corner(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5)), friend = somebody(t, new Vec3(8.7, 2, 8.7));
        blanket.setTarget(pig);
        friend.setTarget(blanket);
        t.onEachTick(() -> t.assertTrue(up(blanket, pig) < 0.6 && up(blanket, friend) < 0.6, "It throws them all the same"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.LIMP), "It does not mind the corner"))
            .thenSucceed();
    }

    /** One blow at the hem from outside, and it opens. */
    private static void friend(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        ServerPlayer friend = CitadelTests.fighter(t, t.absoluteVec(new Vec3(2.5, 2, 2.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.HELD) && blanket.partner() == pig, "It never folds it in"))
            .thenExecute(() -> {
                blanket.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 1);
                t.assertTrue(blanket.partner() == null && blanket.acts().is(Coverlet.LIMP), "It does not let go");
            })
            .thenWaitUntil(() -> t.assertTrue(!blanket.flat() && !blanket.acts().busy(), "It never gets up"))
            .thenExecute(() -> {
                blanket.setTarget(null);
                pig.discard();
                blanket.lie(t.absolutePos(new BlockPos(7, 2, 7)));
                friend.snapTo(t.absoluteVec(new Vec3(7.5, 2, 7.5)));
                blanket.acts().start(Coverlet.FOLD);
            })
            .thenWaitUntil(() -> t.assertTrue(blanket.partner() == friend && blanket.acts().is(Coverlet.HELD), "It does not fold in a player"))
            .thenExecute(() -> friend.setShiftKeyDown(true))
            .thenExecuteFor(20, () -> t.assertTrue(friend.getVehicle() == blanket, "One can simply step out"))
            .thenExecute(() -> {
                CitadelTests.leave(friend);
                t.assertTrue(friend.getVehicle() == null && blanket.isAlive() && !blanket.isRemoved(), "They have taken it along");
            })
            .thenSucceed();
    }

    private static void shears(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.TENSE), "It does not mind anybody standing on it"))
            .thenExecute(() -> {
                float before = blanket.getHealth();
                blanket.mobInteract(player, InteractionHand.MAIN_HAND);
                t.assertTrue(blanket.acts().is(Coverlet.LIMP) && blanket.getHealth() < before - 8, "Shears do nothing to it");
                t.assertItemEntityPresent(PatchworkLife.yarn());
            })
            .thenSucceed();
    }

    /** It dies with somebody in it: they stand there and are free. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(7.5, 2, 7.5));
        blanket.setTarget(pig);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.partner() == pig, "It never folds it in"))
            .thenExecute(() -> {
                blanket.kill(t.getLevel());
                t.assertFalse(pig.isPassenger(), "It is still in there");
            })
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(pig.isAlive() && pig.onGround() && Math.abs(t.relativeVec(pig.position()).y - 2) < 0.1, "It is somewhere else"))
            .thenSucceed();
    }

    /** One block too many, or one too few, and it is no place to lie down. A roof two blocks above is none either. */
    private static void notLevel(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        BlockPos middle = t.absolutePos(new BlockPos(7, 2, 7));
        t.assertTrue(Coverlet.fits(t.getLevel(), middle), "This is as level as it gets");
        t.setBlock(new BlockPos(6, 2, 8), Blocks.SNOW);
        t.assertTrue(Coverlet.fits(t.getLevel(), middle), "It does not like a little snow");
        for (Block one : new Block[] {Blocks.GRASS_BLOCK, Blocks.POPPY}) {
            t.setBlock(new BlockPos(6, 2, 8), one);
            t.assertFalse(Coverlet.fits(t.getLevel(), middle), "Something would stick out of it");
        }
        t.setBlock(new BlockPos(6, 2, 8), Blocks.AIR);
        t.setBlock(new BlockPos(8, 1, 6), Blocks.AIR);
        t.assertFalse(Coverlet.fits(t.getLevel(), middle), "There is a hole under it");
        t.setBlock(new BlockPos(8, 1, 6), Blocks.GRASS_BLOCK);
        t.setBlock(new BlockPos(7, 4, 7), Blocks.STONE);
        t.assertFalse(Coverlet.fits(t.getLevel(), middle), "There is no room above it");
        t.succeed();
    }

    private static void dugAway(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        t.startSequence()
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(blanket.flat() && !blanket.acts().busy(), "It does not lie still");
                t.setBlock(new BlockPos(8, 1, 8), Blocks.AIR);
            })
            .thenWaitUntil(() -> t.assertTrue(blanket.acts().is(Coverlet.ROLL_UP), "It lies over a hole"))
            .thenWaitUntil(() -> t.assertFalse(blanket.flat(), "It never gets up"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- an end to it
    /** Something hurts it while its thread runs out, and nobody has done it: it stops all the same, and no thread is left. */
    private static void lambHurt(GameTestHelper t) {
        PatchworkLamb lamb = fenced(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(lamb.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(lamb.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(lamb.acts().is(PatchworkLamb.UNRAVEL) && lamb.acts().gone() > 20, "It does not walk on"))
            .thenExecute(() -> lamb.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(!lamb.acts().busy() && !lamb.errand().busy() && lamb.anchor() == null && !lamb.misfit(), "It walks on as if nothing had happened"))
            .thenSucceed();
    }

    /** It has just rolled itself up. Before it lies down in somebody's way again they have time to get away from it. */
    private static void rests(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Coverlet blanket = spread(t);
        Pig pig = somebody(t, new Vec3(2.5, 2, 2.5));
        blanket.setTarget(pig);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(blanket.onGround(), "It hangs in the air"))
            .thenExecute(() -> blanket.acts().start(Coverlet.ROLL_UP))
            .thenWaitUntil(() -> t.assertTrue(!blanket.flat() && !blanket.acts().busy(), "It never gets up"))
            .thenExecuteFor(100, () -> t.assertFalse(blanket.ready(pig) || blanket.flat(), "It begins again at once"))
            .thenWaitUntil(() -> t.assertTrue(blanket.ready(pig) || blanket.flat() || blanket.errand().busy(), "It never begins again"))
            .thenSucceed();
    }
}

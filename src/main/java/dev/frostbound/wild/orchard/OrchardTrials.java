package dev.frostbound.wild.orchard;

import java.util.function.BiConsumer;
import dev.frostbound.wild.Act;
import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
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
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/cotton_candy_orchard.py as well. */
public final class OrchardTrials {
    private OrchardTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_orchard_glides", () -> OrchardTrials::glides);
        tests.register("wild_orchard_glides_no_line", () -> OrchardTrials::noLine);
        tests.register("wild_orchard_one_tree", () -> OrchardTrials::oneTree);
        tests.register("wild_orchard_robbed", () -> OrchardTrials::robbed);
        tests.register("wild_orchard_tree_felled", () -> OrchardTrials::treeFelled);
        tests.register("wild_orchard_spun", () -> OrchardTrials::spun);
        tests.register("wild_orchard_stands_still", () -> OrchardTrials::standsStill);
        tests.register("wild_orchard_steps_aside", () -> OrchardTrials::stepsAside);
        tests.register("wild_orchard_cut", () -> OrchardTrials::cut);
        tests.register("wild_orchard_friend", () -> OrchardTrials::friend);
        tests.register("wild_orchard_keys", () -> OrchardTrials::keys);
        tests.register("wild_orchard_dies", () -> OrchardTrials::dies);
        tests.register("wild_orchard_ledge", () -> OrchardTrials::ledge);
        tests.register("wild_orchard_admirer_hurt", () -> t -> interrupted(t, SugarGlider.ADMIRE, (one, other) -> pain(t, one)));
        tests.register("wild_orchard_robbed_hurt", () -> t -> interrupted(t, SugarGlider.ROBBED, (one, other) -> pain(t, one)));
        tests.register("wild_orchard_thief_hurt", () -> t -> interrupted(t, SugarGlider.ROBBED, (one, other) -> pain(t, other)));
        tests.register("wild_orchard_by_hand", () -> OrchardTrials::byHand);
        tests.register("wild_orchard_stem_cut", () -> OrchardTrials::stemCut);
    }

    // ------------------------------------------------------------------------------------------- the glider
    private static void tree(GameTestHelper t, int x, int z, Flavor flavor) {
        for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(x, y, z), Cotton.PAPER_STEM.get());
        t.setBlock(new BlockPos(x, 7, z), Cotton.CANDY.get(flavor).get());
    }

    private static SugarGlider glider(GameTestHelper t, Vec3 at) { return t.spawn(OrchardLife.SUGAR_GLIDER.get(), at); }

    /** Up the one stem with its belly to the bark, across the open without touching anything, down the other. Nobody else is there, so it helps itself. */
    private static void glides(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.LILAC);
        tree(t, 11, 7, Flavor.LEMON);
        for (int z = 6; z <= 8; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        SugarGlider one = glider(t, new Vec3(9.5, 2, 3.5));
        double[] high = new double[1];
        float[] looked = {Float.NaN};
        t.onEachTick(() -> {
            t.assertFalse(one.isInWall(), "It is inside a block");
            boolean flies = one.flight() != null && one.acts().busy() && one.acts().gone() > 0 && !one.acts().is(SugarGlider.ADMIRE);
            if (flies && !Float.isNaN(looked[0])) t.assertTrue(net.minecraft.util.Mth.degreesDifferenceAbs(looked[0], one.getYRot()) < 15, "It turns round at one go in " + one.acts().now());
            looked[0] = flies ? one.getYRot() : Float.NaN;
            high[0] = Math.max(high[0], t.relativeVec(one.position()).y);
            if (one.acts().is(SugarGlider.CLIMB) && one.acts().gone() > 0) t.assertTrue(t.getLevel().getBlockState(BlockPos.containing(one.position().add(Vec3.directionFromRotation(0, one.getYRot()).scale(0.6))))
                .is(Cotton.PAPER_STEM.get()), "It climbs up nothing at all");
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It sees no way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.CLIMB), "It never gets to the stem"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.GLIDE), "It never leaps"))
            .thenExecute(() -> t.assertTrue(high[0] > 4.5, "It has only climbed to " + high[0]))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.CATCH) && one.acts().gone() > 6, "It never arrives"))
            .thenExecute(() -> t.assertTrue(t.relativeVec(one.position()).x > 9.5 == t.relativePos(one.flight().to()).getX() > 9, "It has arrived somewhere else"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.ADMIRE), "It never comes down"))
            .thenExecute(() -> t.assertTrue(one.flavor() == (t.relativePos(one.flight().from()).getX() == 2 ? Flavor.LILAC : Flavor.LEMON), "That is not from this tree"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.TREAT), "It leaves the sugar alone"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && !one.isNoGravity() && one.onGround(), "It is never done"))
            .thenSucceed();
    }

    /** Two stems with a wall up to the sky between them. */
    private static void noLine(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        for (int z = 1; z < 14; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(7, y, z), Blocks.GLASS);
        SugarGlider one = glider(t, new Vec3(4.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(one.perform(t.getLevel()), "It thinks it can fly through glass"))
            .thenSucceed();
    }

    private static void oneTree(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 7, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(4.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(one.perform(t.getLevel()), "Where does it want to go?"))
            .thenSucceed();
    }

    /** Another one is there. It walks up to it, and only when it is there it takes a bite. */
    private static void robbed(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(3.5, 2, 5.5)), other = glider(t, new Vec3(7.5, 2, 11.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It sees no way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.ROBBED), "Nobody wants any"))
            .thenExecute(() -> t.assertTrue(other.acts().is(SugarGlider.NIBBLE) && other.distanceTo(one) < 1.9, "It bites from " + other.distanceTo(one) + " blocks away"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.OUTRAGED) && other.acts().is(SugarGlider.INNOCENT), "It does not mind"))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy() || other.acts().busy(), "They are never done"))
            .thenSucceed();
    }

    /** The tree it is flying to is felled: it comes down where it is, and nothing happens to it. */
    private static void treeFelled(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(3.5, 2, 5.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It sees no way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.GLIDE), "It never leaps"))
            .thenExecute(() -> { for (int x : new int[] {2, 11}) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(x, y, 7), Blocks.AIR); })
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && one.onGround() && !one.isNoGravity(), "It stays up there"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "It got hurt"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the carder
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    private static Carder carder(GameTestHelper t, Vec3 at, LivingEntity prey) {
        Carder one = t.spawn(OrchardLife.CARDER.get(), at);
        one.targetSelector.removeAllGoals(goal -> true);                                                            // it is told whom to look at: somebody in the next arena is none of its business
        one.setTarget(prey);
        return one;
    }

    private static Vec3 way(GameTestHelper t, double x, double z) { return t.absoluteVec(new Vec3(x, 0, z)).subtract(t.absoluteVec(Vec3.ZERO)); }

    private static GameTestSequence hooked(GameTestHelper t, Carder carder, LivingEntity prey) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(carder.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(carder.perform(t.getLevel()), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(carder.acts().is(Carder.WIND), "It gets nobody"))
            .thenExecute(() -> t.assertTrue(carder.thread() != null && carder.thread().victim() == prey, "There is no thread"));
    }

    /** Whoever runs about is wound up altogether, and spins; and then it is over. */
    private static void spun(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        CardedThread[] thread = new CardedThread[1];
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() >= 32, "That is too much: " + (40 - pig.getHealth()));
            if (thread[0] != null && !thread[0].isRemoved() && !thread[0].spins()) pig.setDeltaMovement(way(t, 0, t.getTick() / 12 % 2 == 0 ? 0.12 : -0.12).add(0, pig.getDeltaMovement().y, 0));
        });
        hooked(t, carder, pig)
            .thenExecute(() -> thread[0] = carder.thread())
            .thenWaitUntil(() -> t.assertTrue(thread[0].spins(), "It has only wound up " + thread[0].wound()))
            .thenExecute(() -> t.assertTrue(carder.thread() == null && !carder.acts().is(Carder.WIND), "It goes on winding"))
            .thenWaitUntil(() -> t.assertTrue(thread[0].isRemoved(), "It spins for ever"))
            .thenSucceed();
    }

    /** A spool that does not move does not turn. */
    private static void standsStill(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        CardedThread[] thread = new CardedThread[1];
        t.onEachTick(() -> { if (thread[0] != null) t.assertFalse(thread[0].spins(), "It is wound up all the same"); });
        hooked(t, carder, pig)
            .thenExecute(() -> thread[0] = carder.thread())
            .thenWaitUntil(() -> t.assertTrue(thread[0].isRemoved() && carder.acts().is(Carder.SNAP), "It does not come loose"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() >= 36, "It has cost " + (40 - pig.getHealth())))
            .thenSucceed();
    }

    /** It has made up its mind where to strike. Two steps to the side, and both combs are stuck in each other. */
    private static void stepsAside(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(carder.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(carder.perform(t.getLevel()), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(carder.acts().is(Carder.COMB) && carder.acts().gone() > Carder.AIM, "It is still aiming"))
            .thenExecute(() -> pig.setPos(pig.position().add(way(t, 0, 2))))
            .thenWaitUntil(() -> t.assertTrue(carder.acts().is(Carder.SNARLED), "It does not strike"))
            .thenExecute(() -> {
                t.assertTrue(carder.thread() == null && pig.getHealth() == 40, "It got it all the same");
                float before = carder.getHealth();
                carder.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - carder.getHealth() - 6) < 0.1, "It cost it " + (before - carder.getHealth()));
            })
            .thenWaitUntil(() -> t.assertFalse(carder.acts().is(Carder.SNARLED), "It never gets them apart"))
            .thenSucceed();
    }

    private static void cut(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        hooked(t, carder, pig)
            .thenIdle(2)
            .thenExecute(() -> {
                CardedThread thread = carder.thread();
                thread.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
                t.assertTrue(thread.isRemoved() && carder.acts().is(Carder.SNAP), "Shears do not cut it");
                t.assertItemEntityPresent(Items.STRING);
            })
            .thenSucceed();
    }

    private static void friend(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        ServerPlayer friend = CitadelTests.fighter(t, t.absoluteVec(new Vec3(2.5, 2, 2.5)));
        hooked(t, carder, pig)
            .thenIdle(2)
            .thenExecute(() -> {
                CardedThread thread = carder.thread();
                carder.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 1);
                t.assertTrue(thread.isRemoved() && carder.acts().is(Carder.SNAP), "It does not let go");
                CitadelTests.leave(friend);
            })
            .thenSucceed();
    }

    /** With a player it counts what they want: straight away from the combs it comes off, any other way it is wound up. */
    private static void keys(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        ServerPlayer one = CitadelTests.fighter(t, t.absoluteVec(new Vec3(8.5, 2, 7.5)));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), one);
        CardedThread[] thread = new CardedThread[1];
        float[] before = new float[1];
        Runnable away = () -> {
            Vec3 to = one.position().subtract(carder.position());
            one.setYRot((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90);
        };
        hooked(t, carder, one)
            .thenExecute(() -> {
                thread[0] = carder.thread();
                before[0] = thread[0].wound();
                away.run();
                one.setLastClientInput(new Input(false, false, true, false, false, false, false));
            })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(thread[0].wound() > before[0] + 0.1, "To the side it does not turn: " + thread[0].wound());
                away.run();
                one.setLastClientInput(new Input(true, false, false, false, false, false, false));
            })
            .thenWaitUntil(() -> t.assertTrue(thread[0].isRemoved(), "One cannot pull free"))
            .thenExecute(() -> {
                t.assertTrue(carder.acts().is(Carder.SNAP) && !thread[0].spins(), "It was not one's own doing");
                CitadelTests.leave(one);
            })
            .thenSucceed();
    }

    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        Carder carder = carder(t, new Vec3(3.5, 2, 7.5), pig);
        hooked(t, carder, pig)
            .thenIdle(2)
            .thenExecute(() -> {
                CardedThread thread = carder.thread();
                carder.kill(t.getLevel());
                t.assertTrue(thread.isRemoved(), "The thread is still there");
            })
            .thenSucceed();
    }

    /** It stands on an island and does not know where it is going. It is not led over the edge. */
    private static void ledge(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) if (x < 6 || x > 7 && x < 11 && z > 5 && z < 10) t.setBlock(new BlockPos(x, 3, z), Blocks.GRASS_BLOCK);
        Pig pig = somebody(t, new Vec3(9.5, 4, 7.5));
        Carder carder = carder(t, new Vec3(4.5, 4, 7.5), pig);
        double floor = pig.getY();
        CardedThread[] thread = new CardedThread[1];
        t.onEachTick(() -> {
            t.assertTrue(pig.getY() > floor - 0.5, "It has fallen");
            if (thread[0] == null || thread[0].isRemoved()) return;
            double z = t.relativeVec(pig.position()).z;                                                          // it knows where the edge is, and turns back in time. If it went where the thread wants it to it would fall
            pig.setDeltaMovement(way(t, 0, (t.getTick() / 10 % 2 == 0 || z < 6.6) && z < 9 ? 0.12 : -0.12).add(0, pig.getDeltaMovement().y, 0));
        });
        hooked(t, carder, pig)
            .thenExecute(() -> thread[0] = carder.thread())
            .thenWaitUntil(() -> t.assertTrue(thread[0].isRemoved(), "It never ends"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the glider is disturbed
    private static void pain(GameTestHelper t, SugarGlider one) { t.assertTrue(one.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1), "It does not feel it"); }

    private static GameTestSequence together(GameTestHelper t, SugarGlider one, SugarGlider other, Act when) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && other.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It sees no way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(when) && one.acts().gone() > 5, "It never comes to that"))
            .thenExecute(() -> t.assertTrue(other.mark() == one, "The other one does not want any"));
    }

    /** One of them is struck: it is over for both, and neither has anything to do with the other any more. */
    private static void interrupted(GameTestHelper t, Act when, BiConsumer<SugarGlider, SugarGlider> blow) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(3.5, 2, 5.5)), other = glider(t, new Vec3(7.5, 2, 11.5));
        together(t, one, other, when)
            .thenExecute(() -> blow.accept(one, other))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertFalse(one.acts().busy() || other.acts().busy() || other.errand().busy(), "They go on: " + one.acts().now() + ", " + other.acts().now());
                t.assertTrue(other.mark() == null && one.mark() == null && !one.isNoGravity(), "The other one still waits for the tail");
            })
            .thenSucceed();
    }

    /** Somebody has been quicker than the thief: there is nothing left for it, and it goes its own way again. */
    private static void byHand(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(3.5, 2, 5.5)), other = glider(t, new Vec3(7.5, 2, 11.5));
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        together(t, one, other, SugarGlider.ADMIRE)
            .thenExecute(() -> {
                one.mobInteract(player, InteractionHand.MAIN_HAND);
                t.assertTrue(one.acts().is(SugarGlider.ROBBED) && player.getInventory().contains(s -> s.is(Cotton.RIPS.get())), "One gets nothing from it");
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(other.mark() == null && !other.errand().busy() && !other.acts().busy(), "The other one still waits for the tail"))
            .thenSucceed();
    }

    /** It sits up there and looks across, and the stem under its paws is cut. */
    private static void stemCut(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        tree(t, 2, 7, Flavor.PINK);
        tree(t, 11, 7, Flavor.PINK);
        SugarGlider one = glider(t, new Vec3(3.5, 2, 5.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It sees no way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SugarGlider.PEER), "It never gets up there"))
            .thenExecute(() -> {
                BlockPos foot = t.relativePos(one.flight().from());
                for (int y = 0; y <= 5; y++) t.setBlock(foot.above(y), Blocks.AIR);
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(!one.acts().busy() && !one.isNoGravity(), "It holds on to nothing: " + one.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && one.getHealth() == one.getMaxHealth(), "It stays up there, or got hurt"))
            .thenSucceed();
    }
}

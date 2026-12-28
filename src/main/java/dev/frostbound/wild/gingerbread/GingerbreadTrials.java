package dev.frostbound.wild.gingerbread;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/gingerbread_canyon.py as well. */
public final class GingerbreadTrials {
    private GingerbreadTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_gingerbread_golem", () -> GingerbreadTrials::golem);
        tests.register("wild_gingerbread_golem_no_way", () -> GingerbreadTrials::golemNoWay);
        tests.register("wild_gingerbread_golem_shears", () -> GingerbreadTrials::golemShears);
        tests.register("wild_gingerbread_stale", () -> t -> stale(t, 6, 9));
        tests.register("wild_gingerbread_stale_other_side", () -> t -> stale(t, 5, 8));
        tests.register("wild_gingerbread_stale_both_sides", () -> GingerbreadTrials::staleBothSides);
        tests.register("wild_gingerbread_stale_stamped", () -> GingerbreadTrials::staleStamped);
        tests.register("wild_gingerbread_stale_steps_aside", () -> GingerbreadTrials::staleStepsAside);
        tests.register("wild_gingerbread_stale_dies", () -> GingerbreadTrials::staleDies);
    }

    // ------------------------------------------------------------------------------------------- the golem
    /** Round a wall to the spring, the whole play in its order, and at the end it is whole again. */
    private static void golem(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        t.setBlock(new BlockPos(11, 1, 7), ModBlocks.HOT_COCOA.get());
        for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        WaffleGolem golem = t.spawn(GingerbreadLife.WAFFLE_GOLEM.get(), new BlockPos(3, 2, 7));
        Vec3 spring = Vec3.atCenterOf(t.absolutePos(new BlockPos(11, 1, 7)));
        GameTestSequence play = t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(golem.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(golem.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(golem.acts().busy(), "It is still on its way"))
            .thenExecute(() -> t.assertTrue(golem.acts().is(WaffleGolem.SNIFF) && golem.position().multiply(1, 0, 1).distanceTo(spring.multiply(1, 0, 1)) < 1.6,
                "It began at " + t.relativePos(golem.blockPosition()).toShortString()));
        for (Act act : List.of(WaffleGolem.SNAP, WaffleGolem.DIP, WaffleGolem.STARE, WaffleGolem.AGAIN, WaffleGolem.EAT, WaffleGolem.GROW)) {
            play = play.thenWaitUntil(() -> t.assertTrue(golem.acts().is(act), act.animation() + " never comes")).thenExecute(() -> {
                int off = act == WaffleGolem.SNAP ? 0 : act == WaffleGolem.EAT || act == WaffleGolem.GROW ? WaffleGolem.RIGHT | WaffleGolem.LEFT : WaffleGolem.RIGHT;
                t.assertTrue(golem.missing() == off || act == WaffleGolem.GROW && golem.missing() == 0, "At " + act.animation() + " it lacks " + golem.missing());
                Vec3 off2 = golem.position().subtract(spring).multiply(1, 0, 1);
                t.assertTrue(Math.max(Math.abs(off2.x), Math.abs(off2.z)) < 0.9 && golem.onGround(), "It does not stand at the brim but " + off2);
            });
        }
        play.thenWaitUntil(() -> t.assertTrue(!golem.acts().busy() && golem.missing() == 0, "It is not whole again")).thenSucceed();
    }

    /** A spring with glass all round it: it does not even try. */
    private static void golemNoWay(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        t.setBlock(new BlockPos(10, 1, 7), ModBlocks.HOT_COCOA.get());
        for (int x = 8; x <= 12; x++) for (int z = 5; z <= 9; z++) for (int y = 2; y <= 5; y++) if (Math.max(Math.abs(x - 10), Math.abs(z - 7)) == 2) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        WaffleGolem golem = t.spawn(GingerbreadLife.WAFFLE_GOLEM.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(golem.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(golem.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(golem.acts().busy() || golem.errand().busy() || golem.missing() != 0, "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Two corners and no third one. Later they are back. */
    private static void golemShears(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        WaffleGolem golem = t.spawn(GingerbreadLife.WAFFLE_GOLEM.get(), new BlockPos(7, 2, 7));
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(golem.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                for (int k = 0; k < 3; k++) golem.mobInteract(player, InteractionHand.MAIN_HAND);
                t.assertTrue(golem.missing() == (WaffleGolem.RIGHT | WaffleGolem.LEFT), "It lacks " + golem.missing());
                t.assertTrue(player.getMainHandItem().getDamageValue() == 2, "The shears have been used " + player.getMainHandItem().getDamageValue() + " times");
                t.assertItemEntityCountIs(GingerbreadLife.WAFFLE.get(), new BlockPos(7, 2, 7), 4, 2);
                golem.growsIn = 20;
            })
            .thenWaitUntil(() -> t.assertTrue(golem.acts().is(WaffleGolem.MEND), "Nothing grows back"))
            .thenExecute(() -> t.assertTrue(golem.missing() == (WaffleGolem.RIGHT | WaffleGolem.LEFT), "They are back before they have grown"))
            .thenWaitUntil(() -> t.assertTrue(golem.missing() == 0 && !golem.acts().busy(), "It is never whole again"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the stale man
    private static Pig somebody(GameTestHelper t, Vec3 at) {
        Pig pig = t.spawn(EntityTypes.PIG, at);
        pig.removeAllGoals(goal -> true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        pig.setHealth(40);
        return pig;
    }

    private static StaleMan man(GameTestHelper t, Pig prey) {
        StaleMan one = t.spawn(GingerbreadLife.STALE_MAN.get(), new Vec3(3.5, 2, 7.5));
        one.setTarget(prey);
        return one;
    }

    private static List<StaleCrumb> crumbs(GameTestHelper t, StaleMan of) { return t.getLevel().getEntitiesOfClass(StaleCrumb.class, of.getBoundingBox().inflate(16), c -> c.whose() == of); }

    private static GameTestSequence apart(GameTestHelper t, StaleMan man) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(man.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(man.perform(t.getLevel()), "It does not find a way behind him"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.RUN) && man.isHeap(), "It does not fall apart"));
    }

    /** Round a wall, up again on the far side with everything it had, and its arms close round whoever has not moved. */
    private static void stale(GameTestHelper t, int wallFrom, int wallTo) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        for (int z = wallFrom; z <= wallTo; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        Pig pig = somebody(t, new Vec3(9.5, 2, 7.5));
        StaleMan man = man(t, pig);
        double from = man.position().distanceTo(pig.position());
        Vec3 way = pig.position().subtract(man.position()).normalize();
        t.onEachTick(() -> {
            t.assertTrue(pig.getHealth() >= 32, "That is too much: " + (40 - pig.getHealth()));
            t.assertFalse(man.isInWall(), "It is inside a block");
        });
        apart(t, man)
            .thenExecute(() -> t.assertTrue(crumbs(t, man).size() == 5, "There are " + crumbs(t, man).size() + " pieces"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.GATHER) && man.isHeap(), "It does not wait for its pieces"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.RISE), "It never gets up"))
            .thenExecute(() -> t.assertTrue(crumbs(t, man).isEmpty() && man.missing() == 0, "It gets up without " + (crumbs(t, man).size() + man.missing()) + " of its pieces"))
            .thenExecute(() -> t.assertTrue(man.position().subtract(pig.position()).dot(way) > 1, "It is not behind him but at " + t.relativePos(man.blockPosition()).toShortString() + ", " + from))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.EMBRACE), "Its arms stay open"))
            .thenExecute(() -> t.assertTrue(man.missing() == 0 && !man.isHeap() && crumbs(t, man).isEmpty(), "It lacks " + man.missing() + " pieces, " + crumbs(t, man).size() + " are still about"))
            .thenWaitUntil(() -> t.assertTrue(pig.hasEffect(ModEffects.CHILLED) && pig.getHealth() < 40, "It has embraced nobody"))
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(pig.distanceTo(man) < 1.3, "Its arms are closed round nothing, he is " + pig.distanceTo(man) + " away"))
            .thenWaitUntil(() -> t.assertTrue(pig.distanceTo(man) > 2, "It never lets go"))
            .thenSucceed();
    }

    /** With nothing in the way they pass him on the right and on the left, and none is lost. */
    private static void staleBothSides(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        StaleMan man = man(t, pig);
        Vec3 way = pig.position().subtract(man.position()).normalize();
        double[] most = {0, 0};
        t.onEachTick(() -> {
            for (StaleCrumb one : crumbs(t, man)) {
                double aside = way.cross(one.position().subtract(pig.position())).y;
                most[0] = Math.min(most[0], aside);
                most[1] = Math.max(most[1], aside);
            }
        });
        apart(t, man)
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.EMBRACE), "It never gets up"))
            .thenExecute(() -> t.assertTrue(most[0] < -0.8 && most[1] > 0.8, "They all ran past him on one side: " + most[0] + " to " + most[1]))
            .thenExecute(() -> t.assertTrue(man.missing() == 0, "It lacks " + man.missing() + " pieces"))
            .thenSucceed();
    }

    /** Somebody who jumps onto the pieces: that hurts, and what has been stamped on is gone for good. */
    private static void staleStamped(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        StaleMan man = man(t, somebody(t, new Vec3(9.5, 2, 7.5)));
        Player foot = t.makeMockPlayer(GameType.SURVIVAL);
        foot.setPos(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
        t.getLevel().addFreshEntity(foot);
        float[] before = {0};
        apart(t, man)
            .thenIdle(8)
            .thenExecute(() -> {
                before[0] = man.getHealth();
                StaleCrumb last = crumbs(t, man).stream().filter(c -> c.part() == StaleMan.ARM_L).findFirst().orElseThrow();
                foot.setPos(last.position().add(0, 0.2, 0));
                foot.fallDistance = 1;
                last.tick();
                foot.setPos(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
                t.assertTrue(last.isRemoved() && man.lacks(StaleMan.ARM_L), "It can be stamped on for ever");
                t.assertTrue(man.getHealth() < before[0], "It does not feel it");
            })
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.EMBRACE), "It never gets up"))
            .thenExecute(() -> {
                t.assertTrue(man.lacks(StaleMan.ARM_L), "It has got its arm back");
                foot.discard();
            })
            .thenSucceed();
    }

    /** The right thing to do: turn round while it gets up, and leave. */
    private static void staleStepsAside(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        Pig pig = somebody(t, new Vec3(8.5, 2, 7.5));
        StaleMan man = man(t, pig);
        apart(t, man)
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.RISE) && man.acts().gone() > 22, "It never gets up"))
            .thenExecute(() -> pig.setPos(t.absoluteVec(new Vec3(3.5, 2, 3.5))))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(StaleMan.EMBRACE), "Its arms stay open"))
            .thenWaitUntil(() -> t.assertFalse(man.acts().busy(), "Its arms stay closed"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == 40, "It hurt all the same"))
            .thenSucceed();
    }

    /** Dead in pieces is dead altogether. */
    private static void staleDies(GameTestHelper t) {
        WildTests.floor(t, ModBlocks.WAFER_BLOCK.get());
        StaleMan man = man(t, somebody(t, new Vec3(9.5, 2, 7.5)));
        apart(t, man)
            .thenIdle(6)
            .thenExecute(() -> man.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(crumbs(t, man).isEmpty(), "Its pieces go on without it"))
            .thenSucceed();
    }
}

package dev.frostbound.wild.tinsel;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/starlight_tinsel_canopy.py as well. */
public final class TinselTrials {
    private static final BlockPos FRUIT = new BlockPos(7, 6, 7), BRANCH = new BlockPos(7, 7, 7);
    /** Leaves that stay, or else the tree is gone before the squirrel is there. */
    private static final BlockState LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private TinselTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_tinsel_squirrel", () -> TinselTrials::squirrel);
        tests.register("wild_tinsel_squirrel_late", () -> TinselTrials::squirrelLate);
        tests.register("wild_tinsel_squirrel_felled", () -> TinselTrials::squirrelFelled);
        tests.register("wild_tinsel_squirrel_blow", () -> TinselTrials::squirrelBlow);
        tests.register("wild_tinsel_garland_nobody", () -> TinselTrials::garlandNobody);
        tests.register("wild_tinsel_squirrel_no_way", () -> TinselTrials::squirrelNoWay);
        tests.register("wild_tinsel_squirrel_hurt", () -> TinselTrials::squirrelHurt);
        tests.register("wild_tinsel_garland", () -> TinselTrials::garland);
        tests.register("wild_tinsel_garland_miss", () -> TinselTrials::garlandMiss);
        tests.register("wild_tinsel_garland_no_way", () -> TinselTrials::garlandNoWay);
        tests.register("wild_tinsel_garland_dies", () -> t -> letsGo(t, (garland, one) -> garland.kill(t.getLevel())));
        tests.register("wild_tinsel_garland_cut", () -> t -> letsGo(t, (garland, one) -> t.setBlock(BRANCH, Blocks.AIR)));
        tests.register("wild_tinsel_garland_friend", () -> t -> letsGo(t, (garland, one) -> {
            Villager friend = person(t, new Vec3(3.5, 2, 3.5));
            garland.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 2);
        }));
        tests.register("wild_tinsel_garland_player", () -> TinselTrials::garlandPlayer);
    }

    // ------------------------------------------------------------------------- the squirrel
    /** A tree with one branch, a fruit hanging from it, and a wall in front. */
    private static LanternSquirrel tree(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(10, y, 7), Blocks.SPRUCE_LOG);
        for (int x = 6; x <= 9; x++) t.setBlock(new BlockPos(x, 7, 7), LEAVES);
        t.setBlock(FRUIT, ModBlocks.STARLIGHT_LANTERN_FRUIT.get());
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        return t.spawn(TinselLife.LANTERN_SQUIRREL.get(), new BlockPos(2, 2, 7));
    }

    private static boolean fruit(GameTestHelper t) { return t.getBlockState(FRUIT).is(ModBlocks.STARLIGHT_LANTERN_FRUIT); }

    /** Round the wall, up the trunk, over to the fruit, down with it, and in the end everything is as it was. */
    private static void squirrel(GameTestHelper t) {
        LanternSquirrel squirrel = tree(t);
        Stride hop = new Stride(squirrel);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(squirrel.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> {
                t.assertTrue(squirrel.acts().busy(), (squirrel.errand().busy() ? "It is still on its way at " : "It has given up at ") + t.relativeVec(squirrel.position()) + ", fruit " + fruit(t));
                Vec3 at = t.relativeVec(squirrel.position());
                t.assertTrue(squirrel.acts().is(LanternSquirrel.MOUNT) && Math.hypot(at.x - 10.5, at.z - 7.5) < 1.3, "It began at " + at);
            })
            .thenWaitUntil(() -> {
                hop.measure();
                t.assertTrue(squirrel.acts().is(LanternSquirrel.CLIMB) && squirrel.acts().gone() > 1, "It does not climb: " + squirrel.acts().now());
            })
            .thenExecute(() -> t.assertTrue(hop.longest < 0.3, "It is on the trunk all at once: " + hop.longest + " blocks in one tick"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.DANGLE) && fruit(t), "It does not reach the fruit: " + squirrel.acts().now() + " at " + t.relativeVec(squirrel.position())))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.EAT) && squirrel.onGround() && !fruit(t), "It does not come down with it: " + squirrel.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(squirrel.isLit() && squirrel.hasEffect(MobEffects.GLOWING), "It does not begin to shine"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.COVER), "It does not hide: " + squirrel.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(!squirrel.acts().busy() && !squirrel.isLit() && !squirrel.hasEffect(MobEffects.GLOWING) && fruit(t), "Not everything is as it was before: " + squirrel.acts().now() + ", fruit " + fruit(t)))
            .thenExecute(() -> t.assertTrue(squirrel.getHealth() == squirrel.getMaxHealth() && !squirrel.isNoGravity(), "It has hurt itself"))
            .thenSucceed();
    }

    /** Somebody picks the fruit while it hangs from it. It falls, it is dizzy, and that was it: there is nothing to eat and nothing to shine from. */
    private static void squirrelLate(GameTestHelper t) {
        LanternSquirrel squirrel = tree(t);
        boolean[] shone = {false};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(squirrel.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.DANGLE), "It does not reach the fruit: " + squirrel.acts().now()))
            .thenExecute(() -> t.setBlock(FRUIT, Blocks.AIR))
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(squirrel.acts().is(LanternSquirrel.DANGLE) || squirrel.isNoGravity(), "It hangs from nothing"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.DAZED) && squirrel.onGround(), "It does not fall down: " + squirrel.acts().now()))
            .thenWaitUntil(() -> {
                shone[0] |= squirrel.isLit() || squirrel.acts().is(LanternSquirrel.EAT) || squirrel.acts().is(LanternSquirrel.LIGHT);
                t.assertFalse(squirrel.acts().busy(), "It never gets up");
            })
            .thenExecute(() -> t.assertFalse(shone[0] || squirrel.isNoGravity() || fruit(t), "It has eaten a fruit that was not there"))
            .thenSucceed();
    }

    /** Somebody fells the tree while it climbs. */
    private static void squirrelFelled(GameTestHelper t) {
        LanternSquirrel squirrel = tree(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(squirrel.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.CLIMB) && squirrel.acts().gone() > 5, "It does not climb: " + squirrel.acts().now()))
            .thenExecute(() -> { for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(10, y, 7), Blocks.AIR); })
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(squirrel.acts().is(LanternSquirrel.CLIMB) || squirrel.acts().is(LanternSquirrel.PERCH) || squirrel.isNoGravity(), "It climbs on where there is no tree: " + squirrel.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround() && !squirrel.acts().busy() && !squirrel.isLit(), "It does not get over it: " + squirrel.acts().now()))
            .thenSucceed();
    }

    /** A blow while it shines: the scene is over, it is dark, and it does not go on somewhere else. */
    private static void squirrelBlow(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        LanternSquirrel squirrel = t.spawn(TinselLife.LANTERN_SQUIRREL.get(), new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> squirrel.acts().start(LanternSquirrel.LIGHT))
            .thenWaitUntil(() -> t.assertTrue(squirrel.isLit() && squirrel.acts().is(LanternSquirrel.COVER), "It does not hide"))
            .thenExecute(() -> squirrel.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenExecuteFor(30, () -> t.assertFalse(squirrel.acts().busy() || squirrel.errand().busy() || squirrel.isLit() || squirrel.hasEffect(MobEffects.GLOWING), "It goes on all the same: " + squirrel.acts().now()))
            .thenSucceed();
    }

    /** How far somebody gets within one tick, at most. */
    private static final class Stride {
        private final LivingEntity one;
        private Vec3 last;
        double longest;

        Stride(LivingEntity one) { this.one = one; }

        void measure() {
            if (last != null) longest = Math.max(longest, last.distanceTo(one.position()));
            last = one.position();
        }
    }

    /** The tree stands behind glass: it does not even try. */
    private static void squirrelNoWay(GameTestHelper t) {
        LanternSquirrel squirrel = tree(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(5, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(squirrel.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(squirrel.acts().busy() || squirrel.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody hits it while it hangs from the fruit, and while it eats it. The tree gets its fruit back. */
    private static void squirrelHurt(GameTestHelper t) {
        LanternSquirrel squirrel = tree(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(squirrel.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(squirrel.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(squirrel.acts().is(LanternSquirrel.EAT) && !fruit(t), "It never eats"))
            .thenExecute(() -> squirrel.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenWaitUntil(() -> t.assertTrue(fruit(t), "The fruit is gone for good"))
            .thenExecute(() -> t.assertFalse(squirrel.isNoGravity(), "It floats"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the garland
    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.setNoAi(false);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static Garland branch(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, 7, z), LEAVES);
        Garland garland = t.spawn(TinselLife.GARLAND.get(), new BlockPos(7, 2, 7));
        hang(t, garland);
        return garland;
    }

    /** From this branch and no other, so that everybody knows which one to cut. */
    private static void hang(GameTestHelper t, Garland garland) {
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) if (x != 7 || z != 7) t.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
        t.assertTrue(garland.settle(t.getLevel()), "It finds nothing to hang from");
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
        t.assertTrue(t.absolutePos(BRANCH).equals(garland.anchor()), "It hangs from " + t.relativePos(garland.anchor()).toShortString());
    }

    /** Whoever stands still goes up, head down, with room for all of them, and comes down again without a scratch more than they had. */
    private static void garland(GameTestHelper t) {
        Garland garland = branch(t);
        Villager one = person(t, new Vec3(9.5, 2, 8.5));
        double ground = t.absolutePos(BRANCH).getY() - 5;
        double[] top = {0};
        Stride pull = new Stride(one);
        garland.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> {
                if (one.onGround()) pull.measure();
                t.assertTrue(one.getVehicle() == garland, "It does not catch whoever stands still: " + garland.acts().now());
            })
            .thenExecute(() -> t.assertTrue(garland.over(1) < 0.7F, "They are head down all at once"))
            .thenWaitUntil(() -> {
                pull.measure();
                top[0] = Math.max(top[0], one.getY() - ground);
                t.assertTrue(t.getLevel().noCollision(one, one.getBoundingBox().deflate(0.05)), "It pulls them into a block at " + t.relativeVec(one.position()));
                t.assertTrue(one.getVehicle() == null, "It never lets go");
            })
            .thenExecute(() -> t.assertTrue(pull.longest < 0.6, "It does not pull them, it puts them somewhere else: " + pull.longest + " blocks in one tick"))
            .thenExecute(() -> t.assertTrue(top[0] > 1 && top[0] < 2.6, "It has lifted them " + top[0] + " blocks"))
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "They never come down"))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(one.isAlive() && one.getHealth() >= one.getMaxHealth() - 8 && one.getHealth() < one.getMaxHealth(), "They have " + one.getHealth() + " left"))
            .thenSucceed();
    }

    /** Whoever keeps moving is not where it strikes. */
    private static void garlandMiss(GameTestHelper t) {
        Garland garland = branch(t);
        Villager one = person(t, new Vec3(9.5, 2, 8.5));
        garland.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(garland.acts().is(Garland.GATHER) && garland.acts().gone() > 10, "It does not draw itself up"))
            .thenExecute(() -> one.snapTo(t.absoluteVec(new Vec3(6.5, 2, 9.5))))
            .thenWaitUntil(() -> t.assertTrue(garland.acts().is(Garland.LIMP), "It does not miss: " + garland.acts().now()))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth() && !one.isPassenger(), "It has hit all the same"))
            .thenSucceed();
    }

    /** Whoever it draws itself up for is gone: it lets it be. */
    private static void garlandNobody(GameTestHelper t) {
        Garland garland = branch(t);
        Villager one = person(t, new Vec3(9.5, 2, 8.5));
        garland.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(garland.acts().is(Garland.GATHER) && garland.acts().gone() > 4, "It does not draw itself up"))
            .thenExecute(one::discard)
            .thenIdle(6)
            .thenExecuteFor(30, () -> t.assertFalse(garland.acts().busy(), "It strikes at nobody: " + garland.acts().now()))
            .thenSucceed();
    }

    /** Glass between them: it does not even try. */
    private static void garlandNoWay(GameTestHelper t) {
        Garland garland = branch(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(8, y, z), Blocks.GLASS);
        Villager one = person(t, new Vec3(9.8, 2, 7.5));
        garland.setTarget(one);
        t.startSequence()
            .thenExecuteFor(120, () -> t.assertFalse(garland.acts().busy(), "It thinks it can strike through glass"))
            .thenSucceed();
    }

    private interface End { void of(Garland garland, LivingEntity one); }

    /** Whatever happens to it, whoever hangs from it is free at once and lands softly. */
    private static void letsGo(GameTestHelper t, End end) {
        Garland garland = branch(t);
        Villager one = person(t, new Vec3(8.5, 2, 8.5));
        float[] left = {0};
        garland.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.getVehicle() == garland && one.getY() > t.absolutePos(BRANCH).getY() - 4.2, "It does not catch whoever stands still"))
            .thenExecute(() -> {
                left[0] = one.getHealth();
                end.of(garland, one);
            })
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(one.getVehicle() == null, "It does not let go"))
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "They never come down"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == left[0], "The fall has hurt them"))
            .thenSucceed();
    }

    /** It holds a player for two seconds whatever they do. Then sneaking is enough. And nobody takes it home with them when they log out. */
    private static void garlandPlayer(GameTestHelper t) {
        Garland garland = branch(t);
        ServerPlayer one = t.makeMockServerPlayerInLevel();
        one.snapTo(t.absoluteVec(new Vec3(8.5, 2, 7.5)));
        garland.seize(one);
        one.setShiftKeyDown(true);
        one.stopRiding();
        t.assertTrue(one.getVehicle() == garland, "One can simply step out");
        EventHooks.onEntityTeleportCommand(one, t.getLevel(), one.getX(), one.getY(), one.getZ());                 // whoever goes somewhere else altogether is free, however tight it holds
        t.assertTrue(one.getVehicle() == null, "Not even a teleport gets them off");
        one.setShiftKeyDown(false);
        garland.seize(one);
        t.assertTrue(one.getVehicle() == garland && one.getEyeHeight() < 0.5, "It does not hold them, or their eyes are at " + one.getEyeHeight());
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> one.setShiftKeyDown(true))
            .thenExecuteFor(20, () -> t.assertTrue(one.getVehicle() == garland, "One can simply step out"))
            .thenWaitUntil(() -> t.assertTrue(one.getVehicle() == null, "One cannot wriggle out"))
            .thenExecute(() -> {
                t.assertTrue(garland.acts().gone() < 60 && one.getEyeHeight() > 1, "They are still upside down");
                one.setShiftKeyDown(false);
                garland.seize(one);
                t.assertTrue(one.getVehicle() == garland, "It does not hold them again");
                t.getLevel().getServer().getPlayerList().remove(one);
                t.assertTrue(one.getVehicle() == null && garland.isAlive() && !garland.isRemoved(), "They have taken it along");
            })
            .thenSucceed();
    }
}

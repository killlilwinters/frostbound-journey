package dev.frostbound.wild.waxwood;

import com.mojang.serialization.JsonOps;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/candlelit_waxwood.py as well. */
public final class WaxwoodTrials {
    private static final BlockPos CANDLE = new BlockPos(10, 2, 7), FIRE = new BlockPos(10, 2, 3), TAPER = new BlockPos(10, 2, 11), LANTERN = new BlockPos(12, 2, 12), HIVE_FIRE = new BlockPos(3, 2, 12);

    private WaxwoodTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_waxwood_mouse", () -> WaxwoodTrials::mouse);
        tests.register("wild_waxwood_mouse_no_way", () -> WaxwoodTrials::mouseNoWay);
        tests.register("wild_waxwood_mouse_no_candle", () -> WaxwoodTrials::mouseNoCandle);
        tests.register("wild_waxwood_lights_death", () -> t -> lights(t, one -> one.kill(t.getLevel())));
        tests.register("wild_waxwood_lights_unloaded", () -> t -> lights(t, one -> one.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)));
        tests.register("wild_waxwood_lights_later", () -> WaxwoodTrials::lightsLater);
        tests.register("wild_waxwood_relit", () -> WaxwoodTrials::relit);
        tests.register("wild_waxwood_torch", () -> WaxwoodTrials::torch);
        tests.register("wild_waxwood_bell", () -> WaxwoodTrials::bell);
        tests.register("wild_waxwood_bell_miss", () -> WaxwoodTrials::bellMiss);
        tests.register("wild_waxwood_bell_roof", () -> WaxwoodTrials::bellRoof);
        tests.register("wild_waxwood_bell_dies", () -> t -> letsGo(t, one -> one.kill(t.getLevel())));
        tests.register("wild_waxwood_bell_unloaded", () -> t -> letsGo(t, one -> one.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)));
        tests.register("wild_waxwood_bell_friend", () -> t -> letsGo(t, one -> one.bell().hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(person(t, new Vec3(12.5, 2, 12.5))), 1)));
        tests.register("wild_waxwood_bell_light", () -> t -> letsGo(t, one -> placed(t, new BlockPos(9, 2, 10))));
        tests.register("wild_waxwood_bell_player", () -> WaxwoodTrials::bellPlayer);
        tests.register("wild_waxwood_candle_gone", () -> WaxwoodTrials::candleGone);
        tests.register("wild_waxwood_bell_roof_late", () -> WaxwoodTrials::bellRoofLate);
    }

    private static boolean burns(GameTestHelper t, BlockPos p) { return t.getBlockState(p).getValueOrElse(BlockStateProperties.LIT, false); }

    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static boolean knows(ServerPlayer one, String name) {
        var it = one.level().getServer().getAdvancements().get(Frostbound.id("story/" + name));
        return it != null && one.getAdvancements().getOrStartProgress(it).isDone();
    }

    // ------------------------------------------------------------------------- the mouse
    /** A candle that is out, and a wall before it. */
    private static WickMouse clearing(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(CANDLE, Blocks.CANDLE);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        return t.spawn(WaxwoodLife.WICK_MOUSE.get(), new BlockPos(3, 2, 7));
    }

    private static void noFire(GameTestHelper t) {
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(13, 5, 13))) t.assertFalse(t.getBlockState(p).is(Blocks.FIRE), "Something burns");
    }

    /** Round the wall, to the candle; it burns, and stays that way; and its tail does not. */
    private static void mouse(GameTestHelper t) {
        WickMouse mouse = clearing(t);
        ServerPlayer watcher = t.makeMockServerPlayerInLevel();
        watcher.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(mouse.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(mouse.perform(t.getLevel()) && !mouse.acts().busy(), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.LIGHT), "It does not begin: " + mouse.acts().now()))
            .thenExecute(() -> {
                Vec3 at = t.relativeVec(mouse.position());
                double far = Math.hypot(at.x - 10.5, at.z - 7.5);
                t.assertTrue(Math.abs(far - 0.9) < 0.15, "It stands " + far + " from the candle");
                t.assertFalse(burns(t, CANDLE), "It burns too early");
            })
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.WARM) && burns(t, CANDLE), "The candle does not burn"))
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.CONTENT) && !mouse.isLit(), "Its tail still burns: " + mouse.acts().now()))
            .thenWaitUntil(() -> t.assertFalse(mouse.acts().busy(), "It never ends"))
            .thenExecute(() -> {
                boolean seen = knows(watcher, "own_tail");
                CitadelTests.leave(watcher);
                t.assertTrue(burns(t, CANDLE) && mouse.getHealth() == mouse.getMaxHealth() && seen, "It was all for nothing");
                noFire(t);
            })
            .thenSucceed();
    }

    /** Behind glass: then it has only its own tail, and the candle stays as it is. */
    private static void mouseNoWay(GameTestHelper t) {
        WickMouse mouse = clearing(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(6, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(mouse.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(mouse.perform(t.getLevel()) && mouse.acts().is(WickMouse.OWN) && !mouse.errand().busy(), "It thinks it can get through glass"))
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.NOTICE) && mouse.isLit(), "It smells nothing: " + mouse.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.CONTENT) && !mouse.isLit(), "Its tail still burns"))
            .thenExecute(() -> t.assertFalse(burns(t, CANDLE), "It has lit the candle through the glass"))
            .thenExecute(() -> t.assertFalse(mouse.perform(t.getLevel()), "It lights things with a tail that is out"))
            .thenSucceed();
    }

    /** Somebody takes the candle away from before its nose. */
    private static void mouseNoCandle(GameTestHelper t) {
        WickMouse mouse = clearing(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(mouse.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(mouse.perform(t.getLevel()), "It does not find the way"))
            .thenWaitUntil(() -> t.assertTrue(mouse.acts().is(WickMouse.LIGHT), "It does not begin"))
            .thenExecute(() -> t.setBlock(CANDLE, Blocks.AIR))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!mouse.acts().busy() && mouse.isLit() && t.getBlockState(CANDLE).isAir(), "It lights the air"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the lights
    private static BlockState lit(Block of) { return of.defaultBlockState().setValue(BlockStateProperties.LIT, true); }

    private static TheSnuffer street(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(CANDLE, lit(Blocks.CANDLE).setValue(BlockStateProperties.CANDLES, 3));
        t.setBlock(FIRE, lit(Blocks.CAMPFIRE));
        t.setBlock(TAPER, CandleBlocks.TAPER_CANDLE_SAPLING.get().defaultBlockState());
        t.setBlock(LANTERN, Blocks.LANTERN);
        t.setBlock(HIVE_FIRE, lit(Blocks.CAMPFIRE));
        t.setBlock(HIVE_FIRE.above(2), Blocks.BEEHIVE);
        TheSnuffer one = t.spawn(WaxwoodLife.THE_SNUFFER.get(), new BlockPos(6, 2, 7));
        one.targetSelector.removeAllGoals(goal -> true);
        return one;
    }

    private static boolean out(GameTestHelper t, BlockPos p) { return Snuffed.get(t.getLevel().getServer()).isOut(t.getLevel(), t.absolutePos(p)); }

    /** One after the other he puts out what may be put out, and grows; and when he is gone it is all as it was. */
    private static void lights(GameTestHelper t, Consumer<TheSnuffer> end) {
        TheSnuffer one = street(t);
        t.startSequence()
            .thenWaitUntil(() -> {
                if (one.onGround() && !one.acts().busy() && !one.errand().busy()) one.goesToALight(t.getLevel());
                t.assertTrue(one.lights() == 3, "He has put out " + one.lights() + ": " + one.acts().now() + " at " + t.relativeVec(one.position()));
            })
            .thenIdle(60)
            .thenExecute(() -> {
                t.assertTrue(!burns(t, CANDLE) && !burns(t, FIRE) && out(t, TAPER), "They still burn");
                t.assertTrue(t.getBlockState(TAPER).is(CandleBlocks.TAPER_CANDLE_SAPLING.get()), "The taper is gone");
                t.assertTrue(burns(t, HIVE_FIRE) && t.getBlockState(LANTERN).is(Blocks.LANTERN) && one.lights() == 3, "He puts out what he should not");
                t.assertTrue(one.getScale() > 1, "He does not grow: " + one.getScale());
                end.accept(one);
            })
            .thenWaitUntil(() -> t.assertTrue(burns(t, CANDLE) && burns(t, FIRE) && !out(t, TAPER) && !out(t, CANDLE) && !out(t, FIRE), "They stay dark"))
            .thenExecute(() -> t.assertTrue(t.getBlockState(CANDLE).equals(lit(Blocks.CANDLE).setValue(BlockStateProperties.CANDLES, 3)) && t.getBlockState(FIRE).equals(lit(Blocks.CAMPFIRE)), "They are not what they were"))
            .thenSucceed();
    }

    /** Written down with the world, read again, and due after a minute. What somebody has taken away in the meantime stays away. */
    private static void lightsLater(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(CANDLE, lit(Blocks.CANDLE));
        t.setBlock(FIRE, lit(Blocks.CAMPFIRE));
        ServerLevel level = t.getLevel();
        Snuffed own = new Snuffed();
        UUID nobody = UUID.randomUUID();
        t.assertTrue(own.snuff(level, t.absolutePos(CANDLE), nobody) && own.snuff(level, t.absolutePos(FIRE), nobody) && !burns(t, CANDLE) && !burns(t, FIRE), "They do not go out");
        Snuffed again = Snuffed.CODEC.parse(JsonOps.INSTANCE, Snuffed.CODEC.encodeStart(JsonOps.INSTANCE, own).getOrThrow()).getOrThrow();
        t.setBlock(FIRE, Blocks.AIR);
        again.sweep(level.getServer(), 0);
        t.assertFalse(burns(t, CANDLE), "It burns too early");
        again.sweep(level.getServer(), Snuffed.LASTS + 1);
        t.assertTrue(burns(t, CANDLE) && t.getBlockState(FIRE).isAir(), "It stays dark, or a fire comes back that somebody has taken away");
        t.succeed();
    }

    /** Whoever lights them again makes him smaller, and it hurts. */
    private static void relit(GameTestHelper t) {
        TheSnuffer one = street(t);
        t.setBlock(FIRE, Blocks.AIR);
        float[] had = {0};
        t.startSequence()
            .thenWaitUntil(() -> {
                if (one.onGround() && !one.acts().busy() && !one.errand().busy()) one.goesToALight(t.getLevel());
                t.assertTrue(one.lights() == 2 && !one.acts().busy(), "He has put out " + one.lights());
            })
            .thenExecute(() -> {
                had[0] = one.getHealth();
                one.goalSelector.removeAllGoals(goal -> true);
                t.setBlock(CANDLE, lit(Blocks.CANDLE).setValue(BlockStateProperties.CANDLES, 3));
            })
            .thenIdle(4)
            .thenExecute(() -> {
                t.assertTrue(one.lights() == 1 && one.getHealth() < had[0] && one.acts().is(TheSnuffer.RECOIL), "It does not trouble him: " + one.lights() + ", " + one.getHealth());
                had[0] = one.getHealth();
            })
            .thenIdle(30)
            .thenExecute(() -> {
                ServerPlayer friend = CitadelTests.fighter(t, t.absoluteVec(new Vec3(11.5, 2, 9.5)));
                friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
                BlockPos p = t.absolutePos(TAPER);
                var use = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(friend, InteractionHand.MAIN_HAND, p, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
                CitadelTests.leave(friend);
                t.assertTrue(use.isCanceled() && !out(t, TAPER) && one.lights() == 0 && one.getHealth() < had[0], "One cannot light a taper again");
                one.discard();
            })
            .thenSucceed();
    }

    private static void placed(GameTestHelper t, BlockPos at) {
        ServerPlayer friend = CitadelTests.fighter(t, t.absoluteVec(new Vec3(12.5, 2, 9.5)));
        BlockSnapshot before = BlockSnapshot.create(t.getLevel().dimension(), t.getLevel(), t.absolutePos(at));
        t.setBlock(at, Blocks.TORCH);
        NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(before, t.getBlockState(at.below()), friend));
        CitadelTests.leave(friend);
    }

    /** A torch before his nose is worth as much. */
    private static void torch(GameTestHelper t) {
        TheSnuffer one = street(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                placed(t, new BlockPos(9, 2, 9));
                t.assertTrue(one.acts().is(TheSnuffer.RECOIL) && one.getHealth() < one.getMaxHealth(), "He does not mind a torch");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the bell
    private static TheSnuffer hunter(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSnuffer one = t.spawn(WaxwoodLife.THE_SNUFFER.get(), new BlockPos(3, 2, 7));
        one.targetSelector.removeAllGoals(goal -> true);
        return one;
    }

    /** Whoever stands still is under it, for four seconds at most, and can walk again afterward. */
    private static void bell(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        Villager victim = person(t, new Vec3(8.5, 2, 7.5));
        one.setTarget(victim);
        int[] held = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheSnuffer.FLING), "He does not throw it"))
            .thenWaitUntil(() -> t.assertTrue(one.bell() != null && one.hookIsEmpty() && one.bell().state() == SnufferBell.HOVER, "It does not hang over anybody"))
            .thenExecute(() -> t.assertTrue(victim.getHealth() == victim.getMaxHealth(), "It hurts before it is down"))
            .thenWaitUntil(() -> t.assertTrue(SnufferBell.isHeld(victim), "It does not catch whoever stands still"))
            .thenWaitUntil(() -> {
                if (++held[0] == 30) {
                    Vec3 to = one.bell().position().subtract(one.position()).multiply(1, 0, 1).normalize();
                    t.assertTrue(one.acts().is(TheSnuffer.PRESS) && to.dot(Vec3.directionFromRotation(0, one.yBodyRot)) > 0.95, "He does not look at what he holds down");
                }
                t.assertFalse(SnufferBell.isHeld(victim), "It never lets go");
            })
            .thenExecute(() -> {
                t.assertTrue(held[0] > 60 && held[0] <= 90, "It has held them for " + held[0]);
                t.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.getHealth() >= victim.getMaxHealth() - 8, "They have " + victim.getHealth() + " left");
            })
            .thenWaitUntil(() -> t.assertTrue(one.bell() == null && !one.hookIsEmpty(), "It does not come back"))
            .thenSucceed();
    }

    /** Two steps aside while it hangs there. */
    private static void bellMiss(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        Villager victim = person(t, new Vec3(8.5, 2, 7.5));
        one.setTarget(victim);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.bell() != null && one.bell().state() == SnufferBell.HOVER && one.bell().gone() >= SnufferBell.FOLLOWS, "It does not hang over anybody"))
            .thenExecute(() -> victim.snapTo(t.absoluteVec(new Vec3(8.5, 2, 9.3))))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(TheSnuffer.MISSED), "He does not notice: " + one.acts().now()))
            .thenExecute(() -> t.assertTrue(victim.getHealth() == victim.getMaxHealth() && !SnufferBell.isHeld(victim), "It has caught them all the same"))
            .thenSucceed();
    }

    /** Under a roof there is nothing to fear from it. */
    private static void bellRoof(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        for (int x = 6; x <= 11; x++) for (int z = 5; z <= 10; z++) t.setBlock(new BlockPos(x, 5, z), Blocks.SPRUCE_PLANKS);
        Villager victim = person(t, new Vec3(8.5, 2, 7.5));
        t.startSequence()
            .thenExecuteFor(100, () -> {
                one.setTarget(victim);
                t.assertFalse(one.acts().is(TheSnuffer.FLING), "He throws it through a roof");
            })
            .thenSucceed();
    }

    /** Whatever ends it, whoever is under it is free at once, and nothing of it is left. */
    private static void letsGo(GameTestHelper t, Consumer<TheSnuffer> end) {
        TheSnuffer one = hunter(t);
        Villager victim = person(t, new Vec3(8.5, 2, 7.5));
        one.setTarget(victim);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(SnufferBell.isHeld(victim), "It does not catch them"))
            .thenIdle(5)
            .thenExecute(() -> {
                end.accept(one);
                t.assertFalse(SnufferBell.isHeld(victim), "It does not let go");
            })
            .thenIdle(16)
            .thenExecute(() -> t.assertTrue(t.getEntities(WaxwoodLife.SNUFFER_BELL.get()).isEmpty() && victim.isAlive(), "The bell is still here"))
            .thenSucceed();
    }

    /** From inside: five knocks, or one's back under it. */
    private static void bellPlayer(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        ServerPlayer player = CitadelTests.fighter(t, t.absoluteVec(new Vec3(8.5, 2, 7.5)));
        List<int[]> times = List.of(new int[1]);
        t.startSequence()
            .thenExecute(() -> one.setTarget(player))
            .thenWaitUntil(() -> t.assertTrue(SnufferBell.isHeld(player), "It does not catch them"))
            .thenExecute(() -> {
                SnufferBell bell = one.bell();
                t.assertTrue(bell != null && SnufferBell.over(player) == bell, "They are not under it");
                for (int k = 0; k < SnufferBell.KNOCKS; k++) {
                    t.assertTrue(SnufferBell.isHeld(player), "It opens after " + k);
                    bell.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(player), 1);
                }
                t.assertFalse(SnufferBell.isHeld(player), "Knocking does not help");
            })
            .thenWaitUntil(() -> t.assertTrue(one.bell() == null && !one.acts().busy(), "It does not come back"))
            .thenExecute(() -> {
                one.setTarget(player);
                t.assertTrue(one.perform(t.getLevel()), "He does not throw it again");
            })
            .thenWaitUntil(() -> t.assertTrue(SnufferBell.isHeld(player), "It does not catch them again"))
            .thenExecute(() -> player.setShiftKeyDown(true))
            .thenWaitUntil(() -> {
                times.getFirst()[0]++;
                t.assertFalse(SnufferBell.isHeld(player), "One cannot lift it");
            })
            .thenExecute(() -> {
                CitadelTests.leave(player);
                t.assertTrue(times.getFirst()[0] <= SnufferBell.HEAVES + 5, "It takes " + times.getFirst()[0]);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- what they need is taken away
    /** Somebody takes the candle away while he raises his pole. */
    private static void candleGone(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        t.setBlock(CANDLE, lit(Blocks.CANDLE));
        t.startSequence()
            .thenWaitUntil(() -> {
                if (one.onGround() && !one.acts().busy() && !one.errand().busy()) one.goesToALight(t.getLevel());
                t.assertTrue(one.acts().is(TheSnuffer.SNUFF), "He does not get there");
            })
            .thenExecute(() -> t.setBlock(CANDLE, Blocks.AIR))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(!one.acts().is(TheSnuffer.SNUFF) && one.lights() == 0, "He puts out the air"))
            .thenSucceed();
    }

    /** It hangs over somebody already, and they get a block over their head in time: it goes home. */
    private static void bellRoofLate(GameTestHelper t) {
        TheSnuffer one = hunter(t);
        Villager victim = person(t, new Vec3(8.5, 2, 7.5));
        one.setTarget(victim);
        t.onEachTick(() -> t.assertFalse(SnufferBell.isHeld(victim) || victim.getHealth() < victim.getMaxHealth(), "It comes down through a roof"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.bell() != null && one.bell().state() == SnufferBell.HOVER && one.bell().gone() > SnufferBell.FOLLOWS, "It does not hang over anybody"))
            .thenExecute(() -> {
                t.setBlock(new BlockPos(8, 4, 7), Blocks.SPRUCE_PLANKS);
                one.setTarget(null);
            })
            .thenWaitUntil(() -> t.assertTrue(one.bell() == null && !one.hookIsEmpty() && !one.acts().busy(), "It does not come back"))
            .thenSucceed();
    }
}

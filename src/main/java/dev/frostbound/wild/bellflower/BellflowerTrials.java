package dev.frostbound.wild.bellflower;

import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.wild.WildTests;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/bellflower_ice_meadow.py as well. */
public final class BellflowerTrials {
    private static final BlockPos FLOWER = new BlockPos(8, 2, 7);

    private BellflowerTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_bellflower_bee", () -> BellflowerTrials::bee);
        tests.register("wild_bellflower_bee_no_way", () -> BellflowerTrials::beeNoWay);
        tests.register("wild_bellflower_bee_dies", () -> t -> flowerStays(t, (bee, stalk) -> bee.kill(t.getLevel())));
        tests.register("wild_bellflower_bee_unloaded", () -> t -> flowerStays(t, (bee, stalk) -> {
            bee.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            stalk.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        }));
        tests.register("wild_bellflower_bee_picked", () -> BellflowerTrials::beePicked);
        tests.register("wild_bellflower_dance", () -> BellflowerTrials::dance);
        tests.register("wild_bellflower_dance_miss", () -> BellflowerTrials::danceMiss);
        tests.register("wild_bellflower_dance_no_floor", () -> BellflowerTrials::danceNoFloor);
        tests.register("wild_bellflower_dance_no_way", () -> BellflowerTrials::danceNoWay);
        tests.register("wild_bellflower_dance_dies", () -> t -> letsGo(t, dance -> dance.kill(t.getLevel())));
        tests.register("wild_bellflower_dance_unloaded", () -> t -> letsGo(t, dance -> dance.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)));
        tests.register("wild_bellflower_dance_friend", () -> t -> letsGo(t, dance -> dance.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(person(t, new Vec3(3.5, 2, 3.5))), 2)));
        tests.register("wild_bellflower_dance_player", () -> BellflowerTrials::dancePlayer);
    }

    // ------------------------------------------------------------------------- the bee
    /** A flower in the open and a wall before it. */
    private static MuffBee meadow(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        t.setBlock(FLOWER, TaleBlocks.FROSTBELL.get());
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        return t.spawn(BellflowerLife.MUFF_BEE.get(), new BlockPos(2, 2, 7));
    }

    private static boolean flower(GameTestHelper t) { return t.getBlockState(FLOWER).is(TaleBlocks.FROSTBELL); }

    private static List<FrostbellStalk> stalks(GameTestHelper t) { return t.getEntities(BellflowerLife.FROSTBELL_STALK.get()); }

    /** Round the wall, up, down, on its back, and to the lowest flower. The block has been there the whole time, and whoever drinks may be asked for a bottle of it, once. */
    private static void bee(GameTestHelper t) {
        MuffBee bee = meadow(t);
        boolean[] gone = {false};
        double[] top = {0};
        t.onEachTick(() -> gone[0] |= !flower(t));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bee.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(bee.perform(t.getLevel()) && !bee.acts().busy(), "It does not find the way round the wall"))
            .thenWaitUntil(() -> {
                Vec3 at = t.relativeVec(bee.position());
                t.assertTrue(bee.acts().is(MuffBee.HEAVE), "It does not begin: at " + at);
                t.assertTrue(Math.abs(Math.hypot(at.x - 8.5, at.z - 7.5) - 1) < 0.75, "It began at " + at);
            })
            .thenWaitUntil(() -> {
                top[0] = Math.max(top[0], t.relativeVec(bee.position()).y);
                t.assertTrue(bee.acts().is(MuffBee.PERCH) && stalks(t).size() == 1, "It does not get up there: " + bee.acts().now());
            })
            .thenExecute(() -> t.assertTrue(top[0] > 2.8, "It has come up to " + top[0]))
            .thenWaitUntil(() -> t.assertTrue(bee.acts().is(MuffBee.LIE) && bee.onGround(), "It does not roll off: " + bee.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(bee.isFull(), "It never drinks: " + bee.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(!bee.acts().busy() && stalks(t).isEmpty() && !bee.isNoGravity(), "It never ends"))
            .thenExecute(() -> {
                t.assertFalse(gone[0], "The flower was gone for a while");
                t.assertTrue(bee.getHealth() == bee.getMaxHealth(), "It has hurt itself");
                ServerPlayer one = t.makeMockServerPlayerInLevel();
                one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
                bee.mobInteract(one, InteractionHand.MAIN_HAND);
                boolean got = one.getInventory().contains(new ItemStack(Items.HONEY_BOTTLE));
                t.getLevel().getServer().getPlayerList().remove(one);
                t.assertTrue(got && !bee.isFull(), "It does not give anything away, or more than once");
            })
            .thenSucceed();
    }

    /** Behind glass: it does not even try. */
    private static void beeNoWay(GameTestHelper t) {
        MuffBee bee = meadow(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(5, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bee.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(bee.perform(t.getLevel()), "It thinks it can get through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(bee.acts().busy() || bee.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    private interface Mishap { void of(MuffBee bee, FrostbellStalk stalk); }

    /** What the last word was that a player has been told about the flower. */
    private static BlockState told(GameTestHelper t, ServerPlayer one, BlockPos at) {
        BlockState last = null;
        if (one.connection.getConnection().channel() instanceof EmbeddedChannel wire)
            for (Object word : wire.outboundMessages()) if (word instanceof ClientboundBlockUpdatePacket p && p.getPos().equals(t.absolutePos(at))) last = p.getBlockState();
        return last;
    }

    /** In the middle of it the bee is gone. The flower never was, and whoever has been told that there is only air is told better. */
    private static void flowerStays(GameTestHelper t, Mishap mishap) {
        MuffBee bee = meadow(t);
        ServerPlayer watcher = t.makeMockServerPlayerInLevel();
        watcher.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
        boolean[] gone = {false};
        t.onEachTick(() -> {
            gone[0] |= !flower(t);
            watcher.connection.chunkSender.onChunkBatchReceivedByClient(64);                                      // it never answers by itself, and then it is sent no more land than what it has seen first
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bee.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(bee.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(bee.acts().is(MuffBee.SINK) && bee.acts().gone() > 20 && stalks(t).size() == 1, "It never sits on the flower"))
            .thenExecute(() -> {
                BlockState now = told(t, watcher, FLOWER);
                t.assertTrue(now != null && now.isAir(), "The watcher sees " + now + " where the stalk bends");
                mishap.of(bee, stalks(t).getFirst());
            })
            .thenWaitUntil(() -> t.assertTrue(stalks(t).isEmpty(), "The stalk stays"))
            .thenIdle(3)                                                                                          // words go out at the end of a tick
            .thenExecute(() -> {
                BlockState now = told(t, watcher, FLOWER);
                t.getLevel().getServer().getPlayerList().remove(watcher);
                t.assertTrue(now != null && now.is(TaleBlocks.FROSTBELL), "The watcher still sees " + now);
                t.assertFalse(gone[0], "The flower was gone");
            })
            .thenSucceed();
    }

    /** Somebody picks the flower from under it: the stalk goes with it, and the bee comes down. */
    private static void beePicked(GameTestHelper t) {
        MuffBee bee = meadow(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bee.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(bee.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(bee.acts().is(MuffBee.PERCH) && bee.acts().gone() > 5 && stalks(t).size() == 1, "It never sits on the flower"))
            .thenExecute(() -> {
                ServerPlayer one = t.makeMockServerPlayerInLevel();
                one.snapTo(t.absoluteVec(new Vec3(9.5, 2, 9.5)));
                stalks(t).getFirst().hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(one), 1);
                t.getLevel().getServer().getPlayerList().remove(one);
                t.assertFalse(flower(t), "One cannot pick it");
            })
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(stalks(t).isEmpty() && !bee.acts().busy(), "It sits on nothing: " + bee.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(bee.onGround() && !bee.isNoGravity() && bee.isAlive(), "It hangs in the air"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the last dance
    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static LastDance guest(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        return t.spawn(BellflowerLife.LAST_DANCE.get(), new BlockPos(3, 2, 7));
    }

    /** Whoever stands still is led round for four seconds and a half, at arm's length, through no wall, and is hurt a little and let go. */
    private static void dance(GameTestHelper t) {
        LastDance dance = guest(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        int[] held = {0};
        double[] round = {0, 0, 0}, last = {0, 0}, worst = {0, 0};
        Vec3[] was = {null};
        t.onEachTick(() -> {
            Vec3 now = one.position();
            if (was[0] != null) worst[0] = Math.max(worst[0], now.subtract(was[0]).horizontalDistance());
            was[0] = now;
        });
        dance.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dance.acts().is(LastDance.BOW), "It does not ask"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "It has not asked first"))
            .thenWaitUntil(() -> t.assertTrue(one.getVehicle() == dance, "It does not catch whoever stands still: " + dance.acts().now()))
            .thenWaitUntil(() -> {
                held[0]++;
                Vec3 off = one.position().subtract(dance.position());
                double yaw = Math.toDegrees(Math.atan2(off.z, off.x));
                if (held[0] > 2 && one.isPassenger()) {
                    double by = net.minecraft.util.Mth.wrapDegrees(yaw - round[1]);
                    round[0] += Math.abs(by);
                    if (held[0] > 3) worst[1] = Math.max(worst[1], Math.abs(by - last[0]));
                    last[0] = by;
                    round[2] = Math.max(round[2], Math.abs(off.horizontalDistance() - LastDance.ARM));
                }
                round[1] = yaw;
                if (!t.getLevel().noCollision(one, one.getBoundingBox().deflate(0.05))) held[0] = 1000;
                t.assertTrue(one.getVehicle() == null, "It never lets go");
            })
            .thenExecute(() -> {
                t.assertTrue(held[0] > 80 && held[0] < 100, "It has held them for " + held[0] + " ticks, or led them into a wall");
                t.assertTrue(round[0] > 500 && round[0] < 720 && round[2] < 0.1, "It has led them round by " + round[0] + " degrees, " + round[2] + " off");
                t.assertTrue(one.getHealth() < one.getMaxHealth() && one.getHealth() >= one.getMaxHealth() - 8, "They have " + one.getHealth() + " left");
                t.assertTrue(worst[0] < 0.3, "They are torn along, by " + worst[0] + " blocks in a tick");
                t.assertTrue(worst[1] < 5, "It turns about at one go, by " + worst[1] + " degrees");
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(one.onGround() && dance.acts().is(LastDance.THANK), "It does not say thank you: " + dance.acts().now()))
            .thenSucceed();
    }

    /** Whoever steps aside while it bows is not where it goes. */
    private static void danceMiss(GameTestHelper t) {
        LastDance dance = guest(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        dance.setTarget(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dance.acts().is(LastDance.BOW) && dance.acts().gone() > 18, "It does not ask"))
            .thenExecute(() -> one.snapTo(t.absoluteVec(new Vec3(8.5, 2, 9.8))))
            .thenWaitUntil(() -> t.assertTrue(dance.acts().is(LastDance.MISS), "It does not miss: " + dance.acts().now()))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth() && !one.isPassenger(), "It has caught them all the same"))
            .thenSucceed();
    }

    /** With an old wall beside one, or a hole, there is no dancing. */
    private static void danceNoFloor(GameTestHelper t) {
        LastDance dance = guest(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        t.setBlock(new BlockPos(8, 2, 8), Blocks.STONE);
        t.startSequence()
            .thenExecuteFor(100, () -> {
                dance.setTarget(one);
                t.assertFalse(dance.acts().is(LastDance.BOW) && one.distanceToSqr(t.absoluteVec(new Vec3(8.5, 2, 7.5))) < 0.1, "It asks beside a wall");
            })
            .thenExecute(() -> {
                t.setBlock(new BlockPos(8, 2, 8), Blocks.AIR);
                t.setBlock(new BlockPos(8, 1, 8), Blocks.WATER);
                dance.acts().stop();
                dance.snapTo(t.absoluteVec(new Vec3(3.5, 2, 7.5)));
                one.snapTo(t.absoluteVec(new Vec3(8.5, 2, 7.5)));
                dance.setTarget(one);
                t.assertFalse(dance.perform(t.getLevel()), "It asks beside the water");
                dance.snapTo(t.absoluteVec(new Vec3(7.4, 2, 7.5)));
                t.assertFalse(dance.seize(t.getLevel(), one) || one.isPassenger(), "It dances beside the water");
            })
            .thenSucceed();
    }

    /** Glass between them. */
    private static void danceNoWay(GameTestHelper t) {
        LastDance dance = guest(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(6, y, z), Blocks.GLASS_PANE);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        Villager one = person(t, new Vec3(9.5, 2, 7.5));
        dance.setTarget(one);
        t.startSequence()
            .thenExecuteFor(120, () -> t.assertFalse(dance.acts().is(LastDance.BOW) || dance.acts().is(LastDance.REACH), "It asks through a wall"))
            .thenSucceed();
    }

    /** Whatever happens to it, whoever it leads is free at once and stands on the ground. */
    private static void letsGo(GameTestHelper t, Consumer<LastDance> end) {
        LastDance dance = guest(t);
        Villager one = person(t, new Vec3(8.5, 2, 7.5));
        dance.setTarget(one);
        float[] left = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.getVehicle() == dance && dance.acts().gone() > 40, "It does not dance"))
            .thenExecute(() -> {
                left[0] = one.getHealth();
                end.accept(dance);
                t.assertTrue(one.getVehicle() == null, "It does not let go");
            })
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(!one.isPassenger() && one.onGround() && one.getHealth() == left[0], "They do not stand on their feet, or are hurt"))
            .thenSucceed();
    }

    /** Pulling against it frees a player after four beats, not getting off. A friend's tap does at once. And nobody takes it home with them when they log out. */
    private static void dancePlayer(GameTestHelper t) {
        LastDance dance = guest(t);
        dance.setNoAi(false);
        ServerPlayer one = t.makeMockServerPlayerInLevel(), friend = t.makeMockServerPlayerInLevel();
        one.snapTo(t.absoluteVec(new Vec3(8.5, 2, 7.5)));
        friend.snapTo(t.absoluteVec(new Vec3(8.5, 2, 11.5)));
        Runnable hold = () -> {
            dance.snapTo(t.absoluteVec(new Vec3(7.5, 2, 7.5)));
            one.snapTo(t.absoluteVec(new Vec3(8.5, 2, 7.5)));
            t.assertTrue(dance.seize(t.getLevel(), one) && one.getVehicle() == dance, "It does not hold them");
        };
        int[] held = {0};
        t.startSequence()
            .thenIdle(5)
            .thenExecute(hold)
            .thenExecute(() -> {
                one.setShiftKeyDown(true);
                one.setLastClientInput(new Input(false, false, false, false, false, true, false));
            })
            .thenExecuteFor(20, () -> t.assertTrue(one.getVehicle() == dance, "One can simply step out"))
            .thenWaitUntil(() -> t.assertTrue(one.getVehicle() == null, "One cannot pull free"))
            .thenExecute(() -> {
                t.assertTrue(dance.acts().is(LastDance.FREED), "It lets go of its own will: " + dance.acts().now());
                one.setShiftKeyDown(false);
                one.setLastClientInput(Input.EMPTY);
                hold.run();
            })
            .thenExecuteFor(60, () -> t.assertTrue(one.getVehicle() == dance && held[0]++ < 1000, "It lets go although nobody pulls"))
            .thenExecute(() -> {
                dance.mobInteract(friend, InteractionHand.MAIN_HAND);
                t.assertTrue(one.getVehicle() == null && dance.acts().is(LastDance.FREED), "A friend cannot cut in");
                hold.run();
                one.setShiftKeyDown(true);
                EventHooks.onEntityTeleportCommand(one, t.getLevel(), one.getX() + 3, one.getY(), one.getZ());
                t.assertTrue(one.getVehicle() == null, "It holds on to somebody who has gone somewhere else");
                one.setShiftKeyDown(false);
                hold.run();
                t.getLevel().getServer().getPlayerList().remove(one);
                t.getLevel().getServer().getPlayerList().remove(friend);
                t.assertTrue(one.getVehicle() == null && dance.isAlive() && !dance.isRemoved(), "They have taken it along");
            })
            .thenSucceed();
    }
}

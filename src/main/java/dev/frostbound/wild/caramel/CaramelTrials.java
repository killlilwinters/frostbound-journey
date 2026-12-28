package dev.frostbound.wild.caramel;

import com.mojang.logging.LogUtils;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.PipeNet;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.WildTests;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/glass_pipe_caramel_gorge.py as well. */
public final class CaramelTrials {
    private CaramelTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_caramel_ferret_two", () -> CaramelTrials::two);
        tests.register("wild_caramel_ferret_alone", () -> CaramelTrials::alone);
        tests.register("wild_caramel_ferret_pulled", () -> CaramelTrials::pulled);
        tests.register("wild_caramel_ferret_apart", () -> CaramelTrials::apart);
        tests.register("wild_caramel_ferret_back", () -> CaramelTrials::back);
        tests.register("wild_caramel_ferret_broken", () -> CaramelTrials::broken);
        tests.register("wild_caramel_ferret_saved", () -> CaramelTrials::saved);
        tests.register("wild_caramel_ferret_hurt", () -> CaramelTrials::hurt);
        tests.register("wild_caramel_ferret_helper_hurt", () -> CaramelTrials::helperHurt);
        tests.register("wild_caramel_ferret_no_ground", () -> CaramelTrials::noGround);
        tests.register("wild_caramel_fitter_burst", () -> CaramelTrials::burst);
        tests.register("wild_caramel_fitter_reach", () -> CaramelTrials::reach);
        tests.register("wild_caramel_fitter_away", () -> CaramelTrials::away);
        tests.register("wild_caramel_fitter_cover", () -> CaramelTrials::cover);
        tests.register("wild_caramel_fitter_valve", () -> CaramelTrials::valve);
        tests.register("wild_caramel_fitter_early", () -> CaramelTrials::early);
        tests.register("wild_caramel_fitter_edge", () -> CaramelTrials::edge);
        tests.register("wild_caramel_fitter_dies", () -> CaramelTrials::dies);
    }

    // ------------------------------------------------------------------------- the pipes
    private static void joint(GameTestHelper t, int x, int y, int z) { t.setBlock(new BlockPos(x, y, z), SweetBlocks.COPPER_PIPE_JOINT.get()); }

    private static void glass(GameTestHelper t, PipeContents what, Direction along, BlockPos from, int many) {
        for (int k = 0; k < many; k++) t.setBlock(from.relative(along, k), SweetBlocks.GLASS_FLUID_PIPE.get().joined(what, along, along.getOpposite()));
    }

    /** From a copper foot in one corner along the ground, up, across, and down again to another one; chocolate in the lower half. Between them there is a wall with a way round it. */
    private static void works(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        joint(t, 4, 2, 2);
        joint(t, 9, 2, 2);
        joint(t, 9, 5, 2);
        joint(t, 9, 5, 9);
        joint(t, 9, 2, 9);
        glass(t, PipeContents.CHOCOLATE, Direction.EAST, new BlockPos(5, 2, 2), 4);
        glass(t, PipeContents.EMPTY, Direction.UP, new BlockPos(9, 3, 2), 2);
        glass(t, PipeContents.EMPTY, Direction.SOUTH, new BlockPos(9, 5, 3), 6);
        glass(t, PipeContents.EMPTY, Direction.UP, new BlockPos(9, 3, 9), 2);
        for (int x = 1; x <= 6; x++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(x, y, 7), Blocks.STONE);
    }

    private static Map<BlockPos, BlockState> picture(GameTestHelper t) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(1, 1, 1, 13, 6, 13)) all.put(p.immutable(), t.getBlockState(p));
        return all;
    }

    private static PipeFerret ferret(GameTestHelper t, int x, int z) { return t.spawn(CaramelLife.PIPE_FERRET.get(), new BlockPos(x, 2, z)); }

    /** While it is in there it is in a pipe, all of the time and never beside it. */
    private static boolean within(GameTestHelper t, PipeFerret one) { return PipeNet.joins(t.getLevel().getBlockState(BlockPos.containing(one.position().add(0, 0.26, 0)))); }

    private static void well(GameTestHelper t, PipeFerret one) {
        t.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth() && one.isPushable() && !one.isNoGravity(), "It has done it no good");
        t.assertTrue(one.way() == null && one.other() == null && one.told().isEmpty(), "Something of it is left over");
        t.assertTrue(t.getLevel().noCollision(one, one.getBoundingBox().deflate(0.02)), "It is in a block");
    }

    /** What the last word was that a player has been told about a block. */
    private static Map<BlockPos, BlockState> told(ServerPlayer one) {
        Map<BlockPos, BlockState> last = new HashMap<>();
        if (one.connection.getConnection().channel() instanceof EmbeddedChannel wire) for (Object word : wire.outboundMessages()) if (word instanceof ClientboundBlockUpdatePacket p) last.put(p.getPos(), p.getBlockState());
        return last;
    }

    // ------------------------------------------------------------------------- the ferret
    /** To a hatch and in, stuck, pulled out by the other one, and the second time all the way through, out somewhere else and licked. No pipe has changed, and whoever was told so has been told better. */
    private static void two(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10), two = ferret(t, 2, 12);
        ServerPlayer watcher = t.makeMockServerPlayerInLevel();
        watcher.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
        Map<BlockPos, BlockState> before = picture(t);
        PipeWays.Way[] way = new PipeWays.Way[1];
        String[] outside = {null};
        boolean[] empty = {false}, waits = {false};
        t.onEachTick(() -> {
            watcher.connection.chunkSender.onChunkBatchReceivedByClient(64);
            waits[0] |= one.acts().is(PipeFerret.WAIT);
            if (one.inPipe() && one.acts().gone() > 1 && !within(t, one)) outside[0] = t.relativeVec(one.position()) + " at " + one.acts().gone();                   // in the very first moment it is still before the hatch
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenExecuteFor(10, () -> t.assertFalse(one.acts().busy(), "It begins on the way"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.SQUEEZE), "It does not get in"))
            .thenExecute(() -> {
                way[0] = one.way();
                t.assertTrue(way[0] != null && one.position().distanceTo(way[0].in().spot()) < 0.05, "It is somewhere else");
            })
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(PipeFerret.PULL), "Nobody comes to help: " + one.acts().now() + ", " + two.errand().busy()))
            .thenExecute(() -> t.assertTrue(one.acts().is(PipeFerret.TUGGED) && one.other() == two && two.other() == one, "They do not know of each other"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.SHAKE) && two.acts().is(PipeFerret.SHAKE), "They do not come loose"))
            .thenExecute(() -> {
                double far = one.position().distanceTo(two.position());
                t.assertTrue(far > 1.9 && far < 2.1 && one.position().distanceTo(way[0].in().spot()) > 0.9, "They have not been thrown back, or one lies on top of the other: " + far);
            })
            .thenWaitUntil(() -> t.assertTrue(one.inPipe(), "It does not try again"))
            .thenWaitUntil(() -> {
                empty[0] |= !one.told().isEmpty();
                t.assertTrue(one.acts().is(PipeFerret.OUT), "It never comes out");
            })
            .thenExecute(() -> {
                PipeWays.Way now = one.way();
                t.assertTrue(now != null && one.position().distanceTo(now.out().spot()) < 0.05 && now.blocks().size() >= 4 && !now.out().before().equals(now.in().before()), "It comes out where it went in");
                t.assertTrue(outside[0] == null, "It was not in the pipe all the time: " + outside[0]);
                t.assertTrue(empty[0] && one.stuff() == 1 && one.coat() == 2, "There is no chocolate on it: " + one.stuff() + ", " + one.coat());
            })
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(PipeFerret.LICK) && one.acts().is(PipeFerret.LICKED), "Nobody licks it at " + t.relativeVec(one.position()) + ", and it has waited: " + waits[0] + ", the other one is at " + t.relativeVec(two.position()) + ": " + one.acts().now() + ", " + two.acts().now() + ", " + two.errand().busy()))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && !two.acts().busy() && !one.errand().busy(), "They never end"))
            .thenIdle(3)
            .thenExecute(() -> {
                Map<BlockPos, BlockState> words = told(watcher);
                t.getLevel().getServer().getPlayerList().remove(watcher);
                Set<BlockPos> wrong = new HashSet<>();
                words.forEach((p, s) -> { if (PipeNet.joins(s) && t.getLevel().getBlockState(p) != s) wrong.add(t.relativePos(p)); });
                t.assertTrue(wrong.isEmpty(), "Somebody still sees empty pipes: " + wrong);
                t.assertTrue(words.values().stream().anyMatch(PipeNet::joins), "Nobody has been told anything");
                t.assertTrue(before.equals(picture(t)), "Something has changed in the world");
                t.assertTrue(one.coat() == 1, "It is not licked clean: " + one.coat());
                well(t, one);
                well(t, two);
            })
            .thenWaitUntil(() -> t.assertTrue(one.coat() == 0, "It never comes off"))
            .thenSucceed();
    }

    /** Nobody comes. It breathes out, and then it gets through all the same. */
    private static void alone(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10);
        boolean[] sigh = {false};
        t.onEachTick(() -> sigh[0] |= one.acts().is(PipeFerret.EXHALE));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.OUT), "It never comes out"))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy(), "It never ends"))
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(sigh[0], "It was not even stuck");
                well(t, one);
            })
            .thenSucceed();
    }

    /** Somebody with hands pulls it out. */
    private static void pulled(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10);
        ServerPlayer friend = t.makeMockServerPlayerInLevel();
        friend.snapTo(t.absoluteVec(new Vec3(12.5, 2, 5.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.STUCK) && one.acts().gone() > 5, "It is not stuck"))
            .thenExecute(() -> {
                one.mobInteract(friend, InteractionHand.MAIN_HAND);
                t.getLevel().getServer().getPlayerList().remove(friend);
                t.assertTrue(one.acts().is(PipeFerret.TUMBLE), "One cannot pull it out");
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.OUT), "It does not try again"))
            .thenSucceed();
    }

    /** Two pieces of pipe that do not touch are no way, and neither are two that stand side by side without an arm between them. */
    private static void apart(GameTestHelper t) {
        works(t);
        t.setBlock(new BlockPos(9, 5, 5), Blocks.AIR);
        t.setBlock(new BlockPos(7, 2, 2), SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.CHOCOLATE, Direction.UP, Direction.DOWN));
        t.setBlock(new BlockPos(6, 2, 2), SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.CHOCOLATE, Direction.EAST, Direction.WEST));
        t.setBlock(new BlockPos(9, 5, 4), SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.EMPTY, Direction.NORTH, Direction.SOUTH));
        for (BlockPos p : List.of(new BlockPos(9, 3, 9), new BlockPos(9, 4, 9), new BlockPos(9, 5, 9))) t.setBlock(p, Blocks.AIR);
        t.getLevel().setBlock(t.absolutePos(new BlockPos(7, 2, 2)), SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.CHOCOLATE, Direction.UP, Direction.DOWN), 2 | 16);
        PipeFerret one = ferret(t, 2, 10);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                PipeWays.Hatch foot = new PipeWays.Hatch(t.absolutePos(new BlockPos(4, 2, 2)), Direction.SOUTH);
                t.assertTrue(foot.opens(t.getLevel()) && PipeWays.ways(t.getLevel(), foot).isEmpty(), "It finds a way where there is none");
                t.assertFalse(one.perform(t.getLevel()), "It sets out all the same");
            })
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(one.acts().busy() || one.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** The pipe is broken before its nose: it comes out where it went in. */
    private static void back(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10);
        PipeWays.Way[] way = new PipeWays.Way[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.inPipe() && one.acts().gone() > 6, "It does not get in"))
            .thenExecute(() -> {
                way[0] = one.way();
                t.getLevel().removeBlock(way[0].blocks().get(way[0].blocks().size() - 3), false);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.OUT), "It stays in there"))
            .thenExecute(() -> t.assertTrue(one.position().distanceTo(way[0].in().spot()) < 0.05, "It is somewhere else: " + t.relativeVec(one.position())))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy(), "It never ends"))
            .thenIdle(2)
            .thenExecute(() -> well(t, one))
            .thenSucceed();
    }

    /** All of the pipes are gone at once, high up. It stands on the ground again, and nowhere else. */
    private static void broken(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.inPipe() && t.relativeVec(one.position()).y > 4, "It does not get up there"))
            .thenExecute(() -> { for (BlockPos p : BlockPos.betweenClosed(1, 2, 1, 13, 6, 13)) if (PipeNet.joins(t.getBlockState(p))) t.setBlock(p, Blocks.AIR); })
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(!one.acts().busy() && PipeWays.firm(t.getLevel(), one.blockPosition()) && t.relativeVec(one.position()).y < 2.1, "It hangs in the air: " + t.relativeVec(one.position()));
                well(t, one);
            })
            .thenSucceed();
    }

    /** Whoever leaves the world while it is in there finds it before the hatch. */
    private static void saved(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.inPipe() && one.acts().gone() > 8, "It does not get in"))
            .thenExecute(() -> {
                Vec3 spot = one.way().in().spot();
                PipeFerret again;
                try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(LogUtils.getLogger())) {
                    TagValueOutput saved = TagValueOutput.createWithContext(problems, t.getLevel().registryAccess());
                    one.saveWithoutId(saved);
                    again = new PipeFerret(CaramelLife.PIPE_FERRET.get(), t.getLevel());
                    again.load(TagValueInput.create(problems, t.getLevel().registryAccess(), saved.buildResult()));
                }
                t.assertTrue(again.position().distanceTo(spot) < 0.01 && !again.acts().busy() && !again.isNoGravity(), "It is saved in the pipe: " + t.relativeVec(again.position()));
                one.discard();
                t.assertTrue(one.told().isEmpty(), "Nobody has been told that it is gone");
            })
            .thenSucceed();
    }

    /** One is hurt while the other one pulls at it: both let go, and stand on the ground. */
    private static void hurt(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10), two = ferret(t, 2, 12);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(PipeFerret.PULL) && two.acts().gone() > 10, "Nobody comes to help"))
            .thenExecute(() -> one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(!one.acts().busy() && !two.acts().busy(), "They go on: " + one.acts().now() + ", " + two.acts().now());
                well(t, two);
                t.assertTrue(one.way() == null && one.other() == null, "It still thinks of the pipe");
            })
            .thenSucceed();
    }

    /** The other way round: the one that pulls is hurt. The one in the hatch does not fly out by itself. */
    private static void helperHurt(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10), two = ferret(t, 2, 12);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(PipeFerret.PULL) && two.acts().gone() > 10, "Nobody comes to help"))
            .thenExecute(() -> two.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(!one.acts().busy() && !two.acts().busy(), "They go on: " + one.acts().now() + ", " + two.acts().now());
                well(t, one);
                t.assertTrue(two.way() == null && two.other() == null && two.isPushable(), "It still thinks of the other one");
            })
            .thenSucceed();
    }

    /** It has come out and waits to be licked, and somebody digs away what it stands on. It falls like everybody else, and the other one lets it be. */
    private static void noGround(GameTestHelper t) {
        works(t);
        PipeFerret one = ferret(t, 2, 10), two = ferret(t, 2, 12);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no hatch"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(PipeFerret.WAIT) || one.acts().is(PipeFerret.LICKED), "It never waits for anybody"))
            .thenExecute(() -> t.getLevel().removeBlock(one.way().out().before().below(), false))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(!one.acts().busy() && !two.acts().busy() && !two.errand().busy(), "They go on: " + one.acts().now() + ", " + two.acts().now());
                t.assertTrue(t.relativeVec(one.position()).y < 1.9, "It hangs in the air: " + t.relativeVec(one.position()));
                well(t, one);
                well(t, two);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the fitter
    private static LivingEntity guest(GameTestHelper t, double x, double y, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(0, 2, 0));
        guest.setNoAi(false);
        guest.setPos(t.absoluteVec(new Vec3(x, y, z)));
        return guest;
    }

    private static TheFitter fitter(GameTestHelper t, int x, int y, int z) { return t.spawn(CaramelLife.THE_FITTER.get(), new BlockPos(x, y, z)); }

    private static void begin(GameTestHelper t, TheFitter it, LivingEntity guest) {
        it.setTarget(guest);
        it.acts().stop();
        t.assertTrue(it.perform(t.getLevel()) && it.acts().is(TheFitter.STRAIN), "It does not begin");
    }

    /** Two seconds of warning; then everybody within five steps is hit once and thrown back, and there is nothing left in it. */
    private static void burst(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 4, 2, 7);
        LivingEntity guest = guest(t, 7, 2, 7.5);
        double[] x = new double[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenIdle(36)
            .thenExecute(() -> {
                t.assertTrue(guest.getHealth() == guest.getMaxHealth() && it.acts().is(TheFitter.STRAIN) && it.pressure() == TheFitter.ALL, "It comes without a warning");
                x[0] = guest.getX();
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.DRAINED), "It never bursts"))
            .thenExecute(() -> {
                float lost = guest.getMaxHealth() - guest.getHealth();
                t.assertTrue(lost > 4 && lost <= 7.1F && it.pressure() == 0, "It has taken " + lost + ", and there is " + it.pressure() + " left");
                t.assertTrue(guest.getX() - x[0] > 1, "The guest has not been thrown back: " + (guest.getX() - x[0]));
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().still(), "It never fills up again"))
            .thenSucceed();
    }

    /** The wrench is as long as it looks: it hits the one before it, and whoever has stepped back sees it go past. */
    private static void reach(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 7, 2, 7);
        LivingEntity near = guest(t, 12, 2, 12), far = guest(t, 12, 2, 2);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && near.onGround() && far.onGround(), "They hang in the air"))
            .thenExecute(() -> it.acts().start(TheFitter.SWING))
            .thenIdle(9)
            .thenExecute(() -> {
                Vec3 ahead = Vec3.directionFromRotation(0, it.yBodyRot);
                near.setPos(it.position().add(ahead.scale(1.9)));
                far.setPos(it.position().add(ahead.scale(3.4)));
                for (LivingEntity one : List.of(near, far)) ((Mob) one).setTarget(it);                                 // the wrench is only for those who are after it
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().is(TheFitter.SWING), "It never ends"))
            .thenExecute(() -> t.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() == far.getMaxHealth(), "It has hit the wrong one: " + near.getHealth() + ", " + far.getHealth()))
            .thenSucceed();
    }

    /** Whoever walks away has come to no harm. */
    private static void away(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 3, 2, 7);
        LivingEntity guest = guest(t, 6, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenIdle(30)
            .thenExecute(() -> guest.setPos(it.position().add(6.4, 0, 0)))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.DRAINED), "It never bursts"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It gets the guest all the same"))
            .thenSucceed();
    }

    /** Nor whoever has something solid before them. */
    private static void cover(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 6; z <= 9; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        TheFitter it = fitter(t, 5, 2, 7);
        LivingEntity guest = guest(t, 8.6, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.DRAINED), "It never bursts"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It goes through stone"))
            .thenSucceed();
    }

    /** A friend at the wheel: it goes off forward, lies on its face, and there is no burst. */
    private static void valve(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 4, 2, 7);
        LivingEntity guest = guest(t, 7.5, 2, 9.5);
        IronGolem friend = t.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 12));
        Vec3[] was = new Vec3[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenIdle(20)
            .thenExecute(() -> {
                was[0] = it.position();
                friend.setPos(it.position().add(Vec3.directionFromRotation(0, it.yBodyRot).scale(-1.8)));
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 1);
                t.assertTrue(it.acts().is(TheFitter.JET) && it.getHealth() < it.getMaxHealth() - 6, "The valve does not open: " + it.acts().now() + ", " + it.getHealth());
            })
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(it.acts().is(TheFitter.JET) && it.pressure() > 20 && it.pressure() < 80, "The needle does not go down with the steam: " + it.pressure()))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.TIPPED), "It does not fall"))
            .thenExecute(() -> {
                double far = it.position().subtract(was[0]).horizontalDistance();
                t.assertTrue(far > 1.2 && far < 7 && it.pressure() == 0, "It has gone " + far);
            })
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(it.acts().is(TheFitter.TIPPED) && guest.getHealth() == guest.getMaxHealth(), "It bursts all the same"))
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It never gets up"))
            .thenSucceed();
    }

    /** Too early the wheel only hisses. From the front every blow makes it worse. */
    private static void early(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 7, 2, 7);
        it.setNoAi(true);
        IronGolem friend = t.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 12));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                Vec3 ahead = Vec3.directionFromRotation(0, it.yBodyRot);
                it.setPressure(30);
                friend.setPos(it.position().add(ahead.scale(1.8)));
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 1);
                t.assertTrue(it.pressure() > 35, "A blow from the front makes no difference: " + it.pressure());
                friend.setPos(it.position().add(ahead.scale(-1.8)));
            })
            .thenIdle(22)
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 1);
                t.assertTrue(it.pressure() < 20 && !it.acts().is(TheFitter.JET), "It goes off much too early: " + it.pressure());
            })
            .thenSucceed();
    }

    /** On a ledge nobody is thrown over the edge, and it does not go over it either. */
    private static void edge(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) for (int y = 7; y <= 8; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);          // away with the lid
        for (int x = 2; x <= 8; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        TheFitter it = fitter(t, 4, 6, 7);
        LivingEntity guest = guest(t, 7.6, 6, 7.5);
        IronGolem friend = t.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 12));
        double floor = t.absolutePos(new BlockPos(0, 6, 0)).getY() - 0.05;
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.DRAINED), "It never bursts"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(guest.getHealth() < guest.getMaxHealth() && guest.getY() >= floor && guest.onGround(), "Somebody is thrown into the gorge: " + t.relativeVec(guest.position())))
            .thenWaitUntil(() -> t.assertFalse(it.acts().still(), "It never fills up again"))
            .thenExecute(() -> {
                begin(t, it, guest);
                friend.setPos(it.position().add(Vec3.directionFromRotation(0, it.yBodyRot).scale(-1.8)));
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 1);
                t.assertTrue(it.acts().is(TheFitter.JET), "The valve does not open");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheFitter.TIPPED) && it.acts().gone() > 10, "It does not fall"))
            .thenExecute(() -> t.assertTrue(it.getY() >= floor && it.onGround(), "It goes over the edge: " + t.relativeVec(it.position())))
            .thenSucceed();
    }

    /** If it dies before, that was that. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheFitter it = fitter(t, 4, 2, 7);
        LivingEntity guest = guest(t, 6.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenIdle(35)
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1000))
            .thenIdle(25)
            .thenExecute(() -> t.assertTrue(!it.isAlive() && guest.getHealth() == guest.getMaxHealth(), "It bursts all the same"))
            .thenSucceed();
    }
}

package dev.frostbound.prank;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.core.FrostboundCommands;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.mob.SnowballGoblin.Act;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.survival.Exposure;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** Goblins with snowballs, in the box of barriers over a floor of snow (structure {@code test/arena}, 15x8x15). */
final class PrankTests {
    private static final float NORTH = 180, WEST = 90;

    private PrankTests() {}

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("goblin_hits_the_head", () -> PrankTests::hits);
        tests.register("goblin_spares_the_last_heart", () -> PrankTests::spares);
        tests.register("goblin_walks_around", () -> PrankTests::walksAround);
        tests.register("goblin_hides", () -> PrankTests::hides);
        tests.register("goblin_gives_up", () -> PrankTests::givesUp);
        tests.register("goblin_runs_away", () -> PrankTests::runsAway);
        tests.register("goblin_pays", () -> PrankTests::pays);
        tests.register("goblin_misses", () -> PrankTests::misses);
        tests.register("goblin_holds_its_peace", () -> PrankTests::holdsItsPeace);
        tests.register("goblin_comes_by_itself", () -> PrankTests::comesByItself);
        tests.register("goblin_comes_from_afar", () -> PrankTests::comesFromAfar);
        tests.register(bus);
    }

    /** One stage: somebody who looks the other way, a goblin, and what has been seen of it so far. */
    private static final class Stage {
        final GameTestHelper t;
        final ServerPlayer player;
        final SnowballGoblin goblin;
        final Set<Act> seen = EnumSet.noneOf(Act.class);
        /** Where it stood when it let go, how far it has been to the south before that, and how many snowballs there were. */
        Vec3 threwFrom;
        double southmost;
        int thrown;
        private int lastBall = -1;

        Stage(GameTestHelper t, Vec3 player, float yaw, BlockPos goblin) {
            // the helper would make it one that belongs somewhere
            this(t, player, yaw, ModEntities.SNOWBALL_GOBLIN.get().spawn(t.getLevel(), t.absolutePos(goblin), EntitySpawnReason.EVENT));
        }

        /** Without a goblin somebody has to call for one. */
        Stage(GameTestHelper t, Vec3 player, float yaw, @Nullable SnowballGoblin goblin) {
            this.t = t;
            this.player = CitadelTests.fighter(t, t.absoluteVec(player));
            this.player.setGameMode(GameType.SURVIVAL);
            this.player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            this.player.removeAllEffects();
            this.player.getFoodData().setFoodLevel(10);                                                               // nothing heals but the test
            this.player.setYRot(yaw);
            this.player.setYHeadRot(yaw);
            if (goblin == null) {
                t.assertTrue(Pranks.now(this.player).equals(FrostboundCommands.text("prank.start")), "Nobody comes");
                goblin = t.getLevel().getEntitiesOfClass(SnowballGoblin.class, this.player.getBoundingBox().inflate(32), one -> one.pranking() && !one.shouldBeSaved()).getFirst();
            }
            this.goblin = goblin;
            t.onEachTick(this::watch);
        }

        private void watch() {
            player.setOnGround(true);
            if (goblin.isRemoved()) return;
            seen.add(goblin.act());
            for (PackedSnowball ball : t.getLevel().getEntitiesOfClass(PackedSnowball.class, box())) {
                if (ball.getId() == lastBall) continue;
                lastBall = ball.getId();
                thrown++;
                threwFrom = goblin.position();
            }
            if (threwFrom == null) southmost = Math.max(southmost, t.relativeVec(goblin.position()).z);
        }

        AABB box() { return new AABB(t.absolutePos(new BlockPos(0, 0, 0))).expandTowards(15, 8, 15); }

        boolean splat() { return player.getData(Pranks.SPLAT).stage(t.getLevel().getGameTime()) < Splat.STAGES; }

        Stage begin() {
            // The first tick is too early: it has not touched the ground yet, and nobody has told the player where they are.
            t.runAfterDelay(5, () -> t.assertTrue(goblin.prank(player, false, true), "The goblin has no time"));
            return this;
        }

        void done() {
            goblin.discard();
            CitadelTests.leave(player);
            t.succeed();
        }
    }

    private static void wall(GameTestHelper t, int x, int z0, int z1) {
        for (int z = z0; z <= z1; z++) for (int y = 1; y <= 6; y++) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
    }

    /** Half a heart, not less and not more, snow on the head, and somebody who finds that funny. */
    private static void hits(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 3)).begin();
        float whole = s.player.getHealth();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.splat(), "No snow on the head yet; it is at " + s.goblin.act() + ", " + s.thrown + " thrown"))
            .thenExecute(() -> {
                t.assertTrue(s.player.getHealth() == whole - 1.0F, "It cost " + (whole - s.player.getHealth()) + " health");
                t.assertTrue(s.seen.containsAll(EnumSet.of(Act.SNEAK, Act.PEEK, Act.SCOOP, Act.THROW)), "It skipped a part: " + s.seen);
                t.assertTrue(Advances.has(s.player, "snowball_to_the_head"), "No advancement");
            })
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.LAUGH, "It does not laugh"))
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(s.player.getHealth() == whole - 1.0F && s.thrown == 1, "It threw " + s.thrown + " and it cost " + (whole - s.player.getHealth()));
                s.done();
            });
    }

    private static void spares(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 11)).begin();
        s.player.setHealth(1.0F);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.splat(), "No snow on the head yet"))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(s.player.isAlive() && s.player.getHealth() == 1.0F, "A joke has killed somebody, or nearly: " + s.player.getHealth());
                s.done();
            });
    }

    /** A wall from north to south, open only at its southern end: it has to go there first, and must not throw a thing before. */
    private static void walksAround(GameTestHelper t) {
        wall(t, 7, 1, 11);
        Stage s = new Stage(t, new Vec3(3.5, 1, 2.5), NORTH, new BlockPos(11, 1, 3)).begin();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.splat(), "No snow on the head yet; it is at " + s.goblin.act() + " " + t.relativeVec(s.goblin.position())))
            .thenExecute(() -> {
                t.assertTrue(s.southmost > 11.5 && t.relativeVec(s.threwFrom).x < 8, "It threw from " + t.relativeVec(s.threwFrom) + ", having come as far as " + s.southmost);
                t.assertTrue(s.thrown == 1, "It threw at the wall first: " + s.thrown);
                s.done();
            });
    }

    /** With a wall and a drift about, it does not stand in the open: it peeks where nobody would see it, and steps out to throw. */
    private static void hides(GameTestHelper t) {
        for (int z = 5; z <= 8; z++) for (int y = 1; y <= 3; y++) t.setBlock(new BlockPos(9, y, z), Blocks.SNOW_BLOCK);
        for (int x = 6; x <= 8; x++) for (int y = 1; y <= 2; y++) t.setBlock(new BlockPos(x, y, 12), Blocks.SNOW_BLOCK);
        Stage s = new Stage(t, new Vec3(2.5, 1, 6.5), WEST, new BlockPos(12, 1, 3)).begin();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.PEEK, "It does not peek yet"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(s.goblin.act() == Act.PEEK && PrankSpots.hidden(t.getLevel(), s.player, Vec3.atBottomCenterOf(s.goblin.blockPosition())), "It peeks in plain sight, at " + t.relativeVec(s.goblin.position())))
            .thenWaitUntil(() -> t.assertTrue(s.splat(), "No snow on the head yet; it is at " + s.goblin.act()))
            .thenExecute(() -> {
                t.assertTrue(!PrankSpots.hidden(t.getLevel(), s.player, s.threwFrom) && s.thrown == 1, "It threw " + s.thrown + ", from " + t.relativeVec(s.threwFrom));
                s.done();
            });
    }

    /** Walled in: it thinks about it for a while and lets it be. */
    private static void givesUp(GameTestHelper t) {
        for (int x = 9; x <= 13; x++) for (int z = 9; z <= 13; z++) for (int y = 1; y <= 4; y++)
            if (y == 4 || x == 9 || z == 9) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
        Stage s = new Stage(t, new Vec3(3.5, 1, 3.5), WEST, new BlockPos(11, 1, 11)).begin();
        float whole = s.player.getHealth();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.seen.contains(Act.SNEAK), "It has not begun"))
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.NONE, "It still tries"))
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(s.thrown == 0 && !s.seen.contains(Act.SCOOP) && s.player.getHealth() == whole, "It did something: " + s.seen);
                t.assertTrue(s.goblin.isAlive() && s.goblin.getTarget() == null, "It bears a grudge");
                s.done();
            });
    }

    private static void runsAway(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 7)).begin();
        double[] near = {Double.MAX_VALUE}, ran = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.RUN, "It does not run"))
            .thenExecuteFor(40, () -> {
                near[0] = Math.min(near[0], s.goblin.distanceTo(s.player));
                ran[0] = Math.max(ran[0], s.goblin.position().distanceTo(s.threwFrom));                                  // in a corner of the box it can only dart to and fro
            })
            .thenExecute(() -> {
                t.assertTrue(near[0] > 3.5, "It ran into the arms of whoever it had hit: " + near[0]);
                t.assertTrue(ran[0] > 2 && s.goblin.distanceTo(s.player) > 7, "It ran " + ran[0] + " and is " + s.goblin.distanceTo(s.player) + " away");
            })
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.NONE, "It runs for ever"))
            .thenIdle(60)
            .thenExecute(() -> {
                t.assertTrue(s.goblin.isAlive() && s.goblin.getTarget() == null && s.thrown == 1, "First a joke, then a fight");
                s.done();
            });
    }

    /** Whoever gets hold of it is paid, once. */
    private static void pays(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 5)).begin();
        int[] first = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.LAUGH, "It does not laugh"))
            .thenExecute(() -> {
                s.goblin.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(s.player), 1.0F);
                first[0] = snowballs(s);
                t.assertTrue(first[0] >= 2 && first[0] <= 5, "It paid with " + first[0] + " snowballs");
                t.assertTrue(s.goblin.act() == Act.STARTLED && Advances.has(s.player, "caught_prankster"), "It is not impressed: " + s.goblin.act());
            })
            .thenIdle(25)
            .thenExecute(() -> {
                t.assertTrue(s.goblin.act() == Act.RUN, "It does not run");
                s.goblin.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(s.player), 1.0F);
                t.assertTrue(snowballs(s) == first[0], "It pays twice");
                s.done();
            });
    }

    private static int snowballs(Stage s) {
        return s.t.getLevel().getEntitiesOfClass(ItemEntity.class, s.box(), i -> i.getItem().is(Items.SNOWBALL)).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    /** They step aside while it is in the air. */
    private static void misses(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 7)).begin();
        float whole = s.player.getHealth();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.thrown > 0, "Nothing is thrown"))
            .thenExecute(() -> {
                Vec3 way = s.player.position().subtract(s.goblin.position()).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(3);
                s.player.setPos(s.player.position().add(way));
            })
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.STARTLED, "It has not noticed yet: " + s.goblin.act()))
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.RUN, "It stands there"))
            .thenExecute(() -> {
                t.assertTrue(!s.splat() && s.player.getHealth() == whole && !s.seen.contains(Act.LAUGH), "It hit after all");
                s.done();
            });
    }

    /** After a prank neither this goblin nor this player is at it again for a long time, and a friend who stood by is not next. */
    private static void holdsItsPeace(GameTestHelper t) {
        Stage s = new Stage(t, new Vec3(3.5, 1, 7.5), WEST, new BlockPos(11, 1, 9)).begin();
        ServerPlayer friend = CitadelTests.fighter(t, t.absoluteVec(new Vec3(1.5, 1, 1.5)));
        friend.setData(Pranks.CLOCK, 40);
        t.assertTrue(s.goblin.idle(false), "It is busy already");
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.splat(), "No snow on the head yet"))
            .thenWaitUntil(() -> t.assertTrue(s.goblin.act() == Act.NONE, "It is not over yet"))
            .thenExecute(() -> {
                int clock = s.player.getData(Pranks.CLOCK);
                t.assertTrue(clock >= 12 * 1200 - 400 && clock <= 32 * 1200, "The next one comes in " + clock / 1200.0 + " minutes");
                t.assertTrue(friend.getData(Pranks.CLOCK) >= 5 * 1200 - 400, "The friend is next: " + friend.getData(Pranks.CLOCK));
                t.assertTrue(!s.goblin.idle(false), "It would do it again at once");
                Pranks.leaveAlone(s.player, 100);
                t.assertTrue(s.player.getData(Pranks.CLOCK) == clock, "A shorter wait has replaced a longer one");
                CitadelTests.leave(friend);
                s.done();
            });
    }

    /** Nobody asks for it: somebody walks in goblin country, the time has come, and there is a goblin behind the wall. */
    private static void comesByItself(GameTestHelper t) {
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) t.setBlock(new BlockPos(x, 7, z), Blocks.AIR);
        wall(t, 7, 1, 11);
        BlockPos from = t.absolutePos(new BlockPos(-4, -2, -4)), to = t.absolutePos(new BlockPos(18, 10, 18));
        FillBiomeCommand.fill(t.getLevel(), from, to, t.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, Frostbound.id("sleigh_bell_woods"))));
        Stage s = new Stage(t, new Vec3(3.5, 1, 2.5), NORTH, new BlockPos(11, 1, 3));
        s.player.setData(Pranks.CLOCK, 20);
        t.onEachTick(() -> { if (!s.player.isRemoved()) s.player.doTick(); });                                         // nobody is connected, so nobody else does it
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(s.goblin.pranking(), "Nothing happens; " + s.player.getData(Pranks.CLOCK) + " ticks to go, goblin country " + Pranks.country(t.getLevel(), s.player.blockPosition()) + ", outdoors " + Exposure.of(t.getLevel(), s.player) + ", it is after " + s.goblin.getTarget()))
            .thenExecute(() -> t.assertTrue(s.player.getData(Pranks.CLOCK) > 1200, "The clock does not wait: " + s.player.getData(Pranks.CLOCK)))
            .thenWaitUntil(() -> t.assertTrue(s.thrown > 0, "It throws nothing; it is at " + s.goblin.act()))
            .thenExecute(s::done);
    }

    /** Nobody is about in an open field, so one comes from behind, makes its joke, and is not there any more afterwards. */
    private static void comesFromAfar(GameTestHelper t) {
        awake(t, true);
        for (int x = -20; x <= 34; x++) for (int z = -20; z <= 34; z++) for (int y = 0; y <= 7; y++)
            t.getLevel().setBlock(t.absolutePos(new BlockPos(x, y, z)), (y == 0 ? Blocks.SNOW_BLOCK : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        Stage[] stage = {null};
        t.startSequence()
            .thenIdle(20)
            .thenExecute(() -> {
                Stage s = stage[0] = new Stage(t, new Vec3(7.5, 1, 7.5), WEST, (SnowballGoblin) null);
                t.assertTrue(s.goblin.distanceTo(s.player) > 14 && PrankSpots.facing(s.player, s.goblin.position()) < 0, "It drops out of the sky before their eyes, at " + t.relativeVec(s.goblin.position()));
                t.assertTrue(s.goblin.pranking() && !s.goblin.shouldBeSaved(), "It has come to stay");
            })
            .thenWaitUntil(() -> t.assertTrue(stage[0].splat(), "No snow on the head yet; it is at " + stage[0].goblin.act() + " " + t.relativeVec(stage[0].goblin.position())))
            .thenWaitUntil(() -> t.assertTrue(stage[0].goblin.isRemoved(), "It is still there"))
            .thenExecute(() -> {
                awake(t, false);
                t.assertTrue(stage[0].seen.contains(Act.LAUGH) && stage[0].seen.contains(Act.RUN), "It went without a laugh: " + stage[0].seen);
                stage[0].done();
            });
    }

    /** The chunks of the open field: a player who is not connected keeps none of them awake. */
    private static void awake(GameTestHelper t, boolean on) {
        BlockPos from = t.absolutePos(new BlockPos(-32, 0, -32)), to = t.absolutePos(new BlockPos(46, 0, 46));
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) t.getLevel().setChunkForced(x, z, on);
    }
}

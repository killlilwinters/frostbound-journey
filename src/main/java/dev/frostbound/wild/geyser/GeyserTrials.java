package dev.frostbound.wild.geyser;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/peppermint_geyser_springs.py as well. */
public final class GeyserTrials {
    private GeyserTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_geyser_ride", () -> GeyserTrials::ride);
        tests.register("wild_geyser_ride_snow", () -> GeyserTrials::rideSnow);
        tests.register("wild_geyser_no_vent", () -> GeyserTrials::noVent);
        tests.register("wild_geyser_no_way", () -> GeyserTrials::noWay);
        tests.register("wild_geyser_hurt_lets_go", () -> GeyserTrials::hurtLetsGo);
        tests.register("wild_geyser_clock", () -> GeyserTrials::clock);
        tests.register("wild_geyser_cast_hits", () -> GeyserTrials::castHits);
        tests.register("wild_geyser_cast_flies", () -> GeyserTrials::castFlies);
        tests.register("wild_geyser_cast_misses", () -> GeyserTrials::castMisses);
        tests.register("wild_geyser_cast_behind", () -> GeyserTrials::castBehind);
        tests.register("wild_geyser_burst", () -> GeyserTrials::burst);
        tests.register("wild_geyser_burst_near", () -> GeyserTrials::burstNear);
        tests.register("wild_geyser_wash", () -> GeyserTrials::wash);
        tests.register("wild_geyser_warm", () -> GeyserTrials::warm);
        tests.register("wild_geyser_friend", () -> GeyserTrials::friend);
        tests.register("wild_geyser_falls_off", () -> GeyserTrials::fallsOff);
        tests.register("wild_geyser_several", () -> GeyserTrials::several);
        tests.register("wild_geyser_ends", () -> GeyserTrials::ends);
        tests.register("wild_geyser_vent_gone", () -> GeyserTrials::ventGone);
    }

    // ------------------------------------------------------------------------- the otter
    private static final BlockPos VENT = new BlockPos(4, 2, 7);

    /** Under the open sky, a vent on a step. */
    private static void vent(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) for (int y = 7; y <= 8; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);        // the lid of the arena, and the one that the game puts on top of it
        for (int x = 3; x <= 5; x++) for (int z = 6; z <= 8; z++) t.setBlock(new BlockPos(x, 2, z), SweetBlocks.PEPPERMINT_STONE.get());
        t.setBlock(VENT, SweetBlocks.GEYSER_VENT_BLOCK.get());
    }

    private static void pool(GameTestHelper t) {
        for (int x = 9; x <= 12; x++) for (int z = 5; z <= 8; z++) {
            t.setBlock(new BlockPos(x, 0, z), SweetBlocks.PEPPERMINT_STONE.get());
            t.setBlock(new BlockPos(x, 1, z), SweetBlocks.PEPPERMINT_SPRING_WATER.get());
        }
    }

    private static GeyserOtter otter(GameTestHelper t, int x, int z) { return t.spawn(GeyserLife.GEYSER_OTTER.get(), new BlockPos(x, 2, z)); }

    private static void well(GameTestHelper t, GeyserOtter one) {
        t.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth() && one.getAirSupply() == one.getMaxAirSupply() && !one.isNoGravity() && one.isPushable(), "It has done it no good: " + one.getHealth());
    }

    /** Round a wall to the vent, up with the real eruption, down into the pool, ashore, and once more. */
    private static void ride(GameTestHelper t) {
        vent(t);
        pool(t);
        for (int z = 3; z <= 13; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        GeyserOtter one = otter(t, 12, 11);
        double[] top = new double[1];
        boolean[] turned = new boolean[1];
        BlockPos vent = t.absolutePos(VENT);
        t.onEachTick(() -> {
            top[0] = Math.max(top[0], one.getY() - vent.getY() - 1);
            turned[0] |= one.acts().is(GeyserOtter.TURN);
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no vent"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.WAIT) || one.acts().is(GeyserOtter.RISE), "It does not get there: " + t.relativeVec(one.position()) + " " + one.acts().now() + (one.vent() == null ? ", it has given up" : "")))
            .thenExecute(() -> t.assertTrue(one.position().subtract(Vec3.atBottomCenterOf(vent.above())).horizontalDistance() < (one.acts().is(GeyserOtter.WAIT) ? 0.3 : 1.2), "It waits beside it"))      // or it goes up at once: the geyser does not wait
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.RISE), "It does not go up"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.FLOAT), "It does not come down: " + one.acts().now()))
            .thenExecute(() -> t.assertTrue(top[0] > 16 && top[0] < 30, "It has been " + top[0] + " blocks high"))
            .thenExecute(() -> t.assertTrue(turned[0], "It is on its back all of a sudden"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.BOB), "It does not come down in the pool: " + t.relativeVec(one.position()) + one.acts().now()))
            .thenExecute(() -> {
                double under = t.absolutePos(new BlockPos(0, 1, 0)).getY() + 0.89 - one.getY();
                t.assertTrue(under > 0.1 && under < 0.45, "It does not lie on the water: " + under);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.SHAKE) && !one.isInLiquid(), "It does not get out of the pool: " + t.relativeVec(one.position())))
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() && vent.equals(one.vent()), "Once is enough for it"))
            .thenExecute(() -> well(t, one))
            .thenSucceed();
    }

    /** No pool: then into the snow. */
    private static void rideSnow(GameTestHelper t) {
        vent(t);
        GeyserOtter one = otter(t, 8, 8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no vent"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.FLOAT), "It does not go up"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.LAND), "It does not come down"))
            .thenExecute(() -> {
                t.assertTrue(one.onGround() && one.position().distanceTo(Vec3.atBottomCenterOf(t.absolutePos(VENT).above())) > 1.5, "It comes down on the vent");
                well(t, one);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.SHAKE), "It stays there"))
            .thenSucceed();
    }

    private static void noVent(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(7, 1, 7), SweetBlocks.GEYSER_VENT_BLOCK.get());                                 // under a roof: the arena has one
        GeyserOtter one = otter(t, 4, 4);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(!one.perform(t.getLevel()) && one.vent() == null && !one.errand().busy(), "It wants to go up into a ceiling"))
            .thenSucceed();
    }

    private static void noWay(GameTestHelper t) {
        vent(t);
        for (int x = 2; x <= 6; x++) for (int z = 5; z <= 9; z++) if (x == 2 || x == 6 || z == 5 || z == 9) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        GeyserOtter one = otter(t, 10, 7);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(!one.perform(t.getLevel()) && one.vent() == null && !one.errand().busy(), "It thinks it can get through glass"))
            .thenSucceed();
    }

    /** Somebody shoots it down. It falls, and that does not hurt it. */
    private static void hurtLetsGo(GameTestHelper t) {
        vent(t);
        GeyserOtter one = otter(t, 8, 8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no vent"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.SURF), "It does not go up"))
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                one.removeAllEffects();
                t.assertTrue(one.vent() == null && !one.acts().busy(), "It stays up there");
            })
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It does not come down"))
            .thenExecute(() -> t.assertTrue(one.isAlive() && one.getHealth() >= one.getMaxHealth() - 1.01, "The fall has hurt it: " + one.getHealth()))
            .thenSucceed();
    }

    /** Somebody digs out the vent while it rides on the jet: there is nothing left to ride on. It comes down unhurt. */
    private static void ventGone(GameTestHelper t) {
        vent(t);
        GeyserOtter one = otter(t, 8, 8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no vent"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(GeyserOtter.TURN) && Vents.phase(t.getLevel(), t.absolutePos(VENT)) < Vents.RUMBLE + Vents.BLAST - 20, "It does not go up while there is enough of the jet left"))
            .thenExecute(() -> t.setBlock(VENT, SweetBlocks.PEPPERMINT_STONE.get()))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(one.vent() == null && !one.acts().busy(), "It rides on nothing: " + one.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It does not come down"))
            .thenExecute(() -> well(t, one))
            .thenSucceed();
    }

    /** Its clock and that of the vent are the same. */
    private static void clock(GameTestHelper t) {
        vent(t);
        BlockPos vent = t.absolutePos(VENT);
        Mob[] one = {null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(Vents.phase(t.getLevel(), vent) < Vents.RUMBLE - 10 || Vents.phase(t.getLevel(), vent) > Vents.RUMBLE + Vents.BLAST + 5, "It is just going off"))
            .thenExecute(() -> {
                one[0] = t.spawnWithNoFreeWill(EntityTypes.COW, VENT.above());
                one[0].setNoAi(false);
            })
            .thenWaitUntil(() -> t.assertTrue(one[0].getDeltaMovement().y > 1, "It does not go off"))
            .thenExecute(() -> {
                int phase = Vents.phase(t.getLevel(), vent);
                t.assertTrue(phase >= Vents.RUMBLE && phase <= Vents.RUMBLE + 2, "By its own clock it is " + phase);
                one[0].discard();
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the crust
    /** Somebody who can be hurt, and whom somebody has to remind to live: nobody is connected. */
    private static ServerPlayer hero(GameTestHelper t, double x, double z) {
        ServerPlayer hero = CitadelTests.fighter(t, t.absoluteVec(new Vec3(x, 2, z)));
        hero.removeAllEffects();
        hero.connection.markClientLoaded();
        hero.getFoodData().setFoodLevel(10);                                                                    // and does not heal meanwhile
        t.onEachTick(() -> { if (!hero.isRemoved()) hero.doTick(); });
        return hero;
    }

    private static void leave(ServerPlayer... all) { for (ServerPlayer one : all) CitadelTests.leave(one); }

    private static double pace(LivingEntity one) { return one.getAttributeValue(Attributes.MOVEMENT_SPEED); }

    private static Encruster encruster(GameTestHelper t, int x, int z) { return t.spawn(GeyserLife.ENCRUSTER.get(), new BlockPos(x, 2, z)); }

    private static void cast(GameTestHelper t, Encruster it, LivingEntity at) {
        it.setTarget(at);
        t.assertTrue(it.acts().is(Encruster.WIND) || it.perform(t.getLevel()), "It does not whirl");
    }

    /** Two steps for whoever stands in front of it, and for whoever stands beside them. */
    private static void castHits(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Encruster it = encruster(t, 4, 7);
        ServerPlayer one = hero(t, 9.5, 7.5), two = hero(t, 9.5, 8.7);
        double pace = pace(one);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> cast(t, it, one))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(it.acts().is(Encruster.WIND) && Crust.of(one).stage() == 0, "It comes without a warning"))
            .thenWaitUntil(() -> t.assertTrue(Crust.of(one).stage() > 0, "It misses"))
            .thenExecute(() -> {
                float lost = one.getMaxHealth() - one.getHealth();
                t.assertTrue(Crust.of(one).stage() == 2 && Crust.of(two).stage() == 2 && lost > 0 && lost < 3, "Steps " + Crust.of(one).stage() + " and " + Crust.of(two).stage() + ", lost " + lost);
                t.assertTrue(pace(one) < pace * 0.9 && one.getAttributeValue(Attributes.JUMP_STRENGTH) < 0.42, "It weighs nothing");
                leave(one, two);
            })
            .thenSucceed();
    }

    /** They fly: whoever stands close by has them before whoever stands farther away, and each of them once. */
    private static void castFlies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Encruster it = encruster(t, 4, 7);
        ServerPlayer near = hero(t, 6.8, 7.5), far = hero(t, 10.5, 7.8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> cast(t, it, far))
            .thenWaitUntil(() -> t.assertTrue(Crust.of(near).stage() > 0, "It misses the near one"))
            .thenExecute(() -> t.assertTrue(Crust.of(far).stage() == 0, "They are everywhere at once"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Encruster.CAST) && it.acts().gone() > Encruster.DOWN, "It does not throw"))
            .thenExecute(() -> {
                t.assertTrue(Crust.of(near).stage() == 2 && Crust.of(far).stage() == 2, "Steps " + Crust.of(near).stage() + " and " + Crust.of(far).stage());
                leave(near, far);
            })
            .thenSucceed();
    }

    /** Out of the wedge, or behind something, or in warm water. */
    private static void castMisses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(9, 1, 7), SweetBlocks.PEPPERMINT_SPRING_WATER.get());
        Encruster it = encruster(t, 4, 7);
        ServerPlayer bathes = hero(t, 9.5, 7.5), aside = hero(t, 8.5, 12.5);
        bathes.setPos(t.absoluteVec(new Vec3(9.5, 1, 7.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> cast(t, it, bathes))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Encruster.CAST) && it.acts().gone() > Encruster.DOWN, "It does not throw"))
            .thenExecute(() -> {
                t.assertTrue(Crust.of(bathes).stage() == 0 && bathes.getHealth() == bathes.getMaxHealth(), "It grows in warm water");
                t.assertTrue(Crust.of(aside).stage() == 0 && aside.getHealth() == aside.getMaxHealth(), "It throws round corners");
                leave(bathes, aside);
            })
            .thenSucceed();
    }

    private static void castBehind(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Encruster it = encruster(t, 4, 7);
        ServerPlayer one = hero(t, 9.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> cast(t, it, one))
            .thenIdle(16)
            .thenExecute(() -> { for (int z = 6; z <= 8; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(8, y, z), Blocks.STONE); })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Encruster.CAST) && it.acts().gone() > Encruster.DOWN, "It does not throw"))
            .thenExecute(() -> {
                t.assertTrue(Crust.of(one).stage() == 0 && one.getHealth() == one.getMaxHealth(), "It throws through stone");
                leave(one);
            })
            .thenSucceed();
    }

    /** At the fifth step it crackles, then it bursts. With one heart left one still has half of it afterward. */
    private static void burst(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer strong = hero(t, 3.5, 7.5), weak = hero(t, 11.5, 7.5);
        weak.setHealth(2);
        double pace = pace(strong);
        t.startSequence()
            .thenExecute(() -> {
                for (int k = 0; k < 7; k++) Crust.grow(t.getLevel(), strong, 1);
                Crust.grow(t.getLevel(), weak, 5);
                t.assertTrue(Crust.of(strong).stage() == 5 && Crust.of(strong).bursting(), "It never gets that far");
            })
            .thenIdle(25)
            .thenExecute(() -> t.assertTrue(strong.getHealth() == strong.getMaxHealth() && Crust.of(strong).stage() == 5, "It bursts without a warning"))
            .thenWaitUntil(() -> t.assertTrue(Crust.of(strong).stage() == 0 && Crust.of(weak).stage() == 0, "It does not burst"))
            .thenExecute(() -> {
                float lost = strong.getMaxHealth() - strong.getHealth();
                t.assertTrue(lost > 3 && lost <= Crust.HURTS && weak.isAlive() && weak.getHealth() >= 0.9, "It has taken " + lost + ", and left the other one " + weak.getHealth());
                t.assertTrue(pace(strong) == pace, "They stay slow");
                leave(strong, weak);
            })
            .thenSucceed();
    }

    /** It hurts those close by, and nobody farther away, and the Encruster most. */
    private static void burstNear(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Encruster it = encruster(t, 6, 7);
        ServerPlayer one = hero(t, 7.5, 7.5), near = hero(t, 7.5, 9.3), far = hero(t, 7.5, 12.8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                float was = it.getHealth(), before = near.getHealth(), away = far.getHealth();
                Crust.set(one, new Crust(5, t.getLevel().getGameTime(), true));
                Crust.burst(t.getLevel(), one);
                t.assertTrue(was - it.getHealth() > 6 && it.acts().is(Encruster.CRACKED), "It does not mind: " + (was - it.getHealth()));
                t.assertTrue(before - near.getHealth() > 1 && before - near.getHealth() <= Crust.OTHERS && far.getHealth() == away, "Near " + (before - near.getHealth()) + ", far " + (away - far.getHealth()));
                leave(one, near, far);
            })
            .thenSucceed();
    }

    /** Warm water takes it off, even when it crackles already. */
    private static void wash(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(7, 1, 7), SweetBlocks.PEPPERMINT_SPRING_WATER.get());
        ServerPlayer one = hero(t, 4.5, 7.5);
        t.startSequence()
            .thenExecute(() -> {
                Crust.grow(t.getLevel(), one, 5);
                one.setPos(t.absoluteVec(new Vec3(7.5, 1, 7.5)));
            })
            .thenWaitUntil(() -> t.assertTrue(Crust.of(one).stage() == 0, "It does not come off"))
            .thenExecute(() -> {
                t.assertTrue(one.getHealth() == one.getMaxHealth(), "It has burst in the water");
                leave(one);
            })
            .thenSucceed();
    }

    /** At a fire too, but not at one that is out. */
    private static void warm(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos fire = new BlockPos(7, 2, 7);
        t.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        ServerPlayer one = hero(t, 9.5, 7.5);
        t.startSequence()
            .thenExecute(() -> Crust.grow(t.getLevel(), one, 3))
            .thenIdle(60)
            .thenExecute(() -> {
                t.assertTrue(Crust.of(one).stage() == 3, "It comes off at cold ashes");
                t.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState());
            })
            .thenWaitUntil(() -> t.assertTrue(Crust.of(one).stage() == 0, "It does not come off"))
            .thenExecute(() -> leave(one))
            .thenSucceed();
    }

    /** A friend knocks it off, and that does not hurt. When nothing is left the next blow is a blow again. */
    private static void friend(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = hero(t, 7.5, 7.5), friend = hero(t, 8.5, 7.5);
        t.startSequence()
            .thenExecute(() -> {
                Crust.grow(t.getLevel(), one, 3);
                t.assertTrue(knock(friend, one) && Crust.of(one).stage() == 1, "Steps left: " + Crust.of(one).stage());
                t.assertTrue(knock(friend, one) && Crust.of(one).stage() == 0 && one.getHealth() == one.getMaxHealth(), "It does not come off, or it hurts");
                t.assertFalse(knock(friend, one), "One cannot be struck any more");
                leave(one, friend);
            })
            .thenSucceed();
    }

    private static boolean knock(ServerPlayer by, ServerPlayer one) { return NeoForge.EVENT_BUS.post(new AttackEntityEvent(by, one)).isCanceled(); }

    private static void fallsOff(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = hero(t, 7.5, 7.5);
        t.startSequence()
            .thenExecute(() -> Crust.grow(t.getLevel(), one, 2))
            .thenIdle(Crust.FALLS - 20)
            .thenExecute(() -> t.assertTrue(Crust.of(one).stage() == 2, "It does not hold"))
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(Crust.of(one).stage() == 1, "It holds forever"))
            .thenWaitUntil(() -> t.assertTrue(Crust.of(one).stage() == 0, "The last of it holds forever"))
            .thenExecute(() -> leave(one))
            .thenSucceed();
    }

    /** Four of them, each with as much as they have caught. */
    private static void several(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        List<ServerPlayer> four = new ArrayList<>();
        for (int k = 0; k < 4; k++) four.add(hero(t, 2.5 + k * 3, 3.5 + k * 2.5));
        t.startSequence()
            .thenExecute(() -> { for (int k = 0; k < 4; k++) if (k > 0) Crust.grow(t.getLevel(), four.get(k), k); })
            .thenIdle(5)
            .thenExecute(() -> {
                for (int k = 0; k < 4; k++) t.assertTrue(Crust.of(four.get(k)).stage() == k, "Number " + k + " has " + Crust.of(four.get(k)).stage());
                t.assertTrue(pace(four.get(3)) < pace(four.get(1)) && pace(four.get(1)) < pace(four.get(0)), "They all weigh the same");
                Crust.grow(t.getLevel(), four.get(3), 2);
            })
            .thenWaitUntil(() -> t.assertTrue(Crust.of(four.get(3)).stage() == 0, "It does not burst"))
            .thenExecute(() -> {
                t.assertTrue(Crust.of(four.get(1)).stage() == 1 && Crust.of(four.get(2)).stage() == 2, "It has taken the others with it");
                four.forEach(CitadelTests::leave);
            })
            .thenSucceed();
    }

    /** Whoever leaves the game or dies is rid of it: nothing of it is in what is saved. */
    private static void ends(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = hero(t, 7.5, 7.5);
        t.startSequence()
            .thenExecute(() -> {
                Crust.grow(t.getLevel(), one, 4);
                var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, t.getLevel().registryAccess());
                one.saveWithoutId(out);
                String saved = out.buildResult().toString();
                t.assertFalse(saved.contains("rock_candy_crust"), "It is saved: " + saved);
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(!one.isAlive() && Crust.of(one).stage() == 0, "It outlives them");
                leave(one);
            })
            .thenSucceed();
    }
}

package dev.frostbound.wild.tundra;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/gift_tundra.py as well. */
public final class TundraTrials {
    private TundraTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_tundra_goose", () -> TundraTrials::goose);
        tests.register("wild_tundra_goose_no_way", () -> TundraTrials::gooseNoWay);
        tests.register("wild_tundra_goose_enough", () -> TundraTrials::gooseEnough);
        tests.register("wild_tundra_goose_robbed", () -> TundraTrials::gooseRobbed);
        tests.register("wild_tundra_goose_kicked", () -> TundraTrials::gooseKicked);
        tests.register("wild_tundra_goose_dug", () -> TundraTrials::gooseDug);
        tests.register("wild_tundra_sack_falls", () -> TundraTrials::falls);
        tests.register("wild_tundra_sack_nobody", () -> TundraTrials::nobody);
        tests.register("wild_tundra_parcel", () -> TundraTrials::parcel);
        tests.register("wild_tundra_sack_carries", () -> TundraTrials::carries);
        tests.register("wild_tundra_sack_tosses", () -> TundraTrials::tosses);
        tests.register("wild_tundra_sack_misses", () -> TundraTrials::misses);
        tests.register("wild_tundra_sack_torn", () -> TundraTrials::torn);
        tests.register("wild_tundra_sack_cut", () -> TundraTrials::cut);
        tests.register("wild_tundra_sack_dies", () -> TundraTrials::dies);
        tests.register("wild_tundra_sack_leaves", () -> TundraTrials::leaves);
        tests.register("wild_tundra_sack_unloaded", () -> TundraTrials::unloaded);
        tests.register("wild_tundra_sack_ledge", () -> TundraTrials::ledge);
        tests.register("wild_tundra_sack_present", () -> TundraTrials::present);
        tests.register("wild_tundra_sack_sneaking", () -> TundraTrials::sneaking);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the goose
    private static ParcelGoose hatch(GameTestHelper t) { return t.spawn(TundraLife.PARCEL_GOOSE.get(), new BlockPos(3, 2, 7)); }

    /** On its side of the wall there is moss everywhere, and that is not good enough. It has to go round. Then everything happens in its order, and the parcel lies on the ground behind it. */
    private static void goose(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z <= 13; z++) for (int x = 1; x <= 7; x++) {
            if (x < 7) t.setBlock(new BlockPos(x, 2, z), Blocks.MOSS_CARPET);
            else if (z < 11) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
        ParcelGoose goose = hatch(t);
        Vec3[] first = {Vec3.ZERO};
        double wall = t.absoluteVec(new Vec3(7.5, 2, 7.5)).x;
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(goose.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(goose.errand().busy() || goose.perform(t.getLevel()), "It finds no two places"))
            .thenWaitUntil(() -> t.assertTrue(goose.acts().busy(), "It is still on its way"))
            .thenExecute(() -> {
                t.assertTrue(goose.acts().is(ParcelGoose.INSPECT) && goose.getX() > wall - 1.2, "It began in the wrong place");           // in the gap at the end of the wall is good enough: there is no moss
                first[0] = goose.position();
            })
            .thenWaitUntil(() -> t.assertTrue(goose.acts().is(ParcelGoose.TREAD), "It never finds a better place"))
            .thenExecute(() -> t.assertTrue(goose.position().distanceTo(first[0]) > 1.8, "That is the same place"))
            .thenWaitUntil(() -> t.assertTrue(goose.parcel() != null, "It lays nothing"))
            .thenIdle(8)
            .thenExecute(() -> {
                GooseParcel parcel = goose.parcel();
                t.assertTrue(parcel.onGround() && t.getLevel().noCollision(parcel), "It hangs in the air, or is in something");
                t.assertTrue(goose.distanceTo(parcel) < 0.9, "It lies " + goose.distanceTo(parcel) + " behind it");
            })
            .thenWaitUntil(() -> t.assertTrue(goose.acts().is(ParcelGoose.NOTICE), "It is not proud, or never stops being"))
            .thenExecute(() -> {
                Vec3 to = goose.parcel().position().subtract(goose.position()).multiply(1, 0, 1);
                t.assertTrue(to.normalize().dot(Vec3.directionFromRotation(0, goose.yBodyRot)) > 0.97 && to.length() > 0.75 && to.length() < 1.15, "Its bill is not at the bow: " + to.length());
            })
            .thenWaitUntil(() -> t.assertTrue(goose.acts().is(ParcelGoose.SNUB) && goose.parcel().state() == GooseParcel.SPOILED, "It leaves the bow alone"))
            .thenExecute(() -> first[0] = goose.parcel().position())
            .thenWaitUntil(() -> t.assertTrue(!goose.acts().busy() && !goose.errand().busy(), "It never leaves"))
            .thenExecute(() -> t.assertTrue(all(t, GooseParcel.class).size() == 1 && all(t, GooseParcel.class).getFirst().isFull(), "The first one of the day is empty"))
            .thenSucceed();
    }

    private static void cage(GameTestHelper t, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 2; y <= 5; y++) if (dx != 0 || dz != 0) t.setBlock(new BlockPos(x + dx, y, z + dz), Blocks.GLASS);
    }

    private static void gooseNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        cage(t, 3, 7);
        ParcelGoose goose = hatch(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(goose.onGround(), "It hangs in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(goose.perform(t.getLevel()), "It thinks it can walk through glass"); })
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(goose.acts().busy() || goose.errand().busy() || !all(t, GooseParcel.class).isEmpty(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Three of them lie about already. */
    private static void gooseEnough(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int k = 0; k < ParcelGoose.ENOUGH; k++) t.spawn(TundraLife.GOOSE_PARCEL.get(), new BlockPos(12, 2, 3 + k * 3));
        ParcelGoose goose = hatch(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(goose.onGround(), "It hangs in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(goose.perform(t.getLevel()), "It fills the land with parcels"); })
            .thenSucceed();
    }

    /** Somebody takes it from under its bill. It takes offense at once and tugs at nothing. */
    private static void gooseRobbed(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ParcelGoose goose = hatch(t);
        t.onEachTick(() -> t.assertFalse(goose.acts().is(ParcelGoose.TUG), "It tugs at nothing"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(goose.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(goose.errand().busy() || goose.perform(t.getLevel()), "It finds no two places"))
            .thenWaitUntil(() -> t.assertTrue(goose.acts().is(ParcelGoose.PRIDE), "It is not proud"))
            .thenExecute(() -> goose.parcel().interact(t.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND, Vec3.ZERO))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(goose.acts().is(ParcelGoose.SNUB), "It has not noticed"))
            .thenWaitUntil(() -> t.assertTrue(!goose.acts().busy() && all(t, GooseParcel.class).isEmpty(), "It never gets over it"))
            .thenSucceed();
    }

    private static GameTestSequence until(GameTestHelper t, ParcelGoose goose, Act act, int gone) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(goose.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(goose.errand().busy() || goose.perform(t.getLevel()), "It finds no two places"))
            .thenWaitUntil(() -> t.assertTrue(goose.acts().is(act) && goose.acts().gone() >= gone, "It does not get as far as " + act.animation()));
    }

    /** With the bow in its bill. It lets go of it, and the parcel is as good as new. */
    private static void gooseKicked(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ParcelGoose goose = hatch(t);
        until(t, goose, ParcelGoose.TUG, 14)
            .thenExecute(() -> {
                GooseParcel parcel = goose.parcel();
                t.assertTrue(parcel.state() == GooseParcel.TUGGED, "It does not tug");
                goose.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(t.makeMockPlayer(GameType.SURVIVAL)), 1);
                t.assertTrue(!goose.acts().busy() && goose.parcel() == null, "It does not care");
                t.assertTrue(parcel.state() == GooseParcel.LIES && parcel.isWhole(), "The bow is still being pulled, by nobody");
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(goose.acts().busy(), "It goes back to it"))
            .thenSucceed();
    }

    /** Where the parcel is to lie there is suddenly a hole. */
    private static void gooseDug(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ParcelGoose goose = hatch(t);
        until(t, goose, ParcelGoose.TREAD, 12)
            .thenExecute(() -> t.getLevel().removeBlock(BlockPos.containing(goose.position().subtract(Vec3.directionFromRotation(0, goose.getYRot())).add(0, -0.5, 0)), false))
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(goose.acts().busy(), "It treads down the snow beside a hole"))
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(all(t, GooseParcel.class).isEmpty(), "It has laid one all the same"))
            .thenSucceed();
    }

    /** It falls when the ground goes. A hand opens it. There is something in a full one, and at most the paper in the others. */
    private static void parcel(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(4, 2, 7), Blocks.STONE);
        GooseParcel full = t.spawn(TundraLife.GOOSE_PARCEL.get(), new Vec3(4.5, 4, 7.5)), empty = t.spawn(TundraLife.GOOSE_PARCEL.get(), new Vec3(11.5, 2, 7.5));
        full.fill(1, true);
        empty.fill(2, false);
        double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(full.onGround() && Math.abs(full.getY() - floor - 1) < 0.01, "It hangs in the air"))
            .thenExecute(() -> t.setBlock(new BlockPos(4, 2, 7), Blocks.AIR))
            .thenWaitUntil(() -> t.assertTrue(full.onGround() && Math.abs(full.getY() - floor) < 0.01, "It hangs in the air where the stone was"))
            .thenExecute(() -> {
                Player hand = t.makeMockPlayer(GameType.SURVIVAL);
                full.interact(hand, InteractionHand.MAIN_HAND, Vec3.ZERO);
                empty.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(hand), 1);
                t.assertFalse(full.isWhole() || empty.isWhole(), "It stays shut");
                full.interact(hand, InteractionHand.MAIN_HAND, Vec3.ZERO);
            })
            .thenWaitUntil(() -> t.assertTrue(full.isRemoved() && empty.isRemoved(), "The box stays for ever"))
            .thenExecute(() -> {
                List<ItemEntity> items = all(t, ItemEntity.class);
                List<ItemEntity> good = items.stream().filter(i -> !i.getItem().is(Items.PAPER)).toList();
                t.assertTrue(good.size() == 1 && good.getFirst().distanceTo(full) < 3, "There were " + good.size() + " things in it");
                t.assertTrue(items.size() - good.size() <= 2, "So much paper");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the sack
    private static ServerPlayer player(GameTestHelper t, Vec3 at) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(at));
        p.removeAllEffects();
        return p;
    }

    /** It does nothing yet. */
    private static Sackbearer bearer(GameTestHelper t, Vec3 at) {
        Sackbearer it = t.spawn(TundraLife.SACKBEARER.get(), at);
        it.setNoAi(true);
        return it;
    }

    /** Nobody can be hurt in the first three seconds after they have come into a world. */
    private static final int NEW = 65;

    private static GameTestSequence opens(GameTestHelper t, Sackbearer it, ServerPlayer p) {
        return t.startSequence()
            .thenIdle(NEW)
            .thenExecute(() -> it.setNoAi(false))
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                p.setHealth(20);
                it.setTarget(p);
                t.assertTrue(it.perform(t.getLevel()), "It does not open its sack");
            });
    }

    private static GameTestSequence catches(GameTestHelper t, Sackbearer it, ServerPlayer p) {
        return opens(t, it, p).thenWaitUntil(() -> t.assertTrue(it.captive() == p && p.getVehicle() == it, "It catches nobody"));
    }

    /** Out of it, whole, and where a person can be. */
    private static void free(GameTestHelper t, Sackbearer it, ServerPlayer p) {
        t.assertTrue(p.getVehicle() == null && it.captive() == null && it.getPassengers().isEmpty(), "Somebody is still in the sack");
        t.assertTrue(p.isAlive() && !p.isInvisible() && !p.isInWall() && t.getLevel().noCollision(p), "That is no state to be in");
        t.assertTrue(p.getHealth() >= 12, "It has cost " + (20 - p.getHealth()));
    }

    private static Vec3 across(GameTestHelper t, double x, double z) { return t.absoluteVec(new Vec3(x, 0, z)).subtract(t.absoluteVec(Vec3.ZERO)); }

    /** Whoever stays where they are is carried away and tipped out, soon enough and not too far, and is cold. */
    private static void carries(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(9, y, z), Blocks.STONE);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        long[] since = {0};
        t.onEachTick(() -> t.assertFalse(it.captive() == p && p.isInWall(), "It carries somebody through a wall"));
        catches(t, it, p)
            .thenExecute(() -> since[0] = t.getLevel().getGameTime())
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Sackbearer.CARRY), "It goes nowhere"))
            .thenWaitUntil(() -> t.assertTrue(it.captive() == null, "It keeps what it has"))
            .thenExecute(() -> {
                long held = t.getLevel().getGameTime() - since[0];
                t.assertTrue(it.acts().is(Sackbearer.TIP) && held <= 100, "Somebody was in there for " + held + " ticks");
                free(t, it, p);
                t.assertTrue(p.hasEffect(ModEffects.CHILLED), "And it was not even cold");
            })
            .thenIdle(16)
            .thenExecute(() -> {
                Vec3 to = p.position().subtract(it.position()).multiply(1, 0, 1);
                t.assertTrue(to.length() < 3.2 && Ground.under(t.getLevel(), p.position()), "They have come out " + to.length() + " away from it");
                t.assertTrue(it.acts().is(Sackbearer.TIP), "It is done before the sack is on its back again");
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It is never done"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** With room before it: they come out as high as the mouth of the sack is, before it, and fall forward. */
    private static void tosses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(4.5, 2, 7.5));
        double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
        catches(t, it, p)
            .thenExecute(it::tip)
            .thenWaitUntil(() -> t.assertTrue(it.captive() == null, "It keeps what it has"))
            .thenExecute(() -> {
                Vec3 way = Vec3.directionFromRotation(0, it.yBodyRot), to = p.position().subtract(it.position()).multiply(1, 0, 1), fall = p.getDeltaMovement();
                t.assertTrue(to.normalize().dot(way) > 0.95 && to.length() > 1.1 && to.length() < 1.4, "They do not come out before it: " + to);
                t.assertTrue(p.getY() > floor + 0.4 && p.getY() < floor + 0.8, "They come out " + (p.getY() - floor) + " above the ground");
                t.assertTrue(fall.horizontalDistance() > 0.05 && fall.horizontalDistance() < 0.2 && fall.multiply(1, 0, 1).normalize().dot(way) > 0.95, "They do not fall forward: " + fall);
                free(t, it, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A few steps to the side once it has made up its mind. It looks into an empty sack, and every blow counts for more. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        opens(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Sackbearer.OPEN) && it.acts().gone() > Sackbearer.AIM, "It is still aiming"))
            .thenExecute(() -> p.setPos(p.position().add(across(t, 0, 3.6))))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Sackbearer.MISS), "It does not miss"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20 && it.captive() == null, "It got somebody all the same");
                float before = it.getHealth();
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - it.getHealth() - 6) < 0.1, "It cost him " + (before - it.getHealth()));
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Five blows against the cloth. */
    private static void torn(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        int[] blows = {0};
        t.onEachTick(() -> {
            if (it.captive() == p && t.getLevel().getGameTime() % 9 == 0 && p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true)) blows[0]++;
        });
        catches(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.captive() == null, "The cloth holds"))
            .thenExecute(() -> {
                t.assertTrue(it.acts().is(Sackbearer.BURST), "It has tipped somebody out");
                t.assertTrue(blows[0] == Sackbearer.HOLDS || blows[0] == Sackbearer.HOLDS + 1, "It took " + blows[0] + " blows");
                free(t, it, p);
            })
            .thenWaitUntil(() -> t.assertTrue(!it.acts().busy() && it.tears() == 0, "It never knots it together"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** Three blows of a friend from behind. From in front they only hurt it. */
    private static void cut(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        Player friend = t.makeMockPlayer(GameType.SURVIVAL);
        catches(t, it, p)
            .thenIdle(3)
            .thenExecute(() -> {
                Vec3 way = Vec3.directionFromRotation(0, it.yBodyRot);
                friend.setPos(it.position().add(way.scale(1.5)));
                blow(t, it, friend);
                t.assertTrue(it.tears() == 0 && it.captive() == p, "The sack is not in front");
                friend.setPos(it.position().subtract(way.scale(1.5)));
                blow(t, it, friend);
                blow(t, it, friend);
                t.assertTrue(it.captive() == p && it.tears() == 4, "Two blows are not enough: " + it.tears());
                blow(t, it, friend);
                t.assertTrue(it.acts().is(Sackbearer.BURST), "It holds");
                free(t, it, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void blow(GameTestHelper t, Sackbearer it, Player by) {
        it.damageCooldownTime = 0;
        it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(by), 1);
    }

    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        catches(t, it, p)
            .thenIdle(12)
            .thenExecute(() -> {
                it.kill(t.getLevel());
                free(t, it, p);
            })
            .thenIdle(25)
            .thenExecute(() -> {
                free(t, it, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Whoever leaves the game in the sack is saved outside it, and it does not go with them. */
    private static void leaves(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        catches(t, it, p)
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(it.captive() == p && !it.hasExactlyOnePlayerPassenger(), "It would be saved with them");
                CitadelTests.leave(p);
                t.assertTrue(p.getVehicle() == null && it.captive() == null && it.getPassengers().isEmpty(), "Somebody is still in the sack");
                t.assertTrue(!p.isInvisible() && t.getLevel().noCollision(p, p.getBoundingBox()), "They would come back in a wall");
                t.assertTrue(it.isAlive() && !it.isRemoved(), "It has left as well");
                var saved = t.getLevel().getServer().getPlayerList().loadPlayerData(p.nameAndId()).orElseThrow();
                t.assertFalse(saved.contains("RootVehicle"), "They would come back in the sack");
                Vec3 at = saved.read("Pos", Vec3.CODEC).orElseThrow();
                t.assertTrue(at.distanceTo(p.position()) < 0.01, "They would come back somewhere else: " + at.subtract(p.position()));
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It does not get over it"))
            .thenSucceed();
    }

    /** The land around it is put away while it carries somebody. */
    private static void unloaded(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        catches(t, it, p)
            .thenIdle(12)
            .thenExecute(() -> it.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(p.getVehicle() == null && p.isAlive() && !p.isInWall() && t.getLevel().noCollision(p), "Somebody is stuck in nothing");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** The ground goes from under it while it swings the sack onto its back. Whoever is inside does not fall with it. */
    private static void falls(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 9; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 4, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 4, 7.5));
        catches(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Sackbearer.SLING), "It does not shoulder it"))
            .thenExecute(() -> {
                BlockPos at = it.blockPosition();
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-1, -2, -1), at.offset(1, -1, 1))) t.getLevel().removeBlock(b, false);
            })
            .thenIdle(12)
            .thenExecute(() -> {
                free(t, it, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Whom it aims at is somewhere else altogether. It does not lunge at nothing. */
    private static void nobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        opens(t, it, p)
            .thenIdle(6)
            .thenExecute(() -> {
                t.assertTrue(it.acts().is(Sackbearer.OPEN), "It does not open its sack");
                p.setPos(p.position().add(0, 14, 0));
            })
            .thenIdle(8)
            .thenExecute(() -> {
                t.assertFalse(it.acts().is(Sackbearer.OPEN) || it.acts().is(Sackbearer.LUNGE), "It holds the sack open for nobody");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** On a small high place with lava on one side and water on the other: neither of them gets into either. */
    private static void ledge(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) {
            boolean high = x > 1 && x < 11 && z > 4 && z < 11;
            for (int y = 1; y <= 3; y++) t.setBlock(new BlockPos(x, y, z), high ? Blocks.SNOW_BLOCK : y == 1 ? z < 7 ? Blocks.MAGMA_BLOCK : Blocks.WATER : Blocks.AIR);
        }
        ServerPlayer p = player(t, new Vec3(6.5, 4, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 4, 7.5));
        double floor = t.absoluteVec(new Vec3(0, 4, 0)).y;
        t.onEachTick(() -> t.assertTrue(p.getY() > floor - 0.2, "Somebody has been dropped over the edge"));
        catches(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.captive() == null, "It keeps what it has"))
            .thenExecute(() -> {
                free(t, it, p);
                Vec3 fall = p.getDeltaMovement().multiply(1, 0, 1);
                t.assertTrue(fall.length() < 0.01 || Ground.under(t.getLevel(), new Vec3(p.getX(), floor, p.getZ()).add(fall.normalize().scale(1.5))), "They are thrown over the edge");
            })
            .thenIdle(20)
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** A present between the two: it takes that. If it goes away the present is back where it was, and whoever beats it gets it. */
    private static void present(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos at = new BlockPos(5, 2, 7);
        t.setBlock(at, ModBlocks.RED_GIFT_BLOCK.get());
        ServerPlayer p = player(t, new Vec3(7.2, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.2, 2, 7.5));
        Sackbearer[] second = {null};
        opens(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.isLaden(), "It does not take the present"))
            .thenExecute(() -> t.assertBlockPresent(Blocks.AIR, at))
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20 && it.captive() == null && it.getTarget() == null, "It wants more");
                it.discard();
                t.assertBlockPresent(ModBlocks.RED_GIFT_BLOCK.get(), at);
                p.setPos(t.absoluteVec(new Vec3(7.2, 2, 7.5)));
                second[0] = bearer(t, new Vec3(3.2, 2, 7.5));
                second[0].setNoAi(false);
            })
            .thenWaitUntil(() -> t.assertTrue(second[0].onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                second[0].setTarget(p);
                t.assertTrue(second[0].perform(t.getLevel()), "It does not open its sack");
            })
            .thenWaitUntil(() -> t.assertTrue(second[0].isLaden(), "It does not take the present"))
            .thenExecute(() -> {
                second[0].kill(t.getLevel());
                t.assertTrue(all(t, ItemEntity.class).stream().anyMatch(i -> i.getItem().is(ModBlocks.RED_GIFT_BLOCK.get().asItem())), "It keeps the present");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Ducking is no way out of a sack. Being called somewhere else is. */
    private static void sneaking(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, new Vec3(6.5, 2, 7.5));
        Sackbearer it = bearer(t, new Vec3(3.5, 2, 7.5));
        catches(t, it, p)
            .thenExecute(() -> p.setShiftKeyDown(true))
            .thenIdle(12)
            .thenExecute(() -> {
                t.assertTrue(p.getVehicle() == it, "That was easy");
                p.setShiftKeyDown(false);
                p.stopRiding();
            })
            .thenIdle(2)
            .thenExecute(() -> {
                free(t, it, p);
                t.assertTrue(it.acts().is(Sackbearer.MISS), "It has not noticed");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }
}

package dev.frostbound.wild.snowglobe;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/snowglobe_terraces.py as well. */
public final class SnowglobeTrials {
    private SnowglobeTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_snowglobe_bath_alone", () -> SnowglobeTrials::bathAlone);
        tests.register("wild_snowglobe_bath_pair", () -> SnowglobeTrials::bathPair);
        tests.register("wild_snowglobe_bath_no_water", () -> SnowglobeTrials::bathNoWater);
        tests.register("wild_snowglobe_bath_no_way", () -> SnowglobeTrials::bathNoWay);
        tests.register("wild_snowglobe_bath_hurt", () -> SnowglobeTrials::bathHurt);
        tests.register("wild_snowglobe_catch", () -> SnowglobeTrials::catches);
        tests.register("wild_snowglobe_miss", () -> SnowglobeTrials::misses);
        tests.register("wild_snowglobe_roof", () -> SnowglobeTrials::roof);
        tests.register("wild_snowglobe_outside", () -> SnowglobeTrials::outside);
        tests.register("wild_snowglobe_inside", () -> SnowglobeTrials::inside);
        tests.register("wild_snowglobe_time", () -> SnowglobeTrials::time);
        tests.register("wild_snowglobe_dies", () -> SnowglobeTrials::dies);
        tests.register("wild_snowglobe_edge", () -> SnowglobeTrials::edge);
        tests.register("wild_snowglobe_bath_walk_hurt", () -> SnowglobeTrials::walkHurt);
        tests.register("wild_snowglobe_bath_towel", () -> SnowglobeTrials::towelBack);
        tests.register("wild_snowglobe_bath_towel_dies", () -> SnowglobeTrials::towelDies);
        tests.register("wild_snowglobe_bath_retake", () -> SnowglobeTrials::retake);
        tests.register("wild_snowglobe_bath_drained", () -> SnowglobeTrials::drained);
        tests.register("wild_snowglobe_bath_drained_rim", () -> SnowglobeTrials::drainedRim);
        tests.register("wild_snowglobe_ground", () -> SnowglobeTrials::ground);
        tests.register("wild_snowglobe_laden", () -> SnowglobeTrials::laden);
        tests.register("wild_snowglobe_porters_globe", () -> SnowglobeTrials::portersGlobe);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the bath
    /** The arena has a lid, and the game puts another one on top of it: away with both. */
    private static void sky(GameTestHelper t) { for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) for (int y = 7; y <= 8; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR); }

    /** Under the open sky: a pool of five by four, one deep, level with the floor. */
    private static void spring(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        sky(t);
        for (int x = 8; x <= 12; x++) for (int z = 5; z <= 8; z++) {
            t.setBlock(new BlockPos(x, 0, z), TaleBlocks.FROSTED_LIMESTONE.get());
            t.setBlock(new BlockPos(x, 1, z), TaleBlocks.THERMAL_SPRING_WATER.get());
        }
    }

    private static SnowMacaque macaque(GameTestHelper t, int x, int z) { return t.spawn(SnowglobeLife.SNOW_MACAQUE.get(), new BlockPos(x, 2, z)); }

    private static void well(GameTestHelper t, SnowMacaque one) {
        t.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth() && one.getAirSupply() == one.getMaxAirSupply() && !one.isNoGravity(), "The bath has done it no good");
        t.assertTrue(one.bath() == null && one.other() == null && !one.inWater() && one.isPushable(), "Something of it is left over");
    }

    /** Round a wall, in, asleep, under, out again. */
    private static void bathAlone(GameTestHelper t) {
        spring(t);
        for (int z = 1; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        SnowMacaque one = macaque(t, 2, 6);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no bath"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().busy(), "It does not get there"))
            .thenExecute(() -> t.assertTrue(one.bath() != null && one.position().distanceTo(one.bath().rim()) < 0.9 && !one.isInLiquid(), "It begins somewhere else"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SnowMacaque.SOAK), "It does not get in"))
            .thenExecute(() -> {
                double under = t.absolutePos(new BlockPos(0, 1, 0)).getY() + 0.89 - one.getY();
                t.assertTrue(one.hasTowel() && one.isInLiquid() && under > 0.7 && one.position().distanceTo(one.bath().seat()) < 0.05, "It does not sit in the water: " + under);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SnowMacaque.SLIP), "It never falls asleep"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SnowMacaque.SHAKE), "It never gets out"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SnowMacaque.SHAKE) && !one.isInLiquid() && one.onGround(), "It does not shake itself on the rim: " + one.acts().now() + ", in the water " + one.isInLiquid() + ", on the ground " + one.onGround()))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy(), "It never ends"))
            .thenExecute(() -> {
                well(t, one);
                t.assertTrue(one.hasTowel(), "It has lost its towel");
            })
            .thenSucceed();
    }

    /** The second one comes, takes the towel and gets in beside it. In the end there is still one towel, and both are out. */
    private static void bathPair(GameTestHelper t) {
        spring(t);
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        one.setTowel(true);
        boolean[] together = new boolean[1];
        t.onEachTick(() -> together[0] |= one.acts().is(SnowMacaque.OUT) && two.acts().is(SnowMacaque.OUT));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no bath"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.STEAL), "Nobody wants the towel"))
            .thenExecute(() -> t.assertTrue(one.acts().is(SnowMacaque.SOAK) && one.hasTowel() && one.other() == two && two.other() == one, "They do not know of each other"))
            .thenWaitUntil(() -> t.assertTrue(two.hasTowel(), "It does not take it"))
            .thenExecute(() -> t.assertFalse(one.hasTowel(), "Now there are two towels"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.INNOCENT), "It does not get in: " + two.acts().now() + ", " + two.errand().busy()))
            .thenExecute(() -> {
                t.assertTrue(one.acts().is(SnowMacaque.FEEL) && two.isInLiquid(), "The other one has not noticed");
                Vec3 side = two.position().subtract(one.position());
                Vec3 left = Vec3.directionFromRotation(0, one.getYRot() - 90);
                t.assertTrue(side.length() > 0.95 && side.length() < 1.05 && side.dot(left) > 0.95, "It sits on the wrong side: " + side.dot(left));
            })
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.ROBBED) || two.acts().is(SnowMacaque.SNOWED), "Nothing comes of it"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy() && !two.acts().busy(), "They never get out"))
            .thenExecute(() -> {
                well(t, one);
                well(t, two);
                t.assertFalse(together[0], "They climb through each other");
                t.assertTrue(one.hasTowel() != two.hasTowel(), "There is not one towel any more");
            })
            .thenSucceed();
    }

    /** Cold water is not a bath. */
    private static void bathNoWater(GameTestHelper t) {
        spring(t);
        for (int x = 8; x <= 12; x++) for (int z = 5; z <= 8; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
        SnowMacaque one = macaque(t, 4, 6);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                t.assertFalse(one.perform(t.getLevel()), "It bathes in cold water");
                t.assertTrue(one.bath() == null && !one.errand().busy(), "It sets out all the same");
            })
            .thenSucceed();
    }

    /** Behind glass. */
    private static void bathNoWay(GameTestHelper t) {
        spring(t);
        for (int z = 1; z < 14; z++) for (int y = 2; y < 7; y++) t.setBlock(new BlockPos(6, y, z), Blocks.GLASS);
        SnowMacaque one = macaque(t, 3, 6);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                t.assertFalse(one.perform(t.getLevel()), "It thinks it can get through glass");
                t.assertTrue(one.bath() == null && !one.errand().busy() && !one.hasTowel(), "Something has happened all the same");
            })
            .thenSucceed();
    }

    /** One is hurt while both sit there. It is over for both of them at once, and they get out by themselves. */
    private static void bathHurt(GameTestHelper t) {
        spring(t);
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        one.setTowel(true);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no bath"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.INNOCENT), "They do not sit together"))
            .thenIdle(10)
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 2);
                bothFree(t, one, two);
            })
            .thenWaitUntil(() -> t.assertTrue(!one.isInLiquid() && one.onGround(), "It does not get out of the water"))
            .thenWaitUntil(() -> t.assertTrue(two.bath() == null && !two.acts().busy() && !two.isInLiquid(), "The other one sits there forever"))
            .thenExecute(() -> well(t, two))
            .thenSucceed();
    }

    /** Hurt on its way there: it does not arrive, and there is no bath. */
    private static void walkHurt(GameTestHelper t) {
        spring(t);
        SnowMacaque one = macaque(t, 4, 7);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()) && one.errand().busy(), "It finds no bath"))
            .thenIdle(5)
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(one.bath() == null && !one.errand().busy(), "It still wants to get there");
            })
            .thenExecuteFor(70, () -> t.assertTrue(!one.acts().busy() && !one.hasTowel() && one.bath() == null, "It bathes all the same: " + one.acts().now()))
            .thenSucceed();
    }

    private static int towels(GameTestHelper t, SnowMacaque... all) {
        int lie = all(t, ItemEntity.class).stream().filter(e -> e.getItem().is(SnowglobeLife.BATH_TOWEL)).mapToInt(e -> e.getItem().getCount()).sum();
        for (SnowMacaque one : all) if (one.isAlive() && one.hasTowel()) lie++;
        return lie;
    }

    /** One of them sits there with its towel, and the other one has just taken it off its head. */
    private static GameTestSequence stolen(GameTestHelper t, SnowMacaque one, SnowMacaque two) {
        spring(t);
        one.setTowel(true);
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && two.onGround(), "They hang in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no bath"))
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.STEAL) && !one.hasTowel() && !two.hasTowel(), "It does not take the towel"));
    }

    private static void bothFree(GameTestHelper t, SnowMacaque... all) {
        for (SnowMacaque one : all) t.assertTrue(one.bath() == null && one.other() == null && !one.inWater() && !one.acts().busy(), "It goes on: " + one.acts().now());
    }

    /** The thief is struck with the towel in its paws: it is where it was, and there is one of it. */
    private static void towelBack(GameTestHelper t) {
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        stolen(t, one, two)
            .thenExecute(() -> {
                two.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(one.hasTowel() && towels(t, one, two) == 1, "There are " + towels(t, one, two) + " towels");
                bothFree(t, one, two);
            })
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(towels(t, one, two) == 1, "Later there are " + towels(t, one, two) + " towels"))
            .thenSucceed();
    }

    /** Whoever the towel belongs to dies in that moment, and then the thief as well. */
    private static void towelDies(GameTestHelper t) {
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        stolen(t, one, two)
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000);
                t.assertTrue(two.hasTowel() && towels(t, one, two) == 1, "There are " + towels(t, one, two) + " towels");
                bothFree(t, two);
                two.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000);
            })
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(towels(t, one, two) == 1, "In the end there are " + towels(t, one, two) + " towels"))
            .thenSucceed();
    }

    /** It takes its own towel back and is struck over it. */
    private static void retake(GameTestHelper t) {
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        stolen(t, one, two)
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.INNOCENT), "It does not get in"))
            .thenExecute(() -> {
                one.acts().start(SnowMacaque.RETAKE);
                two.acts().start(SnowMacaque.ROBBED);
            })
            .thenWaitUntil(() -> t.assertFalse(one.hasTowel() || two.hasTowel(), "It does not take it"))
            .thenExecute(() -> {
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(one.hasTowel() && towels(t, one, two) == 1, "There are " + towels(t, one, two) + " towels");
                bothFree(t, one, two);
            })
            .thenSucceed();
    }

    private static void drain(GameTestHelper t) { for (int x = 8; x <= 12; x++) for (int z = 5; z <= 8; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.AIR); }

    /** Both sit there, and somebody lets the water out. */
    private static void drained(GameTestHelper t) {
        SnowMacaque one = macaque(t, 5, 7), two = macaque(t, 3, 11);
        stolen(t, one, two)
            .thenWaitUntil(() -> t.assertTrue(two.acts().is(SnowMacaque.INNOCENT), "It does not get in"))
            .thenExecute(() -> drain(t))
            .thenIdle(10)
            .thenExecute(() -> {
                bothFree(t, one, two);
                t.assertTrue(one.isPushable() && two.isPushable() && !one.isNoGravity() && towels(t, one, two) == 1, "Something of it is left over");
            })
            .thenSucceed();
    }

    /** It stands on the rim and folds its towel, and there is no water any more. */
    private static void drainedRim(GameTestHelper t) {
        spring(t);
        SnowMacaque one = macaque(t, 5, 7);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(one.perform(t.getLevel()), "It finds no bath"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(SnowMacaque.TOWEL_ON), "It does not get there"))
            .thenExecute(() -> drain(t))
            .thenIdle(10)
            .thenExecute(() -> bothFree(t, one))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the globe
    /** Somebody who really is moved: nobody at the other end of a player's connection does what the server says. */
    private static LivingEntity guest(GameTestHelper t, double x, double y, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(0, 2, 0));
        guest.setNoAi(false);
        guest.setPos(t.absoluteVec(new Vec3(x, y, z)));
        return guest;
    }

    private static Globebearer bearer(GameTestHelper t, int x, int z) { return t.spawn(SnowglobeLife.GLOBEBEARER.get(), new BlockPos(x, 2, z)); }

    private static void begin(GameTestHelper t, Globebearer it, LivingEntity guest) {
        it.setTarget(guest);
        t.assertTrue(it.acts().is(Globebearer.HOIST) || it.perform(t.getLevel()), "He does not lift it");
    }

    private static boolean caught(Globebearer it) { return it.globe() != null && it.globe().isClosed(); }

    /** Over whoever stands there; shaken three times; it hurts, but not much; and then it is gone. */
    private static void catches(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        double[] far = new double[1], low = {9};
        t.onEachTick(() -> {                                                                                    // over the guest it is above his head, until it is straight above him
            SnowGlobe globe = it.globe();
            if (globe == null || globe.isClosed()) return;
            double aside = globe.position().subtract(guest.position()).horizontalDistance();
            if (aside > 0.2 && aside < 1.7) low[0] = Math.min(low[0], globe.getY() - guest.getY());
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenIdle(28)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && it.globe() == null, "It comes without a warning"))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> t.assertTrue(it.globe().prisoners().contains(guest) && !it.isLaden(), "The guest is not in it"))
            .thenExecute(() -> t.assertTrue(low[0] > 1.9, "It goes through the guest, " + low[0] + " above the ground"))
            .thenExecuteFor(85, () -> {
                if (it.globe() != null) far[0] = Math.max(far[0], guest.position().subtract(it.globe().position()).horizontalDistance());
                guest.setDeltaMovement(guest.getDeltaMovement().add(0.12, 0, 0));                              // it runs against the glass
            })
            .thenWaitUntil(() -> t.assertTrue(it.globe() == null && all(t, SnowGlobe.class).isEmpty(), "It never ends"))
            .thenExecute(() -> {
                float lost = guest.getMaxHealth() - guest.getHealth();
                t.assertTrue(lost > 4 && lost <= 8, "It has taken " + lost);
                t.assertTrue(far[0] < 1.6, "The guest has got through the glass: " + far[0]);
            })
            .thenSucceed();
    }

    /** Whoever steps aside is not in it, and an empty globe breaks. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Globebearer.HOIST) && it.acts().gone() > Globebearer.SETTLED, "He does not get that far"))
            .thenExecute(() -> guest.setPos(guest.position().add(0, 0, 3)))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> t.assertTrue(it.globe().prisoners().isEmpty(), "It has caught somebody"))
            .thenWaitUntil(() -> t.assertTrue(all(t, SnowGlobe.class).isEmpty(), "It stays there empty"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It hurts all the same"))
            .thenSucceed();
    }

    /** Under a tree or beside a wall there is no room for it. */
    private static void roof(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(10, 4, 8), Blocks.OAK_LEAVES);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        boolean[] closed = new boolean[1];
        t.onEachTick(() -> closed[0] |= caught(it));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(!it.isLaden() && all(t, SnowGlobe.class).isEmpty(), "It does not break"))
            .thenExecute(() -> t.assertTrue(!closed[0] && guest.getHealth() == guest.getMaxHealth(), "It has closed in the leaves"))
            .thenSucceed();
    }

    /** Two blows of a friend, and he who shakes it has it in his face. */
    private static void outside(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        IronGolem friend = t.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(9, 2, 11));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Globebearer.SHAKING), "He does not shake it"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().gone() >= 10, "He does not get that far"))
            .thenExecute(() -> {
                double away = it.position().subtract(it.globe().position()).horizontalDistance();
                t.assertTrue(away > 2.3 && away < 2.85, "His hands are not on the glass: " + away);
                strike(t, it, friend, true);
            })
            .thenIdle(8)
            .thenExecute(() -> {
                t.assertTrue(it.globe() != null && it.globe().isCracked(), "It has no crack");
                strike(t, it, friend, true);
                t.assertTrue(it.globe() == null && all(t, SnowGlobe.class).isEmpty() && it.acts().is(Globebearer.STAGGER), "It holds, or he does not mind");
            })
            .thenExecute(() -> {
                float was = it.getHealth();
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 4);
                t.assertTrue(was - it.getHealth() > 5.5, "He defends himself: " + (was - it.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(it.isLaden(), "He never gets another one"))
            .thenSucceed();
    }

    private static void strike(GameTestHelper t, Globebearer it, LivingEntity by, boolean hurts) {
        SnowGlobe globe = it.globe();
        t.assertTrue(globe != null && globe.getParts()[0].hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(by), 1) == hurts, "The glass does not feel it as it should");
    }

    /** The one who sits in it can break it too. It takes them six blows, and they count one at a time. */
    private static void inside(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> {
                strike(t, it, guest, true);
                strike(t, it, guest, false);
            })
            .thenIdle(8).thenExecute(() -> strike(t, it, guest, true)).thenIdle(8).thenExecute(() -> strike(t, it, guest, true)).thenIdle(8).thenExecute(() -> strike(t, it, guest, true)).thenIdle(8).thenExecute(() -> strike(t, it, guest, true))
            .thenExecute(() -> t.assertTrue(caught(it), "It breaks too easily"))
            .thenIdle(8).thenExecute(() -> strike(t, it, guest, true))
            .thenExecute(() -> t.assertTrue(it.globe() == null && all(t, SnowGlobe.class).isEmpty() && !it.acts().is(Globebearer.STAGGER), "It holds"))
            .thenSucceed();
    }

    /** Nobody does anything, and he cannot get to it either. After four and a half seconds it is over. */
    private static void time(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        long[] since = new long[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> {
                since[0] = t.getLevel().getGameTime();
                it.setNoAi(true);
            })
            .thenWaitUntil(() -> t.assertTrue(all(t, SnowGlobe.class).isEmpty(), "It never ends"))
            .thenExecute(() -> t.assertTrue(t.getLevel().getGameTime() - since[0] <= 100, "It lasts " + (t.getLevel().getGameTime() - since[0])))
            .thenSucceed();
    }

    /** He dies, and it is gone in the same moment. Nor does it stay if he is not there any more for another reason. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        Globebearer[] next = new Globebearer[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000);
                t.assertTrue(all(t, SnowGlobe.class).isEmpty(), "It is still there");
                guest.setHealth(guest.getMaxHealth());
                next[0] = bearer(t, 4, 7);
            })
            .thenWaitUntil(() -> t.assertTrue(next[0].onGround(), "He hangs in the air"))
            .thenExecute(() -> begin(t, next[0], guest))
            .thenWaitUntil(() -> t.assertTrue(caught(next[0]), "It does not close"))
            .thenExecute(() -> {
                next[0].remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                t.assertTrue(all(t, SnowGlobe.class).isEmpty(), "It is still there without him");
            })
            .thenSucceed();
    }

    /** Somebody digs away the ground under one corner of it: it breaks. */
    private static void ground(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(caught(it), "It does not close"))
            .thenExecute(() -> {
                Vec3 corner = it.globe().position().add(1.05, -0.3, 1.05);
                t.getLevel().setBlockAndUpdate(BlockPos.containing(corner), Blocks.AIR.defaultBlockState());
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(it.globe() == null && all(t, SnowGlobe.class).isEmpty() && !it.acts().is(Globebearer.SHAKING), "It hangs over the hole"))
            .thenSucceed();
    }

    /** He has thrown it, and he comes back out of a save without it. */
    private static void laden(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertFalse(it.isLaden(), "He does not throw it"))
            .thenExecute(() -> {
                var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, t.getLevel().registryAccess());
                it.saveWithoutId(out);
                Globebearer back = SnowglobeLife.GLOBEBEARER.get().create(t.getLevel(), EntitySpawnReason.LOAD);
                back.load(TagValueInput.create(ProblemReporter.DISCARDING, t.getLevel().registryAccess(), out.buildResult()));
                t.assertFalse(back.isLaden(), "He has another one at once");
            })
            .thenSucceed();
    }

    /** Whoever shakes the small one is out of sight for five seconds, and no longer. */
    private static void portersGlobe(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Globebearer it = bearer(t, 4, 7);
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(9.5, 2, 7.5)));
        t.onEachTick(() -> { if (!p.isRemoved()) p.doTick(); });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.getTarget() == p, "He does not see them"))
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, SnowglobeLife.PORTERS_GLOBE.toStack());
                p.getMainHandItem().use(t.getLevel(), p, InteractionHand.MAIN_HAND);
            })
            .thenExecuteFor(PortersGlobe.SNOWS - 10, () -> t.assertTrue(it.getTarget() != p, "He sees them through the snow"))
            .thenWaitUntil(() -> t.assertTrue(it.getTarget() == p, "He never finds them again"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** At the edge of a terrace it does not close; and in the middle of one nobody is shaken off it. */
    private static void edge(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        sky(t);
        for (int x = 2; x <= 9; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        Globebearer it = t.spawn(SnowglobeLife.GLOBEBEARER.get(), new BlockPos(3, 4, 7));
        LivingEntity guest = guest(t, 9.4, 4, 7.5);
        double floor = t.absolutePos(new BlockPos(0, 4, 0)).getY();
        boolean[] closed = new boolean[1];
        t.onEachTick(() -> closed[0] |= caught(it));
        Globebearer[] next = new Globebearer[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(!it.isLaden() && all(t, SnowGlobe.class).isEmpty(), "It does not break"))
            .thenExecute(() -> {
                t.assertTrue(!closed[0] && guest.getY() >= floor - 0.01, "It has closed over the edge");
                it.discard();
                guest.setPos(t.absoluteVec(new Vec3(8.4, 4, 7.5)));
                next[0] = t.spawn(SnowglobeLife.GLOBEBEARER.get(), new BlockPos(3, 4, 7));
            })
            .thenWaitUntil(() -> t.assertTrue(next[0].onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, next[0], guest))
            .thenWaitUntil(() -> t.assertTrue(caught(next[0]), "It does not close"))
            .thenWaitUntil(() -> {
                t.assertTrue(guest.getY() >= floor - 0.01 && level.noCollision(guest, guest.getBoundingBox().deflate(0.05)) || next[0].globe() == null, "Somebody falls: " + t.relativeVec(guest.position()));
                t.assertTrue(next[0].globe() == null, "It never ends");
            })
            .thenExecute(() -> t.assertTrue(guest.getY() >= floor - 0.01 && guest.isAlive(), "Somebody has been shaken off the terrace"))
            .thenSucceed();
    }
}

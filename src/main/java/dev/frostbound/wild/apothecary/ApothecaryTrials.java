package dev.frostbound.wild.apothecary;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.tale.BogBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/apothecary_greenhouse_bog.py as well. */
public final class ApothecaryTrials {
    private static final BlockPos HERB = new BlockPos(11, 2, 7);

    private ApothecaryTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_apothecary_tonic", () -> ApothecaryTrials::tonic);
        tests.register("wild_apothecary_tonic_no_way", () -> ApothecaryTrials::noWay);
        tests.register("wild_apothecary_tonic_picked", () -> ApothecaryTrials::picked);
        tests.register("wild_apothecary_tonic_by_hand", () -> ApothecaryTrials::byHand);
        tests.register("wild_apothecary_tonic_given_back", () -> ApothecaryTrials::givenBack);
        tests.register("wild_apothecary_draught", () -> ApothecaryTrials::draught);
        tests.register("wild_apothecary_draught_between", () -> ApothecaryTrials::between);
        tests.register("wild_apothecary_draught_ladle", () -> ApothecaryTrials::ladle);
        tests.register("wild_apothecary_draught_aside", () -> ApothecaryTrials::aside);
        tests.register("wild_apothecary_draught_one", () -> ApothecaryTrials::one);
        tests.register("wild_apothecary_draught_glass", () -> ApothecaryTrials::glass);
        tests.register("wild_apothecary_draught_front", () -> ApothecaryTrials::front);
        tests.register("wild_apothecary_draught_dies", () -> ApothecaryTrials::dies);
        tests.register("wild_apothecary_draught_own", () -> ApothecaryTrials::own);
        tests.register("wild_apothecary_draught_edge", () -> ApothecaryTrials::edge);
        tests.register("wild_apothecary_draught_no_ground", () -> ApothecaryTrials::noGround);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the toad
    private static TonicToad bed(GameTestHelper t, Block herb) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        t.setBlock(HERB, herb);
        return t.spawn(ApothecaryLife.TONIC_TOAD.get(), new BlockPos(3, 2, 7));
    }

    private static Vec3 before(TonicToad toad, double far) { return toad.position().add(Vec3.directionFromRotation(0, toad.yBodyRot).scale(far)); }

    /** Round a wall to the herb, and all of it to the end. Whoever stands before it has the good of it, once; and the second time that day there is none. The plant stands there as before. */
    private static void tonic(GameTestHelper t) {
        TonicToad toad = bed(t, BogBlocks.EMBER_THYME.get());
        for (int z = 1; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        ServerPlayer guest = t.makeMockServerPlayerInLevel();
        guest.snapTo(t.absoluteVec(new Vec3(2.5, 2, 2.5)));
        boolean[] gone = {false};
        t.onEachTick(() -> gone[0] |= !t.getBlockState(HERB).is(BogBlocks.EMBER_THYME.get()));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(toad.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(toad.perform(t.getLevel()), "It finds no herb"))
            .thenExecuteFor(20, () -> t.assertFalse(toad.acts().busy(), "It begins on the way"))
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.EYE), "It does not get there"))
            .thenExecute(() -> {
                double far = toad.position().subtract(t.absoluteVec(Vec3.atBottomCenterOf(HERB))).horizontalDistance();
                t.assertTrue(far > 0.5 && far < 1.9, "It stands " + far + " from the herb");
            })
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.LICK), "It never licks"))
            .thenExecute(() -> {
                double far = toad.position().subtract(t.absoluteVec(Vec3.atBottomCenterOf(HERB))).horizontalDistance();
                t.assertTrue(Math.abs(far - TonicToad.TONGUE) < 0.15, "Its tongue does not get there: " + far);
            })
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.CONSIDER), "It never swallows"))
            .thenExecute(() -> t.assertTrue(toad.herb() == TonicToad.Herb.THYME && toad.step() == 0, "It has eaten something else: " + toad.herb() + ", " + toad.step()))
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.BURP), "It never makes up its mind"))
            .thenExecute(() -> {
                t.assertTrue(toad.step() == TonicToad.FULL && !guest.hasEffect(ModEffects.HEARTHFIRE), "Its color has not come up: " + toad.step());
                guest.snapTo(before(toad, 1.6));
            })
            .thenWaitUntil(() -> t.assertTrue(guest.hasEffect(ModEffects.HEARTHFIRE), "There is nothing in it"))
            .thenExecute(() -> {
                t.assertTrue(guest.getEffect(ModEffects.HEARTHFIRE).getDuration() <= TonicToad.GOOD_FOR && toad.isSpent(), "It is too much of a good thing");
                guest.removeEffect(ModEffects.HEARTHFIRE);
            })
            .thenWaitUntil(() -> t.assertTrue(!toad.acts().busy() && toad.herb() == null && toad.step() == 0, "It keeps the color"))
            .thenExecute(() -> t.assertFalse(guest.hasEffect(ModEffects.HEARTHFIRE), "One can have it twice"))
            .thenExecute(() -> t.assertTrue(toad.perform(t.getLevel()), "It does not want to do it again"))
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.BURP), "It does not get that far again"))
            .thenExecute(() -> guest.snapTo(before(toad, 1.6)))
            .thenIdle(80)
            .thenExecute(() -> {
                boolean some = guest.hasEffect(ModEffects.HEARTHFIRE);
                t.getLevel().getServer().getPlayerList().remove(guest);
                t.assertFalse(some, "It brews twice a day");
                t.assertFalse(gone[0], "The plant was gone for a while");
                t.assertTrue(toad.getHealth() == toad.getMaxHealth(), "It has hurt itself");
            })
            .thenSucceed();
    }

    /** Behind glass. */
    private static void noWay(GameTestHelper t) {
        TonicToad toad = bed(t, BogBlocks.HEARTH_SAGE.get());
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(7, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(toad.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(toad.perform(t.getLevel()), "It thinks it can get through glass"))
            .thenIdle(30)
            .thenExecute(() -> t.assertFalse(toad.acts().busy() || toad.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody picks the herb before its eyes. Then there is nothing to lick at. */
    private static void picked(GameTestHelper t) {
        TonicToad toad = bed(t, BogBlocks.GLACIER_MINT.get());
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(toad.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(toad.perform(t.getLevel()), "It finds no herb"))
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.EYE), "It does not get there"))
            .thenExecute(() -> t.setBlock(HERB, Blocks.AIR))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(!toad.acts().busy() && toad.herb() == null && !toad.isSpent(), "It eats what is not there"))
            .thenSucceed();
    }

    /** The first herb of the day from somebody's hand is brewed, the next one is only a meal. */
    private static void byHand(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        TonicToad toad = t.spawn(ApothecaryLife.TONIC_TOAD.get(), new BlockPos(7, 2, 7));
        ServerPlayer guest = t.makeMockServerPlayerInLevel();
        guest.snapTo(t.absoluteVec(new Vec3(5.5, 2, 7.5)));
        guest.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BogBlocks.GLACIER_MINT, 3));
        int left = guest.hasInfiniteMaterials() ? 3 : 2;                                                              // the stand-in may be a creative one
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(toad.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                toad.mobInteract(guest, InteractionHand.MAIN_HAND);
                t.assertTrue(toad.acts().is(TonicToad.CHEW) && guest.getMainHandItem().getCount() == left, "It does not take it: " + toad.acts().now() + ", " + guest.getMainHandItem().getCount());
                toad.mobInteract(guest, InteractionHand.MAIN_HAND);
                t.assertTrue(guest.getMainHandItem().getCount() == left, "It takes a second one with its mouth full");
            })
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.BURP) && toad.acts().gone() > 5, "It never makes up its mind"))
            .thenExecute(() -> guest.snapTo(before(toad, 1.6)))
            .thenWaitUntil(() -> t.assertTrue(guest.hasEffect(ModEffects.CRISP_AIR), "There is nothing in it"))
            .thenWaitUntil(() -> t.assertTrue(!toad.acts().busy() && toad.step() == 0, "It keeps the color"))
            .thenExecute(() -> {
                toad.mobInteract(guest, InteractionHand.MAIN_HAND);
                boolean brews = toad.acts().busy(), fed = toad.isInLove();
                t.getLevel().getServer().getPlayerList().remove(guest);
                t.assertTrue(!brews && fed, "It brews twice a day: " + brews + ", or does not like it: " + fed);
            })
            .thenSucceed();
    }

    /** Struck while it chews, and another time when the color is coming up: what it was given lies on the ground, once each time, and nothing is left in the glass. */
    private static void givenBack(GameTestHelper t) {
        WildTests.floor(t, Blocks.GRASS_BLOCK);
        TonicToad toad = t.spawn(ApothecaryLife.TONIC_TOAD.get(), new BlockPos(7, 2, 7));
        Player guest = t.makeMockPlayer(GameType.SURVIVAL);
        guest.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BogBlocks.GLACIER_MINT, 2));
        Runnable feed = () -> {
            toad.mobInteract(guest, InteractionHand.MAIN_HAND);
            t.assertTrue(toad.acts().is(TonicToad.CHEW), "It does not take it");
        }, blow = () -> t.assertTrue(toad.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1), "It feels nothing");
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(toad.onGround(), "It hangs in the air"))
            .thenExecute(feed).thenIdle(10).thenExecute(blow).thenIdle(3)
            .thenExecute(() -> back(t, toad, 1))
            .thenIdle(25)
            .thenExecute(feed)
            .thenWaitUntil(() -> t.assertTrue(toad.acts().is(TonicToad.SWELL) && toad.step() > 0, "It never brews"))
            .thenExecute(blow).thenIdle(3)
            .thenExecute(() -> back(t, toad, 2))
            .thenSucceed();
    }

    private static void back(GameTestHelper t, TonicToad toad, int many) {
        int there = all(t, ItemEntity.class).stream().filter(e -> e.getItem().is(BogBlocks.GLACIER_MINT.asItem())).mapToInt(e -> e.getItem().getCount()).sum();
        t.assertTrue(there == many, "There are " + there + " herbs and not " + many);
        t.assertTrue(!toad.acts().busy() && toad.herb() == null && toad.step() == 0 && !toad.isSpent(), "It has kept something of it");
    }

    // ------------------------------------------------------------------------- the still
    /** Somebody who really is moved. */
    private static LivingEntity guest(GameTestHelper t, double x, double y, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(0, 2, 0));
        guest.setNoAi(false);
        guest.setPos(t.absoluteVec(new Vec3(x, y, z)));
        return guest;
    }

    private static BogDistiller still(GameTestHelper t, int x, int y, int z) { return t.spawn(ApothecaryLife.BOG_DISTILLER.get(), new BlockPos(x, y, z)); }

    private static List<BogDraught> puddles(GameTestHelper t) { return all(t, BogDraught.class); }

    /** It may think of it by itself before it is asked to. */
    private static void begin(GameTestHelper t, BogDistiller it, LivingEntity guest) {
        it.setTarget(guest);
        t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "It does not throw");
    }

    private static boolean foams(GameTestHelper t) { return puddles(t).stream().anyMatch(d -> d.state() == BogDraught.FOAMS); }

    /** Two flasks, one of each kind; a warning; then it has something of its victim in the glass, and drinks it, and is the better for it. And the victim gets over it. */
    private static void draught(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 3, 2, 7);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        float[] was = new float[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(puddles(t).stream().anyMatch(BogDraught::lies), "Nothing comes down"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && !guest.hasEffect(ModEffects.CHILLED), "One of them alone does harm"))
            .thenWaitUntil(() -> t.assertTrue(foams(t), "The second one does not touch the first"))
            .thenExecute(() -> t.assertTrue(puddles(t).size() == 2 && puddles(t).get(0).isTeal() != puddles(t).get(1).isTeal(), "They are of the same kind"))
            .thenExecute(() -> {
                Vec3 one = puddles(t).get(0).position().subtract(guest.position()).multiply(1, 0, 1), two = puddles(t).get(1).position().subtract(guest.position()).multiply(1, 0, 1);
                t.assertTrue(one.length() > 0.6 && two.length() > 0.6 && one.normalize().dot(two.normalize()) < -0.5, "The guest does not stand between them: " + one + ", " + two);
            })
            .thenIdle(BogDraught.FUSE - 6)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It comes without a warning"))
            .thenWaitUntil(() -> t.assertTrue(it.isLaden(), "There is nothing in the glass"))
            .thenExecute(() -> {
                float lost = guest.getMaxHealth() - guest.getHealth();
                t.assertTrue(lost > 1.5 && lost < 4 && guest.hasEffect(Distilled.EFFECT) && it.acts().is(BogDistiller.DRAW), "It has taken " + lost);
                it.setHealth(15);
                was[0] = 15;
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(BogDistiller.DRINK), "It never drinks"))
            .thenWaitUntil(() -> t.assertTrue(!it.isLaden() && it.getHealth() >= was[0] + BogDistiller.HEALS - 0.1F, "It does it no good"))
            .thenWaitUntil(() -> t.assertFalse(guest.hasEffect(Distilled.EFFECT), "The guest never gets over it"))
            .thenSucceed();
    }

    /** Wherever somebody stands, the two puddles touch, and there is one on either side; on a ledge both of them are on it. */
    private static void between(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.startSequence()
            .thenExecute(() -> {
                Vec3 thrower = t.absoluteVec(new Vec3(3.5, 2, 7.5));
                for (int k = 0; k < 200; k++) {
                    double turn = k * 2.4, far = 0.5 + k % 9 * 0.35;
                    Vec3 victim = t.absoluteVec(new Vec3(7.5 + Math.cos(turn) * far, 2, 7.5 + Math.sin(turn) * far));
                    Vec3 one = BogDistiller.aim(t.getLevel(), thrower, victim, null, k % 2 == 0), two = BogDistiller.aim(t.getLevel(), thrower, victim, one, true);
                    double apart = one.subtract(two).horizontalDistance(), off = one.lerp(two, 0.5).subtract(victim).horizontalDistance();
                    t.assertTrue(apart >= 1 && apart <= BogDraught.TOUCH, "They do not touch: " + apart + " at " + t.relativeVec(victim));
                    t.assertTrue(off < 0.95, "The victim is not between them: " + off + " at " + t.relativeVec(victim));
                }
                for (int x = 1; x <= 13; x++) for (int z = 8; z <= 13; z++) for (int y = 0; y <= 1; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                Vec3 victim = t.absoluteVec(new Vec3(9.5, 2, 7.5)), one = BogDistiller.aim(t.getLevel(), thrower, victim, null, true), two = BogDistiller.aim(t.getLevel(), thrower, victim, one, true);
                for (Vec3 it : List.of(one, two)) t.assertTrue(BogDraught.top(t.getLevel(), it, 0.7, 1.2) != null, "It throws over the edge: " + t.relativeVec(it));
                t.assertTrue(one.subtract(two).horizontalDistance() <= BogDraught.TOUCH, "They do not touch on the ledge");
            })
            .thenSucceed();
    }

    /** The ladle hits whoever stands before it, and nobody it does not reach. */
    private static void ladle(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 7, 2, 7);
        LivingEntity near = guest(t, 12, 2, 12), far = guest(t, 12, 2, 2);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && near.onGround() && far.onGround(), "They hang in the air"))
            .thenExecute(() -> it.acts().start(BogDistiller.LADLE))
            .thenIdle(6)
            .thenExecute(() -> {
                Vec3 ahead = Vec3.directionFromRotation(0, it.yBodyRot);
                near.setPos(it.position().add(ahead.scale(1.6)));
                far.setPos(it.position().add(ahead.scale(2.9)));
                for (LivingEntity one : List.of(near, far)) ((Mob) one).setTarget(it);
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().is(BogDistiller.LADLE), "It never ends"))
            .thenExecute(() -> t.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() == far.getMaxHealth(), "It has hit the wrong one: " + near.getHealth() + ", " + far.getHealth()))
            .thenSucceed();
    }

    /** Whoever steps aside when it begins to foam has come to no harm. */
    private static void aside(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(foams(t), "They do not touch"))
            .thenExecute(() -> guest.setPos(guest.position().add(0, 0, 4)))
            .thenWaitUntil(() -> t.assertFalse(foams(t), "It foams forever"))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(!it.isLaden() && guest.getHealth() == guest.getMaxHealth() && !guest.hasEffect(Distilled.EFFECT), "It gets the guest all the same"))
            .thenSucceed();
    }

    /** One flask alone lies there, dries up, and nothing has happened. */
    private static void one(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 3, 2, 7);
        it.setNoAi(true);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        BogDraught[] flask = new BogDraught[1];
        t.startSequence()
            .thenExecute(() -> {
                flask[0] = new BogDraught(t.getLevel(), it, true, it.position().add(0, 2, 0), guest.position());
                t.getLevel().addFreshEntity(flask[0]);
            })
            .thenWaitUntil(() -> t.assertTrue(flask[0].lies(), "It does not come down"))
            .thenWaitUntil(() -> t.assertTrue(puddles(t).isEmpty(), "It never dries up"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && guest.getActiveEffects().isEmpty(), "It does harm"))
            .thenSucceed();
    }

    private static net.minecraft.gametest.framework.GameTestSequence laden(GameTestHelper t, BogDistiller it, LivingEntity guest) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.isLaden() && guest.hasEffect(Distilled.EFFECT), "It does not get anything"));
    }

    /** A friend gets behind it: one blow, and all of it is back. */
    private static void glass(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 4, 2, 7);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        IronGolem friend = t.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 12));
        laden(t, it, guest)
            .thenExecute(() -> {
                Vec3 back = it.position().add(Vec3.directionFromRotation(0, it.yBodyRot).scale(-1.8));
                friend.setPos(back);
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(friend), 1);
                t.assertTrue(!it.isLaden() && it.acts().is(BogDistiller.SPILL) && !guest.hasEffect(Distilled.EFFECT), "It keeps it: " + it.acts().now());
            })
            .thenSucceed();
    }

    /** From the front it takes three. */
    private static void front(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 4, 2, 7);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        Runnable blow = () -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(guest), 1);
        laden(t, it, guest)
            .thenExecute(blow).thenIdle(21).thenExecute(blow)
            .thenExecute(() -> t.assertTrue(it.isLaden() && guest.hasEffect(Distilled.EFFECT), "The glass is too thin"))
            .thenIdle(21).thenExecute(blow)
            .thenExecute(() -> t.assertTrue(!it.isLaden() && !guest.hasEffect(Distilled.EFFECT), "The glass does not break"))
            .thenSucceed();
    }

    /** When it dies or is gone everything goes back, and nothing is left lying about. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 4, 2, 7);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        BogDistiller[] next = new BogDistiller[1];
        laden(t, it, guest)
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1000);
                t.assertFalse(guest.hasEffect(Distilled.EFFECT), "It takes it along when it dies");
                guest.removeAllEffects();
                guest.setHealth(guest.getMaxHealth());
                next[0] = still(t, 4, 2, 7);
            })
            .thenWaitUntil(() -> t.assertTrue(next[0].onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, next[0], guest))
            .thenWaitUntil(() -> t.assertTrue(foams(t), "They do not touch"))
            .thenExecute(() -> next[0].discard())
            .thenIdle(BogDraught.FUSE + 5)
            .thenExecute(() -> t.assertTrue(puddles(t).isEmpty() && guest.getHealth() == guest.getMaxHealth() && !guest.hasEffect(Distilled.EFFECT), "Its flasks go on without it"))
            .thenSucceed();
    }

    /** Stay close to it, and it gets its own medicine. */
    private static void own(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 6, 2, 7);
        LivingEntity guest = guest(t, 7.9, 2, 7.5);
        t.onEachTick(() -> { if (!it.acts().is(BogDistiller.BOIL)) guest.setHealth(guest.getMaxHealth()); });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(BogDistiller.BOIL), "It does not stand in it"))
            .thenExecute(() -> t.assertTrue(it.getHealth() <= it.getMaxHealth() - BogDistiller.ITS_OWN + 0.5F && !it.isLaden() && !guest.hasEffect(Distilled.EFFECT), "It does not mind: " + it.getHealth()))
            .thenSucceed();
    }

    /** Somebody digs away what two of them foam on. Nothing goes up. */
    private static void noGround(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BogDistiller it = still(t, 2, 2, 2);
        it.setNoAi(true);
        LivingEntity guest = guest(t, 8, 2, 8.9);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(guest.onGround(), "They hang in the air"))
            .thenExecute(() -> { for (int k = 0; k < 2; k++) t.getLevel().addFreshEntity(new BogDraught(t.getLevel(), it, k == 0, it.position().add(0, 2, 0), t.absoluteVec(new Vec3(7.5 + k, 2, 7.5)))); })
            .thenWaitUntil(() -> t.assertTrue(foams(t), "They do not touch"))
            .thenExecute(() -> { for (int x = 7; x <= 8; x++) t.setBlock(new BlockPos(x, 1, 7), Blocks.AIR); })
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(foams(t), "They foam in the air"))
            .thenIdle(BogDraught.FUSE)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && !it.isLaden() && puddles(t).isEmpty(), "They go up all the same"))
            .thenSucceed();
    }

    /** What is thrown over an edge is gone; on a step each piece lies where there is ground. */
    private static void edge(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) for (int y = 7; y <= 8; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);          // away with the lid
        for (int x = 1; x <= 7; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        BogDistiller it = still(t, 3, 6, 7);
        it.setNoAi(true);
        BogDraught[] flask = new BogDraught[2];
        t.startSequence()
            .thenExecute(() -> {
                flask[0] = new BogDraught(t.getLevel(), it, true, it.position().add(0, 0.8, 0), t.absoluteVec(new Vec3(9.5, 6, 7.5)));
                flask[1] = new BogDraught(t.getLevel(), it, false, it.position().add(0, 0.8, 0), t.absoluteVec(new Vec3(7.5, 6, 7.5)));
                for (BogDraught one : flask) t.getLevel().addFreshEntity(one);
            })
            .thenIdle(BogDraught.FLIGHT + 8)
            .thenExecute(() -> {
                t.assertTrue(flask[0].isRemoved(), "There is a puddle in the air");
                t.assertTrue(flask[1].lies() && Math.abs(flask[1].getY() - t.absolutePos(new BlockPos(0, 6, 0)).getY()) < 0.01, "The other one does not lie on the edge: " + flask[1].state() + ", " + flask[1].getRemovalReason() + ", " + t.relativeVec(flask[1].position()));
                t.assertTrue(BogDraught.top(t.getLevel(), flask[1].position().add(1, 0, 0), 1.05, 1.05) == null, "It hangs over the edge");
            })
            .thenSucceed();
    }
}

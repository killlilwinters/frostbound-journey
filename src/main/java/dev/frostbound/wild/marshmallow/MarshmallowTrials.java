package dev.frostbound.wild.marshmallow;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.sweet.SweetItems;
import dev.frostbound.wild.WildTests;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/marshmallow_snowdrifts.py as well. */
public final class MarshmallowTrials {
    private static final BlockPos FIRE = new BlockPos(9, 2, 7);

    private MarshmallowTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_marshmallow_bear", () -> MarshmallowTrials::bear);
        tests.register("wild_marshmallow_bear_no_fire", () -> MarshmallowTrials::noFire);
        tests.register("wild_marshmallow_bear_goes_out", () -> MarshmallowTrials::goesOut);
        tests.register("wild_marshmallow_bear_guest", () -> MarshmallowTrials::guest);
        tests.register("wild_marshmallow_bear_guest_hurt", () -> MarshmallowTrials::guestHurt);
        tests.register("wild_marshmallow_tale_grows", () -> MarshmallowTrials::grows);
        tests.register("wild_marshmallow_tale_light", () -> MarshmallowTrials::light);
        tests.register("wild_marshmallow_tale_catches", () -> MarshmallowTrials::catches);
        tests.register("wild_marshmallow_tale_torch", () -> MarshmallowTrials::torch);
        tests.register("wild_marshmallow_tale_seen", () -> MarshmallowTrials::seen);
        tests.register("wild_marshmallow_tale_friend", () -> MarshmallowTrials::friend);
        tests.register("wild_marshmallow_tale_let_go", () -> MarshmallowTrials::letGo);
        tests.register("wild_marshmallow_tale_step", () -> MarshmallowTrials::step);
        tests.register("wild_marshmallow_bear_offer_goes_out", () -> MarshmallowTrials::offerGoesOut);
        tests.register("wild_marshmallow_tale_dug", () -> MarshmallowTrials::taleDug);
        tests.register("wild_marshmallow_tale_too_late", () -> MarshmallowTrials::tooLate);
    }

    // ------------------------------------------------------------------------- the bear
    /** A fire that burns, and a wall between it and the bear. */
    private static MallowBear camp(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.setBlock(FIRE, Blocks.CAMPFIRE);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        MallowBear bear = t.spawn(MarshmallowLife.MALLOW_BEAR.get(), new BlockPos(3, 2, 7));
        bear.setPersistenceRequired();
        return bear;
    }

    private static int items(GameTestHelper t, Item what) {
        return t.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(what)).mapToInt(ItemStack::getCount).sum();
    }

    /** Round the wall, down before the fire with the nose to it, and through the whole of it; and it is only a campfire afterward. */
    private static void bear(GameTestHelper t) {
        MallowBear bear = camp(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bear.onGround() && bear.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.SIT), "It never arrives: " + t.relativeVec(bear.position())))
            .thenExecute(() -> {
                double off = Math.abs(bear.position().subtract(t.absoluteVec(Vec3.atBottomCenterOf(FIRE))).horizontalDistance() - MallowBear.AWAY);
                t.assertTrue(off < 0.36, "It sits down beside its place and has to slide there: " + off);
            })
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.TOAST), "It sits there and does nothing: " + bear.acts().now()))
            .thenExecute(() -> {
                Vec3 fire = t.absoluteVec(Vec3.atBottomCenterOf(FIRE)), at = bear.position(), ahead = Vec3.directionFromRotation(0, bear.yBodyRot);
                t.assertTrue(Math.abs(at.subtract(fire).horizontalDistance() - MallowBear.AWAY) < 0.08, "It sits " + at.subtract(fire).horizontalDistance() + " from the fire");
                t.assertTrue(fire.subtract(at).multiply(1, 0, 1).normalize().dot(ahead) > 0.995, "It does not look at the fire");
            })
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.ALIGHT), "It does not catch fire"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.BLOW), "It does not blow"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.EAT), "It does not eat it"))
            .thenWaitUntil(() -> t.assertTrue(!bear.acts().busy(), "It never gets up"))
            .thenExecute(() -> t.assertTrue(MallowBear.burns(t.getLevel(), t.absolutePos(FIRE)) && bear.getHealth() == bear.getMaxHealth(), "Not everything is as it was"))
            .thenSucceed();
    }

    /** A campfire that does not burn is no campfire. */
    private static void noFire(GameTestHelper t) {
        MallowBear bear = camp(t);
        t.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bear.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(bear.perform(t.getLevel()), "It sits down before a fire that does not burn"))
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(bear.acts().busy() || bear.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody puts the fire out: it gets up. */
    private static void goesOut(GameTestHelper t) {
        MallowBear bear = camp(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(bear.onGround() && bear.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.TOAST), "It never begins"))
            .thenExecute(() -> t.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.UP), "It toasts over a cold fire: " + bear.acts().now()))
            .thenWaitUntil(() -> t.assertFalse(bear.acts().busy(), "It never gets up"))
            .thenSucceed();
    }

    private static MallowBear brought(GameTestHelper t) {
        MallowBear bear = camp(t);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(5, y, z), Blocks.AIR);
        return bear;
    }

    private static boolean give(GameTestHelper t, MallowBear bear) {
        if (!bear.onGround()) return false;
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SweetItems.MARSHMALLOW.get()));
        bear.mobInteract(player, InteractionHand.MAIN_HAND);
        return bear.hasGuest() && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
    }

    /** What somebody has brought comes back golden, and not black. */
    private static void guest(GameTestHelper t) {
        MallowBear bear = brought(t);
        boolean[] black = {false};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(give(t, bear), "It does not know what a marshmallow is for"))
            .thenWaitUntil(() -> {
                black[0] |= bear.acts().is(MallowBear.TOAST);
                t.assertTrue(bear.acts().is(MallowBear.OFFER), "It does not give it away: " + bear.acts().now());
            })
            .thenWaitUntil(() -> t.assertTrue(items(t, SweetItems.TOASTED_MARSHMALLOW_SKEWER.get()) == 1, "There is no skewer"))
            .thenWaitUntil(() -> t.assertFalse(bear.acts().busy(), "It never gets up"))
            .thenExecute(() -> t.assertTrue(!black[0] && !bear.hasGuest() && items(t, SweetItems.MARSHMALLOW.get()) == 0 && bear.isPersistenceRequired(), "It has burned it, or given it back twice"))
            .thenSucceed();
    }

    /** It is hurt over it: then the marshmallow is given back as it was. */
    private static void guestHurt(GameTestHelper t) {
        MallowBear bear = brought(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(give(t, bear), "It does not know what a marshmallow is for"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.TEND), "It never begins"))
            .thenExecute(() -> bear.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenWaitUntil(() -> t.assertTrue(items(t, SweetItems.MARSHMALLOW.get()) == 1 && !bear.hasGuest(), "The marshmallow is gone"))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(items(t, SweetItems.TOASTED_MARSHMALLOW_SKEWER.get()) == 0, "It has given two things for one"))
            .thenSucceed();
    }

    /** The fire goes out when it is about to give it away: then they have their marshmallow again, once, and as it was. */
    private static void offerGoesOut(GameTestHelper t) {
        MallowBear bear = brought(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(give(t, bear), "It does not know what a marshmallow is for"))
            .thenWaitUntil(() -> t.assertTrue(bear.acts().is(MallowBear.OFFER), "It never gets that far"))
            .thenExecute(() -> t.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)))
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(bear.acts().is(MallowBear.OFFER), "It does not notice"))
            .thenWaitUntil(() -> t.assertFalse(bear.acts().busy() || bear.hasGuest(), "It keeps it"))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(items(t, SweetItems.MARSHMALLOW.get()) == 1 && items(t, SweetItems.TOASTED_MARSHMALLOW_SKEWER.get()) == 0, "There are " + items(t, SweetItems.MARSHMALLOW.get()) + " white ones"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the tale
    /** Nobody from outside looks in here, and no light falls in. */
    private static void room(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int k = 1; k <= 13; k++) for (int y = 2; y <= 7; y++) {
            t.setBlock(new BlockPos(k, y, 1), Blocks.STONE);
            t.setBlock(new BlockPos(k, y, 13), Blocks.STONE);
            t.setBlock(new BlockPos(1, y, k), Blocks.STONE);
            t.setBlock(new BlockPos(13, y, k), Blocks.STONE);
        }
    }

    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static TallTale tale(GameTestHelper t, Vec3 at, float size) {
        TallTale tale = t.spawn(MarshmallowLife.TALL_TALE.get(), at);
        tale.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
        tale.targetSelector.removeAllGoals(goal -> true);
        tale.size(size);
        return tale;
    }

    private static boolean begins(GameTestHelper t, TallTale tale, Villager one) {
        tale.setTarget(one);
        return tale.acts().busy() || tale.onGround() && one.onGround() && t.getLevel().getSkyDarken() > 4 && tale.perform(t.getLevel());
    }

    /** Nobody looks: it gets taller and taller, and its body with it, but not through a ceiling. */
    private static void grows(GameTestHelper t) {
        room(t);
        for (int x = 2; x <= 5; x++) for (int z = 2; z <= 5; z++) t.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
        TallTale free = tale(t, new Vec3(10, 2, 10), 0.2F), under = tale(t, new Vec3(3.5, 2, 3.5), 0.2F);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(free.size() > 0.98F && free.getBbHeight() > 4, "It is no taller than " + free.getBbHeight() + " blocks"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(under.getBbHeight() > 2 && under.getBbHeight() <= 3.05 && under.isAlive() && under.getHealth() == under.getMaxHealth(), "Under a ceiling of three blocks it is " + under.getBbHeight() + " tall"))
            .thenSucceed();
    }

    /** Where the light of a torch begins, the arms end. */
    private static void light(GameTestHelper t) {
        room(t);
        t.setBlock(new BlockPos(12, 2, 8), Blocks.TORCH);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(t.getLevel().getBrightness(LightLayer.BLOCK, t.absolutePos(new BlockPos(11, 2, 7))) > 10, "There is no light"))
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.arms() != null && tale.arms().atLight(), "The arms do not come to the edge of the light: " + tale.acts().now()))
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(tale.acts().is(TallTale.CREEP) && tale.arms() != null, "It has not waited at the edge: " + tale.acts().now());
                BlockPos tip = BlockPos.containing(tale.arms().tip());
                int there = t.getLevel().getBrightness(LightLayer.BLOCK, tip), next = t.getLevel().getBrightness(LightLayer.BLOCK, tip.east());
                t.assertTrue(there == LongArms.LIGHT - 1 && next == LongArms.LIGHT, "They end where the light is " + there + ", and beside it it is " + next);
            })
            .thenWaitUntil(() -> t.assertFalse(tale.acts().busy(), "It never gives up"))
            .thenWaitUntil(() -> t.assertTrue(t.getEntities(MarshmallowLife.LONG_ARMS.get()).isEmpty(), "The arms still lie there"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "They were hurt in the light"))
            .thenSucceed();
    }

    /** Whoever stands still in the dark is pulled to it, and gets away with their life. */
    private static void catches(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 6.5));
        double[] far = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.held() == one, "It does not get them: " + tale.acts().now() + (tale.arms() == null ? "" : " " + t.relativeVec(tale.arms().tip()))))
            .thenExecute(() -> far[0] = tale.distanceTo(one))
            .thenWaitUntil(() -> t.assertTrue(tale.acts().is(TallTale.OVER), "It does not pull them all the way: " + tale.acts().now() + " at " + tale.distanceTo(one)))
            .thenExecute(() -> t.assertTrue(far[0] > 6 && tale.distanceTo(one) < 3.4 && tale.held() == null, "From " + far[0] + " to " + tale.distanceTo(one)))
            .thenWaitUntil(() -> t.assertTrue(one.hasEffect(MobEffects.DARKNESS), "It is not dark"))
            .thenExecute(() -> {
                tale.setTarget(null);
                t.assertTrue(one.isAlive() && one.getMaxHealth() - one.getHealth() <= 8, "They have " + one.getHealth() + " left");
            })
            .thenSucceed();
    }

    /** A torch where the arms lie. */
    private static void torch(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.arms() != null && tale.arms().length() > 2, "The arms do not come: " + tale.acts().now()))
            .thenExecute(() -> {
                double from = tale.arms().points().getFirst().distanceTo(tale.position());
                t.assertTrue(Math.abs(from - 1.1) < 0.05, "The shadow does not begin at its hands: " + from);
                t.setBlock(new BlockPos(7, 2, 9), Blocks.TORCH);
                WildTests.shines(t, new BlockPos(6, 2, 8));
            })
            .thenWaitUntil(() -> t.assertTrue(tale.acts().is(TallTale.BURNT) && tale.size() < 0.7F && tale.arms() == null, "The light does nothing to it: " + tale.acts().now() + " " + tale.size()))
            .thenExecute(() -> {
                float before = tale.getHealth();
                tale.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 4);
                t.assertTrue(before - tale.getHealth() > 5.9F, "It is as tough as ever: " + (before - tale.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(t.getEntities(MarshmallowLife.LONG_ARMS.get()).isEmpty(), "The arms still lie there"))
            .thenExecute(() -> t.assertTrue(one.getMaxHealth() - one.getHealth() <= 1 && !one.hasEffect(MobEffects.DARKNESS), "They were hurt all the same: " + one.getHealth()))       // light takes its time: a grasp, but no more
            .thenSucceed();
    }

    /** Eyes on it: it does not come nearer, it shrinks, and then it runs. */
    private static void seen(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(7.5, 2, 7.5), 1);
        ServerPlayer player = CitadelTests.fighter(t, t.absoluteVec(new Vec3(11.5, 2, 7.5)));
        Vec3 at = tale.position();
        t.startSequence()
            .thenExecute(() -> tale.setTarget(player))
            .thenWaitUntil(() -> {
                player.lookAt(EntityAnchorArgument.Anchor.EYES, tale.position().add(0, tale.getBbHeight() * 0.6, 0));
                t.assertTrue(tale.size() < 0.45F, "It is still " + tale.size());
            })
            .thenExecute(() -> t.assertTrue(tale.position().distanceTo(at) < 2.5, "It has come nearer while somebody looked: " + tale.position().distanceTo(at)))
            .thenWaitUntil(() -> {
                player.lookAt(EntityAnchorArgument.Anchor.EYES, tale.position().add(0, tale.getBbHeight() * 0.6, 0));
                t.assertTrue(tale.position().distanceTo(at) > 1.5 && tale.size() < 0.4F, "It does not run");
            })
            .thenExecute(() -> CitadelTests.leave(player))
            .thenSucceed();
    }

    /** Somebody is caught, and somebody else looks at it. */
    private static void friend(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 0.8F);
        Villager one = person(t, new Vec3(11, 2, 7.5));
        ServerPlayer[] player = {null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.held() == one, "It does not get them: " + tale.acts().now()))
            .thenExecute(() -> {
                player[0] = CitadelTests.fighter(t, t.absoluteVec(new Vec3(7.5, 2, 11.5)));
                player[0].lookAt(EntityAnchorArgument.Anchor.EYES, tale.position().add(0, 1.4, 0));
            })
            .thenWaitUntil(() -> t.assertTrue(tale.held() == null, "It holds on"))
            .thenExecute(() -> {
                boolean pulled = tale.acts().is(TallTale.OVER);
                CitadelTests.leave(player[0]);
                t.assertFalse(pulled, "It has pulled them all the way");
            })
            .thenSucceed();
    }

    /** It dies while it has somebody. */
    private static void letGo(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.held() == one, "It does not get them: " + tale.acts().now()))
            .thenIdle(5)
            .thenExecute(() -> tale.kill(t.getLevel()))
            .thenWaitUntil(() -> t.assertTrue(t.getEntities(MarshmallowLife.LONG_ARMS.get()).isEmpty(), "The arms still lie there"))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(one.isAlive() && one.onGround() && one.getDeltaMovement().horizontalDistance() < 0.02, "They are still pulled"))
            .thenSucceed();
    }

    /** Somebody is held, and the ground between them and it is dug away. Nobody is pulled into the hole. */
    private static void taleDug(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.held() == one, "It does not get them: " + tale.acts().now()))
            .thenExecute(() -> {
                Vec3 at = tale.arms().points().get(tale.arms().points().size() / 2);
                t.getLevel().setBlockAndUpdate(BlockPos.containing(at.x, at.y - 0.02, at.z), Blocks.AIR.defaultBlockState());
            })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(tale.held() == null && !tale.acts().is(TallTale.HOLD), "It holds on: " + tale.acts().now());
                tale.setTarget(null);
            })
            .thenWaitUntil(() -> t.assertTrue(t.getEntities(MarshmallowLife.LONG_ARMS.get()).isEmpty(), "The arms still lie there"))
            .thenExecute(() -> t.assertTrue(one.isAlive() && one.onGround() && one.getY() > t.absoluteVec(new Vec3(0, 1.9, 0)).y, "They have fallen into it"))
            .thenSucceed();
    }

    /** Whoever it was after is dead: it reaches for nobody else. */
    private static void tooLate(GameTestHelper t) {
        room(t);
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 2, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.arms() != null && tale.arms().length() > 1.5, "The arms do not come: " + tale.acts().now()))
            .thenExecute(() -> one.kill(t.getLevel()))
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(tale.acts().busy(), "It goes on: " + tale.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(t.getEntities(MarshmallowLife.LONG_ARMS.get()).isEmpty(), "The arms still lie there"))
            .thenSucceed();
    }

    /** Up a step and down again the arms lie on the ground; where it goes down farther they end. */
    private static void step(GameTestHelper t) {
        room(t);
        for (int z = 2; z <= 12; z++) {
            t.setBlock(new BlockPos(5, 2, z), Blocks.SNOW_BLOCK);
            t.setBlock(new BlockPos(6, 2, z), Blocks.STONE_SLAB);
            for (int x = 10; x <= 12; x++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
        TallTale tale = tale(t, new Vec3(3.5, 2, 7.5), 1);
        Villager one = person(t, new Vec3(11.5, 5, 7.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, tale, one), "It does not begin"))
            .thenWaitUntil(() -> t.assertTrue(tale.arms() != null && tale.arms().length() > 5, "The arms do not get over the step: " + tale.acts().now()))
            .thenIdle(10)
            .thenExecute(() -> {
                double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
                boolean block = false, slab = false;
                for (Vec3 p : tale.arms().points()) {
                    double x = t.relativeVec(p).x, high = p.y - floor, want = x >= 5 && x < 6 ? 1 : x >= 6 && x < 7 ? 0.5 : 0;
                    t.assertTrue(Math.abs(high - want) < 0.01, "At " + x + " the arm lies " + high + " high");
                    block |= want == 1;
                    slab |= want == 0.5;
                }
                t.assertTrue(block && slab && t.relativeVec(tale.arms().tip()).x < 10, "They have gone through a wall");
            })
            .thenWaitUntil(() -> t.assertFalse(tale.acts().busy(), "It never gives up"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "It reaches through walls"))
            .thenSucceed();
    }
}

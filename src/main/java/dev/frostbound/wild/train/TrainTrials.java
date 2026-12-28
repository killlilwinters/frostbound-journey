package dev.frostbound.wild.train;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModItems;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/toy_train_alpine_pass.py as well. */
public final class TrainTrials {
    private static final Vec3 MAN = new Vec3(6.5, 2, 5.5), VICTIM = new Vec3(11.5, 2, 8.5);

    private TrainTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_train_dog_finds", () -> TrainTrials::finds);
        tests.register("wild_train_dog_warm", () -> TrainTrials::warm);
        tests.register("wild_train_dog_digs", () -> TrainTrials::digs);
        tests.register("wild_train_dog_hurt", () -> TrainTrials::hurt);
        tests.register("wild_train_dog_mugs", () -> TrainTrials::mugs);
        tests.register("wild_train_switch_hits", () -> TrainTrials::hits);
        tests.register("wild_train_switch_dodged", () -> TrainTrials::dodged);
        tests.register("wild_train_switch_thrown", () -> TrainTrials::thrown);
        tests.register("wild_train_switch_ground", () -> TrainTrials::ground);
        tests.register("wild_train_dog_scent", () -> TrainTrials::scent);
        tests.register("wild_train_switch_wall", () -> TrainTrials::wall);
        tests.register("wild_train_switch_dies", () -> TrainTrials::dies);
        tests.register("wild_train_switch_pain", () -> TrainTrials::pain);
        tests.register("wild_train_dog_kicked", () -> TrainTrials::kicked);
        tests.register("wild_train_dog_no_snow", () -> TrainTrials::noSnow);
        tests.register("wild_train_dog_scent_hurt", () -> TrainTrials::scentHurt);
        tests.register("wild_train_dog_too_late", () -> TrainTrials::tooLate);
        tests.register("wild_train_switch_dug", () -> TrainTrials::dug);
        tests.register("wild_train_switch_blocked", () -> TrainTrials::blocked);
    }

    // ------------------------------------------------------------------------- the dog
    private static KegDog dog(GameTestHelper t, BlockPos at) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        KegDog dog = t.spawn(TrainLife.KEG_DOG.get(), at);
        dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        return dog;
    }

    private static List<ItemStack> lies(GameTestHelper t) { return t.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList(); }

    private static ServerPlayer lost(GameTestHelper t, Vec3 at, float warmth) {
        ServerPlayer player = CitadelTests.fighter(t, t.absoluteVec(at));
        WarmthManager.set(player, warmth);
        return player;
    }

    /** Round a wall, down beside them, cocoa out of the keg; and it stays until they are warm. */
    private static void finds(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(2, 2, 7));
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        ServerPlayer player = lost(t, new Vec3(10.5, 2, 7.5), 5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.LIE) || dog.acts().is(KegDog.GIVE), "It does not come: " + t.relativeVec(dog.position()) + ", they have " + WarmthManager.get(player)))
            .thenExecute(() -> t.assertTrue(dog.distanceTo(player) < 1.8 && dog.charge() == player, "It lies down " + dog.distanceTo(player) + " blocks away"))
            .thenWaitUntil(() -> t.assertTrue(dog.mugs() == KegDog.MUGS - 1 && (player.getInventory().hasAnyMatching(s -> s.is(ModItems.HOT_COCOA_MUG)) || lies(t).stream().anyMatch(s -> s.is(ModItems.HOT_COCOA_MUG))), "There is no cocoa"))
            .thenWaitUntil(() -> t.assertTrue(WarmthManager.get(player) > 40, "They are no warmer than " + WarmthManager.get(player)))
            .thenExecute(() -> WarmthManager.set(player, 90))
            .thenWaitUntil(() -> t.assertTrue(dog.charge() == null && !dog.acts().busy(), "It does not get up"))
            .thenExecute(() -> CitadelTests.leave(player))
            .thenSucceed();
    }

    /** Whoever is warm is left alone. */
    private static void warm(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(3, 2, 7));
        ServerPlayer player = lost(t, new Vec3(10.5, 2, 7.5), 90);
        t.startSequence()
            .thenExecuteFor(60, () -> {
                WarmthManager.set(player, 90);
                t.assertTrue(dog.charge() == null, "It has smelled somebody who is not cold");
            })
            .thenExecute(() -> CitadelTests.leave(player))
            .thenSucceed();
    }

    /** Sniff, dig, in with the head, and out with something; and in the end that lies on the snow, and the snow is as it was. */
    private static void digs(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.onGround() && dog.perform(t.getLevel()), "It finds no snow"))
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.DIG), "It never digs: " + dog.acts().now()))
            .thenWaitUntil(() -> t.assertFalse(dog.getMainHandItem().isEmpty(), "It finds nothing"))
            .thenWaitUntil(() -> t.assertTrue(lies(t).size() == 1 && dog.getMainHandItem().isEmpty(), "It does not put it down"))
            .thenWaitUntil(() -> t.assertFalse(dog.acts().busy(), "It sits there for good"))
            .thenExecute(() -> {
                for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.assertBlockPresent(Blocks.SNOW_BLOCK, new BlockPos(x, 1, z));
                t.assertTrue(lies(t).size() == 1, "There are " + lies(t).size() + " things now");
            })
            .thenSucceed();
    }

    /** With its nose down and not straight ahead; once it stands and asks the wind; and it begins to dig where the scent ends. */
    private static void scent(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(3, 2, 3));
        Vec3 from = t.absoluteVec(new Vec3(3.5, 2, 3.5)), to = t.absoluteVec(new Vec3(10.5, 2, 9.5)), line = to.subtract(from).normalize();
        double[] aside = {0, 0};
        boolean[] stood = {false};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.onGround() && dog.scent().follow(t.getLevel(), to, () -> dog.acts().start(KegDog.SNIFF)), "There is no way to wind"))
            .thenWaitUntil(() -> {
                Vec3 off = dog.position().subtract(from);
                double side = off.x * line.z - off.z * line.x;
                aside[0] = Math.min(aside[0], side);
                aside[1] = Math.max(aside[1], side);
                stood[0] |= dog.acts().is(KegDog.WIND);
                t.assertTrue(dog.acts().is(KegDog.SNIFF), "It is not there: " + t.relativeVec(dog.position()) + " " + dog.acts().now());
            })
            .thenExecute(() -> {
                t.assertTrue(aside[1] > 0.7 && aside[0] < -0.7, "It goes straight: " + aside[0] + " to " + aside[1]);
                t.assertTrue(stood[0], "It never asks the wind");
                t.assertTrue(dog.position().distanceTo(to) < 1, "It stops " + dog.position().distanceTo(to) + " blocks away");
            })
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.DIG), "It does not dig"))
            .thenSucceed();
    }

    /** Hurt with it in its mouth, it lets go of it. */
    private static void hurt(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.onGround() && dog.perform(t.getLevel()), "It finds no snow"))
            .thenWaitUntil(() -> t.assertFalse(dog.getMainHandItem().isEmpty(), "It finds nothing"))
            .thenExecute(() -> dog.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenWaitUntil(() -> t.assertTrue(lies(t).size() == 1 && dog.getMainHandItem().isEmpty(), "It is gone"))
            .thenSucceed();
    }

    private static boolean lies(KegDog dog) { return dog.acts().is(KegDog.LIE) || dog.acts().is(KegDog.GIVE) || dog.acts().is(KegDog.WARM); }

    /** Whoever does not want it there strikes it, and it does not come back for more. */
    private static void kicked(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(4, 2, 7));
        ServerPlayer player = lost(t, new Vec3(9.5, 2, 7.5), 5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.GIVE) || dog.acts().is(KegDog.WARM), "It does not come"))
            .thenExecute(() -> {
                dog.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(player), 1);
                t.assertTrue(dog.charge() == null && !dog.acts().busy(), "It does not mind");
            })
            .thenExecuteFor(160, () -> t.assertTrue(dog.charge() == null && !lies(dog), "It comes back"))
            .thenExecute(() -> CitadelTests.leave(player))
            .thenSucceed();
    }

    /** They do not live to be warm. It does not lie beside nobody. */
    private static void tooLate(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(4, 2, 7));
        ServerPlayer player = lost(t, new Vec3(9.5, 2, 7.5), 5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.WARM), "It does not come"))
            .thenExecute(() -> player.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(dog.charge() == null && !lies(dog), "It lies there for nobody: " + dog.acts().now()))
            .thenExecute(() -> CitadelTests.leave(player))
            .thenSucceed();
    }

    /** It digs, and there is no snow any more. */
    private static void noSnow(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.onGround() && dog.perform(t.getLevel()), "It finds no snow"))
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.DIG), "It never digs: " + dog.acts().now()))
            .thenExecute(() -> WildTests.floor(t, Blocks.STONE))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(!dog.acts().busy() && dog.getMainHandItem().isEmpty(), "It digs in stone: " + dog.acts().now()))
            .thenSucceed();
    }

    /** Hurt while it stands there and asks the wind: it has lost the scent for good. */
    private static void scentHurt(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(3, 2, 3));
        Vec3 to = t.absoluteVec(new Vec3(10.5, 2, 9.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(dog.onGround() && dog.scent().follow(t.getLevel(), to, () -> dog.acts().start(KegDog.SNIFF)), "There is no way to wind"))
            .thenWaitUntil(() -> t.assertTrue(dog.acts().is(KegDog.WIND), "It never asks the wind"))
            .thenExecute(() -> dog.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenExecuteFor(60, () -> t.assertTrue(!dog.scent().on() && !dog.acts().busy(), "It goes on: " + dog.acts().now()))
            .thenSucceed();
    }

    /** Three a day. */
    private static void mugs(GameTestHelper t) {
        KegDog dog = dog(t, new BlockPos(7, 2, 7));
        ServerPlayer player = lost(t, new Vec3(9.5, 2, 7.5), 90);
        t.startSequence()
            .thenIdle(25)
            .thenExecute(() -> {
                int all = 0;
                for (int k = 0; k < 6; k++) if (dog.pour(t.getLevel(), player)) all++;
                CitadelTests.leave(player);
                t.assertTrue(all == KegDog.MUGS && dog.mugs() == 0, "It has given " + all);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the switchman
    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    private static TheSwitchman man(GameTestHelper t) {
        TheSwitchman man = t.spawn(TrainLife.THE_SWITCHMAN.get(), MAN);
        man.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal || goal instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal);
        man.targetSelector.removeAllGoals(goal -> true);
        return man;
    }

    private static boolean begins(GameTestHelper t, TheSwitchman man, LivingEntity one) {
        man.setTarget(one);
        return man.acts().busy() || man.errand().busy() || man.onGround() && one.onGround() && man.perform(t.getLevel());
    }

    private static boolean slow(LivingEntity one) { return one.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(m -> m.id().getPath().equals("frozen_to_the_rails")); }

    private static void nothingLeft(GameTestHelper t, LivingEntity one) {
        t.assertTrue(t.getEntities(TrainLife.ICE_TRACK.get()).isEmpty() && t.getEntities(TrainLife.SWITCH_LEVER.get()).isEmpty() && t.getEntities(TrainLife.PALE_ENGINE.get()).isEmpty() && t.getEntities(TrainLife.PALE_WAGON.get()).isEmpty(), "Something is still there");
        t.assertFalse(slow(one), "They still freeze to rails that are gone");
    }

    /** Rails to whoever stands still, a train on them, and it takes them along a little and lets them go. */
    private static void hits(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM.add(-1, 0, 0));
        double[] at = {0};
        Vec3[] stood = {Vec3.ZERO};
        List<PaleTrain> train = new ArrayList<>();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.track() != null && man.track().holds(one) && slow(one), "The rails do not get to them: " + man.acts().now() + " " + (man.track() == null ? "" : man.track().blocks(IceTrack.OUT).stream().map(p -> t.relativePos(p).toShortString()).toList())))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WHISTLE), "He does not whistle"))
            .thenExecute(() -> at[0] = one.position().x + one.position().z)
            .thenWaitUntil(() -> t.assertTrue(one.getHealth() < one.getMaxHealth(), "No train comes: " + man.acts().now()))
            .thenExecute(() -> train.addAll(man.train()))
            .thenWaitUntil(() -> t.assertTrue(train.getFirst().stands(), "It never brakes"))
            .thenExecute(() -> stood[0] = train.getLast().position())
            .thenIdle(6)
            .thenExecute(() -> {
                t.assertTrue(train.size() == 3 && train.stream().allMatch(car -> car.isAlive() && car.stands() && car.there() > 0.9F), "It is gone as soon as it stands");
                t.assertTrue(train.getLast().position().equals(stood[0]), "The last wagon rolls on");
                t.assertTrue(train.stream().noneMatch(car -> car.getBoundingBox().intersects(one.getBoundingBox())), "They stand inside the train");
            })
            .thenWaitUntil(() -> nothingLeft(t, one))
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertTrue(one.isAlive() && one.getMaxHealth() - one.getHealth() <= 8, "They have " + one.getHealth() + " left");
                t.assertTrue(Math.abs(one.position().x + one.position().z - at[0]) > 0.5 && one.onGround() && one.getDeltaMovement().horizontalDistance() < 0.05, "It has not taken them along, or not let go");
            })
            .thenWaitUntil(() -> t.assertFalse(man.acts().busy(), "He does not take his lever again"))
            .thenSucceed();
    }

    /** Two steps to the side are enough. */
    private static void dodged(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WAIT), "He sends no train: " + man.acts().now()))
            .thenExecute(() -> {
                List<BlockPos> all = man.track().blocks(IceTrack.OUT);
                for (BlockPos p : BlockPos.betweenClosed(t.absolutePos(new BlockPos(2, 2, 2)), t.absolutePos(new BlockPos(12, 2, 12)))) {
                    if (all.stream().allMatch(q -> q.distSqr(p) >= 4) && man.track().blocks(IceTrack.TRUNK).stream().allMatch(q -> q.distSqr(p) >= 4) && man.blockPosition().distSqr(p) > 9) {
                        one.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                        return;
                    }
                }
                t.fail("There is no place without rails");
            })
            .thenWaitUntil(() -> nothingLeft(t, one))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth() && man.getHealth() == man.getMaxHealth(), "Somebody was hurt all the same"))
            .thenSucceed();
    }

    /** The lever is thrown: it comes for him. */
    private static void thrown(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WHISTLE) && man.lever() != null, "He does not whistle: " + man.acts().now()))
            .thenExecute(() -> {
                SwitchLever lever = man.lever();
                t.assertFalse(lever.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(man), 1), "He throws it himself");
                t.assertTrue(lever.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(one), 1) && lever.thrown() && man.track().set(), "It does not move");
            })
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.STRUCK) && man.getHealth() < man.getMaxHealth() - 5, "It does not get him: " + man.acts().now() + " " + man.getHealth()))
            .thenWaitUntil(() -> nothingLeft(t, one))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "It has taken both ways"))
            .thenWaitUntil(() -> t.assertFalse(man.acts().busy(), "He lies there for good"))
            .thenSucceed();
    }

    /** Up a step: every block of rails lies on the ground, and at a corner it is level. */
    private static void ground(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 9; x <= 13; x++) for (int z = 1; z <= 13; z++) t.setBlock(new BlockPos(x, 2, z), Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM.add(0, 1, 0));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WAIT), "He sends no train: " + man.acts().now()))
            .thenExecute(() -> {
                boolean up = false;
                List<IceTrack.Cell> way = man.track().way(IceTrack.OUT);
                for (int k = 0; k < way.size(); k++) {
                    IceTrack.Cell c = way.get(k);
                    BlockPos p = t.relativePos(c.pos());
                    t.assertTrue(p.getY() == (p.getX() >= 9 ? 3 : 2), "There are rails at " + p.toShortString());
                    t.assertTrue(!c.bends() || c.from() == c.to(), "A corner that is not level at " + p.toShortString());
                    if (k > 0) t.assertTrue(Math.abs(way.get(k - 1).to() - c.from()) < 0.01 && way.get(k - 1).on(1).distanceTo(c.on(0)) < 0.01, "The rails do not join at " + p.toShortString());
                    up |= c.to() > c.from();
                }
                t.assertTrue(up, "They do not go up");
            })
            .thenWaitUntil(() -> t.assertTrue(one.getHealth() < one.getMaxHealth(), "The train does not get up there"))
            .thenWaitUntil(() -> nothingLeft(t, one))
            .thenSucceed();
    }

    /** Between walls there is no room for a railway, and he does not begin. */
    private static void wall(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 13; x++) for (int z = 1; z <= 13; z++) if (x < 5 || x > 9 || z < 4 || z > 8) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        TheSwitchman man = man(t);
        Villager one = person(t, new Vec3(9.5, 2, 8.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(man.onGround() && one.onGround(), "They hang in the air"))
            .thenExecuteFor(20, () -> {
                man.setTarget(one);
                t.assertFalse(man.perform(t.getLevel()) || man.acts().busy(), "He lays rails through a wall");
            })
            .thenSucceed();
    }

    /** He dies in the middle of it. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WAIT) && slow(one), "He sends no train: " + man.acts().now()))
            .thenIdle(6)
            .thenExecute(() -> man.kill(t.getLevel()))
            .thenIdle(20)
            .thenExecute(() -> {
                nothingLeft(t, one);
                t.assertTrue(one.getHealth() == one.getMaxHealth(), "The train has come all the same");
            })
            .thenSucceed();
    }

    /** The ground under the last of the rails is dug away. */
    private static void dug(GameTestHelper t) { broken(t, false); }

    /** Somebody puts a stone on them. */
    private static void blocked(GameTestHelper t) { broken(t, true); }

    private static void broken(GameTestHelper t, boolean stone) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.WAIT) && slow(one), "He sends no train: " + man.acts().now()))
            .thenExecute(() -> {
                BlockPos last = man.track().blocks(IceTrack.OUT).getLast();
                t.getLevel().setBlockAndUpdate(stone ? last : last.below(), (stone ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            })
            .thenIdle(10)
            .thenExecute(() -> {
                t.assertFalse(man.acts().busy(), "He waits for a train that cannot come: " + man.acts().now());
                man.setTarget(null);
            })
            .thenIdle(20)
            .thenExecute(() -> {
                nothingLeft(t, one);
                t.assertTrue(one.getHealth() == one.getMaxHealth(), "The train has come all the same");
            })
            .thenSucceed();
    }

    /** Whoever hits him hard enough does not have to wait for the train. */
    private static void pain(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheSwitchman man = man(t);
        Villager one = person(t, VICTIM);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(begins(t, man, one), "There is no room for rails"))
            .thenWaitUntil(() -> t.assertTrue(man.acts().is(TheSwitchman.SIGNAL), "He never begins: " + man.acts().now()))
            .thenExecute(() -> man.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 12))
            .thenExecute(() -> t.assertFalse(man.acts().busy(), "He goes on: " + man.acts().now()))
            .thenIdle(20)
            .thenExecute(() -> nothingLeft(t, one))
            .thenSucceed();
    }
}

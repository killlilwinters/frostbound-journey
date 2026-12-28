package dev.frostbound.wild.observatory;

import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/astral_observatory_peaks.py as well. */
public final class ObservatoryTrials {
    private ObservatoryTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_observatory_row", () -> ObservatoryTrials::row);
        tests.register("wild_observatory_row_no_way", () -> ObservatoryTrials::rowNoWay);
        tests.register("wild_observatory_row_frightened", () -> ObservatoryTrials::rowFrightened);
        tests.register("wild_observatory_orbit_flings", () -> ObservatoryTrials::orbitFlings);
        tests.register("wild_observatory_orbit_behind", () -> ObservatoryTrials::orbitBehind);
        tests.register("wild_observatory_orbit_jammed", () -> ObservatoryTrials::orbitJammed);
        tests.register("wild_observatory_orbit_cliff", () -> ObservatoryTrials::orbitCliff);
        tests.register("wild_observatory_orbit_dies", () -> ObservatoryTrials::orbitDies);
        tests.register("wild_observatory_row_view_gone", () -> ObservatoryTrials::rowViewGone);
        tests.register("wild_observatory_orbit_ground_gone", () -> ObservatoryTrials::orbitGroundGone);
        tests.register("wild_observatory_orbit_prey_gone", () -> ObservatoryTrials::orbitPreyGone);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the marmots
    private static StargazingMarmot marmot(GameTestHelper t, int x, int z) { return t.spawn(ObservatoryLife.STARGAZING_MARMOT.get(), new BlockPos(x, 2, z)); }

    /** Three of them, one behind a wall. They sit side by side, look the same way, the star goes out, one whistles, and all are gone; and all come up again. */
    private static void row(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 9; z <= 14; z++) t.setBlock(new BlockPos(10, 2, z), Blocks.STONE);
        List<StargazingMarmot> three = List.of(marmot(t, 5, 6), marmot(t, 8, 8), marmot(t, 12, 12));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(three.stream().allMatch(Entity::onGround), "They hang in the air"))
            .thenWaitUntil(() -> t.assertTrue(three.getFirst().perform(t.getLevel()), "They find no place"))
            .thenExecute(() -> t.assertTrue(three.getFirst().row() != null && three.getFirst().row().all.size() == 3, "One is not coming"))
            .thenWaitUntil(() -> t.assertTrue(three.getFirst().row() != null && three.getFirst().row().watching(), "They never begin"))
            .thenIdle(30)
            .thenExecute(() -> {
                float yaw = three.getFirst().getYRot();
                for (StargazingMarmot m : three) {
                    t.assertTrue(m.acts().is(StargazingMarmot.GAZE) && Math.abs(m.getYRot() - yaw) < 0.1, "One of them looks elsewhere");
                    t.assertTrue(three.stream().anyMatch(o -> o != m && o.distanceTo(m) < 0.95 && o.distanceTo(m) > 0.75), "One of them sits alone");
                }
                t.assertTrue(all(t, WatchedStar.class).size() == 1, "There is no star");
            })
            .thenWaitUntil(() -> t.assertTrue(three.stream().anyMatch(m -> m.acts().is(StargazingMarmot.WHISTLE)), "Nobody whistles"))
            .thenExecute(() -> t.assertTrue(three.stream().allMatch(m -> m.row() == null || m.row().star() == null || m.row().star().isOut()), "The star is still there"))
            .thenWaitUntil(() -> t.assertTrue(three.stream().anyMatch(m -> m.acts().is(StargazingMarmot.ALONE)), "Everybody has noticed"))
            .thenWaitUntil(() -> t.assertTrue(three.stream().anyMatch(m -> m.acts().is(StargazingMarmot.UNDER)), "Nobody dives"))
            .thenWaitUntil(() -> t.assertTrue(three.stream().noneMatch(m -> m.row() != null || m.acts().busy()), "They stay under"))
            .thenExecute(() -> {
                t.assertTrue(all(t, StargazingMarmot.class).size() == 3 && all(t, WatchedStar.class).isEmpty(), "There are " + all(t, StargazingMarmot.class).size() + " of them now");
                for (StargazingMarmot m : three) t.assertTrue(m.isAlive() && m.isPickable() && m.getHealth() == m.getMaxHealth() && t.getLevel().noCollision(m, m.getBoundingBox().deflate(0.02)), "One has come up in the wrong place");
            })
            .thenSucceed();
    }

    /** One is behind glass. The other two do without it. And if there is only one that can come there is no row. */
    private static void rowNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 11; x <= 13; x++) for (int z = 11; z <= 13; z++) for (int y = 2; y <= 5; y++) if (x != 12 || z != 12) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        StargazingMarmot one = marmot(t, 5, 5), locked = marmot(t, 12, 12);
        StargazingMarmot[] other = new StargazingMarmot[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround() && locked.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                t.assertFalse(one.perform(t.getLevel()), "It sits down with one that cannot come");
                t.assertTrue(one.row() == null && locked.row() == null && !one.errand().busy(), "It sets out all the same");
                other[0] = marmot(t, 7, 7);
            })
            .thenWaitUntil(() -> t.assertTrue(other[0].onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(one.perform(t.getLevel()), "The two find no place"))
            .thenExecute(() -> t.assertTrue(one.row() != null && one.row() == other[0].row() && locked.row() == null && one.row().all.size() == 2, "That is not the row of the two"))
            .thenSucceed();
    }

    /** One is hurt while they look up. The others are gone at once, and the star with them. */
    private static void rowFrightened(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        List<StargazingMarmot> three = List.of(marmot(t, 5, 6), marmot(t, 8, 8), marmot(t, 6, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(three.stream().allMatch(Entity::onGround), "They hang in the air"))
            .thenWaitUntil(() -> t.assertTrue(three.getFirst().perform(t.getLevel()), "They find no place"))
            .thenWaitUntil(() -> t.assertTrue(three.getFirst().row() != null && three.getFirst().row().watching(), "They never begin"))
            .thenIdle(20)
            .thenExecute(() -> {
                three.getFirst().hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(three.getFirst().row() == null && !three.getFirst().acts().busy(), "It goes on looking");
            })
            .thenWaitUntil(() -> t.assertTrue(three.get(1).acts().is(StargazingMarmot.UNDER) || three.get(2).acts().is(StargazingMarmot.UNDER), "The others stay"))
            .thenWaitUntil(() -> t.assertTrue(three.stream().noneMatch(m -> m.row() != null || m.acts().busy()) && all(t, WatchedStar.class).isEmpty(), "They stay under, or the star stays"))
            .thenExecute(() -> t.assertTrue(all(t, StargazingMarmot.class).size() == 3, "One is missing"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the orrery
    /** Somebody who really is moved: nobody at the other end of a player's connection does what the server says. */
    private static LivingEntity guest(GameTestHelper t, double x, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(0, 2, 0));
        guest.setNoAi(false);
        guest.setPos(t.absoluteVec(new Vec3(x, 2, z)));
        return guest;
    }

    private static TheOrrery orrery(GameTestHelper t) { return t.spawn(ObservatoryLife.THE_ORRERY.get(), new BlockPos(7, 2, 7)); }

    private static void begin(GameTestHelper t, TheOrrery it, LivingEntity guest) {
        it.setTarget(guest);
        t.assertTrue(it.acts().is(TheOrrery.WIND) || it.perform(t.getLevel()), "It does not wind up");
    }

    private static ItemEntity thing(GameTestHelper t, double x, double z) {
        Vec3 at = t.absoluteVec(new Vec3(x, 2, z));
        ItemEntity one = new ItemEntity(t.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND, 3), 0, 0, 0);
        t.getLevel().addFreshEntity(one);
        return one;
    }

    /** Round it goes, once at least, and out. It hurts, but not much; and what has lain on the ground is still there afterward, neither less nor more. */
    private static void orbitFlings(GameTestHelper t) {
        for (int x = -7; x <= 21; x++) for (int z = -7; z <= 21; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);          // ground as far as anybody can be thrown: nobody is thrown where there is none
        TheOrrery it = orrery(t);
        LivingEntity guest = guest(t, 10.5, 7.5);
        ItemEntity thing = thing(t, 7.5, 10);
        double[] turned = new double[2];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround() && thing.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT), "It does not begin"))
            .thenExecute(() -> turned[1] = angle(it, guest))
            .thenExecuteFor(66, () -> {
                double now = angle(it, guest), step = Math.IEEEremainder(now - turned[1], Math.PI * 2);
                turned[0] += step;
                turned[1] = now;
                double high = guest.getY() - it.getY();
                if (it.acts().gone() < 40) t.assertTrue(high < 0.13, "It hangs in the air already, " + high);
                else if (it.acts().gone() > 64) t.assertTrue(high > 0.25, "It never loses the ground, " + high);
            })
            .thenExecute(() -> {
                t.assertTrue(turned[0] > Math.PI * 1.5, "It has gone round only " + turned[0]);
                t.assertTrue(guest.getHealth() == guest.getMaxHealth() && guest.distanceTo(it) < 5.6, "It has lost it, " + guest.distanceTo(it) + " away");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.FLING) && it.acts().gone() > 12, "It never lets go"))
            .thenExecute(() -> {
                float lost = guest.getMaxHealth() - guest.getHealth();
                t.assertTrue(lost > 2 && lost <= 4 && guest.distanceTo(it) > 5, "It has taken " + lost + ", and thrown it " + guest.distanceTo(it));
                List<ItemEntity> left = all(t, ItemEntity.class);
                t.assertTrue(left.size() == 1 && left.getFirst() == thing && thing.getItem().is(Items.DIAMOND) && thing.getItem().getCount() == 3, "The diamonds: " + left);
            })
            .thenSucceed();
    }

    private static double angle(Entity it, Entity other) { return Math.atan2(other.getZ() - it.getZ(), other.getX() - it.getX()); }

    /** Behind something solid nothing happens to anybody. */
    private static void orbitBehind(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 6; z <= 8; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(9, y, z), Blocks.STONE);
        TheOrrery it = orrery(t);
        LivingEntity guest = guest(t, 10.7, 7.5);
        guest.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 400, 9));
        Vec3[] was = new Vec3[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                was[0] = guest.position();
                begin(t, it, guest);
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.FLING) && it.acts().gone() > 5, "It does not get that far"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && guest.position().distanceTo(was[0]) < 0.6, "It reaches through the wall: " + guest.position().distanceTo(was[0])))
            .thenSucceed();
    }

    /** An arrow against the turn finds its way into the middle, and that is that. */
    private static void orbitJammed(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheOrrery it = orrery(t);
        LivingEntity guest = guest(t, 10.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && it.acts().gone() > 30, "It does not begin"))
            .thenExecute(() -> shoot(t, it, -1))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.JAMMED), "It goes on turning"))
            .thenExecute(() -> t.assertTrue(it.getHealth() < it.getMaxHealth() && guest.getHealth() == guest.getMaxHealth(), "The arrow has not hit it, or the guest has paid for it"))
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && guest.onGround() && all(t, Arrow.class).isEmpty(), "Not everything has come to rest"))
            .thenSucceed();
    }

    /** With the turn, or against it, past the middle. */
    private static Arrow shoot(GameTestHelper t, TheOrrery it, int way) {
        Vec3 from = it.position().add(-6, 1.2, -3 * way);
        Arrow arrow = new Arrow(t.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(1.6, 0, 0);
        t.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    /** On the top of a tower. Nobody is thrown down from it, and whoever falls down all the same gets up again. An arrow that flies with the turn is kept. */
    private static void orbitCliff(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 4; x <= 10; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) if (x < 4 || x > 10 || z < 4 || z > 10) for (int y = 0; y < 2; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        TheOrrery it = t.spawn(ObservatoryLife.THE_ORRERY.get(), new BlockPos(7, 5, 7));
        LivingEntity guest = guest(t, 7.5, 7.5);
        guest.setPos(t.absoluteVec(new Vec3(10.2, 5, 7.5)));
        Arrow[] arrow = new Arrow[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && it.acts().gone() > 40, "It does not begin"))
            .thenExecute(() -> arrow[0] = shoot(t, it, 1))
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && !arrow[0].isRemoved() && arrow[0].distanceTo(it) < 5, "The arrow does not go round"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.FLING), "It never lets go"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(guest.getY() > t.absolutePos(new BlockPos(0, 4, 0)).getY() && guest.position().subtract(it.position()).horizontalDistance() < 5 && guest.getMaxHealth() - guest.getHealth() <= 4,
                "It has thrown somebody off the tower: " + t.relativeVec(guest.position()) + ", health " + guest.getHealth()))
            .thenExecute(() -> {
                guest.setHealth(guest.getMaxHealth());
                guest.causeFallDamage(20, 1, t.getLevel().damageSources().fall());
                t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It has let somebody fall");
            })
            .thenSucceed();
    }

    /** It dies while everything goes round. Then everything lies there. */
    private static void orbitDies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheOrrery it = orrery(t);
        LivingEntity guest = guest(t, 10.5, 7.5);
        ItemEntity thing = thing(t, 7.5, 10);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && it.acts().gone() > 50, "It does not begin"))
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 1000))
            .thenIdle(30)
            .thenExecute(() -> {
                t.assertTrue(!it.isAlive() && guest.onGround() && guest.getHealth() == guest.getMaxHealth() && guest.getDeltaMovement().horizontalDistance() < 0.2, "It goes on without it");
                t.assertTrue(all(t, ItemEntity.class).stream().filter(i -> i.getItem().is(Items.DIAMOND)).mapToInt(i -> i.getItem().getCount()).sum() == 3 && !thing.isRemoved(), "The diamonds are gone");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- what they take is taken away
    /** Somebody builds something before the nose of one of two. It gets up, the other one does not sit there alone, and the star goes out. */
    private static void rowViewGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        List<StargazingMarmot> two = List.of(marmot(t, 5, 6), marmot(t, 8, 8));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(two.stream().allMatch(Entity::onGround), "They hang in the air"))
            .thenWaitUntil(() -> t.assertTrue(two.getFirst().perform(t.getLevel()), "They find no place"))
            .thenWaitUntil(() -> t.assertTrue(two.getFirst().row() != null && two.getFirst().row().watching(), "They never begin"))
            .thenIdle(20)
            .thenExecute(() -> {
                StargazingMarmot one = two.getFirst();
                t.getLevel().setBlockAndUpdate(BlockPos.containing(one.position().add(0, 0.9, 0).add(Vec3.directionFromRotation(-34, one.getYRot()).scale(2.1))), Blocks.STONE.defaultBlockState());
            })
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(two.stream().allMatch(m -> m.row() == null && !m.acts().busy()), "They look at a stone"))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(all(t, WatchedStar.class).isEmpty(), "The star is still there"))
            .thenSucceed();
    }

    /** The ground round it is dug away while it turns. */
    private static void orbitGroundGone(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
        TheOrrery it = t.spawn(ObservatoryLife.THE_ORRERY.get(), new BlockPos(7, 5, 7));
        LivingEntity guest = guest(t, 7.5, 7.5);
        guest.setPos(t.absoluteVec(new Vec3(10.2, 5, 7.5)));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && it.acts().gone() > 10, "It does not begin"))
            .thenExecute(() -> { for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) if (x < 6 || x > 8 || z < 6 || z > 8) t.setBlock(new BlockPos(x, 4, z), Blocks.AIR); })
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(it.acts().is(TheOrrery.ORBIT), "It turns people round over nothing"))
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It has let somebody fall"))
            .thenSucceed();
    }

    /** Nobody is there any more to go round it. */
    private static void orbitPreyGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TheOrrery it = orrery(t);
        it.targetSelector.removeAllGoals(goal -> true);
        LivingEntity guest = guest(t, 10.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> begin(t, it, guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheOrrery.ORBIT) && it.acts().gone() > 10, "It does not begin"))
            .thenExecute(guest::discard)
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "It turns for nobody"))
            .thenSucceed();
    }
}

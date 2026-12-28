package dev.frostbound.wild.parish;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.keeper.HeadstoneBlock;
import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/hushed_parish.py as well. */
public final class ParishTrials {
    private ParishTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_parish_crow_grave", () -> ParishTrials::grave);
        tests.register("wild_parish_crow_nods", () -> ParishTrials::nods);
        tests.register("wild_parish_crow_no_grave", () -> ParishTrials::noGrave);
        tests.register("wild_parish_crow_hurt", () -> ParishTrials::hurt);
        tests.register("wild_parish_crow_stone_gone", () -> ParishTrials::stoneGone);
        tests.register("wild_parish_crow_stone_gone_early", () -> ParishTrials::stoneGoneEarly);
        tests.register("wild_parish_crow_gift_gone", () -> ParishTrials::giftGone);
        tests.register("wild_parish_crow_nods_to_nobody", () -> ParishTrials::nodsToNobody);
        tests.register("wild_parish_pall_nobody", () -> ParishTrials::nobody);
        tests.register("wild_parish_pall_danger", () -> ParishTrials::danger);
        tests.register("wild_parish_pall_holds", () -> ParishTrials::holds);
        tests.register("wild_parish_pall_misses", () -> ParishTrials::misses);
        tests.register("wild_parish_pall_crash", () -> ParishTrials::crash);
        tests.register("wild_parish_pall_friend", () -> ParishTrials::friend);
        tests.register("wild_parish_pall_free", () -> ParishTrials::free);
        tests.register("wild_parish_pall_dies", () -> ParishTrials::dies);
        tests.register("wild_parish_pall_fall", () -> ParishTrials::fall);
        tests.register("wild_parish_pall_ledge", () -> ParishTrials::ledge);
        tests.register("wild_parish_pall_round", () -> ParishTrials::round);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the crow
    private static void stone(GameTestHelper t, BlockPos at, boolean old) {
        t.setBlock(at, KeeperBlocks.WEATHERED_HEADSTONE.get().defaultBlockState().setValue(HeadstoneBlock.FACING, Direction.NORTH).setValue(HeadstoneBlock.CARVED, old));
    }

    /** The grave is behind a wall. It finds something, goes there, lays it down before the stone, bows; and the next time today it brings nothing. */
    private static void grave(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 10; x++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        BlockPos at = new BlockPos(4, 2, 11);
        stone(t, at, true);
        stone(t, new BlockPos(3, 2, 2), false);                                                                    // this one is new: nobody lies there
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(4, 2, 3));
        Vec3 stone = t.absoluteVec(new Vec3(4.5, 2, 11.5));
        t.onEachTick(() -> {
            for (var act : List.of(SextonCrow.LAY, SextonCrow.TIDY, SextonCrow.BOW)) if (crow.acts().is(act)) t.assertTrue(crow.distanceToSqr(stone) < 2.1 * 2.1, "It plays its scene on the way");
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crow.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.DIG) || crow.perform(t.getLevel()), "It does not dig"))
            .thenWaitUntil(() -> t.assertTrue(crow.errand().busy() && !crow.getMainHandItem().isEmpty(), "It does not set out with anything"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.LAY), "It does not get there"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.BOW) && crow.acts().gone() > 50, "It does not bow"))
            .thenExecute(() -> {
                List<ItemEntity> gifts = all(t, ItemEntity.class);
                t.assertTrue(gifts.size() == 1 && gifts.getFirst().distanceToSqr(stone) < 1.44, "There are " + gifts.size() + " things");
                t.assertTrue(Math.abs(crow.position().subtract(stone).horizontalDistance() - SextonCrow.BEFORE) < 0.1 && crow.getMainHandItem().isEmpty(), "It bows somewhere else");
            })
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.SHAKE), "The snow stays on its head"))
            .thenWaitUntil(() -> t.assertTrue(!crow.acts().busy(), "It never ends"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.TIDY) || crow.errand().busy() || crow.perform(t.getLevel()), "It does not come again"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.SHAKE), "It does not bow again"))
            .thenExecute(() -> t.assertTrue(all(t, ItemEntity.class).size() <= 1, "It is a mint"))
            .thenSucceed();
    }

    /** Somebody bows together with it. It turns round to them, on its feet, and nods. */
    private static void nods(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        stone(t, new BlockPos(7, 2, 11), true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 5));
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(10.5, 2, 7.5)));
        float[] was = {crow.getYRot()};
        t.onEachTick(() -> {
            float by = Math.abs(Mth.wrapDegrees(crow.getYRot() - was[0]));
            was[0] = crow.getYRot();
            t.assertTrue(!crow.acts().is(SextonCrow.NOD) || by < 35, "It snaps round by " + by);
        });
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.BOW), "It does not bow"))
            .thenExecute(() -> p.setShiftKeyDown(true))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.SHAKE), "The snow stays on its head"))
            .thenExecute(() -> p.setShiftKeyDown(false))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.NOD) && crow.acts().gone() > 10, "It does not nod"))
            .thenExecute(() -> {
                Vec3 to = p.position().subtract(crow.position()).multiply(1, 0, 1).normalize();
                t.assertTrue(to.dot(Vec3.directionFromRotation(0, crow.yBodyRot)) > 0.8, "It nods to somebody else");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void noGrave(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        stone(t, new BlockPos(9, 2, 9), false);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(6, 2, 6));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crow.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.DIG) || crow.perform(t.getLevel()), "It does not dig"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.BURY), "It does not know what to do with it"))
            .thenWaitUntil(() -> t.assertTrue(!crow.acts().busy(), "It never ends"))
            .thenExecute(() -> t.assertTrue(crow.getMainHandItem().isEmpty() && all(t, ItemEntity.class).isEmpty(), "It still has it"))
            .thenSucceed();
    }

    private static GameTestSequence bows(GameTestHelper t, SextonCrow crow) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(crow.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.DIG) || crow.perform(t.getLevel()), "It does not dig"));
    }

    /** On the way there somebody strikes it. What it carried lies in the snow, and there is no scene. */
    private static void hurt(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        stone(t, new BlockPos(7, 2, 12), true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 3));
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.errand().busy(), "It does not set out"))
            .thenIdle(5)
            .thenExecute(() -> crow.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(t.makeMockPlayer(GameType.SURVIVAL)), 1))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(!crow.acts().busy() && !crow.errand().busy() && crow.getMainHandItem().isEmpty() && all(t, ItemEntity.class).size() == 1, "It goes on as if nothing had happened"))
            .thenSucceed();
    }

    private static void stoneGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos at = new BlockPos(7, 2, 10);
        stone(t, at, true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 5));
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.BOW), "It does not bow"))
            .thenExecute(() -> t.setBlock(at, Blocks.AIR))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!crow.acts().busy() && crow.grave() == null, "It bows before nothing"))
            .thenSucceed();
    }

    /** The stone is gone before it gets there: it lets fall what it has brought, and lays nothing down before nothing. */
    private static void stoneGoneEarly(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos at = new BlockPos(7, 2, 12);
        stone(t, at, true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 3));
        t.onEachTick(() -> t.assertTrue(!crow.acts().is(SextonCrow.LAY), "It lays something down before nothing"));
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.errand().busy(), "It does not set out"))
            .thenExecute(() -> t.setBlock(at, Blocks.AIR))
            .thenWaitUntil(() -> t.assertTrue(!crow.errand().busy(), "It never gets there"))
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(!crow.acts().busy() && crow.getMainHandItem().isEmpty() && all(t, ItemEntity.class).size() == 1, "It does not know what to do with it"))
            .thenSucceed();
    }

    /** What it has brought is taken away before it has put it straight. */
    private static void giftGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        stone(t, new BlockPos(7, 2, 10), true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 5));
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.TIDY), "It does not put it straight"))
            .thenExecute(() -> crow.gift().discard())
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!crow.acts().busy() && crow.grave() == null, "It puts nothing straight"))
            .thenSucceed();
    }

    /** Whoever has bowed with it leaves while it nods. */
    private static void nodsToNobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        stone(t, new BlockPos(7, 2, 11), true);
        SextonCrow crow = t.spawn(ParishLife.SEXTON_CROW.get(), new BlockPos(7, 2, 5));
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(10.5, 2, 7.5)));
        bows(t, crow)
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.BOW), "It does not bow"))
            .thenExecute(() -> p.setShiftKeyDown(true))
            .thenWaitUntil(() -> t.assertTrue(crow.acts().is(SextonCrow.NOD), "It does not nod"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!crow.acts().busy(), "It nods to nobody"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the four
    private static LivingEntity guest(GameTestHelper t, double x, double y, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(1, 2, 1));
        guest.setNoAi(false);
        guest.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        guest.setHealth(40);
        guest.setPos(t.absoluteVec(new Vec3(x, y, z)));
        return guest;
    }

    /** They look east, toward where the guest is. In every tick of every test: not one of them stands in a wall or over an edge. */
    private static Pallbearers four(GameTestHelper t, double x, double y, double z) {
        Pallbearers it = t.spawn(ParishLife.PALLBEARERS.get(), new BlockPos(3, (int) y, 7));
        it.setPos(t.absoluteVec(new Vec3(x, y, z)));
        float yaw = Room.toward(t.absoluteVec(new Vec3(0, 0, 0)), t.absoluteVec(new Vec3(1, 0, 0)));
        it.setYRot(yaw);
        it.yBodyRot = it.yHeadRot = yaw;
        t.onEachTick(() -> { if (it.isAlive() && it.onGround() && !it.isDown()) t.assertTrue(it.fits(it.position(), it.getYRot()) == Room.Fit.YES, "They stand in something, or over an edge: " + t.relativeVec(it.position()) + ", " + it.getYRot()); });
        return it;
    }

    private static GameTestSequence tolls(GameTestHelper t, Pallbearers it, LivingEntity guest) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> it.setTarget(guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.KNELL) || it.ready(guest) && it.perform(t.getLevel()), "The bell does not toll"));
    }

    private static boolean held(LivingEntity one) { return Pallbearers.isHeld(one); }

    /** They run into whoever stands there and hold them where they are; and after three seconds they let go. */
    private static void holds(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        Vec3[] at = new Vec3[1];
        int[] ticks = new int[1];
        Vec3[] struck = new Vec3[1];
        double speed = guest.getAttributeValue(Attributes.MOVEMENT_SPEED);
        t.onEachTick(() -> {
            if (struck[0] == null && guest.getHealth() < 40) {                                                     // the coffin has touched them, and not from two steps away; and then they fly a step
                Vec3 ahead = Vec3.directionFromRotation(0, it.getYRot());
                struck[0] = new Vec3(guest.xo, guest.yo, guest.zo);
                double gap = Math.min(struck[0].subtract(it.position()).dot(ahead), guest.position().subtract(it.position()).dot(ahead)) - Pallbearers.FRONT - guest.getBbWidth() / 2;
                t.assertTrue(gap > -0.25 && gap < 0.15, "It strikes from " + gap + " away");
            }
            if (!held(guest)) return;
            ticks[0]++;
            if (at[0] == null) at[0] = guest.position();
            t.assertTrue(guest.position().subtract(at[0]).horizontalDistance() < 0.3, "They drag somebody along");
        });
        tolls(t, it, guest)
            .thenIdle(26)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == 40 && !held(guest), "It comes without a warning"))
            .thenWaitUntil(() -> t.assertTrue(held(guest), "They do not get hold of anybody: " + it.acts().now()))
            .thenExecute(() -> t.assertTrue(guest.getHealth() < 40 && guest.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && all(t, ColdGrasp.class).size() == 1, "There are no hands"))
            .thenExecute(() -> {
                double far = guest.position().subtract(struck[0]).horizontalDistance();
                t.assertTrue(far > 0.4 && far < 1.4, "The coffin has shoved them by " + far);
            })
            .thenWaitUntil(() -> t.assertTrue(!held(guest), "They never let go"))
            .thenExecute(() -> {
                t.assertTrue(ticks[0] > 40 && ticks[0] < 66, "They have held on for " + ticks[0]);
                t.assertTrue(guest.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed || guest.hasEffect(dev.frostbound.registry.ModEffects.CHILLED), "It is still slow");
                t.assertTrue(guest.getHealth() > 28, "It has cost " + (40 - guest.getHealth()));
                t.assertTrue(all(t, ColdGrasp.class).isEmpty(), "The hands are still there");
            })
            .thenSucceed();
    }

    /** The bell has tolled for somebody who is no longer there: they do not run. */
    private static void nobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.onEachTick(() -> t.assertTrue(!it.acts().is(Pallbearers.RAM), "They run at nobody"));
        tolls(t, it, guest)
            .thenExecute(guest::discard)
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!it.acts().busy() && it.track().isEmpty(), "They go on: " + it.acts().now()))
            .thenIdle(40)
            .thenSucceed();
    }

    /** Whoever burns has to get to water. The hands let go. */
    private static void danger(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(held(guest), "They do not get hold of anybody"))
            .thenExecute(() -> guest.setRemainingFireTicks(100))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!held(guest) && all(t, ColdGrasp.class).isEmpty(), "They hold somebody who burns"))
            .thenSucceed();
    }

    /** Aside, as soon as one sees where they are going to run. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 8.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.KNELL) && it.acts().gone() > Pallbearers.FIXED + 2, "They do not get that far"))
            .thenExecute(() -> guest.setPos(guest.position().add(0, 0, 4)))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.CLOSE) || it.acts().is(Pallbearers.CRASH), "They never stop: " + it.acts().now()))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == 40 && !held(guest), "It hurts all the same"))
            .thenSucceed();
    }

    /** There is a wall at the end of it. They run into it, and are easy to strike for a while. */
    private static void crash(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 5; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(11, y, z), Blocks.STONE);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.KNELL) && it.acts().gone() > Pallbearers.FIXED + 2, "They do not get that far"))
            .thenExecute(() -> guest.setPos(guest.position().add(0, 0, 4.5)))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.CRASH), "They do not run into it: " + it.acts().now()))
            .thenIdle(2)
            .thenExecute(() -> {
                float before = it.getHealth();
                it.part(0).hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(t.makeMockPlayer(GameType.SURVIVAL)), 2);
                t.assertTrue(Math.abs(before - it.getHealth() - 3) < 0.1 && guest.getHealth() == 40, "It has cost them " + (before - it.getHealth()));
            })
            .thenSucceed();
    }

    /** One blow of somebody else on the coffin, and the lid is shut. */
    private static void friend(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(held(guest), "They do not get hold of anybody"))
            .thenExecute(() -> {
                it.part(5).hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(t.makeMockPlayer(GameType.SURVIVAL)), 1);
                t.assertTrue(!held(guest) && it.acts().is(Pallbearers.CLOSE) && it.grasps().isEmpty(), "They still hold on");
            })
            .thenSucceed();
    }

    /** Whoever is held strikes four times. */
    private static void free(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(held(guest), "They do not get hold of anybody"))
            .thenExecute(() -> {
                for (int k = 0; k < ColdGrasp.PULLS; k++) {
                    t.assertTrue(held(guest), "One is free after " + k);
                    it.part(1).hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(guest), 1);
                }
                t.assertTrue(!held(guest), "One is never free");
            })
            .thenSucceed();
    }

    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 3.5, 2, 7.5);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(held(guest), "They do not get hold of anybody"))
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 9999);
                t.assertTrue(!it.isAlive() && !held(guest), "Dead hands hold on");
            })
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(it.isRemoved() && all(t, ColdGrasp.class).isEmpty(), "They are still there"))
            .thenSucceed();
    }

    /** One blow is for one of them, however hard it is. With three a corner drags; two let it down; and with the last one it is over. */
    private static void fall(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Pallbearers it = four(t, 6.5, 2, 7.5);
        Player p = t.makeMockPlayer(GameType.SURVIVAL);
        Consumer<Integer> blow = k -> {
            it.damageCooldownTime = 0;
            it.part(k).hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 50);
        };
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                blow.accept(1);
                t.assertTrue(it.standing() == 3 && it.drags() == 1 && !it.isDown() && Math.abs(it.getHealth() - 30) < 0.1, "One blow has left " + it.standing() + " with " + it.getHealth());
            })
            .thenIdle(5)
            .thenExecute(() -> {
                blow.accept(2);
                t.assertTrue(it.standing() == 2 && it.isDown() && it.acts().is(Pallbearers.DROP), "Two of them carry it");
            })
            .thenIdle(40)
            .thenExecute(() -> {
                Vec3 at = it.position();
                it.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.5, 0, 0));
                t.assertTrue(at.distanceTo(it.position()) < 0.01, "They push it through the snow");
                blow.accept(0);
                t.assertTrue(it.isAlive() && it.standing() == 1, "One is left");
                blow.accept(3);
                t.assertFalse(it.isAlive(), "Nobody is left, and it goes on");
            })
            .thenSucceed();
    }

    /** On a small plateau with somebody beyond its edge: they stop there, all of them. */
    private static void ledge(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 8; x++) for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
        t.setBlock(new BlockPos(12, 2, 7), Blocks.STONE);
        t.setBlock(new BlockPos(12, 3, 7), Blocks.STONE);
        t.setBlock(new BlockPos(12, 4, 7), Blocks.STONE);
        Pallbearers it = four(t, 3.5, 5, 7.5);
        LivingEntity guest = guest(t, 12.5, 5, 7.5);
        double top = t.absoluteVec(new Vec3(0, 5, 0)).y;
        t.onEachTick(() -> t.assertTrue(it.getY() > top - 0.1, "They have gone over the edge"));
        tolls(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Pallbearers.CLOSE), "They never stop: " + it.acts().now()))
            .thenIdle(100)
            .thenSucceed();
    }

    /** Something is in the way that is too long to go through. They get round it without a corner of it touching anything. */
    private static void round(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 5; z <= 13; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(7, y, z), Blocks.SPRUCE_LOG);
        Pallbearers it = four(t, 3.5, 2, 9.5);
        LivingEntity guest = guest(t, 11.5, 2, 10.5);
        double wall = t.absoluteVec(new Vec3(7.5, 0, 0)).x, side = Math.signum(t.absoluteVec(new Vec3(9, 0, 0)).x - wall);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenWaitUntil(() -> {
                it.setTarget(guest);
                t.assertTrue((it.getX() - wall) * side > 1, "They do not get round it: " + t.relativeVec(it.position()));
            })
            .thenSucceed();
    }
}

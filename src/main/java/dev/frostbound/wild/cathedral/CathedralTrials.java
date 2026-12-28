package dev.frostbound.wild.cathedral;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/stained_glass_cathedral_glade.py as well. */
public final class CathedralTrials {
    private CathedralTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_cathedral_window", () -> CathedralTrials::window);
        tests.register("wild_cathedral_window_no_room", () -> CathedralTrials::windowNoRoom);
        tests.register("wild_cathedral_window_hurt", () -> CathedralTrials::windowHurt);
        tests.register("wild_cathedral_window_built_in", () -> CathedralTrials::windowBuiltIn);
        tests.register("wild_cathedral_window_partner", () -> CathedralTrials::windowPartner);
        tests.register("wild_cathedral_moth_alone", () -> CathedralTrials::alone);
        tests.register("wild_cathedral_moth_snow_gone", () -> CathedralTrials::snowGone);
        tests.register("wild_cathedral_spout_walls", () -> CathedralTrials::walls);
        tests.register("wild_cathedral_spout_turns", () -> CathedralTrials::turns);
        tests.register("wild_cathedral_spout_misses", () -> CathedralTrials::misses);
        tests.register("wild_cathedral_spout_chokes", () -> CathedralTrials::chokes);
        tests.register("wild_cathedral_spout_dies", () -> CathedralTrials::dies);
        tests.register("wild_cathedral_spout_ledge_gone", () -> CathedralTrials::ledgeGone);
        tests.register("wild_cathedral_spout_nobody", () -> CathedralTrials::nobody);
        tests.register("wild_cathedral_spout_torch", () -> CathedralTrials::torch);
        tests.register("wild_cathedral_spout_ledge", () -> CathedralTrials::ledge);
    }

    // ------------------------------------------------------------------------- the window
    private static ServerPlayer watcher(GameTestHelper t) { return CitadelTests.fighter(t, t.absoluteVec(new Vec3(7.5, 2, 2.5))); }

    private static List<RoseWindowMoth> moths(GameTestHelper t, int many, int z) {
        List<RoseWindowMoth> all = new ArrayList<>();
        for (int k = 0; k < many; k++) all.add(t.spawn(CathedralLife.ROSE_WINDOW_MOTH.get(), new BlockPos(4 + 2 * k, 2, z)));
        return all;
    }

    private static GameTestSequence gathers(GameTestHelper t, List<RoseWindowMoth> all) {
        return t.startSequence().thenIdle(10).thenWaitUntil(() -> t.assertTrue(all.getFirst().window != null || all.getFirst().perform(t.getLevel()), "They find no place for a window"));
    }

    /** They come from behind a wall. Nobody begins before all four are there, who is there waits and does not move, and in the end everybody is let go and the snow is white. */
    private static void window(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 11; x++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
        ServerPlayer p = watcher(t);
        List<RoseWindowMoth> all = moths(t, 4, 12);
        RoseWindow[] w = new RoseWindow[1];
        Vec3[] sat = new Vec3[4];                                                                              // whoever is down first may well flutter off again before the last one is
        t.onEachTick(() -> {
            if (w[0] == null) return;
            for (int k = 0; k < 4; k++) if (all.get(k).window == null && all.get(k).onGround()) sat[k] = all.get(k).position();
            if (all.getFirst().window != w[0]) {
                t.assertTrue(w[0].part() == RoseWindow.Part.LEAVE, "They have given it up at " + w[0].part() + ": " + w[0].moths.stream().map(one -> t.relativeVec(one.position()) + " to " + t.relativeVec(w[0].seat(w[0].moths.indexOf(one)))).toList());
                return;
            }
            int there = 0;
            for (int k = 0; k < 4; k++) if (w[0].moths.get(k).hangs()) {
                there++;
                t.assertTrue(w[0].moths.get(k).position().distanceTo(w[0].seat(k)) < 1.0, "Number " + k + " has strolled off");
                if (w[0].part() != RoseWindow.Part.GATHER) t.assertTrue(w[0].moths.get(k).position().distanceTo(w[0].seat(k)) < 0.08, "Number " + k + " does not fit: " + w[0].moths.get(k).position().distanceTo(w[0].seat(k)));
            }
            t.assertTrue(w[0].part() == RoseWindow.Part.GATHER || there == 4, "They have begun with " + there);
        });
        gathers(t, all)
            .thenExecute(() -> w[0] = all.getFirst().window)
            .thenWaitUntil(() -> t.assertTrue(w[0].part() == RoseWindow.Part.WRONG && w[0].moths.get(3).acts().is(RoseWindowMoth.WRONG), "They do not come together: " + w[0].part()))
            .thenExecute(() -> {
                t.assertTrue(w[0].moths.get(3).acts().is(RoseWindowMoth.WRONG) && w[0].moths.get(0).acts().is(RoseWindowMoth.STARE[0]), "Nobody stares");
                for (RoseWindowMoth one : all) t.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(one.getYRot() - w[0].yaw())) < 0.5F, "One of them looks somewhere else");
            })
            .thenWaitUntil(() -> t.assertTrue(w[0].part() == RoseWindow.Part.SHINE && !w[0].light().on().isEmpty(), "No light falls through it"))
            .thenExecute(() -> {
                for (BlockPos on : w[0].light().on().keySet()) t.assertFalse(t.getLevel().getBlockState(on).is(CathedralBlocks.STAINED_LIGHT_SNOW), "The light is really there");
                t.assertTrue(w[0].light().on().size() > 8, "The light falls on " + w[0].light().on().size());
            })
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(one -> one.window == null && !one.acts().busy()), "It never ends"))
            .thenWaitUntil(() -> {                                                                             // and each goes its own way into the snow
                for (int k = 0; k < 4; k++) {
                    t.assertTrue(sat[k] != null, "One of them stays in the air: " + t.relativeVec(all.get(k).position()));
                    for (int j = 0; j < k; j++) t.assertTrue(sat[k].distanceTo(sat[j]) > 1, "They sit on top of each other: " + sat[k].distanceTo(sat[j]));
                }
            })
            .thenExecute(() -> {
                t.assertTrue(w[0].light().on().isEmpty() && all.stream().noneMatch(one -> one.isNoGravity() && one.hangs()), "Something is left of it");
                t.assertFalse(all.getFirst().perform(t.getLevel()), "They begin again at once");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Under a low roof there is no window. */
    private static void windowNoRoom(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) t.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
        ServerPlayer p = watcher(t);
        List<RoseWindowMoth> all = moths(t, 4, 9);
        t.startSequence().thenIdle(10)
            .thenExecute(() -> { for (int k = 0; k < 3; k++) t.assertFalse(all.getFirst().perform(t.getLevel()), "They think there is room"); })
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(all.stream().noneMatch(one -> one.window != null || one.acts().busy()), "They play it all the same");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** One of them is struck while the light falls: everybody is free at once. */
    private static void windowHurt(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = watcher(t);
        List<RoseWindowMoth> all = moths(t, 4, 9);
        RoseWindow[] w = new RoseWindow[1];
        gathers(t, all)
            .thenExecute(() -> w[0] = all.getFirst().window)
            .thenWaitUntil(() -> t.assertTrue(w[0].part() == RoseWindow.Part.SHINE && !w[0].light().on().isEmpty(), "They do not get that far: " + w[0].part()))
            .thenExecute(() -> {
                all.get(2).hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 1);
                t.assertTrue(all.stream().allMatch(one -> one.window == null && !one.acts().busy() && !one.hangs()), "They hang there as if nothing had happened");
                t.assertTrue(w[0].light().on().isEmpty(), "The light is still there");
            })
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(all.stream().allMatch(one -> one.window == null), "They begin again");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void free(GameTestHelper t, List<RoseWindowMoth> all, RoseWindow w) {
        t.assertTrue(all.stream().allMatch(one -> one.window == null && !one.acts().busy() && !one.hangs()), "They hang there as if nothing had happened");
        t.assertTrue(w.light().on().isEmpty(), "The light is still there");
    }

    /** While the light falls somebody puts a block where the window hangs. */
    private static void windowBuiltIn(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = watcher(t);
        List<RoseWindowMoth> all = moths(t, 4, 9);
        RoseWindow[] w = new RoseWindow[1];
        gathers(t, all)
            .thenExecute(() -> w[0] = all.getFirst().window)
            .thenWaitUntil(() -> t.assertTrue(w[0].part() == RoseWindow.Part.SHINE && !w[0].light().on().isEmpty(), "They do not get that far: " + w[0].part()))
            .thenExecute(() -> t.getLevel().setBlockAndUpdate(BlockPos.containing(w[0].middle().add(Vec3.directionFromRotation(0, w[0].yaw()).scale(1.2))), Blocks.STONE.defaultBlockState()))
            .thenIdle(8)
            .thenExecute(() -> {
                free(t, all, w[0]);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** One of the four is gone while they put it together. */
    private static void windowPartner(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = watcher(t);
        List<RoseWindowMoth> all = moths(t, 4, 9);
        RoseWindow[] w = new RoseWindow[1];
        gathers(t, all)
            .thenExecute(() -> w[0] = all.getFirst().window)
            .thenWaitUntil(() -> t.assertTrue(w[0].part() == RoseWindow.Part.WRONG, "They do not get that far: " + w[0].part()))
            .thenExecute(() -> {
                RoseWindowMoth one = w[0].moths.get(1);
                one.discard();
                all.remove(one);
            })
            .thenIdle(4)
            .thenExecute(() -> {
                free(t, all, w[0]);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Somebody digs away the snow the colored light lies on. */
    private static void snowGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = watcher(t);
        RoseWindowMoth one = moths(t, 1, 9).getFirst();
        t.startSequence().thenIdle(10)
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() || one.acts().busy() || one.perform(t.getLevel()), "It does nothing"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(RoseWindowMoth.FLAKE), "No flake falls"))
            .thenExecute(() -> {
                t.assertTrue(one.light() != null && !one.light().on().isEmpty(), "Nothing colored falls on the snow");
                t.getLevel().setBlockAndUpdate(one.light().on().keySet().iterator().next().below(), Blocks.AIR.defaultBlockState());
            })
            .thenIdle(8)
            .thenExecute(() -> {
                t.assertTrue(!one.acts().busy() && one.light() == null, "The light hangs in the air");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void alone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = watcher(t);
        RoseWindowMoth one = moths(t, 1, 9).getFirst();
        t.startSequence().thenIdle(10)
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() || one.acts().busy() || one.perform(t.getLevel()), "It does nothing"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(RoseWindowMoth.SPREAD), "It does not open its wings"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(RoseWindowMoth.FLAKE), "No flake falls"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy(), "It never ends"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the gargoyle
    private static LivingEntity guest(GameTestHelper t, double x, double y, double z) {
        Mob guest = t.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(1, 2, 1));
        guest.setNoAi(false);
        guest.setPos(t.absoluteVec(new Vec3(x, y, z)));
        return guest;
    }

    /** The lid off the arena: nobody leaps onto a wall that ends right below it. */
    private static void opened(GameTestHelper t) { for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) t.setBlock(new BlockPos(x, 7, z), Blocks.AIR); }

    private static Downspout spout(GameTestHelper t, int x, int y, int z) { return t.spawn(CathedralLife.DOWNSPOUT.get(), new BlockPos(x, y, z)); }

    private static GameTestSequence swells(GameTestHelper t, Downspout it, LivingEntity guest) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> it.setTarget(guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.SWELL) || !it.acts().busy() && it.perform(t.getLevel()), "It does not fill"));
    }

    private static Map<BlockPos, BlockState> all(GameTestHelper t) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (int x = 1; x < 14; x++) for (int y = 1; y < 7; y++) for (int z = 1; z < 14; z++) all.put(new BlockPos(x, y, z), t.getBlockState(new BlockPos(x, y, z)));
        return all;
    }

    private static int ice(GameTestHelper t) { return (int) all(t).values().stream().filter(s -> s.is(Blocks.PACKED_ICE)).count(); }

    /** Round whoever stands there, but not where somebody else stands, not through what others have built, and open in front. It hurts, but only after a good while; and then everything is as it was, the thin snow too. */
    private static void walls(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 8; x <= 12; x++) for (int z = 8; z <= 12; z++) t.setBlock(new BlockPos(x, 2, z), Blocks.SNOW);
        t.setBlock(new BlockPos(9, 2, 9), Blocks.OAK_FENCE);
        Downspout it = spout(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5), friend = guest(t, 11.5, 2, 7.5);
        friend.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 9999, 200));
        Map<BlockPos, BlockState> before = new HashMap<>();
        swells(t, it, guest)
            .thenExecute(() -> before.putAll(all(t)))
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && ice(t) == 0, "It comes without a warning"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.GULP), "It does not swallow"))
            .thenExecute(() -> {
                t.assertTrue(ice(t) >= 8, "There are only " + ice(t) + " blocks of ice");
                t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "The wall hurts");
                for (LivingEntity one : List.of(guest, friend)) t.assertTrue(t.getLevel().noCollision(one), "Somebody stands in the ice");
                t.assertTrue(t.getBlockState(new BlockPos(9, 2, 9)).is(Blocks.OAK_FENCE), "It has gone through a fence");
                for (int y = 2; y <= 3; y++) t.assertFalse(t.getBlockState(new BlockPos(7, y, 7)).is(Blocks.PACKED_ICE), "There is no way out");
            })
            .thenWaitUntil(() -> t.assertTrue(guest.getHealth() < guest.getMaxHealth(), "Nothing comes through the gutter"))
            .thenWaitUntil(() -> t.assertTrue(!it.acts().busy(), "It never stops"))
            .thenExecute(() -> t.assertTrue(guest.isAlive() && guest.getHealth() >= guest.getMaxHealth() - 7 && friend.getHealth() == friend.getMaxHealth(), "It has cost " + (guest.getMaxHealth() - guest.getHealth()) + ", and the friend " + (friend.getMaxHealth() - friend.getHealth())))
            .thenWaitUntil(() -> t.assertTrue(ice(t) == 0, "The ice does not melt"))
            .thenExecute(() -> all(t).forEach((p, s) -> t.assertTrue(s == before.get(p), "At " + p + " there is " + s + " and not " + before.get(p))))
            .thenSucceed();
    }

    /** Somebody stands behind it. It turns round to them on its feet and not from one moment to the next, and has them in front of it when the ring stands still; and the jet draws the wall without a gap. */
    private static void turns(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Downspout it = spout(t, 4, 2, 7);
        LivingEntity guest = guest(t, 10.5, 2, 7.5);
        float[] was = {Float.NaN};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && guest.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                it.setTarget(guest);
                Vec3 away = it.position().subtract(guest.position());
                float yaw = (float) Math.toDegrees(Math.atan2(-away.x, away.z));
                it.setYRot(yaw);
                it.yBodyRot = it.yHeadRot = yaw;
                was[0] = yaw;
                t.assertTrue(it.perform(t.getLevel()), "It does not fill");
                t.onEachTick(() -> {
                    float by = Math.abs(net.minecraft.util.Mth.wrapDegrees(it.getYRot() - was[0]));
                    was[0] = it.getYRot();
                    t.assertTrue(!it.acts().is(Downspout.SWELL) || by < 2 * Downspout.GRINDS + 1, "It snaps round by " + by);
                });
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.SWELL) && it.acts().gone() >= Downspout.FIXED, "It does not get that far"))
            .thenExecute(() -> {
                Vec3 to = guest.position().subtract(it.position()).multiply(1, 0, 1).normalize();
                t.assertTrue(to.dot(Vec3.directionFromRotation(0, it.getYRot())) > 0.99, "It looks past them");
                int leaps = 0;                                                                                     // once it goes back from the one side to the other, and that takes two ticks
                Vec3 last = null;
                for (int k = 1; k < 28; k++) {
                    Vec3 at = Downspout.draws(it.aim(), it.position(), k);
                    if (at != null && last != null && at.subtract(last).horizontalDistance() > 1.2) leaps++;
                    if (at != null) last = at;
                }
                t.assertTrue(last != null && leaps <= 2, "The jet jumps " + leaps + " times");
            })
            .thenSucceed();
    }

    /** Two steps aside as soon as the ring no longer moves. */
    private static void misses(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Downspout it = spout(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        swells(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.SWELL) && it.acts().gone() > Downspout.FIXED, "It does not get that far"))
            .thenExecute(() -> guest.setPos(guest.position().add(0, 0, 3.6)))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.FLUSH), "It does not pour"))
            .thenWaitUntil(() -> t.assertTrue(!it.acts().is(Downspout.FLUSH), "It never stops"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It hurts all the same"))
            .thenSucceed();
    }

    /** A snowball in its throat, thrown by somebody else: it chokes, comes down, and no water comes. */
    private static void chokes(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        opened(t);
        for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(2, y, 7), CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get());
        Downspout it = spout(t, 5, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
        t.startSequence()
            .thenExecute(() -> {
                it.settle(t.getLevel());
                t.assertTrue(it.sits() && !it.fallen() && it.getY() > floor + 2.9, "It does not find its ledge");
                it.setTarget(guest);
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.SWELL) || !it.sits() && !it.acts().busy() && it.perform(t.getLevel()), "It does not fill"))
            .thenIdle(20)
            .thenExecute(() -> {
                t.onEachTick(() -> { if (it.acts().is(Downspout.CHOKE)) t.assertTrue(it.getY() < floor + 3.8, "It leaps into the air because it chokes: " + (it.getY() - floor)); });
                Vec3 mouth = it.position().add(it.getForward().scale(3)).add(0, 0.6, 0);
                Snowball ball = new Snowball(t.getLevel(), mouth.x, mouth.y, mouth.z, new ItemStack(Items.SNOWBALL));
                ball.setOwner(t.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
                Vec3 way = it.position().add(0, 0.6, 0).subtract(mouth).normalize();
                ball.shoot(way.x, way.y, way.z, 1.2F, 0);
                t.getLevel().addFreshEntity(ball);
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.CHOKE), "It swallows the snowball"))
            .thenIdle(30)
            .thenExecute(() -> {
                t.assertTrue(it.getY() < floor + 0.6, "It is still up there: " + (it.getY() - floor));
                float before = it.getHealth();
                it.damageCooldownTime = 0;
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 4);
                t.assertTrue(Math.abs(before - it.getHealth() - 6) < 0.1, "It has cost it " + (before - it.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(!it.acts().is(Downspout.CHOKE), "It chokes for ever"))
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth() && ice(t) == 0, "It has poured all the same"))
            .thenSucceed();
    }

    /** It dies while the wall stands: the ice is gone in the same tick. */
    private static void dies(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Downspout it = spout(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        swells(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.GULP) && ice(t) > 8, "There is no wall"))
            .thenExecute(() -> {
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 9999);
                t.assertTrue(!it.isAlive() && ice(t) == 0, "There are still " + ice(t));
            })
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(guest.getHealth() == guest.getMaxHealth(), "It pours out of a dead one"))
            .thenSucceed();
    }

    /** Somebody breaks the ledge it sits on, when the wall already stands: it comes down, and there is no water and no ice. */
    private static void ledgeGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        opened(t);
        for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(2, y, 7), CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get());
        Downspout it = spout(t, 5, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        t.startSequence()
            .thenExecute(() -> {
                it.settle(t.getLevel());
                it.setTarget(guest);
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.SWELL) || !it.sits() && !it.acts().busy() && it.perform(t.getLevel()), "It does not fill"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.GULP) && ice(t) > 0, "There is no wall"))
            .thenExecute(() -> { for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(2, y, 7), Blocks.AIR); })
            .thenIdle(14)
            .thenExecute(() -> t.assertTrue(!it.acts().busy() && it.aim() == null && ice(t) == 0 && guest.getHealth() == guest.getMaxHealth(), "It goes on while it falls: " + it.acts().now() + ", " + ice(t)))
            .thenSucceed();
    }

    /** Whoever it was after is gone before the wall is done. */
    private static void nobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Downspout it = spout(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        swells(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.GUTTER) && ice(t) > 2, "There is no wall"))
            .thenExecute(guest::discard)
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!it.acts().busy() && it.aim() == null && ice(t) == 0, "It builds for nobody: " + it.acts().now() + ", " + ice(t)))
            .thenSucceed();
    }

    /** Somebody puts a torch beside the wall. */
    private static void torch(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Downspout it = spout(t, 3, 2, 7);
        LivingEntity guest = guest(t, 9.5, 2, 7.5);
        swells(t, it, guest)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.GULP) && t.getBlockState(new BlockPos(11, 2, 7)).is(Blocks.PACKED_ICE), "There is no wall"))
            .thenExecute(() -> t.setBlock(new BlockPos(12, 2, 7), Blocks.TORCH))
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(t.getBlockState(new BlockPos(11, 2, 7)).isAir() && t.getBlockState(new BlockPos(11, 3, 7)).isAir(), "Ice does not mind fire"))
            .thenSucceed();
    }

    /** It finds its ledge, sits there like a stone, wakes when somebody comes, and is a stone again when nobody is there anymore. */
    private static void ledge(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        opened(t);
        for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(2, y, z), CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get());
        Downspout it = spout(t, 5, 2, 7);
        LivingEntity guest = guest(t, 4.5, 2, 7.5);
        double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
        t.startSequence()
            .thenExecute(() -> it.settle(t.getLevel()))
            .thenExecuteFor(60, () -> t.assertTrue(it.sits() && it.getY() > floor + 2.9 && !it.acts().busy(), "It is no stone"))
            .thenExecute(() -> it.setTarget(guest))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.WAKE), "It does not wake"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Downspout.LEAP), "It lets somebody stand right below it"))
            .thenWaitUntil(() -> t.assertTrue(!it.acts().is(Downspout.LEAP) && it.onGround() && it.getY() < floor + 0.6, "It does not come down"))
            .thenExecute(() -> {
                t.assertTrue(it.getHealth() == it.getMaxHealth(), "It has hurt itself");
                guest.discard();
                it.setTarget(null);
            })
            .thenWaitUntil(() -> t.assertTrue(it.sits(), "It goes round for ever"))
            .thenExecute(() -> t.assertTrue(it.getY() > floor + 2.9 && !it.fallen(), "It has not gone up again"))
            .thenSucceed();
    }
}

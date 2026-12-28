package dev.frostbound.wild.pine;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.WildTests;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/frosted_pine_valley.py as well. */
public final class PineTrials {
    private PineTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_pine_roll", () -> PineTrials::roll);
        tests.register("wild_pine_roll_flat", () -> PineTrials::rollFlat);
        tests.register("wild_pine_roll_no_way", () -> PineTrials::rollNoWay);
        tests.register("wild_pine_roll_blocked", () -> PineTrials::rollBlocked);
        tests.register("wild_pine_roll_dug", () -> PineTrials::rollDug);
        tests.register("wild_pine_carol_left", () -> PineTrials::left);
        tests.register("wild_pine_carol_places", () -> PineTrials::places);
        tests.register("wild_pine_carol_near", () -> PineTrials::near);
        tests.register("wild_pine_carol_chord", () -> PineTrials::chord);
        tests.register("wild_pine_carol_cover", () -> PineTrials::cover);
        tests.register("wild_pine_carol_dumb", () -> PineTrials::dumb);
        tests.register("wild_pine_carol_bell", () -> PineTrials::bell);
        tests.register("wild_pine_carol_two", () -> PineTrials::two);
        tests.register("wild_pine_carol_alone", () -> PineTrials::alone);
        tests.register("wild_pine_carol_three_come", () -> PineTrials::threeCome);
    }

    // ------------------------------------------------------------------------- the hedgehog
    /** Three steps down from a small plateau, then level. One can only come up the way one goes down. */
    private static void slope(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 6; x++) for (int z = 5; z <= 9; z++) for (int y = 2; y <= 4 - Math.max(0, x - 3); y++) t.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
    }

    /** From behind a wall to the top, over the edge, down along the steps and not through them, and in the end up again. */
    private static void roll(GameTestHelper t) {
        slope(t);
        for (int z = 4; z <= 13; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(10, y, z), Blocks.STONE);
        FirHedgehog one = t.spawn(PineLife.FIR_HEDGEHOG.get(), new BlockPos(12, 2, 9));
        Vec3[] top = {Vec3.ZERO}, was = {Vec3.ZERO};
        double floor = t.absoluteVec(new Vec3(0, 2, 0)).y;
        t.onEachTick(() -> {
            t.assertFalse(one.acts().is(FirHedgehog.ROLL) && !t.getLevel().noCollision(one), "It rolls through the ground");
            double step = one.position().subtract(was[0]).horizontalDistance();
            was[0] = one.position();
            if (one.acts().is(FirHedgehog.ROLL) && one.acts().gone() > 1) t.assertTrue(step < 0.27, "It shoots off: " + step);
            if (one.acts().is(FirHedgehog.REST) && one.acts().gone() > 1 || one.acts().is(FirHedgehog.NOSE)) t.assertTrue(step < 0.03, "It lies there and still slides: " + step);
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() || one.perform(t.getLevel()), "It finds no slope"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().busy(), "It is still on its way"))
            .thenExecute(() -> {
                top[0] = one.position();
                t.assertTrue(one.acts().is(FirHedgehog.EDGE) && one.getY() > floor + 2.5, "It began " + (one.getY() - floor) + " above the floor");
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.ROLL), "It does not fall"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.NOSE), "It never stops"))
            .thenExecute(() -> {
                t.assertTrue(one.onGround() && Math.abs(one.getY() - floor) < 0.01, "It has come to rest " + (one.getY() - floor) + " above the floor");
                t.assertTrue(one.position().subtract(top[0]).multiply(1, 0, 1).length() > 3.8, "It has not come far: " + one.position().subtract(top[0]));
                t.assertTrue(one.getHealth() == one.getMaxHealth(), "It has hurt itself");
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.AGAIN), "It never gets out"))
            .thenWaitUntil(() -> t.assertTrue(one.getY() > floor + 2.5, "It does not go up again"))
            .thenWaitUntil(() -> t.assertTrue(!one.errand().busy(), "It never gets there"))
            .thenExecute(() -> {
                Vec3 down = t.absoluteVec(new Vec3(1, 0, 0)).subtract(t.absoluteVec(Vec3.ZERO));
                t.assertTrue(Vec3.directionFromRotation(0, one.yBodyRot).dot(down) > 0.8, "It turns its back on the slope");
            })
            .thenSucceed();
    }

    private static void rollFlat(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(9, 2, z), Blocks.SNOW_BLOCK);
        refuses(t, t.spawn(PineLife.FIR_HEDGEHOG.get(), new BlockPos(5, 2, 7)), "One step is no slope");
    }

    private static void rollNoWay(GameTestHelper t) {
        slope(t);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 2; y <= 5; y++) if (dx != 0 || dz != 0) t.setBlock(new BlockPos(11 + dx, y, 7 + dz), Blocks.GLASS);
        refuses(t, t.spawn(PineLife.FIR_HEDGEHOG.get(), new BlockPos(11, 2, 7)), "It thinks it can walk through glass");
    }

    private static void refuses(GameTestHelper t, FirHedgehog one, String fault) {
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(one.perform(t.getLevel()), fault); })
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(one.acts().busy() || one.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody has put a stone in its way in the meantime. It stops there. */
    private static void rollBlocked(GameTestHelper t) {
        slope(t);
        FirHedgehog one = t.spawn(PineLife.FIR_HEDGEHOG.get(), new BlockPos(9, 2, 7));
        double stone = t.absoluteVec(new Vec3(6, 0, 0)).x;
        t.onEachTick(() -> t.assertFalse(one.acts().is(FirHedgehog.ROLL) && !t.getLevel().noCollision(one), "It rolls through the stone"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() || one.perform(t.getLevel()), "It finds no slope"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.TOPPLE), "It does not fall"))
            .thenExecute(() -> { for (int z = 5; z <= 9; z++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE); })
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.NOSE), "It never stops"))
            .thenExecute(() -> t.assertTrue(Math.abs(one.getX() - stone) > 0.3 && one.getHealth() == one.getMaxHealth(), "It is in the stone"))
            .thenWaitUntil(() -> t.assertTrue(!one.acts().busy(), "It never gets out"))
            .thenSucceed();
    }

    /** It still looks down when somebody takes the block from under its feet. */
    private static void rollDug(GameTestHelper t) {
        slope(t);
        FirHedgehog one = t.spawn(PineLife.FIR_HEDGEHOG.get(), new BlockPos(9, 2, 7));
        t.onEachTick(() -> t.assertFalse(one.acts().is(FirHedgehog.TOPPLE), "It rolls down where there is nothing"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(one.errand().busy() || one.perform(t.getLevel()), "It finds no slope"))
            .thenWaitUntil(() -> t.assertTrue(one.acts().is(FirHedgehog.EDGE) && one.acts().gone() > 9, "It does not look down"))
            .thenExecute(() -> t.getLevel().removeBlock(BlockPos.containing(one.run().top()).below(), false))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!one.acts().busy() && one.run() == null, "It looks down from nothing"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the carolers
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(11.5, 2, 7.5)));
        p.removeAllEffects();
        return p;
    }

    /** Here and there, and not in the order in which they sing. */
    private static List<HollowCaroler> choir(GameTestHelper t, int... voices) {
        UUID group = UUID.randomUUID();
        List<HollowCaroler> all = new ArrayList<>();
        for (int voice : voices) {
            HollowCaroler one = t.spawn(PineLife.HOLLOW_CAROLER.get(), new BlockPos(3 + voice % 2 * 2, 2, 11 - voice * 4));
            one.join(group, voice);
            all.add(one);
        }
        return all;
    }

    private static GameTestSequence begins(GameTestHelper t, List<HollowCaroler> all, ServerPlayer p) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(all.stream().allMatch(net.minecraft.world.entity.Entity::onGround), "They hang in the air"))
            .thenExecute(() -> {
                p.setHealth(20);
                all.getFirst().setTarget(p);
            })
            .thenWaitUntil(() -> t.assertTrue(all.getFirst().choir() != null || all.getFirst().perform(t.getLevel()), "They find no place to sing"));    // whoever stands beside somebody slaps first
    }

    private static GameTestSequence sings(GameTestHelper t, List<HollowCaroler> all, ServerPlayer p) {
        return begins(t, all, p).thenWaitUntil(() -> t.assertTrue(all.getFirst().choir() != null && all.getFirst().choir().singing(), "They do not sing"));
    }

    private static void over(GameTestHelper t, List<HollowCaroler> all) { t.assertTrue(all.stream().allMatch(one -> one.choir() == null), "The song never ends"); }

    /** One of them is behind a wall. The others wait until it stands beside them, and only then do they look at the sheet, all at once. */
    private static void places(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        for (int x = 1; x <= 5; x++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        boolean[] seen = new boolean[1];
        t.onEachTick(() -> {                                                                                    // the first tick on which anybody has begun decides
            long begun = all.stream().filter(one -> one.acts().is(HollowCaroler.PAGE)).count();
            if (seen[0] || begun == 0) return;
            seen[0] = true;
            t.assertTrue(begun == 3, "Only " + begun + " of them have begun");
        });
        begins(t, all, p)
            .thenWaitUntil(() -> {
                long begun = all.stream().filter(one -> one.acts().is(HollowCaroler.PAGE)).count();
                t.assertTrue(begun > 0, "They are still on their way: " + all.stream().map(one -> t.relativeVec(one.position()) + (one.acts().busy() ? " waits" : " walks")).toList());
                for (int k = 0; k < 2; k++) t.assertTrue(all.get(k).distanceTo(all.get(k + 1)) < 2.8, "They are " + all.get(k).distanceTo(all.get(k + 1)) + " apart");
            })
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** Whoever stands in the middle of them is no reason not to sing: they take a few steps back first. */
    private static void near(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(new Vec3(5.5, 2, 7.5)));
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        sings(t, all, p)
            .thenExecute(() -> {
                t.assertTrue(all.stream().allMatch(one -> one.distanceTo(p) > 2.5), "They sing into somebody's ear: " + all.stream().map(one -> one.position().subtract(p.position())).toList());
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** One after another, always in the same time; then the chord, on whoever is still standing there. */
    private static void chord(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        long[] since = new long[4];
        t.onEachTick(() -> { for (int k = 0; k < 3; k++) if (since[k] == 0 && all.get(k).acts().is(HollowCaroler.SING)) since[k] = t.getLevel().getGameTime(); });
        t.onEachTick(() -> { if (since[3] == 0 && all.getFirst().acts().is(HollowCaroler.CHORD)) since[3] = t.getLevel().getGameTime(); });
        sings(t, all, p)
            .thenExecute(() -> p.setHealth(20))
            .thenWaitUntil(() -> t.assertTrue(p.getHealth() < 20, "Nothing happens"))
            .thenExecute(() -> {
                long now = t.getLevel().getGameTime();
                t.assertTrue(since[3] > 0 && Math.abs(now - since[3] - Choir.STRUCK) < 3, "They draw breath, and it strikes " + (now - since[3]) + " ticks later");
                t.assertTrue(Math.abs(since[1] - since[0] - Choir.NEXT) < 2 && Math.abs(since[2] - since[1] - Choir.NEXT) < 2 && now - since[0] > 70, "They sing all at once");
                t.assertTrue(p.getHealth() >= 12 && p.getHealth() <= 17, "It has taken " + (20 - p.getHealth()));
                t.assertTrue(p.hasEffect(ModEffects.CHILLED) && p.hasEffect(MobEffects.SLOWNESS), "One feels nothing of it");
            })
            .thenWaitUntil(() -> over(t, all))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** Something solid between them and oneself, up to the last moment. */
    private static void cover(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        sings(t, all, p)
            .thenIdle(60)
            .thenExecute(() -> {
                p.setHealth(20);
                for (int z = 4; z <= 11; z++) for (int y = 2; y <= 5; y++) t.setBlock(new BlockPos(9, y, z), Blocks.STONE);
            })
            .thenWaitUntil(() -> over(t, all))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20 && !p.hasEffect(ModEffects.CHILLED), "One hears it through stone");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** One of them is struck dumb, and it is a song for two. */
    private static void dumb(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        HollowCaroler middle = all.get(1);
        sings(t, all, p)
            .thenIdle(30)
            .thenExecute(() -> {
                p.setHealth(20);
                middle.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 4);
                t.assertTrue(middle.acts().is(HollowCaroler.SILENCED) && middle.choir() == null, "It sings on");
                middle.damageCooldownTime = 0;
                float before = middle.getHealth();
                middle.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 2);
                t.assertTrue(Math.abs(before - middle.getHealth() - 3) < 0.1, "It cost it " + (before - middle.getHealth()));
            })
            .thenWaitUntil(() -> over(t, all))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() < 20 && p.getHealth() >= 16 && !p.hasEffect(MobEffects.SLOWNESS), "Two voices have taken " + (20 - p.getHealth()));
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Two of three are gone in the middle of the song. The last one stops, and does not raise its voice for a chord of one. */
    private static void left(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        HollowCaroler last = all.get(1);
        t.onEachTick(() -> t.assertFalse(last.acts().is(HollowCaroler.CHORD), "It sings the chord alone"));
        sings(t, all, p)
            .thenIdle(30)
            .thenExecute(() -> {
                p.setHealth(20);
                t.assertTrue(last.acts().is(HollowCaroler.SING), "It does not sing yet");
                all.getFirst().discard();
                all.getLast().discard();
            })
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(last.choir() == null && !last.acts().is(HollowCaroler.SING), "It sings on alone"))
            .thenIdle(60)
            .thenExecute(() -> {
                t.assertFalse(p.hasEffect(ModEffects.CHILLED), "The chord came all the same");                 // it may well have come over and slapped somebody
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** All of them lose their place, and the player nothing. The bell hangs where the carolers of the arena next door do not hear it. */
    private static void bell(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 1, 2);
        BlockPos bell = t.absolutePos(new BlockPos(4, 2, 7));
        sings(t, all, p)
            .thenIdle(40)
            .thenExecute(() -> {
                p.setHealth(20);
                t.getLevel().playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.4F, 1);
                t.assertTrue(all.stream().allMatch(one -> one.choir() != null), "A bell somebody has brushed against is enough");
                t.getLevel().playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 1);
                t.assertTrue(all.stream().allMatch(one -> one.choir() == null && one.acts().is(HollowCaroler.SILENCED)), "They do not hear the bell");
            })
            .thenIdle(50)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20, "The chord came all the same");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void two(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 0, 2);
        sings(t, all, p)
            .thenExecute(() -> p.setHealth(20))
            .thenWaitUntil(() -> over(t, all))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() < 20 && p.getHealth() >= 16, "Two voices have taken " + (20 - p.getHealth()));
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** It sings, and nobody answers. That costs nobody anything but itself. */
    private static void alone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t);
        List<HollowCaroler> all = choir(t, 1);
        HollowCaroler one = all.getFirst();
        begins(t, all, p)
            .thenExecute(() -> t.assertTrue(one.acts().is(HollowCaroler.ALONE), "It has company"))
            .thenWaitUntil(() -> t.assertFalse(one.acts().busy(), "It waits for ever"))
            .thenExecute(() -> {
                t.assertTrue(one.getHealth() == one.getMaxHealth() - 4 && p.getHealth() == 20, "It has " + one.getHealth() + ", and the player " + p.getHealth());
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Whoever calls one gets three, with three voices, and none of them stands in anything. */
    private static void threeCome(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        t.spawn(PineLife.HOLLOW_CAROLER.get(), new BlockPos(7, 2, 7), EntitySpawnReason.SPAWN_ITEM_USE);
        t.startSequence().thenIdle(5).thenExecute(() -> {
            var all = t.getLevel().getEntitiesOfClass(HollowCaroler.class, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
            t.assertTrue(all.size() == 3 && all.stream().mapToInt(HollowCaroler::voice).distinct().count() == 3, "There are " + all.size());
            t.assertTrue(all.stream().allMatch(one -> t.getLevel().noCollision(one)), "One of them stands in something");
        }).thenSucceed();
    }
}

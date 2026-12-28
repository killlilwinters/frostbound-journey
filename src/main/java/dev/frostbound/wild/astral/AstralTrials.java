package dev.frostbound.wild.astral;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/midnight_astral_snowfield.py as well. */
public final class AstralTrials {
    private AstralTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_astral_star", () -> AstralTrials::star);
        tests.register("wild_astral_star_no_way", () -> AstralTrials::starNoWay);
        tests.register("wild_astral_star_frightened", () -> AstralTrials::starFrightened);
        tests.register("wild_astral_figure_closes", () -> AstralTrials::closes);
        tests.register("wild_astral_figure_gap", () -> AstralTrials::gap);
        tests.register("wild_astral_figure_star_out", () -> AstralTrials::starOut);
        tests.register("wild_astral_figure_block", () -> AstralTrials::block);
        tests.register("wild_astral_figure_dies", () -> AstralTrials::dies);
        tests.register("wild_astral_star_snow_gone", () -> AstralTrials::starSnowGone);
        tests.register("wild_astral_star_blocked", () -> AstralTrials::starBlocked);
        tests.register("wild_astral_figure_left", () -> AstralTrials::left);
        tests.register("wild_astral_figure_ground_gone", () -> AstralTrials::groundGone);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    // ------------------------------------------------------------------------- the fox
    /** A wall between it and most of the snow. The star comes down, the fox walks there, creeps, jumps, digs, and brings out what is no bigger than a crumb. */
    private static void star(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        CometFox fox = t.spawn(AstralLife.COMET_FOX.get(), new BlockPos(3, 2, 7));
        fox.fate = true;
        Vec3[] seen = new Vec3[2];
        float[] turned = new float[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(fox.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(fox.perform(t.getLevel()), "No star falls for it"))
            .thenExecute(() -> {
                t.assertTrue(fox.acts().is(CometFox.GLIMPSE) && fox.star() != null, "It does not look up");
                seen[0] = fox.star().position();
                seen[1] = fox.position();
                turned[0] = fox.yBodyRot;
                t.assertTrue(seen[0].distanceTo(seen[1]) > 4.5, "It has fallen on its head");
            })
            .thenExecuteFor(45, () -> {
                float now = fox.yBodyRot;
                t.assertTrue(Math.abs(Mth.wrapDegrees(now - turned[0])) < 17, "It snaps round by " + Mth.wrapDegrees(now - turned[0]));
                turned[0] = now;
            })
            .thenExecute(() -> t.assertTrue(fox.acts().is(CometFox.GLIMPSE) && off(fox, seen[0]) < 4, "It looks past the star, " + off(fox, seen[0]) + " degrees"))
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.STALK), "It does not get there"))
            .thenExecute(() -> t.assertTrue(Math.abs(fox.position().distanceTo(seen[0]) - 3) < 0.5, "It begins to creep " + fox.position().distanceTo(seen[0]) + " away from it"))
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.POUNCE), "It does not jump"))
            .thenExecute(() -> t.assertTrue(Math.abs(fox.position().distanceTo(seen[0]) - 2.2) < 0.5, "It jumps from " + fox.position().distanceTo(seen[0])))
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.STUCK), "It does not come down"))
            .thenExecute(() -> t.assertTrue(fox.position().distanceTo(seen[0]) < 0.35 && all(t, FallingStar.class).isEmpty(), "It has missed it by " + fox.position().distanceTo(seen[0])))
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.PROUD) && fox.carries(), "It has found nothing"))
            .thenWaitUntil(() -> t.assertTrue(all(t, ItemEntity.class).size() == 1, "It keeps it"))
            .thenExecute(() -> {
                ItemEntity crumb = all(t, ItemEntity.class).getFirst();
                t.assertTrue(crumb.getItem().is(AstralLife.STAR_CRUMB) && crumb.getItem().getCount() == 1 && !fox.carries(), "That is no crumb, or it has two");
                t.assertTrue(fox.getHealth() == fox.getMaxHealth(), "It has hurt itself");
            })
            .thenWaitUntil(() -> t.assertFalse(fox.acts().busy(), "It never stops"))
            .thenSucceed();
    }

    /** How far, in degrees, it looks past something. */
    private static float off(Entity who, Vec3 what) {
        return Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(what.z - who.getZ(), what.x - who.getX())) - 90 - who.getYRot()));
    }

    /** All round it is glass. No star, then. */
    private static void starNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 6; x <= 8; x++) for (int z = 6; z <= 8; z++) for (int y = 2; y <= 5; y++) if (x != 7 || z != 7) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        CometFox fox = t.spawn(AstralLife.COMET_FOX.get(), new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(fox.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(fox.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenExecute(() -> t.assertTrue(all(t, FallingStar.class).isEmpty() && !fox.acts().busy(), "A star fell all the same"))
            .thenSucceed();
    }

    /** Somebody hits it on the way. The star goes out, and the fox is a fox again. */
    private static void starFrightened(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        CometFox fox = t.spawn(AstralLife.COMET_FOX.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(fox.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(fox.perform(t.getLevel()), "No star falls for it"))
            .thenWaitUntil(() -> t.assertTrue(fox.errand().busy(), "It does not set out"))
            .thenExecute(() -> {
                t.assertTrue(all(t, FallingStar.class).size() == 1, "There is no star");
                fox.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(fox.star() == null && !fox.acts().busy() && !fox.errand().busy(), "It goes on as if nothing had happened");
            })
            .thenIdle(45)
            .thenExecute(() -> t.assertTrue(all(t, FallingStar.class).isEmpty() && all(t, ItemEntity.class).isEmpty(), "The star is still there"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the figure
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(8.5, 2, 7.5)));
        p.removeAllEffects();
        return p;
    }

    private static TheStarless starless(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        return t.spawn(AstralLife.THE_STARLESS.get(), new BlockPos(2, 2, 7));
    }

    private static void begin(GameTestHelper t, TheStarless it, ServerPlayer p) {
        p.setHealth(20);
        p.removeAllEffects();
        it.setTarget(p);
        t.assertTrue(it.acts().is(TheStarless.PLOT) || it.perform(t.getLevel()), "It finds no room for its picture");
    }

    private static void still(GameTestHelper t, TheStarless it) {
        t.assertTrue(it.acts().is(TheStarless.JOIN) && it.picture() != null && all(t, ChartStar.class).size() == Constellation.COUNT, "There are " + all(t, ChartStar.class).size() + " stars");
    }

    /** Whoever stays gets the picture complete: hurt, but not too much, and frozen, but not for long. */
    private static void closes(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenWaitUntil(() -> t.assertTrue(p.hasEffect(ModEffects.FLASH_FREEZE), "It never gets done"))
            .thenExecute(() -> t.assertTrue(p.getHealth() < 18 && p.getHealth() >= 14, "It has taken " + (20 - p.getHealth())))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(all(t, ChartStar.class).size() == Constellation.COUNT && all(t, ChartStar.class).stream().noneMatch(Entity::isPickable), "Nobody sees the finished picture"))
            .thenIdle(27)
            .thenExecute(() -> {
                t.assertTrue(all(t, ChartStar.class).isEmpty() && it.picture() == null, "The stars stay for ever");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A finished line holds and burns. Where there is none one simply walks out. */
    private static void gap(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> {
                still(t, it);
                t.assertTrue(it.picture().star(0).line() == ChartStar.Line.WHOLE, "The first line is not there yet");
            })
            .thenExecute(() -> {
                ChartStar first = it.picture().star(0);
                Vec3 on = first.position().add(first.next().scale(0.5)), in = it.picture().middle().subtract(on).multiply(1, 0, 1).normalize();
                p.setPos(on.x + in.x * 0.7, it.picture().middle().y, on.z + in.z * 0.7);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                ChartStar first = it.picture().star(0);
                Vec3 on = first.position().add(first.next().scale(0.5)), in = it.picture().middle().subtract(on).multiply(1, 0, 1).normalize();
                p.setPos(on.x - in.x * 0.2, it.picture().middle().y, on.z - in.z * 0.2);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() < 20 && p.getHealth() >= 18, "The line has taken " + (20 - p.getHealth()));
                p.setHealth(20);
                p.setPos(it.picture().middle());
            })
            .thenIdle(12)
            .thenExecute(() -> {
                t.assertTrue(it.picture() != null && it.picture().star(4).line() == ChartStar.Line.OPEN, "There is no gap any more");
                Vec3 on = it.picture().star(4).position().add(it.picture().star(4).next().scale(0.5)), in = it.picture().middle().subtract(on).multiply(1, 0, 1).normalize();
                p.setPos(on.x - in.x, it.picture().middle().y, on.z - in.z);
            })
            .thenWaitUntil(() -> t.assertTrue(it.picture() == null, "It never gets done"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20 && !p.hasEffect(ModEffects.FLASH_FREEZE), "It has got somebody who was out: " + p.getHealth());
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Two blows on one star, from inside or from outside. */
    private static void starOut(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenExecute(() -> {
                ChartStar one = it.picture().star(2);
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 5);
                t.assertTrue(it.picture() != null, "One blow is enough");
                one.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 5);
                t.assertTrue(it.picture() == null && it.acts().is(TheStarless.ERASED), "It goes on without that star");
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(all(t, ChartStar.class).isEmpty() && p.getHealth() == 20, "Something of it is left");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A block where the last line is to go. */
    private static void block(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenExecute(() -> {
                Vec3 on = it.picture().star(4).heart().add(it.picture().star(4).next().scale(0.5));
                t.getLevel().setBlockAndUpdate(BlockPos.containing(on), Blocks.SNOW_BLOCK.defaultBlockState());
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheStarless.ERASED), "It draws through a block"))
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == 20 && it.picture() == null, "And still it has hurt somebody");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** It dies while it draws. No star without it. */
    private static void dies(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 100))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(!it.isAlive() && all(t, ChartStar.class).isEmpty(), "Its stars outlive it");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- what they take is taken away
    private static GameTestSequence fallen(GameTestHelper t, CometFox fox) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(fox.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(fox.perform(t.getLevel()), "No star falls for it"));
    }

    /** The snow it has its head in is taken away. */
    private static void starSnowGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        CometFox fox = t.spawn(AstralLife.COMET_FOX.get(), new BlockPos(3, 2, 7));
        fallen(t, fox)
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.STUCK), "It does not jump"))
            .thenExecute(() -> t.getLevel().setBlockAndUpdate(BlockPos.containing(fox.position().add(0, -0.5, 0)), Blocks.STONE.defaultBlockState()))
            .thenIdle(8)
            .thenExecute(() -> t.assertFalse(fox.acts().busy() || fox.carries(), "It digs in stone"))
            .thenSucceed();
    }

    /** Somebody puts a block on the star while it creeps up to it. */
    private static void starBlocked(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        CometFox fox = t.spawn(AstralLife.COMET_FOX.get(), new BlockPos(3, 2, 7));
        fallen(t, fox)
            .thenWaitUntil(() -> t.assertTrue(fox.acts().is(CometFox.STALK), "It does not get there"))
            .thenExecute(() -> t.getLevel().setBlockAndUpdate(BlockPos.containing(fox.star().position().add(0, 0.5, 0)), Blocks.STONE.defaultBlockState()))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!fox.acts().busy() && fox.star() == null, "It goes on as if nothing had happened"))
            .thenIdle(35)
            .thenExecute(() -> t.assertTrue(all(t, FallingStar.class).isEmpty(), "The star is still there"))
            .thenSucceed();
    }

    /** The one for whom it draws leaves the game: no picture for nobody. */
    private static void left(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(it.picture() == null && !it.acts().busy() && all(t, ChartStar.class).isEmpty(), "It draws for nobody"))
            .thenSucceed();
    }

    /** The ground under one of the stars is dug away. */
    private static void groundGone(GameTestHelper t) {
        TheStarless it = starless(t);
        ServerPlayer p = player(t);
        t.startSequence().thenIdle(70).thenExecute(() -> begin(t, it, p))
            .thenWaitUntil(() -> still(t, it))
            .thenExecute(() -> {
                Vec3 star = t.relativeVec(it.picture().star(2).position());
                t.setBlock(BlockPos.containing(star.x, 1.5, star.z), Blocks.AIR);
            })
            .thenIdle(8)
            .thenExecute(() -> {
                t.assertTrue(it.picture() == null && it.acts().is(TheStarless.ERASED) && all(t, ChartStar.class).isEmpty(), "A star hangs over nothing");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }
}

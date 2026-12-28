package dev.frostbound.wild.crystal;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/solstice_crystal_caverns.py as well. */
public final class CrystalTrials {
    private CrystalTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_crystal_mirror", () -> CrystalTrials::mirror);
        tests.register("wild_crystal_mirror_no_way", () -> CrystalTrials::mirrorNoWay);
        tests.register("wild_crystal_mirror_gone", () -> CrystalTrials::mirrorGone);
        tests.register("wild_crystal_light_nobody", () -> CrystalTrials::lightNobody);
        tests.register("wild_crystal_robbed", () -> CrystalTrials::robbed);
        tests.register("wild_crystal_light_hits", () -> CrystalTrials::lightHits);
        tests.register("wild_crystal_light_between", () -> CrystalTrials::lightBetween);
        tests.register("wild_crystal_light_cut", () -> CrystalTrials::lightCut);
        tests.register("wild_crystal_light_turned", () -> CrystalTrials::lightTurned);
        tests.register("wild_crystal_light_dies", () -> CrystalTrials::lightDies);
    }

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 7, 14))));
    }

    private static void ice(GameTestHelper t, int fromX, int toX, int fromZ, int toZ) { for (int x = fromX; x <= toX; x++) for (int z = fromZ; z <= toZ; z++) t.setBlock(new BlockPos(x, 1, z), ModBlocks.MIRROR_ICE.get()); }

    // ------------------------------------------------------------------------- the tortoise
    /** Round the wall to the mirror, all of it, and in the end it is somewhere else than where it began. */
    private static void mirror(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        ice(t, 9, 12, 5, 9);
        for (int z = 4; z <= 10; z++) for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos(7, y, z), Blocks.STONE);
        GeodeTortoise it = t.spawn(CrystalLife.GEODE_TORTOISE.get(), new BlockPos(3, 2, 7));
        Vec3[] from = new Vec3[1];
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(it.perform(t.getLevel()), "It does not find the way round the wall"))
            .thenWaitUntil(() -> {
                t.assertTrue(it.acts().busy(), "It is still on its way");
                t.assertTrue(it.acts().is(GeodeTortoise.GAZE) && GeodeTortoise.mirror(t.getLevel().getBlockState(it.getOnPos())), "It began at " + t.relativePos(it.blockPosition()).toShortString());
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(GeodeTortoise.POSE), "It never opens"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(GeodeTortoise.SLIDE), "The lid never falls"))
            .thenExecute(() -> from[0] = it.position())
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(it.position().distanceTo(from[0]) < 0.12, "It is shot off: " + it.position().distanceTo(from[0])))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(GeodeTortoise.PEEK), "It never looks out again"))
            .thenExecute(() -> t.assertTrue(it.position().distanceTo(from[0]) > 0.4 && t.getLevel().noCollision(it), "It has slid " + it.position().distanceTo(from[0])))
            .thenWaitUntil(() -> t.assertTrue(!it.acts().busy(), "It never gets up again"))
            .thenSucceed();
    }

    private static void mirrorNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        ice(t, 9, 11, 6, 8);
        for (int x = 8; x <= 12; x++) for (int z = 5; z <= 9; z++) for (int y = 2; y <= 5; y++) if (x == 8 || x == 12 || z == 5 || z == 9) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        GeodeTortoise it = t.spawn(CrystalLife.GEODE_TORTOISE.get(), new BlockPos(3, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(it.perform(t.getLevel()), "It thinks it can walk through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(it.acts().busy() || it.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** The ice is broken away in the middle of it. */
    private static void mirrorGone(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        ice(t, 5, 9, 5, 9);
        GeodeTortoise it = t.spawn(CrystalLife.GEODE_TORTOISE.get(), new BlockPos(7, 2, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(it.perform(t.getLevel()), "It does not want to"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(GeodeTortoise.POSE), "It never opens"))
            .thenExecute(() -> { for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.STONE); })
            .thenIdle(10)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "It looks at itself in stone"))
            .thenSucceed();
    }

    /** One shard for one hand, and then the lid is down. */
    private static void robbed(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        ice(t, 5, 9, 5, 9);
        GeodeTortoise it = t.spawn(CrystalLife.GEODE_TORTOISE.get(), new BlockPos(7, 2, 7));
        it.kind(Kind.RUBY);
        Player thief = t.makeMockPlayer(GameType.SURVIVAL);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                it.mobInteract(thief, InteractionHand.MAIN_HAND);
                t.assertTrue(thief.getInventory().isEmpty(), "It gives through a closed lid");
                t.assertTrue(it.perform(t.getLevel()), "It does not want to");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(GeodeTortoise.POSE), "It never opens"))
            .thenExecute(() -> {
                it.mobInteract(thief, InteractionHand.MAIN_HAND);
                it.mobInteract(thief, InteractionHand.MAIN_HAND);
                t.assertTrue(thief.getInventory().countItem(Kind.RUBY.shard()) == 1 && it.acts().is(GeodeTortoise.CLAP), "There are " + thief.getInventory().countItem(Kind.RUBY.shard()) + " shards");
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the light
    private static final BlockPos[] CRYSTALS = {new BlockPos(1, 3, 1), new BlockPos(12, 4, 12), new BlockPos(1, 4, 12), new BlockPos(12, 3, 1)};

    /** Two by two by two of them in every corner, or nothing. */
    private static void corners(GameTestHelper t, Block of) {
        for (BlockPos p : CRYSTALS) for (BlockPos q : BlockPos.betweenClosed(p, p.offset(1, 1, 1))) t.setBlock(q, of);
    }

    private static LivingEntity victim(GameTestHelper t) {
        Mob one = t.spawn(EntityTypes.VILLAGER, new BlockPos(7, 2, 7));
        one.setNoAi(true);
        return one;
    }

    private static Prism prism(GameTestHelper t) { return t.spawn(CrystalLife.PRISM.get(), new BlockPos(7, 3, 2)); }

    /** Until it has found a way with so many crystals or more. */
    private static void begin(GameTestHelper t, Prism it, LivingEntity victim, int crystals) {
        it.setTarget(victim);
        if (it.light() == null) t.assertTrue(it.perform(t.getLevel()), "It finds no room for the lenses");
        if (it.light().crystals() >= crystals) return;
        it.acts().stop();
        t.assertTrue(false, "It finds no crystal");
    }

    private static void aimed(GameTestHelper t, Prism it) { t.assertTrue(it.acts().is(Prism.FOCUS) && it.acts().gone() > 21, "It does not aim"); }

    private static void done(GameTestHelper t, Prism it) { t.assertTrue(it.light() == null && !it.acts().is(Prism.FOCUS) && !it.acts().is(Prism.BURN), "It burns for ever"); }

    private static void dark(GameTestHelper t) { t.assertTrue(all(t, PrismRay.class).isEmpty() && all(t, PrismFacet.class).isEmpty(), "Some of the light is still there"); }

    private static void lightHits(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        corners(t, ModBlocks.RUBY_SOLSTICE_CRYSTAL_BLOCK.get());
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 1))
            .thenWaitUntil(() -> aimed(t, it))
            .thenExecute(() -> t.assertTrue(it.light().rays().size() == it.light().crystals() + 4 && victim.getHealth() == 20, "There are " + it.light().rays().size() + " rays"))
            .thenWaitUntil(() -> done(t, it))
            .thenExecute(() -> t.assertTrue(victim.getHealth() < 17 && victim.getHealth() >= 12, "It has taken " + (20 - victim.getHealth())))
            .thenExecute(() -> t.assertTrue(all(t, PrismRay.class).isEmpty() && all(t, PrismFacet.class).stream().allMatch(f -> f.distanceTo(it) < 9), "The light stays on"))
            .thenWaitUntil(() -> t.assertTrue(all(t, PrismFacet.class).size() == 3 && all(t, PrismFacet.class).stream().allMatch(f -> f.position().add(0, PrismFacet.MIDDLE, 0).distanceTo(it.heart()) < 1.4), "The lenses do not come home"))
            .thenIdle(3)
            .thenExecute(() -> dark(t))
            .thenSucceed();
    }

    /** There is room for a body between two of the colors, on one side or the other. */
    private static void lightBetween(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 0))
            .thenWaitUntil(() -> aimed(t, it))
            .thenExecute(() -> {
                Vec3 way = victim.position().subtract(it.light().lens()).multiply(1, 0, 1).normalize(), across = new Vec3(-way.z, 0, way.x), at = victim.position();
                for (double aside : new double[] {1.05, -1.05}) {
                    AABB body = victim.getBoundingBox().move(across.scale(aside)).inflate(0.23);
                    if (it.light().rays().stream().anyMatch(r -> body.clip(r.position(), r.position().add(r.to())).isPresent())) continue;
                    victim.setPos(at.add(across.scale(aside)));
                    return;
                }
                t.assertTrue(false, "There is no room between the colors");
            })
            .thenWaitUntil(() -> done(t, it))
            .thenExecute(() -> t.assertTrue(victim.getHealth() == 20, "It burns between the colors: " + (20 - victim.getHealth())))
            .thenSucceed();
    }

    /** Without the crystal on the way nothing gets to the lenses. */
    private static void lightCut(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        corners(t, ModBlocks.GOLD_SOLSTICE_CRYSTAL_BLOCK.get());
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 1))
            .thenWaitUntil(() -> aimed(t, it))
            .thenExecute(() -> t.getLevel().destroyBlock(it.light().way().getFirst(), false))
            .thenWaitUntil(() -> t.assertTrue(it.light() != null && it.light().isBroken() && it.light().cutAt() == 0 && it.light().rays().size() == 1, "It does not miss its crystal"))
            .thenIdle(8)
            .thenExecute(() -> {
                done(t, it);
                t.assertTrue(it.acts().is(Prism.GATHER) && all(t, PrismRay.class).isEmpty(), "It goes on without a crystal");
            })
            .thenIdle(10)
            .thenExecute(() -> dark(t))
            .thenExecute(() -> t.assertTrue(victim.getHealth() == 20, "It burns without a crystal: " + (20 - victim.getHealth())))
            .thenSucceed();
    }

    /** Whoever it was meant for is gone. */
    private static void lightNobody(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 0))
            .thenWaitUntil(() -> aimed(t, it))
            .thenExecute(victim::discard)
            .thenIdle(10)
            .thenExecute(() -> done(t, it))
            .thenIdle(10)
            .thenExecute(() -> dark(t))
            .thenSucceed();
    }

    private static void lightTurned(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        Player hand = t.makeMockPlayer(GameType.SURVIVAL);
        float[] before = new float[1];
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 0))
            .thenWaitUntil(() -> aimed(t, it))
            .thenExecute(() -> {
                before[0] = it.getHealth();
                PrismFacet lens = it.light().facets()[1];
                t.assertTrue(lens.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(hand), 1) && lens.isTurned(), "The lens does not turn");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Prism.DAZED), "Its light does not come home"))
            .thenExecute(() -> t.assertTrue(before[0] - it.getHealth() > 5 && it.light() == null && !it.isNoGravity(), "It has cost it " + (before[0] - it.getHealth())))
            .thenIdle(12)
            .thenExecute(() -> dark(t))
            .thenWaitUntil(() -> t.assertTrue(!it.acts().is(Prism.DAZED) && it.isNoGravity(), "It never gets up again"))
            .thenSucceed();
    }

    private static void lightDies(GameTestHelper t) {
        WildTests.floor(t, Blocks.STONE);
        LivingEntity victim = victim(t);
        Prism it = prism(t);
        t.startSequence()
            .thenWaitUntil(() -> begin(t, it, victim, 0))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Prism.BURN) && it.acts().gone() > 1, "It does not burn"))
            .thenExecute(() -> {
                t.assertTrue(all(t, PrismRay.class).size() > 3 && all(t, PrismFacet.class).size() == 3, "There is no light");
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().genericKill(), 900);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertFalse(it.isAlive(), "It does not die");
                dark(t);
            })
            .thenSucceed();
    }
}

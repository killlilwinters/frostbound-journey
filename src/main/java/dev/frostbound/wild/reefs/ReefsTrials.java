package dev.frostbound.wild.reefs;

import com.mojang.serialization.JsonOps;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.realm.RealmTrials;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/spun_sugar_cloud_reefs.py as well. */
public final class ReefsTrials {
    private ReefsTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_reefs_sheep", () -> ReefsTrials::sheep);
        tests.register("wild_reefs_sheep_edge", () -> ReefsTrials::sheepEdge);
        tests.register("wild_reefs_sheep_lost", () -> ReefsTrials::sheepLost);
        tests.register("wild_reefs_sheep_shorn", () -> ReefsTrials::sheepShorn);
        tests.register("wild_reefs_sheep_dug_away", () -> ReefsTrials::sheepDugAway);
        tests.register("wild_reefs_sheep_hit", () -> ReefsTrials::sheepHit);
        tests.register("wild_reefs_ray_floor", () -> ReefsTrials::rayFloor);
        tests.register("wild_reefs_ray_lash_floor", () -> ReefsTrials::lashFloor);
        tests.register("wild_reefs_ray_nobody", () -> ReefsTrials::rayNobody);
        tests.register("wild_reefs_ray_rider_gone", () -> ReefsTrials::riderGone);
        tests.register("wild_reefs_come", () -> t -> { RealmTrials.comes(t, ReefsLife.LAND, ReefsLife.THUNDERRAY.get()); t.succeed(); });
        tests.register("wild_reefs_ray", () -> ReefsTrials::ray);
        tests.register("wild_reefs_ray_leaves_alone", () -> ReefsTrials::leavesAlone);
        tests.register("wild_reefs_ray_built", () -> ReefsTrials::built);
        tests.register("wild_reefs_ray_thin", () -> ReefsTrials::thin);
        tests.register("wild_reefs_ray_dies_raining", () -> ReefsTrials::diesRaining);
        tests.register("wild_reefs_ray_dies_carrying", () -> ReefsTrials::diesCarrying);
        tests.register("wild_reefs_ray_unloaded", () -> ReefsTrials::unloaded);
        tests.register("wild_reefs_ray_friend", () -> ReefsTrials::friend);
        tests.register("wild_reefs_ray_two", () -> ReefsTrials::two);
        tests.register("wild_reefs_ray_fare", () -> ReefsTrials::fare);
        tests.register("wild_reefs_ray_logout", () -> ReefsTrials::logout);
        tests.register("wild_reefs_ray_filled", () -> ReefsTrials::filled);
        tests.register("wild_reefs_ray_down_there", () -> ReefsTrials::downThere);
    }

    /** Four layers of cloud in three colors, the uppermost where the floor of an arena is. */
    private static void cloud(GameTestHelper t, int layers) {
        List<Block> kinds = List.of(ModBlocks.CLOUD_BLOCK.get(), SweetBlocks.COTTON_CANDY_CLOUD_PINK.get(), SweetBlocks.COTTON_CANDY_CLOUD_CYAN.get());
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 0; y < layers; y++) t.setBlock(new BlockPos(x, 1 - y, z), kinds.get((x / 2 + z / 3 + y) % 3));
    }

    private static Map<BlockPos, BlockState> look(GameTestHelper t) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = -3; y < 4; y++) all.put(new BlockPos(x, y, z), t.getBlockState(new BlockPos(x, y, z)));
        return all;
    }

    private static void same(GameTestHelper t, Map<BlockPos, BlockState> was) {
        for (var one : was.entrySet()) t.assertTrue(t.getBlockState(one.getKey()) == one.getValue(), "At " + one.getKey().toShortString() + " there is " + t.getBlockState(one.getKey()) + " and not " + one.getValue());
        t.assertTrue(t.getLevel().getChunkAt(t.absolutePos(new BlockPos(7, 1, 7))).getExistingDataOrNull(Cloud.OWED) == null || holes(t) == 0, "Something is still owed");
    }

    private static int holes(GameTestHelper t) {
        int n = 0;
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = -3; y < 2; y++) if (Cloud.isHole(t.getLevel(), t.absolutePos(new BlockPos(x, y, z)))) n++;
        return n;
    }

    // ------------------------------------------------------------------------------------------- the sheep
    /** Straight up, straight down, small and white; something grows, and is gone again. */
    private static void sheep(GameTestHelper t) {
        cloud(t, 1);
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(7, 2, 7));
        Vec3[] at = {null};
        double[] high = {0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(sheep.errand().busy() || sheep.acts().busy() || sheep.perform(t.getLevel()), "The cloud is not good enough for it"))
            .thenWaitUntil(() -> t.assertTrue(sheep.acts().is(CloudSheep.RISE), "It does not get any lighter"))
            .thenExecute(() -> at[0] = sheep.position())
            .thenWaitUntil(() -> {
                high[0] = Math.max(high[0], sheep.getY() - at[0].y);
                t.assertTrue(sheep.position().subtract(at[0]).horizontalDistance() < 0.5, "It drifts away");
                t.assertTrue(sheep.acts().is(CloudSheep.LANDED), "It does not come down");
            })
            .thenExecute(() -> {
                t.assertTrue(high[0] > 2 && high[0] < 2.5, "It goes as high as " + high[0]);
                t.assertTrue(sheep.getY() - at[0].y < 0.2 && sheep.thin(), "It is still up there, or as big as before: " + (sheep.getY() - at[0].y));
                t.assertFalse(sheep.readyForShearing(), "There is wool on it");
                t.assertTrue(sheep.getHealth() == sheep.getMaxHealth(), "It has hurt itself");
            })
            .thenWaitUntil(() -> t.assertFalse(sheep.acts().busy(), "It is never done"))
            .thenExecute(() -> {
                BlockPos p = t.absolutePos(new BlockPos(2, 2, 2));
                BlockState tuft = SweetBlocks.MINT_TUFT.get().defaultBlockState();
                t.assertTrue(Cloud.grow(t.getLevel(), p, tuft, t.getLevel().getGameTime() + 5) && t.getLevel().getBlockState(p) == tuft, "Nothing grows on a cloud");
            })
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(t.getBlockState(new BlockPos(2, 2, 2)).isAir() && Cloud.find(t.getLevel(), t.absolutePos(new BlockPos(2, 2, 2))) == null, "It stays for ever"))
            .thenSucceed();
    }

    /** On a scrap of cloud there is no place for it that is far enough from the edge. */
    private static void sheepEdge(GameTestHelper t) {
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, 4, z), ModBlocks.CLOUD_BLOCK.get());
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) for (int y = 0; y < 4; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(7, 5, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(sheep.perform(t.getLevel()), "It goes up at the edge"))
            .thenSucceed();
    }

    /** Pushed off, or dug away under it: it comes back. */
    private static void sheepLost(GameTestHelper t) {
        int high = 24;                                                                                                // so high that the floor of the arena is nothing to come down on
        for (int x = 1; x <= 4; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, high, z), ModBlocks.CLOUD_BLOCK.get());
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(2, high + 1, 7));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It hangs in the air"))
            .thenIdle(25)
            .thenExecute(() -> sheep.setPos(t.absoluteVec(new Vec3(9.5, high, 7.5))))
            .thenIdle(3)
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround() && t.relativeVec(sheep.position()).x < 6 && t.relativeVec(sheep.position()).y > high + 0.9, "It is lost: " + t.relativeVec(sheep.position())))
            .thenExecute(() -> {
                t.assertTrue(sheep.getHealth() == sheep.getMaxHealth(), "It has hurt itself");
                for (int x = 6; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, high - 2, z), ModBlocks.CLOUD_BLOCK.get());
                for (int x = 1; x <= 4; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, high, z), Blocks.AIR);
            })
            .thenIdle(3)
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround() && t.relativeVec(sheep.position()).x > 5 && t.relativeVec(sheep.position()).y > high - 1.1, "It waits for a place that is gone: " + t.relativeVec(sheep.position())))
            .thenExecute(() -> { for (int x = 6; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, high - 2, z), Blocks.AIR); })
            .thenSucceed();
    }

    private static GameTestSequence grazes(GameTestHelper t, CloudSheep sheep) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(sheep.errand().busy() || sheep.acts().busy() || sheep.perform(t.getLevel()), "The cloud is not good enough for it"))
            .thenWaitUntil(() -> t.assertTrue(sheep.acts().is(CloudSheep.GRAZE), "It does not graze"));
    }

    /** Once what it eats of, once the whole island while it is up in the air. It breaks off, and has not rained. */
    private static void sheepDugAway(GameTestHelper t) {
        cloud(t, 1);
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(7, 2, 7));
        BlockPos[] at = {null};
        grazes(t, sheep)
            .thenExecute(() -> {
                at[0] = t.relativePos(sheep.blockPosition().below());
                t.setBlock(at[0], Blocks.STONE);
            })
            .thenIdle(6)
            .thenExecute(() -> {
                t.assertFalse(sheep.acts().busy(), "It eats stone: " + sheep.acts().now());
                t.setBlock(at[0], ModBlocks.CLOUD_BLOCK.get());
            })
            .thenWaitUntil(() -> t.assertTrue(sheep.errand().busy() || sheep.acts().busy() || sheep.perform(t.getLevel()), "It does not begin again"))
            .thenWaitUntil(() -> t.assertTrue(sheep.acts().is(CloudSheep.RAIN), "It does not rain"))
            .thenExecute(() -> { for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = -3; y < 2; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR); })
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(!sheep.acts().busy() && !sheep.thin(), "It rains on nothing: " + sheep.acts().now()))
            .thenSucceed();
    }

    /** Whoever strikes it up there: it comes down slowly, unharmed by the fall, and as round as it was. */
    private static void sheepHit(GameTestHelper t) {
        cloud(t, 1);
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(7, 2, 7));
        grazes(t, sheep)
            .thenWaitUntil(() -> t.assertTrue(sheep.acts().is(CloudSheep.RISE) && sheep.acts().gone() > 40, "It does not rise"))
            .thenExecute(() -> {
                sheep.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertFalse(sheep.acts().busy(), "It goes on: " + sheep.acts().now());
            })
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It stays up there"))
            .thenExecute(() -> t.assertTrue(!sheep.thin() && !sheep.acts().busy() && sheep.getHealth() == sheep.getMaxHealth() - 1, "It rains all the same, or has hurt itself"))
            .thenSucceed();
    }

    private static void sheepShorn(GameTestHelper t) {
        cloud(t, 1);
        CloudSheep sheep = t.spawn(ReefsLife.CLOUD_SHEEP.get(), new BlockPos(7, 2, 7));
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(sheep.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                sheep.mobInteract(p, InteractionHand.MAIN_HAND);
                sheep.mobInteract(p, InteractionHand.MAIN_HAND);
                int wool = t.getLevel().getEntitiesOfClass(ItemEntity.class, t.getBounds(), e -> e.getItem().is(CloudSheep.wool())).stream().mapToInt(e -> e.getItem().getCount()).sum();
                t.assertTrue(wool >= 1 && wool <= 2 && sheep.thin() && p.getMainHandItem().getDamageValue() == 1, "It gives " + wool);
                t.assertFalse(sheep.perform(t.getLevel()), "There is nothing left of it that could go up");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- the ray
    private static ServerPlayer player(GameTestHelper t, Vec3 at) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(at));
        p.connection.markClientLoaded();                                                                              // before that nothing can hurt them
        p.removeAllEffects();
        p.getInventory().clearContent();
        return p;
    }

    private static Pig pig(GameTestHelper t) { return t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(7, 2, 7)); }

    private static Thunderray below(GameTestHelper t) {
        Thunderray it = t.spawn(ReefsLife.THUNDERRAY.get(), new Vec3(7.5, -3, 7.5));
        it.setPersistenceRequired();
        return it;
    }

    private static GameTestSequence rains(GameTestHelper t, Thunderray it, LivingEntity whom) {
        return t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                it.setTarget(whom);
                t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "There is no cloud under them");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Thunderray.RAIN), "It does not rain: " + it.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(holes(t) > 20, "Nothing is missing"));
    }

    /** From the shadow to dry land. Whoever falls sits on it, is never anywhere where there is no ground below, and is set down on their feet; and then the cloud is as it was, block by block. */
    private static void ray(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        rains(t, it, pig)
            .thenWaitUntil(() -> t.assertTrue(it.rider() == pig && pig.getVehicle() == it, "Nobody sits on it"))
            .thenExecute(() -> {
                t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "The fall has hurt");
                t.assertTrue(holes(t) <= 80, "Too much is missing: " + holes(t));
            })
            .thenWaitUntil(() -> {
                Vec3 at = t.relativeVec(pig.position());
                t.assertTrue(at.x > 1 && at.x < 14 && at.z > 1 && at.z < 14 && at.y > -3 && at.y < 8, "It carries them out over the edge: " + at);
                t.assertTrue(it.acts().is(Thunderray.STRANDED), "It never sets them down");
            })
            .thenExecute(() -> {
                t.assertTrue(pig.getVehicle() == null && it.rider() == null, "It does not let go");
                t.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.getMaxHealth() - pig.getHealth() < 8, "It costs " + (pig.getMaxHealth() - pig.getHealth()));
            })
            .thenWaitUntil(() -> t.assertTrue(pig.onGround() && t.relativeVec(pig.position()).y >= 1.9, "They are not on firm ground: " + t.relativeVec(pig.position())))
            .thenExecute(() -> t.assertFalse(it.covers(pig.position(), 0), "It has put them down where it lies itself: " + t.relativeVec(pig.position()) + ", it lies at " + t.relativeVec(it.position())))
            .thenWaitUntil(() -> t.assertTrue(t.relativeVec(it.position()).y < -1, "It never goes down again: " + t.relativeVec(it.position())))
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    /** A torch at the edge of the bowl, and what it stands on, stay; so does what somebody has placed, though it be cloud. The rest goes. */
    private static void leavesAlone(GameTestHelper t) {
        cloud(t, 5);
        BlockPos torch = new BlockPos(10, 2, 7), placed = new BlockPos(4, 1, 7);
        t.setBlock(torch, Blocks.TORCH);
        Cloud.note(t.getLevel(), t.absolutePos(placed));
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        rains(t, it, pig)
            .thenWaitUntil(() -> {
                for (BlockPos p : List.of(torch, torch.below(), placed)) t.assertTrue(t.getBlockState(p) == was.get(p), "It has touched " + was.get(p));
                t.assertTrue(it.acts().is(Thunderray.CARRY), "Nobody sits on it");
            })
            .thenExecute(it::discard)
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    /** Somebody has laid the floor they stand on, and somebody else has a sheep standing there: it does not rain, and nothing is missing. */
    private static void built(GameTestHelper t) {
        cloud(t, 5);
        BlockPos center = t.absolutePos(new BlockPos(7, 1, 7));
        t.assertTrue(Thunderray.plan(t.getLevel(), center, null).size() > 60, "It does not rain on an open cloud: " + Thunderray.plan(t.getLevel(), center, null).size());
        for (BlockPos p : List.of(new BlockPos(7, 0, 7), new BlockPos(8, 1, 8), new BlockPos(6, -1, 7))) {
            BlockState was = t.getBlockState(p);
            for (Block other : List.of(Blocks.OAK_PLANKS, Blocks.CHEST)) {
                t.setBlock(p, other);
                t.assertTrue(Thunderray.plan(t.getLevel(), center, null).isEmpty(), "It rains although there is something in the cloud at " + p);
            }
            t.setBlock(p, was.getBlock());
        }
        t.setBlock(new BlockPos(8, 2, 7), Blocks.MOSS_CARPET);
        t.assertTrue(Thunderray.plan(t.getLevel(), center, null).isEmpty(), "It rains under a carpet");
        t.setBlock(new BlockPos(8, 2, 7), Blocks.AIR);
        Pig pig = t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(9, 2, 7));
        t.assertTrue(Thunderray.plan(t.getLevel(), center, null).isEmpty(), "It rains under somebody else's pig");
        pig.discard();
        Cloud.note(t.getLevel(), t.absolutePos(new BlockPos(6, 1, 6)));
        t.assertTrue(Thunderray.plan(t.getLevel(), center, null).isEmpty(), "It rains although somebody has built there");
        t.succeed();
    }

    /** One layer of cloud and nothing below: only its tail comes through, announced, and nobody is thrown off. */
    private static void thin(GameTestHelper t) {
        cloud(t, 1);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 0, z), Blocks.AIR);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        Vec3[] at = {null};
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                at[0] = pig.position();
                it.setTarget(pig);
                t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "There is no cloud under them");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Thunderray.LASH), "It does not lash: " + it.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(pig.getHealth() < pig.getMaxHealth(), "It does not hit"))
            .thenExecute(() -> t.assertTrue(it.acts().gone() >= Thunderray.STRIKE && pig.position().distanceTo(at[0]) < 0.3, "It comes too early, or throws them off"))
            .thenIdle(10)
            .thenExecute(() -> same(t, was))
            .thenSucceed();
    }

    /** Somebody lays a floor where its shadow has stopped: then there is nothing there for it any more. */
    private static void rayFloor(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                it.setTarget(pig);
                t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "There is no cloud under them");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Thunderray.SHADOW) && it.acts().gone() > Thunderray.LOCKS, "Its shadow does not stop"))
            .thenExecute(() -> {
                BlockPos p = t.relativePos(it.bowl());
                t.setBlock(p, Blocks.OAK_PLANKS);
                was.put(p, Blocks.OAK_PLANKS.defaultBlockState());
            })
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "It does not mind the floor: " + it.acts().now()))
            .thenIdle(40)
            .thenExecute(() -> {
                same(t, was);
                t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "It has hit them all the same");
            })
            .thenSucceed();
    }

    private static void lashFloor(GameTestHelper t) {
        cloud(t, 1);
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 0, z), Blocks.AIR);
        Pig pig = pig(t);
        Thunderray it = below(t);
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                it.setTarget(pig);
                t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "There is no cloud under them");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Thunderray.LASH), "It does not lash: " + it.acts().now()))
            .thenExecute(() -> t.setBlock(t.relativePos(it.bowl()), Blocks.OAK_PLANKS))
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "It does not mind the floor: " + it.acts().now()))
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "It has hit them all the same"))
            .thenSucceed();
    }

    /** Whom it rained for is gone: it stops, and the cloud is whole again. */
    private static void rayNobody(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        int[] n = {0};
        rains(t, it, pig)
            .thenExecute(pig::discard)
            .thenIdle(6)
            .thenExecute(() -> {
                t.assertFalse(it.acts().busy(), "It goes on for nobody: " + it.acts().now());
                n[0] = holes(t);
            })
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(holes(t) <= n[0] && it.rider() == null, "It goes on raining"))
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    private static void diesRaining(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        rains(t, it, pig)
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 500))
            .thenExecute(() -> t.assertTrue(it.isDeadOrDying(), "It lives"))
            .thenIdle(5)
            .thenExecute(() -> pig.setPos(t.absoluteVec(new Vec3(2.5, 2, 2.5))))
            .thenWaitUntil(() -> same(t, was))
            .thenExecute(() -> t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "It has hurt"))
            .thenSucceed();
    }

    /** At the highest point. They come down like a feather, on ground. */
    private static void diesCarrying(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        float[] health = {0};
        rains(t, it, pig)
            .thenWaitUntil(() -> t.assertTrue(it.rider() == pig && t.relativeVec(it.position()).y > 3.5, "It does not carry anybody"))
            .thenExecute(() -> {
                health[0] = pig.getHealth();
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 500);
                t.assertTrue(it.isDeadOrDying() && pig.getVehicle() == null, "It does not let go");
            })
            .thenWaitUntil(() -> t.assertTrue(pig.onGround(), "They never come down"))
            .thenExecute(() -> {
                t.assertTrue(pig.getHealth() == health[0], "The fall has hurt");
                pig.setPos(t.absoluteVec(new Vec3(2.5, 2, 2.5)));
            })
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    /** What is owed stands in the chunk itself, survives being written down and read, and is paid when it is loaded, though nobody remembers the ray. */
    private static void unloaded(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        rains(t, it, pig)
            .thenExecute(() -> {
                BlockPos one = t.absolutePos(new BlockPos(12, 1, 2));                                                 // the chunk has to know that there is something to save, even if it has been saved this very moment
                t.getLevel().getChunkAt(one).tryMarkSaved();
                t.assertTrue(Cloud.take(t.getLevel(), one, t.getLevel().getGameTime() + 60, null) && t.getLevel().getChunkAt(one).isUnsaved(), "It would not be saved");
                int n = 0;
                var ops = RegistryOps.create(JsonOps.INSTANCE, t.getLevel().registryAccess());
                for (var chunk : chunks(t)) {
                    List<Cloud.Owed> owed = chunk.getExistingDataOrNull(Cloud.OWED);
                    if (owed == null) continue;
                    var codec = Cloud.Owed.CODEC.listOf();
                    List<Cloud.Owed> back = codec.parse(ops, codec.encodeStart(ops, owed).getOrThrow()).getOrThrow();
                    t.assertTrue(back.equals(owed), "It is not written down as it is");
                    n += (int) owed.stream().filter(o -> was.get(t.relativePos(o.at())) == o.was()).count();
                }
                t.assertTrue(n >= holes(t) && holes(t) > 20, "Something is missing that nobody knows of: " + n + " of " + holes(t));
                it.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                pig.setPos(t.absoluteVec(new Vec3(2.5, 2, 2.5)));
            })
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    private static List<net.minecraft.world.level.chunk.LevelChunk> chunks(GameTestHelper t) {
        return List.of(new BlockPos(1, 1, 1), new BlockPos(13, 1, 1), new BlockPos(1, 1, 13), new BlockPos(13, 1, 13)).stream().map(p -> t.getLevel().getChunkAt(t.absolutePos(p))).distinct().toList();
    }

    /** Its back lies open while it rains. One blow, and it stops. */
    private static void friend(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        ServerPlayer friend = player(t, new Vec3(12.5, 2, 12.5));
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        int[] n = {0};
        rains(t, it, pig)
            .thenExecute(() -> {
                n[0] = holes(t);
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(friend), 2);
                t.assertTrue(it.acts().is(Thunderray.FLINCH), "It does not mind");
                pig.setPos(t.absoluteVec(new Vec3(2.5, 2, 2.5)));
            })
            .thenIdle(15)
            .thenExecute(() -> t.assertTrue(holes(t) <= n[0] && it.rider() == null, "It goes on raining"))
            .thenWaitUntil(() -> same(t, was))
            .thenExecute(() -> CitadelTests.leave(friend))
            .thenSucceed();
    }

    /** Somebody jumps in after them: that is one too many. */
    private static void two(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        ServerPlayer friend = player(t, new Vec3(12.5, 2, 12.5));
        Thunderray it = below(t);
        rains(t, it, pig)
            .thenWaitUntil(() -> t.assertTrue(it.rider() == pig, "Nobody sits on it"))
            .thenExecute(() -> friend.snapTo(t.absoluteVec(new Vec3(8.2, 0, 7.5))))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Thunderray.STRANDED), "It carries two"))
            .thenExecute(() -> {
                t.assertTrue(pig.getVehicle() == null && friend.getVehicle() == null && t.relativeVec(it.position()).y < 1, "It has not let go, or it lies somewhere else");
                CitadelTests.leave(friend);
            })
            .thenSucceed();
    }

    private static GameTestSequence aboard(GameTestHelper t, Thunderray it, ServerPlayer p) {
        return rains(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(t.getBlockState(new BlockPos(7, -1, 7)).isAir(), "The middle is still there"))
            .thenExecute(() -> p.snapTo(t.absoluteVec(new Vec3(7.5, -0.9, 7.5))))
            .thenWaitUntil(() -> t.assertTrue(it.rider() == p && p.getVehicle() == it, "They do not sit on it"));
    }

    /** One coin. Then it does not sting, sets them down, and leaves everybody in peace. */
    private static void fare(GameTestHelper t) {
        cloud(t, 5);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 7.5));
        Thunderray it = below(t);
        aboard(t, it, p)
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_NUGGET, 2));
                it.mobInteract(p, InteractionHand.MAIN_HAND);
                it.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(p.getMainHandItem().getCount() == 1, "It takes " + (2 - p.getMainHandItem().getCount()));
            })
            .thenWaitUntil(() -> t.assertTrue(p.getVehicle() == null, "It never sets them down"))
            .thenExecute(() -> {
                Vec3 to = p.position(), goes = p.getDeltaMovement();                                                  // there is no client behind them that would do the falling
                t.assertTrue(goes.y > 0.2, "They do not hop off: " + goes);
                for (int k = 0; k < 40 && t.relativeVec(to).y > 2.02; k++) {
                    to = to.add(goes);
                    goes = new Vec3(goes.x * 0.91, (goes.y - 0.08) * 0.98, goes.z * 0.91);
                }
                Vec3 at = t.relativeVec(new Vec3(to.x, Math.max(to.y, t.absoluteVec(new Vec3(0, 2, 0)).y), to.z));
                t.assertFalse(it.covers(to, 0), "It has put them down where it lies itself: " + at);
                t.assertTrue(p.getHealth() == p.getMaxHealth(), "It stings although they have paid");
                t.assertTrue(at.y > 1.9 && at.y < 2.1 && t.getBlockState(BlockPos.containing(at.x, 1, at.z)).isSolidRender(), "They do not stand on firm ground: " + at);
                t.assertFalse(it.canAttack(p), "It has already forgotten");
                CitadelTests.leave(p);
            })
            .thenWaitUntil(() -> t.assertTrue(t.relativeVec(it.position()).y < -1, "It stays where it lies: " + t.relativeVec(it.position())))
            .thenSucceed();
    }

    /** Whoever sits on it is suddenly somewhere else, by a pearl or a command: it carries nobody round, and goes away. */
    private static void riderGone(GameTestHelper t) {
        cloud(t, 5);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 7.5));
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        aboard(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(t.relativeVec(it.position()).y > 3.5, "It never rises"))
            .thenExecute(() -> {
                p.stopRiding();
                p.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
            })
            .thenIdle(6)
            .thenExecute(() -> {
                t.assertTrue(p.getVehicle() == null && it.rider() == null && !it.acts().is(Thunderray.CARRY) && !it.acts().is(Thunderray.SET_DOWN), "It carries nobody round: " + it.acts().now());
                CitadelTests.leave(p);
            })
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    /** Whoever leaves in the middle of it is saved standing on the island, and does not take it with them. */
    private static void logout(GameTestHelper t) {
        cloud(t, 5);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 7.5));
        Thunderray it = below(t);
        aboard(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(t.relativeVec(it.position()).y > 3.5, "It never rises"))
            .thenExecute(() -> {
                CitadelTests.leave(p);
                Vec3 at = t.relativeVec(p.position());
                t.assertTrue(p.getVehicle() == null && at.y > 1.9 && at.y < 2.1 && Math.max(Math.abs(at.x - 7.5), Math.abs(at.z - 7.5)) > 3.4, "They are saved in the air: " + at);
                t.assertTrue(it.isAlive() && !it.isRemoved() && it.rider() == null, "They have taken it along");
            })
            .thenIdle(2)
            .thenExecute(() -> t.assertFalse(it.acts().is(Thunderray.CARRY), "It carries nobody round"))
            .thenSucceed();
    }

    /** What somebody puts into the hole meanwhile is theirs, and stays. */
    private static void filled(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        Thunderray it = below(t);
        BlockPos mine = new BlockPos(10, 1, 7);
        Map<BlockPos, BlockState> was = look(t);
        rains(t, it, pig)
            .thenExecute(() -> {
                t.assertTrue(t.getBlockState(mine).isAir(), "There is no hole");
                Cloud.Owed owed = Cloud.find(t.getLevel(), t.absolutePos(mine));
                BlockState spring = Blocks.WATER.defaultBlockState();
                t.assertTrue(Cloud.untouched(owed, spring.setValue(LiquidBlock.LEVEL, 3)) && !Cloud.untouched(owed, spring), "Water that runs in is taken for somebody's work, or a spring is not");
                t.setBlock(mine, Blocks.OAK_PLANKS);
                was.put(mine, Blocks.OAK_PLANKS.defaultBlockState());
                it.discard();
                pig.setPos(t.absoluteVec(new Vec3(2.5, 2, 2.5)));
            })
            .thenWaitUntil(() -> same(t, was))
            .thenSucceed();
    }

    /** As long as somebody is down there the steps stay. */
    private static void downThere(GameTestHelper t) {
        cloud(t, 5);
        Pig pig = pig(t);
        ServerPlayer p = player(t, new Vec3(12.5, 2, 12.5));
        Thunderray it = below(t);
        Map<BlockPos, BlockState> was = look(t);
        int[] n = {0};
        rains(t, it, pig)
            .thenWaitUntil(() -> t.assertTrue(t.getBlockState(new BlockPos(7, -1, 7)).isAir(), "The middle is still there"))
            .thenExecute(() -> {
                it.discard();
                pig.discard();
                p.snapTo(t.absoluteVec(new Vec3(7.5, -1, 7.5)));
                n[0] = holes(t);
            })
            .thenIdle(130)
            .thenExecute(() -> {
                t.assertTrue(holes(t) == n[0] && n[0] > 40, "It closes over them: " + holes(t) + " of " + n[0]);
                p.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5)));
            })
            .thenWaitUntil(() -> same(t, was))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }
}

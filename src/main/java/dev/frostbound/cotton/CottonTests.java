package dev.frostbound.cotton;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.sweet.SweetBlocks;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The orchard, tried out. */
final class CottonTests {
    private CottonTests() {}

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("cotton_wash", () -> CottonTests::wash);
        tests.register("cotton_supper", () -> CottonTests::supper);
        tests.register("cotton_sugar", () -> CottonTests::sugar);
        tests.register("cotton_weaver", () -> CottonTests::weaver);
        tests.register("cotton_tree", () -> CottonTests::tree);
        tests.register(bus);
    }

    private static void floor(GameTestHelper t, Block of) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), of);
    }

    private static AABB hall(GameTestHelper t) { return new AABB(t.absolutePos(new BlockPos(7, 3, 7))).inflate(8); }

    /** It picks the candy up, carries it to the pool, washes it, looks for it, looks at its paws, and forgets the whole thing. */
    private static void wash(GameTestHelper t) {
        floor(t, Blocks.GRASS_BLOCK);
        for (int x = 9; x <= 11; x++) for (int z = 9; z <= 11; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
        ServerLevel level = t.getLevel();
        Raccoon raccoon = t.spawn(Cotton.RACCOON.get(), new BlockPos(3, 2, 3));
        Set<Raccoon.Act> seen = EnumSet.noneOf(Raccoon.Act.class);
        boolean[] near = new boolean[1];
        t.onEachTick(() -> {
            seen.add(raccoon.act());
            if (raccoon.act() == Raccoon.Act.WASH && raccoon.position().closerThan(Vec3.atCenterOf(t.absolutePos(new BlockPos(10, 1, 10))), 3.4)) near[0] = true;
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(raccoon.tickCount > 10, "The raccoon sleeps"))
            .thenExecute(() -> {
                raccoon.take(Flavor.LILAC, true);
                t.assertTrue(raccoon.carried() == Flavor.LILAC, "It has nothing in its paws");
            })
            .thenWaitUntil(() -> t.assertTrue(seen.contains(Raccoon.Act.LOOK) && raccoon.act() == Raccoon.Act.NONE, "So far it did " + seen + " at " + t.relativePos(raccoon.blockPosition()).toShortString()))
            .thenExecute(() -> {
                t.assertTrue(near[0] && seen.contains(Raccoon.Act.WASH) && seen.contains(Raccoon.Act.SEARCH) && !seen.contains(Raccoon.Act.EAT), "It did " + seen + (near[0] ? "" : ", and not at the water"));
                t.assertTrue(raccoon.carried() == null, "The candy is still there");
                level.getEntitiesOfClass(Raccoon.class, hall(t)).forEach(Raccoon::discard);
            })
            .thenSucceed();
    }

    /** Far from any water it simply eats. Fed three times by hand, it knows who did it. */
    private static void supper(GameTestHelper t) {
        floor(t, Blocks.GRASS_BLOCK);
        ServerLevel level = t.getLevel();
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(11, 2, 11))));
        Raccoon raccoon = t.spawn(Cotton.RACCOON.get(), new BlockPos(5, 2, 5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(raccoon.tickCount > 10, "The raccoon sleeps"))
            .thenExecute(() -> {
                raccoon.setHealth(4);
                raccoon.take(Flavor.LEMON, true);
            })
            .thenWaitUntil(() -> t.assertTrue(raccoon.carried() == null, "It still holds the candy, and does " + raccoon.act()))
            .thenExecute(() -> {
                t.assertTrue(raccoon.getHealth() >= 8, "It did no good: " + raccoon.getHealth());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Cotton.RIPS.get(), 8));
            })
            .thenWaitUntil(() -> t.assertTrue(raccoon.act() == Raccoon.Act.NONE, "It does not stop eating"))
            .thenExecute(() -> {
                for (int k = 0; k < Raccoon.FRIENDS; k++) {
                    t.assertFalse(raccoon.knows(player), "Friends after " + k);
                    raccoon.mobInteract(player, InteractionHand.MAIN_HAND);
                }
                t.assertTrue(raccoon.knows(player), "No friends after " + Raccoon.FRIENDS);
                t.assertTrue(player.getMainHandItem().getCount() == 8 - Raccoon.FRIENDS, "It took " + (8 - player.getMainHandItem().getCount()));
                raccoon.discard();
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    /** Cotton candy beside water goes, cotton candy in the dry stays; what is dropped in the water goes as well; and the spinner spins, by hand and between two hoppers. */
    private static void sugar(GameTestHelper t) {
        floor(t, Blocks.STONE);
        ServerLevel level = t.getLevel();
        BlockPos pool = new BlockPos(3, 1, 3), wet = new BlockPos(3, 2, 3), dry = new BlockPos(6, 2, 3), table = new BlockPos(9, 2, 9), row = new BlockPos(4, 3, 10);
        t.setBlock(pool, Blocks.WATER);
        t.setBlock(wet, Cotton.CANDY.get(Flavor.PINK).get());
        t.setBlock(dry, Cotton.CANDY.get(Flavor.PINK).get());
        t.setBlock(new BlockPos(3, 1, 7), Blocks.WATER);
        ItemEntity lost = new ItemEntity(level, 0, 0, 0, new ItemStack(Cotton.CANDY.get(Flavor.LEMON).get()));
        lost.setPos(Vec3.atCenterOf(t.absolutePos(new BlockPos(3, 1, 7))));
        lost.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(lost);

        t.setBlock(row.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        t.setBlock(row, Cotton.SUGAR_SPINNER.get());
        t.setBlock(row.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        ((HopperBlockEntity) level.getBlockEntity(t.absolutePos(row.above()))).setItem(0, new ItemStack(Items.SUGAR, 3));

        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(11, 2, 11))));
        t.setBlock(table, Cotton.SUGAR_SPINNER.get());
        BlockPos at = t.absolutePos(table);
        ItemStack bag = new ItemStack(Items.SUGAR, 5), dye = new ItemStack(Items.DYE.pick(net.minecraft.world.item.DyeColor.YELLOW), 2);
        use(level, at, player, bag);
        use(level, at, player, dye);                                                                      // it is left over if chance has made it yellow already
        use(level, at, player, bag);
        use(level, at, player, bag);
        BlockState turning = level.getBlockState(at);
        t.assertTrue(bag.getCount() == 2 && dye.getCount() >= 1 && turning.getValue(SugarSpinnerBlock.STAGE) == SugarSpinnerBlock.TURNS && turning.getValue(SugarSpinnerBlock.FLAVOR) == Flavor.LEMON, "After three spoons: " + turning + ", " + bag + ", " + dye);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(level.getBlockState(at).getValue(SugarSpinnerBlock.STAGE) == SugarSpinnerBlock.DONE, "It never gets done"))
            .thenExecute(() -> {
                ItemStack paper = new ItemStack(Items.PAPER, 2);
                use(level, at, player, paper);
                t.assertTrue(paper.getCount() == 1 && player.getInventory().getNonEquipmentItems().stream().anyMatch(s -> s.is(Cotton.CONES.get(Flavor.LEMON).get().asItem())), "No cone");
                t.assertTrue(level.getBlockState(at).getValue(SugarSpinnerBlock.STAGE) == 0, "It is not empty again");
                CitadelTests.leave(player);
            })
            .thenWaitUntil(() -> {
                t.assertBlockPresent(Blocks.AIR, wet);
                t.assertTrue(lost.isRemoved(), "Cotton candy swims");
                var below = (HopperBlockEntity) level.getBlockEntity(t.absolutePos(row.below()));
                t.assertTrue(Cotton.flavor(below.getItem(0)) != null, "Nothing came out below: " + level.getBlockState(t.absolutePos(row)));
            })
            .thenExecute(() -> t.assertBlockPresent(Cotton.CANDY.get(Flavor.PINK).get(), dry))
            .thenSucceed();
    }

    private static void use(ServerLevel level, BlockPos at, ServerPlayer player, ItemStack with) {
        player.setItemInHand(InteractionHand.MAIN_HAND, with);
        level.getBlockState(at).useItemOn(with, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** It hangs under a crown until there is somebody below or it gets light, and comes down on its thread without breaking a leg. */
    private static void weaver(GameTestHelper t) {
        floor(t, Blocks.STONE);
        for (int x = 5; x <= 9; x++) for (int z = 5; z <= 9; z++) t.setBlock(new BlockPos(x, 7, z), Cotton.CANDY.get(Flavor.LILAC).get());
        RimeWeaver weaver = t.spawn(Cotton.RIME_WEAVER.get(), new BlockPos(7, 5, 7));
        weaver.hang(true);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(7, 2, 9))));
        float whole = weaver.getMaxHealth();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(!weaver.isHanging() && weaver.onGround(), "It still hangs " + weaver.isHanging() + " at " + t.relativePos(weaver.blockPosition()).toShortString()))
            .thenExecute(() -> {
                t.assertTrue(weaver.getHealth() == whole, "The way down hurt: " + weaver.getHealth());
                weaver.discard();
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    /** A cone in mint turf grows into a tree with a crown of its own color; and one bare hand is enough to take a block of it. */
    private static void tree(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        for (Flavor f : Flavor.values()) {
            BlockPos foot = new BlockPos(13200 + 32 * f.ordinal(), 101, 4200);
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-8, -1, -8), foot.offset(8, -1, 8))) level.setBlock(p, SweetBlocks.MINT_SUGAR_GRASS.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-8, 0, -8), foot.offset(8, 20, 8))) if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            ConeBlock cone = Cotton.CONES.get(f).get();
            t.assertTrue(cone.defaultBlockState().canSurvive(level, foot), "It does not stand in mint turf");
            int crown = 0, other = 0;
            for (int k = 0; k < 40 && crown == 0; k++) {
                level.setBlock(foot, cone.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int n = 0; n < 4 && level.getBlockState(foot).is(cone); n++) cone.advanceTree(level, foot, level.getBlockState(foot), RandomSource.create(k * 7L + n));
                for (BlockPos p : BlockPos.betweenClosed(foot.offset(-8, 0, -8), foot.offset(8, 20, 8))) if (level.getBlockState(p).getBlock() instanceof CottonCandyBlock c) {
                    if (c.flavor == f) crown++;
                    else other++;
                }
            }
            t.assertTrue(crown >= 12 && other == 0 && level.getBlockState(foot).is(Cotton.PAPER_STEM.get()), f + ": " + crown + " blocks of its own color, " + other + " of another, foot " + level.getBlockState(foot));
            BlockState candy = Cotton.CANDY.get(f).get().defaultBlockState();
            t.assertTrue(!candy.requiresCorrectToolForDrops() && Block.getDrops(candy, level, foot.above(4), null, null, ItemStack.EMPTY).stream().anyMatch(s -> Cotton.flavor(s) == f), "Bare hands get nothing");
        }
        t.succeed();
    }
}

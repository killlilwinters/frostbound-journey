package dev.frostbound.sweet;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Chocolate that runs through glass, cauldrons and mugs, soft landings, a geyser that keeps its promise, and an axe made of candy. */
final class SweetTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("sweet_pipes", () -> SweetTests::pipes);
        tests.register("sweet_vessels", () -> SweetTests::vessels);
        tests.register("sweet_landing", () -> SweetTests::landing);
        tests.register("sweet_geyser", () -> SweetTests::geyser);
        tests.register("sweet_arms", () -> SweetTests::arms);
        tests.register("sweet_ambush", () -> SweetTests::ambush);
        tests.register(bus);
    }

    private static ItemStack use(ServerPlayer player, ItemStack with, BlockPos on) {
        player.setItemInHand(InteractionHand.MAIN_HAND, with);
        player.gameMode.useItemOn(player, player.level(), with, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    private static <T extends Mob> T mob(ServerLevel level, EntityType<T> type, Vec3 at) {
        T mob = type.create(level, EntitySpawnReason.TRIGGERED);
        mob.setNoAi(false);
        mob.snapTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(mob);
        return mob;
    }

    /** A floor of its own, far from the other tests, awake as long as it is needed. */
    private static BlockPos stage(ServerLevel level, int x, boolean awake) {
        for (int cx = x - 24 >> 4; cx <= x + 24 >> 4; cx++) for (int cz = 4000 - 24 >> 4; cz <= 4000 + 24 >> 4; cz++) level.setChunkForced(cx, cz, awake);
        if (awake) for (BlockPos p : BlockPos.betweenClosed(x - 20, 100, 4000 - 20, x + 20, 100, 4000 + 20)) level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        return new BlockPos(x, 101, 4000);
    }

    /** Raiders come to lie in wait on a pipe overhead, and stand on it. Without a pipe nobody comes. */
    private static void ambush(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 12600, true);
        ServerPlayer walker = CitadelTests.fighter(t, Vec3.atBottomCenterOf(from));
        t.assertTrue(PipeAmbush.lay(level, walker, 5, 14) == 0, "They stand on nothing");
        for (int x = -14; x <= 14; x++) for (int z = 6; z <= 9; z++) level.setBlock(from.offset(x, 8, z), SweetBlocks.COPPER_PIPE_JOINT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        int[] came = {0};
        t.startSequence()
            .thenExecuteAfter(12, () -> came[0] = PipeAmbush.lay(level, walker, 6, 12))
            .thenExecuteAfter(2, () -> {
                var raiders = level.getEntitiesOfClass(LegionMob.class, new AABB(from).inflate(20));
                t.assertTrue(came[0] >= 2 && raiders.size() == came[0], came[0] + " came, " + raiders.size() + " are there");
                for (LegionMob raider : raiders) t.assertTrue(level.getBlockState(raider.getOnPos()).is(SweetBlocks.COPPER_PIPE_JOINT), "One stands on " + level.getBlockState(raider.getOnPos()));
                raiders.forEach(LegionMob::discard);
                CitadelTests.leave(walker);
                stage(level, 12600, false);
            })
            .thenSucceed();
    }

    /** A pump beside a spring fills twelve pipes, a joint and what lies behind it. The valve gives a bucket and a mug of it, and blows the cold off. */
    private static void pipes(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 12000, true);
        for (int k = 1; k <= 12; k++) level.setBlockAndUpdate(from.offset(k, 0, 0), Block.updateFromNeighbourShapes(SweetBlocks.GLASS_FLUID_PIPE.get().defaultBlockState(), level, from.offset(k, 0, 0)));
        level.setBlockAndUpdate(from.offset(6, 0, 1), SweetBlocks.COPPER_PIPE_JOINT.get().defaultBlockState());
        level.setBlockAndUpdate(from.offset(6, 0, 2), Block.updateFromNeighbourShapes(SweetBlocks.GLASS_FLUID_PIPE.get().defaultBlockState(), level, from.offset(6, 0, 2)));
        BlockPos valve = from.offset(13, 0, 0);
        level.setBlockAndUpdate(valve, SweetBlocks.COPPER_PIPE_VALVE.get().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(from.offset(-1, 0, 0), SweetFluids.CHOCOLATE.get().getSource().createLegacyBlock());
        level.setBlockAndUpdate(from, SweetBlocks.COPPER_PUMP_JOINT.get().defaultBlockState());
        BlockState middle = level.getBlockState(from.offset(6, 0, 0));
        t.assertTrue(middle.getValue(GlassPipeBlock.ARMS.get(Direction.EAST)) && middle.getValue(GlassPipeBlock.ARMS.get(Direction.WEST)) && middle.getValue(GlassPipeBlock.ARMS.get(Direction.SOUTH)) && !middle.getValue(GlassPipeBlock.ARMS.get(Direction.UP)),
            "The pipes do not join: " + middle);
        t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(12, 0, 0))) == PipeContents.EMPTY, "It is there before it has run");
        ServerPlayer smith = CitadelTests.fighter(t, Vec3.atBottomCenterOf(from.offset(12, 0, 3)));
        t.startSequence()
            .thenExecuteAfter(12, () -> {
                for (int k = 1; k <= 12; k++) t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(k, 0, 0))) == PipeContents.CHOCOLATE, "Pipe " + k + " is " + level.getBlockState(from.offset(k, 0, 0)));
                t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(6, 0, 2))) == PipeContents.CHOCOLATE, "It does not go through the joint");
                t.assertTrue(use(smith, new ItemStack(Items.BUCKET), valve).is(SweetItems.CHOCOLATE_BUCKET), "No bucket from the valve");
                t.assertTrue(use(smith, new ItemStack(ModItems.EMPTY_MUG.get()), valve).is(ModItems.HOT_COCOA_MUG), "No mug from the valve");
                t.assertTrue(use(smith, new ItemStack(SweetItems.CARAMEL_BUCKET.get()), from.offset(12, 0, 0)).is(Items.BUCKET), "Caramel stays in the bucket");
                smith.teleportTo(from.getX() + 15.5, from.getY(), from.getZ() + 0.5);
                ChilledEffect.apply(smith, 10, 2, null);
            })
            .thenExecuteAfter(14, () -> {
                t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(1, 0, 0))) == PipeContents.CARAMEL, "Caramel does not push the chocolate out");
                t.assertTrue(level.getBlockState(from.offset(3, 0, 0)).getLightEmission() == PipeContents.CARAMEL.light(), "Caramel does not shine");
                t.assertTrue(smith.hasEffect(ModEffects.CHILLED), "Nothing chilled the smith");
                CopperFittingBlock.Valve.burst(level, valve, Direction.EAST);
                t.assertTrue(!smith.hasEffect(ModEffects.CHILLED), "Steam does not thaw a friend");
                CitadelTests.leave(smith);
                stage(level, 12000, false);
            })
            .thenSucceed();
    }

    private static void vessels(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos pot = t.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pot, Blocks.CAULDRON.defaultBlockState());
        ServerPlayer cook = CitadelTests.fighter(t, Vec3.atBottomCenterOf(pot).add(2, 0, 0));
        try {
            t.assertTrue(use(cook, new ItemStack(SweetItems.CHOCOLATE_BUCKET.get()), pot).is(Items.BUCKET), "The bucket stays full");
            t.assertTrue(level.getBlockState(pot).getBlock() instanceof SweetCauldronBlock, "The cauldron holds " + level.getBlockState(pot));
            t.assertTrue(use(cook, new ItemStack(ModItems.EMPTY_MUG.get()), pot).is(ModItems.HOT_COCOA_MUG), "The mug comes out empty");
            t.assertTrue(use(cook, new ItemStack(Items.BUCKET), pot).is(SweetItems.CHOCOLATE_BUCKET) && level.getBlockState(pot).is(Blocks.CAULDRON), "It cannot be taken out again");
            use(cook, new ItemStack(SweetItems.PEPPERMINT_SPRING_BUCKET.get()), pot);
            ChilledEffect.apply(cook, 10, 2, null);
            t.assertTrue(cook.hasEffect(ModEffects.CHILLED), "Nothing chilled the cook");
            SweetLiquidBlock.warm(SweetLiquidBlock.Manner.MINT, level, cook);
            t.assertTrue(!cook.hasEffect(ModEffects.CHILLED), "A hot spring leaves one cold");
            // what is eaten against the king's cold
            ItemStack truffle = new ItemStack(SweetItems.GOLDEN_TRUFFLE.get(), 2);
            truffle.finishUsingItem(level, cook);
            ChilledEffect.apply(cook, 10, 2, null);
            t.assertTrue(truffle.getCount() == 1 && !cook.hasEffect(ModEffects.CHILLED), "The truffle does not keep the frost out");
        } finally {
            CitadelTests.leave(cook);
            level.setBlockAndUpdate(pot, Blocks.AIR.defaultBlockState());
        }
        t.succeed();
    }

    /** Fourteen blocks down: onto stone it costs eleven, onto marshmallow next to nothing. */
    private static void landing(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos stone = t.absolutePos(new BlockPos(0, 1, 0)), soft = stone.offset(4, 0, 0);
        for (BlockPos p : BlockPos.betweenClosed(stone.offset(-1, 0, -1), stone.offset(1, 0, 1))) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        for (BlockPos p : BlockPos.betweenClosed(soft.offset(-1, 0, -1), soft.offset(1, 0, 1))) level.setBlockAndUpdate(p, SweetBlocks.MARSHMALLOW_BLOCK.get().defaultBlockState());
        Cow hard = mob(level, EntityTypes.COW, Vec3.atBottomCenterOf(stone.above(15))), lucky = mob(level, EntityTypes.COW, Vec3.atBottomCenterOf(soft.above(15)));
        for (Cow cow : new Cow[] {hard, lucky}) {
            cow.setNoAi(false);
            cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
            cow.setHealth(40);
        }
        t.startSequence()
            .thenExecuteAfter(70, () -> {
                float a = 40 - hard.getHealth(), b = 40 - lucky.getHealth();
                t.assertTrue(a >= 9 && b <= 3, "Stone costs " + a + ", marshmallow " + b);
                hard.discard();
                lucky.discard();
            })
            .thenSucceed();
    }

    /** Whoever stands on it when it goes off comes twenty blocks up and floats down unhurt. */
    private static void geyser(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos vent = stage(level, 12200, true).below();
        level.setBlockAndUpdate(vent, SweetBlocks.GEYSER_VENT_BLOCK.get().defaultBlockState());
        Cow cow = mob(level, EntityTypes.COW, Vec3.atBottomCenterOf(vent.above()));
        double[] top = {0};
        boolean[] flew = {false};
        t.onEachTick(() -> {
            double up = cow.getY() - vent.getY() - 1;
            top[0] = Math.max(top[0], up);
            if (!flew[0] && up < 0.5) {                                                                     // cows walk
                cow.setPos(vent.getX() + 0.5, cow.getY(), vent.getZ() + 0.5);
            } else flew[0] = true;
        });
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(flew[0] && cow.onGround(), "It has not come down yet, highest " + top[0]))
            .thenExecute(() -> {
                t.assertTrue(top[0] > 17 && top[0] < 32, "It throws " + top[0] + " blocks high");
                t.assertTrue(cow.getHealth() == cow.getMaxHealth(), "The landing hurts: " + cow.getHealth());
                cow.discard();
                stage(level, 12200, false);
            })
            .thenSucceed();
    }

    /** The battleaxe bites deeper into everything made of ice, and into nothing else. */
    private static void arms(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos floor = t.absolutePos(new BlockPos(0, 1, 0));
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(5, 0, 3))) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        ServerPlayer hero = CitadelTests.fighter(t, Vec3.atBottomCenterOf(floor.above()));
        float[] cost = new float[4];
        try {
            int k = 0;
            for (EntityType<? extends Mob> type : java.util.List.of(ModEntities.ICE_WALKER.get(), EntityTypes.COW)) for (ItemStack axe : new ItemStack[] {new ItemStack(Items.DIAMOND_AXE), new ItemStack(SweetItems.CANDY_CANE_BATTLEAXE.get())}) {
                Mob victim = mob(level, type, Vec3.atBottomCenterOf(floor.offset(3, 1, 1)));
                hero.setItemInHand(InteractionHand.MAIN_HAND, axe);
                victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
                victim.setHealth(100);
                ((LivingEntity) victim).hurtServer(level, level.damageSources().playerAttack(hero), 10);
                cost[k++] = 100 - victim.getHealth();
                victim.discard();
            }
        } finally {
            CitadelTests.leave(hero);
        }
        t.assertTrue(cost[1] > cost[0] * 1.3F && cost[1] < cost[0] * 1.4F && Math.abs(cost[2] - cost[3]) < 0.01F && cost[2] > 9, "Ten points of damage come to " + java.util.Arrays.toString(cost));
        t.succeed();
    }

    private SweetTests() {}
}

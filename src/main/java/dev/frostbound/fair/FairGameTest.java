package dev.frostbound.fair;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class FairGameTest {
    static void register(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("holiday_fair", () -> FairGameTest::play);
        tests.register("high_striker", () -> FairGameTest::strike);
        tests.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var id = Frostbound.id("holiday_fair");
            var environment = event.registerEnvironment(id);
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Frostbound.id("test/fair"), 640, 1, true)));
            var striker = Frostbound.id("high_striker");
            event.registerTest(striker, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, striker),
                    new TestData<>(environment, Frostbound.id("test/fair"), 160, 1, true)));
        });
    }

    /** A weak blow lights half of the column and pays nothing; a full one rings the bell. Afterwards every lamp is dark again. */
    private static void strike(GameTestHelper test) {
        BlockPos pad = new BlockPos(3, 1, 4), foot = pad.north();
        test.setBlock(pad, HolidayFair.HIGH_STRIKER.get().defaultBlockState().setValue(FairBlock.FACING, Direction.SOUTH));
        for (int i = 1; i <= 7; i++) test.setBlock(foot.above(i), Blocks.REDSTONE_LAMP);
        test.setBlock(foot.above(8), Blocks.BELL);
        test.getBlockState(pad).attack(test.getLevel(), test.absolutePos(pad), test.makeMockPlayer(GameType.SURVIVAL));
        test.assertTrue(test.getBlockState(pad).getValue(HighStrikerBlock.STRENGTH) < 7, "A bare hand must not reach the bell");
        test.runAfterDelay(50, () -> {
            for (int i = 1; i <= 7; i++) test.assertBlockProperty(foot.above(i), BlockStateProperties.LIT, false);
            test.assertItemEntityNotPresent(ModItems.FESTIVE_FAIR_TOKEN.get());
            HighStrikerBlock.strike(test.getBlockState(pad), test.getLevel(), test.absolutePos(pad), 1);
        });
        test.runAfterDelay(68, () -> test.assertBlockProperty(foot.above(7), BlockStateProperties.LIT, true));
        test.runAfterDelay(110, () -> {
            for (int i = 1; i <= 7; i++) test.assertBlockProperty(foot.above(i), BlockStateProperties.LIT, false);
            test.assertItemEntityCountIs(ModItems.FESTIVE_FAIR_TOKEN.get(), pad, 3, 1);
            test.succeed();
        });
    }

    private static void play(GameTestHelper test) {
        BlockPos slot = new BlockPos(2, 1, 3);
        BlockPos lamp = slot.west();
        BlockPos cocoa = slot.south();
        BlockPos bell = new BlockPos(5, 1, 5);
        BlockPos target = bell.north(3);
        test.setBlock(slot, HolidayFair.AURORA_SLOT_MACHINE.get());
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        test.setBlock(cocoa, HolidayFair.COCOA_CAULDRON.get());
        test.setBlock(bell, HolidayFair.GALLERY_BELL.get());
        test.setBlock(target, HolidayFair.SNOWBALL_TARGET.get());
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 2));
        test.useBlock(slot, player);
        test.useBlock(slot, player);
        test.assertTrue(player.getMainHandItem().getCount() == 1, "A busy machine must not charge a second wager");
        test.assertBlockProperty(lamp, BlockStateProperties.LIT, true);
        var machine = test.getBlockEntity(slot, AuroraSlotMachineBlockEntity.class);
        var line = machine.line();
        test.assertTrue(SlotLine.decode(line.encode()).equals(line), "The reel event must round-trip");
        test.runAfterDelay(64, () -> {
            test.assertTrue(!machine.busy() && machine.line().equals(line), "Reels must stop on the original roll");
            test.assertBlockProperty(lamp, BlockStateProperties.LIT, false);
        });
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_MUG.get()));
        test.useBlock(cocoa, player);
        test.assertTrue(player.getMainHandItem().is(ModItems.HOT_COCOA_MUG.get()), "Mug did not fill");

        test.useBlock(bell, player);
        for (int delay : new int[]{20, 40, 60}) {
            test.runAfterDelay(delay, () -> {
                var pos = test.absolutePos(target);
                var level = test.getLevel();
                var snowball = new Snowball(level, player, new ItemStack(Items.SNOWBALL));
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
                test.assertBlockProperty(target, SnowballTargetBlock.RAISED, true);
                var state = test.getBlockState(target);
                state.onProjectileHit(level, state, hit, snowball);
                test.assertBlockProperty(target, SnowballTargetBlock.RAISED, false);
            });
        }
        test.runAfterDelay(605, () -> {
            test.assertBlockProperty(target, SnowballTargetBlock.RAISED, false);
            test.assertItemEntityCountIs(ModItems.FESTIVE_FAIR_TOKEN.get(), bell, 3, 1);
            test.succeed();
        });
    }
}

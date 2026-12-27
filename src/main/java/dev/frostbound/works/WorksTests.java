package dev.frostbound.works;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.ConfectioneryWorks;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.mob.GlacialForeman;
import dev.frostbound.entity.mob.GoblinForeman;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.realm.WorksSite;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.PipeNet;
import dev.frostbound.sweet.SweetItems;
import dev.frostbound.works.WorksData.Step;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The whole of the Confectionery Works in one go, from the first wheel to the switch on the roof. */
final class WorksTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("works_revival", () -> WorksTests::revival);
        tests.register("works_other_hand", () -> WorksTests::otherHand);
        tests.register(bus);
    }

    /** Bread in one hand, the wrench in the other. */
    private static void otherHand(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos lever = t.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(lever.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(lever, WorksModule.LEVER.get().defaultBlockState());
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(lever).add(2, 0, 0));
        ItemStack bread = new ItemStack(Items.BREAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, bread);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SweetItems.CONFECTIONERS_WRENCH.get()));
        player.gameMode.useItemOn(player, level, bread, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lever), net.minecraft.core.Direction.UP, lever, false));
        CitadelTests.leave(player);
        t.assertTrue(level.getBlockState(lever).getValue(DispatchLeverBlock.MENDED), "The wrench in the other hand does nothing");
        t.succeed();
    }

    private static void awake(ServerLevel level, BlockPos c, boolean yes) {
        for (int x = c.getX() - 48 >> 4; x <= c.getX() + 48 >> 4; x++) for (int z = c.getZ() - 48 >> 4; z <= c.getZ() + 48 >> 4; z++) level.setChunkForced(x, z, yes);
    }

    private static BlockState see(ServerLevel level, BlockPos c, int... local) { return level.getBlockState(c.offset(local[0], local[1], local[2])); }

    private static int count(ServerLevel level, BlockPos c, int[][] box, java.util.function.Predicate<BlockState> what) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(box[0][0], box[0][1], box[0][2]), c.offset(box[1][0], box[1][1], box[1][2]))) if (what.test(level.getBlockState(p))) n++;
        return n;
    }

    private static void revival(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos c = new BlockPos(14000, 100, 4000);
        WorksData data = WorksData.get(level.getServer());
        data.forget();
        awake(level, c, true);
        WorksKeeper.trial = c;
        WorksSite.each((at, s) -> {
            if (Math.abs(at.getX()) <= 47 && at.getY() >= -6 && at.getY() <= 24 && at.getZ() >= -46 && at.getZ() <= 42) level.setBlock(c.offset(at), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(c.offset(-4, 1, 16)));
        GlacialForeman[] giant = new GlacialForeman[1];
        float[] health = new float[3];
        t.startSequence()
            .thenExecuteAfter(5, () -> {
                t.assertTrue(WorksKeeper.nettie(level, player, 0).startsWith("steam"), "Nettie does not speak of the steam");
                for (int i = 0; i < 3; i++) {
                    t.assertTrue(!data.done(Step.STEAM), "Steam after " + i + " wheels");
                    BlockPos wheel = c.offset(new BlockPos(ConfectioneryWorks.VALVES[i][0], ConfectioneryWorks.VALVES[i][1], ConfectioneryWorks.VALVES[i][2]));
                    BlockState s = level.getBlockState(wheel);
                    t.assertTrue(s.is(WorksModule.VALVE), "Wheel " + i + " is " + s);
                    level.setBlock(wheel, s.setValue(PressureValveBlock.TURNS, PressureValveBlock.OPEN), Block.UPDATE_ALL);
                    WorksKeeper.valveOpened(level, wheel, player);
                }
                t.assertTrue(data.done(Step.STEAM), "Three wheels and no steam");
            })
            .thenExecuteAfter(280, () -> {
                t.assertTrue(count(level, c, ConfectioneryWorks.SHUTTER_BOX, s -> s.is(WorksModule.SHUTTER)) == 0, "The shutter is still down");
                t.assertTrue(count(level, c, ConfectioneryWorks.BOILERS, s -> s.getBlock() instanceof CopperBulbBlock && !s.getValue(CopperBulbBlock.LIT)) == 0, "A lamp in the boiler house is dark");
                for (int[] tap : ConfectioneryWorks.STEAM_TAPS) t.assertTrue(PipeNet.contents(see(level, c, tap[0], 3, tap[1])) == PipeContents.STEAM, "No steam over the tap at " + tap[0] + " " + tap[1] + ": " + see(level, c, tap[0], 3, tap[1]));
            })
            .thenWaitUntil(() -> {
                boolean here = WorksKeeper.awake(level, c);
                // A test server with nothing else to do runs hundreds of ticks a second. The disk does not get any faster for that, so these ticks take as long as ordinary ones.
                if (!here) java.util.concurrent.locks.LockSupport.parkNanos(50_000_000L);
                t.assertTrue(here, "The creatures of the rooms have not been loaded");
            })
            .thenExecute(() -> WorksKeeper.keep(level, c))
            .thenExecuteAfter(3, () -> {
                var goblins = level.getEntitiesOfClass(GoblinForeman.class, new AABB(c).inflate(60));
                var giants = level.getEntitiesOfClass(GlacialForeman.class, new AABB(c).inflate(60));
                t.assertTrue(goblins.size() == 1 && giants.size() == 1, goblins.size() + " goblin foremen, " + giants.size() + " glacial ones");
                goblins.getFirst().hurtServer(level, level.damageSources().playerAttack(player), 500);
                t.assertTrue(data.done(Step.GOBLINS), "The goblins have not noticed");
                giant[0] = giants.getFirst();
                health[0] = giant[0].getHealth();
                giant[0].hurtServer(level, level.damageSources().playerAttack(player), 40);
                health[1] = giant[0].getHealth();
            })
            .thenExecuteAfter(25, () -> {
                giant[0].steamed(level);
                t.assertTrue(!giant[0].armoured(), "Steam does nothing to him");
                health[2] = giant[0].getHealth();
                giant[0].hurtServer(level, level.damageSources().playerAttack(player), 40);
                float behind = health[0] - health[1], bare = health[2] - giant[0].getHealth();
                t.assertTrue(behind < bare * 0.5F && behind > 0, "The ice lets " + behind + " through, and without it " + bare);
            })
            .thenExecuteAfter(25, () -> {
                giant[0].hurtServer(level, level.damageSources().playerAttack(player), 9999);
                t.assertTrue(data.done(Step.THAWED), "He is down and nothing thaws");
            })
            .thenExecuteAfter(230, () -> {
                t.assertTrue(count(level, c, ConfectioneryWorks.SPOUT, s -> s.is(ReefBlocks.GLACIER_GLASS_ICE)) == 0, "There is still ice on the spout");
                t.assertTrue(count(level, c, ConfectioneryWorks.FROZEN, s -> s.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) == 0, "There is water on the floor of the frozen wing");
                t.assertTrue(!see(level, c, -25, 5, 3).getFluidState().isEmpty(), "Nothing runs out of the spout: " + see(level, c, -25, 5, 3));
                String line = WorksKeeper.nettie(level, player, 0);
                t.assertTrue(line.equals("vault") || line.equals("spare_key"), "Nettie says " + line);
                BlockPos lock = c.offset(ConfectioneryWorks.LOCK[0], ConfectioneryWorks.LOCK[1], ConfectioneryWorks.LOCK[2]);
                t.assertTrue(level.getBlockState(lock).is(WorksModule.LOCK), "No lock in the vault door");
                t.assertTrue(WorksKeeper.unlock(level, lock, level.getBlockState(lock)), "The key does not turn");
                t.assertFalse(WorksKeeper.unlock(level, lock, level.getBlockState(lock)), "The key turns twice");
            })
            .thenExecuteAfter(110, () -> {
                int[] a = ConfectioneryWorks.VAULT_BOX[0], b = ConfectioneryWorks.VAULT_BOX[1];
                t.assertTrue(count(level, c, new int[][]{{ConfectioneryWorks.LOCK[0] - 2, a[1], a[2]}, {ConfectioneryWorks.LOCK[0] + 2, b[1] - 1, b[2]}}, s -> !s.isAir()) == 0, "The vault is not open");
                BlockPos chest = c.offset(ConfectioneryWorks.CHEST[0], ConfectioneryWorks.CHEST[1], ConfectioneryWorks.CHEST[2]);
                t.assertTrue(level.getBlockEntity(chest) instanceof TreasuryEntity, "No chest in the treasury: " + level.getBlockState(chest));
                TreasuryEntity hoard = (TreasuryEntity) level.getBlockEntity(chest);
                ((TreasuryChestBlock) WorksModule.CHEST.get()).open(level, chest, hoard, player);
            })
            .thenExecuteAfter(40, () -> {
                TreasuryEntity hoard = (TreasuryEntity) level.getBlockEntity(c.offset(ConfectioneryWorks.CHEST[0], ConfectioneryWorks.CHEST[1], ConfectioneryWorks.CHEST[2]));
                t.assertTrue(hoard.getBlockState().getValue(TreasuryChestBlock.STAGE) == TreasuryChestBlock.OPEN, "The lid is stuck at " + hoard.getBlockState());
                int truffles = hoard.countItem(SweetItems.GOLDEN_TRUFFLE.get());
                t.assertTrue(hoard.countItem(SweetItems.CANDY_CANE_BATTLEAXE.get()) == 1 && hoard.countItem(SweetItems.CANDY_CANE_PICKAXE.get()) == 1 && truffles >= 10, "In the chest: " + truffles + " truffles");
                BlockPos lever = c.offset(ConfectioneryWorks.LEVER[0], ConfectioneryWorks.LEVER[1], ConfectioneryWorks.LEVER[2]);
                t.assertTrue(level.getBlockState(lever).is(WorksModule.LEVER), "No switch on the roof");
                WorksKeeper.dispatch(level, lever, player);
            })
            .thenExecuteAfter(120, () -> {
                int dark = count(level, c, new int[][]{{-47, 21, ConfectioneryWorks.STATION[2]}, {-20, 21, ConfectioneryWorks.STATION[2]}}, s -> s.getBlock() instanceof PoweredRailBlock && !s.getValue(PoweredRailBlock.POWERED));
                t.assertTrue(dark == 0, dark + " rails of the station have no power");
                t.assertTrue(data.done(Step.EXPRESS) && WorksKeeper.nettie(level, player, 2).equals("done.2"), "Nettie has not heard the whistle");
                level.getEntitiesOfClass(LegionMob.class, new AABB(c).inflate(70)).forEach(LegionMob::discard);
                WorksKeeper.trial = null;
                data.forget();
                awake(level, c, false);
            })
            .thenSucceed();
    }

    private WorksTests() {}
}

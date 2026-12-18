package dev.frostbound.village;

import dev.frostbound.Frostbound;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class WinterVillagerTests {
    static void init(IEventBus modBus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("winter_villagers", () -> WinterVillagerTests::trades);
        tests.register("flare_burn", () -> WinterVillagerTests::flare);
        tests.register(modBus);
    }

    private static void trades(GameTestHelper test) {
        checkJob(test, "winter_market_stall", "winter_merchant");
        checkJob(test, "firework_workbench", "pyrotechnician");
        checkJob(test, "croupier_podium", "fair_croupier");
        test.succeed();
    }

    private static void checkJob(GameTestHelper test, String block, String job) {
        var station = BuiltInRegistries.BLOCK.get(Frostbound.id(block)).orElseThrow().value();
        var profession = BuiltInRegistries.VILLAGER_PROFESSION.get(Frostbound.id(job)).orElseThrow();
        var states = station.getStateDefinition().getPossibleStates();
        test.assertTrue(states.size() == 4 && station.defaultBlockState().getValue(WorkstationBlock.FACING) == Direction.NORTH, block);
        for (var state : states) {
            var site = PoiTypes.forState(state).orElseThrow();
            test.assertTrue(profession.value().heldJobSite().test(site)
                    && profession.value().acquirableJobSite().test(site), "Wrong site for " + state);
        }
        for (int level = 1; level <= 5; level++) {
            var villager = new Villager(EntityTypes.VILLAGER, test.getLevel());
            villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(level));
            var offers = villager.getOffers();
            test.assertTrue(!offers.isEmpty(), "Missing " + job + " offers at level " + level);
            for (var offer : offers) {
                test.assertTrue(!offer.getCostA().isEmpty() && !offer.getResult().isEmpty(), "Empty trade for " + job);
            }
        }
    }

    private static void flare(GameTestHelper test) {
        BlockPos pos = new BlockPos(1, 1, 1);
        test.setBlock(pos, Blocks.AIR);
        FlareBurns.ignite(test.getLevel(), test.absolutePos(pos));
        test.assertBlockPresent(Blocks.LIGHT, pos);
        test.runAfterDelay(1199, () -> test.assertBlockPresent(Blocks.LIGHT, pos));
        test.runAfterDelay(1201, () -> {
            test.assertBlockPresent(Blocks.AIR, pos);
            test.succeed();
        });
    }

    private WinterVillagerTests() {}
}

package dev.frostbound.village;

import dev.frostbound.Frostbound;
import dev.frostbound.block.PorcelainAngelBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModTags;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.HashSet;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class WinterVillagerTests {
    static void init(IEventBus modBus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("winter_villagers", () -> WinterVillagerTests::trades);
        tests.register("flare_burn", () -> WinterVillagerTests::flare);
        tests.register("village_piers", () -> WinterVillagerTests::piers);
        tests.register("village_guards", () -> WinterVillagerTests::guards);
        tests.register(modBus);
    }

    /** Every land of ours knows how its people dress. In the canyon the golem wears a coat, in the snow a nutcracker comes instead, and the villagers see that there is one. */
    private static void guards(GameTestHelper test) {
        var level = test.getLevel();
        for (var biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
            if (!biome.key().identifier().getNamespace().equals(Frostbound.MODID)) continue;
            var people = VillagerType.byBiome(biome);
            test.assertTrue(biome.is(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS) ? people.equals(VillageGuards.CANYON) : people.equals(VillagerType.SNOW), "In " + biome.key().identifier() + " they dress like " + people.identifier());
        }
        BlockPos corner = test.absolutePos(new BlockPos(1, 1, 1));
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(6, 0, 6))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        IronGolem plain = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
        plain.snapTo(Vec3.atBottomCenterOf(corner.offset(2, 1, 2)), 0, 0);
        VillageGuards.dress(plain, VillagerType.PLAINS);
        test.assertFalse(plain.getExistingData(VillageGuards.DUSTER).orElse(false), "The golem of the plains wears a coat");
        VillageGuards.dress(plain, VillageGuards.CANYON);
        test.assertTrue(plain.getExistingData(VillageGuards.DUSTER).orElse(false), "The golem of the canyon wears no coat");
        var villager = new Villager(EntityTypes.VILLAGER, level);
        villager.snapTo(Vec3.atBottomCenterOf(corner.offset(5, 1, 5)), 0, 0);
        level.addFreshEntity(villager);
        var guard = VillageGuards.nutcracker(level, plain);
        VillageGuards.showUp(level, guard);
        test.assertTrue(villager.getBrain().hasMemoryValue(MemoryModuleType.GOLEM_DETECTED_RECENTLY), "The villager has not noticed the nutcracker");
        test.assertFalse(guard.isPlayerCreated(), "Nobody has built this nutcracker");
        guard.discard();
        villager.discard();
        test.succeed();
    }

    private static void trades(GameTestHelper test) {
        checkJob(test, "winter_market_stall", "winter_merchant");
        checkJob(test, "firework_workbench", "pyrotechnician");
        checkJob(test, "croupier_podium", "fair_croupier");
        angel(test);
        canyon(test);
        test.succeed();
    }

    /** In the canyon a saddler sells ropes and a saloon keeper caramel apples; nobody anywhere else does. */
    private static void canyon(GameTestHelper test) {
        var level = test.getLevel();
        var types = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TYPE);
        for (var job : java.util.Map.of(net.minecraft.world.entity.npc.villager.VillagerProfession.BUTCHER, "caramel_apple",
                net.minecraft.world.entity.npc.villager.VillagerProfession.LEATHERWORKER, "lead", net.minecraft.world.entity.npc.villager.VillagerProfession.LIBRARIAN, "written_book").entrySet()) {
            var profession = BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job.getKey());
            for (var dress : java.util.List.of(VillageGuards.CANYON, VillagerType.SNOW)) {
                int sold = 0;
                for (int k = 0; k < 40; k++) {
                    var villager = new Villager(EntityTypes.VILLAGER, level);
                    villager.setVillagerData(villager.getVillagerData().withType(types.getOrThrow(dress)).withProfession(profession).withLevel(1));
                    if (villager.getOffers().stream().anyMatch(o -> BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).getPath().equals(job.getValue()))) sold++;
                }
                test.assertTrue(dress.equals(VillageGuards.CANYON) ? sold > 4 : sold == 0, sold + " of 40 in the clothes of " + dress.identifier() + " sell " + job.getValue());
            }
        }
    }

    /** Whoever sets the porcelain angel down is looked at, from wherever they stand, and most winter merchants have one to sell. */
    private static void angel(GameTestHelper test) {
        var angel = ModBlocks.PORCELAIN_ANGEL.get();
        BlockPos floor = test.absolutePos(new BlockPos(1, 1, 1));
        test.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        for (int turn = 0; turn < 16; turn++) {
            player.setYRot(turn * 22.5F - 180);                                                       // 0: they look north, so it looks south
            var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
            var state = angel.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(angel), hit));
            test.assertTrue(state != null && state.getValue(PorcelainAngelBlock.ROTATION) == turn, "Seen from " + turn + " it looks to " + state);
        }
        test.assertTrue(angel.looking(Direction.WEST).getValue(PorcelainAngelBlock.ROTATION) == 4 && angel.looking(Direction.SOUTH).rotate(Rotation.CLOCKWISE_90) == angel.looking(Direction.WEST), "It turns the wrong way");
        var profession = BuiltInRegistries.VILLAGER_PROFESSION.get(Frostbound.id("winter_merchant")).orElseThrow();
        int sold = 0;
        for (int k = 0; k < 24; k++) {
            var villager = new Villager(EntityTypes.VILLAGER, test.getLevel());
            villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(1));
            if (villager.getOffers().stream().anyMatch(offer -> offer.getResult().is(angel.asItem()))) sold++;
        }
        test.assertTrue(sold >= 8, "Only " + sold + " of 24 merchants sell the angel");
        underTheTree(test);
    }

    /** At the marked places under a village's tree lies a present, or in about one case of three an angel, turned any way at all. */
    private static void underTheTree(GameTestHelper test) {
        var processors = test.getLevel().registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST).getValueOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, Frostbound.id("festive_village_tree")));
        BlockPos corner = test.absolutePos(BlockPos.ZERO);
        int angels = 0, presents = 0;
        var turns = new HashSet<Integer>();
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(7, 9, 7))) {
            var info = new StructureTemplate.StructureBlockInfo(pos.immutable(), ModBlocks.PORCELAIN_ANGEL.get().looking(Direction.SOUTH), null);
            for (var processor : processors.list()) info = processor.processBlock(test.getLevel(), corner, corner, BlockPos.ZERO, info, new StructurePlaceSettings());
            if (info.state().is(ModTags.Blocks.GIFTS)) presents++;
            else if (info.state().is(ModBlocks.PORCELAIN_ANGEL)) {
                angels++;
                turns.add(info.state().getValue(PorcelainAngelBlock.ROTATION));
            }
        }
        test.assertTrue(presents + angels == 640 && angels > 160 && angels < 290 && turns.size() == 16, angels + " angels and " + presents + " presents under 640 trees, looking " + turns);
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

    /** Half of the floor hangs over a low step, the other half over a drop. */
    private static void piers(GameTestHelper test) {
        BlockPos floor = test.absolutePos(new BlockPos(0, 14, 0));
        var level = test.getLevel();
        BoundingBox box = BoundingBox.fromCorners(floor, floor.offset(10, 4, 10));
        for (int x = 0; x <= 10; x++) for (int z = 0; z <= 10; z++) {
            for (int y = 0; y <= 18; y++) test.setBlock(new BlockPos(x, y, z), y == 14 ? Blocks.STONE_BRICKS : y == 0 || x < 5 && y <= 11 ? Blocks.PACKED_ICE : Blocks.AIR);
        }
        // Two halves, as two chunks would place them.
        StiltVillageStructure.support(level, box, BoundingBox.fromCorners(floor.offset(0, -14, 0), floor.offset(10, 4, 5)));
        StiltVillageStructure.support(level, box, BoundingBox.fromCorners(floor.offset(0, -14, 6), floor.offset(10, 4, 10)));
        test.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(2, 12, 2));
        for (BlockPos post : new BlockPos[]{new BlockPos(5, 0, 0), new BlockPos(10, 0, 0), new BlockPos(10, 0, 10), new BlockPos(5, 0, 5)}) {
            test.assertBlockPresent(Blocks.STONE_BRICKS, post.above(1));
            for (int y = 3; y <= 13; y++) test.assertBlockPresent(Blocks.SPRUCE_LOG, post.above(y));
        }
        test.assertBlockPresent(Blocks.STRIPPED_SPRUCE_LOG, new BlockPos(7, 13, 0));
        test.assertBlockPresent(Blocks.SPRUCE_STAIRS, new BlockPos(9, 12, 10));
        test.assertBlockPresent(Blocks.AIR, new BlockPos(7, 13, 7));
        test.succeed();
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

package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Whatever looks like wood, leaves or wool behaves like it, for every block of the mod at once. */
final class MaterialTests {
    /** Kinds that do not burn on purpose, with the reason in {@code tools/assets/burning.py}. */
    private static final List<String> COLD = List.of("spectral_", "ice_bound_", "candy_cane_");

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("material_wood", () -> MaterialTests::wood);
        tests.register("material_tools", () -> MaterialTests::tools);
        tests.register("material_buckets", () -> MaterialTests::buckets);
        tests.register("material_scrap", () -> MaterialTests::scrap);
        tests.register(bus);
    }

    private static List<Block> ours() {
        return BuiltInRegistries.BLOCK.entrySet().stream().filter(e -> e.getKey().identifier().getNamespace().equals(Frostbound.MODID)).map(java.util.Map.Entry::getValue).toList();
    }

    private static String name(Block block) { return BuiltInRegistries.BLOCK.getKey(block).getPath(); }

    private static void wood(GameTestHelper t) {
        Set<String> faults = new java.util.TreeSet<>();
        int n = 0;
        for (Block block : ours()) {
            String name = name(block);
            if (COLD.stream().anyMatch(name::startsWith) || name.startsWith("stripped_ice_bound")) continue;
            BlockState s = block.defaultBlockState();
            ItemStack item = new ItemStack(block);
            boolean leaves = s.is(BlockTags.LEAVES), wooden = s.is(BlockTags.PLANKS) || s.is(BlockItemTags.LOGS_THAT_BURN.block()) || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_FENCES);
            if (!leaves && !wooden && !s.is(BlockTags.WOOL)) continue;
            n++;
            var burns = block.builtInRegistryHolder().getData(NeoForgeDataMaps.FLAMMABLE);
            if (burns == null || burns.igniteOdds() <= 0 || burns.burnOdds() <= 0) faults.add(name + " does not burn");
            if (item.isEmpty()) continue;
            if (!leaves && !item.has(DataComponents.COOKING_FUEL)) faults.add(name + " is no fuel");
            if (leaves && !item.has(DataComponents.COMPOSTABLE)) faults.add(name + " cannot be composted");
        }
        t.assertTrue(n > 30, "Only " + n + " blocks of wood, leaves and wool");
        for (Item item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            ItemStack stack = new ItemStack(item);
            if (id.getNamespace().equals(Frostbound.MODID) && COLD.stream().noneMatch(id.getPath()::startsWith) && (stack.is(ItemTags.PLANKS) || stack.is(BlockItemTags.LOGS_THAT_BURN.item())) && !stack.has(DataComponents.COOKING_FUEL)) faults.add(id.getPath() + " is no fuel");
        }
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    /** An axe strips every log that has a stripped kind, and whatever only drops for the right tool has one. */
    private static void tools(GameTestHelper t) {
        List<String> faults = new ArrayList<>();
        for (Block block : ours()) {
            String name = name(block);
            Identifier bare = Frostbound.id("stripped_" + name);
            if (BuiltInRegistries.BLOCK.containsKey(bare) && block.builtInRegistryHolder().getData(NeoForgeDataMaps.TRANSFORMABLES) == null) faults.add(name + " cannot be stripped");
            BlockState s = block.defaultBlockState();
            if (s.requiresCorrectToolForDrops() && block.defaultDestroyTime() >= 0
                && List.of(Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.NETHERITE_SWORD, Items.SHEARS).stream().noneMatch(tool -> new ItemStack(tool).isCorrectToolForDrops(s))) faults.add(name + " never drops");
        }
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    /** Every bucket of ours is poured out by a dispenser. */
    private static void buckets(GameTestHelper t) {
        List<Item> all = BuiltInRegistries.ITEM.entrySet().stream().filter(e -> e.getKey().identifier().getNamespace().equals(Frostbound.MODID) && e.getKey().identifier().getPath().endsWith("_bucket")).map(java.util.Map.Entry::getValue).toList();
        t.assertTrue(all.size() == 8, all.size() + " buckets");
        for (int k = 0; k < all.size(); k++) {
            BlockPos at = new BlockPos(2 + k % 4 * 3, 1, 3 + k / 4 * 6);
            for (Direction d : Direction.Plane.HORIZONTAL) t.setBlock(at.relative(d).above(), Blocks.STONE);
            t.setBlock(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
            t.getBlockEntity(at, DispenserBlockEntity.class).setItem(4, new ItemStack(all.get(k)));
            t.setBlock(at.below(), Blocks.REDSTONE_BLOCK);
        }
        t.runAfterDelay(12, () -> {
            List<String> faults = new ArrayList<>();
            for (int k = 0; k < all.size(); k++) {
                BlockPos at = new BlockPos(2 + k % 4 * 3, 1, 3 + k / 4 * 6);
                String name = BuiltInRegistries.ITEM.getKey(all.get(k)).getPath();
                if (t.getBlockState(at.above()).isAir() || !t.getBlockEntity(at, DispenserBlockEntity.class).getItem(4).is(Items.BUCKET)) faults.add(name + " stays in the dispenser");
                t.setBlock(at.above(), Blocks.AIR);
            }
            t.assertTrue(faults.isEmpty(), String.join("; ", faults));
            t.succeed();
        });
    }

    /** A broken piece of clockwork is two to four pieces of scrap, never more than it takes to build it again; with silk touch it stays whole. */
    private static void scrap(GameTestHelper t) {
        BlockPos at = t.absolutePos(new BlockPos(1, 1, 1));
        var magic = t.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack plain = new ItemStack(Items.IRON_PICKAXE), lucky = plain.copy(), soft = plain.copy();
        lucky.enchant(magic.getOrThrow(Enchantments.FORTUNE), 3);
        soft.enchant(magic.getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (Block block : List.of(ModBlocks.CLOCKWORK_BLOCK.get(), ModBlocks.WEATHERED_CLOCKWORK_BLOCK.get())) {
            for (int k = 0; k < 40; k++) for (ItemStack tool : List.of(plain, lucky)) {
                var got = Block.getDrops(block.defaultBlockState(), t.getLevel(), at, null, null, tool);
                int n = got.stream().mapToInt(ItemStack::getCount).sum();
                t.assertTrue(got.stream().allMatch(i -> i.is(ModItems.CLOCKWORK_SCRAP.get())) && n >= 2 && n <= 4, name(block) + " broke into " + got);
            }
            var whole = Block.getDrops(block.defaultBlockState(), t.getLevel(), at, null, null, soft);
            t.assertTrue(whole.size() == 1 && whole.getFirst().is(block.asItem()), name(block) + " with silk touch is " + whole);
        }
        t.succeed();
    }

    private MaterialTests() {}
}

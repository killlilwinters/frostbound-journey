package dev.frostbound.village;

import dev.frostbound.Frostbound;
import dev.frostbound.block.StockingBlock;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.tale.world.ParishTests;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Children, carols, small presents, stockings and the goods that not every merchant has. */
final class VillageLifeTests {
    private static final int X = 9600, Z = 9800, GROUND = ParishTests.GROUND;

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("life_children", () -> VillageLifeTests::children);
        tests.register("life_evening", () -> VillageLifeTests::evening);
        tests.register("life_stockings", () -> VillageLifeTests::stockings);
        tests.register("life_goods", () -> VillageLifeTests::goods);
        tests.register(bus);
    }

    /** They come, take one a day, and give something back. */
    private static void children(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
        ServerLevel level = t.getLevel();
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(11, 2, 11))));
        Villager child = t.spawn(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
        child.setAge(-24000);
        AABB box = new AABB(t.absolutePos(new BlockPos(7, 3, 7))).inflate(8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(child.tickCount > 40, "The far chunk sleeps"))
            .thenExecute(() -> {
                Vec3 at = child.position();
                player.teleportTo(level, at.x + (at.x > t.absolutePos(new BlockPos(7, 0, 7)).getX() ? -6 : 6), at.y, at.z, java.util.Set.of(), 0, 0, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(lollipop(), 5));
            })
            .thenWaitUntil(() -> t.assertTrue(child.distanceTo(player) < 3, "The child stays " + child.distanceTo(player) + " away"))
            .thenExecute(() -> {
                ItemStack held = player.getMainHandItem();
                int before = child.getPlayerReputation(player);
                t.assertTrue(VillageLife.treat(level, child, player, held) && held.getCount() == 4 && child.getMainHandItem().is(VillageLife.SWEETS), "It does not take the lollipop");
                t.assertTrue(child.getPlayerReputation(player) > before, "Nobody hears of it");
                t.assertTrue(!VillageLife.treat(level, child, player, held) && held.getCount() == 4, "It takes a second one");
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                child.getPersistentData().putLong("frostbound:thanks_at", level.getGameTime() + 20);
            })
            .thenWaitUntil(() -> t.assertFalse(level.getEntitiesOfClass(ItemEntity.class, box).isEmpty() && player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "It does not say thank you"))
            .thenExecute(() -> {
                level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player)).forEach(Entity::discard);
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    private static net.minecraft.world.item.Item lollipop() { return BuiltInRegistries.ITEM.getValue(Frostbound.id("small_red_lollipop")); }

    /** Under a tree beside a bell: some of them come, stand on the ground round it, and sing to the end. */
    private static void evening(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ParishTests.held(level, X, Z, true);
        ParishTests.plate(level, X, Z);
        BlockPos bell = new BlockPos(X, GROUND + 1, Z), tree = bell.offset(9, 0, 2);
        level.setBlock(bell, Blocks.BELL.defaultBlockState(), Block.UPDATE_ALL);
        for (int y = 0; y < 11; y++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            boolean trunk = dx == 0 && dz == 0 && y < 10;
            if (trunk || y > 0 && Math.hypot(dx, dz) < 4.4 - y * 0.4) level.setBlock(tree.offset(dx, y, dz), trunk ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), Block.UPDATE_ALL);
        }
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(bell.offset(-6, 0, -3)));
        List<Villager> folk = new ArrayList<>();
        VillageLife.Concert[] concert = {null};
        t.startSequence()
            .thenExecuteAfter(25, () -> {
                for (int k = 0; k < 6; k++) {
                    Villager v = new Villager(EntityTypes.VILLAGER, level);
                    v.snapTo(Vec3.atBottomCenterOf(bell.offset(-9 + k, 0, 5 + k % 3)), 0, 0);
                    v.setPersistenceRequired();
                    level.addFreshEntity(v);
                    folk.add(v);
                }
            })
            .thenWaitUntil(() -> t.assertTrue(folk.stream().allMatch(v -> v.tickCount > 5), "They sleep"))
            .thenExecute(() -> {
                concert[0] = VillageLife.gather(level, bell, player);
                t.assertTrue(concert[0] != null && concert[0].singers.size() == 5, "Nobody wants to sing");
                t.assertTrue(Math.hypot(concert[0].heart.x - tree.getX(), concert[0].heart.z - tree.getZ()) < 2, "They do not find the tree: " + concert[0].heart.subtract(Vec3.atLowerCornerOf(tree)));
                for (BlockPos p : concert[0].places) t.assertTrue(p.getY() == GROUND + 1 && level.getBlockState(p).isAir(), "Somebody is to stand at " + p.subtract(bell));
            })
            .thenWaitUntil(() -> t.assertTrue(concert[0].begun, concert[0].arrived() + " of 5 have come"))
            .thenExecuteAfter(120, () -> {
                t.assertTrue(concert[0].arrived() >= 4, "Only " + concert[0].arrived() + " still stand there in the middle of the tune");
                Villager friend = folk.stream().filter(v -> !concert[0].singers.contains(v)).findFirst().orElseThrow();
                friend.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, 20);
                Vec3 near = friend.position().add(-3, 0, 0);
                player.teleportTo(level, near.x, near.y, near.z, java.util.Set.of(), 0, 0, true);
                t.assertTrue(VillageLife.present(level, player, 77), "Nobody thinks of them");
            })
            .thenWaitUntil(() -> t.assertFalse(level.getEntitiesOfClass(ItemEntity.class, new AABB(bell).inflate(24)).isEmpty() && player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "Nothing is thrown"))
            .thenWaitUntil(() -> t.assertTrue(concert[0].arrived() == 0, "They never stop"))
            .thenExecute(() -> {
                level.getEntitiesOfClass(Entity.class, new AABB(bell).inflate(26), e -> !(e instanceof Player)).forEach(Entity::discard);
                CitadelTests.leave(player);
                ParishTests.plate(level, X, Z);
                ParishTests.held(level, X, Z, false);
            })
            .thenSucceed();
    }

    /** Only where a fire burns, one for everybody, and all of it can be taken out again. */
    private static void stockings(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos bed = t.absolutePos(new BlockPos(3, 2, 3));
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(bed));
        AABB box = new AABB(bed).inflate(8);
        for (int x = 2; x <= 4; x++) level.setBlockAndUpdate(bed.offset(x - 3, 1, 3), Blocks.STONE.defaultBlockState());
        BlockState hung = ModBlocks.RED_STOCKING.get().defaultBlockState().setValue(StockingBlock.FACING, Direction.NORTH);
        BlockPos one = bed.offset(-1, 1, 2), two = bed.offset(1, 1, 2);
        level.setBlockAndUpdate(one, hung);
        level.setBlockAndUpdate(two, hung);
        t.assertFalse(StockingBlock.visit(level, player, bed), "Somebody comes to a cold house");
        level.setBlockAndUpdate(bed.offset(0, 0, 2), Blocks.CAMPFIRE.defaultBlockState());
        t.assertTrue(StockingBlock.visit(level, player, bed), "Nobody comes");
        boolean first = level.getBlockState(one).getValue(StockingBlock.FILLED), second = level.getBlockState(two).getValue(StockingBlock.FILLED);
        t.assertTrue(first ^ second, "Filled: " + first + ", " + second);
        BlockPos full = first ? one : two;
        level.getBlockState(full).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(full), Direction.NORTH, full, false));
        t.assertFalse(level.getBlockState(full).getValue(StockingBlock.FILLED), "It is still full");
        t.assertTrue(level.getEntitiesOfClass(ItemEntity.class, box).size() >= 2, "Only " + level.getEntitiesOfClass(ItemEntity.class, box).size() + " things were in it");
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
        level.setBlockAndUpdate(full, hung.setValue(StockingBlock.FILLED, true));
        level.destroyBlock(full, true);
        t.assertTrue(level.getEntitiesOfClass(ItemEntity.class, box).size() >= 3, "Whoever takes a full stocking off the wall loses what is in it");
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
        CitadelTests.leave(player);
        t.succeed();
    }

    /** By chance, but not too seldom: the pickaxe that takes crystals whole, and the book. The star is there only while it storms. */
    private static void goods(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        var merchant = BuiltInRegistries.VILLAGER_PROFESSION.get(Frostbound.id("winter_merchant")).orElseThrow();
        TreeMap<String, Integer> sold = new TreeMap<>();
        for (int k = 0; k < 40; k++) for (int step : new int[] {2, 4, 5}) {
            Villager v = new Villager(EntityTypes.VILLAGER, level);
            v.setVillagerData(v.getVillagerData().withProfession(merchant).withLevel(step));
            for (var offer : v.getOffers()) {
                ItemStack it = offer.getResult();
                if (it.is(Items.IRON_PICKAXE)) {
                    t.assertTrue(it.getEnchantments().getLevel(silk) == 1 && it.has(DataComponents.ITEM_NAME), "It cuts no crystals: " + it);
                    sold.merge("pickaxe", 1, Integer::sum);
                }
                if (it.is(Items.ENCHANTED_BOOK)) {
                    t.assertTrue(it.getOrDefault(DataComponents.STORED_ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).getLevel(silk) == 1, "The wrong book: " + it);
                    sold.merge("book", 1, Integer::sum);
                }
                if (it.is(ModBlocks.BLUE_GIFT_BLOCK.asItem())) sold.merge("gift", 1, Integer::sum);
                if (offer.getBaseCostA().is(VillageLife.SWEETS)) sold.merge("lollipops", 1, Integer::sum);
            }
        }
        for (String what : List.of("pickaxe", "book", "gift", "lollipops")) t.assertTrue(sold.getOrDefault(what, 0) >= 6 && (what.equals("lollipops") || sold.get(what) < 40), "Of 40 merchants so many deal in it: " + sold);
        for (var job : List.of(VillagerProfession.FARMER, VillagerProfession.CARTOGRAPHER)) for (int step = 2; step <= 5; step++) {
            Villager v = new Villager(EntityTypes.VILLAGER, level);
            v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job)).withLevel(step));
            t.assertFalse(v.getOffers().isEmpty() && job == VillagerProfession.FARMER, "Nothing to trade at " + step);
        }
        Villager v = new Villager(EntityTypes.VILLAGER, level);
        v.setVillagerData(v.getVillagerData().withProfession(merchant).withLevel(1));
        int usual = v.getOffers().size();
        WinterVillagers.stormGoods(v, true);
        WinterVillagers.stormGoods(v, true);
        t.assertTrue(v.getOffers().size() == usual + 1 && v.getOffers().getLast().getResult().is(ModItems.RAW_AURORA_STAR.get()), "No star in the storm");
        WinterVillagers.stormGoods(v, false);
        t.assertTrue(v.getOffers().size() == usual, "The star stays");
        for (String path : List.of("childs_thanks", "village_present", "stocking", "hero_of_the_village/winter_merchant_gift", "hero_of_the_village/pyrotechnician_gift", "hero_of_the_village/fair_croupier_gift"))
            t.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/" + path))) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Nothing in " + path);
        t.succeed();
    }

    private VillageLifeTests() {}
}

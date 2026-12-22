package dev.frostbound.nether;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The frozen Nether's mobs, one rule of spec section 11 at a time, in the barrier box the other mobs are tested in. */
final class NetherGameTests {
    private record Case(int maxTicks, Consumer<GameTestHelper> body) {}

    private static final Map<String, Case> CASES = new LinkedHashMap<>();
    private static final BlockPos WEST = new BlockPos(3, 1, 7), EAST = new BlockPos(11, 1, 7), MIDDLE = new BlockPos(7, 1, 7);

    static {
        CASES.put("nether_roster", new Case(80, NetherGameTests::roster));
        CASES.put("nether_blaze_flash_freezes", new Case(600, NetherGameTests::blazeFreezes));
        CASES.put("nether_shield_stops_bolts", new Case(60, NetherGameTests::shieldStops));
        CASES.put("nether_blows_chill", new Case(60, NetherGameTests::blowsChill));
        CASES.put("nether_strays_turn_cold", new Case(100, NetherGameTests::straysTurnCold));
        CASES.put("nether_spawners_turn_cold", new Case(40, NetherGameTests::spawnersTurnCold));
        CASES.put("nether_barter", new Case(500, NetherGameTests::barter));
        CASES.put("nether_sleet_charge", new Case(100, NetherGameTests::sleetCharge));
        CASES.put("nether_ghast_return_to_sender", new Case(100, NetherGameTests::returnToSender));
        CASES.put("nether_cryo_slime_splits", new Case(100, NetherGameTests::slimeSplits));
    }

    private NetherGameTests() {}

    static void register(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> functions = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        CASES.forEach((name, c) -> functions.register(name, c::body));
        functions.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var environment = event.registerEnvironment(Frostbound.id("nether"));
            CASES.forEach((name, c) -> event.registerTest(Frostbound.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, Frostbound.id(name)), new TestData<>(environment, Frostbound.id("test/arena"), c.maxTicks(), 1, true))));
        });
    }

    private static void roster(GameTestHelper test) {
        int i = 0;
        for (var holder : NetherMobs.ALL) {
            Mob mob = test.spawnWithNoFreeWill(holder.get(), new BlockPos(3 + i % 3 * 4, 1, 3 + i / 3 * 7));
            i++;
            String name = holder.getId().getPath();
            var table = holder.get().getDefaultLootTable();
            test.assertTrue(table.isPresent() && test.getLevel().getServer().reloadableRegistries().getLootTable(table.get()) != LootTable.EMPTY, name + " has no loot table");
            test.assertTrue(SpawnEggItem.byId(holder.get()).isPresent(), name + " has no spawn egg");
            test.assertFalse(mob.canFreeze(), name + " must not feel the cold");
            test.runAfterDelay(50, () -> test.assertTrue(mob.isAlive(), name + " did not survive standing still"));
        }
        test.runAfterDelay(55, test::succeed);
    }

    private static Mob target(GameTestHelper test, BlockPos pos) {
        Mob golem = test.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, pos);
        golem.setPersistenceRequired();
        return golem;
    }

    private static void blazeFreezes(GameTestHelper test) {
        Mob victim = target(test, EAST);
        IceBlaze blaze = test.spawn(NetherMobs.ICE_BLAZE.get(), WEST);
        double walking = victim.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        test.onEachTick(() -> blaze.setTarget(victim));
        test.succeedWhen(() -> {
            test.assertTrue(victim.hasEffect(ModEffects.FLASH_FREEZE), "No bolt has frozen the golem");
            test.assertTrue(victim.hasEffect(MobEffects.MINING_FATIGUE), "Flash Freeze must bring Mining Fatigue");
            double frozen = victim.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            test.assertTrue(frozen < walking * 0.75, "Flash Freeze must slow like Slowness II, speed is " + frozen + " of " + walking);
        });
    }

    private static void shieldStops(GameTestHelper test) {
        Mob guard = test.spawnWithNoFreeWill(EntityTypes.PILLAGER, EAST);
        guard.setYRot(90.0F);
        guard.setYHeadRot(90.0F);
        guard.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        guard.startUsingItem(InteractionHand.OFF_HAND);
        Mob open = test.spawnWithNoFreeWill(EntityTypes.PILLAGER, EAST.north(4));
        IceBlaze blaze = test.spawnWithNoFreeWill(NetherMobs.ICE_BLAZE.get(), WEST);
        test.runAfterDelay(10, () -> {
            for (Mob victim : List.of(guard, open)) {
                FlashBolt bolt = new FlashBolt(blaze, new Vec3(1.0, 0.0, 0.0));
                bolt.setPos(victim.getX() - 3.0, victim.getY() + 1.0, victim.getZ());
                test.getLevel().addFreshEntity(bolt);
            }
        });
        test.runAfterDelay(40, () -> {
            test.assertTrue(open.hasEffect(ModEffects.FLASH_FREEZE), "The one without a shield must freeze");
            test.assertFalse(guard.hasEffect(ModEffects.FLASH_FREEZE), "The shield did not stop the freeze");
            test.succeed();
        });
    }

    private static void blowsChill(GameTestHelper test) {
        Mob victim = target(test, EAST);
        IcePiglinBrute brute = test.spawnWithNoFreeWill(NetherMobs.ICE_PIGLIN_BRUTE.get(), EAST.west(2));
        brute.doHurtTarget(test.getLevel(), victim);
        test.assertTrue(victim.hasEffect(ModEffects.CHILLED), "A brute's blow must chill");
        test.assertTrue(brute.is(EntityTypes.PIGLIN_BRUTE), "Piglins must recognise their brute");
        test.succeed();
    }

    private static void straysTurnCold(GameTestHelper test) {
        Mob brute = test.spawnWithNoFreeWill(EntityTypes.PIGLIN_BRUTE, WEST);
        brute.setCustomName(Component.literal("Grunt"));
        brute.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_AXE));
        brute.setHealth(31.0F);
        Mob cold = NetherMobs.freeze(brute);
        test.assertTrue(cold instanceof IcePiglinBrute, "The brute did not turn cold");
        test.assertTrue(cold.getHealth() == 31.0F && cold.getMainHandItem().is(Items.GOLDEN_AXE) && "Grunt".equals(cold.getName().getString()), "It lost its name, axe or wounds");

        Mob strider = test.spawnWithNoFreeWill(EntityTypes.STRIDER, EAST);
        Mob jockey = test.spawnWithNoFreeWill(EntityTypes.ZOMBIFIED_PIGLIN, EAST);
        jockey.startRiding(strider, true, false);
        test.succeedWhen(() -> {
            test.assertEntityNotPresent(EntityTypes.ZOMBIFIED_PIGLIN);
            test.assertTrue(strider.getFirstPassenger() instanceof ZombifiedIcePiglin, "The jockey fell off");
        });
    }

    private static void spawnersTurnCold(GameTestHelper test) {
        test.setBlock(MIDDLE, Blocks.SPAWNER);
        SpawnerBlockEntity spawner = test.getBlockEntity(MIDDLE, SpawnerBlockEntity.class);
        spawner.setEntityId(EntityTypes.BLAZE, test.getLevel().getRandom());
        var registries = test.getLevel().registryAccess();
        test.assertTrue(NetherMobs.freezeSpawner(spawner, registries), "The blaze spawner was left alone");
        String data = spawner.saveCustomOnly(registries).toString();
        test.assertTrue(data.contains("frostbound:ice_blaze") && !data.contains("minecraft:blaze"), "The spawner still holds " + data);
        test.succeed();
    }

    private static void barter(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        IcePiglin piglin = test.spawn(NetherMobs.ICE_PIGLIN.get(), MIDDLE);
        piglin.setImmuneToZombification(true);
        piglin.setBaby(false);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.PIGLIN_BARTERING);
        List<ItemStack> goods = new ArrayList<>();
        for (int i = 0; i < 1500; i++) {
            goods.addAll(table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, piglin).create(LootContextParamSets.PIGLIN_BARTER)));
        }
        for (Item item : List.of(Items.GLOWSTONE_DUST, ModItems.HOT_COCOA_MUG.get(), ModItems.RAW_AURORA_STAR.get(), Items.OBSIDIAN)) {
            test.assertTrue(goods.stream().anyMatch(stack -> stack.is(item)), "1500 ingots never bought " + item);
        }
        test.assertTrue(goods.stream().anyMatch(stack -> stack.has(DataComponents.STORED_ENCHANTMENTS)
            && stack.get(DataComponents.STORED_ENCHANTMENTS).keySet().stream().anyMatch(e -> e.is(Frostbound.id("snowshoes")))), "No Snowshoes book");

        test.spawnItem(Items.GOLD_INGOT, MIDDLE.east());
        test.succeedWhen(() -> test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, piglin.getBoundingBox().inflate(8.0)).stream()
            .anyMatch(e -> !e.getItem().is(Items.GOLD_INGOT)), "The piglin has not handed anything over"));
    }

    private static void sleetCharge(GameTestHelper test) {
        Mob victim = target(test, MIDDLE);
        LivingEntity thrower = test.makeMockPlayer(GameType.SURVIVAL);
        test.setBlock(MIDDLE.east(2), Blocks.GLASS);
        SleetCharge.launch(thrower, victim.position().add(0.0, 5.0, 0.0), new Vec3(0.0, -1.0, 0.0), 0.6);
        test.succeedWhen(() -> {
            test.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.hasEffect(ModEffects.CHILLED), "The charge must hurt and chill");
            test.assertBlockPresent(Blocks.GLASS, MIDDLE.east(2));
        });
        SleetCharge.launch(thrower, Vec3.atCenterOf(test.absolutePos(new BlockPos(3, 4, 3))), new Vec3(0.0, -1.0, 0.0), 0.6);
        test.runAfterDelay(20, () -> test.assertBlockPresent(Blocks.SNOW, new BlockPos(3, 1, 3)));
    }

    private static void returnToSender(GameTestHelper test) {
        FrostGhast ghast = test.spawnWithNoFreeWill(NetherMobs.FROST_GHAST.get(), new BlockPos(9, 2, 7));
        Vec3 from = Vec3.atCenterOf(test.absolutePos(new BlockPos(2, 4, 7)));
        SleetCharge.launch(test.makeMockPlayer(GameType.SURVIVAL), from, ghast.getBoundingBox().getCenter().subtract(from), 0.6);
        test.succeedWhen(() -> test.assertFalse(ghast.isAlive(), "A charge batted back must fell the ghast"));
    }

    private static void slimeSplits(GameTestHelper test) {
        CryoSlime slime = test.spawnWithNoFreeWill(NetherMobs.CRYO_SLIME.get(), MIDDLE);
        slime.setSize(2, true);
        slime.hurtServer(test.getLevel(), test.getLevel().damageSources().generic(), 1000.0F);
        test.succeedWhen(() -> {
            var small = test.getLevel().getEntitiesOfClass(CryoSlime.class, slime.getBoundingBox().inflate(6.0), s -> s.isAlive() && s.getSize() == 1);
            test.assertTrue(small.size() >= 2, "It must break into smaller cryo-slimes");
        });
    }
}

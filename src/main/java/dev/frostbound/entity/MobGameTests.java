package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.animal.Reindeer;
import dev.frostbound.entity.golem.NutcrackerGolem;
import dev.frostbound.entity.mob.FrostBrute;
import dev.frostbound.entity.mob.FrostPillager;
import dev.frostbound.entity.mob.FrostWraith;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.mob.UndeadIceman;
import dev.frostbound.entity.projectile.FrostArrow;
import dev.frostbound.entity.projectile.SnowballGrenade;
import dev.frostbound.entity.vehicle.Sled;
import dev.frostbound.registry.ModEffects;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every creature's signature move, checked in a snow-floored box of barriers (structure {@code test/arena}, 15x8x15). */
final class MobGameTests {
    private record Case(int maxTicks, Consumer<GameTestHelper> body) {}

    private static final Map<String, Case> CASES = new LinkedHashMap<>();

    static {
        CASES.put("mob_roster", new Case(80, MobGameTests::roster));
        CASES.put("mob_ice_walker_chills", new Case(400, MobGameTests::walkerChills));
        CASES.put("mob_ice_archer_shards", new Case(500, MobGameTests::archerLeavesShards));
        CASES.put("mob_frost_wraith_phases", new Case(200, MobGameTests::wraithPhases));
        CASES.put("mob_goblin_steals", new Case(400, MobGameTests::goblinSteals));
        CASES.put("mob_pillager_fires_and_calls", new Case(500, MobGameTests::pillagerSquad));
        CASES.put("mob_brute_hits_hard", new Case(400, MobGameTests::bruteHitsHard));
        CASES.put("mob_warden_hits_hard", new Case(400, MobGameTests::wardenHitsHard));
        CASES.put("mob_iceman_lurks", new Case(900, MobGameTests::icemanLurks));
        CASES.put("mob_nutcracker_guards", new Case(400, MobGameTests::nutcrackerGuards));
        CASES.put("mob_golem_building", new Case(60, MobGameTests::golemBuilding));
        CASES.put("mob_snow_golem_dressing", new Case(400, MobGameTests::snowGolemDressing));
        CASES.put("mob_reindeer_taming", new Case(200, MobGameTests::reindeerTaming));
        CASES.put("mob_ice_weapons", new Case(200, MobGameTests::iceWeapons));
        CASES.put("mob_burst_walls", new Case(100, MobGameTests::burstWalls));
        CASES.put("mob_low_ceiling", new Case(400, MobGameTests::lowCeiling));
        CASES.put("mob_sled", new Case(60, MobGameTests::sled));
    }

    private MobGameTests() {}

    static void register(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> functions = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        CASES.forEach((name, c) -> functions.register(name, c::body));
        functions.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var environment = event.registerEnvironment(Frostbound.id("mobs"));
            var quiet = event.registerEnvironment(Frostbound.id("mobs_quiet"));                                       // a battle cry carries as far as the arena next door and would wake the sleeper
            CASES.forEach((name, c) -> event.registerTest(Frostbound.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, Frostbound.id(name)),
                new TestData<>(name.equals("mob_iceman_lurks") ? quiet : environment, Frostbound.id("test/arena"), c.maxTicks(), 1, true))));
        });
    }

    /** A lump of ice that bursts on a wall hurts whoever stands before it and nobody behind it. */
    private static void burstWalls(GameTestHelper test) {
        for (BlockPos p : BlockPos.betweenClosed(1, 1, 7, 13, 4, 7)) test.setBlock(p, Blocks.STONE);
        Mob before = test.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 1, 6)), behind = test.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(7, 1, 8));
        var chunk = ModEntities.ICE_CHUNK.get().create(test.getLevel(), EntitySpawnReason.EVENT);
        Vec3 from = test.absoluteVec(new Vec3(7.5, 2.0, 3.5));
        chunk.snapTo(from.x, from.y, from.z);
        chunk.setDeltaMovement(test.absoluteVec(new Vec3(7.5, 2.0, 4.5)).subtract(from));
        test.getLevel().addFreshEntity(chunk);
        test.startSequence().thenWaitUntil(() -> test.assertTrue(chunk.isRemoved(), "It flies on")).thenExecute(() -> {
            test.assertTrue(before.getHealth() < before.getMaxHealth(), "Nobody is hurt before the wall");
            test.assertTrue(behind.getHealth() == behind.getMaxHealth(), "It hurts through the wall");
        }).thenSucceed();
    }

    /** Under a ceiling of three blocks the throw of the brute reaches somebody all the same. */
    private static void lowCeiling(GameTestHelper test) {
        for (BlockPos p : BlockPos.betweenClosed(1, 4, 1, 13, 4, 13)) test.setBlock(p, Blocks.STONE);
        FrostBrute brute = test.spawnWithNoFreeWill(ModEntities.FROST_BRUTE.get(), new BlockPos(3, 1, 7));
        Mob cow = test.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, 1, 7));
        test.startSequence().thenExecuteAfter(5, () -> { for (int k = 0; k < 5; k++) brute.hurlIce(test.getLevel(), cow); })
            .thenWaitUntil(() -> test.assertTrue(cow.getHealth() < cow.getMaxHealth(), "It bursts against the ceiling")).thenSucceed();
    }

    private static final BlockPos WEST = new BlockPos(3, 1, 7);
    private static final BlockPos EAST = new BlockPos(11, 1, 7);

    // ------------------------------------------------------------------------------------------------------ the roster
    /** Every id in docs/ENTITIES.md for this milestone ticks without trouble and has loot and a spawn egg. */
    private static void roster(GameTestHelper test) {
        List<DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>>> all = List.of(ModEntities.REINDEER, ModEntities.FESTIVE_LLAMA,
            ModEntities.FESTIVE_SNOW_GOLEM, ModEntities.NUTCRACKER_GOLEM, ModEntities.ICE_WALKER, ModEntities.ICE_ARCHER, ModEntities.FROST_WRAITH,
            ModEntities.SNOWBALL_GOBLIN, ModEntities.FROST_PILLAGER, ModEntities.FROST_BRUTE, ModEntities.UNDEAD_ICEMAN,
            ModEntities.UNDEAD_ICE_ARCHER, ModEntities.LABYRINTH_WARDEN);
        int i = 0;
        for (var holder : all) {
            Mob mob = test.spawnWithNoFreeWill(holder.get(), new BlockPos(2 + i % 5 * 2, 1, 2 + i / 5 * 4));
            i++;
            String name = holder.getId().getPath();
            var key = holder.get().getDefaultLootTable();
            test.assertTrue(key.isPresent() && test.getLevel().getServer().reloadableRegistries().getLootTable(key.get()) != LootTable.EMPTY,
                name + " has no loot table");
            test.assertTrue(SpawnEggs.has(holder.get()), name + " has no spawn egg");
            test.runAfterDelay(50, () -> test.assertTrue(mob.isAlive(), name + " did not survive standing still"));
        }
        test.runAfterDelay(55, test::succeed);
    }

    private static final class SpawnEggs {
        static boolean has(EntityType<?> type) {
            return net.minecraft.world.item.SpawnEggItem.byId(type).isPresent();
        }
    }

    // ----------------------------------------------------------------------------------------------------- the Legion
    private static LivingEntity sturdyTarget(GameTestHelper test, BlockPos pos) {
        Mob golem = test.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, pos);
        golem.setPersistenceRequired();
        return golem;
    }

    /** Spawned the way the game does it, weapons included. */
    private static <T extends Mob> T fighter(GameTestHelper test, DeferredHolder<EntityType<?>, EntityType<T>> type, BlockPos pos) {
        return test.spawn(type.get(), pos, EntitySpawnReason.EVENT);
    }

    private static void walkerChills(GameTestHelper test) {
        LivingEntity victim = sturdyTarget(test, EAST);
        fighter(test, ModEntities.ICE_WALKER, WEST);
        test.succeedWhen(() -> {
            test.assertTrue(victim.getHealth() < victim.getMaxHealth(), "The walker has not landed a hit");
            test.assertTrue(victim.hasEffect(ModEffects.CHILLED), "The hit did not chill");
        });
    }

    private static void archerLeavesShards(GameTestHelper test) {
        LivingEntity victim = sturdyTarget(test, EAST);
        fighter(test, ModEntities.ICE_ARCHER, WEST);
        test.succeedWhen(() -> {
            test.assertTrue(victim.hasEffect(ModEffects.CHILLED), "No freezing arrow has struck");
            boolean shards = BlockPos.betweenClosedStream(new BlockPos(1, 1, 1), new BlockPos(13, 3, 13))
                .anyMatch(p -> test.getBlockState(p).is(MobItems.FROST_SHARDS.get()));
            test.assertTrue(shards, "No frost shards on the ground");
        });
    }

    private static void wraithPhases(GameTestHelper test) {
        FrostWraith wraith = test.spawn(ModEntities.FROST_WRAITH.get(), new BlockPos(7, 2, 7));
        var level = test.getLevel();
        test.runAfterDelay(30, () -> {
            test.assertTrue(wraith.hurtServer(level, level.damageSources().generic(), 3.0F), "The first blow must land");
            test.assertTrue(wraith.isPhased(), "The wraith must phase when hit");
            wraith.damageCooldownTime = 0;
            float health = wraith.getHealth();
            test.assertFalse(wraith.hurtServer(level, level.damageSources().generic(), 3.0F), "A phased wraith cannot be hurt");
            test.assertTrue(wraith.getHealth() == health, "A phased wraith lost health");
            test.succeedWhen(() -> test.assertFalse(wraith.isPhased(), "The wraith is still phased"));
        });
    }

    private static void goblinSteals(GameTestHelper test) {
        SnowballGoblin goblin = fighter(test, ModEntities.SNOWBALL_GOBLIN, WEST);
        test.spawnItem(Items.DIAMOND, EAST).setNoPickUpDelay();
        test.startSequence()
            .thenWaitUntil(() -> test.assertTrue(goblin.hasLoot(), "The goblin has not grabbed the diamond"))
            .thenExecute(() -> {
                test.assertItemEntityNotPresent(Items.DIAMOND);
                goblin.kill(test.getLevel());
            })
            .thenWaitUntil(() -> test.assertItemEntityPresent(Items.DIAMOND))
            .thenSucceed();
    }

    private static void pillagerSquad(GameTestHelper test) {
        LivingEntity victim = sturdyTarget(test, EAST);
        FrostPillager pillager = fighter(test, ModEntities.FROST_PILLAGER, WEST);
        // They may climb out beyond the arena walls, where nobody is counted before the land is awake.
        var here = pillager.blockPosition();
        for (int cx = here.getX() - 14 >> 4; cx <= here.getX() + 14 >> 4; cx++) for (int cz = here.getZ() - 14 >> 4; cz <= here.getZ() + 14 >> 4; cz++) test.getLevel().setChunkForced(cx, cz, true);
        test.startSequence()
            .thenWaitUntil(() -> test.assertTrue(victim.getHealth() < victim.getMaxHealth(), "No Frost Bolt has struck"))
            .thenExecute(() -> {
                int came = LegionSpawns.muster( // tests run side by side, so the crowd limit would count the neighbours
                    test.getLevel(), pillager, victim, 2);
                test.assertTrue(came == 2, "Expected two reinforcements, got " + came);
            })
            .thenWaitUntil(() -> {                                                                        // and do not let them wander into other tests
                var walkers = test.getLevel().getEntities(ModEntities.ICE_WALKER.get(), pillager.getBoundingBox().inflate(14.0), w -> w.getTarget() == victim);
                test.assertTrue(walkers.size() >= 2, "Only " + walkers.size() + " reinforcements answer the horn");
                walkers.forEach(Mob::discard);
            })
            .thenSucceed();
    }

    private static void bruteHitsHard(GameTestHelper test) {
        LivingEntity victim = sturdyTarget(test, EAST);
        FrostBrute brute = fighter(test, ModEntities.FROST_BRUTE, WEST);
        Mob friend = test.spawnWithNoFreeWill(ModEntities.ICE_WALKER.get(), new BlockPos(12, 1, 9));
        test.succeedWhen(() -> {
            test.assertTrue(victim.getHealth() <= victim.getMaxHealth() - 12.0F, "The brute has barely scratched its target");
            test.assertTrue(friend.getHealth() == friend.getMaxHealth() && brute.isAlive(), "The brute must spare its own side");
        });
    }

    private static void wardenHitsHard(GameTestHelper test) {
        LivingEntity victim = sturdyTarget(test, EAST);
        fighter(test, ModEntities.LABYRINTH_WARDEN, WEST);
        test.succeedWhen(() -> test.assertTrue(victim.getHealth() <= victim.getMaxHealth() - 12.0F, "The Warden has barely scratched its target"));
    }

    private static void icemanLurks(GameTestHelper test) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 13, 4, 13)) { // a dark crypt, high enough for a golem's head
            if (pos.getY() == 4 || pos.getX() == 1 || pos.getX() == 13 || pos.getZ() == 1 || pos.getZ() == 13) test.setBlock(pos, Blocks.DEEPSLATE_BRICKS);
        }
        UndeadIceman iceman = fighter(test, ModEntities.UNDEAD_ICEMAN, WEST);
        test.startSequence()
            .thenWaitUntil(() -> test.assertTrue(iceman.isLurking(), "The Ice Man never settles down to lurk"))
            .thenExecute(() -> { // he strolls around before he settles, so the prey comes to him
                BlockPos lair = test.relativePos(iceman.blockPosition());
                sturdyTarget(test, lair.getX() < 7 ? lair.east(3) : lair.west(3));
            })
            .thenWaitUntil(() -> test.assertTrue(!iceman.isLurking() && iceman.getTarget() != null, "The Ice Man slept through its prey"))
            .thenSucceed();
    }

    // ---------------------------------------------------------------------------------------------------- the defenders
    private static void nutcrackerGuards(GameTestHelper test) {
        NutcrackerGolem golem = fighter(test, ModEntities.NUTCRACKER_GOLEM, WEST);
        Mob foe = fighter(test, ModEntities.ICE_WALKER, EAST);
        test.succeedWhen(() -> {
            test.assertFalse(foe.isAlive(), "The Ice Walker still stands");
            test.assertTrue(golem.isAlive(), "The Nutcracker lost to a single Ice Walker");
        });
    }

    private static void golemBuilding(GameTestHelper test) {
        BlockPos base = new BlockPos(4, 1, 4);
        test.setBlock(base, Blocks.SNOW_BLOCK);
        test.setBlock(base.above(), Blocks.SNOW_BLOCK);
        test.setBlock(base.above(2), MobItems.CARVED_HOLIDAY_PUMPKIN.get());
        test.assertEntityPresent(ModEntities.FESTIVE_SNOW_GOLEM.get());
        test.assertBlockPresent(Blocks.AIR, base.above(2));

        BlockPos feet = new BlockPos(10, 1, 10);
        for (BlockPos pos : List.of(feet, feet.above(), feet.above().west(), feet.above().east())) test.setBlock(pos, Blocks.IRON_BLOCK);
        test.setBlock(feet.above(2), MobItems.CARVED_HOLIDAY_PUMPKIN.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH));
        Player builder = holding(test, MobItems.CLOCKWORK_HEART.get(), 1);
        test.useBlock(feet.above(2), builder);
        test.assertEntityPresent(ModEntities.NUTCRACKER_GOLEM.get());
        test.assertBlockPresent(Blocks.AIR, feet.above());
        test.assertTrue(builder.getMainHandItem().isEmpty(), "The heart must be used up");
        test.succeed();
    }

    private static void snowGolemDressing(GameTestHelper test) {
        Mob plain = test.spawnWithNoFreeWill(EntityTypes.SNOW_GOLEM, WEST);
        holding(test, MobItems.FESTIVE_SCARF.get(), 1).interactOn(plain, InteractionHand.MAIN_HAND, Vec3.ZERO);
        test.assertEntityPresent(ModEntities.FESTIVE_SNOW_GOLEM.get());
        test.assertEntityNotPresent(EntityTypes.SNOW_GOLEM);
        test.killAllEntitiesOfClass(Mob.class);
        // And one with a will of its own: its packed snowballs must actually hurt.
        test.runAfterDelay(5, () -> {
            test.spawn(ModEntities.FESTIVE_SNOW_GOLEM.get(), WEST);
            Mob zombie = test.spawnWithNoFreeWill(EntityTypes.HUSK, EAST);
            test.succeedWhen(() -> test.assertTrue(zombie.getHealth() < zombie.getMaxHealth() - 3.0F, "The snowballs do no damage"));
        });
    }

    // ------------------------------------------------------------------------------------------------ mounts and tools
    private static Player holding(GameTestHelper test, Item item, int count) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
        return player;
    }

    private static void reindeerTaming(GameTestHelper test) {
        Reindeer deer = test.spawnWithNoFreeWill(ModEntities.REINDEER.get(), WEST);
        Player player = holding(test, MobItems.SNOW_LICHEN.get().asItem(), 64);
        for (int i = 0; i < 64 && !deer.isTamed(); i++) deer.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertTrue(deer.isTamed(), "Sixty-four helpings of lichen did not win the reindeer over");
        test.assertTrue(player.getMainHandItem().getCount() < 64, "The lichen was not eaten");
        test.assertTrue(deer.isEquippableInSlot(new ItemStack(Items.SADDLE), net.minecraft.world.entity.EquipmentSlot.SADDLE), "A reindeer must take a saddle");
        deer.setRedNose(true);
        deer.setNoAi(false);
        test.succeedWhen(() -> test.assertTrue(BlockPos.betweenClosedStream(new BlockPos(1, 1, 1), new BlockPos(13, 5, 13))
            .anyMatch(p -> test.getBlockState(p).is(MobItems.REINDEER_GLOW.get())), "The red nose casts no light"));
    }

    private static void iceWeapons(GameTestHelper test) {
        var level = test.getLevel();
        Player player = holding(test, MobItems.ICICLE_BLADE.get(), 1);
        LivingEntity victim = sturdyTarget(test, EAST);
        ItemStack blade = player.getMainHandItem();
        blade.hurtEnemy(victim, player);
        test.assertTrue(victim.hasEffect(ModEffects.CHILLED), "The Icicle Blade must chill");
        var bow = new ItemStack(MobItems.CRYSTALLINE_BOW.get());
        var plain = new net.minecraft.world.entity.projectile.arrow.Arrow(level, player, new ItemStack(Items.ARROW), bow);
        test.assertTrue(MobItems.CRYSTALLINE_BOW.get().customArrow(plain, new ItemStack(Items.ARROW), bow) instanceof FrostArrow, "The bow must fire freezing arrows");

        Mob husk = test.spawnWithNoFreeWill(EntityTypes.HUSK, WEST);
        SnowballGrenade grenade = new SnowballGrenade(level, player, new ItemStack(MobItems.SNOWBALL_GRENADE.get()));
        grenade.setPos(husk.position().add(0.0, 3.5, 0.0));
        grenade.setDeltaMovement(0.0, -0.6, 0.0);
        level.addFreshEntity(grenade);
        test.succeedWhen(() -> {
            test.assertTrue(husk.getHealth() < husk.getMaxHealth(), "The grenade did not hurt");
            test.assertTrue(BlockPos.betweenClosedStream(WEST.offset(-2, 0, -2), WEST.offset(2, 1, 2)).anyMatch(p -> test.getBlockState(p).is(Blocks.SNOW)),
                "The grenade left no snow");
        });
    }

    private static void sled(GameTestHelper test) {
        Sled sled = test.spawn(ModEntities.SLED.get(), WEST);
        test.runAfterDelay(10, () -> {
            float snow = sled.getGroundFriction();
            for (BlockPos pos : BlockPos.betweenClosed(1, 0, 1, 13, 0, 13)) test.setBlock(pos, Blocks.STONE);
            float stone = sled.getGroundFriction();
            test.assertTrue(snow > stone + 0.2F, "A sled must glide on snow (" + snow + ") and drag on stone (" + stone + ")");
            Mob rider = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, WEST);
            Mob second = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, WEST);
            test.assertTrue(rider.startRiding(sled) && second.startRiding(sled), "A sled must seat two");
            test.succeed();
        });
    }
}

package dev.frostbound.keeper;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.party.PartyModule;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.registry.ModItems;
import dev.frostbound.tale.world.Minster;
import dev.frostbound.tale.world.Sites;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The way of the Solstice Spark from its chains to a player's hand, with real players of the server and a church that is only a floor. */
public final class KeeperTests {
    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("arch_deacon", () -> KeeperTests::fight);
        tests.register("arch_deacon_sleeps", () -> KeeperTests::sleep);
        tests.register("solstice_seal", () -> KeeperTests::seal);
        tests.register("weeping_statue", () -> KeeperTests::statue);
        tests.register("ice_bound", () -> KeeperTests::bound);
        tests.register("creeping_frost", () -> KeeperTests::cracks);
        tests.register(bus);
    }

    // ------------------------------------------------------------------------------------------------------- the stage
    /** The floor of a church whose heart is here, with all its chunks held awake. */
    private static Church stage(ServerLevel level, int x, int z, boolean awake) {
        Church church = new Church(new Sites.Place(new BlockPos(x, 100, z), Direction.WEST));
        AABB hall = church.hall().inflate(4).minmax(new AABB(church.anchor(true)).inflate(2)).minmax(new AABB(church.anchor(false)).inflate(2));
        for (int cx = (int) hall.minX >> 4; cx <= (int) hall.maxX >> 4; cx++) for (int cz = (int) hall.minZ >> 4; cz <= (int) hall.maxZ >> 4; cz++) level.setChunkForced(cx, cz, awake);
        if (!awake) return church;
        for (int cx = -16; cx <= 16; cx++) for (int cz = 22; cz <= 102; cz++) set(level, church.at(cx, 0, cz), Blocks.STONE);
        for (int cx = -4; cx <= 4; cx++) for (int cz = Seal.KEEPER_Z - 3; cz <= Seal.KEEPER_Z + 5; cz++) for (int y = 1; y <= 2; y++) set(level, church.at(cx, y, cz), Blocks.STONE);
        return church;
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static FallenArchDeacon keeper(ServerLevel level, Church church) {
        FallenArchDeacon keeper = KeeperModule.KEEPER.get().create(level, EntitySpawnReason.TRIGGERED);
        keeper.serve(church);
        level.addFreshEntity(keeper);
        return keeper;
    }

    private static void hit(ServerLevel level, LivingEntity victim, ServerPlayer by, float damage) {
        victim.damageCooldownTime = 0;
        victim.hurtServer(level, level.damageSources().playerAttack(by), damage);
    }

    private static boolean lies(ServerLevel level, AABB where, Item item) {
        return !level.getEntitiesOfClass(ItemEntity.class, where, e -> e.getItem().is(item)).isEmpty();
    }

    // -------------------------------------------------------------------------------------------------------- the fight
    /** He wakes, is torn open at half his strength however hard the blow was, fights on in his other shape and leaves everything he had. */
    private static void fight(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Church church = stage(level, 5000, 3000, true);
        FallenArchDeacon keeper = keeper(level, church);
        t.assertTrue(keeper.mood() == FallenArchDeacon.Mood.DORMANT && !keeper.isSeraph(), "He is up before the service");
        ServerPlayer hero = CitadelTests.fighter(t, church.point(0, 1, 60));
        AABB hall = church.hall().inflate(12);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(keeper.mood() == FallenArchDeacon.Mood.FIGHTING, "He does not wake: " + keeper.mood()))
            .thenExecute(() -> {
                t.assertTrue(keeper.getMaxHealth() == 420.0F && keeper.headCount() == 1, "Health for one: " + keeper.getMaxHealth());
                hit(level, keeper, hero, 9000.0F);
                t.assertTrue(keeper.mood() == FallenArchDeacon.Mood.RENDING && keeper.getHealth() > 150.0F, "Not torn: " + keeper.mood() + " at " + keeper.getHealth());
                float before = keeper.getHealth();
                hit(level, keeper, hero, 50.0F);
                t.assertTrue(keeper.getHealth() == before, "He can be struck while the seal takes him");
            })
            .thenWaitUntil(() -> t.assertTrue(keeper.isSeraph() && keeper.mood() == FallenArchDeacon.Mood.FIGHTING, "No Seraph: " + keeper.mood()))
            .thenExecute(() -> {
                t.assertTrue(keeper.isNoGravity(), "The Seraph walks");
                t.assertTrue(!level.getEntitiesOfClass(WeepingFrostStatue.class, hall).isEmpty(), "Nobody stands in the dark");
            })
            .thenExecuteAfter(120, () -> {
                t.assertTrue(church.holds(keeper.position()), "The Seraph has left the church: " + keeper.position().subtract(church.point(0, 0, 0)));
                hit(level, keeper, hero, 9000.0F);
                t.assertTrue(keeper.isDeadOrDying() && !keeper.isRemoved(), "He goes without a farewell");
            })
            .thenWaitUntil(() -> t.assertTrue(keeper.isRemoved(), "He dies for ever"))
            .thenExecute(() -> {
                Item disc = PartyModule.record("the_keeper_of_the_seal");
                for (Item left : List.of(KeeperModule.STAFF.get(), KeeperModule.MITRE.get(), disc)) t.assertTrue(lies(level, hall, left) || hero.getInventory().contains(s -> s.is(left)), "He keeps " + left);
                t.assertTrue(!CathedralData.get(level.getServer()).fallen(), "A keeper of another church changed the world");
                level.getEntitiesOfClass(WeepingFrostStatue.class, hall).forEach(WeepingFrostStatue::discard);
                CitadelTests.leave(hero);
                stage(level, 5000, 3000, false);
            })
            .thenSucceed();
    }

    /** Everyone has fled: he takes his own shape again, whole, and goes back to his knees. */
    private static void sleep(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Church church = stage(level, 5400, 3000, true);
        FallenArchDeacon keeper = keeper(level, church);
        ServerPlayer coward = CitadelTests.fighter(t, church.point(0, 1, 60)), late = CitadelTests.fighter(t, church.point(3, 1, 30));
        late.teleportTo(church.at(0, 1, 0).getX(), 101, church.at(0, 1, 0).getZ() + 60);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(keeper.mood() == FallenArchDeacon.Mood.FIGHTING, "He does not wake"))
            .thenExecute(() -> {
                hit(level, keeper, coward, 100.0F);
                Vec3 in = church.point(0, 1, 50);
                late.teleportTo(in.x, in.y, in.z);
            })
            .thenWaitUntil(() -> t.assertTrue(keeper.headCount() == 2 && keeper.getMaxHealth() == 640.0F, "No stronger for two: " + keeper.getMaxHealth()))
            .thenExecute(() -> {
                t.assertTrue(keeper.getHealth() < 520.0F, "A friend heals him: " + keeper.getHealth());
                hit(level, keeper, coward, 9000.0F);
                CitadelTests.leave(coward);
                CitadelTests.leave(late);
            })
            .thenExecuteAfter(100, () -> {
                keeper.sleep(level);
                t.assertTrue(keeper.mood() == FallenArchDeacon.Mood.DORMANT && keeper.getHealth() == keeper.getMaxHealth() && !keeper.isSeraph() && !keeper.isNoGravity(), "He keeps his wounds");
                t.assertTrue(keeper.position().distanceTo(church.point(0, 3, Seal.KEEPER_Z)) < 0.1, "He does not go back");
                keeper.discard();
                stage(level, 5400, 3000, false);
            })
            .thenSucceed();
    }

    // --------------------------------------------------------------------------------------------------------- the seal
    /** Two anchors, one dome, one keeper, one Spark that everybody can have. For this the test world gets a church on paper. Runs alone. */
    private static void seal(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        CathedralData data = CathedralData.get(level.getServer());
        Optional<CathedralData.Stand> before = data.stand();
        Church church = stage(level, 5800, 3000, true);
        data.settle(Optional.of(new CathedralData.Stand(church.place().heart(), church.place().front(), List.of(-999, -999, -999), 1L)));
        Minster.recall(level);
        t.assertTrue(Church.of(level).filter(church::equals).isPresent(), "Nobody knows where the church is");
        for (int[] d : Seal.dome()) if (level.getBlockState(church.at(d[0], d[1], d[2])).isAir()) set(level, church.at(d[0], d[1], d[2]), KeeperBlocks.SEAL_ICE.get());
        set(level, church.shrine(), KeeperBlocks.SPARK_SHRINE.get());
        for (boolean southern : new boolean[] {true, false}) set(level, church.anchor(southern), KeeperBlocks.SPIRE_ANCHOR.get());
        BlockPos crown = church.at(0, 7, Church.ALTAR - 1);
        ServerPlayer hero = CitadelTests.fighter(t, church.point(0, 1, 30));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(!level.getEntitiesOfClass(FallenArchDeacon.class, church.hall().inflate(8)).isEmpty(), "Nobody kneels at the altar"))
            .thenExecute(() -> {
                t.assertTrue(level.getBlockState(crown).is(KeeperBlocks.SEAL_ICE.get()), "No dome");
                Spark.take(level, church.shrine(), hero, ItemStack.EMPTY);
                t.assertTrue(!holds(hero, RealmModule.SPARK.get()), "The seal guards nothing");
                level.destroyBlock(church.anchor(true), false);
                t.assertTrue(data.chains() == 1 && !data.holds(true) && done(hero, "first_chain"), "The first chain holds: " + data.chains());
            })
            .thenExecuteAfter(70, () -> {
                t.assertTrue(level.getBlockState(crown).is(KeeperBlocks.SEAL_ICE.get()), "One chain was not enough to hold it");
                level.destroyBlock(church.anchor(false), false);
                t.assertTrue(data.chains() == 0 && done(hero, "last_lock"), "The second chain holds");
            })
            .thenWaitUntil(() -> t.assertTrue(level.getBlockState(crown).isAir(), "The dome stands without chains"))
            .thenExecute(() -> {
                Vec3 up = church.point(0, 1, 60);
                hero.teleportTo(up.x, up.y, up.z);
            })
            .thenWaitUntil(() -> t.assertTrue(level.getEntitiesOfClass(FallenArchDeacon.class, church.hall()).stream().anyMatch(k -> k.mood() == FallenArchDeacon.Mood.FIGHTING), "He sleeps on"))
            .thenExecute(() -> {
                FallenArchDeacon keeper = level.getEntitiesOfClass(FallenArchDeacon.class, church.hall()).getFirst();
                hit(level, keeper, hero, 9000.0F);
            })
            .thenWaitUntil(() -> t.assertTrue(level.getEntitiesOfClass(FallenArchDeacon.class, church.hall().inflate(8)).stream().anyMatch(k -> k.isSeraph() && k.mood() == FallenArchDeacon.Mood.FIGHTING), "No Seraph"))
            .thenExecute(() -> hit(level, level.getEntitiesOfClass(FallenArchDeacon.class, church.hall().inflate(8)).getFirst(), hero, 9000.0F))
            .thenWaitUntil(() -> t.assertTrue(data.fallen() && done(hero, "arch_deacon"), "The world does not know that he fell"))
            .thenExecuteAfter(60, () -> {
                t.assertTrue(level.getEntitiesOfClass(FallenArchDeacon.class, church.hall().inflate(8), FallenArchDeacon::isAlive).isEmpty(), "Another one kneels there already");
                Spark.take(level, church.shrine(), hero, ItemStack.EMPTY);
                t.assertTrue(holds(hero, RealmModule.SPARK.get()) && data.sparks() == 1 && done(hero, "keeper_of_the_spark"), "He is gone, and still no Spark");
                ServerPlayer friend = CitadelTests.fighter(t, church.point(2, 1, 60));
                t.assertTrue(done(friend, "keeper_of_the_spark"), "Who comes later has not heard of it");
                Spark.take(level, church.shrine(), friend, ItemStack.EMPTY);
                t.assertTrue(!holds(friend, RealmModule.SPARK.get()), "The second Spark is free");
                ItemStack stars = new ItemStack(ModItems.AURORA_STAR_INGOT.get(), 2);
                Spark.take(level, church.shrine(), friend, stars);
                t.assertTrue(holds(friend, RealmModule.SPARK.get()) && stars.getCount() == 1, "The light is not shared");
                CitadelTests.leave(hero);
                CitadelTests.leave(friend);
                level.setBlockAndUpdate(church.shrine(), Blocks.AIR.defaultBlockState());
                data.forget(before);
                Minster.recall(level);
                stage(level, 5800, 3000, false);
            })
            .thenSucceed();
    }

    private static boolean holds(ServerPlayer player, Item item) {
        return player.getInventory().contains(s -> s.is(item));
    }

    private static boolean done(ServerPlayer player, String story) {
        var step = player.level().getServer().getAdvancements().get(Frostbound.id("story/" + story));
        return step != null && player.getAdvancements().getOrStartProgress(step).isDone();
    }

    // ------------------------------------------------------------------------------------------- those who do not move
    /** As long as somebody looks at it, it is stone. */
    private static void statue(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Church church = stage(level, 6200, 3000, true);
        Vec3 there = church.point(0, 1, 50), here = church.point(0, 1, 60);
        ServerPlayer hero = CitadelTests.fighter(t, here);
        WeepingFrostStatue statue = KeeperModule.STATUE.get().create(level, EntitySpawnReason.TRIGGERED);
        statue.snapTo(there.x, there.y, there.z, 0, 0);
        level.addFreshEntity(statue);
        look(hero, there);
        t.startSequence()
            .thenExecuteAfter(5, () -> statue.setTarget(hero))
            .thenExecuteAfter(50, () -> {
                t.assertTrue(statue.position().distanceTo(there) < 0.2 && statue.isSeen(), "It moves while somebody looks: " + statue.position().distanceTo(there));
                float whole = statue.getHealth();
                hit(level, statue, hero, 10.0F);
                t.assertTrue(whole - statue.getHealth() < 1.5F, "Stone breaks like flesh: " + (whole - statue.getHealth()));
                look(hero, here.add(here.subtract(there)));
            })
            .thenWaitUntil(() -> t.assertTrue(statue.distanceTo(hero) < 3.0, "It does not come: " + statue.distanceTo(hero)))
            .thenExecute(() -> look(hero, statue.position().add(0, 1, 0)))
            .thenExecuteAfter(4, () -> t.assertTrue(statue.isSeen(), "It does not feel the eyes on it"))
            .thenExecute(() -> {
                statue.discard();
                CitadelTests.leave(hero);
                stage(level, 6200, 3000, false);
            })
            .thenSucceed();
    }

    private static void look(ServerPlayer who, Vec3 at) {
        Vec3 way = at.subtract(who.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        who.setYRot(yaw);
        who.setYHeadRot(yaw);
        who.setXRot(0);
    }

    /** Frozen in the middle of a step: it does not walk, slides when it is pushed, gives its meat to a player who breaks it, and wakes only when the keeper has gone. People cannot be broken. */
    private static void bound(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos floor = t.absolutePos(new BlockPos(4, 1, 5));                                                                       // well inside the arena, whose chunks are all awake
        for (BlockPos p : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(7, 0, 3))) set(level, p, Blocks.PACKED_ICE);
        Vec3 spot = Vec3.atBottomCenterOf(floor.above());
        Cow cow = IceBound.place(level, EntityTypes.COW, spot, 90, level.getRandom(), c -> {});
        t.assertTrue(cow != null && IceBound.holds(cow), "Nothing froze");
        Cow[] frozen = {null};
        ServerPlayer[] hunters = {null};
        t.startSequence()
            .thenExecuteAfter(40, () -> {
                t.assertTrue(cow.position().distanceTo(spot) < 0.1, "It walks: " + cow.position().distanceTo(spot));
                cow.hurtServer(level, level.damageSources().generic(), 100);
                t.assertTrue(cow.isAlive() && cow.getHealth() == cow.getMaxHealth(), "Ice bleeds");
                cow.push(0.25, 0, 0);
            })
            .thenExecuteAfter(40, () -> t.assertTrue(cow.getX() - spot.x > 0.6 && cow.getDeltaMovement().horizontalDistance() < 0.05, "It does not slide: " + (cow.getX() - spot.x)))
            .thenExecute(() -> {
                IceBound.thaw(level, cow);
                t.assertTrue(!IceBound.holds(cow), "It stays frozen");
                IceBound.bind(cow, 1, 1);
                cow.kill(level);
            })
            .thenExecuteAfter(3, () -> t.assertTrue(cow.isRemoved(), "Killed ice lies about"))
            .thenExecute(() -> {
                ServerPlayer hunter = hunters[0] = CitadelTests.fighter(t, new Vec3(1.5, 2, 1.5));
                hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
                Cow meat = IceBound.place(level, EntityTypes.COW, spot.add(2, 0, 2), 90, level.getRandom(), c -> {});
                Villager guest = IceBound.place(level, EntityTypes.VILLAGER, spot.add(4, 0, 2), 90, level.getRandom(), c -> {});
                for (int k = 0; k < 2; k++) {
                    guest.hurtServer(level, level.damageSources().playerAttack(hunter), 100);
                    meat.hurtServer(level, level.damageSources().playerAttack(hunter), 6);
                }
                t.assertTrue(guest.isAlive() && guest.getHealth() == guest.getMaxHealth(), "A guest can be broken");
                t.assertTrue(meat.isAlive() && meat.getHealth() < meat.getMaxHealth(), "A player cannot hurt a frozen cow, or two blows at once count twice");
                CitadelTests.leave(hunter);
                frozen[0] = meat;
            })
            .thenWaitUntil(() -> t.assertTrue(frozen[0].damageCooldownTime == 0, "The first blow is not over"))
            .thenExecute(() -> frozen[0].hurtServer(level, level.damageSources().playerAttack(hunters[0]), 6))
            .thenExecuteAfter(4, () -> {
                t.assertTrue(level.getEntitiesOfClass(Cow.class, new AABB(floor).inflate(8)).isEmpty(), "The frozen cow is still whole");
                t.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(floor).inflate(8), i -> i.getItem().is(Items.BEEF)).size() > 0, "There is no meat in it");
            })
            .thenSucceed();
    }

    /** Cracks find each other, side by side ones make no ladder, and a bell rope knows where its end is. */
    private static void cracks(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos floor = t.absolutePos(new BlockPos(0, 1, 0));
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(3, 0, 3))) set(level, p, Blocks.STONE);
        BlockState crack = KeeperBlocks.CREEPING_FROST.get().defaultBlockState().setValue(CreepingFrostBlock.ON, Direction.DOWN);
        for (int x = 0; x < 2; x++) for (int z = 0; z < 4; z++) level.setBlock(floor.offset(x, 1, z), crack, Block.UPDATE_CLIENTS);
        int rungs = 0;
        for (int z = 0; z < 4; z++) if (CreepingFrostBlock.joined(crack, level, floor.offset(0, 1, z)).getValue(net.minecraft.world.level.block.PipeBlock.EAST)) rungs++;
        t.assertTrue(rungs == 1, "A ladder with " + rungs + " rungs");
        level.setBlockAndUpdate(floor.offset(3, 5, 3), Blocks.STONE.defaultBlockState());
        for (int y = 4; y >= 2; y--) level.setBlockAndUpdate(floor.offset(3, y, 3), KeeperBlocks.BELL_ROPE.get().defaultBlockState());
        BellRopeBlock.Part[] want = {BellRopeBlock.Part.TAIL, BellRopeBlock.Part.GRIP, BellRopeBlock.Part.ROPE};
        for (int y = 2; y <= 4; y++) {
            BlockState rope = level.getBlockState(floor.offset(3, y, 3));
            t.assertTrue(rope.is(KeeperBlocks.BELL_ROPE.get()) && rope.getValue(BellRopeBlock.PART) == want[y - 2], "The rope " + (4 - y) + " from its top is " + rope);
        }
        level.setBlockAndUpdate(floor.offset(3, 5, 3), Blocks.AIR.defaultBlockState());
        t.assertTrue(level.getBlockState(floor.offset(3, 2, 3)).isAir(), "A rope hangs on nothing");
        t.succeed();
    }

    private KeeperTests() {}
}

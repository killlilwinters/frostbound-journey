package dev.frostbound.sweet;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.SkyRail;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.registry.ModBlocks;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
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
        tests.register("sweet_hide", () -> SweetTests::hide);
        tests.register("sweet_frost", () -> SweetTests::frost);
        tests.register("sweet_train", () -> SweetTests::train);
        tests.register("sweet_timetable", () -> SweetTests::timetable);
        tests.register("sweet_skyrail", () -> SweetTests::skyrail);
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

    /** A stage lies far from everything else, and it takes the server a while before anything moves there. */
    private static void awake(GameTestHelper t, ServerLevel level, BlockPos from) {
        for (int x = -20; x <= 20; x += 10) for (int z = -20; z <= 20; z += 10) t.assertTrue(level.isPositionEntityTicking(from.offset(x, 0, z)), "The stage sleeps at " + x + ", " + z);
    }

    /** The line from the Works to the Citadel is one line, its pipeline is one pipe, and the Express finds its way home on it. */
    private static void skyrail(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos o = new BlockPos(16000, 0, 4096);
        for (int x = o.getX() >> 4; x <= o.getX() + 250 >> 4; x++) for (int z = o.getZ() - 140 >> 4; z <= o.getZ() - 40 >> 4; z++) level.setChunkForced(x, z, true);
        // first everything it stands on, then the rails: one without a footing would fall off at once
        for (boolean rails : new boolean[]{false, true}) for (int[] q : SkyRail.SQUARES) {
            SkyRail square = new SkyRail(q[0], q[1], SkyRail.REACH);
            BlockState[] states = BlockSpecs.states(square);
            for (int x = -square.reach; x <= square.reach; x++) for (int z = -square.reach; z <= square.reach; z++) for (int y = -square.down; y <= square.up; y++) {
                BlockState s = states[square.cell(x, y, z)];
                if (s != null && !s.isAir() && s.getBlock() instanceof BaseRailBlock == rails) level.setBlock(o.offset(q[0] + x, SkyRail.MIDDLE + y, q[1] + z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        BlockPos halt = o.offset(SkyRail.HALT[0], SkyRail.HALT[1], SkyRail.HALT[2]);
        RailLine line = RailLine.at(level, halt, Direction.EAST);
        t.assertTrue(line != null, "No rail at the halt");
        int n = 1;
        while (line.ahead(level, false)) n++;
        BlockPos end = line.pieces().getLast().rail().subtract(o);
        t.assertTrue(end.equals(new BlockPos(227, 113, -111)), "After " + n + " rails the line ends at " + end);
        var first = SkyRail.pipes().getFirst();
        var net = PipeNet.reach(level, o.offset(first[0], first[1], first[2]), 9999).keySet();
        t.assertTrue(net.stream().anyMatch(p -> level.getBlockState(p).is(SweetBlocks.COPPER_PIPE_VALVE)), "Of " + net.size() + " pieces of pipe none is the tap at the halt");
        t.assertTrue(SkyExpress.come(level, o.offset(SkyRail.HALT_ENTRY[0], SkyRail.HALT_ENTRY[1], SkyRail.HALT_ENTRY[2]), Direction.SOUTH, false), "No rail where the Express comes in");
        t.startSequence()
            .thenExecuteAfter(330, () -> {
                FestiveLocomotive engine = SkyExpress.find(level);
                t.assertTrue(engine != null, "The Express is lost");
                t.assertTrue(engine.position().closerThan(Vec3.atBottomCenterOf(halt), 1.5) && !engine.moving(), "It stands at " + engine.position().subtract(o.getX(), 0, o.getZ()));
                t.assertTrue(engine.cars().size() == 6 && engine.cars().stream().allMatch(car -> car.isAlive() && car.distanceTo(engine) < 14), engine.cars().size() + " cars have come along");
            })
            .thenExecuteAfter(480, () -> {                                                                // twenty seconds at the halt, and back the way it came
                FestiveLocomotive engine = SkyExpress.find(level);
                t.assertTrue(engine != null && engine.moving() && engine.getX() > halt.getX() + 4, "It does not go back");
                engine.cars().forEach(Entity::discard);
                engine.discard();
                for (int x = o.getX() >> 4; x <= o.getX() + 250 >> 4; x++) for (int z = o.getZ() - 140 >> 4; z <= o.getZ() - 40 >> 4; z++) level.setChunkForced(x, z, false);
            })
            .thenSucceed();
    }

    /** Raiders come to lie in wait on a pipe overhead, and stand on it. Without a pipe nobody comes. */
    private static void ambush(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 12600, true);
        ServerPlayer walker = CitadelTests.fighter(t, Vec3.atBottomCenterOf(from));
        t.assertTrue(PipeAmbush.lay(level, walker, 5, 14, false) + PipeAmbush.lay(level, walker, 5, 14, true) == 0, "They stand on nothing");
        for (int x = -14; x <= 14; x++) for (int z = 6; z <= 9; z++) level.setBlock(from.offset(x, 8, z), SweetBlocks.COPPER_PIPE_JOINT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        int[] came = {0};
        t.startSequence()
            .thenWaitUntil(() -> awake(t, level, from))
            .thenExecuteAfter(12, () -> came[0] = PipeAmbush.lay(level, walker, 6, 12, false))
            .thenWaitUntil(() -> t.assertTrue(level.getEntitiesOfClass(LegionMob.class, new AABB(from).inflate(20)).size() >= came[0], came[0] + " came, not all are there"))          // some chunks wake later than others
            .thenExecute(() -> {
                var raiders = level.getEntitiesOfClass(LegionMob.class, new AABB(from).inflate(20));
                t.assertTrue(came[0] >= 2 && raiders.size() == came[0], came[0] + " came, " + raiders.size() + " are there");
                for (LegionMob raider : raiders) t.assertTrue(level.getBlockState(raider.getOnPos()).is(SweetBlocks.COPPER_PIPE_JOINT), "One stands on " + level.getBlockState(raider.getOnPos()));
                raiders.forEach(LegionMob::discard);
                for (BlockPos p : BlockPos.betweenClosed(from.offset(-14, 8, 6), from.offset(14, 8, 9))) level.setBlock(p, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                came[0] = PipeAmbush.lay(level, walker, 6, 12, false);
                t.assertTrue(came[0] == 0, "They take snow for a pipe");
                came[0] = PipeAmbush.lay(level, walker, 6, 12, true);
            })
            .thenWaitUntil(() -> t.assertTrue(level.getEntitiesOfClass(LegionMob.class, new AABB(from).inflate(20)).size() >= came[0], came[0] + " came to the ledge, not all are there"))
            .thenExecute(() -> {                                                                          // in the pass a ledge will do
                var raiders = level.getEntitiesOfClass(LegionMob.class, new AABB(from).inflate(20));
                t.assertTrue(came[0] >= 2 && raiders.size() == came[0], came[0] + " came to the ledge, " + raiders.size() + " are there");
                for (LegionMob raider : raiders) t.assertTrue(level.getBlockState(raider.getOnPos()).is(Blocks.SNOW_BLOCK), "One stands on " + level.getBlockState(raider.getOnPos()));
                raiders.forEach(LegionMob::discard);
                CitadelTests.leave(walker);
                stage(level, 12600, false);
            })
            .thenSucceed();
    }

    /** Goblins come only where marshmallow hides them, and whoever they lie in wait for does not see them. */
    private static void hide(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 14600, true);
        ServerPlayer walker = CitadelTests.fighter(t, Vec3.atBottomCenterOf(from));
        t.assertTrue(GoblinHide.crouch(level, walker, 5, 14) == 0, "They crouch in the open");
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-6, 0, 8), from.offset(6, 3, 9))) level.setBlock(p, SweetBlocks.MARSHMALLOW_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        int[] came = {0};
        t.startSequence()
            .thenWaitUntil(() -> awake(t, level, from))
            .thenExecuteAfter(12, () -> { for (int k = 0; k < 5 && came[0] == 0; k++) came[0] = GoblinHide.crouch(level, walker, 5, 16); })          // once in forty times they find no place
            .thenWaitUntil(() -> t.assertTrue(came[0] == 0 || !level.getEntitiesOfClass(SnowballGoblin.class, new AABB(from).inflate(20)).isEmpty(), came[0] + " came, none is there"))
            .thenExecuteAfter(1, () -> {
                var goblins = level.getEntitiesOfClass(SnowballGoblin.class, new AABB(from).inflate(20));
                t.assertTrue(came[0] >= 2 && goblins.size() == came[0], came[0] + " came, " + goblins.size() + " are there");
                for (SnowballGoblin goblin : goblins) t.assertTrue(goblin.getZ() > from.getZ() + 9 && !walker.hasLineOfSight(goblin), "One can be seen at " + goblin.position().subtract(Vec3.atLowerCornerOf(from)));
                goblins.forEach(SnowballGoblin::discard);
                CitadelTests.leave(walker);
                stage(level, 14600, false);
            })
            .thenSucceed();
    }

    /** Frost lies on the river, holds on to the bank and to other frost, breaks under a foot, and goes when the river does. */
    private static void frost(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 14800, true);
        for (int x = 0; x < 3; x++) level.setBlock(from.offset(x, -1, 0), SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        RiverFrostBlock skin = SweetBlocks.RIVER_FROST.get();
        level.setBlockAndUpdate(from, skin.at(level, from));
        t.assertTrue(!level.getBlockState(from).getValue(RiverFrostBlock.side(Direction.EAST)) && level.getBlockState(from).getValue(RiverFrostBlock.side(Direction.WEST)), "It does not know the river from the bank");
        level.setBlockAndUpdate(from.east(), skin.at(level, from.east()));
        t.assertTrue(level.getBlockState(from).getValue(RiverFrostBlock.side(Direction.EAST)), "Frost does not hold on to frost");
        t.assertTrue(!skin.defaultBlockState().canSurvive(level, from.north()), "Frost on dry land");
        Chicken foot = mob(level, EntityTypes.CHICKEN, Vec3.atBottomCenterOf(from));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(level.getBlockState(from).isAir(), "It carries a chicken"))
            .thenExecute(() -> {
                foot.discard();
                t.assertTrue(level.getBlockState(from.east()).is(skin) && !level.getBlockState(from.east()).getValue(RiverFrostBlock.side(Direction.WEST)), "What is left does not fray");
                level.setBlockAndUpdate(from.offset(1, -1, 0), Blocks.STONE.defaultBlockState());
                t.assertTrue(level.getBlockState(from.east()).isAir(), "Frost without a river");
                stage(level, 14800, false);
            })
            .thenSucceed();
    }

    private static void rail(ServerLevel level, BlockPos at, RailShape shape) {
        level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(at, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static <T extends Entity> T put(ServerLevel level, EntityType<T> type, Vec3 at, float yaw) {
        T thing = type.create(level, EntitySpawnReason.EVENT);
        thing.snapTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(thing);
        return thing;
    }

    /** An engine with two carts, one of them with a passenger, takes a bend and a climb to the end of its line, waits, and backs up to where the line begins. */
    private static void train(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 12800, true);
        for (int x = -12; x < 0; x++) rail(level, from.offset(x, 0, 0), RailShape.EAST_WEST);
        rail(level, from, RailShape.SOUTH_WEST);
        for (int z = 1; z < 5; z++) rail(level, from.offset(0, 0, z), RailShape.NORTH_SOUTH);
        rail(level, from.offset(0, 0, 5), RailShape.ASCENDING_SOUTH);
        for (int z = 6; z <= 12; z++) rail(level, from.offset(0, 1, z), RailShape.NORTH_SOUTH);
        Vec3 start = Vec3.atBottomCenterOf(from);
        FestiveLocomotive[] engine = new FestiveLocomotive[1];
        AbstractMinecart[] carts = new AbstractMinecart[2];
        Cow[] passenger = new Cow[1];
        t.startSequence()
            .thenWaitUntil(() -> awake(t, level, from))
            .thenExecuteAfter(8, () -> {
                engine[0] = put(level, SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get(), start.add(-6, 0.0625, 0), -90);
                carts[0] = put(level, SweetModule.GIFT_MINECART_TYPE.get(), start.add(-8.3, 0.0625, 0), 0);
                carts[1] = put(level, EntityTypes.MINECART, start.add(-9.7, 0.0625, 0), 0);
                passenger[0] = put(level, EntityTypes.COW, start.add(-9.7, 0.0625, 0), 0);
            })
            // a chunk that has only just been read does not find what stands in it at once
            .thenWaitUntil(() -> t.assertTrue(level.getEntitiesOfClass(Entity.class, new AABB(from).inflate(14), e -> e == engine[0] || e == carts[0] || e == carts[1] || e == passenger[0]).size() == 4, "The train is not there yet"))
            .thenExecuteAfter(4, () -> {
                passenger[0].startRiding(carts[1]);
                t.assertTrue(engine[0].couple(level) && engine[0].couple(level), "Both carts can be chained on, but " + engine[0].cars());
                t.assertTrue(!engine[0].couple(level), "There is no third");
                engine[0].stoke(800);
            })
            .thenExecuteAfter(130, () -> {
                Vec3 p = engine[0].position();
                t.assertTrue(p.distanceTo(start.add(0, 1.0625, 11.05)) < 0.3, "At the end of the line the engine stands at " + p.subtract(start));
                double one = p.distanceTo(carts[0].position()), two = carts[0].position().distanceTo(carts[1].position());
                t.assertTrue(Math.abs(one - 2.12) < 0.05 && Math.abs(two - 1.32) < 0.05, "Between the cars there are " + one + " and " + two);
                t.assertTrue(passenger[0].getVehicle() == carts[1], "The passenger is still on board");
            })
            .thenExecuteAfter(200, () -> {
                Vec3 p = engine[0].position().subtract(start), last = carts[1].position().subtract(start);
                t.assertTrue(p.x < -7.5 && Math.abs(p.z) < 0.01 && p.y < 0.1 && last.x < -11.2, "Back at the beginning it stands at " + p + ", the last car at " + last);
                passenger[0].discard();
                for (AbstractMinecart cart : carts) cart.discard();
                engine[0].discard();
                stage(level, 12800, false);
            })
            .thenSucceed();
    }

    /** Between two tunnels: a signal that turns green, a train that crosses, no second one against it, a cow that is put off the rails and a passenger that is put down before the dark. */
    private static void timetable(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos from = stage(level, 13000, true), west = from.offset(-16, 0, 0), east = from.offset(16, 0, 0), post = from.offset(10, 0, 3);
        for (int x = -15; x <= 15; x++) rail(level, from.offset(x, 0, 0), RailShape.EAST_WEST);
        for (BlockPos p : new BlockPos[] {west, east}) level.setBlockAndUpdate(p, SweetBlocks.RAIL_PORTAL.get().defaultBlockState());
        for (int y = 0; y < 3; y++) level.setBlockAndUpdate(post.above(y), SweetBlocks.STRIPED_RAIL_SIGNAL.get().defaultBlockState());
        FestiveLocomotive[] engine = new FestiveLocomotive[1];
        Cow[] cows = new Cow[2];
        Vec3[] down = new Vec3[1];
        double[] near = {9};
        t.onEachTick(() -> {                                                                               // a cow does not stay where it gets off
            if (cows[0] != null && engine[0] != null && !engine[0].isRemoved()) for (AbstractMinecart car : engine[0].cars()) near[0] = Math.min(near[0], car.position().subtract(cows[0].position()).horizontalDistance());
            if (cows[1] != null && down[0] == null && !cows[1].isPassenger()) down[0] = cows[1].position().subtract(Vec3.atBottomCenterOf(from));
        });
        t.startSequence()
            .thenWaitUntil(() -> awake(t, level, from))
            .thenExecuteAfter(12, () -> {
                BlockState top = level.getBlockState(post.above(2)), mast = level.getBlockState(post.above());
                t.assertTrue(top.getValue(RailSignalBlock.LAMP) && !top.getValue(RailSignalBlock.GREEN) && !mast.getValue(RailSignalBlock.LAMP), "Only the top has a lamp, and it is amber: " + top + ", " + mast);
                RailPortalBlock.announce(level, west);
            })
            .thenExecuteAfter(12, () -> {
                t.assertTrue(level.getBlockState(post.above(2)).getValue(RailSignalBlock.GREEN), "A train is due, so the signal is green");
                engine[0] = RailPortalBlock.send(level, west, Direction.EAST, 3);
                t.assertTrue(engine[0] != null && engine[0].cars().size() >= 4, "The train sets out");
                t.assertTrue(RailPortalBlock.send(level, east, Direction.WEST) == null, "None the other way while it is on the line");
                cows[0] = put(level, EntityTypes.COW, Vec3.atBottomCenterOf(from.offset(6, 0, 0)), 0);
                cows[0].goalSelector.removeAllGoals(g -> true);                                             // it would stroll back onto the rails behind the train
            })
            .thenExecuteAfter(70, () -> {
                double x = engine[0].getX() - from.getX() - 0.5;
                t.assertTrue(x > -4 && x < 4, "After seventy ticks the engine is at " + x);
                AbstractMinecart open = engine[0].cars().get(engine[0].cars().size() - 2);
                t.assertTrue(open.getType() == EntityTypes.MINECART, "The last car but one is open");
                BlockState first = engine[0].cars().getFirst().getDisplayBlockState(), second = engine[0].cars().get(1).getDisplayBlockState();
                t.assertTrue(first.is(ModBlocks.RED_GIFT_BLOCK) && second.is(ModBlocks.GREEN_GIFT_BLOCK), "The boxes follow each other by colour: " + first + ", " + second);
                AbstractMinecart powder = engine[0].cars().getLast();
                t.assertTrue(powder instanceof MinecartTNT cart && !cart.isPrimed() && powder.isAlive(), "The last car is " + powder + ", and it keeps quiet");
                Cow rider = put(level, EntityTypes.COW, open.position(), 0);
                t.assertTrue(rider.startRiding(open), "A cow gets on");
                cows[1] = rider;
            })
            .thenExecuteAfter(150, () -> {
                t.assertTrue(engine[0].isRemoved() && level.getEntitiesOfClass(AbstractMinecart.class, new AABB(from).inflate(40)).isEmpty(), "The train is gone, all of it");
                double side = Math.abs(cows[0].getZ() - from.getZ() - 0.5);
                t.assertTrue(cows[0].isAlive() && side > 0.6, "The cow on the rails was put " + side + " to the side");
                t.assertTrue(near[0] > 0.6 && near[0] < 5, "The cars went by the cow at a distance of " + near[0]);
                t.assertTrue(cows[1].isAlive() && down[0] != null && down[0].x > 12 && down[0].x < 15.5 && Math.abs(down[0].z) > 0.6, "The passenger was put down at " + down[0] + ", and is now at " + cows[1].position().subtract(Vec3.atBottomCenterOf(from)));
                for (Cow cow : cows) cow.discard();
                stage(level, 13000, false);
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
        // walled in: a spring that runs off somewhere stirs the pump, which then draws chocolate again
        for (int[] at : new int[][]{{-2, 0}, {-1, -1}, {-1, 1}}) level.setBlockAndUpdate(from.offset(at[0], 0, at[1]), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(from.offset(-1, 0, 0), SweetFluids.CHOCOLATE.get().getSource().createLegacyBlock());
        level.setBlockAndUpdate(from, SweetBlocks.COPPER_PUMP_JOINT.get().defaultBlockState());
        BlockState middle = level.getBlockState(from.offset(6, 0, 0));
        t.assertTrue(middle.getValue(GlassPipeBlock.ARMS.get(Direction.EAST)) && middle.getValue(GlassPipeBlock.ARMS.get(Direction.WEST)) && middle.getValue(GlassPipeBlock.ARMS.get(Direction.SOUTH)) && !middle.getValue(GlassPipeBlock.ARMS.get(Direction.UP)),
            "The pipes do not join: " + middle);
        t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(12, 0, 0))) == PipeContents.EMPTY, "It is there before it has run");
        ServerPlayer smith = CitadelTests.fighter(t, Vec3.atBottomCenterOf(from.offset(12, 0, 3)));
        t.startSequence()
            .thenWaitUntil(() -> awake(t, level, from))
            .thenExecuteAfter(12, () -> {
                for (int k = 1; k <= 12; k++) t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(k, 0, 0))) == PipeContents.CHOCOLATE, "Pipe " + k + " is " + level.getBlockState(from.offset(k, 0, 0)));
                t.assertTrue(PipeNet.contents(level.getBlockState(from.offset(6, 0, 2))) == PipeContents.CHOCOLATE, "It does not go through the joint");
                t.assertTrue(use(smith, new ItemStack(Items.BUCKET), valve).is(SweetItems.CHOCOLATE_BUCKET), "No bucket from the valve");
                smith.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BUCKET));
                use(smith, new ItemStack(Items.BREAD), valve);
                t.assertTrue(smith.getOffhandItem().is(SweetItems.CHOCOLATE_BUCKET), "The bucket in the other hand stays empty");
                smith.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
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

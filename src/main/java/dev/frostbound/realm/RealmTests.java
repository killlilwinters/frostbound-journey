package dev.frostbound.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.registry.ModBlocks;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class RealmTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("north_star_portal", () -> RealmTests::portal);
        tests.register("cloud_routes", () -> RealmTests::routes);
        tests.register("cloud_reefs", () -> RealmTests::reefs);
        tests.register("realm_islands", () -> RealmTests::islands);
        tests.register("citadel_ways", () -> RealmTests::citadel);
        tests.register("cloud_updraft", () -> RealmTests::updraft);
        tests.register(bus);
    }

    // GameTestServer explicitly bakes FLAT_ALL_DIMENSIONS with no datapack dimensions. Decode our actual stem,
    // then exercise its terrain and decoration passes in the disposable test world at their true coordinates.
    private static ServerLevel realm(GameTestHelper t, int... chunks) {
        var level = t.getLevel();
        var server = level.getServer();
        if (!(server instanceof GameTestServer)) return Objects.requireNonNull(server.getLevel(RealmModule.REALM));
        try (var reader = server.getResourceManager().openAsReader(Frostbound.id("dimension/santas_realm.json"))) {
            var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var stem = LevelStem.CODEC.parse(ops, JsonParser.parseReader(reader)).getOrThrow();
            var generator = (CloudRealmChunkGenerator) stem.generator();
            for (int i = 0; i < chunks.length; i += 2) {
                var chunk = level.getChunk(chunks[i], chunks[i+1]);
                generator.buildTerrain(chunk, null, level.getChunkSource().randomState(), level.structureManager(), null, Set.of()).join();
                generator.applyBiomeDecoration(level, chunk, level.structureManager());
            }
            return level;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void portal(GameTestHelper t) {
        ServerLevel level = realm(t);
        BlockPos pos = PortalTravel.ARRIVAL.above(90);
        Block star = ModBlocks.AURORA_STAR_BLOCK.get();
        for (int size : new int[]{2, 10}) {
            for (Direction dir : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                var f = new PortalFrame(pos, dir, size, Math.min(10, size + 1));
                for (int x = -1; x <= f.width(); x++) {
                    for (int y = -1; y <= f.height(); y++) {
                        boolean side = x == -1 || x == f.width(), cap = y == -1 || y == f.height();
                        if (side != cap) level.setBlock(f.at(x, y), star.defaultBlockState(), 2);
                    }
                }
                var axis = dir.getAxis();
                t.assertTrue(f.equals(PortalFrame.find(level, pos, axis, false)), "Missing corners");
                level.removeBlock(f.at(-1, 1), false);
                t.assertTrue(PortalFrame.find(level, pos, axis, false) == null, "Missing side accepted");
                level.setBlock(f.at(-1, 1), star.defaultBlockState(), 2);
                for (Block corner : List.of(Blocks.CARVED_PUMPKIN, Blocks.JACK_O_LANTERN, ModBlocks.RED_ORNAMENT_GLASS.get(), Blocks.STONE)) {
                    level.setBlock(f.at(-1, -1), corner.defaultBlockState(), 2);
                    t.assertTrue((PortalFrame.find(level, pos, axis, false) != null) == (corner != Blocks.STONE), "Corner " + corner);
                }
                level.setBlock(f.at(-1, -1), star.defaultBlockState(), 2);
                level.setBlock(f.at(1, 1), Blocks.STONE.defaultBlockState(), 2);
                t.assertTrue(PortalFrame.find(level, pos, axis, false) == null, "Obstructed");
                level.setBlock(f.at(1, 1), Blocks.AIR.defaultBlockState(), 2);
                Igniter.ignite(level, f);
                t.assertTrue(f.equals(PortalFrame.find(level, f.at(1, 2), axis, true)), "Not lit");
                level.removeBlock(f.at(0, -1), false);
                t.assertTrue(level.isEmptyBlock(f.at(size - 1, f.height() - 1)), "Portal survived broken frame");
                for (int x = -1; x <= f.width(); x++)
                    for (int y = -1; y <= f.height(); y++) level.setBlock(f.at(x, y), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (String recipe : List.of("aurora_star_ingot_from_smelting", "aurora_star_ingot_from_blasting", "aurora_star_block",
                "eye_of_the_solstice", "north_star_compass", "elf_gift_crate", "festive_garland"))
            t.assertTrue(level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Frostbound.id(recipe))).isPresent(), recipe);
        t.succeed();
    }

    /** For many seeds: the way from the arrival portal to the Citadel's bridge, and to every door, chest and elf on the way and beyond. */
    private static void routes(GameTestHelper t) {
        var lost = new ArrayList<String>();
        var kinds = new HashSet<Enum<?>>();
        int bridges = 0;
        for (long seed = 0; seed < 12; seed++) {
            var near = new ArrayList<Drawing>();
            for (int iz = -3; iz < -1; iz++) for (var bridge : Archipelago.links(seed, 0, iz)) if (!bridge.east()) near.add(Archipelago.draw(seed, bridge));
            t.assertTrue(near.size() == 2, "The road is broken for seed " + seed);
            for (int iz = -3; iz < 0; iz++) near.add(Archipelago.draw(seed, Archipelago.main(seed, 0, iz)));
            var reached = walk(near, PortalTravel.ARRIVAL);
            if (!reached.contains(new BlockPos(0, 91, -47))) lost.add("gate, seed " + seed);
            missing(near, reached, "road, seed " + seed, lost);
            for (int ix = -12; ix < -8; ix++) {
                var island = Archipelago.main(seed, ix, (int) seed - 6);
                kinds.add(island.kind());
                for (var bridge : Archipelago.links(seed, ix, (int) seed - 6)) {
                    bridges++;
                    var parts = List.of(Archipelago.draw(seed, bridge), Archipelago.draw(seed, island), Archipelago.draw(seed, bridge.to()));
                    var there = walk(parts, bridge.start().above());
                    if (!there.contains(bridge.end().above())) lost.add("bridge " + bridge + ", seed " + seed);
                    missing(parts, there, bridge.from().kind() + " to " + bridge.to().kind() + ", seed " + seed, lost);
                }
            }
        }
        if (!lost.isEmpty()) Frostbound.LOGGER.error("Cloud Realm: cannot reach {}", String.join("\n  ", lost));
        t.assertTrue(lost.isEmpty(), "Cannot reach " + lost.size() + " places, see the log");
        t.assertTrue(kinds.size() > 5 && bridges > 20, "Only " + bridges + " bridges and " + kinds);
        t.succeed();
    }

    /** The same for the reefs round the Works, where one walks on pipes and beside rails; and every kind of island and of link must turn up there. */
    private static void reefs(GameTestHelper t) {
        var lost = new ArrayList<String>();
        var kinds = new HashSet<Enum<?>>();
        var ties = new EnumMap<dev.frostbound.castle.ReefIsland.Tie, Integer>(dev.frostbound.castle.ReefIsland.Tie.class);
        int islands = 0, alone = 0, carts = 0, elves = 0, chairs = 0;
        for (long seed = 0; seed < 5; seed++) {
            for (int ix = 2; ix < 10; ix++) for (int iz = -6; iz < 4; iz++) {
                var island = Archipelago.main(seed, ix, iz);
                t.assertTrue(!Reefs.works(ix, iz) || island == null || island == Archipelago.PORCH, "An island in the place of the Works");
                if (island == null || !island.reef()) continue;
                islands++;
                kinds.add(island.kind());
                if (island.kind() == dev.frostbound.castle.ReefIsland.Kind.CHAIR) chairs++;
                var drawing = Archipelago.draw(seed, island);
                for (var m : drawing.canvas().markers) if (m.name().equals("workshop_elf")) elves++;
                var here = new ArrayList<Archipelago.Bridge>(Archipelago.links(seed, ix, iz));
                for (var b : Archipelago.links(seed, ix - 1, iz)) if (b.to().equals(island)) here.add(b);
                for (var b : Archipelago.links(seed, ix, iz - 1)) if (b.to().equals(island)) here.add(b);
                if (here.isEmpty()) alone++;
                var parts = new ArrayList<Drawing>();
                for (var b : here) parts.add(Archipelago.draw(seed, b));
                parts.add(drawing);
                Set<BlockPos> there = null;
                for (var b : here) {
                    var end = b.from().equals(island) ? b.start().above() : b.end().above();
                    if (there == null) there = walk(parts, end);
                    if (!there.contains(end)) lost.add(b + " from " + here.getFirst() + ", seed " + seed);
                    if (!there.contains((b.from().equals(island) ? b.end() : b.start()).above())) lost.add("the far end of " + b + ", seed " + seed);
                    if (b.from().equals(island)) {
                        ties.merge(b.tie(), 1, Integer::sum);
                        carts += (int) Archipelago.draw(seed, b).canvas().markers.stream().filter(m -> m.name().equals("gift_cart")).count();
                    }
                }
                if (there != null) missing(List.of(drawing), there, island.kind() + " " + island + ", seed " + seed, lost);
            }
        }
        Frostbound.LOGGER.info("Cloud Reefs: {} islands, {} without a way, links {}, {} carts, {} elves, kinds {}", islands, alone, ties, carts, elves, kinds);
        if (!lost.isEmpty()) Frostbound.LOGGER.error("Cloud Reefs: {} places cannot be reached: {}", lost.size(), String.join("\n  ", lost.subList(0, Math.min(40, lost.size()))));
        t.assertTrue(lost.isEmpty(), "Cannot reach " + lost.size() + " places, see the log");
        t.assertTrue(chairs == 5, "Mr. Damp has come down " + chairs + " times in five worlds");
        t.assertTrue(kinds.size() == 7 && ties.size() == 3 && carts > 10 && elves > 10 && alone * 6 < islands, "Only " + kinds + " and " + ties);
        int reef = 0, all = 0;
        for (int x = -1600; x < 1600; x += 32) for (int z = -1600; z < 1600; z += 32) {
            all++;
            if (Reefs.here(x, z)) reef++;
        }
        t.assertTrue(reef * 100 > all * 32 && reef * 100 < all * 44, "The reefs take up " + reef * 100 / all + " % of the sky");
        t.succeed();
    }

    private static void missing(List<Drawing> parts, Set<BlockPos> reached, String where, List<String> lost) {
        for (var part : parts) {
            for (var c : part.canvas().chests) if (!close(reached, part.centre().offset(c.x(), c.y(), c.z()))) lost.add("chest " + c + ", " + where);
            for (var m : part.canvas().markers) if (!close(reached, part.centre().offset(m.x(), m.y(), m.z()))) lost.add(m + ", " + where);
        }
    }

    private static boolean close(Set<BlockPos> reached, BlockPos goal) {
        for (var p : BlockPos.betweenClosed(goal.offset(-1, -1, -1), goal.offset(1, 1, 1))) if (reached.contains(p)) return true;
        return false;
    }

    /** Everywhere a player can walk, jump, fall three blocks or climb to from here. Earlier drawings win, as the last one placed does. */
    private static Set<BlockPos> walk(List<Drawing> parts, BlockPos start) {
        Set<BlockPos> reached = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(start));
        java.util.function.Function<BlockPos, net.minecraft.world.level.block.state.BlockState> at = p -> {
            for (var part : parts) {
                var state = part.at(p);
                if (state != null) return state;
            }
            return Blocks.AIR.defaultBlockState();
        };
        java.util.function.Predicate<BlockPos> free = p -> {
            var state = at.apply(p);
            return state.isAir() || state.is(net.minecraft.tags.BlockTags.DOORS) || state.is(Blocks.LADDER)
                    || state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        };
        while (!queue.isEmpty()) {
            var p = queue.remove();
            if (!reached.add(p)) continue;
            for (int y : new int[]{-1, 1}) if (at.apply(y > 0 ? p : p.below()).is(Blocks.LADDER) && free.test(p.above(y))) queue.add(p.above(y));
            for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 1; y >= -3; y--) {
                var q = p.relative(d).above(y);
                if (!free.test(q) || !free.test(q.above()) || free.test(q.below()) && !at.apply(q).is(Blocks.LADDER) || y == 1 && !free.test(p.above(2))) continue;
                boolean fall = true;
                for (int h = y; h <= 0; h++) fall &= free.test(p.relative(d).above(h + 1));
                if (fall) queue.add(q);
                break;
            }
        }
        return reached;
    }

    /** A chunk must hold exactly what was drawn, with loot in its chests and its elves on their way. */
    private static void islands(GameTestHelper t) {
        var level = realm(t, -1,-13, -2,-13, 0,-13, 1,-13, -1,-12, -2,-12, 0,-12, 1,-12);
        if (!(level.getServer() instanceof GameTestServer)) { t.succeed(); return; }
        var arrival = Archipelago.draw(level.getSeed(), Archipelago.main(level.getSeed(), 0, -3));
        var ties = new ArrayList<Drawing>();
        for (int[] cell : new int[][]{{0, -3}, {-1, -3}, {0, -4}}) for (var bridge : Archipelago.links(level.getSeed(), cell[0], cell[1])) ties.add(Archipelago.draw(level.getSeed(), bridge));
        int same = 0, elves = 0, chests = 0;
        for (var p : BlockPos.betweenClosed(-32, 60, -208, 31, 124, -193)) {
            var drawn = arrival.at(p);
            if (drawn == null || drawn.isAir() || ties.stream().anyMatch(tie -> tie.at(p) != null)) continue;
            t.assertTrue(level.getBlockState(p).is(drawn.getBlock()), "Drew " + drawn + " but found " + level.getBlockState(p) + " at " + p);
            same++;
        }
        var clip = new net.minecraft.world.level.levelgen.structure.BoundingBox(-32, 0, -208, 31, 255, -177);
        for (var m : arrival.canvas().markers) {
            var pos = arrival.centre().offset(m.x(), m.y(), m.z());
            if (!clip.isInside(pos)) continue;
            t.assertTrue(RealmResidents.queued(level, pos), "No elf at " + pos);
            elves++;
        }
        for (var c : arrival.canvas().chests) {
            var pos = arrival.centre().offset(c.x(), c.y(), c.z());
            if (!clip.isInside(pos)) continue;
            t.assertTrue(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box && box.getLootTable() != null, "No loot at " + pos);
            chests++;
        }
        t.assertTrue(same > 2000, "Only " + same + " blocks, " + elves + " elves, " + chests + " chests");
        t.succeed();
    }

    /** Walks the whole Citadel: over the bridge, up every stair, across the sky bridges and to every resident and chest. */
    private static void citadel(GameTestHelper t) {
        var parts = CitadelSite.parts();
        var mill = new BlockPos(SantaCitadel.ANNEX_X, SantaCitadel.ANNEX_Y, SantaCitadel.ANNEX_Z);
        Set<BlockPos> reached = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(new BlockPos(0, 1, -70)));
        while (!queue.isEmpty()) {
            var p = queue.remove();
            if (!reached.add(p)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 1; y >= -3; y--) {
                var q = p.relative(d).above(y);
                if (Math.abs(q.getZ()) > 71 || !free(q) || !free(q.above()) || free(q.below()) || y == 1 && !free(p.above(2))) continue;
                boolean fall = true;
                for (int h = y; h <= 0; h++) fall &= free(p.relative(d).above(h + 1));
                if (fall) queue.add(q);
                break;
            }
        }
        var goals = new LinkedHashMap<String, BlockPos>();
        goals.put("hall", new BlockPos(0, 1, 30));
        goals.put("clock room", new BlockPos(9, 26, -16));
        goals.put("attic", new BlockPos(6, 42, -16));
        goals.put("top of the great tower", new BlockPos(4, 70, 4));
        goals.put("belfry", new BlockPos(-45, 34, -22));
        goals.put("west sky bridge", new BlockPos(-30, 26, -19));
        goals.put("east sky bridge", new BlockPos(30, 26, -19));
        goals.put("wall walk", new BlockPos(0, 16, -44));
        goals.put("boiler house", new BlockPos(-37, 1, 6));
        goals.put("mill", mill.offset(0, 1, 1));
        for (int i = 0; i < 2; i++) {
            var canvas = parts.get(i).canvas();
            var o = i == 0 ? BlockPos.ZERO : mill;
            for (var c : canvas.chests) goals.put("chest " + i + " " + c, o.offset(c.x(), c.y(), c.z()));
            for (var m : canvas.markers) goals.put(i + " " + m, o.offset(m.x(), m.y(), m.z()));
        }
        var lost = new ArrayList<String>();
        goals.forEach((name, goal) -> { if (reached.stream().noneMatch(p -> p.distManhattan(goal) <= 2)) lost.add(name); });
        if (!lost.isEmpty()) Frostbound.LOGGER.error("Citadel: {} cells walked, cannot reach {}", reached.size(), lost);
        t.assertTrue(lost.isEmpty(), "Cannot reach " + lost.size() + " places, see the log");
        t.succeed();
    }

    /** Whether a body fits into this cell of the drawn Citadel. Cloud fills the ground inside the rim. */
    private static boolean free(BlockPos p) {
        for (int i = 1; i >= 0; i--) {
            var part = CitadelSite.parts().get(i);
            var q = i == 0 ? p : p.offset(-SantaCitadel.ANNEX_X, -SantaCitadel.ANNEX_Y, -SantaCitadel.ANNEX_Z);
            int id = part.canvas().cell(q.getX(), q.getY(), q.getZ());
            if (id == 1) return true;
            if (id > 1) return part.states()[id].getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        }
        return p.getY() > 0 || SantaCitadel.rim(p.getX(), p.getZ()) > 0.97;
    }

    private static void updraft(GameTestHelper t) {
        var level = realm(t, -1,-12, 0,-12, 0,-11, 0,-9, 0,-8);
        PortalTravel.prepareArrival(level);
        var first = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.EMERALD));
        BlockPos occupied = PortalTravel.arrivalSlot(level, first);
        first.snapTo(Vec3.atBottomCenterOf(occupied));
        level.addFreshEntity(first);
        PortalTravel.prepareArrival(level);
        var second = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.DIAMOND));
        BlockPos available = PortalTravel.arrivalSlot(level, second);
        t.assertTrue(!available.equals(occupied) && PortalTravel.safe(level, available, second), "Unsafe simultaneous entry");
        first.discard();
        // what somebody has built on the landing is still there after the next journey, even if they have filled all of it
        for (BlockPos p : BlockPos.betweenClosed(PortalTravel.ARRIVAL.offset(-3, 0, -3), PortalTravel.ARRIVAL.offset(3, 0, 3))) if (level.isEmptyBlock(p)) level.setBlock(p, Blocks.CHEST.defaultBlockState(), 2);
        long before = BlockPos.betweenClosedStream(PortalTravel.ARRIVAL.offset(-3, 0, -3), PortalTravel.ARRIVAL.offset(3, 0, 3)).filter(p -> level.getBlockState(p).is(Blocks.CHEST)).count();
        BlockPos squeezed = PortalTravel.arrive(level, second);
        long after = BlockPos.betweenClosedStream(PortalTravel.ARRIVAL.offset(-3, 0, -3), PortalTravel.ARRIVAL.offset(3, 0, 3)).filter(p -> level.getBlockState(p).is(Blocks.CHEST)).count();
        t.assertTrue(PortalTravel.safe(level, squeezed, second) && before > 20 && after == before - 1, "The landing lost " + (before - after) + " of " + before + " chests");
        for (BlockPos p : BlockPos.betweenClosed(PortalTravel.ARRIVAL.offset(-3, 0, -3), PortalTravel.ARRIVAL.offset(3, 0, 3))) if (level.getBlockState(p).is(Blocks.CHEST)) level.removeBlock(p, false);
        t.assertTrue(PortalFrame.find(level, PortalTravel.RETURN.foot(), Direction.Axis.X, true) != null, "No return portal");
        for (float hp : new float[]{.5F, 1, 3, 20, 40})
            t.assertTrue(CloudUpdraftHandler.nonlethal(hp, 40) < hp, "Lethal chill");
        for (int z : new int[]{-192, -160, -112}) {
            var item = new ItemEntity(level, 9, 6, z, new ItemStack(Items.DIAMOND));
            var pos = CloudUpdraftHandler.landing(level, item);
            t.assertTrue(PortalTravel.safe(level, pos, item),
                    "Unsafe landing " + pos);
            CloudUpdraftHandler.rescue(level, item);
            t.assertTrue(item.blockPosition().equals(pos) && item.getDeltaMovement().y > 0, "Missing lift");
        }
        t.succeed();
    }

    private RealmTests() {}
}

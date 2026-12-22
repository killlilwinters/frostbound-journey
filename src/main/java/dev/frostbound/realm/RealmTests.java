package dev.frostbound.realm;

import dev.frostbound.Frostbound;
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
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class RealmTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("north_star_portal", () -> RealmTests::portal);
        tests.register("cloud_routes", () -> RealmTests::routes);
        tests.register("realm_templates", () -> RealmTests::templates);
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
                "north_star_igniter", "north_star_compass", "elf_gift_crate", "festive_garland"))
            t.assertTrue(level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Frostbound.id(recipe))).isPresent(), recipe);
        t.succeed();
    }

    private static void routes(GameTestHelper t) {
        for (long seed = 0; seed < 64; seed++) {
            var noise = new SimplexNoise(RandomSource.create(seed));
            var repeat = new SimplexNoise(RandomSource.create(seed));
            Set<Archipelago.Island> seen = new HashSet<>();
            Deque<Archipelago.Island> queue = new ArrayDeque<>();
            queue.add(Archipelago.main(seed, 0, -3));
            while (!queue.isEmpty()) {
                var island = queue.remove();
                if (!seen.add(island)) continue;
                for (var edge : Archipelago.links(seed, island)) {
                    var start = edge.at(0);
                    var end = edge.at(edge.length() - 1);
                    t.assertTrue(island.bottom(start.getX(), start.getZ(), noise) <= start.getY()
                            && edge.to().bottom(end.getX(), end.getZ(), noise) <= end.getY(), "Floating tie " + seed);
                    t.assertTrue(island.bottom(start.getX(), start.getZ(), noise) == island.bottom(start.getX(), start.getZ(), repeat),
                            "Density changed");
                    if (edge.to().x() <= 128 && edge.to().z() <= 0) queue.add(edge.to());
                }
            }
            t.assertTrue(seen.contains(Archipelago.main(seed, 0, -1)), "No path for " + seed);
        }
        var level = realm(t, 0,-12, 0,-11, 0,-10, 0,-9, 0,-8, 0,-7, 0,-6, 0,-5, 0,-4);
        for (int z = -192; z <= -55; z++) {
            BlockPos floor = new BlockPos(0, 90, z);
            if (level.isEmptyBlock(floor)) floor = floor.below();
            t.assertTrue(!level.isEmptyBlock(floor) && level.getBlockState(floor.above()).getCollisionShape(level, floor.above()).isEmpty()
                    && level.isEmptyBlock(floor.above(2)), "Path blocked at " + floor);
        }
        t.succeed();
    }

    private static void templates(GameTestHelper t) {
        var level = realm(t, -1,2, 0,2, -2,0, 1,0, 0,-2, -1,-2, -1,-1, 0,-1, -1,-13, -2,-13, 2,2);
        var manager = level.getServer().getStructureTemplateManager();
        int count = 0, markers = 0;
        for (var id : manager.listTemplates().filter(id -> id.getNamespace().equals(Frostbound.MODID)
                && (id.getPath().startsWith("citadel/") || id.getPath().startsWith("cloud_realm/"))).toList()) {
            count++;
            var template = manager.get(id).orElseThrow();
            for (var marker : template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK)) {
                String name = marker.nbt().getStringOr("metadata", "");
                t.assertTrue(RealmPiece.handles(name), "Unhandled " + name);
                markers++;
                if (id.getPath().startsWith("citadel/")) {
                    var origin = CitadelAnchors.PIECES.get(id.getPath().substring(8));
                    t.assertTrue(!level.getBlockState(origin.offset(marker.pos())).is(Blocks.STRUCTURE_BLOCK), "Unconsumed " + name);
                }
            }
        }
        t.assertTrue(count == 18 && markers == 44, count + " templates, " + markers + " markers");
        if (level.getServer() instanceof GameTestServer) {
            for (BlockPos pos : CitadelAnchors.COURTYARD_SPAWNS)
                t.assertTrue(level.isEmptyBlock(pos) && RealmPiece.queued(level, pos), "Missing courtyard intent " + pos);
            var cottage = Archipelago.main(level.getSeed(), 0, -3);
            Archipelago.landmarks(cottage, (name, origin, rotation) -> {
                if (name.startsWith("elf_cottage_")) {
                    var template = manager.get(Frostbound.id("cloud_realm/" + name)).orElseThrow();
                    for (var marker : template.filterBlocks(origin, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK)) {
                        if (marker.nbt().getStringOr("metadata", "").equals("workshop_elf"))
                            t.assertTrue(RealmPiece.queued(level, marker.pos()), "No elf intent");
                    }
                }
            });
        }
        t.succeed();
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
        t.assertTrue(PortalFrame.find(level, PortalTravel.RETURN.foot(), Direction.Axis.X, true) != null, "No return portal");
        for (float hp : new float[]{.5F, 1, 3, 20, 40})
            t.assertTrue(CloudUpdraftHandler.nonlethal(hp, 40) < hp, "Lethal chill");
        for (int z : new int[]{-192, -160, -112}) {
            var item = new ItemEntity(level, 9, 6, z, new ItemStack(Items.DIAMOND));
            var pos = CloudUpdraftHandler.landing(level, item);
            t.assertTrue(PortalTravel.safe(level, pos, item) && level.getBlockState(pos.below()).is(ModBlocks.CLOUD_BLOCK.get()),
                    "Unsafe landing " + pos);
            CloudUpdraftHandler.rescue(level, item);
            t.assertTrue(item.blockPosition().equals(pos) && item.getDeltaMovement().y > 0, "Missing lift");
        }
        t.succeed();
    }

    private RealmTests() {}
}

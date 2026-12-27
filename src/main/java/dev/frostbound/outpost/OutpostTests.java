package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import dev.frostbound.block.BrassPipeBlock;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.RaiderCastle;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class OutpostTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("outpost_layout", () -> OutpostTests::layout);
        tests.register("outpost_castle", () -> OutpostTests::castle);
        tests.register("outpost_loot", () -> OutpostTests::loot);
        tests.register("outpost_vault", () -> OutpostTests::vault);
        tests.register("outpost_traps", () -> OutpostTests::traps);
        tests.register("outpost_ballista", () -> OutpostTests::ballista);
        tests.register("outpost_bars", () -> OutpostTests::bars);
        tests.register(bus);
    }

    /** Every keep and gate, twice: blocks exist, and a squad can walk from the bridge to the stairwell and to every chest in the keep. */
    private static void castle(GameTestHelper test) {
        int seed = 100;
        for (var keep : RaiderCastle.Keep.values()) for (var gate : RaiderCastle.Gate.values()) for (int i = 0; i < 2; i++) {
            String name = seed + " " + keep + " " + gate;
            var plan = CastlePiece.Plan.draw(new RaiderCastle(seed++, keep, gate));
            var castle = plan.castle();
            for (var m : castle.markers) if (OutpostStructure.Part.mob(m.name()) < 0) CastlePiece.fixture(m);
            var reached = new HashSet<BlockPos>();
            var pending = new ArrayDeque<BlockPos>(List.of(new BlockPos(0, 1, -4)));
            while (!pending.isEmpty()) {
                var p = pending.poll();
                if (!reached.add(p)) continue;
                for (int y = -1; y <= 1; y += 2) if ((ladder(plan, p) || ladder(plan, p.above(y))) && free(plan, p.above(y)) && free(plan, p.above(y + 1))) pending.add(p.above(y));      // up or down a ladder
                for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 1; y >= -3; y--) {
                    var q = p.relative(d).above(y);
                    if (!castle.inside(q.getX(), q.getY() + 2, q.getZ()) || !stands(plan, q) || y == 1 && !free(plan, p.above(2))) continue;
                    boolean fall = true;
                    for (int h = y; h <= 0; h++) fall &= free(plan, p.relative(d).above(h + 1));
                    if (fall) pending.add(q);
                    break;
                }
            }
            var out = Direction.from2DDataValue(castle.facing + 2);
            test.assertTrue(reached.stream().anyMatch(p -> p.getX() * out.getStepX() + p.getZ() * out.getStepZ() > 48), "No way out over the bridge " + name);
            test.assertTrue(reached.contains(new BlockPos(0, -5, 5)), "Stairwell blocked " + name);
            for (var c : castle.chests) test.assertTrue(reached.stream().anyMatch(p -> p.distManhattan(new BlockPos(c.x(), c.y(), c.z())) <= 2),
                    "Chest out of reach " + name + " " + c);
            for (String kind : List.of("spawn_frost_pillager", "spawn_ice_walker", "ice_ballista", "war_banner")) {
                long count = castle.markers.stream().filter(m -> m.name().equals(kind)).count();
                test.assertTrue(count >= (kind.equals("ice_ballista") ? 1 : 4), "Only " + count + " " + kind + " " + name);
            }
        }
        test.succeed();
    }

    private static boolean ladder(CastlePiece.Plan plan, BlockPos p) {
        int id = plan.castle().cell(p.getX(), p.getY(), p.getZ());
        return id > 1 && plan.states()[id].is(Blocks.LADDER);
    }

    private static boolean free(CastlePiece.Plan plan, BlockPos p) {
        int id = plan.castle().cell(p.getX(), p.getY(), p.getZ());
        if (id == 0) return p.getY() > plan.castle().low[plan.castle().column(p.getX(), p.getZ())];
        return id == 1 || plan.states()[id].is(Blocks.LADDER)
                || plan.states()[id].getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private static boolean stands(CastlePiece.Plan plan, BlockPos p) { return free(plan, p) && free(plan, p.above()) && !free(plan, p.below()); }

    private record Door(int piece, Direction facing) {}

    private static void layout(GameTestHelper test) {
        var manager = test.getLevel().getServer().getStructureTemplateManager();
        var seen = new HashSet<String>();
        for (int run = 0; run < 256 + 64; run++) {
            // the later ones lie one or two turns of the stairs deeper
            int seed = run % 256, turns = run < 256 ? 0 : 1 + run % 2, deep = turns * OutpostLayout.TURN;
            var plan = OutpostLayout.generate(seed, turns);
            test.assertTrue(plan.equals(OutpostLayout.generate(seed, turns)), "Non-repeatable seed " + seed);
            var boxes = new ArrayList<BoundingBox>();
            var doors = new HashMap<BlockPos, Door>();
            int tiles = 0, wardens = 0, vaults = 0, mines = 0;
            for (int i = 0; i < plan.size(); i++) {
                var piece = plan.get(i);
                var template = manager.get(Frostbound.id(piece.path())).orElseThrow();
                var settings = new StructurePlaceSettings().setRotation(piece.rotation());
                var box = template.getBoundingBox(settings, piece.origin());
                for (int j = 0; j < i; j++) test.assertTrue(!box.intersects(boxes.get(j)),
                        "Overlap " + seed + " " + piece.path() + " " + plan.get(j).path());
                boxes.add(box);
                if (piece.path().startsWith("frost_labyrinth/")) tiles++;
                if (piece.path().endsWith("warden_wing")) wardens++;
                if (piece.path().endsWith("vault_chamber")) vaults++;
                if (piece.path().endsWith("glacial_mine")) mines++;
                if (seen.add(piece.path())) {
                    if (piece.path().startsWith("frost_labyrinth/")) verifyRoom(test, piece.path(), template);
                    for (var m : template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK)) {
                        String id = m.nbt().getStringOr("metadata", "");
                        if (OutpostStructure.Part.mob(id) < 0) OutpostStructure.Part.fixture(id, m.pos());
                    }
                    if (piece.path().endsWith("glacial_mine")) {
                        int ore = template.filterBlocks(piece.origin(), settings, ModBlocks.AURORA_STAR_ORE.get()).size()
                                + template.filterBlocks(piece.origin(), settings, ModBlocks.DEEPSLATE_AURORA_STAR_ORE.get()).size();
                        test.assertTrue(ore >= 30 && ore <= 45, "Ore count " + ore);
                    }
                }
                for (var m : template.filterBlocks(piece.origin(), settings, Blocks.STRUCTURE_BLOCK)) {
                    if (!m.nbt().getStringOr("metadata", "").endsWith("connector")) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if (!box.isInside(m.pos().relative(d))) doors.put(m.pos(), new Door(i, d));
                    }
                }
            }
            test.assertTrue(tiles >= 18 && tiles <= 30 && wardens == 1 && vaults == 1 && mines == 1, "Counts " + seed);
            // Check the breach and mine seams, then traverse actual rotated template ports at matching Y.
            var graph = new HashMap<Integer, Set<Integer>>();
            join(test, boxes, graph, 5, 6, new BlockPos(9,-18-deep,89), Direction.SOUTH);
            join(test, boxes, graph, 6, 7, new BlockPos(9,-37-deep,90), Direction.NORTH);
            // the stairs go down without a gap, however often they turn
            for (int i = plan.size() - turns, up = -1; i <= plan.size(); up = i++) {
                int now = i < plan.size() ? i : 0, under = up < 0 ? 0 : boxes.get(up).minY();
                if (turns == 0) break;
                test.assertTrue(boxes.get(now).maxY() == under - 1 && boxes.get(now).minX() == boxes.get(0).minX() && boxes.get(now).minZ() == boxes.get(0).minZ(), "Gap in the stairs " + seed + " under " + under);
                if (up >= 0) graph.computeIfAbsent(now, k -> new HashSet<>()).add(up);
                if (up >= 0) graph.computeIfAbsent(up, k -> new HashSet<>()).add(now);
            }
            for (var entry : doors.entrySet()) {
                Door a = entry.getValue(), b = doors.get(entry.getKey().relative(a.facing));
                test.assertTrue(b != null && a.facing == b.facing.getOpposite(), "Open port " + seed + " " + entry.getKey());
                graph.computeIfAbsent(a.piece, k -> new HashSet<>()).add(b.piece);
            }
            Set<Integer> reached = new HashSet<>();
            var pending = new ArrayList<>(List.of(0));
            while (!pending.isEmpty()) {
                int p = pending.removeLast();
                if (reached.add(p)) pending.addAll(graph.getOrDefault(p, Set.of()));
            }
            test.assertTrue(reached.size() == plan.size(), "Unreachable room " + seed);
        }
        test.assertTrue(seen.size() == 20, "Templates covered " + seen);
        test.succeed();
    }

    // Verify the premise of the inter-room graph on the actual NBT, once per tile.
    // Each port must have a clear 3x4 opening and lead to the other ports and the Warden.
    private static void verifyRoom(GameTestHelper test, String name, StructureTemplate template) {
        var settings = new StructurePlaceSettings();
        var box = template.getBoundingBox(settings, BlockPos.ZERO);
        Set<BlockPos> clear = new HashSet<>();
        for (var block : List.of(Blocks.AIR, Blocks.STONE_PRESSURE_PLATE))
            for (var cell : template.filterBlocks(BlockPos.ZERO, settings, block)) clear.add(cell.pos());
        var ports = new ArrayList<BlockPos>();
        for (var m : template.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK)) {
            String id = m.nbt().getStringOr("metadata", "");
            if (OutpostStructure.Part.mob(id) >= 0 || id.equals("connector")) clear.add(m.pos());
            if (id.equals("connector") || id.equals("labyrinth_warden_spawn")) ports.add(m.pos());
        }
        for (var port : ports) for (var d : Direction.Plane.HORIZONTAL) {
            if (box.isInside(port.relative(d))) continue;
            for (int w = -1; w <= 1; w++) for (int h = 0; h < 4; h++)
                test.assertTrue(clear.contains(port.relative(d.getClockWise(), w).above(h)), "Narrow doorway " + name);
        }
        var pending = new ArrayList<>(List.of(ports.getFirst()));
        Set<BlockPos> visited = new HashSet<>();
        while (!pending.isEmpty()) {
            var p = pending.removeLast();
            if (!visited.add(p)) continue;
            for (var d : Direction.Plane.HORIZONTAL) for (int step = -1; step <= 1; step++) {
                var next = p.relative(d).above(step);
                if (clear.contains(next) && clear.contains(next.above()) && !clear.contains(next.below())
                        && !visited.contains(next)) pending.add(next);
            }
        }
        test.assertTrue(visited.containsAll(ports), "Internal route blocked " + name);
    }

    private static void join(GameTestHelper test, List<BoundingBox> boxes, Map<Integer, Set<Integer>> graph,
                             int a, int b, BlockPos seam, Direction dir) {
        test.assertTrue(boxes.get(a).isInside(seam) && boxes.get(b).isInside(seam.relative(dir)), "Broken seam " + seam);
        graph.computeIfAbsent(a, k -> new HashSet<>()).add(b);
    }

    private static void loot(GameTestHelper test) {
        var level = test.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        for (String id : List.of("outpost_barracks", "outpost_armory", "outpost_keep", "labyrinth_cell", "labyrinth_supply", "outpost_vault")) {
            var loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Frostbound.id("chests/" + id)));
            for (int i = 1; i <= 20; i++) {
                var stacks = loot.getRandomItems(params, i);
                test.assertTrue(!stacks.isEmpty(), "Empty " + id);
                if (!id.equals("outpost_vault")) continue;
                int weapons = 0, stars = 0, tablets = 0;
                Set<String> potions = new HashSet<>();
                for (var stack : stacks) {
                    String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    if (Set.of("hearthfire_blade", "glacial_aegis", "frost_piercing_crossbow").contains(name)) weapons++;
                    if (name.startsWith("tablet_")) tablets++;
                    if (name.equals("aurora_star_ingot")) stars += stack.getCount();
                    if (stack.is(Items.POTION)) potions.add(stack.get(DataComponents.POTION_CONTENTS).potion().orElseThrow().getRegisteredName());
                }
                test.assertTrue(weapons == 1 && stars >= 2 && stars <= 4 && tablets == 4
                        && potions.containsAll(List.of("frostbound:frost_resistance", "frostbound:long_frost_resistance"))
                        && stacks.stream().anyMatch(s -> s.is(Items.GOLDEN_APPLE))
                        && stacks.stream().anyMatch(s -> s.is(Items.TOTEM_OF_UNDYING)), "Vault guarantees " + stacks);
            }
        }
        test.succeed();
    }

    private static void vault(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos p = test.absolutePos(new BlockPos(1,1,1));
        var block = OutpostModule.VAULT.get();
        var context = StructurePieceSerializationContext.fromLevel(level);
        var vault = OutpostLayout.generate(42, 0).stream().filter(v -> v.path().endsWith("vault_chamber")).findFirst().orElseThrow();
        var original = new OutpostStructure.Part(context.structureTemplateManager(),
                p.subtract(vault.origin()).offset(-11,-5,-21), vault);
        var loaded = OutpostModule.PART.get().load(context, original.createTag(context));
        level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        // Place two disjoint clips in reverse order, using a deserialized piece as in a partially explored outpost.
        for (BlockPos cell : List.of(p.east(), p.west(), p)) {
            loaded.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                    new BoundingBox(cell), new ChunkPos(cell.getX() >> 4, cell.getZ() >> 4), p);
            if (!cell.equals(p)) test.assertTrue(level.getBlockState(p).is(Blocks.STONE), "Wrote outside clip");
            test.assertTrue(level.getBlockState(cell).is(block), "Missing vault part " + cell);
        }
        // Two racks side by side become one stand, and both hold something.
        BlockPos rack = p.above(4);
        RackBlock.place(level, rack, Direction.EAST, true);
        RackBlock.place(level, rack.south(), Direction.EAST, true);
        test.assertTrue(level.getBlockState(rack).getValue(RackBlock.LEFT) && level.getBlockState(rack.south()).getValue(RackBlock.RIGHT)
                && !level.getBlockState(rack).getValue(RackBlock.RIGHT), "Racks do not join " + level.getBlockState(rack));
        int diamonds = 0;
        for (BlockPos at : List.of(rack, rack.south())) for (var stack : ((RackEntity)level.getBlockEntity(at)).items) {
            test.assertTrue(!stack.isEmpty(), "Empty vault rack");
            if (stack.is(Items.DIAMOND_SWORD)) diamonds++;
        }
        test.assertTrue(diamonds == 1, "Diamond blades on one wall: " + diamonds);
        // A pipe laid against the side of a riser bends it, and every elbow opens towards both of its neighbours.
        BlockPos pipe = p.above(4).east(3);
        level.setBlockAndUpdate(pipe, BrassPipeBlock.between(Direction.DOWN, Direction.UP));
        level.setBlockAndUpdate(pipe.above(), BrassPipeBlock.between(Direction.DOWN, Direction.UP));
        level.setBlockAndUpdate(pipe.above().north(), BrassPipeBlock.between(Direction.SOUTH, Direction.NORTH));
        test.assertTrue(level.getBlockState(pipe.above()).equals(BrassPipeBlock.between(Direction.DOWN, Direction.NORTH))
                && level.getBlockState(pipe).equals(BrassPipeBlock.between(Direction.DOWN, Direction.UP)), "No elbow " + level.getBlockState(pipe.above()));
        ItemStack keys = new ItemStack(OutpostModule.KEY.get(), 2);
        test.assertTrue(!block.unlock(level, p, new ItemStack(Items.STICK)), "Wrong key");
        test.assertTrue(block.unlock(level, p, keys) && !block.unlock(level, p, keys) && keys.getCount() == 1, "Double unlock");
        test.runAfterDelay(44, () -> {
            var state = level.getBlockState(p);
            var chest = (VaultEntity)level.getBlockEntity(p);
            var copy = (VaultEntity)BlockEntity.loadStatic(p, state, chest.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            test.assertTrue(state.getValue(VaultBlock.STAGE) == VaultBlock.OPEN && !copy.isEmpty()
                    && !block.unlock(level, p, keys), "Vault save/load");
            test.succeed();
        });
    }

    /** Whichever way it was put down and wherever its gunner looks: the bow turns there, and the bolt leaves from its point and flies that way. */
    private static void ballista(GameTestHelper test) {
        var level = test.getLevel();
        var player = dev.frostbound.citadel.CitadelTests.fighter(test, Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 3, 3))));
        BlockPos at = test.absolutePos(new BlockPos(1, 3, 1));
        for (Direction front : Direction.Plane.HORIZONTAL) for (int turn = 0; turn < 360; turn += 45) for (int pitch : new int[] {-50, -10, 0, 30}) {
            level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(at, OutpostModule.ballista(front));
            var bow = (BallistaEntity)level.getBlockEntity(at);
            test.assertTrue(bow.direction().distanceTo(Vec3.atLowerCornerOf(front.getUnitVec3i())) < 0.01, "It does not begin where it was put down to look");
            player.setYRot(turn);
            player.setXRot(pitch);
            player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(new ItemStack(OutpostModule.BALLISTA.get())));
            level.getBlockState(at).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            var bolts = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.Arrow.class, new net.minecraft.world.phys.AABB(at).inflate(3));
            Vec3 look = player.getLookAngle();
            test.assertTrue(bolts.size() == 1, bolts.size() + " bolts");
            var bolt = bolts.getFirst();
            test.assertTrue(bolt.position().distanceTo(bow.pivot().add(look.scale(BallistaEntity.REACH))) < 0.1, "The bolt starts at " + bolt.position().subtract(bow.pivot()) + " and not at the bow");
            test.assertTrue(bolt.getDeltaMovement().normalize().distanceTo(look) < 0.02 && bow.direction().distanceTo(look) < 0.02, "Looked " + look + ", bow " + bow.direction() + ", bolt " + bolt.getDeltaMovement());
            bolt.discard();
            var copy = (BallistaEntity)BlockEntity.loadStatic(at, level.getBlockState(at), bow.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            test.assertTrue(copy.direction().distanceTo(look) < 0.02 && copy.shownYaw(1) == copy.shownYaw(0), "It forgets where it looked");
        }
        // left to itself it keeps an eye on somebody who walks about
        var bow = (BallistaEntity)level.getBlockEntity(at);
        level.setBlock(at, level.getBlockState(at).setValue(FixtureBlock.PHASE, 2), 2);
        bow.follow(player);
        player.snapTo(at.getX() + 4.5, at.getY() + 2, at.getZ() - 5.5, 0, 0);
        test.runAfterDelay(4, () -> {
            Vec3 to = player.getEyePosition().subtract(bow.pivot()).normalize();
            boolean on = bow.direction().distanceTo(to) < 0.1;
            level.getServer().getPlayerList().remove(player);
            test.assertTrue(on, "It looks " + bow.direction() + " and not " + to);
            test.succeed();
        });
    }

    /** The arms of the bars are kept in the templates, so none of them may reach into a gap. */
    private static void bars(GameTestHelper test) {
        var manager = test.getLevel().getServer().getStructureTemplateManager();
        var seen = new HashSet<String>();
        int count = 0;
        for (int seed = 0; seed < 64; seed++) for (var piece : OutpostLayout.generate(seed, 1)) {
            if (!seen.add(piece.path())) continue;
            var template = manager.get(Frostbound.id(piece.path())).orElseThrow();
            var air = new HashSet<BlockPos>();
            for (var cell : template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.AIR)) air.add(cell.pos());
            for (var cell : template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.IRON_BARS)) for (Direction d : Direction.Plane.HORIZONTAL) {
                count++;
                test.assertTrue(!cell.state().getValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d)) || !air.contains(cell.pos().relative(d)), "Bars into a gap in " + piece.path() + " at " + cell.pos().toShortString());
            }
        }
        test.assertTrue(count > 100, "Only " + count + " bars");
        test.succeed();
    }

    private static void traps(GameTestHelper test) {
        var level = test.getLevel();
        var spike = test.absolutePos(new BlockPos(1,1,1));
        var dart = spike.above(2).south(2);
        level.setBlockAndUpdate(spike, OutpostModule.SPIKE.get().defaultBlockState());
        level.setBlockAndUpdate(dart, OutpostModule.DART.get().defaultBlockState());
        level.setBlock(spike.above(), Blocks.STONE_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWERED,true), 2);
        test.runAfterDelay(6, () -> {
            test.assertTrue(level.getBlockState(spike).getValue(FixtureBlock.PHASE) == 1
                    && level.getBlockState(dart).getValue(FixtureBlock.PHASE) == 2, "Plate trigger");
            level.removeBlock(spike.above(), false);
        });
        test.runAfterDelay(8 + FrostboundConfig.SERVER.trapCooldown.get(), () -> {
            test.assertTrue(level.getBlockState(spike).getValue(FixtureBlock.PHASE) == 0
                    && level.getBlockState(dart).getValue(FixtureBlock.PHASE) == 0, "Re-arm");
            test.succeed();
        });
    }
}

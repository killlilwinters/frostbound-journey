package dev.frostbound.outpost;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.tale.world.Minster;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class OutpostStructure extends Structure {
    static final MapCodec<OutpostStructure> CODEC = simpleCodec(OutpostStructure::new);

    private static final int SPACING = 50;           // as in worldgen/structure_set/frost_raider_outpost.json

    OutpostStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return OutpostModule.STRUCTURE.get(); }

    /** How far apart the places are where the land over the dungeon is measured, and how much of it has to lie over every roof. */
    private static final int GRID = 8, COVER = 6;
    /** Where the castle may stand, seen from the middle of its chunk. Further out its last rooms would be too far from that chunk to be built at all. */
    private static final int[][] PLACES = {{0, 0}, {16, 0}, {0, 16}, {-16, 0}, {0, -16}, {32, 0}, {0, 32}, {-32, 0}, {0, -32}, {24, 24}, {-24, 24}, {-24, -24}, {24, -24}};

    /** A place for an outpost, the rooms under it, and how many more turns of stairs lead down to them. */
    record Spot(BlockPos centre, long design, long rooms, int turns) {}

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.ofNullable(search(context)).map(spot -> new GenerationStub(spot.centre, builder -> {
            BlockPos centre = spot.centre;
            builder.addPiece(new CastlePiece(CastlePiece.Design.at(spot.design, Math.floorDiv(context.chunkPos().x(), SPACING),
                    Math.floorDiv(context.chunkPos().z(), SPACING)), centre.south(CastlePiece.KEEP_Z)));
            List<Part> parts = parts(context.structureTemplateManager(), spot);
            for (Part part : parts) if (!shaft(part)) builder.addPiece(new CoverPiece(part.getBoundingBox()));
            parts.forEach(builder::addPiece);
        }));
    }

    static List<Part> parts(StructureTemplateManager templates, Spot spot) {
        return OutpostLayout.generate(spot.rooms, spot.turns).stream().map(piece -> new Part(templates, spot.centre.below(6), piece)).toList();
    }

    /** The stairs right under the keep. They come up out of the ground on purpose. */
    private static boolean shaft(Part part) { return part.name().contains("keep_shaft"); }

    /**
     * The rooms reach ninety blocks away from the keep, much further than the castle does, and wherever the land falls away they used to stand in the open. So look for a place where all of them
     * lie well under the ground: with longer stairs, with the wing of the warden on the other side, or a little further on.
     */
    static Spot search(GenerationContext context) {
        if (!context.couldValidBiomeExistOnTopOfChunkCenter()) return null;
        int x0 = context.chunkPos().getMiddleBlockX(), z0 = context.chunkPos().getMiddleBlockZ();
        long design = context.random().nextLong(), rooms = context.random().nextLong();
        var land = new HashMap<Long, Integer>();
        var surface = new HashMap<Long, Integer>();                                 // the places share many of their points, and a height costs much more than all the rest
        for (int[] place : PLACES) {
            int x = x0 + place[0], z = z0 + place[1];
            if (Minster.distance(context.seed(), x, z) < Minster.KEEP_AWAY) continue;
            // the wrong land is by far the most common reason to give up, and one height is enough to see it
            BlockPos sight = new BlockPos(x, surface.computeIfAbsent(ChunkPos.pack(x, z), k -> height(context, x, z, Heightmap.Types.WORLD_SURFACE_WG)) + 4, z);
            if (!context.isValidBiome(new GenerationStub(sight, builder -> {}))) continue;
            // The courtyard sits a little above most of the land it covers, so the castle always has a mound to stand on.
            int[] heights = new int[25];
            for (int i = 0; i < heights.length; i++) {
                int px = x + (i % 5 - 2) * 16, pz = z + CastlePiece.KEEP_Z + (i / 5 - 2) * 16;
                heights[i] = surface.computeIfAbsent(ChunkPos.pack(px, pz), k -> height(context, px, pz, Heightmap.Types.WORLD_SURFACE_WG));
            }
            Arrays.sort(heights);
            BlockPos centre = new BlockPos(x, heights[15] + 4, z);
            if (heights[24] - heights[0] > 48 || centre.getY() - 50 < context.heightAccessor().getMinY() || centre.getY() + 84 > context.heightAccessor().getMaxY()
                    || !context.isValidBiome(new GenerationStub(centre, builder -> {}))) continue;
            for (int other = 0; other < 3; other++) {
                Spot spot = new Spot(centre, design, rooms + other * 0x9E3779B97F4A7C15L, 0);
                int bare = bare(context, land, spot), turns = Math.max(0, Math.ceilDiv(bare, OutpostLayout.TURN));
                if (turns <= 2 && centre.getY() - 50 - turns * OutpostLayout.TURN >= context.heightAccessor().getMinY()) return new Spot(centre, design, spot.rooms, turns);
            }
        }
        return null;
    }

    private static int height(GenerationContext context, int x, int z, Heightmap.Types what) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, what, context.heightAccessor(), context.randomState());
    }

    /** How many blocks deeper the rooms have to lie so that all of them are covered. */
    private static int bare(GenerationContext context, Map<Long, Integer> land, Spot spot) {
        int most = Integer.MIN_VALUE;
        for (Part part : parts(context.structureTemplateManager(), spot)) {
            if (shaft(part)) continue;
            BoundingBox box = part.getBoundingBox();
            for (int gx = Math.floorDiv(box.minX() - 3, GRID); gx <= Math.ceilDiv(box.maxX() + 3, GRID); gx++) for (int gz = Math.floorDiv(box.minZ() - 3, GRID); gz <= Math.ceilDiv(box.maxZ() + 3, GRID); gz++) {
                int x = gx * GRID, z = gz * GRID;
                int top = land.computeIfAbsent(ChunkPos.pack(x, z), k -> height(context, x, z, Heightmap.Types.OCEAN_FLOOR_WG));
                // the castle brings its own hill
                if (Math.hypot(x - spot.centre.getX(), z - spot.centre.getZ() - CastlePiece.KEEP_Z) < 26) top = Math.max(top, spot.centre.getY() - 8);
                most = Math.max(most, box.maxY() + COVER - top);
            }
        }
        return most;
    }

    /** For the terrain map: how many places of the grid within {@code reach} blocks get an outpost, and how each of them lies. */
    static List<String> survey(ServerLevel level, int reach) {
        var outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE, Frostbound.id(OutpostModule.ID)));
        var spread = (RandomSpreadStructurePlacement) level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
                .getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Frostbound.id(OutpostModule.ID))).placement();
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        List<String> lines = new ArrayList<>();
        int cells = reach / 16 / spread.spacing(), found = 0, before = 0, hung = 0, moved = 0;
        long most = 0, all = 0;
        int[] turns = new int[3];
        for (int gx = -cells; gx < cells; gx++) for (int gz = -cells; gz < cells; gz++) {
            ChunkPos at = spread.getPotentialStructureChunk(level.getSeed(), gx * spread.spacing(), gz * spread.spacing());
            var context = new GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED),
                    source.randomState(), level.getStructureTemplateManager(), level.getSeed(), at, level, outpost.biomes()::contains);
            long start = System.nanoTime();
            Spot spot = search(context);
            long took = System.nanoTime() - start;
            most = Math.max(most, took / 1_000_000);
            all += took / 1_000;
            // what it was like when only the ground under the castle counted
            int x = at.getMiddleBlockX(), z = at.getMiddleBlockZ();
            int[] h = new int[25];
            for (int i = 0; i < 25; i++) h[i] = height(context, x + (i % 5 - 2) * 15, z + CastlePiece.KEEP_Z + (i / 5 - 2) * 15, Heightmap.Types.WORLD_SURFACE_WG);
            Arrays.sort(h);
            BlockPos old = new BlockPos(x, h[15] + 4, z);
            boolean stood = context.isValidBiome(new GenerationStub(old, builder -> {})) && Minster.distance(level.getSeed(), x, z) >= Minster.KEEP_AWAY && h[24] - h[0] <= 48 && old.getY() - 50 >= level.getMinY();
            var random = new GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), context.climateSampler(), source.randomState(), level.getStructureTemplateManager(), level.getSeed(), at, level, outpost.biomes()::contains).random();
            long design = random.nextLong(), rooms = random.nextLong();
            int bare = stood ? bare(context, new HashMap<>(), new Spot(old, design, rooms, 0)) - COVER : 0;
            if (stood) before++;
            if (stood && bare > 0) hung++;
            if (spot != null) {
                found++;
                turns[spot.turns]++;
                if (spot.centre.getX() != x || spot.centre.getZ() != z) moved++;
            }
            if (stood || spot != null) lines.add("outpost " + (spot == null ? "none" : spot.centre.toShortString() + " turns " + spot.turns) + (stood ? "; before " + old.toShortString() + (bare > 0 ? " bare by " + bare : "") : "; none before"));
        }
        lines.add("outposts " + found + " of " + 4 * cells * cells + " places, " + before + " before, of which " + hung + " stuck out; turns " + Arrays.toString(turns) + ", moved " + moved + ", slowest search " + most + " ms, all together " + all / 1000 + " ms");
        return lines;
    }

    static final class Part extends TemplateStructurePiece {
        Part(StructureTemplateManager manager, BlockPos base, OutpostLayout.Piece p) {
            super(OutpostModule.PART.get(), 0, manager, Frostbound.id(p.path()), Frostbound.id(p.path()).toString(),
                    settings(p.rotation()), base.offset(p.origin()));
        }

        String name() { return templateName; }

        Part(StructurePieceSerializationContext context, CompoundTag tag) {
            super(OutpostModule.PART.get(), tag, context.structureTemplateManager(),
                    id -> settings(Rotation.valueOf(tag.getStringOr("Turn", "NONE"))));
        }

        private static StructurePlaceSettings settings(Rotation rotation) {
            return new StructurePlaceSettings().setRotation(rotation).setKnownShape(true)
                    .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putString("Turn", getRotation().name());
        }

        private BlockPos at(int x, int y, int z) {
            return templatePosition.offset(new BlockPos(x, y, z).rotate(getRotation()));
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
            // A piece can be processed concurrently for different chunks. Never mutate its shared placeSettings.
            var local = placeSettings.copy().setBoundingBox(clip);
            template.placeInWorld(level, templatePosition, reference, local, random, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            for (var marker : template.filterBlocks(templatePosition, local, Blocks.STRUCTURE_BLOCK)) {
                handleDataMarker(marker.nbt().getStringOr("metadata", ""), marker.pos(), level, random, clip);
            }
            if (templateName.endsWith("vault_chamber")) {
                // Secondary cells may be across a chunk boundary from the marker.
                put(level, clip, at(10,5,21), OutpostModule.VAULT.get().defaultBlockState().setValue(VaultBlock.SIDE, VaultBlock.Side.WEST));
                put(level, clip, at(12,5,21), OutpostModule.VAULT.get().defaultBlockState().setValue(VaultBlock.SIDE, VaultBlock.Side.EAST));
                // The way down to the mine is behind one more patch of ice in the back wall. Only its cracks give it away.
                for (int x = 10; x <= 12; x++) for (int y = 5; y <= 8; y++) {
                    if (y < 8 || x == 11) put(level, clip, at(x,y,25), OutpostModule.WALL.get().defaultBlockState());
                    put(level, clip, at(x,y,26), Blocks.AIR.defaultBlockState());
                }
            }
            if (templateName.contains("dead_end_cell") || templateName.contains("corridor_straight_b")
                    || templateName.endsWith("end_cap")) {
                BlockPos p = at(4,1,3);
                if (clip.isInside(p)) sentry(level, p, templateName.endsWith("_b") ? 5 : 4);
            }
        }

        private static void put(ServerLevelAccessor level, BoundingBox clip, BlockPos pos, BlockState state) {
            if (clip.isInside(pos)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }

        // The helper needs a live ServerLevel. A saved block tick bridges worldgen threads and the main thread.
        static void sentry(ServerLevelAccessor level, BlockPos p, int index) {
            level.setBlock(p, OutpostModule.SENTRY.get().defaultBlockState().setValue(SentryBlock.KIND, index), 2);
            level.scheduleTick(p, OutpostModule.SENTRY.get(), 1);
        }

        @Override
        protected void handleDataMarker(String id, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox clip) {
            if (!clip.isInside(pos)) return;
            BlockPos local = pos.subtract(templatePosition).rotate(Rotation.values()[(4 - getRotation().ordinal()) % 4]);
            int kind = mob(id);
            if (kind >= 0) {
                sentry(level, pos, kind);
                return;
            }
            if (id.equals("weapon_rack")) {
                RackBlock.place(level, pos, getRotation().rotate(local.getX() > 11 ? Direction.WEST : Direction.EAST), templateName.endsWith("vault_chamber"));
                return;
            }
            BlockState state = fixture(id, local);
            level.setBlock(pos, state.rotate(getRotation()), 2);
            if (state.is(OutpostModule.DART.get()) || state.is(OutpostModule.SPIKE.get()) || state.is(OutpostModule.BALLISTA.get()))
                level.scheduleTick(pos, state.getBlock(), 5);
        }

        static int mob(String id) {
            return switch (id) {
                case "spawn_frost_pillager" -> 0;
                case "spawn_ice_walker" -> 1;
                case "spawn_frost_brute_gatekeeper" -> 2;
                case "labyrinth_warden_spawn" -> 3;
                case "spawn_undead_iceman" -> 4;
                case "spawn_frost_skeleton" -> 5;
                default -> -1;
            };
        }

        static BlockState fixture(String id, BlockPos local) {
            int x = local.getX(), z = local.getZ();
            return switch (id) {
                case "connector", "labyrinth_connector" -> Blocks.AIR.defaultBlockState();
                case "outpost_vault_chest" -> OutpostModule.VAULT.get().defaultBlockState();
                case "vault_key_pedestal" -> (FrostSpawns.type("labyrinth_warden") == null
                        ? OutpostModule.PEDESTAL.get() : Blocks.SOUL_LANTERN).defaultBlockState();
                case "ice_dart_trap" -> OutpostModule.DART.get().defaultBlockState()
                        .setValue(FixtureBlock.FACING, x == 2 ? Direction.EAST : Direction.WEST);
                case "frost_spike_trap" -> OutpostModule.SPIKE.get().defaultBlockState();
                case "war_banner", "ice_ballista" -> (id.equals("war_banner") ? OutpostModule.BANNER : OutpostModule.BALLISTA)
                        .get().defaultBlockState().setValue(FixtureBlock.FACING, z >= 40 ? Direction.SOUTH : Direction.NORTH);
                case "weapon_rack" -> OutpostModule.RACK.get().defaultBlockState();
                case "squall_emitter" -> OutpostModule.SQUALL.get().defaultBlockState();
                case "soul_brazier" -> Blocks.SOUL_CAMPFIRE.defaultBlockState();
                case "cavern_breach" -> OutpostModule.WALL.get().defaultBlockState();
                default -> throw new IllegalArgumentException("Unhandled outpost marker " + id);
            };
        }
    }
}

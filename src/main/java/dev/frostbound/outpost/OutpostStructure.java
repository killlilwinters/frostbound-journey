package dev.frostbound.outpost;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.tale.world.Minster;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class OutpostStructure extends Structure {
    static final MapCodec<OutpostStructure> CODEC = simpleCodec(OutpostStructure::new);

    private static final int SPACING = 50;           // as in worldgen/structure_set/frost_raider_outpost.json

    OutpostStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return OutpostModule.STRUCTURE.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!context.couldValidBiomeExistOnTopOfChunkCenter()) return Optional.empty();
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        if (Minster.distance(context.seed(), x, z) < Minster.KEEP_AWAY) return Optional.empty();
        // The courtyard sits a little above most of the land it covers, so the castle always has a mound to stand on.
        int[] heights = new int[25];
        for (int i = 0; i < heights.length; i++) heights[i] = context.chunkGenerator().getFirstOccupiedHeight(
                x + (i % 5 - 2) * 15, z + CastlePiece.KEEP_Z + (i / 5 - 2) * 15, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        Arrays.sort(heights);
        int yard = heights[15] + 4;
        if (heights[24] - heights[0] > 48 || yard - 50 < context.heightAccessor().getMinY() || yard + 84 > context.heightAccessor().getMaxY())
            return Optional.empty();
        BlockPos centre = new BlockPos(x, yard, z);
        return Optional.of(new GenerationStub(centre, builder -> {
            builder.addPiece(new CastlePiece(CastlePiece.Design.at(context.random().nextLong(), Math.floorDiv(context.chunkPos().x(), SPACING),
                    Math.floorDiv(context.chunkPos().z(), SPACING)), centre.south(CastlePiece.KEEP_Z)));
            for (var piece : OutpostLayout.generate(context.random().nextLong())) {
                builder.addPiece(new Part(context.structureTemplateManager(), centre.below(6), piece));
            }
        }));
    }

    static final class Part extends TemplateStructurePiece {
        Part(StructureTemplateManager manager, BlockPos base, OutpostLayout.Piece p) {
            super(OutpostModule.PART.get(), 0, manager, Frostbound.id(p.path()), Frostbound.id(p.path()).toString(),
                    settings(p.rotation()), base.offset(p.origin()));
        }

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

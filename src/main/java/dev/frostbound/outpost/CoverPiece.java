package dev.frostbound.outpost;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/**
 * Earth over one room of the labyrinth, for the places where a cleft between two measured points lays it bare after all. Where the land is high enough, which is nearly everywhere, it does nothing.
 * It is laid before the room is built, so the room keeps its air.
 */
final class CoverPiece extends StructurePiece implements PieceBeardifierModifier {
    /** How far the earth reaches beyond the walls, and how much of it lies on the roof. */
    static final int SKIRT = 6, THICK = 3;

    CoverPiece(BoundingBox room) {
        super(OutpostModule.COVER.get(), 0, new BoundingBox(room.minX() - SKIRT, room.minY() - 1, room.minZ() - SKIRT, room.maxX() + SKIRT, room.maxY() + THICK, room.maxZ() + SKIRT));
    }

    CoverPiece(StructurePieceSerializationContext context, CompoundTag tag) { super(OutpostModule.COVER.get(), tag); }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

    @Override public BoundingBox getBeardifierBox() { return boundingBox; }
    @Override public TerrainAdjustment getTerrainAdjustment() { return TerrainAdjustment.NONE; }
    @Override public int getBeardifierGroundLevelDelta() { return 0; }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        var at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(clip.minX(), boundingBox.minX()); x <= Math.min(clip.maxX(), boundingBox.maxX()); x++)
            for (int z = Math.max(clip.minZ(), boundingBox.minZ()); z <= Math.min(clip.maxZ(), boundingBox.maxZ()); z++) {
                // full height over the room and two blocks around it, then a bank
                int out = Math.max(Math.max(boundingBox.minX() + SKIRT - x, x - boundingBox.maxX() + SKIRT), Math.max(boundingBox.minZ() + SKIRT - z, z - boundingBox.maxZ() + SKIRT));
                int top = boundingBox.maxY() - Math.max(0, out - 2) * 2, was = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                if (was >= top) continue;
                while (was > boundingBox.minY() && !level.getBlockState(at.set(x, was, z)).isSolidRender()) was--;
                while (was < top && level.getBlockState(at.set(x, was + 1, z)).isSolidRender()) was++;                     // the hill of the castle
                if (was >= top) continue;
                // what lay on top before lies on top again
                BlockState skin = level.getBlockState(at.set(x, was, z));
                if (!skin.isSolidRender() || skin.is(BlockTags.LOGS)) skin = Blocks.GRASS_BLOCK.defaultBlockState();
                for (int y = was; y <= top; y++) {
                    BlockState earth = y < top - 2 ? Blocks.STONE.defaultBlockState() : y < top ? Blocks.DIRT.defaultBlockState() : skin;
                    level.setBlock(at.set(x, y, z), earth, Block.UPDATE_CLIENTS);
                }
            }
    }
}

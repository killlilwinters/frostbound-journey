package dev.frostbound.village;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

/**
 * A jigsaw village that never floats. Every house and square stands on a full floor of stone; where the ground falls away under it, a low gap is
 * walled up and a high one gets timber piers on stone feet, with beams, braces and a few lanterns, like a pier over the ice.
 */
public final class StiltVillageStructure extends Structure {
    static final MapCodec<StiltVillageStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i), JigsawStructure.CODEC.forGetter(s -> s.plan)).apply(i, StiltVillageStructure::new));
    /** Up to here the gap is simply filled. */
    static final int WALLED = 3;
    private static final int DEEPEST = 48, SPAN = 5, TIER = 7, SITE = 48, LAKE = 4;
    private final JigsawStructure plan;

    private StiltVillageStructure(StructureSettings settings, JigsawStructure plan) {
        super(settings);
        this.plan = plan;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return level(context) ? plan.findGenerationPoint(context) : Optional.empty();
    }

    /** People settle where the ground is fairly level: most of the site lies within a few blocks of its middle, none of it far above or below, and hardly any of it is a lake. */
    private static boolean level(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), middle = height(context, x, z, Heightmap.Types.WORLD_SURFACE_WG), even = 0, wet = 0;
        for (int dx = -SITE; dx <= SITE; dx += SITE / 2) {
            for (int dz = -SITE; dz <= SITE; dz += SITE / 2) {
                int here = height(context, x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG), off = Math.abs(here - middle);
                if (off > 16) return false;
                if (off <= 6) even++;
                if (height(context, x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG) < here && ++wet > LAKE) return false;
            }
        }
        return even >= 20;      // of 25
    }

    private static int height(GenerationContext context, int x, int z, Heightmap.Types what) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, what, context.heightAccessor(), context.randomState());
    }

    @Override public StructureType<?> type() { return WinterVillagers.STILT_VILLAGE.get(); }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, PiecesContainer pieces) {
        for (StructurePiece piece : pieces.pieces()) {
            if (piece instanceof PoolElementStructurePiece part && part.getElement().getProjection() == StructureTemplatePool.Projection.RIGID && piece.getBoundingBox().intersects(chunk))
                support(level, piece.getBoundingBox(), chunk);
        }
    }

    /** Carries the floor {@code box.minY()} down to the ground, inside {@code chunk} only. */
    static void support(WorldGenLevel level, BoundingBox box, BoundingBox chunk) {
        if (box.getXSpan() < SPAN || box.getZSpan() < SPAN) return;            // a lamp or a snowman needs no pier
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), chunk.minX()); x <= Math.min(box.maxX(), chunk.maxX()); x++) {
            for (int z = Math.max(box.minZ(), chunk.minZ()); z <= Math.min(box.maxZ(), chunk.maxZ()); z++) {
                int gap = gap(level, at, x, box.minY(), z);
                if (gap == 0) continue;
                if (gap <= WALLED) {
                    for (int d = 1; d <= gap; d++) set(level, at.set(x, box.minY() - d, z), Blocks.STONE_BRICKS.defaultBlockState());
                    continue;
                }
                pier(level, at, box, x, z, gap);
            }
        }
    }

    private static void pier(WorldGenLevel level, BlockPos.MutableBlockPos at, BoundingBox box, int x, int z, int gap) {
        int dx = x - box.minX(), dz = z - box.minZ(), wide = box.getXSpan(), deep = box.getZSpan(), y = box.minY();
        boolean onX = post(dx, wide), onZ = post(dz, deep), edge = dx == 0 || dz == 0 || dx == wide - 1 || dz == deep - 1;
        if (onX && onZ) {
            for (int d = 1; d <= gap; d++) set(level, at.set(x, y - d, z), d > gap - 2 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_LOG.defaultBlockState());
            return;
        }
        if (!onX && !onZ) return;
        Direction.Axis along = onZ ? Direction.Axis.X : Direction.Axis.Z;       // the beam runs from post to post
        BlockState beam = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
        set(level, at.set(x, y - 1, z), beam);
        int here = onZ ? dx : dz, size = onZ ? wide : deep;
        boolean before = post(here - 1, size), after = post(here + 1, size);
        if (before || after) {
            Direction toPost = Direction.fromAxisAndDirection(along, before ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
            set(level, at.set(x, y - 2, z), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.FACING, toPost));
        } else if (edge && middle(here, size)) {
            set(level, at.set(x, y - 2, z), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        if (edge) for (int d = 1 + TIER; d <= gap - 3; d += TIER) set(level, at.set(x, y - d, z), beam);
    }

    /** Posts stand on both ends and about every five blocks between them. */
    static boolean post(int at, int size) {
        int spans = Math.max(1, Math.round((size - 1) / (float) SPAN));
        for (int i = 0; i <= spans; i++) if (Math.round(i * (size - 1) / (float) spans) == at) return true;
        return false;
    }

    private static boolean middle(int at, int size) {
        int back = 0, on = 0;
        while (at - back > 0 && !post(at - back, size)) back++;
        while (at + on < size - 1 && !post(at + on, size)) on++;
        return back == on || back == on + 1;
    }

    /** How many blocks of nothing lie under the floor; zero where the ground is out of reach, because no pier would stand there. */
    private static int gap(LevelReader level, BlockPos.MutableBlockPos at, int x, int floor, int z) {
        for (int d = 1; d <= DEEPEST && floor - d > level.getMinY(); d++) {
            if (!passable(level.getBlockState(at.set(x, floor - d, z)))) return d - 1;
        }
        return 0;
    }

    private static boolean passable(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.liquid() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.SNOW);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (passable(level.getBlockState(pos))) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}

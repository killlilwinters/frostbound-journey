package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.world.Minster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/**
 * Keeps the big scenery off our villages, our outposts and the land round the cathedral: no toy train in a living room, no lollipop through a castle wall.
 * Great trees are kept off the villages only: at the {@code cathedral} they may grow, and the frost makes ice of them.
 */
public record ClearOfStructuresFilter(boolean cathedral) implements PlacementFilter {
    public static final MapCodec<ClearOfStructuresFilter> CODEC = Codec.BOOL.optionalFieldOf("cathedral", true).xmap(ClearOfStructuresFilter::new, ClearOfStructuresFilter::cathedral);
    private static final int MARGIN = 8;

    @Override
    public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
        for (int dx = -MARGIN; dx <= MARGIN; dx += 2 * MARGIN) {
            for (int dz = -MARGIN; dz <= MARGIN; dz += 2 * MARGIN) if (taken(context.level(), origin.getX() + dx, origin.getZ() + dz)) return false;
        }
        return true;
    }

    private boolean taken(WorldGenLevel level, int x, int z) {
        if (cathedral && Minster.touches(level, x, z, 0)) return true;
        var chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z), ChunkStatus.STRUCTURE_REFERENCES, false);
        if (chunk == null) return false;
        var names = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var entry : chunk.getAllReferences().entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            var id = names.getKey(entry.getKey());
            if (id != null && id.getNamespace().equals(Frostbound.MODID)) return true;
        }
        return false;
    }

    @Override
    public MapCodec<ClearOfStructuresFilter> codec() {
        return CODEC;
    }
}

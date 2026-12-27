package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class OutpostTracker extends SavedData {
    private static final SavedDataType<OutpostTracker> TYPE = new SavedDataType<>(Frostbound.id("conquered_outposts"),
            () -> new OutpostTracker(List.of()), BlockPos.CODEC.listOf().xmap(OutpostTracker::new, t -> List.copyOf(t.conquered)));
    private final Set<BlockPos> conquered;

    private OutpostTracker(List<BlockPos> positions) { conquered = new HashSet<>(positions); }

    static void conquer(ServerLevel level, BlockPos vault) {
        var tracker = level.getDataStorage().computeIfAbsent(TYPE);
        // Stable centre of the start chunk. Never conflate exploration-map references with conquest.
        // The castle may stand a little away from it, so ask the structure whose vault this is.
        var structure = level.registryAccess().getOrThrow(ResourceKey.create(Registries.STRUCTURE, Frostbound.id(OutpostModule.ID))).value();
        var start = level.structureManager().getStructureAt(vault, structure);
        if (start != null && tracker.conquered.add(start.getChunkPos().getMiddleBlockPosition(0))) tracker.setDirty();
    }

    static boolean isConquered(ServerLevel level, ChunkPos start) {
        return level.getDataStorage().computeIfAbsent(TYPE).conquered.contains(start.getMiddleBlockPosition(0));
    }

    /** Server thread, on compass use. Checks nearest candidates first, up to four spread regions away. */
    public static Optional<BlockPos> nearestUnconquered(ServerLevel level, BlockPos from) {
        var id = Frostbound.id(OutpostModule.ID);
        var registry = level.registryAccess();
        var structure = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, id)).value();
        var set = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, id)).value();
        if (!(set.placement() instanceof RandomSpreadStructurePlacement spread)) return Optional.empty();
        var tracker = level.getDataStorage().computeIfAbsent(TYPE);
        var candidates = new ArrayList<ChunkPos>();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            ChunkPos chunk = spread.getPotentialStructureChunk(level.getSeed(), (from.getX() >> 4) + x * spread.spacing(),
                    (from.getZ() >> 4) + z * spread.spacing());
            if (!tracker.conquered.contains(chunk.getMiddleBlockPosition(0))) candidates.add(chunk);
        }
        candidates.sort(Comparator.comparingDouble(c -> c.getMiddleBlockPosition(0).distSqr(from)));
        var manager = level.structureManager();
        for (var pos : candidates) {
            var result = manager.checkStructurePresence(pos, structure, spread, false);
            if (result == StructureCheckResult.START_NOT_PRESENT) continue;
            var start = manager.getStartForStructure(structure, level.getChunk(pos.x(), pos.z(), ChunkStatus.STRUCTURE_STARTS));
            if (start == null) continue;
            for (var piece : start.getPieces()) if (piece instanceof CastlePiece castle) return Optional.of(castle.yard().atY(level.getSeaLevel()));
            return Optional.of(pos.getMiddleBlockPosition(level.getSeaLevel()));
        }
        return Optional.empty();
    }
}

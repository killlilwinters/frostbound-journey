package dev.frostbound.isle;

import com.mojang.serialization.MapCodec;
import dev.frostbound.castle.LighthouseIsle;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Finds deep water with no coast in sight. Which way the pier looks and how the rock is shaped depend on nothing but the seed and the place, so that the light can be shown before the island is there. */
final class IsleStructure extends Structure {
    static final MapCodec<IsleStructure> CODEC = simpleCodec(IsleStructure::new);
    /** How far the nearest beach has to be away, and how deep the sea must be under the rock. */
    private static final int OFFING = 150, DEEP = 14;

    IsleStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return IsleModule.ISLE.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        BlockPos centre = centre(c.chunkPos(), c.chunkGenerator().getSeaLevel());
        if (floor(c, centre.getX(), centre.getZ()) > centre.getY() - DEEP) return Optional.empty();
        for (int ring = 1; ring <= 3; ring++) for (int k = 0; k < 6 + 2 * ring; k++) {
            double a = 2 * Math.PI * (k + 0.5 * ring) / (6 + 2 * ring), r = OFFING * ring / 3.0;
            if (floor(c, centre.getX() + (int) (Math.cos(a) * r), centre.getZ() + (int) (Math.sin(a) * r)) > centre.getY() - (ring < 3 ? 8 : 3)) return Optional.empty();
        }
        return Optional.of(new GenerationStub(centre, builder -> builder.addPiece(new IslePiece(design(c.seed(), c.chunkPos()), turn(c.seed(), c.chunkPos()), centre))));
    }

    private static int floor(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
    }

    /** The topmost block of water in the middle of the island. */
    static BlockPos centre(ChunkPos chunk, int sea) { return new BlockPos(chunk.getMiddleBlockX(), sea - 1, chunk.getMiddleBlockZ()); }

    static long design(long seed, ChunkPos chunk) { return Mth.getSeed(chunk.x(), (int) seed, chunk.z()); }

    static int turn(long seed, ChunkPos chunk) { return (int) (design(seed ^ 0x5EA11L, chunk) >>> 21) & 3; }

    /** Where the star of that island is. */
    static BlockPos star(long seed, ChunkPos chunk, int sea) {
        return centre(chunk, sea).offset(IslePiece.turned(LighthouseIsle.TX, LighthouseIsle.STAR, LighthouseIsle.TZ, turn(seed, chunk)));
    }
}

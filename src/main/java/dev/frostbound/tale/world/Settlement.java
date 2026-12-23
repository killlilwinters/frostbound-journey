package dev.frostbound.tale.world;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Where a town, an abbey or a farm stands. Every kind of place has a grid of its own, and in each cell of it at most one anchor, found from the seed and the shape
 * of the land alone. So the parts of a place can be built chunk by chunk, in any order, and still belong together.
 */
final class Settlement {
    static final int NONE = Integer.MIN_VALUE;

    /** @param front the way the place faces: out to sea, down the slope, or along its road
     *  @param lie   what {@link Lie#fit} found out about the ground, for the builders */
    record Site(BlockPos heart, Direction front, int[] lie, long seed) {
        Direction side() {
            return front.getClockWise();
        }

        /** Along the front, seen from the heart. */
        int u(int x, int z) {
            return (x - heart.getX()) * side().getStepX() + (z - heart.getZ()) * side().getStepZ();
        }

        int v(int x, int z) {
            return (x - heart.getX()) * front.getStepX() + (z - heart.getZ()) * front.getStepZ();
        }

        BlockPos at(int u, int v, int y) {
            return new BlockPos(heart.getX() + side().getStepX() * u + front.getStepX() * v, y, heart.getZ() + side().getStepZ() * u + front.getStepZ() * v);
        }

        RandomSource random(int salt) {
            return RandomSource.create(seed ^ salt * 0x9E3779B97F4A7C15L);
        }
    }

    /** Reads the bare land, before anything grows on it, at any distance. {@code last}: nothing better was found in this cell, so ask for less. */
    record Land(ChunkGenerator generator, RandomState state, WorldGenLevel level, NoiseBiomeResolver biomes, boolean last) {
        boolean is(int x, int z, ResourceKey<Biome> biome) {
            return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(72), QuartPos.fromBlock(z)).is(biome);
        }

        int height(int x, int z) {
            return generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
        }
    }

    /** Whether a place of this kind can stand here, and how it lies. */
    interface Lie {
        Site fit(Land land, int x, int z, long seed);
    }

    /** @param cell size of a cell in blocks, @param radius how far a place reaches at most, @param tries places looked at in each cell */
    record Kind(ResourceKey<Biome> biome, int cell, int radius, int tries, double share, long salt, Lie lie) {}

    private record Key(long seed, long salt, int x, int z) {}

    private static final Map<Key, Optional<Site>> FOUND = new ConcurrentHashMap<>();

    private Settlement() {}

    /** The nearest place of this kind whose reach covers (x, z), or null. */
    static Site near(WorldGenLevel level, Kind kind, int x, int z) {
        Site best = null;
        int least = kind.radius + 1;
        for (int cx = Math.floorDiv(x - kind.radius, kind.cell); cx <= Math.floorDiv(x + kind.radius, kind.cell); cx++) {
            for (int cz = Math.floorDiv(z - kind.radius, kind.cell); cz <= Math.floorDiv(z + kind.radius, kind.cell); cz++) {
                Site s = cell(level, kind, cx, cz);
                if (s == null) continue;
                int far = Math.max(Math.abs(s.heart.getX() - x), Math.abs(s.heart.getZ() - z));
                if (far >= least) continue;
                least = far;
                best = s;
            }
        }
        return best;
    }

    private static Site cell(WorldGenLevel level, Kind kind, int cx, int cz) {
        Key key = new Key(level.getSeed(), kind.salt, cx, cz);
        Optional<Site> known = FOUND.get(key);
        if (known == null) {
            known = Optional.ofNullable(search(level, kind, cx, cz));
            if (FOUND.size() > 4096) FOUND.clear();
            FOUND.put(key, known);
        }
        return known.orElse(null);
    }

    private static Site search(WorldGenLevel level, Kind kind, int cx, int cz) {
        long own = level.getSeed() ^ kind.salt * 0x5DEECE66DL ^ cx * 341873128712L ^ cz * 132897987541L;
        RandomSource random = RandomSource.create(own);
        if (random.nextDouble() >= kind.share) return null;
        var source = level.getLevel().getChunkSource();
        ChunkGenerator generator = source.getGenerator();
        NoiseBiomeResolver biomes = generator.getBiomeSource().createResolver(source.randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
        int margin = kind.radius / 2;
        for (int t = 0; t < 2 * kind.tries; t++) {
            Land land = new Land(generator, source.randomState(), level, biomes, t >= kind.tries);
            int x = cx * kind.cell + margin + random.nextInt(kind.cell - 2 * margin), z = cz * kind.cell + margin + random.nextInt(kind.cell - 2 * margin);
            if (!land.is(x, z, kind.biome)) continue;
            Site s = kind.lie.fit(land, x, z, own);
            if (s != null) return s;
        }
        return null;
    }
}

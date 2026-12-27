package dev.frostbound.tale.world;

import com.google.common.base.Suppliers;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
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
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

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

        /**
         * Whether the great shapes of the land, without the bumps on them, reach up to {@code y} here. Right to within a few blocks, and very much cheaper than {@link #height}: a search should
         * rule out with it whatever it can, and look closely at the rest only.
         */
        boolean roughly(int x, int y, int z) {
            if (!(generator instanceof NoiseBasedChunkGenerator noise)) return height(x, z) >= y;
            return state.getSampler(noise.generatorSettings().value().noiseRouter().depth()).sampleValue(SamplerContext.EMPTY_UNCACHED, x, y, z) >= 0.0F;
        }

        /** Every block of the box between two corners, worked out in one go as a chunk would be. Asking block by block costs a hundred times as much. */
        Ground ground(BlockPos one, BlockPos other) {
            BoundingBox box = BoundingBox.fromCorners(one, other);
            BitSet solid = new BitSet();
            DensityVolume volume = new DensityVolume(box.getXSpan(), box.getYSpan(), box.getZSpan(), box.minX(), box.minY(), box.minZ());
            if (generator instanceof NoiseBasedChunkGenerator noise) {
                SamplerContext context = SamplerContext.builder().enableCaches().build();
                try (var density = state.getSampler(noise.generatorSettings().value().noiseRouter().finalDensity()).bind(context).sampleVolume(volume)) {
                    for (int i = 0; i < volume.size(); i++) if (density.get(i) > 0.0F) solid.set(i);
                }
                context.clearCaches();
            } else {
                for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++)
                    for (int y = Math.min(box.maxY(), height(x, z)); y >= box.minY(); y--) solid.set(volume.indexOfBlock(x, y, z));
            }
            return new Ground(volume, solid);
        }
    }

    record Ground(DensityVolume volume, BitSet blocks) {
        boolean solid(BlockPos at) {
            int i = volume.indexOfBlock(at.getX(), at.getY(), at.getZ());
            return i >= 0 && blocks.get(i);
        }
    }

    /** Whether a place of this kind can stand here, and how it lies. */
    interface Lie {
        Site fit(Land land, int x, int z, long seed);
    }

    /** @param biome the land it belongs to, or null when the lie of it decides
     *  @param cell size of a cell in blocks, @param radius how far a place reaches at most, @param tries places looked at in each cell */
    record Kind(ResourceKey<Biome> biome, int cell, int radius, int tries, double share, long salt, Lie lie) {}

    private record Key(long seed, long salt, int x, int z) {}

    private static final Map<Key, Supplier<Site>> FOUND = new ConcurrentHashMap<>();

    private Settlement() {}

    /** The nearest place of this kind whose reach covers (x, z), or null. */
    static Site near(WorldGenLevel level, Kind kind, int x, int z) {
        return near(level, kind, x, z, kind.radius);
    }

    /** The nearest place of this kind no further off than this, or null. For signposts and the like, which stand far outside it. */
    static Site near(WorldGenLevel level, Kind kind, int x, int z, int reach) {
        Site best = null;
        int least = reach + 1;
        for (int cx = Math.floorDiv(x - reach, kind.cell); cx <= Math.floorDiv(x + reach, kind.cell); cx++) {
            for (int cz = Math.floorDiv(z - reach, kind.cell); cz <= Math.floorDiv(z + reach, kind.cell); cz++) {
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

    /** Every place of this kind no further off than this, for things so close together that the reach of one goes over the next. */
    static List<Site> around(WorldGenLevel level, Kind kind, int x, int z, int reach) {
        List<Site> found = new ArrayList<>();
        for (int cx = Math.floorDiv(x - reach, kind.cell); cx <= Math.floorDiv(x + reach, kind.cell); cx++) for (int cz = Math.floorDiv(z - reach, kind.cell); cz <= Math.floorDiv(z + reach, kind.cell); cz++) {
            Site s = cell(level, kind, cx, cz);
            if (s != null && Math.max(Math.abs(s.heart.getX() - x), Math.abs(s.heart.getZ() - z)) <= reach) found.add(s);
        }
        return found;
    }

    private static Site cell(WorldGenLevel level, Kind kind, int cx, int cz) {
        Key key = new Key(level.getSeed(), kind.salt, cx, cz);
        Supplier<Site> known = FOUND.get(key);
        if (known == null) {
            if (FOUND.size() > 4096) FOUND.clear();
            // neighbouring chunks grow on several threads and all ask for the same cell: one of them looks, the others wait for it
            known = FOUND.computeIfAbsent(key, k -> Suppliers.memoize(() -> search(level, kind, cx, cz)));
        }
        return known.get();
    }

    /** The bare land of this world, for whoever has to know how high it is a long way off. */
    static Land land(WorldGenLevel level) {
        var source = level.getLevel().getChunkSource();
        ChunkGenerator generator = source.getGenerator();
        return new Land(generator, source.randomState(), level, generator.getBiomeSource().createResolver(source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED)), false);
    }

    private static Site search(WorldGenLevel level, Kind kind, int cx, int cz) {
        long own = level.getSeed() ^ kind.salt * 0x5DEECE66DL ^ cx * 341873128712L ^ cz * 132897987541L;
        RandomSource random = RandomSource.create(own);
        if (random.nextDouble() >= kind.share) return null;
        var source = level.getLevel().getChunkSource();
        ChunkGenerator generator = source.getGenerator();
        NoiseBiomeResolver biomes = generator.getBiomeSource().createResolver(source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED));
        int margin = kind.radius / 2;
        for (int t = 0; t < 2 * kind.tries; t++) {
            Land land = new Land(generator, source.randomState(), level, biomes, t >= kind.tries);
            int x = cx * kind.cell + margin + random.nextInt(kind.cell - 2 * margin), z = cz * kind.cell + margin + random.nextInt(kind.cell - 2 * margin);
            if (kind.biome != null && !land.is(x, z, kind.biome) || Minster.distance(level.getSeed(), x, z) < Minster.RADIUS + kind.radius) continue;
            Site s = kind.lie.fit(land, x, z, own);
            if (s != null && !crowded(land, kind, s.heart)) return s;
        }
        return null;
    }

    /** Every kind of place, the ones hardest to find room for first. Each keeps clear of those before it, never of those after it, so no two of them can wait for each other. */
    private static final class Rank {
        static final List<Kind> ALL = List.of(Glade.TOWN.kind, Trestle.TOWN.kind, ValveNine.TOWN.kind, AlmondGulch.TOWN.kind, Landing.TOWN.kind, Survey.TOWN.kind, Toastwood.TOWN.kind, SpindleHollow.TOWN.kind,
            Harbor.HARBOR, Harbor.COVE, Outposts.WATCH.kind, Outposts.CURE.kind, Outposts.SCRIBES.kind, Outposts.QUILT_GREEN.kind, Outposts.MUSIC_SCHOOL.kind, Hamlets.GUILD.kind, Hamlets.BATH_HOUSES.kind,
            Hamlets.FEAST.kind, Hamlets.POST.kind, WaferArch.TOWN.kind);
    }

    /** Whether a place of another kind already lies here. Two lands meet anywhere, and the towns of both would be built into each other. */
    private static boolean crowded(Land land, Kind kind, BlockPos heart) {
        int x = heart.getX(), z = heart.getZ();
        for (Kind other : Rank.ALL) {
            if (other == kind) return false;
            if (kind == WaferArch.TOWN.kind && other == AlmondGulch.TOWN.kind) continue;         // the arch sees to that itself, and likes to stand close by
            int apart = kind.radius + other.radius;
            if (other.biome != null && !touches(land, x, z, apart, other.biome)) continue;
            if (near(land.level, other, x, z, apart) != null) return true;
        }
        return false;
    }

    private static boolean touches(Land land, int x, int z, int reach, ResourceKey<Biome> biome) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (land.is(x + dx * reach / 2, z + dz * reach / 2, biome)) return true;
        return false;
    }
}

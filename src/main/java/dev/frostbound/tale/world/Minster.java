package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.keeper.CathedralData;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * There is one cathedral in a world. Its place follows from the seed and the shape of the land, is looked for once, before the first chunk of a new world is made,
 * and is then written down. Everything that builds, freezes or guards it asks here.
 */
public final class Minster {
    /** How far from the middle of the world it stands. */
    private static final int NEAR = 1500, FAR = 3000;
    /** How far its clearing, its road and its village reach at most. */
    static final int RADIUS = 240;

    private record Here(long seed, Settlement.Site site) {}

    private static volatile Here here;

    public static void install(IEventBus gameBus) {
        gameBus.addListener((LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) load(level);
        });
        gameBus.addListener((ServerStoppedEvent e) -> here = null);
    }

    private static void load(ServerLevel level) {
        here = null;
        CathedralData data = CathedralData.get(level.getServer());
        if (!data.searched()) {
            long start = System.nanoTime();
            Settlement.Site s = search(level);
            data.settle(Optional.ofNullable(s).map(f -> new CathedralData.Stand(f.heart(), f.front(), List.of(f.lie()[0], f.lie()[1], f.lie()[2]), f.seed())));
            Frostbound.LOGGER.info("The cathedral of this world: {} ({} ms)", s == null ? "no room for one" : "found", (System.nanoTime() - start) / 1_000_000);
        }
        data.stand().ifPresent(s -> here = new Here(level.getSeed(), new Settlement.Site(s.heart(), s.front(), s.lie().stream().mapToInt(Integer::intValue).toArray(), s.seed())));
    }

    // ------------------------------------------------------------------------- the search
    /** What a place has to offer, from the best to what will do. */
    private enum Wish {
        GLADE(900, true, true), GLADE_ALONE(500, true, false), ANYWHERE(500, false, true), WHATEVER(700, false, false);

        final int tries;
        final boolean glade, strict;

        Wish(int tries, boolean glade, boolean strict) {
            this.tries = tries;
            this.glade = glade;
            this.strict = strict;
        }
    }

    private static Settlement.Site search(ServerLevel level) {
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var biomes = generator.getBiomeSource().createResolver(source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED));
        long own = level.getSeed() ^ 9011 * 0x5DEECE66DL;
        if (!(generator instanceof NoiseBasedChunkGenerator)) return null;                                              // a flat world has no place for it
        for (int ring = 0; ring < 4; ring++) {
            Settlement.Site s = search(level, generator, source.randomState(), biomes, own + 97L * ring, NEAR + ring * (FAR - NEAR), FAR + ring * (FAR - NEAR));
            if (s != null) return s;
        }
        return null;
    }

    private static Settlement.Site search(ServerLevel level, ChunkGenerator generator, RandomState state, NoiseBiomeResolver biomes, long own, double near, double farthest) {
        for (Wish wish : Wish.values()) {
            RandomSource random = RandomSource.create(own + wish.ordinal());
            Settlement.Land land = new Settlement.Land(generator, state, level, biomes, !wish.strict);
            for (int t = 0; t < wish.tries; t++) {
                double turn = random.nextDouble() * Math.PI * 2, far = Math.sqrt(near * near + random.nextDouble() * (farthest * farthest - near * near));
                int x = (int) (Math.cos(turn) * far), z = (int) (Math.sin(turn) * far);
                if (wish.glade && !glade(land, x, z, wish.strict)) continue;
                Settlement.Site s = Abbey.fit(land, x, z, own ^ t * 0x9E3779B97F4A7C15L, wish.glade);
                if (s == null || wish.strict && !alone(level, s.heart())) continue;
                Frostbound.LOGGER.info("A place for the cathedral: {} after {} tries, {} blocks out", wish, t + 1, (int) far);
                return s;
            }
        }
        return null;
    }

    /** Whether the glade reaches as far as the clearing does, or at least covers its middle. */
    private static boolean glade(Settlement.Land land, int x, int z, boolean whole) {
        if (!land.is(x, z, FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE)) return false;
        if (!whole) return true;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (!land.is(x + (int) (72 * Math.cos(a)), z + (int) (72 * Math.sin(a)), FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE)) return false;
        }
        return true;
    }

    /** Nothing of vanilla's stands or lies close enough to grow into the church. Our own villages and castles keep away by themselves. */
    private static boolean alone(ServerLevel level, BlockPos heart) {
        var state = level.getChunkSource().getGeneratorState();
        int x = SectionPos.blockToSectionCoord(heart.getX()), z = SectionPos.blockToSectionCoord(heart.getZ());
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread) || spread.spacing() < 8) continue;             // mineshafts are everywhere
            if (set.unwrapKey().filter(k -> k.identifier().getNamespace().equals(Frostbound.MODID)).isPresent()) continue;
            if (state.hasStructureChunkInRange(set, x, z, 7)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------------- asking for it
    /** The cathedral, if (x, z) belongs to its grounds. */
    static Settlement.Site near(WorldGenLevel level, int x, int z) {
        Settlement.Site s = site(level);
        return s != null && Math.max(Math.abs(s.heart().getX() - x), Math.abs(s.heart().getZ() - z)) <= RADIUS ? s : null;
    }

    static Settlement.Site site(WorldGenLevel level) {
        Here h = here;
        return h != null && level.getLevel().dimension() == Level.OVERWORLD && level.getSeed() == h.seed ? h.site : null;
    }

    /** How far this place is from the church, or a very long way when there is none. For things that only know the seed. */
    public static double distance(long seed, int x, int z) {
        Here h = here;
        return h == null || h.seed != seed ? 1e9 : Math.hypot(h.site.heart().getX() - x, h.site.heart().getZ() - z);
    }

    /** The church itself, for the compass, the eye, the camera and the tests. */
    public static Optional<Sites.Place> place(ServerLevel level) {
        Settlement.Site s = site(level);
        return s == null ? Optional.empty() : Optional.of(new Sites.Place(s.heart(), s.front()));
    }

    private Minster() {}
}

package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.keeper.CathedralData;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.ChunkEvent;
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
    /** How far from it the first signs of the frost can be. */
    static final int REACH = 490;
    /** No village of ours and no castle has its middle nearer than this. */
    public static final int KEEP_AWAY = RADIUS + 130;

    private record Here(long seed, Settlement.Site site) {}

    private static volatile Here here;

    public static void install(IEventBus gameBus) {
        gameBus.addListener((LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) load(level);
        });
        gameBus.addListener((ServerStoppedEvent e) -> here = null);
        gameBus.addListener((ChunkEvent.Load e) -> {
            if (here == null || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
            var at = e.getChunk().getPos();
            if (near(level, at.getMiddleBlockX(), at.getMiddleBlockZ(), REACH) != null && CathedralData.get(level.getServer()).fallen()) clear(level, e.getChunk());
        });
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
        recall(level);
    }

    /** Reads once more what is written down about the place. */
    public static void recall(ServerLevel level) {
        here = null;
        CathedralData.get(level.getServer()).stand().ifPresent(s -> here = new Here(level.getSeed(), new Settlement.Site(s.heart(), s.front(), s.lie().stream().mapToInt(Integer::intValue).toArray(), s.seed())));
    }

    // ------------------------------------------------------------------------- the search
    /** Lands it may stand in when there is no glade wide enough: cold, dark or plain ones, never a canyon of gingerbread. Datapacks may add to them. */
    private static final TagKey<Biome> GROUNDS = TagKey.create(Registries.BIOME, Frostbound.id("cathedral_grounds"));

    private static Settlement.Site search(ServerLevel level) {
        return search(level, 0, 0);
    }

    /** For the maps: looks for the place as worlds would whose middle lies far away from ours, and says what the search found on its way. */
    public static void survey(ServerLevel level, int worlds) {
        for (int k = 0; k < worlds; k++) {
            int x = (k % 6 + 1) * 9000, z = (k / 6) * 9000;
            long start = System.nanoTime();
            Settlement.Site s = search(level, x, z);
            Frostbound.LOGGER.info("[Map] world {}: {} ({} ms)", k, s == null ? "no room" : s.heart().toShortString() + " " + level.getChunkSource().getGenerator().getBiomeSource()
                .createResolver(level.getChunkSource().randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED))
                .getNoiseBiome(QuartPos.fromBlock(s.heart().getX()), QuartPos.fromBlock(72), QuartPos.fromBlock(s.heart().getZ())).getRegisteredName(), (System.nanoTime() - start) / 1_000_000);
        }
    }

    private static Settlement.Site search(ServerLevel level, int midX, int midZ) {
        var source = level.getChunkSource();
        if (!(source.getGenerator() instanceof NoiseBasedChunkGenerator generator)) return null;                        // a flat world has no place for it
        var biomes = generator.getBiomeSource().createResolver(source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED));
        long own = level.getSeed() ^ 9011 * 0x5DEECE66DL ^ midX * 341873128712L ^ midZ * 132897987541L;
        for (int ring = 0; ring < 4; ring++) {
            Settlement.Site s = search(level, new Chart(biomes, midX, midZ, NEAR + ring * (FAR - NEAR), FAR + ring * (FAR - NEAR)), generator, own + 97L * ring);
            if (s != null) return s;
        }
        return null;
    }

    /** Looks at the likeliest places first and takes the first good one; then the first that will do, then any at all. */
    private static Settlement.Site search(ServerLevel level, Chart chart, ChunkGenerator generator, long own) {
        List<Spot> spots = chart.spots(own);
        for (int pass = 0; pass < 4; pass++) {
            boolean strict = pass % 2 == 0;
            double least = pass < 2 ? 0.8 : 0;
            Settlement.Land land = new Settlement.Land(generator, level.getChunkSource().randomState(), level, chart.biomes, !strict);
            int looked = 0;
            for (Spot spot : spots) {
                if (spot.suits < least) continue;
                if (++looked > 400) break;
                Settlement.Site s = Abbey.fit(land, spot.x, spot.z, own ^ spot.x * 0x9E3779B97F4A7C15L ^ spot.z * 0x5851F42D4C957F2DL);
                if (s == null || strict && !open(land, s.heart()) || pass < 3 && !alone(level, chart.biomes, s.heart(), false)) continue;
                Frostbound.LOGGER.info("A place for the cathedral in pass {} after {} looks: {} of the land round it suits it, {} is glade", pass + 1, looked,
                    String.format(Locale.ROOT, "%.2f", spot.suits), String.format(Locale.ROOT, "%.2f", spot.glade));
                return s;
            }
            Frostbound.LOGGER.info("No place for the cathedral in pass {}, of {} looked at", pass + 1, looked);
        }
        return null;
    }

    /** A place to look at. {@code suits} and {@code glade} are shares of the land round it. */
    private record Spot(int x, int z, double suits, double glade, double worth) {}

    /** The lands of the whole ring round the middle of the world, seen from high above. */
    private static final class Chart {
        private static final int STEP = 64, REACH = 3;                                                                  // of the squares round a place, those within 192 blocks count
        private final NoiseBiomeResolver biomes;
        private final int midX, midZ, near, far, n;
        private final byte[] kinds;                                                                                     // 0 not looked at, 1 wrong, 2 suits, 3 glade

        Chart(NoiseBiomeResolver biomes, int midX, int midZ, int near, int far) {
            this.biomes = biomes;
            this.midX = midX;
            this.midZ = midZ;
            this.near = near;
            this.far = far;
            n = far / STEP + REACH;
            kinds = new byte[(2 * n + 1) * (2 * n + 1)];
        }

        private int kind(int i, int j) {
            int at = (i + n) * (2 * n + 1) + j + n;
            if (kinds[at] == 0) {
                Holder<Biome> b = biomes.getNoiseBiome(QuartPos.fromBlock(midX + i * STEP), QuartPos.fromBlock(72), QuartPos.fromBlock(midZ + j * STEP));
                kinds[at] = (byte) (b.is(FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE) ? 3 : b.is(GROUNDS) ? 2 : 1);
            }
            return kinds[at];
        }

        /** All places in the ring, the best first: a wide glade, then any wide land that suits a church. */
        List<Spot> spots(long own) {
            RandomSource random = RandomSource.create(own);
            List<Spot> spots = new ArrayList<>();
            for (int i = -n + REACH; i <= n - REACH; i++) for (int j = -n + REACH; j <= n - REACH; j++) {
                double away = Math.hypot(i, j) * STEP, luck = random.nextDouble();
                if (away < near || away > far) continue;
                double all = 0, suits = 0, glade = 0;
                if (kind(i, j) > 1) for (int di = -REACH; di <= REACH; di++) for (int dj = -REACH; dj <= REACH; dj++) {
                    double r = Math.hypot(di, dj);
                    if (r > REACH + 0.2) continue;
                    double weight = r < 1.5 ? 2 : 1;
                    int kind = kind(i + di, j + dj);
                    all += weight;
                    if (kind > 1) suits += weight;
                    if (kind > 2) glade += weight;
                }
                if (all > 0) {
                    suits /= all;
                    glade /= all;
                }
                spots.add(new Spot(midX + i * STEP, midZ + j * STEP, suits, glade, suits + 0.6 * glade + 0.1 * luck));
            }
            spots.sort(Comparator.comparingDouble(Spot::worth).reversed());
            return spots;
        }
    }

    /** No mountain leans over it and no gorge opens at its feet, so that it is seen from afar and nothing else is. */
    private static boolean open(Settlement.Land land, BlockPos heart) {
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12;
            int r = k % 2 == 0 ? 74 : 104, x = heart.getX() + (int) (r * Math.cos(a)), z = heart.getZ() + (int) (r * Math.sin(a));
            if (land.roughly(x, heart.getY() + 20, z) || !land.roughly(x, heart.getY() - 24, z)) return false;
        }
        return true;
    }

    /** Nothing of vanilla's stands close enough to grow into the church. Our own villages and castles keep away from the church by themselves; {@code ours} looks for those too. */
    static boolean alone(ServerLevel level, NoiseBiomeResolver biomes, BlockPos heart, boolean ours) {
        int x = SectionPos.blockToSectionCoord(heart.getX()), z = SectionPos.blockToSectionCoord(heart.getZ());
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread) || spread.spacing() < 8) continue;             // mineshafts are everywhere
            if (!ours && set.unwrapKey().filter(k -> k.identifier().getNamespace().equals(Frostbound.MODID)).isPresent()) continue;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                ChunkPos at = spread.getPotentialStructureChunk(level.getSeed(), x + i * 8, z + j * 8);
                if (Math.max(Math.abs(at.x() - x), Math.abs(at.z() - z)) > 8) continue;
                Holder<Biome> there = biomes.getNoiseBiome(QuartPos.fromSection(at.x()), QuartPos.fromBlock(72), QuartPos.fromSection(at.z()));
                for (var entry : set.value().structures())
                    if (entry.structure().value().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && entry.structure().value().biomes().contains(there)) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------- asking for it
    /** The cathedral, if (x, z) belongs to its grounds. */
    static Settlement.Site near(WorldGenLevel level, int x, int z) {
        return near(level, x, z, RADIUS);
    }

    static Settlement.Site near(WorldGenLevel level, int x, int z, int reach) {
        Settlement.Site s = site(level);
        return s != null && Math.max(Math.abs(s.heart().getX() - x), Math.abs(s.heart().getZ() - z)) <= reach ? s : null;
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

    /** Whether the dead zone, or a strip of {@code margin} round it, reaches here. For whatever else would like to grow in this place. */
    public static boolean touches(WorldGenLevel level, int x, int z, double margin) {
        Settlement.Site s = near(level, x, z);
        return s != null && DeadZone.depth(s, x, z) > -margin;
    }

    /** How much of the cold of that night still lies here: 1 in the dead zone, less and less on the long way out of it, 0 far below. It is over when the keeper has fallen. */
    public static double chill(ServerLevel level, BlockPos pos) {
        Settlement.Site s = near(level, pos.getX(), pos.getZ(), REACH);
        if (s == null || pos.getY() < s.heart().getY() - 60 || CathedralData.get(level.getServer()).fallen()) return 0;
        double share = DeadZone.share(s, pos.getX(), pos.getZ());
        return share * share;
    }

    // ------------------------------------------------------------------------- the air over it
    /** The keeper has fallen: the glade has its sky back, here at once and everywhere else as soon as somebody goes there. */
    public static void lift(ServerLevel level) {
        Settlement.Site s = site(level);
        if (s == null) return;
        List<ChunkAccess> changed = new ArrayList<>();
        int x = SectionPos.blockToSectionCoord(s.heart().getX()), z = SectionPos.blockToSectionCoord(s.heart().getZ()), r = REACH / 16 + 1;
        for (int i = x - r; i <= x + r; i++) for (int j = z - r; j <= z + r; j++) {
            ChunkAccess chunk = level.getChunk(i, j, ChunkStatus.FULL, false);
            if (chunk != null && clear(level, chunk)) changed.add(chunk);
        }
        if (!changed.isEmpty()) level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
    }

    private static boolean clear(ServerLevel level, ChunkAccess chunk) {
        Set<Holder<Biome>> there = new HashSet<>();
        chunk.collectBiomesInPalette(there);
        if (there.stream().noneMatch(b -> b.is(FrostboundBiomes.HUSHED_PARISH))) return false;
        Holder<Biome> glade = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE);
        chunk.fillBiomes((bx, by, bz) -> {
            Holder<Biome> now = chunk.getBiome(bx, by, bz);
            return now.is(FrostboundBiomes.HUSHED_PARISH) ? glade : now;
        });
        chunk.markUnsaved();
        return true;
    }

    /** The church itself, for the compass, the eye, the camera and the tests. */
    public static Optional<Sites.Place> place(ServerLevel level) {
        Settlement.Site s = site(level);
        return s == null ? Optional.empty() : Optional.of(new Sites.Place(s.heart(), s.front()));
    }

    private Minster() {}
}

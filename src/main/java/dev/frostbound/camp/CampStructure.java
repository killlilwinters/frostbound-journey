package dev.frostbound.camp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.world.LegionCamps;
import dev.frostbound.tale.world.Minster;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Finds a place for a camp: ground that a band could sleep on, and nobody's town, village or castle. {@code below} is for the caverns of the frozen Nether. */
public final class CampStructure extends Structure {
    static final MapCodec<CampStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Codec.BOOL.fieldOf("below").forGetter(s -> s.below)).apply(i, CampStructure::new));
    /** So far from the middle of the world nobody has to fear them on the first evening. */
    private static final int PEACE = 220;
    private static final String[] NEIGHBOURS = {"festive_village", "frost_raider_outpost"};
    /** How many places round the middle of its chunk a band looks at, how far away the last of them is, and how much the ground may rise and fall within 8 and within 15 blocks of the fire. */
    private static final int TRIES = 24, REACH = 44, NEAR = 6, FAR = 10;

    private final boolean below;

    CampStructure(StructureSettings settings, boolean below) {
        super(settings);
        this.below = below;
    }

    @Override public StructureType<?> type() { return CampModule.CAMP.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        RandomSource random = context.random();
        int x0 = context.chunkPos().getMiddleBlockX(), z0 = context.chunkPos().getMiddleBlockZ();
        if (!below && (Math.hypot(x0, z0) < PEACE || crowded(context, 9, NEIGHBOURS))) return Optional.empty();
        for (int t = 0; t < (below ? 10 : TRIES); t++) {
            int reach = below ? 32 : Math.min(REACH, 12 + t * 4);
            int x = x0 + (t == 0 ? 0 : random.nextInt(2 * reach + 1) - reach), z = z0 + (t == 0 ? 0 : random.nextInt(2 * reach + 1) - reach);
            int y = below ? cavern(context, x, z, random) : land(context, x, z);
            if (y == Integer.MIN_VALUE || !below && !context.isValidBiome(new GenerationStub(new BlockPos(x, y, z), builder -> {}))) continue;
            if (!below && (Minster.distance(context.seed(), x, z) < Minster.KEEP_AWAY || settled(x, z, 28))) return Optional.empty();
            BlockPos heart = new BlockPos(x, y, z);
            LegionCamps.Kind kind = below ? LegionCamps.Kind.BELOW : kind(random);
            long camp = random.nextLong();
            return Optional.of(new GenerationStub(heart, builder -> {
                builder.addPiece(new CampPiece(kind, camp, heart));
                for (LegionCamps.Lot lot : LegionCamps.plan(kind, camp)) builder.addPiece(new CampPiece(kind, camp, heart, lot, height(context, heart, heart.getX() + lot.dx(), heart.getZ() + lot.dz())));
            }));
        }
        return Optional.empty();
    }

    private static LegionCamps.Kind kind(RandomSource random) {
        int d = random.nextInt(16);
        return d < 3 ? LegionCamps.Kind.MARCH : d < 6 ? LegionCamps.Kind.DIG : d < 8 ? LegionCamps.Kind.CARAVAN : d < 11 ? LegionCamps.Kind.HUNTERS : d < 12 ? LegionCamps.Kind.WARLORD : d < 14 ? LegionCamps.Kind.LOOKOUT : LegionCamps.Kind.HOLLOW;
    }

    private int height(GenerationContext c, BlockPos heart, int x, int z) {
        return below ? heart.getY() : c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
    }

    /** For the terrain map: which places of the grid within {@code reach} blocks get a camp, how far it is from anywhere to the nearest, and what keeps the others empty. */
    public static java.util.List<String> survey(ServerLevel level, int reach) {
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var camp = (CampStructure) structures.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE, Frostbound.id("legion_camp")));
        var spread = (RandomSpreadStructurePlacement) level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Frostbound.id("legion_camp"))).placement();
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        java.util.Map<String, Integer> why = new java.util.TreeMap<>(), kinds = new java.util.TreeMap<>(), lands = new java.util.TreeMap<>();
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        java.util.List<String> lines = new java.util.ArrayList<>();
        int cells = reach / 16 / spread.spacing();
        for (int gx = -cells; gx < cells; gx++) for (int gz = -cells; gz < cells; gz++) {
            ChunkPos at = spread.getPotentialStructureChunk(level.getSeed(), gx * spread.spacing(), gz * spread.spacing());
            var c = new GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED), source.randomState(), level.getStructureTemplateManager(), level.getSeed(), at, level, camp.biomes()::contains);
            var stub = camp.findGenerationPoint(c);
            if (stub.isPresent()) {
                BlockPos p = stub.get().position();
                found.add(p);
                var pieces = stub.get().getPiecesBuilder().build().pieces();
                String kind = ((CampPiece) pieces.getFirst()).kind().name();
                kinds.merge(kind, 1, Integer::sum);
                String land = c.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(p.getY()), QuartPos.fromBlock(p.getZ())).unwrapKey().orElseThrow().identifier().getPath();
                lands.merge(land, 1, Integer::sum);
                lines.add("camp " + kind + " " + p.getX() + " " + p.getY() + " " + p.getZ() + " " + land);
                continue;
            }
            int x = at.getMiddleBlockX(), z = at.getMiddleBlockZ(), y = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState());
            String reason = Math.hypot(x, z) < PEACE ? "peace" : crowded(c, 9, NEIGHBOURS) ? "crowded" : !camp.biomes().contains(c.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z))) ? "biome"
                    : Minster.distance(level.getSeed(), x, z) < Minster.KEEP_AWAY ? "cathedral" : settled(x, z, 28) ? "town" : y < generator.getSeaLevel() ? "water" : "steep";
            why.merge(reason, 1, Integer::sum);
        }
        double[] far = new double[400];
        RandomSource r = RandomSource.create(1);
        for (int k = 0; k < far.length; k++) {
            double x = (r.nextDouble() * 1.7 - 0.85) * reach, z = (r.nextDouble() * 1.7 - 0.85) * reach;
            far[k] = found.stream().mapToDouble(p -> Math.hypot(p.getX() - x, p.getZ() - z)).min().orElse(-1);
        }
        java.util.Arrays.sort(far);
        lines.add("camps " + found.size() + " of " + 4 * cells * cells + ", empty because " + why);
        lines.add("kinds " + kinds);
        lines.add("lands " + lands);
        lines.add("nearest from anywhere: a quarter within " + (int) far[100] + ", half within " + (int) far[200] + ", nine of ten within " + (int) far[360]);
        return lines;
    }

    /** Dry ground that does not rise or fall by more than a camp can live with, and no hollow with the fire at the bottom of it. */
    private static int land(GenerationContext c, int x, int z) {
        int mid = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
        int sea = c.chunkGenerator().getSeaLevel();
        if (mid < sea) return Integer.MIN_VALUE;
        int low = mid, high = mid, round = 0;
        for (int ring = 0; ring < 2; ring++) for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + ring * 0.5, r = ring == 0 ? 8 : 15;
            int y = c.chunkGenerator().getFirstOccupiedHeight(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r), Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (low < sea || high - low > (ring == 0 ? NEAR : FAR)) return Integer.MIN_VALUE;
            round += y;
        }
        if (round / 12.0 - mid > 2.5) return Integer.MIN_VALUE;
        return mid;
    }

    /** A floor in a cavern, with room to stand up on it nearly all round. */
    private static int cavern(GenerationContext c, int x, int z, RandomSource random) {
        NoiseColumn column = c.chunkGenerator().getBaseColumn(x, z, c.heightAccessor(), c.randomState());
        int from = 36 + random.nextInt(60);
        for (int n = 0; n < 78; n++) {
            int y = 34 + Math.floorMod(from - 34 + n, 78);
            if (!floor(column, y, 7)) continue;
            int good = 0;
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5, r = k % 2 == 0 ? 6 : 10;
                NoiseColumn there = c.chunkGenerator().getBaseColumn(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r), c.heightAccessor(), c.randomState());
                for (int d = -3; d <= 3; d++) if (floor(there, y + d, 4)) {
                    good++;
                    break;
                }
            }
            if (good >= 8) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean floor(NoiseColumn column, int y, int room) {
        BlockState ground = column.getBlock(y);
        if (ground != NoiseColumn.SOLID && (ground.isAir() || !ground.getFluidState().isEmpty())) return false;
        for (int k = 1; k <= room; k++) if (column.getBlock(y + k) != NoiseColumn.AIR) return false;
        return true;
    }

    /** Whether one of these structures stands within so many chunks, as far as the lie of the land can tell: a place in its grid, in a biome it is built in. */
    public static boolean crowded(GenerationContext c, int chunks, String... names) {
        var sets = c.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        for (String name : names) {
            var set = sets.get(ResourceKey.create(Registries.STRUCTURE_SET, Frostbound.id(name)));
            if (set.isEmpty() || !(set.get().value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                ChunkPos p = spread.getPotentialStructureChunk(c.seed(), c.chunkPos().x() + dx * spread.spacing(), c.chunkPos().z() + dz * spread.spacing());
                if (Math.max(Math.abs(p.x() - c.chunkPos().x()), Math.abs(p.z() - c.chunkPos().z())) < chunks && builtHere(c, set.get().value(), p)) return true;
            }
        }
        return false;
    }

    private static boolean builtHere(GenerationContext c, StructureSet set, ChunkPos p) {
        int x = p.getMiddleBlockX(), z = p.getMiddleBlockZ(), y = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
        var biome = c.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
        return set.structures().stream().anyMatch(entry -> entry.structure().value().biomes().contains(biome));
    }

    /** The towns of the land are not structures. They have to be asked in the world itself. */
    public static boolean settled(int x, int z, int margin) {
        var server = ServerLifecycleHooks.getCurrentServer();
        var level = server == null ? null : server.getLevel(Level.OVERWORLD);
        return level != null && LegionCamps.settled(level, x, z, margin);
    }
}

package dev.frostbound.camp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.world.LegionCamps;
import dev.frostbound.tale.world.Minster;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Finds a place for a camp: ground that a band could sleep on, and nobody's town, village or castle. {@code below} is for the caverns of the frozen Nether. */
final class CampStructure extends Structure {
    static final MapCodec<CampStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Codec.BOOL.fieldOf("below").forGetter(s -> s.below)).apply(i, CampStructure::new));
    /** So far from the middle of the world nobody has to fear them on the first evening. */
    private static final int PEACE = 220;
    private static final String[] NEIGHBOURS = {"festive_village", "frost_raider_outpost"};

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
        if (!below && (Math.hypot(x0, z0) < PEACE || crowded(context))) return Optional.empty();
        for (int t = 0; t < 10; t++) {
            int x = x0 + (t == 0 ? 0 : random.nextInt(65) - 32), z = z0 + (t == 0 ? 0 : random.nextInt(65) - 32);
            int y = below ? cavern(context, x, z, random) : land(context, x, z);
            if (y == Integer.MIN_VALUE) continue;
            if (!below && (Minster.distance(context.seed(), x, z) < Minster.KEEP_AWAY || settled(x, z))) return Optional.empty();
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

    /** Dry ground that does not rise or fall by more than a camp can live with. */
    private static int land(GenerationContext c, int x, int z) {
        int mid = c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
        int sea = c.chunkGenerator().getSeaLevel();
        if (mid < sea) return Integer.MIN_VALUE;
        int low = mid, high = mid;
        for (int ring = 0; ring < 2; ring++) for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + ring * 0.5, r = ring == 0 ? 8 : 15;
            int y = c.chunkGenerator().getFirstOccupiedHeight(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r), Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (low < sea || high - low > (ring == 0 ? 5 : 8)) return Integer.MIN_VALUE;
        }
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

    /** Whether a village or an outpost may stand within reach. The same question the exclusion zone of a structure set asks, for more than one of them. */
    private static boolean crowded(GenerationContext c) {
        var sets = c.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        for (String name : NEIGHBOURS) {
            var set = sets.get(ResourceKey.create(Registries.STRUCTURE_SET, Frostbound.id(name)));
            if (set.isEmpty() || !(set.get().value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                ChunkPos p = spread.getPotentialStructureChunk(c.seed(), c.chunkPos().x() + dx * spread.spacing(), c.chunkPos().z() + dz * spread.spacing());
                if (Math.max(Math.abs(p.x() - c.chunkPos().x()), Math.abs(p.z() - c.chunkPos().z())) < 9) return true;
            }
        }
        return false;
    }

    /** The towns of the land are not structures. They have to be asked in the world itself. */
    private static boolean settled(int x, int z) {
        var server = ServerLifecycleHooks.getCurrentServer();
        var level = server == null ? null : server.getLevel(Level.OVERWORLD);
        return level != null && LegionCamps.settled(level, x, z, 28);
    }
}

package dev.frostbound.gift;

import com.mojang.serialization.MapCodec;
import dev.frostbound.camp.CampStructure;
import dev.frostbound.castle.GiantGift;
import dev.frostbound.tale.world.Minster;
import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Presents that have fallen off something very large. One in the open country, sometimes with a small one or two beside it, and always away from towns and camps. */
public final class GiantGiftStructure extends Structure {
    static final MapCodec<GiantGiftStructure> CODEC = simpleCodec(GiantGiftStructure::new);
    /** How many places near the middle of its chunk are looked at, and how much the ground may rise and fall under a wall. */
    private static final int TRIES = 14, ROUGH = 3;

    GiantGiftStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return GiftModule.GIANT_GIFT.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        RandomSource random = context.random();
        int x0 = context.chunkPos().getMiddleBlockX(), z0 = context.chunkPos().getMiddleBlockZ();
        if (Math.hypot(x0, z0) < 90 || CampStructure.crowded(context, 7, "festive_village", "frost_raider_outpost") || CampStructure.crowded(context, 4, "legion_camp")) return Optional.empty();
        Random dice = new Random(random.nextLong());
        GiantGift.Kind kind = GiantGift.pick(dice, dice.nextInt(100) < 45);
        for (int t = 0; t < TRIES; t++) {
            int reach = t * 2, x = x0 + (t == 0 ? 0 : dice.nextInt(2 * reach + 1) - reach), z = z0 + (t == 0 ? 0 : dice.nextInt(2 * reach + 1) - reach);
            int y = land(context, x, z, kind.half);
            if (y == Integer.MIN_VALUE || !context.isValidBiome(new GenerationStub(new BlockPos(x, y, z), builder -> {}))) continue;
            if (Minster.distance(context.seed(), x, z) < Minster.KEEP_AWAY || CampStructure.settled(x, z, 24)) return Optional.empty();
            BlockPos at = new BlockPos(x, y + 1 - sunk(kind, dice), z);
            long design = dice.nextLong();
            int turn = dice.nextInt(4);
            return Optional.of(new GenerationStub(at, builder -> {
                builder.addPiece(new GiantGiftPiece(kind, design, turn, at));
                Random more = new Random(design ^ 0x51F7L);
                int others = more.nextInt(100) < 58 ? 0 : 1 + more.nextInt(2);
                double from = more.nextDouble() * Math.PI * 2;
                for (int k = 0; k < others; k++) {
                    GiantGift.Kind small = GiantGift.pick(more, true);
                    double a = from + k * (2 + more.nextDouble()), far = (kind.half + small.half) * 1.42 + 4 + more.nextInt(4);
                    int px = x + (int) Math.round(Math.cos(a) * far), pz = z + (int) Math.round(Math.sin(a) * far), py = land(context, px, pz, small.half);
                    if (py != Integer.MIN_VALUE && Math.abs(py - y) < 7) builder.addPiece(new GiantGiftPiece(small, more.nextLong(), more.nextInt(4), new BlockPos(px, py + 1 - sunk(small, more), pz)));
                }
            }));
        }
        return Optional.empty();
    }

    /** For the terrain map: which places of the grid within {@code reach} blocks get one, of which kind, and how far it is from anywhere to the nearest. */
    public static List<String> survey(ServerLevel level, int reach) {
        var gift = (GiantGiftStructure) level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE, Frostbound.id("giant_gift")));
        var spread = (RandomSpreadStructurePlacement) level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Frostbound.id("giant_gift"))).placement();
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        Map<String, Integer> kinds = new TreeMap<>(), lands = new TreeMap<>();
        List<BlockPos> found = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        int cells = reach / 16 / spread.spacing(), pairs = 0;
        for (int gx = -cells; gx < cells; gx++) for (int gz = -cells; gz < cells; gz++) {
            ChunkPos at = spread.getPotentialStructureChunk(level.getSeed(), gx * spread.spacing(), gz * spread.spacing());
            var c = new GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), source.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED), source.randomState(), level.getStructureTemplateManager(), level.getSeed(), at, level, gift.biomes()::contains);
            var stub = gift.findGenerationPoint(c);
            if (stub.isEmpty()) continue;
            BlockPos p = stub.get().position();
            var pieces = stub.get().getPiecesBuilder().build().pieces();
            if (pieces.size() > 1) pairs++;
            found.add(p);
            String kind = ((GiantGiftPiece) pieces.getFirst()).kind.name(), land = c.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(p.getY()), QuartPos.fromBlock(p.getZ())).unwrapKey().orElseThrow().identifier().getPath();
            kinds.merge(kind, 1, Integer::sum);
            lands.merge(land, 1, Integer::sum);
            lines.add("gift " + kind + " " + p.getX() + " " + p.getY() + " " + p.getZ() + " " + land + (pieces.size() > 1 ? " and " + (pieces.size() - 1) + " more" : ""));
        }
        double[] far = new double[400];
        RandomSource r = RandomSource.create(1);
        for (int k = 0; k < far.length; k++) {
            double x = (r.nextDouble() * 1.7 - 0.85) * reach, z = (r.nextDouble() * 1.7 - 0.85) * reach;
            far[k] = found.stream().mapToDouble(p -> Math.hypot(p.getX() - x, p.getZ() - z)).min().orElse(-1);
        }
        java.util.Arrays.sort(far);
        lines.add("gifts " + found.size() + " of " + 4 * cells * cells + ", " + pairs + " with company; kinds " + kinds);
        lines.add("lands " + lands);
        lines.add("nearest from anywhere: a quarter within " + (int) far[100] + ", half within " + (int) far[200] + ", nine of ten within " + (int) far[360]);
        return lines;
    }

    /** Some have been lying there for longer than others. Not those that one walks into. */
    private static int sunk(GiantGift.Kind kind, Random dice) {
        return switch (kind) {
            case NESTED, CUSHION, POWDER, COAL -> dice.nextInt(3) == 0 ? 1 : 0;
            default -> 0;
        };
    }

    /** The middle height of dry ground that is level enough for a box, or no place at all. */
    private static int land(GenerationContext c, int x, int z, int half) {
        int[] all = new int[9];
        int sea = c.chunkGenerator().getSeaLevel();
        for (int k = 0; k < 9; k++) {
            all[k] = c.chunkGenerator().getFirstOccupiedHeight(x + (k % 3 - 1) * (half + 1), z + (k / 3 - 1) * (half + 1), Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
            if (all[k] < sea) return Integer.MIN_VALUE;
        }
        java.util.Arrays.sort(all);
        return all[8] - all[0] > ROUGH ? Integer.MIN_VALUE : all[4];
    }
}

package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The great gallery of the crystal caverns: a vaulted passage that a frozen river has worn into the rock. Its course is a line in a noise, so it
 * winds on from chunk to chunk for as long as the caverns last. The ice lies in long level reaches joined by frozen falls, the banks climb to the
 * walls in steps of snow, calcite and glowing moss, and all along the way mounds of crystal stand on both banks, one after the other into the
 * distance, with bunches of crystals over the ice. Everything follows from the seed and the place, so what stands on the border of two chunks is
 * built half by the one and half by the other. Only natural rock gives way. Placed once in each chunk.
 */
public record FrozenCaveRiverFeature(ResourceKey<NormalNoise> course, float river, float hall, int height, int bottom, int top) implements Feature {
    public static final MapCodec<FrozenCaveRiverFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        ResourceKey.codec(Registries.NOISE).fieldOf("course").forGetter(FrozenCaveRiverFeature::course),
        Codec.floatRange(1, 8).fieldOf("river").forGetter(FrozenCaveRiverFeature::river),
        Codec.floatRange(4, 24).fieldOf("hall").forGetter(FrozenCaveRiverFeature::hall),
        Codec.intRange(4, 32).fieldOf("height").forGetter(FrozenCaveRiverFeature::height),
        Codec.INT.fieldOf("bottom").forGetter(FrozenCaveRiverFeature::bottom),
        Codec.INT.fieldOf("top").forGetter(FrozenCaveRiverFeature::top)
    ).apply(i, FrozenCaveRiverFeature::new));
    private static final int REACH = 3, STEP = 3, BANK_CELL = 7, VAULT_CELL = 9, SPREAD = 7;
    private static final List<Supplier<? extends Block>> CRYSTALS = List.of(ModBlocks.EMERALD_SOLSTICE_CRYSTAL_BLOCK, ModBlocks.RUBY_SOLSTICE_CRYSTAL_BLOCK, ModBlocks.ICE_SOLSTICE_CRYSTAL_BLOCK,
        ModBlocks.GOLD_SOLSTICE_CRYSTAL_BLOCK);
    private static final List<Supplier<? extends Block>> CLUSTERS = List.of(ModBlocks.EMERALD_CRYSTAL_CLUSTER, ModBlocks.RUBY_CRYSTAL_CLUSTER, ModBlocks.ICE_CRYSTAL_CLUSTER, ModBlocks.GOLD_CRYSTAL_CLUSTER);

    @Override
    public MapCodec<FrozenCaveRiverFeature> codec() {
        return CODEC;
    }

    /** What the river has made of one column. {@code off} is how far it is to the middle of the ice, {@code width} half the ice there, {@code wall} where the rock begins. */
    private record Cut(double off, double width, double wall, double rough, int ice, int floor, int ceiling) {
        boolean inside() {
            return off < wall;
        }

        int rise() {
            return floor - ice;
        }
    }

    private Cut cut(Noise line, int x, int z) {
        // how many blocks it is to the middle of the river, from the noise and how steeply it rises here
        double here = line.get(x, 0, z);
        double slope = Math.hypot(line.get(x + STEP, 0, z) - line.get(x - STEP, 0, z), line.get(x, 0, z + STEP) - line.get(x, 0, z - STEP)) / (2 * STEP);
        double off = Math.abs(here) / Math.max(slope, 0.008);
        double rough = line.get(x * 9, 700, z * 9), wall = hall * (1 + 0.2 * line.get(x * 2, -700, z * 2)) + 1.4 * rough;
        double middle = (bottom + top) / 2.0, depth = Math.clamp(middle + 0.9 * (top - bottom) * line.get(x * 0.12 + 7000, 0, z * 0.12), bottom, top);
        int ice = (int) Math.floor(depth / REACH) * REACH;
        double width = river * (1 + 0.3 * line.get(x * 3, 300, z * 3)), out = Math.max(0, off - width) / Math.max(1, wall - width);
        int floor = off < width ? ice : ice + Math.clamp((int) Math.floor(out * 5.0 + rough * 0.8 - 0.5), 0, 5);
        double vault = 5 + height * Math.sqrt(Math.max(0, 1 - off * off / (wall * wall))) + 2.2 * line.get(x * 14, 900, z * 14);
        return new Cut(off, width, wall, rough, ice, floor, (int) Math.floor(depth + vault));
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Noise line = level.getLevel().getChunkSource().randomState().getOrCreateNoise(course);
        int x0 = origin.getX() & ~15, z0 = origin.getZ() & ~15;
        Cut[] cuts = new Cut[256];
        boolean any = false;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            Cut c = cuts[x * 16 + z] = cut(line, x0 + x, z0 + z);
            if (c.off < c.wall + 2) any |= column(level, random, x0 + x, z0 + z, c);
        }
        if (!any) return false;
        long seed = level.getSeed();
        for (int cx = Math.floorDiv(x0 - SPREAD, BANK_CELL); cx <= Math.floorDiv(x0 + 15 + SPREAD, BANK_CELL); cx++) {
            for (int cz = Math.floorDiv(z0 - SPREAD, BANK_CELL); cz <= Math.floorDiv(z0 + 15 + SPREAD, BANK_CELL); cz++) {
                RandomSource own = RandomSource.create(seed ^ cx * 341873128712L ^ cz * 132897987541L);
                int x = cx * BANK_CELL + own.nextInt(BANK_CELL - 1), z = cz * BANK_CELL + own.nextInt(BANK_CELL - 1);
                Cut c = cut(line, x, z);
                double behind = c.off - c.width;                                          // a clear strip of bank stays between the ice and the crystals
                if (behind < 2.6 || c.off > c.wall - 1.2) continue;
                boolean tall = behind < 7;
                int pick = Math.floorMod(cx + 2 * cz + own.nextInt(2), 4);
                mound(level, own, line, cuts, x0, z0, new BlockPos(x, c.floor, z), tall ? 6 + own.nextInt(5) : 4 + own.nextInt(3), tall ? 2.7 + own.nextDouble() * 0.9 : 2.0, false, pick, false);
            }
        }
        for (int cx = Math.floorDiv(x0 - SPREAD, VAULT_CELL); cx <= Math.floorDiv(x0 + 15 + SPREAD, VAULT_CELL); cx++) {
            for (int cz = Math.floorDiv(z0 - SPREAD, VAULT_CELL); cz <= Math.floorDiv(z0 + 15 + SPREAD, VAULT_CELL); cz++) {
                RandomSource own = RandomSource.create(~seed ^ cx * 132897987541L ^ cz * 341873128712L);
                int x = cx * VAULT_CELL + own.nextInt(VAULT_CELL - 2), z = cz * VAULT_CELL + own.nextInt(VAULT_CELL - 2);
                Cut c = cut(line, x, z);
                if (c.off > c.wall * 0.72 || c.ceiling - c.floor < 11) continue;
                boolean great = c.off < c.wall * 0.4 && own.nextInt(3) > 0;               // the great ones hang over the ice and mix all colours
                mound(level, own, line, cuts, x0, z0, new BlockPos(x, c.ceiling + 1, z), great ? 5 + own.nextInt(3) : 3 + own.nextInt(3), great ? 2.6 : 1.8, true, own.nextInt(4), great);
            }
        }
        return true;
    }

    private boolean column(WorldGenLevel level, RandomSource random, int x, int z, Cut c) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, c.ice + 2, z);
        if (!level.getBiome(at).is(FrostboundBiomes.SOLSTICE_CRYSTAL_CAVERNS)) return false;
        boolean inside = c.inside(), any = false;
        for (int y = c.ceiling + 2; y > c.floor; y--) {
            at.setY(y);
            if ((y & 3) == 3 && !level.getBiome(at).is(FrostboundBiomes.SOLSTICE_CRYSTAL_CAVERNS)) {
                y -= 3;
                continue;
            }
            BlockState here = level.getBlockState(at);
            boolean wet = !here.getFluidState().isEmpty();
            if (inside && y <= c.ceiling) {
                if (wet || isRock(here)) any |= FeatureUtil.setForce(level, at, Blocks.AIR.defaultBlockState());
            } else if (wet) {
                FeatureUtil.setForce(level, at, Blocks.DEEPSLATE.defaultBlockState());       // no lake hangs on the wall
            } else if (inside && (here.is(Blocks.GRAVEL) || here.is(Blocks.STONE) || here.is(Blocks.GRANITE) || here.is(Blocks.DIORITE) || here.is(Blocks.ANDESITE))) {
                FeatureUtil.setForce(level, at, Blocks.DEEPSLATE.defaultBlockState());       // a dark vault, for the crystals to shine against
            }
        }
        if (!inside) return any;
        boolean river = c.off < c.width;
        for (int y = c.floor; y > c.floor - 4; y--) {
            at.setY(y);
            BlockState here = level.getBlockState(at);
            if ((here.isAir() || !here.getFluidState().isEmpty() || isRock(here)) && !FeatureUtil.overChest(level, at)) {
                FeatureUtil.setForce(level, at, river ? ice(c.floor - y) : y == c.floor || y == c.floor - 1 && c.rise() > 1 ? bank(random, level, x, z, c) : Blocks.DEEPSLATE.defaultBlockState());
            }
        }
        // small crystals all over the vault
        at.setY(c.ceiling);
        if (random.nextInt(26) == 0 && level.getBlockState(at).isAir() && level.getBlockState(at.above()).canOcclude()) {
            FeatureUtil.set(level, at, CLUSTERS.get(random.nextInt(4)).get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN));
        }
        return true;
    }

    // ------------------------------------------------------------------------- the crystals
    /** A broad mound of crystal, or a bunch of them upside down. Its form comes from its own random source alone; each chunk sets the columns it owns. */
    private void mound(WorldGenLevel level, RandomSource own, Noise line, Cut[] cuts, int x0, int z0, BlockPos root, int h, double broad, boolean hanging, int pick, boolean mixed) {
        int peaks = mixed ? 5 : 3, size = 2 * SPREAD + 1;
        double turn = own.nextDouble() * Math.PI * 2;
        double[] px = new double[peaks], pz = new double[peaks], ph = new double[peaks], pr = new double[peaks];
        for (int i = 0; i < peaks; i++) {
            double share = i == 0 ? 1 : mixed ? 0.95 - 0.12 * i + 0.2 * own.nextDouble() : 0.66 - 0.1 * i + 0.16 * own.nextDouble(), angle = turn + i * 2.4 + own.nextDouble() * 0.6;
            ph[i] = Math.max(2, h * share);
            pr[i] = Math.max(1.2, broad * (i == 0 ? mixed ? 0.7 : 1 : 0.42 + share * 0.38));
            px[i] = i == 0 ? 0 : Math.cos(angle) * broad * 0.9;
            pz[i] = i == 0 ? 0 : Math.sin(angle) * broad * 0.9;
        }
        int[][] tall = new int[size + 2][size + 2], hue = new int[size + 2][size + 2];
        for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
            double most = 0;
            for (int i = 0; i < peaks; i++) {
                double dx = Math.abs(x - 1 - SPREAD - px[i]), dz = Math.abs(z - 1 - SPREAD - pz[i]), up = ph[i] * (1 - (0.55 * Math.max(dx, dz) + 0.45 * (dx + dz)) / (pr[i] + 0.7));
                if (up > most) {
                    most = up;
                    hue[x][z] = mixed ? (pick + i) % 4 : pick;
                }
            }
            double jag = own.nextDouble() * 1.6 - 0.8;
            tall[x][z] = x == SPREAD + 1 && z == SPREAD + 1 ? h : most < 0.7 ? 0 : (int) Math.max(1, Math.round(most + jag));
        }
        for (boolean changed = true; changed; ) {                                         // no column stands more than two blocks clear of its neighbours
            changed = false;
            for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
                int beside = Math.max(Math.max(tall[x - 1][z], tall[x + 1][z]), Math.max(tall[x][z - 1], tall[x][z + 1]));
                if (tall[x][z] > beside + 2) {
                    tall[x][z] = beside + 2;
                    changed = true;
                }
            }
        }
        int out = hanging ? -1 : 1;
        for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
            int wx = root.getX() + x - 1 - SPREAD, wz = root.getZ() + z - 1 - SPREAD;
            int sprout = own.nextInt(20), side = own.nextInt(4);
            if (tall[x][z] == 0 || wx < x0 || wx > x0 + 15 || wz < z0 || wz > z0 + 15) continue;
            Cut c = cuts[(wx - x0) * 16 + wz - z0];
            if (!c.inside() || !hanging && c.off < c.width + 0.8) continue;               // never on the ice
            int base = hanging ? c.ceiling + 1 : c.floor, end = root.getY() + out * tall[x][z];
            if (hanging ? base - end > 9 || end >= base : end <= base) continue;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(wx, base, wz);
            if (!level.getBlockState(p).canOcclude()) continue;
            BlockState crystal = CRYSTALS.get(hue[x][z]).get().defaultBlockState();
            for (int y = base; y != end; y += out) {
                p.setY(y);
                if (FeatureUtil.overChest(level, p)) {
                    end = y;
                    break;
                }
                BlockState now = level.getBlockState(p);
                if (y == base || now.isAir() || now.getBlock() instanceof AmethystClusterBlock) FeatureUtil.setForce(level, p, crystal);            // a neighbor's shard gives way
            }
            BlockState cluster = CLUSTERS.get(hue[x][z]).get().defaultBlockState();
            p.setY(end);
            boolean crown = x == SPREAD + 1 && z == SPREAD + 1;
            if ((crown || sprout < 9) && level.getBlockState(p).isAir()) FeatureUtil.set(level, p, cluster.setValue(AmethystClusterBlock.FACING, hanging ? Direction.DOWN : Direction.UP));
            if (sprout > 14 && tall[x][z] > 2) {
                Direction d = Direction.from2DDataValue(side);
                BlockPos beside = new BlockPos(wx, end - 2 * out, wz).relative(d);
                if (level.getBlockState(beside).isAir() && level.getBlockState(beside.relative(d.getOpposite())).is(crystal.getBlock())) FeatureUtil.set(level, beside, cluster.setValue(AmethystClusterBlock.FACING, d));
            }
        }
    }

    // ------------------------------------------------------------------------- the ground
    private static BlockState ice(int down) {
        return down == 0 ? ModBlocks.MIRROR_ICE.get().defaultBlockState() : down == 1 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
    }

    /** Snow and pale calcite by the ice, beds of glowing moss behind them, bare rock towards the wall. */
    private BlockState bank(RandomSource random, WorldGenLevel level, int x, int z, Cut c) {
        double patch = level.getLevel().getChunkSource().randomState().getOrCreateNoise(course).get(x * 6, 1500, z * 6);
        if (c.off - c.width > 1.6 && patch > 0.12) return ModBlocks.AURORA_MOSS_BLOCK.get().defaultBlockState();
        if (c.rise() > 3 && random.nextInt(5) < c.rise()) return (c.rough > 0 ? Blocks.TUFF : Blocks.DEEPSLATE).defaultBlockState();
        return (c.rough + 0.3 * random.nextFloat() > 0.2 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState();
    }

    private static boolean isRock(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.ORES) || s.is(Blocks.GRAVEL) || s.is(Blocks.CALCITE)
            || s.is(BlockTags.ICE) || s.is(Blocks.CLAY) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.GLOW_LICHEN);
    }
}

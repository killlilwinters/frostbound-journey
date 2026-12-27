package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Mounds of glowing crystal, on the ground or upside down under a cave ceiling: a broad foot, uneven steps with a cluster on every other ledge, one block at
 * the top and lower shoulders beside it. Keep them broad: no block column may stand free above its neighbours, or it reads as a stalk instead of a crystal.
 * {@code crystals} and {@code clusters} belong together in order; one colour is chosen per mound.
 */
public record CrystalSpireFeature(List<Block> crystals, List<Block> clusters, IntProvider height, float baseRadius,
                                  boolean hanging, int peaks) implements Feature {
    public static final MapCodec<CrystalSpireFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("crystals").forGetter(CrystalSpireFeature::crystals),
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("clusters").forGetter(CrystalSpireFeature::clusters),
        net.minecraft.util.valueproviders.IntProviders.codec(2, 32).fieldOf("height").forGetter(CrystalSpireFeature::height),
        Codec.floatRange(1.0f, 7.0f).fieldOf("base_radius").forGetter(CrystalSpireFeature::baseRadius),
        Codec.BOOL.optionalFieldOf("hanging", false).forGetter(CrystalSpireFeature::hanging),
        Codec.intRange(1, 6).optionalFieldOf("peaks", 3).forGetter(CrystalSpireFeature::peaks)
    ).apply(i, CrystalSpireFeature::new));

    @Override
    public MapCodec<CrystalSpireFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos anchor = findAnchor(level, origin);
        if (anchor == null) return false;
        int pick = random.nextInt(crystals.size()), h = height.sample(random);
        double broad = Math.min(baseRadius, h * 0.5 + 0.5), turn = random.nextDouble() * Math.PI * 2;
        int reach = (int) Math.ceil(broad * 1.9) + 1, size = 2 * reach + 1;
        double[] px = new double[peaks], pz = new double[peaks], ph = new double[peaks], pr = new double[peaks];
        for (int i = 0; i < peaks; i++) {
            double share = i == 0 ? 1 : 0.62 - 0.1 * i + 0.16 * random.nextDouble(), angle = turn + i * 2.4 + random.nextDouble() * 0.6;
            ph[i] = Math.max(2, h * share);
            pr[i] = Math.max(1.2, broad * (i == 0 ? 1 : 0.45 + share * 0.4));
            px[i] = i == 0 ? 0 : Math.cos(angle) * broad * 0.85;
            pz[i] = i == 0 ? 0 : Math.sin(angle) * broad * 0.85;
        }
        int[][] tall = new int[size + 2][size + 2];
        for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
            double most = 0;
            for (int i = 0; i < peaks; i++) {
                double dx = Math.abs(x - 1 - reach - px[i]), dz = Math.abs(z - 1 - reach - pz[i]);
                most = Math.max(most, ph[i] * (1 - (0.55 * Math.max(dx, dz) + 0.45 * (dx + dz)) / (pr[i] + 0.7)));
            }
            boolean top = x == reach + 1 && z == reach + 1;
            tall[x][z] = top ? h : most < 0.7 ? 0 : (int) Math.max(1, Math.round(most + random.nextDouble() * 1.6 - 0.8));
        }
        // No column stands more than two blocks clear of its highest neighbour. Lowering one can bare the next, so this repeats until nothing changes.
        for (boolean changed = true; changed; ) {
            changed = false;
            for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
                int beside = Math.max(Math.max(tall[x - 1][z], tall[x + 1][z]), Math.max(tall[x][z - 1], tall[x][z + 1]));
                if (tall[x][z] > beside + 2) { tall[x][z] = beside + 2; changed = true; }
            }
        }
        BlockState block = crystals.get(pick).defaultBlockState();
        Direction out = hanging ? Direction.DOWN : Direction.UP;
        List<BlockPos> ledges = new ArrayList<>(), sides = new ArrayList<>();
        for (int x = 1; x <= size; x++) for (int z = 1; z <= size; z++) {
            if (tall[x][z] == 0) continue;
            BlockPos foot = anchor.offset(x - 1 - reach, 0, z - 1 - reach);
            // On a slope the outer columns follow the rock down, or the ceiling up, so that none of them hangs in the air.
            int root = 0;
            while (root < 4 && level.ensureCanWrite(foot.relative(out, -root)) && !FeatureUtil.isGround(level.getBlockState(foot.relative(out, -root)))) root++;
            if (root == 4) continue;
            BlockPos last = null;
            for (int k = -root; k < tall[x][z]; k++) {
                BlockPos p = foot.relative(out, k);
                if (FeatureUtil.overChest(level, p)) break;
                if (k <= 0 ? FeatureUtil.setForce(level, p, block) : FeatureUtil.setIfOpen(level, p, block)) { last = p; if (k > 0) sides.add(p); }
            }
            if (last != null) ledges.add(last);
        }
        BlockPos crown = anchor.relative(out, tall[reach + 1][reach + 1] - 1);
        for (BlockPos p : ledges) if (p.equals(crown) || random.nextInt(5) < 2) shard(level, p, out);
        for (BlockPos p : sides) if (random.nextInt(16) == 0) shard(level, p, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        return true;
    }

    /** The solid block the mound grows from: floor below the origin, or the ceiling above it when hanging. */
    private BlockPos findAnchor(WorldGenLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos m = origin.mutable();
        int dir = hanging ? 1 : -1;
        for (int i = 0; i < 24; i++) {
            BlockState s = level.getBlockState(m);
            if (s.is(ModBlocks.MIRROR_ICE.get())) return null;     // the river stays open
            if (FeatureUtil.isGround(s)) {
                return level.getBlockState(m.relative(hanging ? Direction.DOWN : Direction.UP)).isAir() ? m.immutable() : null;
            }
            m.move(0, dir, 0);
        }
        return null;
    }

    /** A cluster of the crystal's own colour on one of its faces, if there is room. */
    private void shard(WorldGenLevel level, BlockPos on, Direction face) {
        BlockPos at = on.relative(face);
        if (!level.ensureCanWrite(at) || !level.getBlockState(at).isAir()) return;
        int pick = crystals.indexOf(level.getBlockState(on).getBlock());
        if (pick < 0) return;
        BlockState c = clusters.get(Math.min(pick, clusters.size() - 1)).defaultBlockState();
        FeatureUtil.set(level, at, c.hasProperty(AmethystClusterBlock.FACING) ? c.setValue(AmethystClusterBlock.FACING, face) : c);
    }
}

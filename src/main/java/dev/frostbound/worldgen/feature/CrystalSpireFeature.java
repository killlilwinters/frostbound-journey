package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModBlocks;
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
 * Faceted, tapering crystal spires that lean out of the ground (or hang from cave ceilings as chandelier
 * stalactites), each ringed by smaller satellite shards and tipped with a glowing cluster.
 * Each entry of {@code palette} pairs a crystal block with its matching cluster; one pair is chosen per spire.
 */
public record CrystalSpireFeature(List<Block> crystals, List<Block> clusters, IntProvider height, float baseRadius,
                                  boolean hanging, int satellites, float tilt) implements Feature {
    public static final MapCodec<CrystalSpireFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("crystals").forGetter(CrystalSpireFeature::crystals),
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("clusters").forGetter(CrystalSpireFeature::clusters),
        net.minecraft.util.valueproviders.IntProviders.codec(2, 32).fieldOf("height").forGetter(CrystalSpireFeature::height),
        Codec.floatRange(0.5f, 5.0f).fieldOf("base_radius").forGetter(CrystalSpireFeature::baseRadius),
        Codec.BOOL.optionalFieldOf("hanging", false).forGetter(CrystalSpireFeature::hanging),
        Codec.intRange(0, 8).optionalFieldOf("satellites", 3).forGetter(CrystalSpireFeature::satellites),
        Codec.floatRange(0.0f, 1.0f).optionalFieldOf("tilt", 0.3f).forGetter(CrystalSpireFeature::tilt)
    ).apply(i, CrystalSpireFeature::new));

    @Override
    public MapCodec<CrystalSpireFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos anchor = findAnchor(level, origin);
        if (anchor == null) return false;
        int pick = random.nextInt(crystals.size());
        Block crystal = crystals.get(pick);
        Block cluster = clusters.get(Math.min(pick, clusters.size() - 1));
        int h = height.sample(random);
        double tx = (random.nextDouble() - 0.5) * 2 * tilt, tz = (random.nextDouble() - 0.5) * 2 * tilt;
        spire(level, random, anchor, h, baseRadius, tx, tz, crystal, cluster);
        for (int s = 0; s < satellites; s++) {
            double ang = random.nextDouble() * Math.PI * 2;
            int dist = 2 + random.nextInt(3);
            BlockPos at = findAnchor(level, origin.offset((int) Math.round(Math.cos(ang) * dist), 0, (int) Math.round(Math.sin(ang) * dist)));
            if (at == null) continue;
            int sh = Math.max(2, h / 2 - random.nextInt(Math.max(1, h / 4)));
            spire(level, random, at, sh, Math.max(0.6f, baseRadius * 0.5f), tx * 1.6 + Math.cos(ang) * 0.25,
                tz * 1.6 + Math.sin(ang) * 0.25, crystal, cluster);
        }
        return true;
    }

    /** The solid block the spire grows from: floor below the origin, or the ceiling above it when hanging. */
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

    private void spire(WorldGenLevel level, RandomSource random, BlockPos anchor, int h, double radius, double tx, double tz,
                       Block crystal, Block cluster) {
        int dir = hanging ? -1 : 1;
        BlockState block = crystal.defaultBlockState();
        double cx = anchor.getX() + 0.5, cz = anchor.getZ() + 0.5;
        BlockPos tip = anchor;
        for (int k = -1; k <= h; k++) {
            double f = Math.max(0, k) / (double) h;
            double r = Math.max(0.45, radius * Math.pow(1.0 - f, 0.85));
            double x = cx + tx * k, z = cz + tz * k;
            int y = anchor.getY() + dir * k;
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    int bx = (int) Math.floor(x) + dx, bz = (int) Math.floor(z) + dz;
                    double d = Math.hypot(bx + 0.5 - x, bz + 0.5 - z);
                    if (d > r) continue;
                    BlockPos p = new BlockPos(bx, y, bz);
                    if (k <= 0) FeatureUtil.setForce(level, p, block);
                    else FeatureUtil.setIfOpen(level, p, block);
                }
            }
            tip = new BlockPos((int) Math.floor(x), y, (int) Math.floor(z));
        }
        BlockPos clusterPos = tip.offset(0, dir, 0);
        BlockState c = cluster.defaultBlockState();
        if (c.hasProperty(AmethystClusterBlock.FACING)) c = c.setValue(AmethystClusterBlock.FACING, hanging ? Direction.DOWN : Direction.UP);
        FeatureUtil.setIfOpen(level, clusterPos, c);
    }
}

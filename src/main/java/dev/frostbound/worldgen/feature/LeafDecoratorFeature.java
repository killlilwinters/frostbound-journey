package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** Strings fairy lights / ornaments through existing trees by swapping a fraction of their leaves. */
public record LeafDecoratorFeature(HolderSet<Block> targets, Holder<BlockStateProvider> replacement, float chance, int radius, int height)
    implements Feature {
    public static final MapCodec<LeafDecoratorFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("targets").forGetter(LeafDecoratorFeature::targets),
        BlockStateProvider.CODEC.fieldOf("replacement").forGetter(LeafDecoratorFeature::replacement),
        Codec.floatRange(0.0f, 1.0f).fieldOf("chance").forGetter(LeafDecoratorFeature::chance),
        Codec.intRange(1, 15).fieldOf("radius").forGetter(LeafDecoratorFeature::radius),
        Codec.intRange(1, 48).fieldOf("height").forGetter(LeafDecoratorFeature::height)
    ).apply(i, LeafDecoratorFeature::new));

    @Override
    public MapCodec<LeafDecoratorFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        boolean any = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -4; dy <= height; dy++) {
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState s = level.getBlockState(m);
                    if (!s.is(targets) || random.nextFloat() >= chance) continue;
                    // Only decorate leaves with an open face, so the lights are actually visible.
                    boolean exposed = level.getBlockState(m.below()).isAir() || level.getBlockState(m.north()).isAir()
                        || level.getBlockState(m.south()).isAir() || level.getBlockState(m.east()).isAir() || level.getBlockState(m.west()).isAir();
                    if (exposed) any |= FeatureUtil.set(level, m.immutable(), FeatureUtil.pick(replacement, level, random, m));
                }
            }
        }
        return any;
    }
}

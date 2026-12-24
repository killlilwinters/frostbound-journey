package dev.frostbound.realm;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/** The realm of clouds, and the reefs in it. */
final class RealmBiomes extends BiomeSource {
    private final Holder<Biome> realm;
    private final Optional<Holder<Biome>> reefs;

    RealmBiomes(Holder<Biome> realm, Optional<Holder<Biome>> reefs) {
        this.realm = realm;
        this.reefs = reefs;
    }

    // Never written on its own: the generator keeps both biomes and builds this from them.
    @Override protected MapCodec<? extends BiomeSource> codec() { return MapCodec.unit(this); }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return Stream.concat(Stream.of(realm), reefs.stream()); }

    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler climate) {
        return (x, y, z) -> reefs.isPresent() && Reefs.here(x * 4 + 2, z * 4 + 2) ? reefs.get() : realm;
    }
}

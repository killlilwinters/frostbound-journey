package dev.frostbound.worldgen;

import static dev.frostbound.worldgen.FrostboundBiomes.*;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * Where the heavens spill over. The noise frostbound:spill cuts these lands out of both halves of the world; there tools/worldgen/gen_terrain.py makes the temperature eight higher than any real one.
 * Three bands of temperature and two of humidity make six lands, and the wettest part of the middle band is a seventh. Their rivers, their shores and their mountains are their own, only the sea stays the sea. The bands here and in gen_terrain.py have to agree.
 */
final class SweetLands {
    static final float SHIFT = 8;
    private static final float[] HEAT = {-1, -0.13F, 0.21F, 1};
    private static final float DAMP = 0.22F;

    private record Land(int heat, Climate.Parameter wet, ResourceKey<Biome> biome) {}

    private static final List<Land> LANDS = List.of(
        new Land(0, TaleLands.DRY, TOY_TRAIN_ALPINE_PASS), new Land(0, TaleLands.WET, GLASS_PIPE_CARAMEL_GORGE),
        new Land(1, TaleLands.DRY, MARSHMALLOW_SNOWDRIFTS), new Land(1, Climate.Parameter.span(0, DAMP), CHOCOLATE_RIVER_VALLEY), new Land(1, Climate.Parameter.span(DAMP, 1), COTTON_CANDY_ORCHARD),
        new Land(2, TaleLands.DRY, PRALINE_CARAMEL_BADLANDS), new Land(2, TaleLands.WET, PEPPERMINT_GEYSER_SPRINGS));

    private SweetLands() {}

    static void addTo(TaleLands lies, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        for (Land one : LANDS) {
            ResourceKey<Biome> land = one.biome();
            Climate.Parameter warm = heat(one.heat()), damp = one.wet();
            lies.each((lie, kind) -> {
                ResourceKey<Biome> here = switch (kind) {
                    case LAND, PEAK, BEACH, RIVER -> land;
                    case OCEAN -> Biomes.FROZEN_OCEAN;
                    case DEEP_OCEAN -> Biomes.DEEP_FROZEN_OCEAN;
                    case DEEP_DARK -> Biomes.DEEP_DARK;
                };
                TaleLands.settle(mapper, warm, damp, lie, here);
            });
            mapper.accept(TaleLands.cave(warm, damp, TaleLands.INLAND, TaleLands.UNDER, SOLSTICE_CRYSTAL_CAVERNS));
        }
        mapper.accept(TaleLands.cave(Climate.Parameter.span(SHIFT - 1, SHIFT + 1), TaleLands.DAMP, TaleLands.ANY, TaleLands.UNDER, SOLSTICE_CRYSTAL_CAVERNS));
    }

    private static Climate.Parameter heat(int band) {
        return Climate.Parameter.span(SHIFT + HEAT[band], SHIFT + HEAT[band + 1]);
    }
}

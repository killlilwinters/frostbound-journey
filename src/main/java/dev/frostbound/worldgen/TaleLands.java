package dev.frostbound.worldgen;

import static dev.frostbound.worldgen.FrostboundBiomes.*;

import com.mojang.datafixers.util.Pair;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * The climate of the fairy-tale half of the world. Where the noise frostbound:realm is above zero, tools/worldgen/gen_terrain.py makes the
 * temperature four higher than any real one, so these lands share no climate with the others and can still use every value of it.
 * Ten lowland biomes lie in five bands of temperature and two of humidity, cut so that each gets a tenth; the mountains are the eleventh,
 * and below the fjord, nowhere else, lie the coral caverns. The bands here and in gen_terrain.py have to agree.
 */
final class TaleLands {
    static final float SHIFT = 4;
    private static final float[] HEAT = {-1, -0.29F, -0.06F, 0.15F, 0.38F, 1};
    static final Climate.Parameter DRY = Climate.Parameter.span(-1, 0), WET = Climate.Parameter.span(0, 1), ANY = Climate.Parameter.span(-1, 1), UNDER = Climate.Parameter.span(0.2F, 0.9F),
        DAMP = Climate.Parameter.span(0.25F, 1), INLAND = Climate.Parameter.span(0.55F, 1);
    private static final Climate.Parameter BELOW = Climate.Parameter.span(0.05F, 1);
    /** A small handicap, so that a cavern wins wherever it is really meant to be. */
    private static final long YIELD = Climate.quantizeCoord(0.002F);
    private static final List<List<ResourceKey<Biome>>> LANDS = List.of(
        List.of(FROZEN_LANTERN_FJORD, SUNKEN_FROST_ARCHIVES),
        List.of(BELLFLOWER_ICE_MEADOW, SLEIGH_BELL_WOODS),
        List.of(STAINED_GLASS_CATHEDRAL_GLADE, MUSIC_BOX_GLADE),
        List.of(PATCHWORK_DOWNS, APOTHECARY_GREENHOUSE_BOG),
        List.of(SNOWGLOBE_TERRACES, CANDLELIT_WAXWOOD));

    /** Everything about a place but its temperature and humidity. */
    record Lie(Climate.Parameter continent, Climate.Parameter erosion, Climate.Parameter depth, Climate.Parameter weirdness) {}

    /** What the rest of the world makes of a lie of the land, from least to most: a mountain anywhere on it makes it a mountain here. */
    enum Kind { LAND, PEAK, BEACH, RIVER, OCEAN, DEEP_OCEAN, DEEP_DARK }

    private final Map<Lie, Kind> lies = new LinkedHashMap<>();

    /** Reads the shape of the land off one entry of the other half. */
    void learn(Climate.ParameterPoint at, ResourceKey<Biome> biome) {
        if (biome == SOLSTICE_CRYSTAL_CAVERNS) return;
        boolean steep = at.erosion().max() <= Climate.quantizeCoord(-0.375F);
        Kind kind = biome == Biomes.FROZEN_OCEAN ? Kind.OCEAN : biome == Biomes.DEEP_FROZEN_OCEAN ? Kind.DEEP_OCEAN : biome == Biomes.DEEP_DARK ? Kind.DEEP_DARK
            : biome == Biomes.FROZEN_RIVER ? Kind.RIVER : biome == Biomes.SNOWY_BEACH ? Kind.BEACH
            : biome == SHATTERED_ORNAMENT_PEAKS || biome == AURORA_GLACIER && steep ? Kind.PEAK : Kind.LAND;
        this.lies.merge(new Lie(at.continentalness(), at.erosion(), at.depth(), at.weirdness()), kind, (a, b) -> a.ordinal() > b.ordinal() ? a : b);
    }

    void each(BiConsumer<Lie, Kind> what) {
        this.lies.forEach(what);
    }

    /** One land in one lie of the land. The ground below belongs to the land above it. Otherwise the nearest cavern would claim it, however far outside its own borders. */
    static void settle(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper, Climate.Parameter heat, Climate.Parameter wet, Lie lie, ResourceKey<Biome> here) {
        mapper.accept(Pair.of(new Climate.ParameterPoint(heat, wet, lie.continent, lie.erosion, lie.depth, lie.weirdness, 0), here));
        if (lie.depth.max() == 0) mapper.accept(Pair.of(new Climate.ParameterPoint(heat, wet, lie.continent, lie.erosion, BELOW, lie.weirdness, YIELD), here));
    }

    void addTo(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        this.lies.forEach((lie, kind) -> {
            for (int heat = 0; heat < LANDS.size(); heat++) {
                for (int wet = 0; wet < 2; wet++) {
                    ResourceKey<Biome> land = LANDS.get(heat).get(wet);
                    // The arms of the fjord reach through rivers and beaches into the sea.
                    ResourceKey<Biome> here = switch (kind) {
                        case LAND -> land;
                        case PEAK -> ASTRAL_OBSERVATORY_PEAKS;
                        case BEACH -> land == FROZEN_LANTERN_FJORD ? land : Biomes.SNOWY_BEACH;
                        case RIVER -> land == FROZEN_LANTERN_FJORD ? land : Biomes.FROZEN_RIVER;
                        case OCEAN -> Biomes.FROZEN_OCEAN;
                        case DEEP_OCEAN -> Biomes.DEEP_FROZEN_OCEAN;
                        case DEEP_DARK -> Biomes.DEEP_DARK;
                    };
                    settle(mapper, heat(heat), wet == 0 ? DRY : WET, lie, here);
                }
            }
        });
        // only where the land above is fjord: neither under the open sea nor under the mountains (Reef.Shape closes its halls along the same borders)
        mapper.accept(Pair.of(new Climate.ParameterPoint(heat(0), DRY, Climate.Parameter.span(-0.19F, 1), Climate.Parameter.span(-0.375F, 1), Climate.Parameter.span(0.22F, 0.98F), ANY, 0), FROST_CORAL_CAVERNS));
        mapper.accept(cave(Climate.Parameter.span(SHIFT - 1, SHIFT + 1), DAMP, ANY, UNDER, SOLSTICE_CRYSTAL_CAVERNS));
        for (int heat = 0; heat < LANDS.size(); heat++) {
            mapper.accept(cave(heat(heat), WET, INLAND, UNDER, SOLSTICE_CRYSTAL_CAVERNS));
            if (heat > 0) mapper.accept(cave(heat(heat), DRY, INLAND, UNDER, SOLSTICE_CRYSTAL_CAVERNS));
        }
    }

    private static Climate.Parameter heat(int band) {
        return Climate.Parameter.span(SHIFT + HEAT[band], SHIFT + HEAT[band + 1]);
    }

    static Pair<Climate.ParameterPoint, ResourceKey<Biome>> cave(Climate.Parameter heat, Climate.Parameter wet, Climate.Parameter continent,
                                                                         Climate.Parameter depth, ResourceKey<Biome> biome) {
        return Pair.of(new Climate.ParameterPoint(heat, wet, continent, ANY, depth, ANY, 0), biome);
    }
}

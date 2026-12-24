package dev.frostbound.worldgen;

import static dev.frostbound.worldgen.FrostboundBiomes.*;

import com.mojang.datafixers.util.Pair;
import dev.frostbound.Frostbound;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;

/**
 * The 100% winter Overworld: every vanilla land biome is remapped onto one of ten surface biomes, oceans freeze over,
 * and the lush/dripstone caves become Solstice Crystal Caverns. The vanilla region is removed at setup. Half of the world belongs to {@link TaleLands}, and {@link SweetLands} are cut out of both halves.
 * The canyon biomes bring terrain of their own (tools/worldgen/gen_terrain.py); {@link #refine} gives them the same climate boxes.
 */
public final class FrostboundRegion extends Region {
    /** Vanilla biome -> Frostbound biome, chosen so each winter biome lands on terrain that suits it. */
    public static final Map<ResourceKey<Biome>, ResourceKey<Biome>> REMAP = Map.ofEntries(
        // Frozen plains and tundra
        Map.entry(Biomes.PLAINS, GIFT_TUNDRA),
        Map.entry(Biomes.SNOWY_PLAINS, GIFT_TUNDRA),
        Map.entry(Biomes.SUNFLOWER_PLAINS, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.MEADOW, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.CHERRY_GROVE, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.FLOWER_FOREST, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.ICE_SPIKES, AURORA_GLACIER),
        // Forests
        Map.entry(Biomes.TAIGA, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.SNOWY_TAIGA, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.WINDSWEPT_FOREST, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.GROVE, SHATTERED_ORNAMENT_PEAKS),
        Map.entry(Biomes.OLD_GROWTH_SPRUCE_TAIGA, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.OLD_GROWTH_PINE_TAIGA, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.DARK_FOREST, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.PALE_GARDEN, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.JUNGLE, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.BAMBOO_JUNGLE, STARLIGHT_TINSEL_CANOPY),
        Map.entry(Biomes.SPARSE_JUNGLE, FROZEN_TOYBOX_VALLEY),
        Map.entry(Biomes.FOREST, FROZEN_TOYBOX_VALLEY),
        Map.entry(Biomes.DAPPLED_FOREST, FROZEN_TOYBOX_VALLEY),
        Map.entry(Biomes.SWAMP, FROZEN_TOYBOX_VALLEY),
        Map.entry(Biomes.MANGROVE_SWAMP, FROZEN_TOYBOX_VALLEY),
        Map.entry(Biomes.MUSHROOM_FIELDS, GIFT_TUNDRA),
        Map.entry(Biomes.BIRCH_FOREST, CLOCKWORK_FROSTWOOD_GORGE),
        Map.entry(Biomes.OLD_GROWTH_BIRCH_FOREST, CLOCKWORK_FROSTWOOD_GORGE),
        // Rugged hills and gorges
        Map.entry(Biomes.WINDSWEPT_HILLS, CLOCKWORK_FROSTWOOD_GORGE),
        Map.entry(Biomes.WINDSWEPT_GRAVELLY_HILLS, CLOCKWORK_FROSTWOOD_GORGE),
        // Warm zones become the cosy candy canyons
        Map.entry(Biomes.BADLANDS, CANDY_CANE_CANYON),
        Map.entry(Biomes.WOODED_BADLANDS, CANDY_CANE_CANYON),
        Map.entry(Biomes.ERODED_BADLANDS, CANDY_CANE_CANYON),
        Map.entry(Biomes.DESERT, GINGERBREAD_CANYON),
        Map.entry(Biomes.SAVANNA, GINGERBREAD_CANYON),
        Map.entry(Biomes.SAVANNA_PLATEAU, GINGERBREAD_CANYON),
        Map.entry(Biomes.WINDSWEPT_SAVANNA, GINGERBREAD_CANYON),
        // Peaks
        Map.entry(Biomes.JAGGED_PEAKS, SHATTERED_ORNAMENT_PEAKS),
        Map.entry(Biomes.STONY_PEAKS, SHATTERED_ORNAMENT_PEAKS),
        Map.entry(Biomes.SNOWY_SLOPES, SHATTERED_ORNAMENT_PEAKS),
        Map.entry(Biomes.FROZEN_PEAKS, AURORA_GLACIER),
        // Water freezes
        Map.entry(Biomes.OCEAN, Biomes.FROZEN_OCEAN),
        Map.entry(Biomes.COLD_OCEAN, Biomes.FROZEN_OCEAN),
        Map.entry(Biomes.LUKEWARM_OCEAN, Biomes.FROZEN_OCEAN),
        Map.entry(Biomes.WARM_OCEAN, Biomes.FROZEN_OCEAN),
        Map.entry(Biomes.DEEP_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
        Map.entry(Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
        Map.entry(Biomes.DEEP_LUKEWARM_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
        Map.entry(Biomes.RIVER, Biomes.FROZEN_RIVER),
        Map.entry(Biomes.BEACH, Biomes.SNOWY_BEACH),
        Map.entry(Biomes.STONY_SHORE, Biomes.SNOWY_BEACH),
        // Caves
        Map.entry(Biomes.LUSH_CAVES, SOLSTICE_CRYSTAL_CAVERNS),
        Map.entry(Biomes.DRIPSTONE_CAVES, SOLSTICE_CRYSTAL_CAVERNS)
    );

    public FrostboundRegion(int weight) {
        super(Frostbound.id("winter"), RegionType.OVERWORLD, weight);
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        TaleLands tales = new TaleLands();
        addModifiedVanillaOverworldBiomes(pair -> {
            tales.learn(pair.getFirst(), pair.getSecond());
            refine(pair.getFirst(), pair.getSecond(), mapper);
        }, builder -> REMAP.forEach(builder::replaceBiome));
        tales.addTo(mapper);
        SweetLands.addTo(tales, mapper);
        // Vanilla keeps its cave biomes to the most humid and the most inland land. The crystals glow under a good quarter of the world.
        Climate.Parameter any = Climate.Parameter.span(-1, 1), under = Climate.Parameter.span(0.2F, 0.9F);
        mapper.accept(Pair.of(Climate.parameters(any, Climate.Parameter.span(0.25F, 1), any, any, under, any, 0), SOLSTICE_CRYSTAL_CAVERNS));
        mapper.accept(Pair.of(Climate.parameters(any, any, Climate.Parameter.span(0.55F, 1), any, under, any, 0), SOLSTICE_CRYSTAL_CAVERNS));
    }

    private static final Climate.Parameter DRY = Climate.Parameter.span(-1, -0.1F), WET = Climate.Parameter.span(-0.1F, 1);
    private static final Climate.Parameter WARM = Climate.Parameter.span(0.2F, 0.55F), HOT = Climate.Parameter.span(0.55F, 1);

    private static void refine(Climate.ParameterPoint at, ResourceKey<Biome> biome, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        boolean hot = at.temperature().min() >= HOT.min(), warm = at.temperature().min() >= WARM.min(), wet = at.humidity().min() >= WET.min();
        if (biome == FROZEN_TOYBOX_VALLEY && warm && at.humidity().max() - at.humidity().min() > 15000) {
            // The mangrove swamps know no humidity, but the candy canyons do.
            for (Climate.Parameter t : new Climate.Parameter[] {WARM, HOT}) {
                for (Climate.Parameter h : new Climate.Parameter[] {DRY, WET}) {
                    mapper.accept(Pair.of(new Climate.ParameterPoint(t, h, at.continentalness(), at.erosion(), at.depth(), at.weirdness(), at.offset()),
                        h == DRY ? GINGERBREAD_CANYON : t == HOT ? CANDY_CANE_CANYON : FROZEN_TOYBOX_VALLEY));
                }
            }
            return;
        }
        boolean open = biome == MIDNIGHT_ASTRAL_SNOWFIELD || biome == CLOCKWORK_FROSTWOOD_GORGE || biome == FROSTED_PINE_VALLEY || biome == FROZEN_TOYBOX_VALLEY;
        boolean mild = at.temperature().min() == Climate.quantizeCoord(-0.15F), cool = at.temperature().min() == Climate.quantizeCoord(-0.45F);
        ResourceKey<Biome> out = biome;
        if (biome == GINGERBREAD_CANYON || biome == CANDY_CANE_CANYON) out = hot && wet ? CANDY_CANE_CANYON : GINGERBREAD_CANYON;
        else if (open && mild && at.humidity().min() == Climate.quantizeCoord(0.1F)) out = CLOCKWORK_FROSTWOOD_GORGE;
        else if (open && mild && at.humidity().min() == Climate.quantizeCoord(-0.1F)) out = FROZEN_TOYBOX_VALLEY;
        else if (open && cool && at.humidity().min() == Climate.quantizeCoord(-0.1F)) out = MIDNIGHT_ASTRAL_SNOWFIELD;
        else if (biome == GIFT_TUNDRA && at.temperature().max() <= Climate.quantizeCoord(-0.15F)
            && at.humidity().max() <= Climate.quantizeCoord(at.temperature().max() <= Climate.quantizeCoord(-0.45F) ? -0.1F : -0.35F)) out = AURORA_GLACIER;
        else if (biome == CLOCKWORK_FROSTWOOD_GORGE && !mild) out = AURORA_GLACIER;     // the cold windswept hills
        mapper.accept(out == biome ? Pair.of(at, biome) : Pair.of(at, out));
    }
}

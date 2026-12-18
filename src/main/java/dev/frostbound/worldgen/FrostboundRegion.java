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
 * The 100% winter Overworld: vanilla's terrain layout is kept (mountains stay mountains, plateaus stay
 * plateaus) but every land biome is remapped onto one of Frostbound's ten surface biomes, oceans freeze over,
 * and the lush/dripstone caves become Solstice Crystal Caverns. The vanilla region is removed at setup.
 */
public final class FrostboundRegion extends Region {
    /** Vanilla biome -> Frostbound biome, chosen so each winter biome lands on terrain that suits it. */
    public static final Map<ResourceKey<Biome>, ResourceKey<Biome>> REMAP = Map.ofEntries(
        // Frozen plains and tundra
        Map.entry(Biomes.PLAINS, GIFT_TUNDRA),
        Map.entry(Biomes.SNOWY_PLAINS, GIFT_TUNDRA),
        Map.entry(Biomes.SUNFLOWER_PLAINS, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.MEADOW, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.FLOWER_FOREST, MIDNIGHT_ASTRAL_SNOWFIELD),
        Map.entry(Biomes.ICE_SPIKES, AURORA_GLACIER),
        // Forests
        Map.entry(Biomes.TAIGA, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.SNOWY_TAIGA, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.WINDSWEPT_FOREST, FROSTED_PINE_VALLEY),
        Map.entry(Biomes.GROVE, FROSTED_PINE_VALLEY),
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
        Map.entry(Biomes.CHERRY_GROVE, CANDY_CANE_CANYON),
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
        addModifiedVanillaOverworldBiomes(mapper, builder -> REMAP.forEach(builder::replaceBiome));
    }
}

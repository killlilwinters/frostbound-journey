package dev.frostbound.worldgen;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** Keys for the 11 winter biomes; their definitions are data (data/frostbound/worldgen/biome). */
public final class FrostboundBiomes {
    public static final ResourceKey<Biome> CANDY_CANE_CANYON = key("candy_cane_canyon");
    public static final ResourceKey<Biome> SHATTERED_ORNAMENT_PEAKS = key("shattered_ornament_peaks");
    public static final ResourceKey<Biome> GINGERBREAD_CANYON = key("gingerbread_canyon");
    public static final ResourceKey<Biome> CLOCKWORK_FROSTWOOD_GORGE = key("clockwork_frostwood_gorge");
    public static final ResourceKey<Biome> STARLIGHT_TINSEL_CANOPY = key("starlight_tinsel_canopy");
    public static final ResourceKey<Biome> MIDNIGHT_ASTRAL_SNOWFIELD = key("midnight_astral_snowfield");
    public static final ResourceKey<Biome> FROZEN_TOYBOX_VALLEY = key("frozen_toybox_valley");
    public static final ResourceKey<Biome> GIFT_TUNDRA = key("gift_tundra");
    public static final ResourceKey<Biome> AURORA_GLACIER = key("aurora_glacier");
    public static final ResourceKey<Biome> FROSTED_PINE_VALLEY = key("frosted_pine_valley");
    public static final ResourceKey<Biome> SOLSTICE_CRYSTAL_CAVERNS = key("solstice_crystal_caverns");

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, Frostbound.id(name));
    }

    private FrostboundBiomes() {}
}

package dev.frostbound.worldgen;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** Keys for the winter biomes; their definitions are data (data/frostbound/worldgen/biome). */
public final class FrostboundBiomes {
    private static final List<String> SO_FAR = new ArrayList<>();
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
    public static final ResourceKey<Biome> SLEIGH_BELL_WOODS = key("sleigh_bell_woods");
    public static final ResourceKey<Biome> BELLFLOWER_ICE_MEADOW = key("bellflower_ice_meadow");
    public static final ResourceKey<Biome> SNOWGLOBE_TERRACES = key("snowglobe_terraces");
    public static final ResourceKey<Biome> CANDLELIT_WAXWOOD = key("candlelit_waxwood");
    public static final ResourceKey<Biome> MUSIC_BOX_GLADE = key("music_box_glade");
    public static final ResourceKey<Biome> PATCHWORK_DOWNS = key("patchwork_downs");
    public static final ResourceKey<Biome> SUNKEN_FROST_ARCHIVES = key("sunken_frost_archives");
    public static final ResourceKey<Biome> APOTHECARY_GREENHOUSE_BOG = key("apothecary_greenhouse_bog");
    public static final ResourceKey<Biome> FROZEN_LANTERN_FJORD = key("frozen_lantern_fjord");
    public static final ResourceKey<Biome> FROST_CORAL_CAVERNS = key("frost_coral_caverns");
    public static final ResourceKey<Biome> STAINED_GLASS_CATHEDRAL_GLADE = key("stained_glass_cathedral_glade");
    public static final ResourceKey<Biome> ASTRAL_OBSERVATORY_PEAKS = key("astral_observatory_peaks");
    public static final ResourceKey<Biome> CHOCOLATE_RIVER_VALLEY = key("chocolate_river_valley");
    public static final ResourceKey<Biome> COTTON_CANDY_ORCHARD = key("cotton_candy_orchard");
    public static final ResourceKey<Biome> GLASS_PIPE_CARAMEL_GORGE = key("glass_pipe_caramel_gorge");
    public static final ResourceKey<Biome> MARSHMALLOW_SNOWDRIFTS = key("marshmallow_snowdrifts");
    public static final ResourceKey<Biome> TOY_TRAIN_ALPINE_PASS = key("toy_train_alpine_pass");
    public static final ResourceKey<Biome> PRALINE_CARAMEL_BADLANDS = key("praline_caramel_badlands");
    public static final ResourceKey<Biome> PEPPERMINT_GEYSER_SPRINGS = key("peppermint_geyser_springs");
    /** No part of the map of climates either: tale/world/Glade lays it over a hollow in the forest, once in a very long way. */
    public static final ResourceKey<Biome> HEAVEN_TOUCHED_SOLSTICE_GLADE = key("heaven_touched_solstice_glade");
    /** Not in the Overworld at all: realm/Reefs says where in Santa's realm it lies. */
    public static final ResourceKey<Biome> SPUN_SUGAR_CLOUD_REEFS = key("spun_sugar_cloud_reefs");
    /** The ground round the cathedral, as long as its keeper lives. No part of the map of climates: tale/world/DeadZone lays it over whatever land the church stands in. */
    public static final ResourceKey<Biome> HUSHED_PARISH = key("hushed_parish");

    public static final List<String> NAMES = List.copyOf(SO_FAR);

    private static ResourceKey<Biome> key(String name) {
        SO_FAR.add(name);
        return ResourceKey.create(Registries.BIOME, Frostbound.id(name));
    }

    private FrostboundBiomes() {}
}

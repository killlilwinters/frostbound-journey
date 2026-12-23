package dev.frostbound.tale.world;

import dev.frostbound.registry.ModFeatures;

/** The landmarks of the fairy-tale biomes. tools/worldgen/tales.py says where each of them grows. */
public final class TaleFeatures {
    public static void register() {
        add("great_silver_birch", BirchWoods::great);
        add("slender_silver_birch", BirchWoods::slender);
        add("mossy_boulder", BirchWoods::boulder);
        add("fairy_ring", BirchWoods::fairyRing);
        add("bell_shrine_arbor", BirchWoods::arbor);

        add("giant_bellflower", BellMeadow::flower);
        add("bellflower_arcade", BellMeadow::arcade);
        add("dry_stone_wall", BellMeadow::dryWall);
        add("shepherds_fold", BellMeadow::fold);

        add("frozen_falls", Terraces::falls);
        add("bonsai_pine", Terraces::bonsai);
        add("ledge_ice", Terraces::ledgeIce);

        add("dark_fir", Firs::dark);
        add("crimson_fir", Firs::crimson);
        add("waxwood", Waxwood::pillar);
        add("taper_grove", Waxwood::grove);

        add("pipe_organ", MusicGlade::organ);
        add("music_drum", MusicGlade::drum);
        add("chime_pine", MusicGlade::pine);
        add("tuning_spiral", MusicGlade::spiral);

        add("quilted_hills", Downs::quilt);
        add("yarn_ball", Downs::yarnBall);
        add("knitting_needles", Downs::needles);
        add("painted_lane", Downs::lane);
        add("shepherd_cottage", Downs::cottage);

        add("library_tree", Archives::libraryTree);
        add("open_storybook", Archives::storybook);
        add("reading_court", Archives::court);
        add("shelf_ruin", Archives::ruin);
        add("shelf_cliff", Archives::cliff);
        add("enchanting_circle", Archives::circle);
        add("buried_study", Archives::study);

        add("apothecary_greenhouse", Bog::greenhouse);
        add("cauldron_pool", Bog::pool);
        add("bog_boardwalk", Bog::boardwalk);
        add("bog_willow", Bog::willow);
        add("giant_frostcap", Bog::frostcap);
        add("bog_thaw", Bog::thaw);

        add("fjord_floes", Fjord::floes);
        add("frozen_ship", Fjord::ship);
        add("fjord_pier", Fjord::pier);
        add("fjord_crossing", Fjord::crossing);
        add("lighthouse", Fjord::lighthouse);
        add("fishing_hole", Fjord::fishingHole);
    }

    private static void add(String name, PlainFeature.Builder builder) {
        PlainFeature feature = new PlainFeature(builder);
        ModFeatures.FEATURE_TYPES.register(name, feature::codec);
    }

    private TaleFeatures() {}
}

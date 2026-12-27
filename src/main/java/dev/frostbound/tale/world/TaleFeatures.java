package dev.frostbound.tale.world;

import dev.frostbound.registry.ModFeatures;

/** The landmarks of the fairy-tale biomes. tools/worldgen/tales.py says where each of them grows. */
public final class TaleFeatures {
    public static void register() {
        SweetFeatures.register();
        grow("great_silver_birch", Hamlets.POST, BirchWoods::great);
        grow("slender_silver_birch", Hamlets.POST, BirchWoods::slender);
        add("mossy_boulder", BirchWoods::boulder);
        grow("fairy_ring", Hamlets.POST, BirchWoods::fairyRing);
        grow("bell_shrine_arbor", Hamlets.POST, BirchWoods::arbor);

        grow("giant_bellflower", Hamlets.FEAST, BellMeadow::flower);
        grow("bellflower_arcade", Hamlets.FEAST, BellMeadow::arcade);
        grow("dry_stone_wall", Hamlets.FEAST, BellMeadow::dryWall);
        grow("shepherds_fold", Hamlets.FEAST, BellMeadow::fold);

        add("frozen_falls", Terraces::falls);
        grow("bonsai_pine", Hamlets.BATH_HOUSES, Terraces::bonsai);
        add("ledge_ice", Terraces::ledgeIce);

        add("dark_fir", Firs::dark);
        grow("crimson_fir", Hamlets.GUILD, Firs::crimson);
        grow("waxwood", Hamlets.GUILD, Waxwood::pillar);
        grow("taper_grove", Hamlets.GUILD, Waxwood::grove);
        grow("waxwood_fir", Hamlets.GUILD, Firs::dark);
        grow("music_fir", Outposts.MUSIC_SCHOOL, Firs::dark);
        grow("observatory_fir", Outposts.WATCH, Firs::dark);

        grow("pipe_organ", Outposts.MUSIC_SCHOOL, MusicGlade::organ);
        grow("music_drum", Outposts.MUSIC_SCHOOL, MusicGlade::drum);
        grow("chime_pine", Outposts.MUSIC_SCHOOL, MusicGlade::pine);
        grow("tuning_spiral", Outposts.MUSIC_SCHOOL, MusicGlade::spiral);

        add("quilted_hills", Downs::quilt);
        grow("yarn_ball", Outposts.QUILT_GREEN, Downs::yarnBall);
        grow("knitting_needles", Outposts.QUILT_GREEN, Downs::needles);
        add("painted_lane", Downs::lane);
        grow("shepherd_cottage", Outposts.QUILT_GREEN, Downs::cottage);

        grow("library_tree", Outposts.SCRIBES, Archives::libraryTree);
        grow("open_storybook", Outposts.SCRIBES, Archives::storybook);
        grow("reading_court", Outposts.SCRIBES, Archives::court);
        grow("shelf_ruin", Outposts.SCRIBES, Archives::ruin);
        add("shelf_cliff", Archives::cliff);
        add("enchanting_circle", Archives::circle);
        add("buried_study", Archives::study);

        grow("apothecary_greenhouse", Outposts.CURE, Bog::greenhouse);
        grow("cauldron_pool", Outposts.CURE, Bog::pool);
        grow("bog_boardwalk", Outposts.CURE, Bog::boardwalk);
        grow("bog_willow", Outposts.CURE, Bog::willow);
        grow("giant_frostcap", Outposts.CURE, Bog::frostcap);
        add("bog_thaw", Bog::thaw);

        add("fjord_floes", Fjord::floes);
        add("frozen_ship", Fjord::ship);
        add("fjord_pier", Fjord::pier);
        add("fjord_crossing", Fjord::crossing);
        add("lighthouse", Fjord::lighthouse);
        add("fishing_hole", Fjord::fishingHole);
        add("glacier_fissure", Reef::fissure);

        add("coral_vault", Reef::vault);
        add("sunken_ship", Reef::wreck);
        add("crew_camp", Reef::camp);
        add("whale_bones", Reef::whale);

        add("harbor_quay", Harbor::quay);
        add("harbor_town", Harbor::town);
        add("smugglers_cove", Harbor::cove);
        add("fjord_flotsam", Harbor::flotsam);
        add("fjord_fir", Harbor::fir);

        add("dom_walls", Dom::build);
        add("abbey_way", Abbey::way);
        add("abbey_parts", Abbey::parts);
        add("parish", Parish::build);
        add("dom_furnish", Dom::furnish);
        add("dead_zone", DeadZone::freeze);
        add("glade_fir", b -> !Abbey.covers(b, b.at()) && Firs.dark(b));
        add("cloister_arches", b -> !Abbey.covers(b, b.at()) && Cathedral.cloister(b));
        add("rose_shrine", b -> !Abbey.covers(b, b.at()) && Cathedral.shrine(b));
        add("ancient_fir", b -> !Abbey.covers(b, b.at()) && Firs.ancient(b));

        town("post", Hamlets.POST, Hamlets::postWayside);
        town("feast", Hamlets.FEAST, Hamlets::feastWayside);
        town("baths", Hamlets.BATH_HOUSES, Hamlets::bathWayside);
        town("guild", Hamlets.GUILD, Hamlets::guildWayside);
        town("school", Outposts.MUSIC_SCHOOL, Outposts::schoolWayside);
        town("quilters", Outposts.QUILT_GREEN, Outposts::quiltWayside);
        town("scribes", Outposts.SCRIBES, Outposts::scribeWayside);
        town("cure", Outposts.CURE, Outposts::cureWayside);
        town("watch", Outposts.WATCH, Outposts::watchWayside);
        grow("star_plaza", Outposts.WATCH, Observatory::plaza);
        grow("lone_telescope", Outposts.WATCH, Observatory::outlook);
        grow("armillary_sphere", Outposts.WATCH, Observatory::armillary);
        grow("cliff_gantry", Outposts.WATCH, Observatory::gantry);
        add("starstone", Observatory::starstone);
    }

    /** Three features: the lanes, the buildings, and what lies about in the country round them. */
    static void town(String name, Town town, PlainFeature.Builder wayside) {
        add(name + "_lanes", town::lanes);
        add(name + "_town", town::parts);
        add(name + "_wayside", wayside);
    }

    /** Something large that grows, but not in anybody's yard. */
    static void grow(String name, Town town, PlainFeature.Builder builder) {
        add(name, b -> !town.covers(b, 3) && builder.build(b));
    }

    static void add(String name, PlainFeature.Builder builder) {
        PlainFeature feature = new PlainFeature(builder);
        ModFeatures.FEATURE_TYPES.register(name, feature::codec);
    }

    private TaleFeatures() {}
}

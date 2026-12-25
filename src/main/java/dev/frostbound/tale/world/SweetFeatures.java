package dev.frostbound.tale.world;

import dev.frostbound.cotton.Flavor;
import dev.frostbound.registry.ModFeatures;

/** The landmarks of the sweet lands. tools/worldgen/sweets.py says where each of them grows. */
final class SweetFeatures {
    private SweetFeatures() {}

    static void register() {
        TaleFeatures.add("sweet_waters", SweetWaters::pour);
        TaleFeatures.add("river_frost", SweetWaters::frost);

        TaleFeatures.grow("cane_tree", Landing.TOWN, CocoaValley::cane);
        TaleFeatures.grow("lollipop_grove", Landing.TOWN, CocoaValley::lollies);
        TaleFeatures.grow("marshmallow_stack", Landing.TOWN, CocoaValley::marshmallows);
        TaleFeatures.grow("cocoa_footbridge", Landing.TOWN, CocoaValley::footbridge);
        TaleFeatures.grow("tasting_dock", Landing.TOWN, CocoaValley::dock);
        TaleFeatures.grow("valley_pine", Landing.TOWN, CocoaValley::pine);
        TaleFeatures.grow("cocoa_wayside", Landing.TOWN, CocoaValley::wayside);
        TaleFeatures.town("landing", Landing.TOWN, Landing::signpost);

        TaleFeatures.add("orchard_steps", Orchard::steps);
        TaleFeatures.add("orchard_lanes", Orchard::lanes);
        TaleFeatures.add("orchard_rows", Orchard::rows);
        TaleFeatures.add("orchard_pine", Orchard::pine);
        TaleFeatures.grow("orchard_wayside", SpindleHollow.TOWN, OrchardWays::wayside);
        TaleFeatures.grow("orchard_brookside", SpindleHollow.TOWN, OrchardWays::brookside);
        TaleFeatures.add("stray_floss", OrchardWays::stray);
        TaleFeatures.grow("stray_cotton_tree", Landing.TOWN, OrchardWays::single);
        TaleFeatures.town("hollow", SpindleHollow.TOWN, SpindleHollow::signpost);
        for (Flavor f : Flavor.values()) ModFeatures.FEATURE_TYPES.register(f.getSerializedName() + "_cotton_tree", new PlainFeature(b -> CottonTree.sprout(b, f), true)::codec);

        TaleFeatures.add("gorge_railway", PipeGorge::railway);
        TaleFeatures.add("valve_town", ValveNine.TOWN::parts);
        TaleFeatures.add("gorge_pipes", PipeGorge::pipes);
        TaleFeatures.add("gorge_places", PipeWorks::places);
        TaleFeatures.add("gorge_chimneys", PipeWorks::chimneys);
        TaleFeatures.add("gorge_pine", PipeWorks::pine);
        TaleFeatures.add("gorge_ice", PipeWorks::ice);
        TaleFeatures.add("valve_wayside", ValveNine::signpost);

        TaleFeatures.grow("cocoa_pine", Toastwood.TOWN, Basin::pine);
        TaleFeatures.grow("puff_tree", Toastwood.TOWN, Basin::puffTree);
        TaleFeatures.grow("puff_stack", Toastwood.TOWN, Basin::stack);
        TaleFeatures.add("pool_stones", Basin::stones);
        TaleFeatures.grow("smores_shelter", Toastwood.TOWN, Basin::shelter);
        TaleFeatures.grow("basin_wayside", Toastwood.TOWN, Basin::wayside);
        TaleFeatures.town("camp", Toastwood.TOWN, Toastwood::signpost);

        TaleFeatures.add("pass_line", Trestle.TOWN::parts);
        TaleFeatures.add("pass_brook", Pass::brook);
        TaleFeatures.add("pass_path", Pass::path);
        TaleFeatures.add("pass_places", Pass::places);
        TaleFeatures.add("pass_talus", Pass::talus);
        TaleFeatures.add("derailed_cart", Pass::derailed);
        TaleFeatures.add("pass_pine", Pass::pine);
        TaleFeatures.add("pass_ice", Pass::ice);
        TaleFeatures.add("pass_wayside", Pass::signpost);

        TaleFeatures.add("praline_arch", WaferArch::build);
        TaleFeatures.add("gulch_town", AlmondGulch.TOWN::parts);
        TaleFeatures.add("caramel_fall", Praline::fall);
        TaleFeatures.add("quarry_shaft", Praline::shaft);
        TaleFeatures.add("truffle_seams", Praline::seams);
        TaleFeatures.add("praline_spire", Praline::spire);
        TaleFeatures.add("rim_hoist", Praline::hoist);
        TaleFeatures.add("wind_pump", Praline::pump);
        TaleFeatures.add("praline_rubble", Praline::rubble);
        TaleFeatures.add("praline_icing", Praline::icing);
        TaleFeatures.add("praline_pine", Praline::pine);
        TaleFeatures.add("praline_wayside", Praline::wayside);
        TaleFeatures.add("gulch_wayside", Praline::signpost);

        TaleFeatures.grow("mint_cascade", Survey.TOWN, Springs::cascade);
        TaleFeatures.grow("mint_pool", Survey.TOWN, Springs::pool);
        TaleFeatures.grow("mint_geyser", Survey.TOWN, Springs::geyser);
        TaleFeatures.grow("candy_spire", Survey.TOWN, Springs::spire);
        TaleFeatures.grow("springs_pine", Survey.TOWN, Springs::pine);
        TaleFeatures.grow("springs_wayside", Survey.TOWN, Springs::wayside);
        TaleFeatures.town("survey", Survey.TOWN, Survey::signpost);

        TaleFeatures.add("glade_places", Glade.TOWN::parts);
        TaleFeatures.add("solstice_glade", Glade::build);
        TaleFeatures.add("glade_wayside", Glade::signpost);
    }
}

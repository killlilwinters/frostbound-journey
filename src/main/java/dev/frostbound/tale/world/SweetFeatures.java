package dev.frostbound.tale.world;

/** The landmarks of the sweet lands. tools/worldgen/sweets.py says where each of them grows. */
final class SweetFeatures {
    private SweetFeatures() {}

    static void register() {
        TaleFeatures.add("sweet_waters", SweetWaters::pour);

        TaleFeatures.grow("cane_tree", Landing.TOWN, CocoaValley::cane);
        TaleFeatures.grow("lollipop_grove", Landing.TOWN, CocoaValley::lollies);
        TaleFeatures.grow("marshmallow_stack", Landing.TOWN, CocoaValley::marshmallows);
        TaleFeatures.grow("cocoa_footbridge", Landing.TOWN, CocoaValley::footbridge);
        TaleFeatures.grow("tasting_dock", Landing.TOWN, CocoaValley::dock);
        TaleFeatures.grow("valley_pine", Landing.TOWN, CocoaValley::pine);
        TaleFeatures.grow("cocoa_wayside", Landing.TOWN, CocoaValley::wayside);
        TaleFeatures.town("landing", Landing.TOWN, Landing::signpost);
    }
}

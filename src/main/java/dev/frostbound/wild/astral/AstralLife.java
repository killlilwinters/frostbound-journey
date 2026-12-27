package dev.frostbound.wild.astral;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of midnight_astral_snowfield. */
public final class AstralLife {
    static final String LAND = "midnight_astral_snowfield";

    public static final DeferredHolder<EntityType<?>, EntityType<CometFox>> COMET_FOX = Wild.animal(LAND, "comet_fox", CometFox::new, CometFox::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.6F, 0.8F).eyeHeight(0.65F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FallingStar>> FALLING_STAR = Wild.thing("falling_star", FallingStar::new, b -> b.sized(0.3F, 0.3F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<TheStarless>> THE_STARLESS = Wild.monster(LAND, "the_starless", TheStarless::new, TheStarless::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.35F).eyeHeight(2.05F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<ChartStar>> CHART_STAR = Wild.thing("chart_star", ChartStar::new, b -> b.sized(0.7F, 0.7F).clientTrackingRange(8).updateInterval(1));

    public static final DeferredItem<Item> STAR_CRUMB = Wild.item("star_crumb", Item::new);
    public static final DeferredItem<Item> DIVIDERS = Wild.item("chartmakers_dividers", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> STAR = Wild.sound("entity.comet_fox.star"), LAND_SOFT = Wild.sound("entity.comet_fox.land"), LEAP = Wild.sound("entity.comet_fox.leap"),
        DIVE = Wild.sound("entity.comet_fox.dive"), DIG = Wild.sound("entity.comet_fox.dig"), SNEEZE = Wild.sound("entity.comet_fox.sneeze"), THROW = Wild.sound("entity.the_starless.throw"),
        JOIN = Wild.sound("entity.the_starless.join"), CLOSE = Wild.sound("entity.the_starless.close"), CRACK = Wild.sound("entity.the_starless.crack"), OUT = Wild.sound("entity.the_starless.out"),
        TOUCH = Wild.sound("entity.the_starless.touch"), STEP = Wild.sound("entity.the_starless.step");

    private AstralLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

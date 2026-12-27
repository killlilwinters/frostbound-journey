package dev.frostbound.wild.observatory;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of astral_observatory_peaks. */
public final class ObservatoryLife {
    static final String LAND = "astral_observatory_peaks";

    public static final DeferredHolder<EntityType<?>, EntityType<StargazingMarmot>> STARGAZING_MARMOT = Wild.animal(LAND, "stargazing_marmot", StargazingMarmot::new, StargazingMarmot::traits, 3, 5, Wild.anywhere(),
        b -> b.sized(0.6F, 0.7F).eyeHeight(0.5F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<WatchedStar>> WATCHED_STAR = Wild.thing("watched_star", WatchedStar::new, b -> b.sized(0.2F, 0.2F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheOrrery>> THE_ORRERY = Wild.monster(LAND, "the_orrery", TheOrrery::new, TheOrrery::traits, Wild.atNight(),
        b -> b.sized(1.4F, 1.95F).eyeHeight(1.2F).clientTrackingRange(8));

    public static final DeferredItem<Item> BRASS_PLANET = Wild.item("brass_planet", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> WHISTLE = Wild.sound("entity.stargazing_marmot.whistle"), DIVE = Wild.sound("entity.stargazing_marmot.dive"), UP = Wild.sound("entity.stargazing_marmot.up"),
        OUT = Wild.sound("entity.stargazing_marmot.out"), HM = Wild.sound("entity.stargazing_marmot.hm"), WIND = Wild.sound("entity.the_orrery.wind"), TURN = Wild.sound("entity.the_orrery.turn"),
        FLING = Wild.sound("entity.the_orrery.fling"), JAM = Wild.sound("entity.the_orrery.jam"), TICK = Wild.sound("entity.the_orrery.tick"), RAM = Wild.sound("entity.the_orrery.ram"), STEP = Wild.sound("entity.the_orrery.step");

    private ObservatoryLife() {}

    /** Everything is registered when this class is loaded, in its static fields. Besides that, nobody may come to grief on these mountains because the Orrery has let go of them. */
    public static void load() { NeoForge.EVENT_BUS.addListener(TheOrrery::catchFall); }
}

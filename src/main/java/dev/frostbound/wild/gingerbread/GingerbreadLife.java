package dev.frostbound.wild.gingerbread;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of gingerbread_canyon. */
public final class GingerbreadLife {
    static final String LAND = "gingerbread_canyon";

    public static final DeferredItem<Item> WAFFLE = Wild.item("waffle", p -> new Item(p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));
    /** What has been baked a hundred years ago is as good as brick, and that is what one makes of it. */
    public static final DeferredItem<Item> STALE_CRUMBS = Wild.item("stale_crumbs", Item::new);

    public static final DeferredHolder<EntityType<?>, EntityType<WaffleGolem>> WAFFLE_GOLEM = Wild.animal(LAND, "waffle_golem", WaffleGolem::new, WaffleGolem::traits, 1, 3, Wild.anywhere(),
        b -> b.sized(0.8F, 1.1F).eyeHeight(0.7F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<StaleMan>> STALE_MAN = Wild.monster(LAND, "stale_man", StaleMan::new, StaleMan::traits, Wild.atNight(),
        b -> b.sized(0.8F, 1.8F).eyeHeight(1.5F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<StaleCrumb>> STALE_CRUMB = Wild.thing("stale_crumb", StaleCrumb::new, b -> b.sized(0.45F, 0.4F).clientTrackingRange(6).updateInterval(1).noSave().noSummon());

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = golem("sniff"), CREAK = golem("creak"), SNAP = golem("snap"), DIP = golem("dip"), PLOP = golem("plop"), SIGH = golem("sigh"), MUNCH = golem("munch"),
        HUM = golem("hum"), GROW = golem("grow");
    static final DeferredHolder<SoundEvent, SoundEvent> CRACK = stale("crack"), COLLAPSE = stale("collapse"), PATTER = stale("patter"), CRUNCH = stale("crunch"), CLICK = stale("click"), OPEN = stale("open"),
        EMBRACE = stale("embrace");

    private GingerbreadLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> golem(String what) { return Wild.sound("entity.waffle_golem." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> stale(String what) { return Wild.sound("entity.stale_man." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

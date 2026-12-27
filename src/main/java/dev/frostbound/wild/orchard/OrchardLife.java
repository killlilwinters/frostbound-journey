package dev.frostbound.wild.orchard;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of cotton_candy_orchard. */
public final class OrchardLife {
    static final String LAND = "cotton_candy_orchard";

    public static final DeferredHolder<EntityType<?>, EntityType<SugarGlider>> SUGAR_GLIDER = Wild.animal(LAND, "sugar_glider", SugarGlider::new, SugarGlider::traits, 2, 4, Wild.anywhere(),
        b -> b.sized(0.45F, 0.5F).eyeHeight(0.35F).clientTrackingRange(8).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> CLIMB = Wild.sound("entity.sugar_glider.climb"), LEAP = Wild.sound("entity.sugar_glider.leap"), SPIN = Wild.sound("entity.sugar_glider.spin"),
        CATCH = Wild.sound("entity.sugar_glider.catch"), NIBBLE = Wild.sound("entity.sugar_glider.nibble"), SCOLD = Wild.sound("entity.sugar_glider.scold");

    public static final DeferredHolder<EntityType<?>, EntityType<Carder>> CARDER = Wild.monster(LAND, "carder", Carder::new, Carder::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.4F).eyeHeight(2.0F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<CardedThread>> CARDED_THREAD = Wild.thing("carded_thread", CardedThread::new, b -> b.sized(0.7F, 0.7F).clientTrackingRange(8).updateInterval(1).noSave().noSummon());
    public static final DeferredItem<Item> CARDING_COMB = Wild.item("carding_comb", p -> new CardingCombItem(p.stacksTo(1)));
    static final DeferredHolder<SoundEvent, SoundEvent> COMB = Wild.sound("entity.carder.comb"), SWING = Wild.sound("entity.carder.swing"), HOOK = Wild.sound("entity.carder.hook"), WIND = Wild.sound("entity.carder.wind"),
        SNAP = Wild.sound("entity.carder.snap"), TWANG = Wild.sound("entity.carder.twang"), SNARL = Wild.sound("entity.carder.snarl"), TOP = Wild.sound("entity.carder.top");

    private OrchardLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

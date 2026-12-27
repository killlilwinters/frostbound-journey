package dev.frostbound.wild.candycane;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of candy_cane_canyon. */
public final class CandyCaneLife {
    static final String LAND = "candy_cane_canyon";

    public static final DeferredHolder<EntityType<?>, EntityType<CaneCrane>> CANE_CRANE = Wild.animal(LAND, "cane_crane", CaneCrane::new, CaneCrane::traits, 1, 3, Wild.anywhere(),
        b -> b.sized(0.6F, 1.5F).eyeHeight(1.4F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> TUG = Wild.sound("entity.cane_crane.tug"), PLOP = Wild.sound("entity.cane_crane.plop");

    public static final DeferredHolder<EntityType<?>, EntityType<Crookback>> CROOKBACK = Wild.monster(LAND, "crookback", Crookback::new, Crookback::traits, Wild.atNight(),
        b -> b.sized(0.8F, 2.1F).eyeHeight(1.7F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<FlungCrook>> FLUNG_CROOK = Wild.thing("flung_crook", FlungCrook::new, b -> b.sized(0.7F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> SWING = Wild.sound("entity.crookback.swing"), THROW = Wild.sound("entity.crookback.throw"), HOOK = Wild.sound("entity.crookback.hook"),
        HAUL = Wild.sound("entity.crookback.haul"), SCRAPE = Wild.sound("entity.crookback.scrape"), COUNT = Wild.sound("entity.crookback.count"), STUCK = Wild.sound("entity.crookback.stuck"),
        TUG_AT = Wild.sound("entity.crookback.tug"), LOOSE = Wild.sound("entity.crookback.loose");

    private CandyCaneLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

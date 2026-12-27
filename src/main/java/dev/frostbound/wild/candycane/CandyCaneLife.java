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

    private CandyCaneLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

package dev.frostbound.wild.musicbox;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of music_box_glade. */
public final class MusicBoxLife {
    static final String LAND = "music_box_glade";

    public static final DeferredHolder<EntityType<?>, EntityType<FiddleCricket>> FIDDLE_CRICKET = Wild.animal(LAND, "fiddle_cricket", FiddleCricket::new, FiddleCricket::traits, 3, 4, Wild.anywhere(),
        b -> b.sized(0.5F, 0.9F).eyeHeight(0.75F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FrozenPrima>> FROZEN_PRIMA = Wild.monster(LAND, "frozen_prima", FrozenPrima::new, FrozenPrima::traits, Wild.atNight(),
        b -> b.sized(0.85F, 1.95F).eyeHeight(1.65F).clientTrackingRange(8).updateInterval(1));

    static final DeferredHolder<SoundEvent, SoundEvent> MELODY = Wild.sound("entity.fiddle_cricket.melody"), SECOND = Wild.sound("entity.fiddle_cricket.second"), BASS = Wild.sound("entity.fiddle_cricket.bass"),
        SCRAPE = Wild.sound("entity.fiddle_cricket.scrape"), TING = Wild.sound("entity.fiddle_cricket.ting"), STARTLE = Wild.sound("entity.fiddle_cricket.startle"), HOP = Wild.sound("entity.fiddle_cricket.hop");
    static final DeferredHolder<SoundEvent, SoundEvent> PLUCK = Wild.sound("entity.frozen_prima.pluck"), CLICK = Wild.sound("entity.frozen_prima.click"), WHIRL = Wild.sound("entity.frozen_prima.whirl"),
        THROWN_BACK = Wild.sound("entity.frozen_prima.thrown_back"), RUN_DOWN = Wild.sound("entity.frozen_prima.run_down"), JAM = Wild.sound("entity.frozen_prima.jam"), RATTLE = Wild.sound("entity.frozen_prima.rattle"),
        GLIDE = Wild.sound("entity.frozen_prima.glide");

    private MusicBoxLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

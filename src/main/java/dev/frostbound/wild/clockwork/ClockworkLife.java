package dev.frostbound.wild.clockwork;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of clockwork_frostwood_gorge. */
public final class ClockworkLife {
    static final String LAND = "clockwork_frostwood_gorge";

    public static final DeferredHolder<EntityType<?>, EntityType<WindUpHare>> WIND_UP_HARE = Wild.animal(LAND, "wind_up_hare", WindUpHare::new, WindUpHare::traits, 2, 4, Wild.anywhere(),
        b -> b.sized(0.5F, 0.8F).eyeHeight(0.7F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> HOP = Wild.sound("entity.wind_up_hare.hop"), STOP = Wild.sound("entity.wind_up_hare.stop"), WIND = Wild.sound("entity.wind_up_hare.wind"),
        SPRING = Wild.sound("entity.wind_up_hare.spring");

    public static final DeferredHolder<EntityType<?>, EntityType<FrozenJack>> FROZEN_JACK = Wild.monster(LAND, "frozen_jack", FrozenJack::new, FrozenJack::traits, Wild.atNight(),
        b -> b.sized(0.8F, 2.7F).eyeHeight(2.2F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> TICK = Wild.sound("entity.frozen_jack.tick"), TOCK = Wild.sound("entity.frozen_jack.tock"), STRIKE = Wild.sound("entity.frozen_jack.strike"),
        STUCK = Wild.sound("entity.frozen_jack.stuck"), STEP = Wild.sound("entity.frozen_jack.step"), RING = Wild.sound("entity.frozen_jack.ring");

    /** What the hare is hunted for, and what he had in his chest. */
    public static final DeferredItem<Mainspring> MAINSPRING = Wild.item("mainspring", Mainspring::new);
    public static final DeferredItem<Item> PENDULUM_BOB = Wild.item("pendulum_bob", Item::new);

    private ClockworkLife() {}

    /** Everything else is registered when this class is loaded, in its static fields. */
    public static void load() { Ringing.install(NeoForge.EVENT_BUS); }
}

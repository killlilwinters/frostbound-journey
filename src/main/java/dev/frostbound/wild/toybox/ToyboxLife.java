package dev.frostbound.wild.toybox;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of frozen_toybox_valley. */
public final class ToyboxLife {
    static final String LAND = "frozen_toybox_valley";

    public static final DeferredHolder<EntityType<?>, EntityType<PullAlongDuck>> PULL_ALONG_DUCK = Wild.animal(LAND, "pull_along_duck", PullAlongDuck::new, PullAlongDuck::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.6F, 0.95F).eyeHeight(0.8F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> QUACK = Wild.sound("entity.pull_along_duck.quack"), PEEP = Wild.sound("entity.pull_along_duck.peep"), ROLL = Wild.sound("entity.pull_along_duck.roll"),
        BRAKE = Wild.sound("entity.pull_along_duck.brake"), BUMP = Wild.sound("entity.pull_along_duck.bump");

    /** By day as well: it lies under the snow, and there it makes no difference. */
    public static final DeferredHolder<EntityType<?>, EntityType<DriftJack>> JACK_IN_THE_DRIFT = Wild.monster(LAND, "jack_in_the_drift", DriftJack::new, DriftJack::traits, Wild.anytime(),
        b -> b.sized(0.95F, 2.2F).eyeHeight(1.8F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> NOTE = Wild.sound("entity.jack_in_the_drift.note"), BACK = Wild.sound("entity.jack_in_the_drift.back"), HUSH = Wild.sound("entity.jack_in_the_drift.hush"),
        POP = Wild.sound("entity.jack_in_the_drift.pop"), LASH = Wild.sound("entity.jack_in_the_drift.lash"), HOP = Wild.sound("entity.jack_in_the_drift.hop"), SHUT = Wild.sound("entity.jack_in_the_drift.shut"),
        LIMP = Wild.sound("entity.jack_in_the_drift.limp");

    /** A paper roll with holes in it, and the last one was never punched. */
    public static final DeferredItem<Item> UNFINISHED_TUNE = Wild.item("unfinished_tune", Item::new);

    private ToyboxLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

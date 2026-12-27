package dev.frostbound.wild.sleighbell;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of sleigh_bell_woods. */
public final class SleighBellLife {
    static final String LAND = "sleigh_bell_woods";

    public static final DeferredHolder<EntityType<?>, EntityType<PostalOwl>> POSTAL_OWL = Wild.animal(LAND, "postal_owl", PostalOwl::new, PostalOwl::traits, 1, 1, Wild.anywhere(),
        b -> b.sized(0.6F, 0.9F).eyeHeight(0.7F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TraceHound>> TRACE_HOUND = Wild.monster(LAND, "trace_hound", TraceHound::new, TraceHound::traits, Wild.anytime(),
        b -> b.sized(0.7F, 1.0F).eyeHeight(0.85F).clientTrackingRange(8).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> OPEN = Wild.sound("entity.postal_owl.open"), LINE = Wild.sound("entity.postal_owl.line"), SHOCK = Wild.sound("entity.postal_owl.shock"),
        STAMP = Wild.sound("entity.postal_owl.stamp"), YOURS = Wild.sound("entity.postal_owl.yours"), HANDED = Wild.sound("entity.postal_owl.handed"), FLAP = Wild.sound("entity.postal_owl.flap"), JINGLE = Wild.sound("entity.trace_hound.jingle"), HUSH = Wild.sound("entity.trace_hound.hush"),
        RUN = Wild.sound("entity.trace_hound.run"), TRIP = Wild.sound("entity.trace_hound.trip"), SNAG = Wild.sound("entity.trace_hound.snag"), HOWL = Wild.sound("entity.trace_hound.howl");

    private SleighBellLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left are those who have been tripped. */
    public static void load() { NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> Fallen.tick(event.getEntity())); }
}

package dev.frostbound.wild.pine;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of frosted_pine_valley. */
public final class PineLife {
    static final String LAND = "frosted_pine_valley";

    public static final DeferredHolder<EntityType<?>, EntityType<FirHedgehog>> FIR_HEDGEHOG = Wild.animal(LAND, "fir_hedgehog", FirHedgehog::new, FirHedgehog::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.75F, 0.85F).eyeHeight(0.3F).clientTrackingRange(8));
    /** One is counted, and brings the two others. */
    public static final DeferredHolder<EntityType<?>, EntityType<HollowCaroler>> HOLLOW_CAROLER = Wild.monster(LAND, "hollow_caroler", HollowCaroler::new, HollowCaroler::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.1F).eyeHeight(1.7F).clientTrackingRange(8));

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = Wild.sound("entity.fir_hedgehog.sniff"), WHOOPS = Wild.sound("entity.fir_hedgehog.whoops"), ROLL = Wild.sound("entity.fir_hedgehog.roll"),
        THUMP = Wild.sound("entity.fir_hedgehog.thump"), OUT = Wild.sound("entity.fir_hedgehog.out"), AGAIN = Wild.sound("entity.fir_hedgehog.again"),
        PAGE = Wild.sound("entity.hollow_caroler.page"), LOW = Wild.sound("entity.hollow_caroler.low"), MIDDLE = Wild.sound("entity.hollow_caroler.middle"), HIGH = Wild.sound("entity.hollow_caroler.high"),
        CHORD = Wild.sound("entity.hollow_caroler.chord"), SILENCED = Wild.sound("entity.hollow_caroler.silenced"), ALONE = Wild.sound("entity.hollow_caroler.alone"), CRACK = Wild.sound("entity.hollow_caroler.crack");

    private PineLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left is a pair of ears for the carolers. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> heard(event, event.getPosition()));
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtEntity event) -> heard(event, event.getEntity().position()));
    }

    private static void heard(PlayLevelSoundEvent event, Vec3 at) { if (event.getSound() != null) Choir.bell(event.getLevel(), event.getSound(), event.getOriginalVolume(), at); }
}

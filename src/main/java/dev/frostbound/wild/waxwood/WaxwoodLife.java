package dev.frostbound.wild.waxwood;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of candlelit_waxwood. */
public final class WaxwoodLife {
    static final String LAND = "candlelit_waxwood";

    public static final DeferredHolder<EntityType<?>, EntityType<WickMouse>> WICK_MOUSE = Wild.animal(LAND, "wick_mouse", WickMouse::new, WickMouse::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.45F, 0.45F).eyeHeight(0.3F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheSnuffer>> THE_SNUFFER = Wild.monster(LAND, "the_snuffer", TheSnuffer::new, TheSnuffer::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.6F).eyeHeight(1.9F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SnufferBell>> SNUFFER_BELL = Wild.thing("snuffer_bell", SnufferBell::new,
        b -> b.sized(1.5F, 2.4F).clientTrackingRange(8).updateInterval(1).fireImmune().noSave());

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = mouse("sniff"), LIGHT = mouse("light"), MISS = mouse("miss"), WARM = mouse("warm"), SINGE = mouse("singe"), CHASE = mouse("chase"), PUFF = mouse("puff"), OUT = mouse("out");
    static final DeferredHolder<SoundEvent, SoundEvent> RAISE = snuffer("raise"), SNUFF = snuffer("snuff"), FLING = snuffer("fling"), HOVER = snuffer("hover"), CLAP = snuffer("clap"), KNOCK = snuffer("knock"), SCRAPE = snuffer("scrape"),
        LIFT = snuffer("lift"), RECOIL = snuffer("recoil"), RELIGHT = snuffer("relight"), GROW = snuffer("grow"), SWISH = snuffer("swish");

    private WaxwoodLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> mouse(String what) { return Wild.sound("entity.wick_mouse." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> snuffer(String what) { return Wild.sound("entity.the_snuffer." + what); }

    /** Everything is registered when this class is loaded, in its static fields. What is left are the lights: who puts them out has to see to it that they burn again. */
    public static void load() { Snuffed.install(NeoForge.EVENT_BUS); }
}

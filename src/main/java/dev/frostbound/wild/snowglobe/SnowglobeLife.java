package dev.frostbound.wild.snowglobe;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of snowglobe_terraces. */
public final class SnowglobeLife {
    static final String LAND = "snowglobe_terraces";

    /** Near a spring, where they have something to do; now and then one of them is on its way to another. */
    public static final DeferredHolder<EntityType<?>, EntityType<SnowMacaque>> SNOW_MACAQUE = Wild.animal(LAND, "snow_macaque", SnowMacaque::new, SnowMacaque::traits, 2, 4,
        (type, level, reason, pos, random) -> random.nextInt(40) == 0 || !SnowMacaque.water(level, pos, 12, 1).isEmpty(), b -> b.sized(0.6F, 1.15F).eyeHeight(1.0F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Globebearer>> GLOBEBEARER = Wild.monster(LAND, "globebearer", Globebearer::new, Globebearer::traits, Wild.atNight(),
        b -> b.sized(0.9F, 2.1F).eyeHeight(1.35F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowGlobe>> SNOW_GLOBE = Wild.thing("snow_globe", SnowGlobe::new, b -> b.sized(2.7F, 2.6F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune());

    public static final DeferredItem<BathTowel> BATH_TOWEL = Wild.item("bath_towel", p -> new BathTowel(p.durability(24)));
    public static final DeferredItem<PortersGlobe> PORTERS_GLOBE = Wild.item("porters_globe", p -> new PortersGlobe(p.stacksTo(1)));

    static final DeferredHolder<SoundEvent, SoundEvent> FOLD = macaque("fold"), DIP = macaque("dip"), IN = macaque("in"), SIGH = macaque("sigh"), STEAL = macaque("steal"), HUH = macaque("huh"), THROW_BALL = macaque("throw"), SMACK = macaque("smack"),
        SHAKE = macaque("shake"), HOIST = bearer("hoist"), THROW = bearer("throw"), GLOBE_SHAKE = bearer("shake"), GROW = bearer("grow"), STEP = bearer("step"), GLOBE_LAND = Wild.sound("entity.snow_globe.land"),
        GLOBE_CRACK = Wild.sound("entity.snow_globe.crack"), GLOBE_SHATTER = Wild.sound("entity.snow_globe.shatter");

    private SnowglobeLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> macaque(String what) { return Wild.sound("entity.snow_macaque." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> bearer(String what) { return Wild.sound("entity.globebearer." + what); }

    /** Everything is registered when this class is loaded, in its static fields. */
    public static void load() { NeoForge.EVENT_BUS.addListener(PortersGlobe::hides); }
}

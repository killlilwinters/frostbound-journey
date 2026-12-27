package dev.frostbound.wild.marshmallow;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of marshmallow_snowdrifts. */
public final class MarshmallowLife {
    static final String LAND = "marshmallow_snowdrifts";

    public static final DeferredHolder<EntityType<?>, EntityType<MallowBear>> MALLOW_BEAR = Wild.animal(LAND, "mallow_bear", MallowBear::new, MallowBear::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(1.4F, 1.4F).eyeHeight(1.1F).clientTrackingRange(10));
    static final DeferredHolder<SoundEvent, SoundEvent> SIT_DOWN = bear("sit"), STICK = bear("stick"), SQUISH = bear("squish"), SIZZLE = bear("sizzle"), CATCH = bear("catch"), BLOW = bear("blow"), OUT = bear("out"),
        CHEW = bear("chew"), OFFER_SOUND = bear("offer");

    public static final DeferredHolder<EntityType<?>, EntityType<TallTale>> TALL_TALE = Wild.monster(LAND, "tall_tale", TallTale::new, TallTale::traits, Wild.atNight(),
        b -> b.sized(0.8F, 1.35F).eyeHeight(1.15F).clientTrackingRange(10));
    static final DeferredHolder<EntityType<?>, EntityType<LongArms>> LONG_ARMS = Wild.thing("long_arms", LongArms::new, b -> b.sized(0.6F, 0.2F).clientTrackingRange(10).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> LONGER = tale("longer"), SHORTER = tale("shorter"), SWAT = tale("swat"), LAY = tale("lay"), CREEP = tale("creep"), GRAB = tale("grab"), DARK = tale("dark"),
        BURNT = tale("burnt");

    private MarshmallowLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> bear(String what) { return Wild.sound("entity.mallow_bear." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> tale(String what) { return Wild.sound("entity.tall_tale." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

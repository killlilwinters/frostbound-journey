package dev.frostbound.wild.apothecary;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of apothecary_greenhouse_bog. */
public final class ApothecaryLife {
    static final String LAND = "apothecary_greenhouse_bog";

    /** Where the three herbs grow; now and then one is on its way from one bed to another. */
    public static final DeferredHolder<EntityType<?>, EntityType<TonicToad>> TONIC_TOAD = Wild.animal(LAND, "tonic_toad", TonicToad::new, TonicToad::traits, 1, 2,
        (type, level, reason, pos, random) -> random.nextInt(40) == 0 || !TonicToad.herbs(level, pos, 6, 1).isEmpty(), b -> b.sized(0.85F, 0.8F).eyeHeight(0.55F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<BogDistiller>> BOG_DISTILLER = Wild.monster(LAND, "bog_distiller", BogDistiller::new, BogDistiller::traits, Wild.atNight(),
        b -> b.sized(0.95F, 1.95F).eyeHeight(1.6F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<BogDraught>> BOG_DRAUGHT = Wild.thing("bog_draught", BogDraught::new, b -> b.sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune());

    public static final DeferredItem<HoneyDrops> HONEY_DROPS = Wild.item("honey_drops", p -> new HoneyDrops(p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().build())));

    static final DeferredHolder<SoundEvent, SoundEvent> LICK = toad("lick"), CHEW = toad("chew"), SWALLOW = toad("swallow"), CONSIDER = toad("consider"), SWELL = toad("swell"), BURP = toad("burp"), ROOF = toad("roof"), HICCUP = toad("hiccup"),
        TAP = still("tap"), THROW = still("throw"), SPLASH = still("splash"), FIZZ = still("fizz"), BURST = still("burst"), DRAW = still("draw"), DRINK = still("drink"), CRACK = still("crack"), SPILL = still("spill"), BOIL = still("boil"),
        STEP = still("step");

    private ApothecaryLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> toad(String what) { return Wild.sound("entity.tonic_toad." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> still(String what) { return Wild.sound("entity.bog_distiller." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

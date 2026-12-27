package dev.frostbound.wild.chocolate;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of chocolate_river_valley. */
public final class ChocolateLife {
    static final String LAND = "chocolate_river_valley";

    public static final DeferredHolder<EntityType<?>, EntityType<TrufflePig>> TRUFFLE_PIG = Wild.animal(LAND, "truffle_pig", TrufflePig::new, TrufflePig::traits, 1, 3, Wild.anywhere(),
        b -> b.sized(0.9F, 0.95F).eyeHeight(0.75F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheUnset>> THE_UNSET = Wild.monster(LAND, "the_unset", TheUnset::new, TheUnset::traits, Wild.atNight(),
        b -> b.sized(0.95F, 1.95F).eyeHeight(1.5F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<ChocolateCast>> CHOCOLATE_CAST = Wild.thing("chocolate_cast", ChocolateCast::new, b -> b.sized(0.85F, 0.55F).clientTrackingRange(8).updateInterval(2).noSave());

    public static final DeferredItem<Item> SNOW_TRUFFLE = Wild.item("snow_truffle", p -> new Item(p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.7F).build())));

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = pig("sniff"), DIG = pig("dig"), FIND = pig("find"), ROLL = pig("roll"), STRAIN = pig("strain"), GRUNT = pig("grunt"), CRACK = pig("crack"), EAT = pig("eat"),
        ROBBED = pig("robbed");
    static final DeferredHolder<SoundEvent, SoundEvent> SINK = unset("sink"), FLOW = unset("flow"), SPREAD = unset("spread"), SET = unset("set"), RISE = unset("rise"), CHIP = unset("chip"), RAISE = unset("raise"), SMASH = unset("smash"),
        SLAP = unset("slap"), MELT = unset("melt"), CRUMBLE = unset("crumble"), STEP = unset("step");

    private ChocolateLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> pig(String what) { return Wild.sound("entity.truffle_pig." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> unset(String what) { return Wild.sound("entity.the_unset." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

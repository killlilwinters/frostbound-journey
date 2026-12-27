package dev.frostbound.wild.train;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of toy_train_alpine_pass. */
public final class TrainLife {
    static final String LAND = "toy_train_alpine_pass";

    public static final DeferredHolder<EntityType<?>, EntityType<KegDog>> KEG_DOG = Wild.animal(LAND, "keg_dog", KegDog::new, KegDog::traits, 1, 1, Wild.anywhere(),
        b -> b.sized(1.1F, 1.35F).eyeHeight(1.2F).clientTrackingRange(10));
    static final DeferredHolder<SoundEvent, SoundEvent> BARK = dog("bark"), SNIFF = dog("sniff"), DIG = dog("dig"), FIND = dog("find"), SNEEZE = dog("sneeze"), LIE = dog("lie"), POUR = dog("pour"), PROUD = dog("proud");
    public static final DeferredItem<Item> THE_RIGHT_SKI = Wild.item("the_right_ski", p -> new Item(p.stacksTo(1)));
    public static final DeferredItem<Item> HALF_A_SANDWICH = Wild.item("half_a_sandwich", p -> new Item(p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));

    public static final DeferredHolder<EntityType<?>, EntityType<TheSwitchman>> THE_SWITCHMAN = Wild.monster(LAND, "the_switchman", TheSwitchman::new, TheSwitchman::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.15F).eyeHeight(1.75F).clientTrackingRange(10));
    static final DeferredHolder<EntityType<?>, EntityType<SwitchLever>> SWITCH_LEVER = Wild.thing("switch_lever", SwitchLever::new, b -> b.sized(0.6F, 2.1F).clientTrackingRange(10).noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<IceTrack>> ICE_TRACK = Wild.thing("ice_track", IceTrack::new, b -> b.sized(0.6F, 0.2F).clientTrackingRange(10).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<PaleTrain>> PALE_ENGINE = Wild.thing("pale_engine", PaleTrain::new, b -> b.sized(1, 1.6F).clientTrackingRange(10).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<PaleTrain>> PALE_WAGON = Wild.thing("pale_wagon", PaleTrain::new, b -> b.sized(1, 1.3F).clientTrackingRange(10).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> SWING = man("swing"), PLANT = man("plant"), RAILS = man("rails"), STUCK = man("stuck"), WHISTLE = man("whistle"), TRAIN = man("train"), HORN = man("horn"), THROWN = man("thrown"),
        HIT = man("hit"), GONE = man("gone"), STEP = man("step"), LANTERN = man("lantern");

    private TrainLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> dog(String what) { return Wild.sound("entity.keg_dog." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> man(String what) { return Wild.sound("entity.the_switchman." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

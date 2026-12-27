package dev.frostbound.wild.fjord;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of frozen_lantern_fjord. */
public final class FjordLife {
    static final String LAND = "frozen_lantern_fjord";

    /** Three at least: one to perform, one to clap, and one to clap too late. */
    public static final DeferredHolder<EntityType<?>, EntityType<BosunSeal>> BOSUN_SEAL = Wild.animal(LAND, "bosun_seal", BosunSeal::new, BosunSeal::traits, 3, 5, Wild.anywhere(),
        b -> b.sized(0.95F, 0.85F).eyeHeight(0.7F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> PIPE = Wild.sound("entity.bosun_seal.pipe"), DIG = Wild.sound("entity.bosun_seal.dig"), TOSS = Wild.sound("entity.bosun_seal.toss"), CATCH = Wild.sound("entity.bosun_seal.catch"),
        CLAP = Wild.sound("entity.bosun_seal.clap"), SMASH = Wild.sound("entity.bosun_seal.smash"), WHIMPER = Wild.sound("entity.bosun_seal.whimper"), GALUMPH = Wild.sound("entity.bosun_seal.galumph");
    public static final DeferredItem<Item> GLASS_FLOAT = Wild.item("glass_float", Item::new);

    public static final DeferredHolder<EntityType<?>, EntityType<Figurehead>> THE_FIGUREHEAD = Wild.monster(LAND, "the_figurehead", Figurehead::new, Figurehead::traits, Wild.atNight(),
        b -> b.sized(0.95F, 2.4F).eyeHeight(1.75F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<Breaker>> BREAKER = Wild.thing("breaker", Breaker::new, b -> b.sized(1, 1.6F).clientTrackingRange(8).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> SONG = Wild.sound("entity.the_figurehead.song"), HEEL = Wild.sound("entity.the_figurehead.heel"), WAVE = Wild.sound("entity.the_figurehead.wave"),
        WASH = Wild.sound("entity.the_figurehead.wash"), RAM = Wild.sound("entity.the_figurehead.ram"), AGROUND = Wild.sound("entity.the_figurehead.aground"), SILENCE = Wild.sound("entity.the_figurehead.silence"),
        GLIDE = Wild.sound("entity.the_figurehead.glide");

    private FjordLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

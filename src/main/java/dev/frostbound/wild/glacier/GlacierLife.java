package dev.frostbound.wild.glacier;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of aurora_glacier. */
public final class GlacierLife {
    static final String LAND = "aurora_glacier";

    /** Three at least: with two of them there is nobody to be polite in between. */
    public static final DeferredHolder<EntityType<?>, EntityType<TobogganPenguin>> TOBOGGAN_PENGUIN = Wild.animal(LAND, "toboggan_penguin", TobogganPenguin::new, TobogganPenguin::traits, 3, 5, Wild.anywhere(),
        b -> b.sized(0.5F, 0.88F).eyeHeight(0.75F).clientTrackingRange(8).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> BOW = Wild.sound("entity.toboggan_penguin.bow"), SHOVE = Wild.sound("entity.toboggan_penguin.shove"), FLOP = Wild.sound("entity.toboggan_penguin.flop"),
        SLIDE = Wild.sound("entity.toboggan_penguin.slide"), BUMP = Wild.sound("entity.toboggan_penguin.bump"), WADDLE = Wild.sound("entity.toboggan_penguin.waddle");

    /** By day as well: it stands among the others, and there it makes no difference. */
    public static final DeferredHolder<EntityType<?>, EntityType<Serac>> SERAC = Wild.monster(LAND, "serac", Serac::new, Serac::traits, Wild.anytime(),
        b -> b.sized(0.9F, 3.05F).eyeHeight(0.6F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<Growler>> GROWLER = Wild.thing("growler", Growler::new, b -> b.sized(0.75F, 0.75F).clientTrackingRange(8).updateInterval(1).noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<GlacierCrack>> GLACIER_CRACK = Wild.thing("glacier_crack", GlacierCrack::new, b -> b.sized(0.5F, 0.1F).clientTrackingRange(8).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> GROAN = Wild.sound("entity.serac.groan"), CRACK = Wild.sound("entity.serac.crack"), FALL = Wild.sound("entity.serac.fall"), CRASH = Wild.sound("entity.serac.crash"),
        GLIDE = Wild.sound("entity.serac.glide"), KNOCK = Wild.sound("entity.serac.knock"), BURST = Wild.sound("entity.serac.burst"), STACK = Wild.sound("entity.serac.stack"), GRIND = Wild.sound("entity.serac.grind");

    private GlacierLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

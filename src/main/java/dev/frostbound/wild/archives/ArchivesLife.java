package dev.frostbound.wild.archives;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of sunken_frost_archives. */
public final class ArchivesLife {
    static final String LAND = "sunken_frost_archives";

    public static final DeferredHolder<EntityType<?>, EntityType<Bookworm>> BOOKWORM = Wild.animal(LAND, "bookworm", Bookworm::new, Bookworm::traits, 1, 1, Wild.anywhere(),
        b -> b.sized(0.7F, 0.5F).eyeHeight(0.32F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheOverdue>> THE_OVERDUE = Wild.monster(LAND, "the_overdue", TheOverdue::new, TheOverdue::traits, Wild.atNight(),
        b -> b.sized(0.8F, 2.25F).eyeHeight(1.85F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<WrittenWord>> WRITTEN_WORD = Wild.thing("written_word", WrittenWord::new,
        b -> b.sized(2.4F, 1).clientTrackingRange(8).updateInterval(2).fireImmune().noSave());

    static final DeferredHolder<SoundEvent, SoundEvent> HUM = worm("hum"), PULL = worm("pull"), OPEN = worm("open"), BITE = worm("bite"), PUT = worm("put"), HICCUP = worm("hiccup"), LETTER = worm("letter"), ADJUST = worm("adjust");
    static final DeferredHolder<SoundEvent, SoundEvent> DIP = clerk("dip"), SCRATCH = clerk("scratch"), KNEEL = clerk("kneel"), STILL = clerk("still"), RUN = clerk("run"), TICK = clerk("tick"), OBEYED = clerk("obeyed"), STAMP = clerk("stamp"),
        FINED = clerk("fined"), BURST = clerk("burst"), BLOT = clerk("blot"), RETURNED = clerk("returned"), CLOSED = clerk("closed"), SLIDE = clerk("slide"), HOPES = clerk("hopes"), THUD = clerk("thud");

    private ArchivesLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> worm(String what) { return Wild.sound("entity.bookworm." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> clerk(String what) { return Wild.sound("entity.the_overdue." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

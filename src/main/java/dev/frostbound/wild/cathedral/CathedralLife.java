package dev.frostbound.wild.cathedral;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of stained_glass_cathedral_glade. */
public final class CathedralLife {
    static final String LAND = "stained_glass_cathedral_glade";

    /** Four of them make a window. */
    public static final DeferredHolder<EntityType<?>, EntityType<RoseWindowMoth>> ROSE_WINDOW_MOTH = Wild.animal(LAND, "rose_window_moth", RoseWindowMoth::new, RoseWindowMoth::traits, 4, 5, Wild.anywhere(),
        b -> b.sized(0.7F, 0.5F).eyeHeight(0.3F).clientTrackingRange(8).updateInterval(2));
    /** By day as well: it is hard to tell from what it sits on. */
    public static final DeferredHolder<EntityType<?>, EntityType<Downspout>> DOWNSPOUT = Wild.monster(LAND, "downspout", Downspout::new, Downspout::traits, Wild.anytime(),
        b -> b.sized(0.95F, 1.1F).eyeHeight(0.8F).clientTrackingRange(8).updateInterval(2));

    public static final DeferredItem<Item> GLASS_SCALE = Wild.item("glass_scale", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> FLAP = moth("flap"), CLICK = moth("click"), WRONG = moth("wrong"), SHINE = moth("shine"), CHORD = moth("chord"), SHIVER = moth("shiver"),
        DRIP = spout("drip"), WAKE = spout("wake"), SWELL = spout("swell"), GULP = spout("gulp"), JET = spout("jet"), WALL = spout("wall"), FLUSH = spout("flush"), CHOKE = spout("choke"), FREE = spout("free"), LEAP = spout("leap"),
        LAND_HARD = spout("land"), STEP = spout("step"), MELT = spout("melt");

    private CathedralLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> moth(String what) { return Wild.sound("entity.rose_window_moth." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> spout(String what) { return Wild.sound("entity.downspout." + what); }

    /** Everything is registered when this class is loaded, in its static fields. What is left is the ice, which melts whether the one who spat it is still there or not. */
    public static void load() { NeoForge.EVENT_BUS.addListener(Gutter::tick); }
}

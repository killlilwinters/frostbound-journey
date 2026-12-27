package dev.frostbound.wild.caramel;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of glass_pipe_caramel_gorge. */
public final class CaramelLife {
    static final String LAND = "glass_pipe_caramel_gorge";

    /** Near a pipe they can get into, and never fewer than two: one of them always gets stuck. */
    public static final DeferredHolder<EntityType<?>, EntityType<PipeFerret>> PIPE_FERRET = Wild.animal(LAND, "pipe_ferret", PipeFerret::new, PipeFerret::traits, 2, 3,
        (type, level, reason, pos, random) -> random.nextInt(40) == 0 || !PipeWays.hatches(level, pos, 8, 1).isEmpty(), b -> b.sized(0.5F, 0.5F).eyeHeight(0.4F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<TheFitter>> THE_FITTER = Wild.monster(LAND, "the_fitter", TheFitter::new, TheFitter::traits, Wild.atNight(),
        b -> b.sized(0.85F, 2.1F).eyeHeight(1.75F).clientTrackingRange(8));

    public static final DeferredItem<Item> PRESSURE_GAUGE = Wild.item("pressure_gauge", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = ferret("sniff"), HATCH = ferret("hatch"), SQUEEZE = ferret("squeeze"), STUCK = ferret("stuck"), KICK = ferret("kick"), TUG = ferret("tug"), POP = ferret("pop"), THUMP = ferret("thump"),
        SHAKE = ferret("shake"), RUN = ferret("run"), OUT = ferret("out"), LICK = ferret("lick"), SIGH = ferret("sigh"), STEP = fitter("step"), SWING = fitter("swing"), WHISTLE = fitter("whistle"), STRAIN = fitter("strain"), BURST = fitter("burst"),
        VALVE = fitter("valve"), FALL = fitter("fall"), FILL = fitter("fill");

    private CaramelLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> ferret(String what) { return Wild.sound("entity.pipe_ferret." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> fitter(String what) { return Wild.sound("entity.the_fitter." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

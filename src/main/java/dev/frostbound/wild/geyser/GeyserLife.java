package dev.frostbound.wild.geyser;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of peppermint_geyser_springs. */
public final class GeyserLife {
    static final String LAND = "peppermint_geyser_springs";

    /** Where there is a vent; now and then one of them is looking for a better one. */
    public static final DeferredHolder<EntityType<?>, EntityType<GeyserOtter>> GEYSER_OTTER = Wild.animal(LAND, "geyser_otter", GeyserOtter::new, GeyserOtter::traits, 1, 3,
        (type, level, reason, pos, random) -> random.nextInt(40) == 0 || !Vents.near(level, pos, 9, 1).isEmpty(), b -> b.sized(0.7F, 0.5F).eyeHeight(0.4F).clientTrackingRange(10).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<Encruster>> ENCRUSTER = Wild.monster(LAND, "encruster", Encruster::new, Encruster::traits, Wild.atNight(),
        b -> b.sized(0.9F, 1.9F).eyeHeight(1.35F).clientTrackingRange(8));

    public static final DeferredItem<PolishedPebble> POLISHED_PEBBLE = Wild.item("polished_pebble", p -> new PolishedPebble(p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).alwaysEdible().build())));
    public static final DeferredItem<Item> SEED_STRING = Wild.item("seed_string", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = otter("sniff"), TAP = otter("tap"), WHEE = otter("whee"), SPLASH = otter("splash"), THUMP = otter("thump"), SHAKEN = otter("shake"),
        WIND = it("wind"), CAST = it("cast"), GROW = it("grow"), CRACKLE = it("crackle"), BURST = it("burst"), OFF = it("off"), MELT = it("melt"), STEP = it("step");

    private GeyserLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> otter(String what) { return Wild.sound("entity.geyser_otter." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> it(String what) { return Wild.sound("entity.encruster." + what); }

    /** Everything is registered when this class is loaded, in its static fields. What grows on people has a class that registers itself ({@link Crust}). */
    public static void load() {}
}

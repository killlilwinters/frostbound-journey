package dev.frostbound.wild.ornament;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of shattered_ornament_peaks. */
public final class OrnamentLife {
    static final String LAND = "shattered_ornament_peaks";

    /** Two at least: one alone has nobody to swap with. */
    public static final DeferredHolder<EntityType<?>, EntityType<BaubleHermit>> BAUBLE_HERMIT = Wild.animal(LAND, "bauble_hermit", BaubleHermit::new, BaubleHermit::traits, 2, 3, Wild.anywhere(),
        b -> b.sized(0.7F, 0.75F).eyeHeight(0.6F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<HermitBauble>> HERMIT_BAUBLE = Wild.thing("hermit_bauble", HermitBauble::new, b -> b.sized(0.6F, 0.7F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheShattered>> THE_SHATTERED = Wild.monster(LAND, "the_shattered", TheShattered::new, TheShattered::traits, Wild.atNight(),
        b -> b.sized(0.7F, 2.1F).eyeHeight(1.8F).clientTrackingRange(8));

    public static final DeferredItem<Item> CRAB_CLAW = Wild.item("crab_claw", p -> new Item(p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build())));
    public static final DeferredItem<Item> COOKED_CRAB_CLAW = Wild.item("cooked_crab_claw", p -> new Item(p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));
    public static final DeferredItem<GlaziersCutter> GLAZIERS_CUTTER = Wild.item("glaziers_cutter", p -> new GlaziersCutter(p.durability(196)));

    static final DeferredHolder<SoundEvent, SoundEvent> RING = Wild.sound("entity.bauble_hermit.ring"), POP = Wild.sound("entity.bauble_hermit.pop"), TUG = Wild.sound("entity.bauble_hermit.tug"),
        SCUTTLE = Wild.sound("entity.bauble_hermit.scuttle"), CRACK = Wild.sound("entity.the_shattered.crack"), SHATTER = Wild.sound("entity.the_shattered.shatter"), THROUGH = Wild.sound("entity.the_shattered.through"),
        STEP = Wild.sound("entity.the_shattered.step"), CUT = Wild.sound("entity.the_shattered.cut");

    private OrnamentLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

package dev.frostbound.wild.crystal;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of solstice_crystal_caverns. */
public final class CrystalLife {
    static final String LAND = "solstice_crystal_caverns";

    /** Not above the caves, where a player on their way down may be standing. */
    public static final DeferredHolder<EntityType<?>, EntityType<GeodeTortoise>> GEODE_TORTOISE = Wild.animal(LAND, "geode_tortoise", GeodeTortoise::new, GeodeTortoise::traits, 1, 2,
        (type, level, reason, pos, random) -> !level.canSeeSky(pos), b -> b.sized(0.95F, 0.8F).eyeHeight(0.4F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Prism>> PRISM = Wild.monster(LAND, "prism", Prism::new, Prism::traits, Wild.below(), b -> b.sized(0.9F, 1.75F).eyeHeight(1.1F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<PrismFacet>> PRISM_FACET = Wild.thing("prism_facet", PrismFacet::new, b -> b.sized(0.6F, 0.9F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<PrismRay>> PRISM_RAY = Wild.thing("prism_ray", PrismRay::new, b -> b.sized(0.1F, 0.1F).clientTrackingRange(8));

    public static final DeferredItem<Item> CHANDELIER_LENS = Wild.item("chandelier_lens", Item::new);

    static final DeferredHolder<SoundEvent, SoundEvent> CREAK = Wild.sound("entity.geode_tortoise.creak"), GLITTER = Wild.sound("entity.geode_tortoise.glitter"), CLAP = Wild.sound("entity.geode_tortoise.clap"),
        SLIDE = Wild.sound("entity.geode_tortoise.slide"), FOCUS = Wild.sound("entity.prism.focus"), BEAM = Wild.sound("entity.prism.beam"), TURN = Wild.sound("entity.prism.turn"), FAIL = Wild.sound("entity.prism.fail");

    private CrystalLife() {}

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

package dev.frostbound.wild.tinsel;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of starlight_tinsel_canopy. */
public final class TinselLife {
    static final String LAND = "starlight_tinsel_canopy";

    public static final DeferredHolder<EntityType<?>, EntityType<LanternSquirrel>> LANTERN_SQUIRREL = Wild.animal(LAND, "lantern_squirrel", LanternSquirrel::new, LanternSquirrel::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.45F, 0.6F).eyeHeight(0.45F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Garland>> GARLAND = Wild.monster(LAND, "garland", Garland::new, Garland::traits, Garland::where,
        b -> b.sized(0.7F, 2.5F).eyeHeight(0.8F).clientTrackingRange(8).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> CLIMB = Wild.sound("entity.lantern_squirrel.climb"), EAT = Wild.sound("entity.lantern_squirrel.eat"), LIGHT = Wild.sound("entity.lantern_squirrel.light"),
        HICCUP = Wild.sound("entity.lantern_squirrel.hiccup"), GATHER = Wild.sound("entity.garland.gather"), WHIP = Wild.sound("entity.garland.whip"), CATCH = Wild.sound("entity.garland.catch"), LOSE = Wild.sound("entity.garland.lose"),
        CUT = Wild.sound("entity.garland.cut");

    private TinselLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left are those who hang from a garland. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener((EntityEvent.Size event) -> {                                               // their eyes are where their feet would be
            if (event.getEntity().getVehicle() instanceof Garland) event.setNewSize(event.getNewSize().withEyeHeight(0.3F));
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent event) -> {
            if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof Garland garland && garland.holdsTight(event.getEntityMounting())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {                               // nobody takes it home with them: the game saves whatever one rides on
            if (event.getEntity().getVehicle() instanceof Garland garland) garland.letGo();
        });
    }
}

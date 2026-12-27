package dev.frostbound.wild.patchwork;

import dev.frostbound.tale.TaleItems;
import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of patchwork_downs. */
public final class PatchworkLife {
    static final String LAND = "patchwork_downs";

    public static final DeferredHolder<EntityType<?>, EntityType<PatchworkLamb>> PATCHWORK_LAMB = Wild.animal(LAND, "patchwork_lamb", PatchworkLamb::new, PatchworkLamb::traits, 1, 3, Wild.anywhere(),
        b -> b.sized(0.7F, 0.95F).eyeHeight(0.75F).clientTrackingRange(8).updateInterval(2));
    static final DeferredHolder<SoundEvent, SoundEvent> SNAG = Wild.sound("entity.patchwork_lamb.snag"), UNRAVEL = Wild.sound("entity.patchwork_lamb.unravel"), NOTICE = Wild.sound("entity.patchwork_lamb.notice"),
        WIND = Wild.sound("entity.patchwork_lamb.wind"), SHAKE = Wild.sound("entity.patchwork_lamb.shake"), MEND = Wild.sound("entity.patchwork_lamb.mend");

    public static final DeferredHolder<EntityType<?>, EntityType<Coverlet>> COVERLET = Wild.monster(LAND, "coverlet", Coverlet::new, Coverlet::traits, Wild.anytime(),
        b -> b.sized(0.9F, 0.8F).eyeHeight(0.5F).clientTrackingRange(8));
    static final DeferredHolder<SoundEvent, SoundEvent> TENSE = Wild.sound("entity.coverlet.tense"), THROW = Wild.sound("entity.coverlet.throw"), FOLD = Wild.sound("entity.coverlet.fold"),
        LIMP = Wild.sound("entity.coverlet.limp"), SPREAD = Wild.sound("entity.coverlet.spread"), BUMP = Wild.sound("entity.coverlet.bump"), CUT = Wild.sound("entity.coverlet.cut");

    private PatchworkLife() {}

    static Item yarn() { return TaleItems.THERMAL_KNIT_YARN.get(); }

    /** Everything is registered when this class is loaded, in its static fields. What is left: nobody whom the blanket has thrown is hurt when they come down, and nobody gets up out of it or takes it home with them. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener(Falls::lands);
        NeoForge.EVENT_BUS.addListener((EntityMountEvent event) -> {
            if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof Coverlet blanket && blanket.holds(event.getEntityMounting())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> { if (event.getEntity().getVehicle() instanceof Coverlet blanket) blanket.letGo(); });
    }
}

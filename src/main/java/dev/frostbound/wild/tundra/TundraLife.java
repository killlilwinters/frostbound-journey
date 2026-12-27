package dev.frostbound.wild.tundra;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of gift_tundra. */
public final class TundraLife {
    static final String LAND = "gift_tundra";

    public static final DeferredHolder<EntityType<?>, EntityType<ParcelGoose>> PARCEL_GOOSE = Wild.animal(LAND, "parcel_goose", ParcelGoose::new, ParcelGoose::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.7F, 1.05F).eyeHeight(0.95F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<GooseParcel>> GOOSE_PARCEL = Wild.thing("goose_parcel", GooseParcel::new, b -> b.sized(0.55F, 0.5F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Sackbearer>> SACKBEARER = Wild.monster(LAND, "sackbearer", Sackbearer::new, Sackbearer::traits, Wild.atNight(),
        b -> b.sized(0.8F, 2.3F).eyeHeight(1.9F).clientTrackingRange(8));

    static final DeferredHolder<SoundEvent, SoundEvent> MUTTER = Wild.sound("entity.parcel_goose.mutter"), TREAD = Wild.sound("entity.parcel_goose.tread"), LAY = Wild.sound("entity.parcel_goose.lay"),
        PRIDE = Wild.sound("entity.parcel_goose.pride"), TUG = Wild.sound("entity.parcel_goose.tug"), HUFF = Wild.sound("entity.parcel_goose.huff"), UNWRAP = Wild.sound("entity.parcel_goose.unwrap"),
        UNTIE = Wild.sound("entity.sackbearer.untie"), CATCH = Wild.sound("entity.sackbearer.catch"), KICK = Wild.sound("entity.sackbearer.kick"), RIP = Wild.sound("entity.sackbearer.rip"),
        TIP = Wild.sound("entity.sackbearer.tip"), MISS = Wild.sound("entity.sackbearer.miss"), TAKE = Wild.sound("entity.sackbearer.take");

    private TundraLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left is who may get out of a sack, and when. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener((EntityMountEvent event) -> {
            if (event.isDismounting() && event.getEntityBeingMounted() instanceof Sackbearer bearer && bearer.keeps(event.getEntityMounting())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {                                 // before the player is saved: nobody comes back in a sack
            if (event.getEntity().getVehicle() instanceof Sackbearer bearer) bearer.letOut();
        });
    }
}

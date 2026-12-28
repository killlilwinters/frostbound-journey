package dev.frostbound.wild;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import org.jspecify.annotations.Nullable;

/**
 * Some of the monsters do not let those they carry simply get off: they cancel it. Whoever goes somewhere else altogether, by a pearl, a command or through a portal, gets off all the same. Else they would be held by
 * something that is not there.
 */
final class Grips {
    private static @Nullable Entity going;

    private Grips() {}

    static void install(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, false, EntityTeleportEvent.class, event -> free(event.getEntity()));
        gameBus.addListener(EventPriority.LOWEST, false, EntityTravelToDimensionEvent.class, event -> free(event.getEntity()));
        gameBus.addListener(EventPriority.LOWEST, true, EntityMountEvent.class, event -> { if (event.isDismounting() && event.getEntityMounting() == going) event.setCanceled(false); });
    }

    private static void free(Entity one) {
        if (one.level().isClientSide() || !(one.getVehicle() instanceof WildMonster)) return;
        going = one;
        one.stopRiding();
        going = null;
    }
}

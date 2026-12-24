package dev.frostbound.sweet;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** What every cart of a train has in common, whatever kind of cart it is. */
final class Trains {
    /** Carts that an engine moves. They do not move by themselves, or the two would pull at each other. Server thread only. */
    static final Set<Entity> COUPLED = Collections.newSetFromMap(new WeakHashMap<>());

    static void install(IEventBus bus) {
        // The presents of the trains in the mountains are not for whoever happens to stand on the bridge.
        bus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (event.getLevel().isClientSide() || !(event.getTarget() instanceof GiftMinecart) || !event.getTarget().entityTags().contains(FestiveLocomotive.TIMETABLE)) return;
            event.getEntity().sendOverlayMessage(Component.translatable("message.frostbound.train.not_yours"));
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        });
        bus.addListener((EntityTickEvent.Pre event) -> {
            if (COUPLED.isEmpty() || event.getEntity().level().isClientSide() || !COUPLED.contains(event.getEntity()) || event.getEntity() instanceof MinecartTNT powder && powder.isPrimed()) return; // a fuse burns down, chained or not
            event.setCanceled(true);
            event.getEntity().getPassengers().stream().filter(p -> p.isRemoved()).forEach(Entity::stopRiding);
        });
        // A train of the timetable is never kept. Should a part of one have been written down all the same, it stays away.
        bus.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity().entityTags().contains(FestiveLocomotive.TIMETABLE)) event.setCanceled(true);
        });
    }

    private Trains() {}
}

package dev.frostbound.wild.patchwork;

import dev.frostbound.wild.Blows;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Whoever has been thrown into the air, or no longer knows where they are going, does not come to grief by a fall. */
public final class Falls {
    /** For how long after it has let go of somebody, in ticks. */
    private static final int LONG = 100;
    private static final Map<UUID, Long> SPARED = new HashMap<>();

    private Falls() {}

    public static void spare(ServerLevel level, Entity who) {
        long now = level.getGameTime();
        if (SPARED.size() > 32) SPARED.values().removeIf(until -> until < now || until > now + 2 * LONG);
        SPARED.put(who.getUUID(), now + LONG);
        who.resetFallDistance();
    }

    /** A blow that pushes nobody anywhere: whoever is in the air already, or stands near an edge. */
    public static void hurt(ServerLevel level, Mob by, LivingEntity who, double times) {
        Vec3 goes = who.getDeltaMovement();
        boolean sync = who.needsSync;
        Blows.strike(level, by, who, times, who.position(), 0);
        who.setDeltaMovement(goes);
        who.needsSync = sync;
    }

    static void lands(LivingFallEvent event) {
        if (SPARED.isEmpty() || event.getEntity().level().isClientSide()) return;
        Long until = SPARED.get(event.getEntity().getUUID());
        long now = event.getEntity().level().getGameTime();
        if (until != null && now <= until && until <= now + LONG) event.setCanceled(true);
    }
}

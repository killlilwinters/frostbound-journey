package dev.frostbound.entity.projectile;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;

/** Whom a burst of ice or snow reaches: nobody who stands behind a wall, as with every explosion. */
public final class Bursts {
    /** @param from what bursts, at the place where it has struck */
    public static boolean reaches(Entity from, LivingEntity victim) {
        // a little way back along its flight: where it has struck is the surface of the wall itself
        Vec3 way = from.getDeltaMovement(), at = way.lengthSqr() < 1.0E-6 ? from.position() : from.position().subtract(way.normalize().scale(0.2));
        return ServerExplosion.getSeenPercent(at, victim) > 0;
    }

    private Bursts() {}
}

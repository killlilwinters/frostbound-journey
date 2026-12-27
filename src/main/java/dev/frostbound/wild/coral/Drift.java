package dev.frostbound.wild.coral;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** What is under somebody who is pulled or thrown about down here, and that no fall hurts them afterward. */
final class Drift {
    /** Who has been thrown lately, and until when. */
    private static final Map<UUID, Long> THROWN = new HashMap<>();

    private Drift() {}

    /** The top of the ground there, looked for from {@code up} blocks above {@code y} to {@code down} below it; NaN if there is none, or something one would not like to fall into. */
    static double floor(Level level, double x, double y, double z, int up, int down) {
        for (int dy = up; dy >= -down; dy--) {
            BlockPos p = BlockPos.containing(x, y + dy - 0.5, z);
            if (level.getFluidState(p).is(FluidTags.LAVA)) return Double.NaN;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty()) return p.getY() + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    /** Is there ground, no deeper than three blocks, all the way? */
    static boolean safe(Level level, Vec3 from, Vec3 way, double far) {
        Vec3 flat = way.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1.0E-6) return !Double.isNaN(floor(level, from.x, from.y, from.z, 1, 3));
        flat = flat.normalize();
        for (double d = 0.5; d <= far; d += 0.5) if (Double.isNaN(floor(level, from.x + flat.x * d, from.y, from.z + flat.z * d, 1, 3))) return false;
        return true;
    }

    static void spare(ServerLevel level, Entity who) {
        long now = level.getGameTime();
        if (THROWN.size() > 32) THROWN.values().removeIf(until -> until < now || until > now + 200);
        THROWN.put(who.getUUID(), now + 100);
        who.resetFallDistance();
    }

    static void catchFall(LivingFallEvent event) {
        LivingEntity who = event.getEntity();
        if (THROWN.isEmpty() || who.level().isClientSide()) return;
        Long until = THROWN.get(who.getUUID());
        long now = who.level().getGameTime();
        if (until != null && now <= until && until <= now + 100) event.setCanceled(true);
    }
}

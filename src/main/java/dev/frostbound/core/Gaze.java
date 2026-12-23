package dev.frostbound.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Whether anybody is looking. Some things in this world only move when nobody is. */
public final class Gaze {
    /** @param half half the width of the field of view in degrees, @param reach how far eyes are good for */
    public static boolean on(ServerLevel level, Vec3 what, double reach, float half) {
        for (ServerPlayer player : level.players()) if (sees(player, what, reach, half)) return true;
        return false;
    }

    public static boolean sees(ServerPlayer player, Vec3 what, double reach, float half) {
        Vec3 to = what.subtract(player.getEyePosition());
        return player.isAlive() && !player.isSpectator() && to.lengthSqr() <= reach * reach && to.normalize().dot(player.getLookAngle()) > Mth.cos(half * Mth.DEG_TO_RAD);
    }

    private Gaze() {}
}

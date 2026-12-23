package dev.frostbound.survival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * How exposed an entity is to the open sky, shared by the server (warmth, blizzard spawns) and the client
 * (wind audio muffling, snow sheets, frost vignette). Spec section 7: "validated via sky-light and surrounding
 * solid-block check".
 */
public final class Exposure {
    private Exposure() {}

    /**
     * 1.0 under the open sky, around 0.5 under a roof that still lets the wind in (a porch, an open barn, a cave
     * mouth), 0.0 inside a closed room.
     */
    public static float of(Level level, Entity entity) {
        BlockPos eye = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        return of(level, eye);
    }

    public static float of(Level level, BlockPos eye) {
        if (!level.dimensionType().hasSkyLight()) return 0.0F;
        if (level.canSeeSky(eye)) return underGlass(level, eye) ? 0.0F : 1.0F;
        // Under cover: sky light that leaks in through doors and windows means the wind does too.
        int sky = level.getBrightness(LightLayer.SKY, eye);
        if (sky >= 14) return 0.75F;
        if (sky <= 7) return 0.0F;
        return (sky - 7) / 7.0F * 0.75F;
    }

    /** A roof of glass keeps no light out, but the wind it does: under one, and with walls on three sides at least, one is indoors. */
    private static boolean underGlass(Level level, BlockPos eye) {
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, eye.getX(), eye.getZ()) <= eye.getY() + 1) return false;
        int walls = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos.MutableBlockPos p = eye.mutable();
            for (int k = 0; k < 14; k++) {
                p.move(side);
                if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                    walls++;
                    break;
                }
            }
        }
        return walls >= 3;
    }

    public static boolean isOutdoors(Level level, Entity entity) {
        return of(level, entity) >= 0.75F;
    }
}

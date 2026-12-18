package dev.frostbound.survival;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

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
        if (level.canSeeSky(eye)) return 1.0F;
        // Under cover: sky light that leaks in through doors and windows means the wind does too.
        int sky = level.getBrightness(LightLayer.SKY, eye);
        if (sky >= 14) return 0.75F;
        if (sky <= 7) return 0.0F;
        return (sky - 7) / 7.0F * 0.75F;
    }

    public static boolean isOutdoors(Level level, Entity entity) {
        return of(level, entity) >= 0.75F;
    }
}

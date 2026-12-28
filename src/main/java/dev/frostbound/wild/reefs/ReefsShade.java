package dev.frostbound.wild.reefs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Where the shadow of a {@link Thunderray} falls: on the ground above it. The light comes from below, for whoever swims in a cloud. */
final class ReefsShade {
    /** So many columns to every side of it, and how far up the ground may be. */
    static final int WIDE = 5, HIGH = 14;
    static final float NONE = Float.NaN;

    private ReefsShade() {}

    /** Every other tick, on the client: the height of the ground above it in every column round it. */
    static void look(Thunderray ray) {
        int size = 2 * WIDE + 1;
        float[] out = new float[size * size];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x0 = ray.getBlockX() - WIDE, z0 = ray.getBlockZ() - WIDE, y0 = (int) Math.floor(ray.getY() + 0.4);
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) {
            float top = NONE;
            boolean solid = false;
            for (int y = y0; y <= y0 + HIGH; y++) {
                BlockState state = ray.level().getBlockState(p.set(x0 + x, y, z0 + z));
                boolean full = state.isCollisionShapeFullBlock(ray.level(), p);
                if (full) solid = true;
                else if (solid) {
                    top = y;
                    break;
                }
            }
            out[x * size + z] = top;
        }
        ray.ground = out;
        ray.groundX = x0;
        ray.groundZ = z0;
    }
}

package dev.frostbound.wild.tinsel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where one can stand in a forest, and what is in the way. */
public final class Footing {
    private Footing() {}

    /** Nothing here that one bumps into, and nothing that is wet: air, grass, a thin cover of snow. */
    public static boolean open(BlockGetter level, BlockPos p) { return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty(); }

    /** Firm ground below, and so many blocks of room above. */
    public static boolean stands(BlockGetter level, BlockPos p, int room) {
        for (int k = 0; k < room; k++) if (!open(level, p.above(k))) return false;
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
    }

    /** The place to stand on in this column that is nearest to the height of {@code p}, or null. */
    public static @Nullable BlockPos near(BlockGetter level, BlockPos p, int up, int down, int room) {
        for (int k = 0; k <= Math.max(up, down); k++) {
            if (k <= up && stands(level, p.above(k), room)) return p.above(k);
            if (k > 0 && k <= down && stands(level, p.below(k), room)) return p.below(k);
        }
        return null;
    }

    /** Can a thing get from here to there in a straight line? */
    public static boolean clear(Level level, Vec3 from, Vec3 to, Entity who) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }
}

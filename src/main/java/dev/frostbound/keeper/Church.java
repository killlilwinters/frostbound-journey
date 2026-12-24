package dev.frostbound.keeper;

import dev.frostbound.tale.world.Minster;
import dev.frostbound.tale.world.Sites;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The cathedral as the fight and the seal see it, in the building's own measure (tale/world/Dom): x to the south of the middle line, z from the west door (0) to the altar
 * (88), y from the floor.
 */
public record Church(Sites.Place place) {
    static final int ALTAR = 88, HALF = 53, TOWER_X = 16, TOWER_Z = 11, CROSSING = 65;
    /** Where the Spark hovers, and where the chains of light end. */
    public static final int SHRINE_Y = 4, ANCHOR_Y = 53;

    public static Optional<Church> of(ServerLevel level) {
        return Minster.place(level).map(Church::new);
    }

    /** A church for the tests, and for a keeper whom somebody has summoned elsewhere: he stands where he always stands in it. */
    public static Church round(BlockPos keeper) {
        BlockPos heart = keeper.relative(Direction.WEST, Seal.KEEPER_Z - HALF).below(3);
        return new Church(new Sites.Place(heart, Direction.WEST));
    }

    public BlockPos at(int x, int y, int z) {
        return place.at(x, HALF - z, y);
    }

    public Vec3 point(double x, double y, double z) {
        Direction side = place.front().getClockWise(), front = place.front();
        BlockPos h = place.heart();
        double v = HALF - z;
        return new Vec3(h.getX() + 0.5 + side.getStepX() * x + front.getStepX() * v, h.getY() + y, h.getZ() + 0.5 + side.getStepZ() * x + front.getStepZ() * v);
    }

    public double x(Vec3 p) {
        Direction side = place.front().getClockWise();
        return (p.x - place.heart().getX() - 0.5) * side.getStepX() + (p.z - place.heart().getZ() - 0.5) * side.getStepZ();
    }

    public double z(Vec3 p) {
        Direction front = place.front();
        return HALF - (p.x - place.heart().getX() - 0.5) * front.getStepX() - (p.z - place.heart().getZ() - 0.5) * front.getStepZ();
    }

    public double y(Vec3 p) {
        return p.y - place.heart().getY();
    }

    public BlockPos shrine() {
        return at(0, SHRINE_Y, ALTAR);
    }

    public BlockPos anchor(boolean southern) {
        return at(southern ? TOWER_X : -TOWER_X, ANCHOR_Y, TOWER_Z);
    }

    /** Between the west door and the altar wall, below the vault: where he keeps his congregation. */
    public boolean holds(Vec3 p) {
        double a = Math.abs(x(p)), z = z(p), y = y(p);
        return y > -2 && y < 32 && (a <= 14 && z >= 23 && z <= 101 || a <= 30 && Math.abs(z - CROSSING) <= 7);
    }

    public boolean onGrounds(Vec3 p, double margin) {
        double a = Math.abs(x(p)), z = z(p);
        return a <= 36 + margin && z >= -12 - margin && z <= 108 + margin;
    }

    public AABB hall() {
        return AABB.encapsulatingFullBlocks(at(-30, -1, 22), at(30, 32, 102));
    }

    public List<ServerPlayer> guests(ServerLevel level) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && holds(p.position())).toList();
    }

    public List<ServerPlayer> near(ServerLevel level, double radius) {
        Vec3 middle = point(0, 0, HALF);
        return level.players().stream().filter(p -> p.position().subtract(middle).horizontalDistance() <= radius).toList();
    }
}

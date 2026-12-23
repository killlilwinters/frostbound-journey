package dev.frostbound.tale.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;

/** For the camera and the tests: where the towns and abbeys are, and how to stand in them. */
public final class Sites {
    /** @param heart the middle, @param front the way the place faces */
    public record Place(BlockPos heart, Direction front) {
        /** {@code u} to the right of who comes in from the front, {@code v} toward the front. */
        public BlockPos at(int u, int v, int y) {
            Direction side = front.getClockWise();
            return new BlockPos(heart.getX() + side.getStepX() * u + front.getStepX() * v, heart.getY() + y, heart.getZ() + side.getStepZ() * u + front.getStepZ() * v);
        }
    }

    /** The nearest place of this kind round (x, z), looking up to {@code cells} cells away, or null. */
    public static Place find(WorldGenLevel level, String name, int x, int z, int cells) {
        if (name.equals("abbey")) {
            Settlement.Site only = Minster.site(level);
            return only == null ? null : new Place(only.heart(), only.front());
        }
        Settlement.Kind kind = switch (name) {
            case "harbor" -> Harbor.HARBOR;
            case "cove" -> Harbor.COVE;
            case "post" -> Hamlets.POST.kind;
            case "feast" -> Hamlets.FEAST.kind;
            case "baths" -> Hamlets.BATH_HOUSES.kind;
            case "guild" -> Hamlets.GUILD.kind;
            case "school" -> Outposts.MUSIC_SCHOOL.kind;
            case "quilters" -> Outposts.QUILT_GREEN.kind;
            case "scribes" -> Outposts.SCRIBES.kind;
            case "cure" -> Outposts.CURE.kind;
            case "watch" -> Outposts.WATCH.kind;
            default -> null;
        };
        if (kind == null) return null;
        Settlement.Site best = null;
        for (int cx = -cells; cx <= cells; cx++) for (int cz = -cells; cz <= cells; cz++) {
            Settlement.Site s = Settlement.near(level, kind, x + cx * kind.cell(), z + cz * kind.cell());
            if (s != null && (best == null || s.heart().distSqr(new BlockPos(x, s.heart().getY(), z)) < best.heart().distSqr(new BlockPos(x, best.heart().getY(), z)))) best = s;
        }
        return best == null ? null : new Place(best.heart(), best.front());
    }

    /** The cathedral whose clearing or village this place belongs to, or null. */
    public static Place abbey(WorldGenLevel level, BlockPos at) {
        Settlement.Site s = Abbey.near(level, at.getX(), at.getZ());
        return s == null ? null : new Place(s.heart(), s.front());
    }

    private Sites() {}
}

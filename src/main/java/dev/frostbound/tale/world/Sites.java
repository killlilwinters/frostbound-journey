package dev.frostbound.tale.world;

import java.util.List;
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
        Settlement.Kind kind = kind(name);
        if (kind == null) return null;
        Settlement.Site best = null;
        for (int cx = -cells; cx <= cells; cx++) for (int cz = -cells; cz <= cells; cz++) {
            Settlement.Site s = Settlement.near(level, kind, x + cx * kind.cell(), z + cz * kind.cell());
            if (s != null && (best == null || s.heart().distSqr(new BlockPos(x, s.heart().getY(), z)) < best.heart().distSqr(new BlockPos(x, best.heart().getY(), z)))) best = s;
        }
        return best == null ? null : new Place(best.heart(), best.front());
    }

    /** Every place of this kind in the cells round (x, z), for the map. */
    public static List<String> towns(WorldGenLevel level, String name, int x, int z, int cells) {
        Settlement.Kind kind = kind(name);
        java.util.Set<String> found = new java.util.LinkedHashSet<>();
        for (int cx = -cells; cx <= cells; cx++) for (int cz = -cells; cz <= cells; cz++) {
            Settlement.Site s = Settlement.near(level, kind, x + cx * kind.cell(), z + cz * kind.cell(), kind.cell());
            if (s != null) found.add(name + " " + s.heart().toShortString() + " facing " + s.front().getName() + " " + java.util.Arrays.toString(s.lie()));
        }
        return List.copyOf(found);
    }

    private static Settlement.Kind kind(String name) {
        return switch (name) {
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
            case "landing" -> Landing.TOWN.kind;
            case "valve" -> ValveNine.TOWN.kind;
            case "camp" -> Toastwood.TOWN.kind;
            case "halt" -> Trestle.TOWN.kind;
            case "gulch" -> AlmondGulch.TOWN.kind;
            case "arch" -> WaferArch.TOWN.kind;
            case "survey" -> Survey.TOWN.kind;
            case "glade" -> Glade.TOWN.kind;
            case "hollow" -> SpindleHollow.TOWN.kind;
            default -> null;
        };
    }

    /** The {@code n}th ruin of this kind round the cathedral, counted outward, on the level of the church. */
    public static Place ruin(WorldGenLevel level, String kind, int n) {
        Settlement.Site s = Minster.site(level);
        int[] q = s == null ? null : Parish.find(s, kind, n);
        return q == null ? null : new Place(s.at(q[0], q[1], s.heart().getY()), Direction.from2DDataValue(q[2]));
    }

    /** How many ruins there are round the cathedral. */
    public static int ruins(WorldGenLevel level) {
        Settlement.Site s = Minster.site(level);
        return s == null ? 0 : Parish.count(s);
    }

    /** Every ruin round the cathedral with its place in the world, from the church outward. */
    public static List<String> list(WorldGenLevel level) {
        Settlement.Site s = Minster.site(level);
        return s == null ? List.of() : Parish.list(s);
    }

    /** The cathedral whose clearing or village this place belongs to, or null. */
    public static Place abbey(WorldGenLevel level, BlockPos at) {
        Settlement.Site s = Abbey.near(level, at.getX(), at.getZ());
        return s == null ? null : new Place(s.heart(), s.front());
    }

    private Sites() {}
}

package dev.frostbound.tale.world;

import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.CottonCandyBlock;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.tale.StrandBlock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A cone of rolled paper that has grown: a pale stem that opens towards the top, and a cloud of spun sugar on it. The saplings grow into the same trees as those that stand in the rows. */
final class CottonTree {
    /** @param stem least and most blocks under the crown, @param wide the crown from the middle to the rim, @param high of the crown */
    enum Size {
        SMALL(3, 4, 1.9, 4), MIDDLE(5, 6, 2.6, 5), LARGE(6, 8, 3.4, 7), GREAT(9, 11, 5.4, 11);

        private final int least, most, high;
        private final double wide;

        Size(int least, int most, double wide, int high) {
            this.least = least;
            this.most = most;
            this.wide = wide;
            this.high = high;
        }
    }

    private CottonTree() {}

    /** What a planted cone becomes. */
    static boolean sprout(Brush b, Flavor flavor) {
        return grow(b, flavor, b.any(Size.SMALL, Size.MIDDLE, Size.MIDDLE, Size.LARGE));
    }

    private record Puff(double x, double y, double z, double r) {}

    /** {@code b.at()} is the ground below the stem. */
    static boolean grow(Brush b, Flavor flavor, Size size) {
        BlockPos foot = b.at();
        int stem = b.in(size.least, size.most), high = size.high + (size.high > 4 ? b.in(0, 1) : 0);
        for (int y = 1; y <= stem + high; y++) if (!free(b.get(foot.above(y)))) return false;
        double wide = size.wide + b.in(-2, 3) / 10.0;
        BlockState stalk = Cotton.PAPER_STEM.get().defaultBlockState();
        for (int y = 1; y <= stem + 1; y++) b.force(foot.above(y), stalk);
        b.footing(foot, 3, () -> stalk);
        // the paper opens like the cone it once was
        for (int y = stem - (size == Size.GREAT ? 3 : size == Size.SMALL ? 0 : 1); y <= stem; y++) {
            int open = size == Size.GREAT && y >= stem - 1 ? 2 : 1;
            for (int x = -open; x <= open; x++) for (int z = -open; z <= open; z++) if (Math.abs(x) + Math.abs(z) <= open + (open == 2 ? 1 : 0)) b.open(foot.offset(x, y, z), stalk);
        }
        if (size == Size.GREAT) for (int y = 1; y <= stem; y++) for (Direction d : Direction.Plane.HORIZONTAL) b.open(foot.above(y).relative(d), stalk);

        BlockState candy = Cotton.CANDY.get(flavor).get().defaultBlockState();
        cloud(b, foot.above(stem + 1), wide, high, b.turn(), p -> candy, flavor);
        litter(b, foot, flavor, size.wide + 1.2, 0.26);
        return true;
    }

    /** An egg that stands on its tip, and round it lumps where the threads have caught. {@code tip} is its lowest block. Without a {@code flavor} no threads hang from it. */
    static void cloud(Brush b, BlockPos tip, double wide, int high, double lean, Function<BlockPos, BlockState> color, @Nullable Flavor flavor) {
        boolean great = wide > 4.5;
        double x0 = tip.getX() + 0.5, y0 = tip.getY(), z0 = tip.getZ() + 0.5;
        List<Puff> puffs = new ArrayList<>();
        int many = great ? 9 : wide > 3 ? 5 : wide > 2.2 ? 4 : 3;
        for (int k = 0; k < many; k++) {
            double a = lean + k * Mth.TWO_PI * 0.382, up = (0.30 + 0.55 * k / many) * high, r = wide * (0.50 + b.in(0, 16) / 100.0);
            puffs.add(new Puff(x0 + Math.cos(a) * (wide - r * 0.62), y0 + up, z0 + Math.sin(a) * (wide - r * 0.62), r));
        }
        puffs.add(new Puff(x0 + Math.cos(lean) * wide * 0.2, y0 + high - wide * 0.45, z0 + Math.sin(lean) * wide * 0.2, wide * 0.55));
        Set<BlockPos> crown = new LinkedHashSet<>();
        int far = (int) Math.ceil(wide + 1);
        for (int y = 0; y <= high; y++) for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            BlockPos p = tip.offset(x, y, z);
            double t = (y + 0.5) / high, girth = 0.86 * wide * (t < 0.42 ? Mth.lerp(Math.sqrt(t / 0.42), 0.42, 1) : Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.42) / 0.60, 2))));
            boolean in = Math.hypot(x, z) <= girth;
            for (Puff o : puffs) in |= Math.pow(p.getX() + 0.5 - o.x, 2) + Math.pow(p.getY() + 0.5 - o.y, 2) + Math.pow(p.getZ() + 0.5 - o.z, 2) <= o.r * o.r;
            if (in) crown.add(p);
        }
        combed(crown);
        crown.removeIf(p -> !b.open(p, color.apply(p)));
        if (flavor != null) for (BlockPos p : crown) if (b.chance(great ? 0.24 : 0.15)) strand(b, p.below(), flavor, b.in(1, great ? 5 : 3));
    }

    /** Takes off what sticks out alone and fills what is hollow, so that the lumps run into one another. */
    private static void combed(Set<BlockPos> crown) {
        for (int pass = 0; pass < 2; pass++) {
            Set<BlockPos> lone = new LinkedHashSet<>(), hollow = new LinkedHashSet<>();
            for (BlockPos p : crown) {
                if (touching(crown, p) < 3) lone.add(p);
                for (Direction d : Direction.values()) if (!crown.contains(p.relative(d)) && touching(crown, p.relative(d)) > 3) hollow.add(p.relative(d));
            }
            crown.removeAll(lone);
            crown.addAll(hollow);
        }
    }

    private static int touching(Set<BlockPos> crown, BlockPos p) {
        int n = 0;
        for (Direction d : Direction.values()) if (crown.contains(p.relative(d))) n++;
        return n;
    }

    private static boolean free(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.getBlock() instanceof CottonCandyBlock;
    }

    /** Loose threads that hang from {@code top.above()}. */
    static void strand(Brush b, BlockPos top, Flavor flavor, int most) {
        int n = 0;
        while (n < most && b.reach(top) && b.get(top.below(n)).isAir()) n++;
        if (n < most && n > 0 && !b.get(top.below(n)).isAir()) n--;                                                 // never down to the ground
        BlockState thread = Cotton.STRANDS.get(flavor).get().defaultBlockState();
        for (int k = 0; k < n; k++) b.open(top.below(k), thread.setValue(StrandBlock.TIP, k == n - 1));
    }

    /** What the wind has pulled off lies round the foot, more of it near the stem. */
    static void litter(Brush b, BlockPos foot, Flavor flavor, double reach, double share) {
        int far = (int) reach;
        for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            double d = Math.hypot(x, z);
            if (d < 0.5 || d > reach || !b.chance(share * (1.25 - d / reach))) continue;
            BlockState floss = Cotton.FLOSS.get(flavor).get().defaultBlockState();
            for (int y = 3; y >= -2; y--) {                                       // whatever lies nearest below the crown, be it turf, snow or the step before a door
                BlockPos p = foot.offset(x, y, z);
                if (!b.get(p).isAir() || !b.reach(p) || !floss.canSurvive(b.level(), p)) continue;
                b.open(p, floss);
                break;
            }
        }
    }
}

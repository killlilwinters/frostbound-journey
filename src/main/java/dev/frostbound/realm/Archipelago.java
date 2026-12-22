package dev.frostbound.realm;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** A lattice of level promenades, with high drifting skerries in the gaps. No dependency on chunk order. */
final class Archipelago {
    static final int STEP = 64;
    record Island(int x, int z, int top, int radius, long salt, boolean satellite) {
        boolean arrival() { return x == 0 && z == -192; }
        boolean approach() { return x == 0 && z == -64; }
        boolean central() { return x == 0 && z == 0; }

        double radial(int bx, int bz) {
            if (central()) {
                // The north lip stops short of the causeway. Its stone arches span open sky.
                if (bz < -34) return 2;
                double dx = Math.max(0, Math.abs(bx) - 48);
                double dz = Math.max(0, Math.abs(bz - 11) - 45);
                return Math.hypot(dx, dz) / 10;
            }
            return Math.hypot(bx - x, bz - z) / radius;
        }

        // Sample the lower zero crossing of a noisy ellipsoid. Clamp the core so the deck ties never float.
        int bottom(int bx, int bz, SimplexNoise noise) {
            double r = radial(bx, bz);
            if (r > 1.08) return top + 1;
            double edge = r + .085 * noise.get(bx * .13, top * .11, bz * .13);
            if (r <= 1 - 2.0 / radius) edge = Math.min(edge, .98);
            if (edge >= 1) return top + 1;
            int depth = central() ? 25 : Math.min(21, radius * 3 / 4);
            int y = top;
            for (int dy = 1; dy <= depth + 3 && top - dy >= 65; dy++) {
                double density = 1 - edge * edge - (double) dy * dy / (depth * depth);
                density += .19 * noise.get(bx * .15, (top - dy) * .16, bz * .15);
                if (dy > 2 && density < 0) break;
                y--;
            }
            return y;
        }
    }

    record Bridge(Island from, Island to, boolean east, int start, int length) {
        BlockPos at(int i) {
            return new BlockPos(from.x + (east ? start + i : 0), from.top, from.z + (east ? 0 : start + i));
        }

        void pieces(Placement out) {
            int offset = 0;
            while (offset < length) {
                boolean end = offset == 0 || offset == length - 4;
                int step = end || length - offset < 12 ? 4 : 8;
                String name = end ? "bridge_end_post" : step == 4 ? "bridge_segment_4"
                        : offset <= length / 2 && offset + step > length / 2 ? "bridge_sag_segment_8" : "bridge_segment_8";
                BlockPos origin = at(offset).offset(east ? 0 : -3, -4, east ? 3 : 0);
                out.place(name, origin, east ? Rotation.COUNTERCLOCKWISE_90 : Rotation.NONE);
                offset += step;
            }
        }
    }

    interface Placement {
        void place(String name, BlockPos pos, Rotation rotation);
    }

    static long hash(long seed, int x, int z) {
        long a = seed ^ x * 0x9e3779b97f4a7c15L ^ z * 0xd1b54a32d192ed03L;
        a = (a ^ a >>> 30) * 0xbf58476d1ce4e5b9L;
        a = (a ^ a >>> 27) * 0x94d049bb133111ebL;
        return a ^ a >>> 31;
    }

    static Island main(long seed, int ix, int iz) {
        long salt = hash(seed, ix, iz);
        if (Math.abs(ix) <= 1 && Math.abs(iz) <= 1) {
            if (ix != 0 || iz > 0) return null;
            return new Island(0, iz * STEP, 90, iz == 0 ? 58 : 21, salt, false);
        }
        int radius = 20 + Math.floorMod(salt, 9);
        if (ix == 0 && (iz == -3 || iz == -2)) radius = 26;
        int y = Math.abs(iz) <= 4 ? 90 : 85 + Math.floorMod(hash(seed, 17, Math.floorDiv(iz, 3)), 38);
        return new Island(ix * STEP, iz * STEP, y, radius, salt, false);
    }

    static List<Island> near(long seed, int x, int z) {
        List<Island> islands = new ArrayList<>();
        int cx = Math.floorDiv(x + 32, STEP), cz = Math.floorDiv(z + 32, STEP);
        for (int ix = cx - 1; ix <= cx + 1; ix++) {
            for (int iz = cz - 1; iz <= cz + 1; iz++) {
                Island island = main(seed, ix, iz);
                if (island != null) islands.add(island);
                int sx = ix * STEP + 32, sz = iz * STEP + 32;
                long salt = hash(~seed, ix, iz);
                if ((Math.abs(sx) > 75 || Math.abs(sz) > 85) && (salt & 3) == 0)
                    islands.add(new Island(sx, sz, 111 + Math.floorMod(salt >>> 4, 34), 10 + (int) (salt >>> 9 & 3), salt, true));
            }
        }
        return islands;
    }

    static List<Bridge> links(long seed, Island island) {
        if (island.central() || island.satellite) return List.of();
        List<Bridge> links = new ArrayList<>(2);
        for (int dir = 0; dir < 2; dir++) {
            boolean east = dir == 0;
            Island next = main(seed, island.x / STEP + (east ? 1 : 0), island.z / STEP + (east ? 0 : 1));
            if (next == null || next.central() || next.top != island.top) continue;
            int start = (island.radius - 4) / 4 * 4;
            int length = STEP - start - (next.radius - 4) / 4 * 4;
            links.add(new Bridge(island, next, east, start, length));
        }
        return links;
    }

    static void landmarks(Island i, Placement out) {
        if (i.central() || i.satellite) return;
        BlockPos center = new BlockPos(i.x, i.top, i.z);
        if (i.approach()) {
            for (int side : new int[]{-7, 7}) out.place("peppermint_lamppost_a", center.offset(side, 0, -7), Rotation.NONE);
            return;
        }
        if (i.radius >= 24) {
            String cottage = "elf_cottage_" + (char) ('a' + Math.floorMod(i.salt >>> 8, 6));
            boolean west = i.arrival() || (i.salt & 2) == 0;
            out.place(cottage, center.offset(west ? -17 : 5, -4, -17), Rotation.NONE);
            out.place("starlight_spruce_grove", center.offset(west ? 5 : -17, -3, -17), Rotation.NONE);
            if (i.arrival() || (i.salt & 1) == 0)
                out.place("colossal_candy_cane_arch_cloud", center.offset(-8, -2, 9), Rotation.NONE);
        } else {
            out.place("starlight_spruce_grove", center.offset(-15, -3, -15), Rotation.NONE);
        }
        out.place("peppermint_lamppost_a", center.offset(-6, 0, 5), Rotation.NONE);
        out.place("peppermint_lamppost_b", center.offset(4, 0, 5), Rotation.NONE);
    }

    private Archipelago() {}
}

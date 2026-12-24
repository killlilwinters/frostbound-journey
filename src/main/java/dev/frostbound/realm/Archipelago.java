package dev.frostbound.realm;

import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.CloudBridge;
import dev.frostbound.castle.CloudIsland;
import dev.frostbound.castle.CloudIsland.Kind;
import dev.frostbound.castle.CloudIsland.Quay;
import dev.frostbound.castle.ReefIsland;
import dev.frostbound.castle.ReefIsland.Tie;
import dev.frostbound.castle.ReefLink;
import dev.frostbound.castle.SantaCitadel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Where the islands of the Cloud Realm float and which of them are tied together. Everything follows from the seed,
 * so chunks can be made in any order. {@link CloudIsland} and {@link CloudBridge} draw what stands there, and {@link ReefIsland} and {@link ReefLink} do in the reefs.
 */
final class Archipelago {
    static final int STEP = 64;

    /** {@code kind} is null for the Citadel and its mill, which are drawn by {@link SantaCitadel}; it is one of {@link Kind} or of {@link ReefIsland.Kind} for all others. */
    record Island(int x, int z, int top, int radius, long salt, Enum<?> kind) {
        boolean reef() { return kind instanceof ReefIsland.Kind; }
        /** Too small to be tied to anything. */
        boolean loose() { return kind == Kind.SKERRY || kind == ReefIsland.Kind.PUFF; }
        int shore(int off) { return reef() ? ReefIsland.shore(radius, off) : CloudIsland.shore(radius, off); }

        boolean central() { return x == 0 && z == 0; }
        /** The little mill beside the Citadel. */
        boolean annex() { return kind == null && !central(); }

        double radial(int bx, int bz) {
            if (central()) return SantaCitadel.rim(bx - CitadelSite.CENTRE.getX(), bz - CitadelSite.CENTRE.getZ());
            return Math.hypot(bx - x, bz - z) / radius;
        }

        // Sample the lower zero crossing of a noisy ellipsoid. Only the Citadel and its mill are made this way.
        int bottom(int bx, int bz, SimplexNoise noise) {
            double r = radial(bx, bz);
            if (r > 1.08) return top + 1;
            double edge = r + .085 * noise.get(bx * .13, top * .11, bz * .13);
            if (r <= 1 - 2.0 / radius) edge = Math.min(edge, .98);
            if (edge >= 1) return top + 1;
            int depth = central() ? 38 : Math.min(21, radius * 3 / 4);
            int y = top;
            for (int dy = 1; dy <= depth + 3 && top - dy >= 45; dy++) {
                double density = 1 - edge * edge - (double) dy * dy / (depth * depth);
                density += .19 * noise.get(bx * .15, (top - dy) * .16, bz * .15);
                if (dy > 2 && density < 0) break;
                y--;
            }
            return y;
        }
    }

    /** A deck along X or Z. The first and the last plank lie flush in the cloud of their island. */
    record Bridge(Island from, Island to, boolean east, int x, int z, int length, Tie tie) {
        int rise() { return to.top - from.top; }
        BlockPos middle() { return new BlockPos(east ? x + length / 2 : x, from.top, east ? z : z + length / 2); }
        BlockPos start() { return new BlockPos(x, from.top, z); }
        BlockPos end() { return new BlockPos(east ? x + length - 1 : x, to.top, east ? z : z + length - 1); }
    }

    static long hash(long seed, int x, int z) {
        long a = seed ^ x * 0x9e3779b97f4a7c15L ^ z * 0xd1b54a32d192ed03L;
        a = (a ^ a >>> 30) * 0xbf58476d1ce4e5b9L;
        a = (a ^ a >>> 27) * 0x94d049bb133111ebL;
        return a ^ a >>> 31;
    }

    static final Island CITADEL = new Island(0, 0, CitadelSite.CENTRE.getY(), 74, 0, null),
            MILL = new Island(CitadelSite.ANNEX.getX(), CitadelSite.ANNEX.getZ(), CitadelSite.ANNEX.getY(), 18, 0, null);

    /** Before the Confectionery Works: whoever comes on foot comes over this one. */
    static final Island PORCH = new Island(287, -204, 88, 20, 0x5011D, Kind.PORCH);

    /** The island of a lattice cell, or null where the Citadel needs the sky. */
    static Island main(long seed, int ix, int iz) {
        long salt = hash(seed, ix, iz);
        if (ix == 0 && iz == 0) return CITADEL;
        if (ix == 0 && iz == -3) return new Island(0, -3 * STEP, 90, 25, salt, Kind.ARRIVAL);
        if (ix == 0 && iz == -1) return new Island(0, -STEP, 90, 21, salt, Kind.APPROACH);
        if (Math.abs(ix) <= 1 && iz >= -1 && iz <= 2 || Math.abs(ix) == 2 && (iz == 0 || iz == 1)) return null;
        if (ix == 4 && iz == -3) return PORCH;
        if (Reefs.works(ix, iz)) return null;
        if (ix == 0 && iz == -2) return new Island((int) (salt >>> 5 & 7) - 4, -2 * STEP, 85 + Math.floorMod(salt >>> 20, 5), 23, salt, Kind.HAMLET);
        Kind[] kinds = {Kind.COTTAGE, Kind.GROVE, Kind.HAMLET, Kind.CANDY, Kind.COTTAGE, Kind.POND, Kind.TOWER, Kind.COTTAGE};
        Kind kind = kinds[Math.floorMod(salt >>> 12, kinds.length)];
        int radius = (kind == Kind.HAMLET ? 22 : 17) + Math.floorMod(salt, 6);
        // Broad waves of height, with a little of its own for every island.
        double wave = Math.sin(ix * .9 + iz * .55 + (seed & 63)) + Math.sin(iz * .8 - ix * .4 + (seed >> 6 & 63));
        int top = 94 + (int) Math.round(8 * wave) + Math.floorMod(salt >>> 30, 9) - 4;
        // From the portal a straight way leads east to the Works, and no bridge of it may be too steep to hang.
        boolean way = iz == -3 && ix >= 1 && ix <= 3;
        if (way) top = Math.clamp(top, 87, 91);
        int x = ix * STEP + Math.floorMod(salt >>> 40, 15) - 7, z = iz * STEP + Math.floorMod(salt >>> 48, 15) - 7;
        // In the reefs one island in seven is still an ordinary one.
        boolean chair = ix == CHAIR_X && iz == CHAIR_Z;
        if (!Reefs.here(x, z) || !chair && !(ix == 2 && iz == -2) && Math.floorMod(salt >>> 20, 7) == 0) return new Island(x, z, top, radius, salt, kind);
        ReefIsland.Kind reef = chair ? ReefIsland.Kind.CHAIR : REEFS[Math.floorMod(salt >>> 12, REEFS.length)];
        // Over these two runs the Sky-Rail.
        boolean under = ix == 2 && iz == -2;
        if (under || chair) top = Math.min(top, under ? 72 : 83);
        if (under && (reef == ReefIsland.Kind.TOWER || reef == ReefIsland.Kind.GROVE)) reef = ReefIsland.Kind.SIDING;
        return new Island(x, z, top + Math.floorMod(salt >>> 34, 7) - 3, chair ? 14 : (reef == ReefIsland.Kind.TOWER ? 19 : 16) + Math.floorMod(salt, reef == ReefIsland.Kind.TOWER ? 6 : 9), salt, reef);
    }

    /** Where Bartholomew Damp has come down: one island, just west of the Works. */
    private static final int CHAIR_X = 3, CHAIR_Z = -2;
    private static final ReefIsland.Kind[] REEFS = {ReefIsland.Kind.TOWER, ReefIsland.Kind.GROVE, ReefIsland.Kind.SIDING, ReefIsland.Kind.GARDEN, ReefIsland.Kind.TOWER, ReefIsland.Kind.SHEARERS,
            ReefIsland.Kind.GROVE, ReefIsland.Kind.STILL, ReefIsland.Kind.SIDING, ReefIsland.Kind.GROVE, ReefIsland.Kind.TOWER, ReefIsland.Kind.TOWER, ReefIsland.Kind.GARDEN};

    /** Every island that may reach into the chunk around this spot. */
    static List<Island> near(long seed, int x, int z) {
        List<Island> islands = new ArrayList<>();
        if (Math.abs(x - MILL.x) <= 40 && Math.abs(z - MILL.z) <= 40) islands.add(MILL);
        int cx = Math.floorDiv(x + 32, STEP), cz = Math.floorDiv(z + 32, STEP);
        for (int ix = cx - 1; ix <= cx + 1; ix++) for (int iz = cz - 1; iz <= cz + 1; iz++) {
            Island island = main(seed, ix, iz);
            if (island != null) islands.add(island);
            skerries(islands, seed, ix, iz);
        }
        return islands;
    }

    /** Small clouds that drift above and below the others. None may hide the Citadel from the road that leads to it. */
    private static void skerries(List<Island> islands, long seed, int ix, int iz) {
        long salt = hash(~seed, ix, iz);
        if (Math.abs(ix) <= 2 && iz >= -5 && iz <= 2 || Math.abs(ix) == 3 && Math.abs(iz) <= 1) return;
        int x = ix * STEP + 32, z = iz * STEP + 32, height = Math.floorMod(salt >>> 4, 40);
        if (Reefs.here(x, z)) {
            // There the sky is full of them, high ones and low ones, some no bigger than a table.
            if (Math.abs(x - Reefs.WORKS_X) < 80 && Math.abs(z - Reefs.WORKS_Z) < 144) return;
            int sway = (int) (salt >>> 16 & 7) - 4, swing = (int) (salt >>> 20 & 7) - 4;
            if ((salt & 7) < 6) islands.add(new Island(x + sway, z + swing, 66 + height * 5 / 8, 6 + (int) (salt >>> 10 & 3), salt, ReefIsland.Kind.PUFF));
            if ((salt >>> 24 & 7) < 6) islands.add(new Island(x - swing, z + sway, 120 + Math.floorMod(salt >>> 28, 27), 4 + (int) (salt >>> 34 & 3), ~salt, ReefIsland.Kind.PUFF));
        } else if ((salt & 3) == 0) islands.add(new Island(x, z, height < 12 ? 66 + height : 104 + height, 7 + (int) (salt >>> 10 & 3), salt, Kind.SKERRY));
    }

    /** The bridges that leave this lattice cell toward the east and the south. */
    static List<Bridge> links(long seed, int ix, int iz) {
        List<Bridge> links = new ArrayList<>(2);
        for (int dir = 0; dir < 2; dir++) {
            Bridge bridge = bridge(seed, ix, iz, dir == 0);
            if (bridge != null) links.add(bridge);
        }
        return links;
    }

    private static Bridge bridge(long seed, int ix, int iz, boolean east) {
        Island a = main(seed, ix, iz), b = main(seed, ix + (east ? 1 : 0), iz + (east ? 0 : 1));
        if (a == null || b == null || a.kind == null || b.kind == null) return null;
        int line = east ? Math.floorDiv(a.z + b.z, 2) : Math.floorDiv(a.x + b.x, 2);
        int from = (east ? a.x : a.z) + a.shore(line - (east ? a.z : a.x)) - 2;
        int to = (east ? b.x : b.z) - b.shore(line - (east ? b.z : b.x)) + 2;
        if (to - from < 7 || far(a, line - (east ? a.z : a.x)) || far(b, line - (east ? b.z : b.x))) return null;
        Tie tie = tie(seed, a, b, east, to - from + 1);
        return tie == null ? null : new Bridge(a, b, east, east ? from : line, east ? line : from, to - from + 1, tie);
    }

    /** Whether a bridge would only graze this island. */
    private static boolean far(Island island, int off) { return Math.abs(off) > 0.72 * island.radius; }

    /** Between two islands of the reefs run pipes and railways, wherever they can climb that far. Everything else hangs on ropes. */
    private static Tie tie(long seed, Island a, Island b, boolean east, int length) {
        int rise = b.top - a.top;
        if (a.reef() && b.reef()) {
            Tie first = (hash(seed ^ 0x5CA1E, a.x, east ? a.z : ~a.z) & 7) < 4 ? Tie.RAIL : Tie.PIPE;
            for (Tie tie : new Tie[]{first, Tie.PIPE, Tie.RAIL}) if (ReefLink.spans(tie, length, rise)) return tie;
        }
        return CloudBridge.spans(length, rise) ? Tie.ROPE : null;
    }

    /** What ties up at this island: its side, how far from the middle of that side, and how. */
    static List<ReefIsland.Quay> ties(long seed, Island island) {
        if (island.loose()) return List.of();
        int ix = Math.floorDiv(island.x + 32, STEP), iz = Math.floorDiv(island.z + 32, STEP);
        List<ReefIsland.Quay> ties = new ArrayList<>();
        for (int side = 0; side < 4; side++) {
            boolean east = side == 1 || side == 3;
            Bridge bridge = bridge(seed, side == 3 ? ix - 1 : ix, side == 0 ? iz - 1 : iz, east);
            if (bridge != null) ties.add(new ReefIsland.Quay(side, east ? bridge.z - island.z : bridge.x - island.x, bridge.tie));
        }
        return ties;
    }

    static Canvas canvas(long seed, Island island) {
        var ties = ties(seed, island);
        if (island.kind instanceof ReefIsland.Kind reef) return new ReefIsland(reef, island.radius, island.salt, ties);
        List<Quay> quays = new ArrayList<>(ties.stream().map(t -> new Quay(t.side(), t.off())).toList());
        if (island.kind == Kind.APPROACH) quays.add(new Quay(2, 0));     // the stone bridge to the gate
        if (island.kind == Kind.PORCH) quays.add(new Quay(2, 1));        // the wooden one to the Works
        return new CloudIsland((Kind) island.kind, island.radius, island.salt, quays);
    }

    // Neighbouring chunks ask for the same drawings one after another.
    private record Key(long seed, Record what) {}
    private static final Map<Key, Drawing> DRAWN = Collections.synchronizedMap(new LinkedHashMap<>(64, .75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Key, Drawing> eldest) { return size() > 72; }
    });

    static Drawing draw(long seed, Island island) {
        return DRAWN.computeIfAbsent(new Key(seed, island), k -> Drawing.of(canvas(seed, island), new BlockPos(island.x, island.top, island.z)));
    }

    static Drawing draw(long seed, Bridge bridge) {
        long salt = hash(seed, bridge.x, bridge.z);
        return DRAWN.computeIfAbsent(new Key(seed, bridge), k -> Drawing.of(bridge.tie == Tie.ROPE ? new CloudBridge(bridge.length, bridge.rise(), bridge.east, salt)
                : new ReefLink(bridge.tie, bridge.length, bridge.rise(), bridge.east, salt), bridge.middle()));
    }

    private Archipelago() {}
}

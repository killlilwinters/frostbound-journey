package dev.frostbound.castle;

import dev.frostbound.castle.ReefIsland.Tie;

/**
 * What ties two islands of the reefs together: a glass pipe one can run along, or a trestle with a railway on it. Like {@link CloudBridge} it runs along +X or +Z from the origin at its
 * middle, its first and its last cell lie flush in the clouds, and Y 0 is the top of the cloud it starts from.
 */
public final class ReefLink extends Canvas {
    private static final String[] JUICES = {"chocolate", "rainbow_nectar", "caramel", "rainbow_nectar", "chocolate", "rainbow_nectar"};
    private final int length, start, rise;

    /** Whether this kind of link can climb this far. */
    public static boolean spans(Tie tie, int length, int rise) {
        return switch (tie) {
            case PIPE -> length >= 7 && Math.abs(rise) <= (length - 5) / 2;
            case RAIL -> length >= 9 && Math.abs(rise) <= (length - 7) / 3;
            case ROPE -> length >= 7 && CloudBridge.spans(length, rise);
        };
    }

    public ReefLink(Tie tie, int length, int rise, boolean east, long seed) {
        super(seed, length / 2 + 3, 28 + Math.max(0, -rise), 10 + Math.max(0, rise));
        this.length = length;
        this.rise = rise;
        start = -length / 2;
        turn = east ? 0 : 1;        // turned, +X becomes +Z
        if (tie == Tie.RAIL) trestle(); else pipeline();
        finish();
    }

    /** The height of the way at this cell. The first and the last cells are level, and it never climbs two blocks at once. */
    private int height(int i) {
        double t = Math.clamp((i - 2.5) / (length - 6.0), 0, 1);
        return (int) Math.round(rise * t);
    }

    // ---- a pipe ----

    private void pipeline() {
        int first = rng.nextInt(JUICES.length), section = 0, last = 0, valve = between(1, 2);
        for (int i = 0; i < length; i++) {
            int x = start + i, y = height(i), before = height(Math.max(0, i - 1)), after = height(Math.min(length - 1, i + 1));
            boolean end = i < 2 || i >= length - 2, step = y != before, joint = end || step || after != y || i - last >= 7 && length - i > 4;
            if (!joint) {
                set(x, y, 0, "frostbound:glass_fluid_pipe contents=" + JUICES[(first + section) % JUICES.length]);
                continue;
            }
            if (i - last > 1) section++;
            last = i;
            boolean plain = !end && !step && after == y;
            set(x, y, 0, plain && section == valve ? "frostbound:copper_pipe_valve facing=" + (chance(0.5) ? S : N) : ReefIsland.JOINT);
            // a pipe that climbs has half a step beside its knee, so that nobody has to jump up there
            if (step) {
                set(x, before, 0, ReefIsland.JOINT);
                if (y > before) soft(x - 1, y, 0, "waxed_cut_copper_slab type=bottom"); else soft(x, before, 0, "waxed_cut_copper_slab type=bottom");
            }
            if (plain) {
                int drop = between(2, 6);
                for (int k = 1; k <= drop; k++) set(x, y - k, 0, "iron_chain axis=y");
                ReefIsland.star(this, x, y - drop - 1, 0, chance(0.35));
            }
        }
    }

    // ---- a railway ----

    private void trestle() {
        String beam = ReefIsland.BEAM + " axis=x";
        int middle = length / 2;
        for (int i = 0; i < length; i++) {
            int x = start + i, y = height(i), next = height(Math.min(length - 1, i + 1)), before = height(Math.max(0, i - 1));
            boolean up = next > y, down = before > y, power = i % 5 == 2, post = i == 2 || i == length - 3 || i > 5 && i < length - 6 && i % 8 == middle % 8;
            String shape = up ? "ascending_east" : down ? "ascending_west" : "east_west";
            set(x, y, 0, power ? "redstone_block" : i % 2 == 0 ? "spruce_planks" : "stripped_spruce_log axis=z");
            set(x, y + 1, 0, (power ? "powered_rail powered=true shape=" : "rail shape=") + shape);
            for (int w = -1; w <= 1; w += 2) {
                set(x, y, w, post ? ReefIsland.JOINT : beam);
                if (up || down) set(x, y + 1, w, "spruce_stairs half=bottom facing=" + (up ? E : W));
                else if (post) set(x, y + 1, w, "frostbound:star_lantern");
            }
            if (power) set(x, y - 1, 0, beam);
            for (int k = 2; k <= 4; k++) soft(x, y + k, 0, AIR);
        }
        // a truss below: a lower beam that comes up to the deck at both ends, with posts and braces between them
        int from = Math.max(3, length / 5), to = length - 1 - from, deep = Math.min(4, 1 + length / 9);
        for (int i = from; i <= to; i++) {
            int in = Math.min(i - from, to - i), y = height(i) - 1 - Math.min(deep, in), x = start + i;
            soft(x, y, 0, beam);
            if (in > 0 && in <= deep) soft(x, y + 1, 0, "spruce_fence");
            if (in > deep && (i - middle) % 4 == 0) for (int k = y + 1; k < height(i); k++) soft(x, k, 0, ReefIsland.BEAM + " axis=y");
        }
        // in the middle a post of copper that carries nothing but a star
        int x = start + middle, y = height(middle) - 1, low = y - deep - between(3, 6);
        for (int k = y; k > low; k--) set(x, k, 0, k > y - deep - 1 || k == low + 1 ? ReefIsland.JOINT : "waxed_copper_block");
        set(x, low, 0, "iron_chain axis=y");
        set(x, low - 1, 0, "iron_chain axis=y");
        ReefIsland.star(this, x, low - 2, 0, true);
        // sometimes presents are on their way
        if (length > 13 && chance(0.55)) for (int k = 0, n = between(1, 3), at = middle + between(-2, 2); k < n; k++) {
            int i = at + 2 * k - n + 1;
            if (height(i) == height(i + 1) && height(i) == height(i - 1)) stand(start + i, height(i) + 1, 0, "gift_cart", E);
        }
    }
}

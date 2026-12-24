package dev.frostbound.castle;

/**
 * A rope bridge between two islands that may lie at different heights. It runs along +X or +Z from the origin at its middle.
 * The deck sags and climbs in half steps, so it can be walked without jumping.
 */
public final class CloudBridge extends Canvas {
    private static final String[] BUNTING = {"red_wool", "yellow_wool", "green_wool", "blue_wool"};
    private static final double STEEPEST = 0.44;

    /** Whether a deck of this length can climb this far. */
    public static boolean spans(int length, int rise) { return Math.abs(rise) <= length * STEEPEST - 1; }

    /** The first plank lies in the cloud at Y 0; the last one in the cloud at Y {@code rise}. */
    public CloudBridge(int length, int rise, boolean east, long seed) { this(length, rise, east, seed, false); }

    /** {@code plain}: without bunting, of dark wood and with a great many lanterns, the way a firm of standing has one built. */
    public CloudBridge(int length, int rise, boolean east, long seed, boolean plain) {
        super(seed, length / 2 + 3, 26, 32);
        turn = east ? 0 : 1;        // turned, +X becomes +Z
        double sag = Math.min(2.5, Math.max(0, (length * STEEPEST - Math.abs(rise)) / 4));
        int start = -length / 2;
        String log = plain ? "dark_oak_log axis=y" : "spruce_log axis=y";
        for (int i = 0; i < length; i++) {
            double t = i / (double) (length - 1);
            int halves = (int) Math.round(2 * (1 + rise * t - sag * 4 * t * (1 - t)));      // where the feet are, in half blocks
            int y = Math.floorDiv(halves - 1, 2), x = start + i;
            String plank = i % 7 == 3 ? "stripped_spruce_wood" : "spruce_planks";
            boolean half = (halves & 1) == 1;
            for (int w = -1; w <= 1; w++) set(x, y, w, half ? "spruce_slab type=bottom" : i % 7 == 3 ? "dark_oak_slab type=top" : chance(0.12) ? plank : "spruce_slab type=top");
            boolean post = i == 1 || i == length - 2 || i % 8 == 1 && i < length - 5;
            for (int w : new int[]{-2, 2}) {
                set(x, y, w, post ? log : plain ? "stripped_dark_oak_log axis=x" : i % 3 == 0 ? BUNTING[Math.floorMod(i / 3 + (w > 0 ? 1 : 0), 4)] : "white_wool");
                set(x, y + 1, w, post ? log : "spruce_fence");
                if (post) {
                    set(x, y + 2, w, i == 1 || i == length - 2 ? log : "spruce_fence");
                    set(x, y + 3, w, "frostbound:star_lantern");
                }
                // Where the deck climbs, one more rail closes the gap to its neighbour.
                else if (get(x - 1, y + 2, w).equals("spruce_fence") && !get(x - 1, y, w).startsWith(log) && !get(x - 1, y + 1, w).equals("spruce_fence")) set(x, y + 2, w, "spruce_fence");
            }
            for (int up = 1; up <= 3; up++) for (int w = -1; w <= 1; w++) soft(x, y + up, w, AIR);
            if (i % 8 == 5 && i > 5 && i < length - 5) {
                int drop = between(2, 4);
                for (int k = 1; k <= drop; k++) set(x, y - k, 0, "iron_chain axis=y");
                set(x, y - drop - 1, 0, "frostbound:star_lantern hanging=true");
            }
        }
        finish();
    }
}

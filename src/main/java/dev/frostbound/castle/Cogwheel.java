package dev.frostbound.castle;

import java.util.TreeMap;

/**
 * Cogwheels built of whole blocks, in the sizes that look like cogwheels. Each is drawn by hand as one quarter, from the axle outward, and is the same on all four sides.
 * The size is the number of blocks from the axle to the tip of a tooth. It uses no game classes, like {@link Canvas}.
 */
public final class Cogwheel {
    public enum Part { HUB, RIM, TOOTH, SPOKE }

    public interface Cell { void at(int across, int up, Part part); }

    /** H hub, S spoke, R rim, T tooth. */
    private static final TreeMap<Integer, String[]> QUARTERS = new TreeMap<>();

    static {
        QUARTERS.put(2, new String[] {"HR.", "RRT", ".T."});
        QUARTERS.put(3, new String[] {"HSRT", "S.R.", "RRT.", "T..."});
        QUARTERS.put(4, new String[] {"HSSRT", "S..R.", "S.RRT", "RRR..", "T.T.."});
        QUARTERS.put(5, new String[] {"HHSSRT", "H...R.", "S..RRT", "S.RR..", "RRR...", "T.T..."});
        QUARTERS.put(6, new String[] {"HHSSSRT", "H....R.", "S....RT", "S...RR.", "S..RRT.", "RRRRT..", "T.T...."});
        QUARTERS.put(7, new String[] {"HHSSSRRT", "HH...RRT", "S....RR.", "S....RRT", "S...RRTT", "RRRRRR..", "RRRRT...", "TT.TT..."});
        QUARTERS.put(8, new String[] {"HHSSSSRRT", "HH....RRT", "S.....RR.", "S.....RRT", "S....RRRT", "S...RRR..", "RRRRRRTT.", "RRRRR.T..", "TT.TT...."});
        QUARTERS.put(10, new String[] {"HHHSSSSSRRT", "HHH.....RRT", "HH......RR.", "S.......RRT", "S......RRRT", "S......RR..", "S.....RRTT.", "S...RRRR...", "RRRRRRT....", "RRRRR.T....", "TT.TT......"});
        QUARTERS.put(12, new String[] {"HHHSSSSSSSRRT", "HHH.......RRT", "HH........RR.", "S.........RRT", "S........RRRT", "S........RR..", "S........RRT.", "S.......RRRT.", "S......RRR...", "S...RRRRRTT..", "RRRRRRRR.T...", "RRRRR.TT.....", "TT.TT........"});
    }

    private Cogwheel() {}

    /** The largest wheel that reaches no farther than this. */
    public static int fitting(int most) {
        Integer size = QUARTERS.floorKey(most);
        return size == null ? QUARTERS.firstKey() : size;
    }

    /** The next smaller wheel, or 0. */
    public static int smaller(int size) {
        Integer next = QUARTERS.lowerKey(size);
        return next == null ? 0 : next;
    }

    /** Which part of a wheel of this size is here, or null where there is nothing. */
    public static Part at(int size, int across, int up) {
        int a = Math.abs(across), b = Math.abs(up);
        if (a > size || b > size) return null;
        return switch (QUARTERS.get(size)[b].charAt(a)) {
            case 'H' -> Part.HUB;
            case 'S' -> Part.SPOKE;
            case 'R' -> Part.RIM;
            case 'T' -> Part.TOOTH;
            default -> null;
        };
    }

    public static void draw(int size, Cell cell) {
        for (int a = -size; a <= size; a++) for (int b = -size; b <= size; b++) {
            Part part = at(size, a, b);
            if (part != null) cell.at(a, b, part);
        }
    }
}

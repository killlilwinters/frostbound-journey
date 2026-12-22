package dev.frostbound.outpost;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

/** Coordinates relative to fortress centre XZ and its template bottom Y. One grid step is nine blocks. */
final class OutpostLayout {
    private static final BlockPos VAULT_ORIGIN = new BlockPos(-2, -23, 63);
    static final BlockPos CHEST_OFFSET = VAULT_ORIGIN.offset(10,5,20);
    record Piece(String path, BlockPos origin, Rotation rotation) {}
    private record Cell(int x, int z) {
        Cell step(int d) { return new Cell(x + DX[d], z + DZ[d]); }
    }
    private record Edge(Cell from, int direction) {}
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    private static final String[] STRAIGHTS = {"corridor_straight_a", "corridor_straight_b", "corridor_straight_c",
            "trap_corridor_darts", "trap_corridor_spikes"};
    private static final String[] ENDS = {"dead_end_cell_a", "dead_end_cell_b", "end_cap"};
    private final List<Piece> pieces = new ArrayList<>();
    private final Random random;

    static List<Piece> generate(long seed) {
        return List.copyOf(new OutpostLayout(seed).pieces);
    }

    private OutpostLayout(long seed) {
        random = new Random(seed);
        fixed("outpost_fortress", -23, 0, -24);
        fixed("outpost_keep_shaft", -6, -19, 1);
        tile("corridor_stairs_down", 0, 22, 0);
        tile("hub_junction", 0, 31, 0);
        boolean darts = random.nextBoolean();
        tile(STRAIGHTS[darts ? 3 : 4], 9, 49, 0);
        tile(STRAIGHTS[darts ? 4 : 3], 9, 58, 0);
        pieces.add(new Piece("frost_outpost/outpost_vault_chamber", VAULT_ORIGIN, Rotation.NONE));
        fixed("mine_descent", 6, -40, 90);
        fixed("glacial_mine", -11, -40, 39);
        tile("guard_room", 18, 40, 0);
        tile("dead_end_cell_b", 27, 58, 0);
        boolean east = random.nextBoolean();
        arm(-1, !east);
        arm(1, east);
    }

    private void fixed(String name, int x, int y, int z) {
        pieces.add(new Piece("frost_outpost/" + name, new BlockPos(x, y, z), Rotation.NONE));
    }

    private void tile(String name, int x, int z, int turns) {
        // Rotate around the centre of the first 9x9 cell (the whole room for the warden).
        int r = name.equals("warden_wing") ? 13 : 4;
        Rotation rotation = Rotation.values()[turns];
        BlockPos corner = new BlockPos(-r, 0, -r).rotate(rotation);
        pieces.add(new Piece("frost_labyrinth/" + name, corner.offset(x, -22, z), rotation));
    }

    // Disjoint rectangles and a reserved strip for the boss room make retries unnecessary.
    // Grow a winding spine to the far edge, then choose branches from its finite frontier.
    private void arm(int sign, boolean boss) {
        int outward = sign == 1 ? 1 : 3;
        var doors = new LinkedHashMap<Cell, Integer>();
        Cell current = new Cell(0, 0);
        doors.put(current, sign == 1 ? 4 : 2);
        for (int i = 0; i < 5; i++) {
            if ((i > 0 || sign == 1) && random.nextBoolean()) {
                int turn = current.z == 0 || current.z > -3 && random.nextBoolean() ? 0 : 2;
                current = connect(doors, current, turn);
            }
            current = connect(doors, current, outward);
        }
        if (boss) {
            doors.merge(current, 1 << outward, (a,b) -> a | b);
            tile("warden_wing", worldX(sign, current.x + sign * 2), 31 + 9 * current.z, sign == 1 ? 3 : 1);
        }
        int target = 8 + random.nextInt(4);
        while (doors.size() < target) {
            var frontier = new ArrayList<Edge>();
            for (Cell c : doors.keySet()) {
                for (int d = 0; d < 4; d++) {
                    Cell next = c.step(d);
                    if (next.x * sign >= 0 && next.x * sign <= 5 && next.z >= -3 && next.z <= 0
                            && !(sign == -1 && next.x == 0) // keep shaft occupies the northwest seam
                            && !doors.containsKey(next)) frontier.add(new Edge(c, d));
                }
            }
            Edge edge = frontier.get(random.nextInt(frontier.size()));
            connect(doors, edge.from, edge.direction);
        }
        doors.forEach((cell, mask) -> corridor(worldX(sign, cell.x), 31 + 9 * cell.z, mask));
    }

    private static int worldX(int sign, int column) {
        return (sign == 1 ? 18 : -9) + column * 9;
    }

    private static Cell connect(LinkedHashMap<Cell, Integer> doors, Cell cell, int d) {
        doors.merge(cell, 1 << d, (a,b) -> a | b);
        Cell next = cell.step(d);
        doors.put(next, 1 << (d ^ 2));
        return next;
    }

    private void corridor(int x, int z, int mask) {
        for (int turns = 0; turns < 4; turns++) {
            String name = switch (mask) {
                case 1 -> ENDS[random.nextInt(ENDS.length)];
                case 3 -> "corridor_corner";
                case 5 -> STRAIGHTS[random.nextInt(STRAIGHTS.length)];
                case 7 -> "corridor_t";
                case 15 -> "corridor_cross";
                default -> null;
            };
            if (name != null) {
                tile(name, x, z, turns);
                return;
            }
            mask = (mask >> 1) | ((mask & 1) << 3);
        }
        throw new IllegalStateException("Isolated corridor");
    }
}

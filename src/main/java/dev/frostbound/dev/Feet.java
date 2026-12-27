package dev.frostbound.dev;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * For the tests: where a player gets to in a building that is only drawn. It stands in the middle of a cell, is 1.8 blocks tall, walks up half a block, jumps up a whole one if there is room above its head, and climbs ladders.
 * Heights are counted in half blocks, so that the lower half of a step and its upper one are two places, and a ceiling over a flight of stairs is noticed.
 */
public final class Feet {
    /** The block at a place, or null where the drawing leaves the land alone. */
    public interface Cells { BlockState at(int x, int y, int z); }

    private static final double TALL = 1.8;
    private final Cells cells;
    /** What null stands for: something in the way, or nothing. */
    private final boolean solid;
    private final int reach, low, high;
    private final Map<BlockState, double[][]> shapes = new HashMap<>();
    private final Set<Long> been = new HashSet<>();
    private final ArrayDeque<int[]> open = new ArrayDeque<>();
    /** Whether it may jump up a whole block. Without that it only takes real stairs. */
    private boolean jumps = true;

    public Feet(Cells cells, boolean solid, int reach, int low, int high) {
        this.cells = cells;
        this.solid = solid;
        this.reach = reach;
        this.low = low;
        this.high = high;
    }

    public Feet withoutJumping() {
        jumps = false;
        return this;
    }

    private static final double[][] FULL = {{0, 1}}, NONE = {};

    /** The parts of a block that are in the way of somebody who comes through its middle, from the bottom up. */
    private double[][] shape(int x, int y, int z) {
        BlockState s = cells.at(x, y, z);
        if (s == null) return solid ? FULL : NONE;
        return shapes.computeIfAbsent(s, k -> {
            if (k.getBlock() instanceof DoorBlock || k.getBlock() instanceof FenceGateBlock) return NONE;
            return k.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs().stream()
                    .filter(b -> b.maxX > 0.3 && b.minX < 0.7 && b.maxZ > 0.3 && b.minZ < 0.7).map(b -> new double[] {b.minY, b.maxY}).toArray(double[][]::new);
        });
    }

    private boolean step(int x, int y, int z) {
        BlockState s = cells.at(x, y, z);
        return s != null && s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.BOTTOM;
    }

    /** Whether somebody who comes this way stands before the high side of a step. */
    private boolean high(int x, int y, int z, Direction way) {
        return step(x, y, z) && cells.at(x, y, z).getValue(StairBlock.FACING) == way.getOpposite();
    }

    private boolean climbs(int x, int y, int z) {
        BlockState s = cells.at(x, y, z);
        return s != null && (s.getBlock() instanceof LadderBlock || s.getBlock() instanceof TrapDoorBlock && s.getValue(TrapDoorBlock.OPEN) && climbs(x, y - 1, z));
    }

    /** Whether there is room for somebody with their feet at this height. The step under the feet does not count. */
    private boolean room(int x, int h, int z, double tall) {
        double feet = h / 2.0;
        for (int y = Math.floorDiv(h, 2) - 1; y < feet + tall; y++) {
            if ((h & 1) == 1 && y == Math.floorDiv(h, 2) && step(x, y, z)) continue;
            for (double[] b : shape(x, y, z)) if (y + b[1] > feet + 0.01 && y + b[0] < feet + tall) return false;
        }
        return true;
    }

    /** Whether something holds the feet at this height. */
    private boolean holds(int x, int h, int z) {
        int y = Math.floorDiv(h, 2);
        if ((h & 1) == 1 && step(x, y, z)) return true;
        if ((h & 1) == 0 && (climbs(x, y, z) || climbs(x, y - 1, z))) return true;
        for (int k = y - 1; k <= y; k++) for (double[] b : shape(x, k, z)) if (Math.ceil((k + b[1]) * 2 - 0.13) == h) return true;
        return false;
    }

    private static long key(int x, int h, int z) { return (long) (x + 4096) << 40 | (long) (h + 4096) << 20 | z + 4096; }

    private boolean go(int x, int h, int z) {
        if (Math.abs(x) > reach || Math.abs(z) > reach || h < 2 * low || h > 2 * high || !holds(x, h, z) || !room(x, h, z, TALL)) return false;
        if (been.add(key(x, h, z))) open.add(new int[] {x, h, z});
        return true;
    }

    /** Walks from a place, given by the cell the feet are in. */
    public Feet from(int x, int y, int z) {
        if (!go(x, 2 * y, z) && !go(x, 2 * y + 1, z)) return this;
        while (!open.isEmpty()) {
            int[] c = open.remove();
            int px = c[0], h = c[1], pz = c[2], py = Math.floorDiv(h, 2);
            if ((h & 1) == 0 && climbs(px, py, pz)) go(px, h + 2, pz);
            if ((h & 1) == 0 && climbs(px, py - 1, pz)) go(px, h - 2, pz);
            if (step(px, py, pz)) go(px, h + 1, pz);                                                       // from the front of a step to its back, and down again
            if (step(px, py - 1, pz) && (h & 1) == 0) go(px, h - 1, pz);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = px + d.getStepX(), nz = pz + d.getStepZ();
                if ((h & 1) == 1 || !high(nx, py, nz, d)) go(nx, h + 1, nz);
                if (jumps && room(px, h, pz, TALL + 1)) go(nx, h + 2, nz);
                for (int down = 0; down <= 6 && room(nx, h - down, nz, TALL); down++) if (go(nx, h - down, nz)) break;
            }
        }
        return this;
    }

    /** Whether it has stood with its feet in this cell. */
    public boolean been(int x, int y, int z) { return been.contains(key(x, 2 * y, z)) || been.contains(key(x, 2 * y + 1, z)); }

    /** Whether it has stood anywhere near. */
    public boolean near(int x, int y, int z, int arm) {
        for (int dx = -arm; dx <= arm; dx++) for (int dz = -arm; dz <= arm; dz++) for (int dy = -2; dy <= 1; dy++) if (been(x + dx, y + dy, z + dz)) return true;
        return false;
    }
}

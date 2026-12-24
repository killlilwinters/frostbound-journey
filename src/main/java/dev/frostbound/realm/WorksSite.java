package dev.frostbound.realm;

import dev.frostbound.castle.CloudBridge;
import dev.frostbound.castle.CloudIsland;
import dev.frostbound.castle.ConfectioneryWorks;
import dev.frostbound.castle.SkyRail;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** The Solstice Confectionery Works in the world: where they stand, what is where inside them, and the two ways that lead there. */
public final class WorksSite {
    /** The floor of the river hall, under the middle of the drawing. */
    public static final BlockPos CENTRE = new BlockPos(Reefs.WORKS_X, 92, Reefs.WORKS_Z);
    private static final int REACH = 74;
    /** The cloud before the gate begins here, in the coordinates of the building. */
    private static final int NOSE = -58;

    /** A place where the Sky-Rail's train stops: which way its nose looks there, and the rail further out where it comes into sight, nose first or not. */
    public record Stop(BlockPos rail, Direction heading, BlockPos entry, Direction there, boolean backwards) {}

    public static final Stop STATION = new Stop(at(ConfectioneryWorks.STATION), Direction.WEST, spot(SkyRail.STATION_ENTRY), Direction.WEST, true),
            HALT = new Stop(spot(SkyRail.HALT), Direction.WEST, spot(SkyRail.HALT_ENTRY), Direction.SOUTH, false);

    /** Somewhere along the cocoa pipeline, near enough to each other that filling it from all of these fills all of it. */
    public static final List<BlockPos> PIPELINE = everyFortieth();

    // All of this is drawn once, on first need. Nothing in it depends on the world's seed.
    private static final class Works {
        static final Drawing DRAWN = Drawing.of(new ConfectioneryWorks(false), CENTRE);
    }

    private static final class Ways {
        static final List<Drawing> LINE = new ArrayList<>();
        static final Drawing BRIDGE;

        static {
            for (int[] square : SkyRail.SQUARES) LINE.add(Drawing.of(new SkyRail(square[0], square[1], SkyRail.REACH), new BlockPos(square[0], SkyRail.MIDDLE, square[1])));
            var porch = Archipelago.PORCH;
            int from = porch.z() + CloudIsland.shore(porch.radius(), CENTRE.getX() - porch.x()) - 2, length = CENTRE.getZ() + NOSE + 2 - from;
            BRIDGE = Drawing.of(new CloudBridge(length, CENTRE.getY() - porch.top(), false, 1152, true), new BlockPos(CENTRE.getX(), porch.top(), from + length / 2));
        }
    }

    public static BlockPos at(int... local) { return CENTRE.offset(local[0], local[1], local[2]); }

    private static BlockPos spot(int[] world) { return new BlockPos(world[0], world[1], world[2]); }

    private static List<BlockPos> everyFortieth() {
        List<BlockPos> some = new ArrayList<>();
        var pipes = SkyRail.pipes();
        for (int i = 0; i < pipes.size(); i += 40) some.add(spot(pipes.get(i)));
        return List.copyOf(some);
    }

    /** Every cell of the building that is not air, in its own coordinates. */
    public static void each(BiConsumer<BlockPos, BlockState> what) {
        var canvas = Works.DRAWN.canvas();
        for (int x = -canvas.reach; x <= canvas.reach; x++) for (int z = -canvas.reach; z <= canvas.reach; z++) for (int y = -canvas.down; y <= canvas.up; y++) {
            int id = canvas.cell(x, y, z);
            if (id > 1) what.accept(new BlockPos(x, y, z), Works.DRAWN.states()[id]);
        }
    }

    /** What was built at this spot of the building, or null where it leaves the sky alone. */
    public static @Nullable BlockState drawn(int x, int y, int z) { return Works.DRAWN.at(at(x, y, z)); }

    /** Whatever of it may reach into this box. Far from it nothing has to be drawn. */
    static List<Drawing> near(BoundingBox clip) {
        List<Drawing> parts = new ArrayList<>(3);
        if (clip.intersects(CENTRE.getX() - REACH, CENTRE.getZ() - REACH, CENTRE.getX() + REACH, CENTRE.getZ() + REACH)) parts.add(Works.DRAWN);
        if (clip.intersects(SkyRail.HALT[0] - 60, -152, CENTRE.getX() - 30, -24)) parts.addAll(Ways.LINE);
        if (clip.intersects(CENTRE.getX() - 30, Archipelago.PORCH.z(), CENTRE.getX() + 30, CENTRE.getZ() + NOSE + 30)) parts.add(Ways.BRIDGE);
        return parts;
    }

    private WorksSite() {}
}

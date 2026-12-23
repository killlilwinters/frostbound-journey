package dev.frostbound.realm;

import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.SantaCitadel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Santa's Workshop Citadel in the world: where it stands and what is where inside it. */
public final class CitadelSite {
    /** The floor of the great hall under the Citadel's centre. */
    public static final BlockPos CENTRE = new BlockPos(0, 90, 24);
    static final BlockPos ANNEX = CENTRE.offset(SantaCitadel.ANNEX_X, SantaCitadel.ANNEX_Y, SantaCitadel.ANNEX_Z);
    public static final BlockPos KING = at(SantaCitadel.KING), SANTA = at(SantaCitadel.SANTA), CAVALRY = at(SantaCitadel.CAVALRY);
    public static final BoundingBox HALL = BoundingBox.fromCorners(at(SantaCitadel.HALL_MIN), at(SantaCitadel.HALL_MAX));

    /** Drawn once, on first need. Nothing in it depends on the world's seed. */
    private static final class Drawn {
        static final List<Drawing> PARTS = List.of(Drawing.of(new SantaCitadel(false, false), CENTRE), Drawing.of(new SantaCitadel(false, true), ANNEX));
    }

    public static BlockPos at(int[] local) { return CENTRE.offset(local[0], local[1], local[2]); }

    /** The Citadel and its mill. */
    static List<Drawing> parts() { return Drawn.PARTS; }

    /** Whether any of it may reach into this box; saves drawing it for the far islands. */
    static boolean near(BoundingBox clip) {
        return clip.intersects(CENTRE.getX() - SantaCitadel.SHORE, CENTRE.getZ() - SantaCitadel.SHORE, ANNEX.getX() + Canvas.R, CENTRE.getZ() + SantaCitadel.SHORE);
    }

    /** Every place where someone lives or keeps watch, with who it is. */
    static List<Canvas.Marker> residents() {
        var out = new ArrayList<Canvas.Marker>();
        for (var part : parts()) for (var m : part.canvas().markers)
            out.add(new Canvas.Marker(part.centre().getX() + m.x(), part.centre().getY() + m.y(), part.centre().getZ() + m.z(), m.name(), m.facing()));
        return out;
    }

    private CitadelSite() {}
}

package dev.frostbound.tale.world;

import dev.frostbound.nether.NetherModule;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CandleBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * A building made of wings that overlap. Whatever their number, the walls follow the outline of all of them together and the roofs run into each other, so a house
 * can be long, bent, crossed or stepped, as houses are that have grown. Storeys are four blocks high. Built on a {@link Plan} whose y = 0 is the floor.
 */
final class House {
    /** The stuff a house is made of. {@code ruin} is the share of it that has fallen in, from 0 to 1. */
    record Style(Function<Brush, BlockState> base, Function<Brush, BlockState> wall, Supplier<? extends Block> log, Supplier<? extends Block> plank, Supplier<? extends Block> stairs, Supplier<? extends Block> slab,
                 Supplier<? extends Block> fence, Supplier<? extends Block> roofStairs, Supplier<? extends Block> roofSlab, Supplier<? extends Block> roof, Supplier<? extends Block> door, Supplier<? extends Block> shutter,
                 Supplier<? extends Block> lamp, double ruin) {
        Style ruined(double share) {
            return new Style(base, wall, log, plank, stairs, slab, fence, roofStairs, roofSlab, roof, door, shutter, lamp, share);
        }
    }

    enum Room { TAVERN, OFFICE, STORE, BUNKS, KITCHEN, WORKSHOP, NETS, PARLOUR, STUDY, CELLS }

    private record Wing(int u0, int v0, int u1, int v1, int storeys, boolean alongU, boolean open, int cap) {
        boolean holds(int u, int v) {
            return u >= u0 && u <= u1 && v >= v0 && v <= v1;
        }

        /** Height of this wing's roof over a cell, or a very low number beside it. */
        int roof(int u, int v) {
            if (u < u0 - 1 || u > u1 + 1 || v < v0 - 1 || v > v1 + 1) return -99;
            double c = alongU ? (v0 + v1) / 2.0 : (u0 + u1) / 2.0, half = (alongU ? v1 - v0 : u1 - u0) / 2.0 + 1;
            return storeys * 4 + Math.min(cap, (int) Math.floor(half - Math.abs((alongU ? v : u) - c)));
        }

        /** Where a low roof is flat. */
        boolean deck(int u, int v) {
            double c = alongU ? (v0 + v1) / 2.0 : (u0 + u1) / 2.0, half = (alongU ? v1 - v0 : u1 - u0) / 2.0 + 1;
            return (int) Math.floor(half - Math.abs((alongU ? v : u) - c)) > cap;
        }
    }

    static final int STOREY = 4;
    /** Told of every house that goes up, so that a test can walk through it. */
    static java.util.function.Consumer<House> raised = h -> {};

    /** @param wall the foot of the chimney in the wall, @param in the way from there into the room */
    record Hearth(BlockPos wall, Direction in) {}

    final List<Hearth> hearths = new ArrayList<>();
    final Plan p;
    final Brush b;
    private final Style style;
    private final List<Wing> wings = new ArrayList<>();
    private final Set<BlockPos> taken = new HashSet<>();
    /** Fields of the timber that stay shut, because a chimney or a ladder is behind them. */
    private final Set<BlockPos> closed = new HashSet<>();
    private boolean iced, lived, sweet;
    private int cap = 99;
    private int minU = 99, maxU = -99, minV = 99, maxV = -99;

    House(Plan p, Style style) {
        this.p = p;
        this.b = p.b;
        this.style = style;
    }

    /** Snow on the ridge and along the edges of the roof, like the icing of a gingerbread house, and white drips under the eaves. For the lands where everything is sweet: blue ice would not go with their red. */
    House iced() {
        iced = true;
        return this;
    }

    /** Left a few days ago, not many years: no cobwebs. */
    House lived() {
        lived = true;
        return this;
    }

    /** Beds, rugs and cloth in the colors of spun sugar instead of the dark ones that other people have. */
    House sweet() {
        sweet = true;
        return this;
    }

    private DyeColor dye(DyeColor... usual) {
        return sweet ? b.any(DyeColor.PINK, DyeColor.YELLOW, DyeColor.MAGENTA, DyeColor.WHITE) : b.any(usual);
    }

    /** Whatever is added from now on gets a roof that rises two blocks and is flat from there on, as behind the tall fronts of a frontier street. */
    House low() {
        cap = 2;
        return this;
    }

    /** From wall to wall, both included. The ridge runs along the longer side. */
    House wing(int u0, int v0, int u1, int v1, int storeys) {
        return wing(u0, v0, u1, v1, storeys, u1 - u0 >= v1 - v0, false);
    }

    /** A roof on posts. */
    House shed(int u0, int v0, int u1, int v1) {
        return wing(u0, v0, u1, v1, 1, u1 - u0 >= v1 - v0, true);
    }

    House wing(int u0, int v0, int u1, int v1, int storeys, boolean alongU, boolean open) {
        wings.add(new Wing(u0, v0, u1, v1, storeys, alongU, open, cap));
        minU = Math.min(minU, u0);
        maxU = Math.max(maxU, u1);
        minV = Math.min(minV, v0);
        maxV = Math.max(maxV, v1);
        return this;
    }

    // ------------------------------------------------------------------------- the ground plan
    private boolean in(int u, int v, int storey) {
        for (Wing w : wings) if (w.storeys > storey && !w.open && w.holds(u, v)) return true;
        return false;
    }

    private boolean covered(int u, int v) {
        for (Wing w : wings) if (w.holds(u, v)) return true;
        return false;
    }

    private boolean wall(int u, int v, int storey) {
        if (!in(u, v, storey)) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (!in(u + x, v + z, storey)) return true;
        return false;
    }

    /** The way out through this stretch of wall, on the plan's own axes, or null at a corner. */
    private Direction out(int u, int v, int storey) {
        boolean e = in(u + 1, v, storey), w = in(u - 1, v, storey), n = in(u, v + 1, storey), s = in(u, v - 1, storey);
        if (e && w && n && !s) return p.ahead.getOpposite();
        if (e && w && s && !n) return p.ahead;
        if (n && s && e && !w) return p.right.getOpposite();
        if (n && s && w && !e) return p.right;
        return null;
    }

    private int top(int u, int v) {
        int most = -99;
        for (Wing w : wings) most = Math.max(most, w.roof(u, v));
        return most;
    }

    // ------------------------------------------------------------------------- building
    House raise() {
        int high = 0;
        for (int u = minU - 1; u <= maxU + 1; u++) for (int v = minV - 1; v <= maxV + 1; v++) high = Math.max(high, top(u, v));
        for (int u = minU - 1; u <= maxU + 1; u++) for (int v = minV - 1; v <= maxV + 1; v++) {
            if (top(u, v) < 0) continue;
            for (int y = high + 1; y >= 1; y--) p.clear(u, v, y);
            if (!covered(u, v)) continue;
            p.put(u, v, 0, wall(u, v, 0) ? style.base.apply(b) : style.plank.get().defaultBlockState());
            b.footing(p.at(u, v, -1), 9, () -> style.base.apply(b));
        }
        walls();
        roofs();
        raised.accept(this);
        return this;
    }

    private void walls() {
        for (int u = minU; u <= maxU; u++) for (int v = minV; v <= maxV; v++) {
            for (int s = 0; in(u, v, s); s++) {
                int y0 = s * STOREY;
                if (s > 0) p.put(u, v, y0, wall(u, v, s) ? beam(u, v, s) : style.plank.get().defaultBlockState());
                if (!wall(u, v, s)) continue;
                boolean corner = out(u, v, s) == null;
                for (int y = 1; y <= 3; y++) p.put(u, v, y0 + y, corner ? Brush.pillar(style.log, Direction.Axis.Y) : y == 1 && s == 0 ? style.base.apply(b) : style.wall.apply(b));
                if (!in(u, v, s + 1)) p.put(u, v, y0 + STOREY, beam(u, v, s));
            }
        }
        for (Wing w : wings) if (w.open) {                                                                 // posts, and a beam on them
            for (int u = w.u0; u <= w.u1; u++) for (int v = w.v0; v <= w.v1; v++) {
                boolean rim = u == w.u0 || u == w.u1 || v == w.v0 || v == w.v1;
                if (!rim || in(u, v, 0)) continue;
                boolean post = (u == w.u0 || u == w.u1) && ((v - w.v0) % 4 == 0 || v == w.v1) || (v == w.v0 || v == w.v1) && ((u - w.u0) % 4 == 0 || u == w.u1);
                if (post) for (int y = 1; y <= 3; y++) p.put(u, v, y, Brush.pillar(style.log, Direction.Axis.Y));
                p.put(u, v, STOREY, Brush.pillar(style.log, u == w.u0 || u == w.u1 ? p.ahead.getAxis() : p.right.getAxis()));
            }
        }
        for (int s = 0; s < 3; s++) for (int u = minU; u <= maxU; u++) for (int v = minV; v <= maxV; v++) {  // uprights between the windows
            Direction out = wall(u, v, s) ? out(u, v, s) : null;
            if (out == null) continue;
            int along = out.getAxis() == p.ahead.getAxis() ? u - minU : v - minV;
            if (along % 4 == 0) for (int y = 1; y <= 3; y++) p.put(u, v, s * STOREY + y, Brush.pillar(style.log, Direction.Axis.Y));
        }
    }

    private BlockState beam(int u, int v, int s) {
        Direction out = out(u, v, s);
        return Brush.pillar(style.log, out == null ? Direction.Axis.Y : out.getClockWise().getAxis());
    }

    private void roofs() {
        for (int u = minU - 1; u <= maxU + 1; u++) for (int v = minV - 1; v <= maxV + 1; v++) {
            Wing best = null;
            int y = -99;
            for (Wing w : wings) if (w.roof(u, v) > y) {
                y = w.roof(u, v);
                best = w;
            }
            if (best == null || y < 0) continue;
            int walls = 0;
            while (in(u, v, walls)) walls++;
            if (y <= walls * STOREY && walls > best.storeys) continue;                                      // a lower roof that ends at a higher wall
            double c = best.alongU ? (best.v0 + best.v1) / 2.0 : (best.u0 + best.u1) / 2.0, off = (best.alongU ? v : u) - c;
            Direction rise = best.alongU ? off > 0 ? p.ahead.getOpposite() : p.ahead : off > 0 ? p.right.getOpposite() : p.right;
            boolean gable = best.alongU ? u < best.u0 || u > best.u1 : v < best.v0 || v > best.v1;
            if (best.deck(u, v)) {
                p.put(u, v, y, style.roof.get().defaultBlockState());
                if (b.chance(0.8)) b.snow(p.at(u, v, y));
            } else if (Math.abs(off) < 0.3) {
                p.put(u, v, y - 1, gable ? Brush.pillar(style.log, best.alongU ? p.right.getAxis() : p.ahead.getAxis()) : style.roof.get().defaultBlockState());
                p.put(u, v, y, iced ? () -> Blocks.SMOOTH_QUARTZ_SLAB : style.roofSlab);
            } else {
                boolean rim = iced && (gable || (best.alongU ? v < best.v0 || v > best.v1 : u < best.u0 || u > best.u1));
                p.put(u, v, y, Brush.stairs(rim ? () -> Blocks.SMOOTH_QUARTZ_STAIRS : style.roofStairs, rise, false));
                if (gable && y - 1 > best.storeys * STOREY - 1) p.put(u, v, y - 1, Brush.stairs(style.roofStairs, rise.getOpposite(), true));
            }
            if (walls > 0 && wall(u, v, walls - 1)) for (int k = walls * STOREY + 1; k < y; k++) p.put(u, v, k, style.wall.apply(b));   // the gable
        }
    }

    // ------------------------------------------------------------------------- openings
    /** A door in the wall at (u, v), with a step and a lamp. Leaves it standing open sometimes, as people do who leave in a hurry. */
    House door(int u, int v) {
        Direction out = out(u, v, 0);
        if (out == null) return this;
        BlockState d = style.door.get().defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite()).setValue(DoorBlock.OPEN, b.chance(0.35));
        BlockPos sill = p.at(u, v, 1);
        p.set(sill, d);
        p.set(sill.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        p.set(sill.above(2), Brush.pillar(style.log, out.getClockWise().getAxis()));
        BlockPos step = sill.below().relative(out);
        if (b.isOpen(step)) b.force(step, style.base.apply(b));
        Doorway.lead(b, step.above(), out, () -> style.base.apply(b), style.plank, style.stairs);
        BlockPos lamp = sill.relative(out).above(2).relative(out.getClockWise());
        if (b.reach(lamp) && !Block.canSupportCenter(b.level(), lamp.above(), Direction.DOWN)) b.open(lamp.above(), Brush.pillar(style.log, out.getAxis()));      // no eaves here: the end of a beam sticks out of the wall
        b.open(lamp, Plan.hung(style.lamp));
        for (int k = 0; k <= 1; k++) {
            taken.add(sill.relative(out.getOpposite(), k + 1));
            taken.add(sill.relative(out, k + 1));
        }
        return this;
    }

    /** Panes in every field of the timber that has no door in it; some with shutters, some with none left. */
    House windows(double share) {
        for (int s = 0; s < 3; s++) for (int u = minU; u <= maxU; u++) for (int v = minV; v <= maxV; v++) {
            Direction out = wall(u, v, s) ? out(u, v, s) : null;
            if (out == null) continue;
            int along = out.getAxis() == p.ahead.getAxis() ? u - minU : v - minV;
            BlockPos q = p.at(u, v, s * STOREY + 2);
            if (along % 4 != 2 || !b.get(q).canOcclude() || !b.chance(share) || closed.contains(q) || b.get(q.below()).getBlock() instanceof DoorBlock) continue;
            boolean broken = b.chance(style.ruin * 0.8);
            for (int k = 0; k <= 1; k++) p.set(q.above(k), broken ? Brush.AIR : Blocks.GLASS_PANE.defaultBlockState());
            if (b.chance(0.6)) for (int side = -1; side <= 1; side += 2) for (int k = 0; k <= 1; k++) {
                if (b.chance(style.ruin * 0.6) || closed.contains(q.relative(out.getClockWise(), side))) continue;               // no shutter across a chimney
                b.open(q.above(k).relative(out).relative(out.getClockWise(), side), style.shutter.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out).setValue(TrapDoorBlock.OPEN, true));
            }
        }
        return this;
    }

    /**
     * A fireplace on the wall at (u, v). The fire lies in the room, between two jambs and under a breast of bricks, with the wall behind it; the chimney goes up inside the wall, so nothing of it
     * stands about in the rooms above. {@code lit}: somebody still keeps the fire. Call it before {@link #windows}, which leave the chimney alone.
     */
    House hearth(int u, int v, boolean lit) {
        Direction out = out(u, v, 0);
        if (out == null) return this;
        Direction in = out.getOpposite();
        BlockState bricks = Blocks.BRICKS.defaultBlockState();
        BlockPos wall = p.at(u, v, 1), fire = wall.relative(in);
        hearths.add(new Hearth(wall, in));
        int head = top(u, v) + 2;
        for (int y = 1; y <= head; y++) p.put(u, v, y, y == head ? Blocks.BRICK_WALL.defaultBlockState() : bricks);
        for (int s = 0; s < 3; s++) closed.add(p.at(u, v, s * STOREY + 2));
        for (int side = -1; side <= 1; side++) {
            BlockPos back = wall.relative(in.getClockWise(), side), front = back.relative(in, 2);
            closed.add(back.above());
            for (int y = 0; y <= 1; y++) if (b.get(back.above(y)).canOcclude()) p.set(back.above(y), bricks);          // the foot of the chimney is broader, as one sees from outside
            if (!b.get(front).canOcclude()) p.set(front.below(), bricks);                                            // no sparks on the floorboards
            taken.add(front);
            BlockPos jamb = back.relative(in);
            if (b.get(jamb).canOcclude() || taken.contains(jamb)) continue;
            p.set(jamb.below(), bricks);
            for (int y = 0; y <= 2; y++) p.set(jamb.above(y), side == 0 && y < 2 ? Brush.AIR : bricks);
            if (b.get(jamb.above(3)).isAir()) p.set(jamb.above(3), side == 0 ? Brush.stairs(() -> Blocks.BRICK_STAIRS, out, false) : Plan.slab(Blocks.BRICK_SLAB, false));     // no ceiling here: the breast runs back to the wall
            taken.add(jamb);
        }
        p.set(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit).setValue(CampfireBlock.FACING, in));
        return this;
    }

    /** A ladder to the floor above on the inside of the wall at (u, v), {@code storey} being the one it starts from. Where no ladder can hang there, it takes the nearest wall that has room for one. */
    House ladder(int u, int v, int storey) {
        if (!climbable(u, v, storey)) {
            int least = Integer.MAX_VALUE, atU = u, atV = v;
            for (int x = minU; x <= maxU; x++) for (int z = minV; z <= maxV; z++) {
                int far = (x - u) * (x - u) + (z - v) * (z - v);
                if (far >= least || !climbable(x, z, storey)) continue;
                least = far;
                atU = x;
                atV = z;
            }
            if (least == Integer.MAX_VALUE) return this;
            u = atU;
            v = atV;
        }
        Direction in = out(u, v, storey).getOpposite();
        BlockPos foot = p.at(u, v, storey * STOREY + 1).relative(in);
        for (int y = 0; y < STOREY; y++) p.set(foot.above(y), Plan.ladder(in));
        closed.add(p.at(u, v, storey * STOREY + 2));
        for (int s = 0; s <= 1; s++) {
            taken.add(foot.above(s * STOREY));
            taken.add(foot.above(s * STOREY).relative(in));
        }
        return this;
    }

    /** Whether a ladder can hang inside this stretch of wall, all the way up, and come out in a room of the next storey. */
    private boolean climbable(int u, int v, int storey) {
        Direction out = out(u, v, storey);
        if (out == null) return false;
        int x = u + (out == p.right ? -1 : out == p.right.getOpposite() ? 1 : 0), z = v + (out == p.ahead ? -1 : out == p.ahead.getOpposite() ? 1 : 0);
        if (!in(x, z, storey) || wall(x, z, storey) || !in(x, z, storey + 1) || wall(x, z, storey + 1)) return false;
        BlockPos foot = p.at(x, z, storey * STOREY + 1);
        for (int s = 0; s <= 1; s++) if (taken.contains(foot.above(s * STOREY)) || taken.contains(foot.above(s * STOREY).relative(out.getOpposite()))) return false;
        for (int y = 0; y < STOREY; y++) if (!b.get(p.at(u, v, storey * STOREY + 1 + y)).canOcclude()) return false;
        return true;
    }

    private boolean chimney(int u, int v) {
        for (Hearth h : hearths) if (h.wall.getX() == p.at(u, v, 1).getX() && h.wall.getZ() == p.at(u, v, 1).getZ()) return true;
        return false;
    }

    /** What the winters have done: holes in the roof with a drift beneath them, cobwebs, icicles along the eaves. */
    House weather() {
        int holes = (int) Math.round(style.ruin * (maxU - minU + 1) * (maxV - minV + 1) / 14.0);
        for (int k = 0; k < holes; k++) {
            int u = b.in(minU, maxU), v = b.in(minV, maxV);
            double r = 0.9 + 1.4 * b.random().nextDouble();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (Math.hypot(x, z) > r || !covered(u + x, v + z) || chimney(u + x, v + z)) continue;
                int y = top(u + x, v + z);
                for (int d = -1; d <= 1; d++) p.clear(u + x, v + z, y + d);
                BlockPos floor = p.at(u + x, v + z, 1);
                if (!b.get(floor).isAir() || !b.get(floor.below()).canOcclude()) continue;
                BlockState drift = Plan.drift(b.in(1, 4));
                if (!taken.contains(floor)) b.force(floor, drift);
            }
        }
        if (holes > 0) for (int u = minU - 1; u <= maxU + 1; u++) for (int v = minV - 1; v <= maxV + 1; v++) for (int y = -1; y <= 1; y++) {
            BlockPos q = p.at(u, v, top(u, v) + y);
            if (top(u, v) > 0 && !b.get(q).isAir() && b.alone(q)) p.clear(u, v, top(u, v) + y);                    // what two holes have left between them comes down as well
        }
        for (int u = minU - 1; u <= maxU + 1; u++) for (int v = minV - 1; v <= maxV + 1; v++) {
            if (covered(u, v) || top(u, v) < 0 || !b.chance(0.16)) continue;
            BlockPos under = p.at(u, v, top(u, v) - 1);
            if (!b.get(under).isAir() || !b.get(under.above()).canOcclude() || taken.contains(p.at(u, v, 1))) continue;      // nobody lets an icicle grow in front of the own door
            if (iced) b.open(under, dev.frostbound.registry.ModBlocks.ICING_DRIP);
            else b.icicle(under, b.in(1, 2));
        }
        for (int k = 0; k < (iced || lived ? 0 : 5); k++) {                                                 // the sweet lands have been empty for a few days only
            int u = b.in(minU, maxU), v = b.in(minV, maxV);
            if (in(u, v, 0) && !wall(u, v, 0) && Direction.stream().anyMatch(d -> b.get(p.at(u, v, 3).relative(d)).canOcclude())) web(u, v);
        }
        return this;
    }

    /** A cobweb in the nearest corner under the ceiling, never in front of the fire or over a ladder. */
    private void web(int u, int v) {
        BlockPos corner = null;
        int least = Integer.MAX_VALUE;
        for (int x = minU; x <= maxU; x++) for (int z = minV; z <= maxV; z++) {
            int far = (x - u) * (x - u) + (z - v) * (z - v);
            BlockPos q = p.at(x, z, 3);
            if (far >= least || !in(x, z, 0) || wall(x, z, 0) || taken.contains(p.at(x, z, 1)) || !b.get(q).isAir()) continue;
            if (Direction.stream().filter(d -> b.get(q.relative(d)).canOcclude()).count() < 2) continue;
            least = far;
            corner = q;
        }
        if (corner != null) p.set(corner, Blocks.COBWEB.defaultBlockState());
    }

    // ------------------------------------------------------------------------- rooms
    /** Fills the rooms of one storey, within the given corner cells, with what such a room had in it. {@code table} is the loot of its chest, or null. */
    House furnish(Room room, int storey, int u0, int v0, int u1, int v1, String table) {
        int y = storey * STOREY + 1;
        List<BlockPos> walls = new ArrayList<>(), middle = new ArrayList<>();
        List<Direction> faces = new ArrayList<>();
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (!in(u, v, storey) || wall(u, v, storey)) continue;
            BlockPos q = p.at(u, v, y);
            if (taken.contains(q) || !b.isOpen(q) || !b.get(q.below()).canOcclude()) continue;
            Direction against = null;
            for (Direction d : Direction.Plane.HORIZONTAL) if (b.get(q.relative(d)).canOcclude() && b.get(q.relative(d).above()).canOcclude()) against = d;
            if (against == null) middle.add(q);
            else {
                walls.add(q);
                faces.add(against.getOpposite());
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < walls.size(); i++) order.add(i);
        Collections.shuffle(order, new java.util.Random(b.random().nextLong()));
        boolean chest = table != null;
        int k = 0;
        for (int i : order) {
            BlockPos q = walls.get(i);
            Direction face = faces.get(i);
            if (!b.isOpen(q) || taken.contains(q)) continue;
            if (chest) {
                p.set(q, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face));
                b.stock(q, table);
                chest = false;
                taken.add(q.relative(face));
                continue;
            }
            if (!b.chance(0.72)) continue;
            piece(room, q, face, k++);
        }
        centre(room, middle, y);
        if (!middle.isEmpty()) {
            BlockPos lamp = middle.get(middle.size() / 2).above(2);
            int room2 = 0;
            while (room2 < 5 && b.get(lamp.above(room2)).isAir()) room2++;
            if (room2 < 5 && b.get(lamp.above(room2)).canOcclude()) b.hang(lamp.above(room2 - 1), Math.max(0, room2 - 2), style.lamp);
        }
        return this;
    }

    private static BlockState barrel(Direction d) {
        return Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, d);
    }

    private void piece(Room room, BlockPos q, Direction face, int k) {
        BlockState shelf = Blocks.BOOKSHELF.defaultBlockState();
        switch (room) {
            case TAVERN -> {
                switch (k % 5) {
                    case 0, 1 -> {                                                                         // casks on their side, one on the other
                        p.set(q, barrel(face));
                        if (b.chance(0.6)) p.set(q.above(), barrel(face));
                    }
                    case 2 -> bench(q, face);
                    case 3 -> {
                        p.set(q, style.plank.get().defaultBlockState());
                        b.open(q.above(), Clutter.keepsake(q, face, b.chance(0.5) ? Blocks.FLOWER_POT.defaultBlockState() : Plan.candles(b.in(1, 3))));
                    }
                    default -> p.set(q, b.chance(0.5) ? Blocks.CAULDRON.defaultBlockState() : barrel(Direction.UP));
                }
            }
            case OFFICE, STUDY -> {
                switch (k % 6) {
                    case 0, 3 -> {
                        for (int h = 0; h <= b.in(1, 2); h++) p.set(q.above(h), shelf);
                    }
                    case 1 -> {
                        p.set(q, Brush.stairs(style.stairs, face.getOpposite(), true));                    // a writing desk
                        b.open(q.above(), b.chance(0.5) ? Plan.candles(1) : tomes());
                    }
                    case 2 -> p.set(q, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                    case 4 -> p.set(q, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState());
                    default -> p.set(q, room == Room.OFFICE ? barrel(Direction.UP) : Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
                }
            }
            case STORE -> {
                int pile = b.in(1, 3);
                for (int h = 0; h < pile; h++) {
                    if (!b.isOpen(q.above(h))) break;
                    p.set(q.above(h), b.any(barrel(Direction.UP), barrel(face), CandleBlocks.WAX_SEALED_CRATE.get().defaultBlockState(), CandleBlocks.WAX_SEALED_CRATE.get().defaultBlockState(), Blocks.HAY_BLOCK.defaultBlockState()));
                }
            }
            case BUNKS -> {
                Direction along = face.getClockWise();
                BlockPos head = q.relative(along);
                boolean free = b.isOpen(head) && !taken.contains(head) && b.get(head.below()).canOcclude() && b.get(head.relative(face.getOpposite())).canOcclude();
                if (free && k % 2 == 0) {
                    BlockState bed = Blocks.BED.pick(dye(DyeColor.CYAN, DyeColor.RED, DyeColor.GREEN, DyeColor.BROWN, DyeColor.LIGHT_GRAY)).defaultBlockState().setValue(BedBlock.FACING, along);
                    p.set(q, bed.setValue(BedBlock.PART, BedPart.FOOT));
                    p.set(head, bed.setValue(BedBlock.PART, BedPart.HEAD));
                } else if (k % 4 == 1) p.set(q, barrel(Direction.UP));
                else if (k % 4 == 3) {
                    p.set(q, style.fence.get().defaultBlockState());                                         // a night table
                    b.open(q.above(), Plan.candles(1));
                }
            }
            case KITCHEN -> p.set(q, switch (k % 7) {
                case 0 -> Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face);
                case 1 -> Blocks.CRAFTING_TABLE.defaultBlockState();
                case 2 -> Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 2);
                case 3 -> barrel(Direction.UP);
                case 4 -> Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face);
                case 5 -> Blocks.COMPOSTER.defaultBlockState();
                default -> Brush.stairs(style.stairs, face.getOpposite(), true);
            });
            case WORKSHOP -> p.set(q, switch (k % 8) {
                case 0 -> Blocks.CRAFTING_TABLE.defaultBlockState();
                case 1 -> Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face.getClockWise());
                case 2 -> Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                    .setValue(HorizontalDirectionalBlock.FACING, face);
                case 3 -> Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, face.getClockWise().getAxis());
                case 4 -> Blocks.SMITHING_TABLE.defaultBlockState();
                case 5 -> barrel(Direction.UP);
                case 6 -> Blocks.FLETCHING_TABLE.defaultBlockState();
                default -> Brush.stairs(style.stairs, face.getOpposite(), true);
            });
            case NETS -> {
                if (k % 3 == 0) p.set(q, Blocks.LOOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
                else if (k % 3 == 1) p.set(q, Blocks.WOOL.pick(dye(DyeColor.WHITE, DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.RED)).defaultBlockState());
                else p.set(q, barrel(Direction.UP));
            }
            case PARLOUR -> {
                switch (k % 5) {
                    case 0 -> bench(q, face);
                    case 1 -> {
                        for (int h = 0; h <= 1; h++) p.set(q.above(h), shelf);
                    }
                    case 2 -> {
                        p.set(q, style.plank.get().defaultBlockState());
                        b.open(q.above(), Clutter.keepsake(q, face, Blocks.FLOWER_POT.defaultBlockState()));
                    }
                    case 3 -> p.set(q, Blocks.LOOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
                    default -> p.set(q, barrel(Direction.UP));
                }
            }
            case CELLS -> {
                if (k % 3 == 0) p.set(q, Blocks.HAY_BLOCK.defaultBlockState());
                else if (k % 3 == 1) p.set(q, Blocks.CAULDRON.defaultBlockState());
            }
        }
        taken.add(q);
    }

    private BlockState tomes() {
        return ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, b.in(1, 2)).setValue(HorizontalDirectionalBlock.FACING, b.side());
    }

    private void bench(BlockPos q, Direction face) {
        p.set(q, Brush.stairs(style.stairs, face.getOpposite(), false));
    }

    /** Tables with chairs round them, and what was on them that evening. */
    private void centre(Room room, List<BlockPos> middle, int y) {
        int tables = switch (room) {
            case TAVERN -> 5;
            case PARLOUR, KITCHEN, STUDY, OFFICE -> 1;
            case NETS, WORKSHOP -> 2;
            default -> 0;
        };
        List<BlockPos> spots = new ArrayList<>(middle);
        Collections.shuffle(spots, new java.util.Random(b.random().nextLong()));
        for (BlockPos q : spots) {
            if (tables == 0) break;
            boolean room2 = true;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) room2 &= b.isOpen(q.offset(x, 0, z)) && !taken.contains(q.offset(x, 0, z));
            if (!room2) continue;
            tables--;
            p.set(q, style.fence.get().defaultBlockState());
            p.set(q.above(), room == Room.NETS || room == Room.WORKSHOP ? Plan.slab(style.slab, false) : Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
            if (room == Room.NETS || room == Room.WORKSHOP) p.set(q.above(), Blocks.CARPET.pick(dye(DyeColor.WHITE, DyeColor.RED, DyeColor.LIGHT_GRAY)).defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!b.chance(room == Room.TAVERN ? 0.7 : 0.55)) continue;
                boolean tipped = b.chance(0.12);                                                           // a chair somebody jumped up from
                p.set(q.relative(d), Brush.stairs(style.stairs, tipped ? d.getClockWise() : d, tipped));
            }
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) taken.add(q.offset(x, 0, z));
        }
        if (room == Room.PARLOUR || room == Room.OFFICE || room == Room.BUNKS) {
            DyeColor c = dye(DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE, DyeColor.BROWN);
            for (BlockPos q : middle) if (b.get(q).isAir() && b.chance(0.7)) b.force(q, Blocks.CARPET.pick(c).defaultBlockState());
        }
    }

    /** One more thing at a place of its own; nothing else is put there afterwards. */
    House keep(int u, int v, int y, BlockState s) {
        p.put(u, v, y, s);
        taken.add(p.at(u, v, y));
        return this;
    }

    /** What is wrong with it for somebody who has walked wherever {@code feet} says: a storey nobody can get to, or a fire that is not in a fireplace. */
    List<String> faults(Set<BlockPos> feet) {
        List<String> wrong = new ArrayList<>();
        for (int s = 0; s < 3; s++) {
            int room = 0, reached = 0;
            for (int u = minU; u <= maxU; u++) for (int v = minV; v <= maxV; v++) {
                BlockPos q = p.at(u, v, s * STOREY + 1);
                if (!in(u, v, s) || wall(u, v, s) || !b.get(q).isAir() || b.get(q.below()).getCollisionShape(b.level(), q.below()).isEmpty()) continue;
                room++;
                if (feet.contains(q)) reached++;
            }
            if (room > 0 && reached * 2 < room) wrong.add("storey " + s + ": " + reached + " of " + room + " places can be reached");
        }
        for (int u = minU; u <= maxU; u++) for (int v = minV; v <= maxV; v++) {
            BlockPos q = p.at(u, v, 3);
            if (b.get(q).is(Blocks.COBWEB) && Direction.stream().filter(d -> b.get(q.relative(d)).canOcclude()).count() < 2) wrong.add("a cobweb in the middle of the room at " + HouseTests.at(q));
        }
        for (Hearth h : hearths) {
            BlockPos fire = h.wall.relative(h.in), front = fire.relative(h.in);
            String at = " of the hearth at " + HouseTests.at(h.wall);
            if (!(b.get(fire).getBlock() instanceof CampfireBlock)) wrong.add("no fire in the fireplace" + at);
            if (!b.get(fire.above()).isAir()) wrong.add("something over the fire" + at);
            for (int y = 0; y <= 3; y++) if (!b.get(h.wall.above(y)).canOcclude()) wrong.add("a hole in the back" + at);
            for (int side = -1; side <= 1; side += 2) for (int y = 0; y <= 1; y++) if (!b.get(fire.above(y).relative(h.in.getClockWise(), side)).canOcclude()) wrong.add("a gap in the side" + at);
            if (!b.get(fire.above(2)).canOcclude()) wrong.add("no breast" + at);
            if (!feet.contains(front)) wrong.add("no way to the front" + at);
            if (b.get(front).is(Blocks.SNOW)) wrong.add("snow in front" + at);
            int up = 1;
            while (b.get(h.wall.above(up)).is(Blocks.BRICKS)) up++;
            if (!b.get(h.wall.above(up)).is(Blocks.BRICK_WALL) || !b.get(h.wall.above(up + 1)).isAir()) wrong.add("no head on the chimney, but " + b.get(h.wall.above(up)).getBlock().getName().getString() + " " + up + " up" + at);
        }
        return wrong;
    }

    BlockState half() {
        return style.shutter.get().defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
    }

    static BlockState icicle() {
        return NetherModule.EVERFROST_ICICLE.get().defaultBlockState();
    }
}

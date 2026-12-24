package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.jspecify.annotations.Nullable;

/** The Praline Badlands: caramel falls down the banded cliffs, truffle gold in the walls, the shafts of the diggers, spires, pale pines on the rims, and what lies about between them. */
final class Praline {
    /** The highest block of the river. */
    static final int LEVEL = CocoaValley.LEVEL;
    static final Supplier<Block> LOG = () -> Blocks.DARK_OAK_LOG, POST = () -> Blocks.STRIPPED_DARK_OAK_LOG, PLANKS = () -> Blocks.DARK_OAK_PLANKS, SLAB = () -> Blocks.DARK_OAK_SLAB, SEAT = () -> Blocks.DARK_OAK_STAIRS, FENCE = () -> Blocks.DARK_OAK_FENCE;
    static final Supplier<Block> FUDGE = SweetBlocks.STRATA.get("dark_fudge_terracotta"), MILK = SweetBlocks.STRATA.get("milk_chocolate_stone"), BUTTERSCOTCH = SweetBlocks.STRATA.get("butterscotch_band_block"), WHITE = SweetBlocks.STRATA.get("white_chocolate_strata"),
        ALMOND = SweetBlocks.STRATA.get("toasted_almond_rock");
    private static final int NONE = Settlement.NONE;

    private Praline() {}

    // ------------------------------------------------------------------------- the lie of the land
    static boolean band(BlockState s) {
        return s.is(FUDGE.get()) || s.is(MILK.get()) || s.is(BUTTERSCOTCH.get()) || s.is(WHITE.get()) || s.is(ALMOND.get());
    }

    static boolean rock(BlockState s) {
        return band(s) || s.is(SweetBlocks.GOLDEN_TRUFFLE_ORE) || Chasm.natural(s);
    }

    static boolean soft(BlockState s) {
        return Chasm.soft(s);
    }

    static boolean land(Brush b, BlockPos p) {
        return b.level().getBiome(p).is(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS);
    }

    private static Noise line(RandomState state) {
        return state.getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
    }

    /** The point in the middle of the river that is nearest to this one, or null if there is none near. */
    static @Nullable BlockPos river(RandomState state, int x, int z) {
        Noise line = line(state);
        double px = x, pz = z;
        for (int k = 0; k < 18; k++) {
            double here = line.get(px, 0, pz), gx = (line.get(px + 1, 0, pz) - line.get(px - 1, 0, pz)) / 2, gz = (line.get(px, 0, pz + 1) - line.get(px, 0, pz - 1)) / 2;
            if (Math.abs(here) < 0.0012) return new BlockPos((int) Math.round(px), LEVEL, (int) Math.round(pz));
            double steep = Math.max(1e-7, gx * gx + gz * gz), step = Math.clamp(-here / steep, -10 / Math.sqrt(steep), 10 / Math.sqrt(steep));
            px += gx * step;
            pz += gz * step;
            if (Math.abs(px - x) > 60 || Math.abs(pz - z) > 60) return null;
        }
        return null;
    }

    static double[] slope(RandomState state, int x, int z) {
        Noise line = line(state);
        return new double[] {(line.get(x + 3, 0, z) - line.get(x - 3, 0, z)) / 6, (line.get(x, 0, z + 3) - line.get(x, 0, z - 3)) / 6};
    }

    /** Whether people have built here already. */
    static boolean taken(Brush b, int margin) {
        return WaferArch.built(b, margin) || AlmondGulch.near(b, margin);
    }

    /** One chunk out of every square of {@code n} by {@code n}. */
    private static boolean chosen(Brush b, int n, int salt) {
        int cx = b.at().getX() >> 4, cz = b.at().getZ() >> 4;
        RandomSource dice = Chasm.dice(b.level().getSeed(), Math.floorDiv(cx, n), Math.floorDiv(cz, n), salt);
        int i = dice.nextInt(n), j = dice.nextInt(n);
        return Math.floorMod(cx, n) == i && Math.floorMod(cz, n) == j;
    }

    /** How high the ground lies in this column of the plan, counted from its floor; -99 out of reach. */
    private static int high(Plan p, int u, int v) {
        BlockPos q = p.at(u, v, 0);
        int y = p.b.ground(q.getX(), q.getZ(), NONE);
        return y == NONE ? -99 : y - p.o.getY();
    }

    /** A place in this chunk at the foot of a cliff, looking away from it, or null. {@code high} is the least the cliff may measure. */
    private static @Nullable Plan foot(Brush b, int tries, int back, int front, int high) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        for (int t = 0; t < tries; t++) {
            int x = x0 + b.in(0, 15), z = z0 + b.in(0, 15), y = b.ground(x, z, NONE);
            BlockPos at = new BlockPos(x, y, z);
            if (y <= LEVEL + 1 || y > LEVEL + 14 || !rock(b.get(at)) || !land(b, at) || !b.level().getFluidState(at.above()).isEmpty()) continue;
            for (Direction out : Direction.Plane.HORIZONTAL.shuffledCopy(b.random())) {
                Plan p = new Plan(b.moved(at), at, out);
                if (high(p, 0, -2) < high || high(p, 0, 3) > 1 || high(p, 0, 7) > 2 || !b.reach(p.at(0, front, 0)) || !b.reach(p.at(0, -back, 0)) || taken(p.b, 5)) continue;
                return p;
            }
        }
        return null;
    }

    private static BlockState soil(Brush b) {
        return (b.chance(0.85) ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState();
    }

    private static boolean loose(BlockState s) {
        return soft(s) || !s.getFluidState().isEmpty();
    }

    /** Takes away whatever rises above {@code from} in this column. */
    private static void cut(Plan p, int u, int v, int from) {
        for (int y = Math.max(high(p, u, v), from + 6); y > from; y--) {
            BlockState s = p.get(u, v, y);
            if (!s.isAir() && (rock(s) || soft(s))) p.clear(u, v, y);
        }
    }

    // ------------------------------------------------------------------------- the caramel falls
    /** From the rim down to the shelf, from the shelf into a pool on the floor of the canyon, and out of it in small steps to the river. */
    static boolean fall(Brush b) {
        if (!chosen(b, 2, 7101)) return false;
        Plan p = foot(b, 120, 15, 15, 12);
        if (p == null || CocoaValley.wet(b, p.at(0, 5, 0))) return false;
        int wide = b.in(3, 4), l = -(wide / 2), r = l + wide - 1;
        int[] low = new int[16];
        for (int k = 0; k < 16; k++) {
            low[k] = 999;
            for (int u = l; u <= r; u++) low[k] = Math.min(low[k], high(p, u, -k));
        }
        int brink = 1;
        while (brink < 8 && low[brink] < 12) brink++;
        if (brink == 8) return false;
        int rim = brink + 1;
        while (rim < 12 && low[rim] < low[brink] + 11) rim++;
        boolean twice = rim < 12;
        int shelf = low[brink];
        for (int u = l; u <= r; u++) for (int k = -3; k < brink; k++) cut(p, u, -k, 0);
        if (twice) {
            for (int u = l; u <= r; u++) for (int k = brink; k < rim; k++) cut(p, u, -k, shelf);
            pond(p, l, r, rim, Math.min(15, rim + 4), low[rim]);
            drop(p, l, r, rim - 1, low[rim], shelf);
        }
        pond(p, l, r, brink, twice ? rim - 1 : brink + 4, shelf);
        drop(p, l, r, brink - 1, shelf, 0);
        pool(p, 1 - brink);
        p.finish();
        return true;
    }

    private static void drop(Plan p, int l, int r, int k, int from, int to) {
        for (int u = l; u <= r; u++) for (int y = from; y > to; y--) p.put(u, -k, y, PipeWorks.falling(PipeWorks.caramel()));
    }

    /** Still caramel behind a brink, level with it, a little wider than what runs over. */
    private static void pond(Plan p, int l, int r, int from, int to, int y) {
        Brush b = p.b;
        Set<Long> in = new HashSet<>();
        for (int k = from; k <= to; k++) for (int u = l - 1; u <= r + 1; u++) {
            if (u >= l && u <= r ? k == to && to > from + 1 && b.chance(0.4) : k == from || b.chance(0.35)) continue;
            in.add(BlockPos.asLong(u, 0, k));
        }
        for (long c : in) {
            int u = BlockPos.getX(c), k = BlockPos.getZ(c);
            cut(p, u, -k, y);
            p.put(u, -k, y, PipeWorks.caramel());
            for (int d = 1; d <= 2; d++) if (loose(p.get(u, -k, y - d))) p.put(u, -k, y - d, soil(b));
        }
        for (long c : in) for (Direction d : Direction.Plane.HORIZONTAL) {
            int u = BlockPos.getX(c) + d.getStepX(), k = BlockPos.getZ(c) + d.getStepZ();
            if (in.contains(BlockPos.asLong(u, 0, k)) || k < from || !loose(p.get(u, -k, y))) continue;
            p.put(u, -k, y, soil(b));
            if (loose(p.get(u, -k, y - 1))) p.put(u, -k, y - 1, soil(b));
        }
    }

    /** The pool at the foot, {@code v0} being where the caramel comes down. Its banks stand a step or two above the ground on the side of the valley. */
    private static void pool(Plan p, int v0) {
        Brush b = p.b;
        double ru = b.in(8, 12) / 2.0, rv = b.in(7, 9) / 2.0, turn = b.turn();
        int mid = v0 + (int) rv;
        Set<Long> in = new HashSet<>();
        for (int ring = 0; ring < 3; ring++) for (int u = -9; u <= 9; u++) for (int v = v0; v <= mid + 9; v++) {
            double d = Math.hypot(u / ru, (v - mid) / rv) + 0.13 * Math.sin(3 * Math.atan2(v - mid, u) + turn);
            int g = high(p, u, v);
            if (g == -99 || g > 7 || ring != (d <= 1 ? 0 : d <= 1.45 ? 1 : d <= 2 ? 2 : 3)) continue;
            BlockState above = p.get(u, v, 1);
            if (ring == 0) {
                if (!above.getFluidState().isEmpty()) continue;                                            // the fall itself
                cut(p, u, v, 0);
                p.put(u, v, 0, PipeWorks.caramel());
                p.put(u, v, -1, d < 0.66 ? PipeWorks.caramel() : soil(b));
                for (int y = -2; y >= -3; y--) if (loose(p.get(u, v, y))) p.put(u, v, y, soil(b));
                in.add(BlockPos.asLong(u, 0, v));
            } else {
                int want = ring == 1 ? b.chance(0.3) ? 1 : 0 : b.chance(0.5) ? -1 : -2;
                if (g > (ring == 1 ? 3 : 2)) continue;
                for (int y = g + 1; y <= want; y++) p.put(u, v, y, soil(b));
            }
        }
        for (int u = -4; u <= 4; u++) if (!p.get(u, v0, 1).getFluidState().isEmpty()) {                       // and under the fall
            p.put(u, v0, 0, PipeWorks.caramel());
            if (loose(p.get(u, v0, -1))) p.put(u, v0, -1, soil(b));
            in.add(BlockPos.asLong(u, 0, v0));
        }
        dam(p, in, 0);
        stream(p, mid + (int) Math.round(rv * 0.7), 0);
    }

    private static void dam(Plan p, Set<Long> in, int y) {
        for (long c : in) for (Direction d : Direction.Plane.HORIZONTAL) {
            int u = BlockPos.getX(c) + d.getStepX(), v = BlockPos.getZ(c) + d.getStepZ();
            if (!in.contains(BlockPos.asLong(u, 0, v)) && soft(p.get(u, v, y))) p.put(u, v, y, soil(p.b));
        }
    }

    /** Two blocks wide, never uphill, with a small fall at every step of the ground, until it meets the river. */
    static void stream(Plan p, int v0, int level) {
        Brush b = p.b;
        int y = level, last = 0;
        double turn = b.turn(), wind = b.in(10, 22) / 10.0;
        for (int v = v0; ; v++) {
            int c = (int) Math.round(wind * (Math.sin((v - v0) * 0.34 + turn) - Math.sin(turn)));
            c = Math.clamp(c, last - 1, last + 1);
            if (!b.reach(p.at(c - 1, v + 1, 0)) || !b.reach(p.at(c + 2, v + 1, 0))) {
                for (int u = last - 1; u <= last + 2; u++) if (loose(p.get(u, v, y)) && b.reach(p.at(u, v, y))) p.put(u, v, y, soil(b));
                return;
            }
            boolean river = CocoaValley.wet(b, p.at(c, v, 0)) || CocoaValley.wet(b, p.at(c + 1, v, 0));
            int now = river ? LEVEL - p.o.getY() : Math.min(y, Math.max(LEVEL + 1 - p.o.getY(), Math.min(high(p, c, v), high(p, c + 1, v))));
            for (int u = c; u <= c + 1; u++) {
                for (int h = y; h > now; h--) p.put(u, v, h, PipeWorks.falling(PipeWorks.caramel()));
                if (river) continue;
                cut(p, u, v, y);
                p.put(u, v, now, PipeWorks.caramel());
                if (loose(p.get(u, v, now - 1))) p.put(u, v, now - 1, soil(b));
            }
            if (river) return;
            for (int u = Math.min(c, last) - 1; u <= Math.max(c, last) + 2; u++) if ((u < c || u > c + 1) && soft(p.get(u, v, now))) p.put(u, v, now, soil(b));
            for (int u = last; u <= last + 1; u++) if ((u < c || u > c + 1) && soft(p.get(u, v, y))) p.put(u, v, y, soil(b));
            y = now;
            last = c;
        }
    }

    // ------------------------------------------------------------------------- gold in the walls
    /** Truffle ore in clusters, wherever the frost has laid open a wall. */
    static boolean seams(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15, found = 0;
        for (int t = 0; t < 700 && found < 4; t++) {
            BlockPos p = new BlockPos(x0 + b.in(0, 15), b.in(65, 112), z0 + b.in(0, 15));
            if (!band(b.get(p))) continue;
            boolean bare = false;
            for (Direction d : Direction.Plane.HORIZONTAL) bare |= b.get(p.relative(d)).isAir();
            if (!bare || !land(b, p)) continue;
            vein(b, p, b.in(12, 21) / 10.0);
            found++;
        }
        return found > 0;
    }

    static void vein(Brush b, BlockPos at, double r) {
        int e = (int) Math.ceil(r);
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-e, -e, -e), at.offset(e, e, e))) {
            double d = Math.sqrt(q.distSqr(at));
            if (d <= r && band(b.get(q)) && b.chance(0.92 - 0.36 * d)) b.force(q.immutable(), SweetBlocks.GOLDEN_TRUFFLE_ORE);
        }
    }

    // ------------------------------------------------------------------------- pines, spires, rubble, icing
    /** Pale pines with snow on every bough. They stand together on the rims; down in the warmth there is only one here and there. */
    static boolean pine(Brush b) {
        BlockPos foot = b.at();
        int up = foot.getY() - LEVEL, h = b.in(7, 12);
        if (!rock(b.get(foot)) || up < 24 && b.chance(0.87) || b.unevenness(1) > 2 || !land(b, foot) || taken(b, 3)) return false;
        for (int y = 1; y <= h; y++) if (!b.isOpen(foot.above(y))) return false;
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-2, 2, -2), foot.offset(2, 4, 2))) if (!b.isOpen(p)) return false;
        b.force(foot, Blocks.DIRT.defaultBlockState());
        BlockState needles = TaleBlocks.SNOW_DUSTED_BONSAI_LEAVES.get().defaultBlockState();
        double widest = h > 9 ? 3.4 : 2.7;
        for (int y = b.in(2, 3); y < h; y += 3) {
            double r = Math.max(1.2, widest * (1 - 0.8 * y / h));
            Firs.layer(b, foot.above(y), r + 0.3, needles);
            Firs.layer(b, foot.above(y + 1), Math.max(1.0, r - 0.9), needles);
            if (y > h * 0.4) Firs.layer(b, foot.above(y + 2), 1.0, needles);                                  // toward the tip no trunk shows any more
        }
        for (int y = 1; y < h; y++) b.force(foot.above(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        b.open(foot.above(h), needles);
        b.open(foot.above(h + 1), needles);
        return true;
    }

    /** What the wind has left standing of a cliff: a banded spire. Its bands are those of the nearest wall. */
    static boolean spire(Brush b) {
        BlockPos foot = b.at();
        if (!rock(b.get(foot)) || !land(b, foot) || CocoaValley.wet(b, foot) || b.unevenness(2) > 3 || taken(b, 5)) return false;
        int high = b.in(5, 13);
        BlockPos wall = null;
        for (int far = 3; far <= 15 && wall == null; far++) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = foot.relative(d, far);
            if (wall == null && b.ground(q.getX(), q.getZ(), NONE) >= foot.getY() + high) wall = q;
        }
        if (wall == null) return false;
        double wide = b.in(9, 19) / 10.0, waist = b.in(3, 6) / 10.0;
        for (int y = 0; y <= high; y++) {
            BlockState s = b.get(wall.atY(foot.getY() + y));
            if (!band(s)) s = MILK.get().defaultBlockState();
            double r = wide * (1 - waist * Math.sin(Math.PI * Math.min(1, (y + 1.5) / high))) * (y == high ? 0.7 : 1) + (y < 2 ? 0.7 - 0.35 * y : 0);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                double d = Math.hypot(x - 0.2, z + 0.2);
                if (d > r + (b.chance(0.25) ? 0.4 : 0)) continue;
                BlockPos q = foot.offset(x, y, z);
                if (y == 0) b.footing(q.below(), 4, () -> soil(b));
                if (b.isOpen(q)) b.force(q, s);
            }
        }
        return true;
    }

    /** Broken off and lying at the foot of the cliffs. */
    static boolean rubble(Brush b) {
        BlockPos at = b.at();
        if (!rock(b.get(at)) || !land(b, at) || CocoaValley.wet(b, at) || taken(b, 4)) return false;
        boolean near = false;
        for (Direction d : Direction.Plane.HORIZONTAL) near |= b.ground(at.getX() + 4 * d.getStepX(), at.getZ() + 4 * d.getStepZ(), at.getY()) > at.getY() + 8;
        if (!near) return false;
        for (int k = b.in(2, 5); k > 0; k--) {
            int x = at.getX() + b.in(-4, 4), z = at.getZ() + b.in(-4, 4), y = b.ground(x, z, NONE);
            if (y == NONE || y > at.getY() + 2 || !rock(b.get(new BlockPos(x, y, z)))) continue;
            BlockState s = b.any(MILK, FUDGE, WHITE, ALMOND).get().defaultBlockState();
            double rx = 0.6 + 1.3 * b.random().nextDouble(), ry = 0.6 + b.random().nextDouble(), rz = 0.6 + 1.3 * b.random().nextDouble();
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
                BlockPos q = new BlockPos(x + dx, y + dy, z + dz);
                if (dx * dx / (rx * rx) + dy * dy / (ry * ry) + dz * dz / (rz * rz) <= 1.1 && b.isOpen(q) && !b.isOpen(q.below())) b.force(q, s);
            }
        }
        return true;
    }

    /** Icing that has run over the brinks and gone hard on its way down. */
    static boolean icing(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        for (int k = 0; k < 7; k++) {
            int x = x0 + b.in(0, 15), z = z0 + b.in(0, 15), y = b.ground(x, z, NONE);
            BlockPos p = new BlockPos(x, y, z);
            if (y < LEVEL + 6 || !rock(b.get(p)) || !land(b, p) || !b.level().getFluidState(p).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos lip = p.relative(d);
                if (!b.get(lip).isAir() || !b.get(lip.below(3)).isAir() || !b.reach(lip)) continue;
                // a ledge of a few blocks that sticks out, the same stuff as the ground behind it, and the icing in a row under its edge
                Direction along = d.getClockWise();
                for (int s = b.in(-2, 0), end = b.in(1, 3); s <= end; s++) {
                    BlockPos q = lip.relative(along, s), behind = p.relative(along, s);
                    if (!rock(b.get(behind)) || !b.get(q).isAir() || !b.isOpen(behind.above())) continue;
                    b.force(q, b.get(behind));
                    if (b.chance(0.7)) Basin.vine(b, q.below(), b.in(1, 3));
                }
                break;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------- the shafts
    static BlockState rail(Direction along) {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, along.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
    }

    static void ore(Brush b, BlockPos at, Direction along, String loot) {
        if (!b.reach(at)) return;
        MinecartChest cart = EntityTypes.CHEST_MINECART.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (cart == null) return;
        cart.setInitialPos(at.getX() + 0.5, at.getY() + 0.06, at.getZ() + 0.5);
        cart.setYRot(along.toYRot());
        cart.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + loot)), b.random().nextLong());
        b.level().addFreshEntityWithPassengers(cart);
    }

    static boolean shaft(Brush b) {
        if (!chosen(b, 3, 7102)) return false;
        Plan p = foot(b, 140, 15, 7, 11);
        if (p == null) return false;
        dig(p, b.in(0, 5), "praline.shaft_" + b.in(1, 9));
        p.finish();
        return true;
    }

    /** A way into the cliff, propped with timber, with rails down the middle, and at the end of it a room. */
    static void dig(Plan p, int kind, String sign) {
        Brush b = p.b;
        int deep = b.in(8, 10), v0 = 0;
        while (v0 > -4 && !(rock(p.get(0, v0, 2)) && rock(p.get(2, v0, 3)) && rock(p.get(-2, v0, 3)) && rock(p.get(0, v0, 5)))) v0--;
        for (int v = v0 + 4; v >= v0 - deep; v--) {
            boolean inside = v <= v0;
            for (int u = -2; u <= 2; u++) {
                if (inside && Math.abs(u) == 2) continue;
                for (int y = 1; y <= (inside ? 3 : 4); y++) if (rock(p.get(u, v, y)) || soft(p.get(u, v, y))) p.clear(u, v, y);
                if (loose(p.get(u, v, 0))) {
                    p.put(u, v, 0, inside ? PLANKS.get().defaultBlockState() : soil(b));
                    if (!inside) b.footing(p.at(u, v, -1), 4, () -> soil(b));
                }
                if (inside && loose(p.get(u, v, 4))) p.put(u, v, 4, PLANKS);
                if (inside && b.chance(0.3)) p.put(u, v, 0, b.chance(0.5) ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
            }
            if (inside && Math.floorMod(v0 - v, 3) == 0) {
                for (int u = -2; u <= 2; u += 4) for (int y = 1; y <= 3; y++) p.put(u, v, y, Brush.pillar(LOG, Direction.Axis.Y));
                for (int u = -2; u <= 2; u++) p.put(u, v, 4, Brush.pillar(LOG, p.right.getAxis()));
                if (v < v0 && Math.floorMod(v0 - v, 6) == 3) b.hang(p.at(b.any(-1, 1), v, 3), 0, () -> Blocks.LANTERN);
            }
            if (v > v0 - deep + 1 && b.get(p.at(0, v, 0)).canOcclude() && b.isOpen(p.at(0, v, 1)) && !b.chance(0.06)) p.put(0, v, 1, rail(p.ahead));
        }
        // the portal: two heavy posts a step in front of the rock, a lintel with a board on it, a bit of roof
        for (int u = -2; u <= 2; u += 4) for (int y = 1; y <= 4; y++) p.put(u, v0 + 1, y, Brush.pillar(LOG, Direction.Axis.Y));
        for (int u = -3; u <= 3; u++) {
            p.put(u, v0 + 1, 5, Brush.pillar(LOG, p.right.getAxis()));
            p.put(u, v0 + 2, 5, Plan.slab(SLAB, false));
            if (soft(p.get(u, v0 + 1, 6))) p.put(u, v0 + 1, 6, Plan.slab(SLAB, false));
            b.snow(p.at(u, v0 + 1, 6));
            b.snow(p.at(u, v0 + 2, 5));
        }
        for (int u = -1; u <= 1; u++) p.put(u, v0 + 1, 4, PLANKS);
        Clutter.plaque(b, p.at(0, v0 + 2, 4), p.ahead, sign);
        for (int u = -2; u <= 2; u += 4) b.hang(p.at(u, v0 + 2, 4), 0, () -> Blocks.LANTERN);
        // the room
        Plan q = new Plan(b, p.at(0, v0 - deep, 0), p.ahead);
        for (int u = -3; u <= 3; u++) for (int v = 0; v >= -4; v--) for (int y = 1; y <= 4; y++) if (Math.hypot(u / 3.6, (v + 2) / 2.9) < 1.05 - (y == 4 ? 0.3 : 0) && rock(q.get(u, v, y)) && b.reach(q.at(u, v, y))) q.clear(u, v, y);
        for (int k = 0; k < 5; k++) vein(b, q.at(b.in(-4, 4), b.in(-6, -4), b.in(1, 4)), b.in(12, 19) / 10.0);
        vein(b, q.at(4 * b.any(-1, 1), -2, 2), 1.8);
        b.hang(q.at(0, -2, 4), 0, () -> Blocks.LANTERN);
        q.open(2, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(q.at(2, -3, 1), "quarry_cache");
        switch (kind) {
            case 0 -> {                                                                                    // cards at noon
                q.open(-1, -2, 1, FENCE);
                q.open(-1, -2, 2, Blocks.DARK_OAK_PRESSURE_PLATE);
                q.open(-2, -2, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
                q.open(-1, -3, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
                q.open(-1, -1, 1, CocoaValley.mugs(b, false));
                Clutter.sign(b, q.at(1, -1, 1), p.ahead, "praline.cards");
            }
            case 1 -> {                                                                                    // the whole almond
                q.open(-1, -3, 1, FUDGE);
                q.open(-1, -3, 2, ALMOND);
                for (int u = -2; u <= 0; u += 2) q.open(u, -3, 1, Plan.candles(b.in(2, 4)));
                Clutter.sign(b, q.at(-1, -2, 1), p.ahead, "praline.almond");
            }
            case 2 -> {                                                                                    // the roof came down, and whoever was behind it went round
                for (int u = -3; u <= 3; u++) for (int v = 0; v >= -4; v--) for (int y = 1; y <= 3; y++) if (b.chance(0.72 - 0.2 * y) && !b.isOpen(q.at(u, v, y - 1))) q.open(u, v, y, b.any(MILK.get(), FUDGE.get(), Blocks.COARSE_DIRT));
                Clutter.sign(b, q.at(-1, 2, 1), p.ahead, "praline.cavein");
            }
            case 3 -> {
                q.open(-2, -2, 1, Blocks.CRAFTING_TABLE);
                q.open(-2, -3, 1, Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
                q.open(-1, -3, 1, Blocks.CAULDRON);
                Clutter.sign(b, q.at(1, -1, 1), p.ahead, "praline.tools");
            }
            default -> {
                q.open(-2, -3, 1, Blocks.BED.pick(DyeColor.BROWN).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right.getOpposite()).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
                q.open(-1, -3, 1, Blocks.BED.pick(DyeColor.BROWN).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right.getOpposite()));
                q.open(-2, -1, 1, SweetBlocks.CHOCOLATE_PEBBLES);
                Clutter.sign(b, q.at(1, -1, 1), p.ahead, "praline.sleep");
            }
        }
        // a car on the rails, and beside the mouth what has come out of it
        BlockPos car = p.at(0, v0 + (b.chance(0.5) ? 3 : -4), 1);
        if (b.get(car).is(Blocks.RAIL)) {
            if (b.chance(0.12)) Halfway.powder(b, car, 0.06, p.ahead.toYRot());
            else ore(b, car, p.ahead, "quarry_cache");
        }
        int side = b.any(-1, 1);
        for (int k = 0; k < 7; k++) {
            BlockPos at = p.at(side * b.in(3, 5), v0 + b.in(1, 4), 0);
            int g = b.ground(at.getX(), at.getZ(), NONE);
            if (g != NONE && Math.abs(g - p.o.getY()) < 3 && b.isOpen(at.atY(g + 1))) b.force(at.atY(g + 1), k == 0 ? Clutter.crate() : k == 1 ? SweetBlocks.GOLDEN_TRUFFLE_ORE.get().defaultBlockState() : soil(b));
        }
        if (b.get(p.at(-side * 3, v0 + 2, 0)).canOcclude()) p.open(-side * 3, v0 + 2, 1, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- by the way
    static boolean wayside(Brush b) {
        BlockPos at = b.at();
        if (at.getY() > LEVEL + 12 || at.getY() <= LEVEL || CocoaValley.wet(b, at) || b.unevenness(3) > 4 || !land(b, at) || !rock(b.get(at)) || taken(b, 6)) return false;
        CocoaValley.Shore shore = CocoaValley.shore(b, 14);
        Plan p = new Plan(b, at, shore == null ? b.side() : shore.to());
        switch (b.in(0, 7)) {
            case 0, 1 -> camp(p);
            case 2 -> coach(p);
            case 3 -> claim(p);
            case 4 -> chair(p);
            case 5 -> scarecrow(p);
            case 6 -> washing(p);
            default -> railway(p);
        }
        p.finish();
        return true;
    }

    static void level(Plan p, int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            int g = high(p, u, v);
            if (g == -99 || Math.abs(g) > 5) continue;
            cut(p, u, v, 0);
            for (int y = g + 1; y <= 0; y++) p.put(u, v, y, soil(p.b));
        }
    }

    /** Two tents, a fire, a pan, and the last of the beans. */
    private static void camp(Plan p) {
        Brush b = p.b;
        level(p, -5, -5, 5, 4);
        Clutter.tent(p, -3, -1, 1, () -> Blocks.WOOL.pick(DyeColor.BROWN), "digger_camp");
        if (b.chance(0.6)) Clutter.tent(p, 3, -1, 1, () -> Blocks.WOOL.pick(DyeColor.LIGHT_GRAY), null);
        Clutter.fire(p, 0, 2, 1, b.chance(0.3));
        p.open(-4, 3, 1, Blocks.CAULDRON);
        p.open(4, 3, 1, Clutter.barrel(Direction.UP));
        p.open(4, 3, 2, CocoaValley.mugs(b, false));
        p.open(0, -4, 1, FENCE);
        p.open(0, -4, 2, Blocks.LANTERN);
        Clutter.sign(b, p.at(2, 4, 1), p.ahead, "praline.camp_" + b.in(1, 5));
    }

    /** The mail coach. It has lost a wheel, and nobody's patience. */
    private static void coach(Plan p) {
        Brush b = p.b;
        level(p, -4, -5, 4, 5);
        Supplier<Block> red = () -> Blocks.MANGROVE_PLANKS;
        for (int v = -2; v <= 2; v++) for (int u = -1; u <= 1; u++) {
            p.put(u, v, 2, PLANKS);
            boolean wall = Math.abs(u) == 1 || Math.abs(v) == 2;
            if (wall) p.put(u, v, 3, red);
            if (wall && (Math.abs(u) == 1 && Math.abs(v) == 2)) p.put(u, v, 4, red);
            else if (wall && Math.abs(v) == 2) p.put(u, v, 4, u == 0 ? Blocks.GLASS_PANE : red.get());
            p.put(u, v, 5, Plan.slab(SLAB, false));
            if (b.chance(0.7)) b.snow(p.at(u, v, 5));
        }
        p.put(1, 0, 3, Blocks.AIR);
        p.put(0, -1, 3, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.put(0, 1, 3, Brush.stairs(SEAT, p.ahead, false));
        p.put(0, 3, 2, Brush.stairs(SEAT, p.ahead.getOpposite(), false));                                       // the driver's box
        for (int side = -1; side <= 1; side += 2) for (int v = -2; v <= 2; v += 4) {
            if (side == 1 && v == 2) {
                p.open(3, 3, 1, Blocks.GRINDSTONE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
                p.put(side, v, 1, Blocks.COBBLESTONE_WALL);
                continue;
            }
            p.put(side * 2, v, 1, Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(HorizontalDirectionalBlock.FACING, side > 0 ? p.right : p.right.getOpposite()));
            p.put(side, v, 1, FENCE);
        }
        p.open(-3, -4, 1, Clutter.crate());
        p.open(-2, -4, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-2, -4, 1), "stagecoach");
        p.open(-3, -3, 1, PipeWorks.gift(b.random()));
        p.open(-2, 3, 1, Blocks.LANTERN);
        Clutter.sign(b, p.at(-3, 1, 1), p.right.getOpposite(), "praline.coach_" + b.in(1, 2));
    }

    /** Four stakes, a rope, and a hole with nothing in it. */
    private static void claim(Plan p) {
        Brush b = p.b;
        level(p, -4, -4, 4, 4);
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            boolean ring = Math.max(Math.abs(u), Math.abs(v)) == 4;
            if (!ring || v == 4 && Math.abs(u) < 2 || b.chance(0.08)) continue;
            boolean corner = Math.abs(u) == 4 && Math.abs(v) == 4;
            p.open(u, v, 1, FENCE);
            if (corner) p.open(u, v, 2, Blocks.CARPET.pick(DyeColor.RED));
        }
        int deep = b.in(2, 4);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) for (int y = 0; y > -deep; y--) if (rock(p.get(u, v, y))) p.clear(u, v, y);
        p.put(-1, 0, 1 - deep, Plan.ladder(p.right));
        for (int y = 2 - deep; y <= 0; y++) if (p.get(-2, 0, y).canOcclude()) p.put(-1, 0, y, Plan.ladder(p.right));
        for (int k = 0; k < 8; k++) {
            int u = b.in(2, 3) * b.any(-1, 1), v = b.in(-3, 2);
            p.open(u, v, 1, soil(b));
        }
        p.open(2, 3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(2, 3, 1), "digger_camp");
        Clutter.sign(b, p.at(-2, 5, 1), p.ahead, "praline.claim_" + b.in(1, 6));
    }

    /** Somebody sat here every evening and looked at the wall across the river. */
    private static void chair(Plan p) {
        Brush b = p.b;
        level(p, -2, -2, 2, 2);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) p.put(u, v, 0, PLANKS);
        p.open(0, 0, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(1, 0, 1, FENCE);
        p.open(1, 0, 2, CocoaValley.mugs(b, false));
        p.open(-2, -1, 1, FENCE);
        p.open(-2, -1, 2, FENCE);
        p.open(-2, -1, 3, Blocks.LANTERN);
        p.open(-1, -1, 1, Clutter.barrel(Direction.UP));
        Clutter.sign(b, p.at(2, 1, 1), p.ahead.getOpposite(), "praline.chair_" + b.in(1, 3));
    }

    private static void scarecrow(Plan p) {
        Brush b = p.b;
        level(p, -4, -4, 4, 4);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) if (v % 2 != 0 && b.chance(0.7)) {
            p.put(u, v, 0, Blocks.COARSE_DIRT);
            p.open(u, v, 1, Blocks.DEAD_BUSH);
        }
        for (int y = 1; y <= 2; y++) p.put(0, 0, y, FENCE);
        p.put(0, 0, 3, Blocks.WOOL.pick(DyeColor.BROWN));
        for (int u = -1; u <= 1; u += 2) p.put(u, 0, 3, FENCE);
        p.put(0, 0, 4, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(0, 0, 5, Blocks.CARPET.pick(DyeColor.BROWN));
        Clutter.sign(b, p.at(2, 4, 1), p.ahead, "praline.bushes");
    }

    /** A trough on trestles, in which the gold stays behind and the caramel runs on. */
    private static void washing(Plan p) {
        Brush b = p.b;
        level(p, -4, -2, 5, 2);
        for (int u = -4; u <= 4; u++) {
            int y = u < -1 ? 3 : u < 2 ? 2 : 1;
            for (int v = -1; v <= 1; v++) p.put(u, v, y, v == 0 ? Brush.pillar(POST, p.right.getAxis()) : Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, v > 0 ? p.ahead : p.ahead.getOpposite()));
            if (b.chance(0.4)) p.open(u, 0, y + 1, Blocks.CARPET.pick(DyeColor.ORANGE));
            if (Math.floorMod(u, 3) == 0) for (int h = 1; h < y; h++) p.put(u, 0, h, FENCE);
        }
        p.open(5, 0, 1, Blocks.CAULDRON);
        p.open(3, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(3, 2, 1), "digger_camp");
        p.open(-4, 2, 1, Blocks.COARSE_DIRT);
        p.open(-3, 2, 1, SweetBlocks.CHOCOLATE_PEBBLES);
        Clutter.sign(b, p.at(1, 2, 1), p.ahead, "praline.sluice_" + b.in(1, 2));
    }

    /** The railway company has been here. It left a buffer stop. */
    private static void railway(Plan p) {
        Brush b = p.b;
        level(p, -3, -4, 3, 4);
        for (int v = -4; v <= 3; v++) for (int u = -1; u <= 1; u++) p.put(u, v, 0, Blocks.GRAVEL);
        for (int v = -2; v <= 2; v++) p.open(0, v, 1, rail(p.ahead));
        for (int u = -1; u <= 1; u++) p.put(u, 3, 1, u == 0 ? Brush.pillar(LOG, p.right.getAxis()) : Brush.pillar(LOG, Direction.Axis.Y));
        p.open(-1, 3, 2, Blocks.LANTERN);
        p.open(3, 0, 1, Brush.stairs(SEAT, p.right, false));
        p.open(3, 1, 1, Brush.stairs(SEAT, p.right, false));
        Clutter.sign(b, p.at(2, -3, 1), p.right.getOpposite(), "praline.railway");
    }

    // ------------------------------------------------------------------------- up on the rims
    /** A crane over the brink with a rope that reaches the floor, or nearly, and beside it a hut or a wheel that turns in the wind no more. */
    static boolean hoist(Brush b) {
        BlockPos at = b.at();
        if (at.getY() < LEVEL + 38 || !rock(b.get(at)) || !land(b, at) || taken(b, 5)) return false;
        for (Direction out : Direction.Plane.HORIZONTAL.shuffledCopy(b.random())) {
            Plan p = new Plan(b, at, out);
            if (high(p, 0, 4) > -14 || high(p, 0, -5) == -99 || Math.abs(high(p, 0, -3)) > 2) continue;
            level(p, -4, -5, 4, 0);
            for (int u = -2; u <= 2; u++) for (int v = -1; v <= 2; v++) {
                p.put(u, v, 0, v == 2 || Math.abs(u) == 2 ? Brush.pillar(LOG, v == 2 ? p.right.getAxis() : p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
                if (v > 0 && loose(p.get(u, v, -1)) && Math.abs(u) == 2) p.put(u, v, -1, Brush.stairs(SEAT, p.ahead.getOpposite(), true));
            }
            for (int u = -2; u <= 2; u += 4) {
                for (int y = 1; y <= 4; y++) p.put(u, 0, y, Brush.pillar(LOG, Direction.Axis.Y));
                p.put(u, 2, 1, FENCE);
                p.put(u, 1, 1, FENCE);
            }
            for (int u = -2; u <= 2; u++) p.put(u, 0, 5, Brush.pillar(LOG, p.right.getAxis()));
            for (int v = -3; v <= 4; v++) if (v != 0) p.put(0, v, 5, Brush.pillar(POST, p.ahead.getAxis()));
            for (int y = 1; y <= 4; y++) p.put(0, -3, y, FENCE);
            int rope = -1;
            for (int y = 4; y > -36 && b.isOpen(p.at(0, 4, y)); y--) rope = 4 - y;
            rope = Math.min(rope - 1, b.in(12, 30));
            for (int k = 0; k < rope; k++) p.put(0, 4, 4 - k, Brush.CHAIN);
            p.put(0, 4, 4 - rope, b.chance(0.5) ? Clutter.crate() : Clutter.barrel(Direction.UP));
            b.hang(p.at(1, 0, 4), 0, () -> Blocks.LANTERN);
            Clutter.goods(b, p.at(-3, -2, 1), 4);
            p.open(3, -2, 1, Clutter.barrel(Direction.UP));
            b.stock(p.at(3, -2, 1), "quarry_cache");
            Clutter.sign(b, p.at(3, -4, 1), p.ahead.getOpposite(), "praline.hoist_" + b.in(1, 3));
            p.finish();
            return true;
        }
        return false;
    }

    /** A wind pump: four legs, a wheel, a vane, a tub that has run over. */
    static boolean pump(Brush b) {
        BlockPos at = b.at();
        if (at.getY() < LEVEL + 22 || !rock(b.get(at)) || !land(b, at) || b.unevenness(3) > 3 || taken(b, 6)) return false;
        Plan p = new Plan(b, at, b.side());
        for (int y = 1; y <= 12; y++) if (!b.isOpen(p.at(0, 0, y))) return false;
        windmill(p, "praline.pump_" + b.in(1, 2));
        p.finish();
        return true;
    }

    static void windmill(Plan p, String sign) {
        Brush b = p.b;
        level(p, -3, -3, 4, 3);
        for (int u = -2; u <= 2; u += 4) for (int v = -2; v <= 2; v += 4) for (int y = 1; y <= 4; y++) p.put(u, v, y, Brush.pillar(POST, Direction.Axis.Y));
        for (int u = -1; u <= 1; u += 2) for (int v = -1; v <= 1; v += 2) for (int y = 5; y <= 9; y++) p.put(u, v, y, FENCE);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean edge = Math.abs(u) == 2 || Math.abs(v) == 2;
            if (edge && (Math.abs(u) != 2 || Math.abs(v) != 2)) p.put(u, v, 4, Brush.pillar(POST, Math.abs(u) == 2 ? p.ahead.getAxis() : p.right.getAxis()));
            if (edge) p.put(u, v, 5, Plan.slab(SLAB, false));
            else p.put(u, v, 10, PLANKS);
        }
        for (int y = 1; y <= 9; y++) p.put(0, 0, y, Blocks.IRON_CHAIN);
        for (int v = -4; v <= 2; v++) p.put(0, v, 11, Brush.pillar(POST, p.ahead.getAxis()));
        for (int y = 10; y <= 12; y++) p.put(0, -5, y, Blocks.MANGROVE_PLANKS);
        // the wheel: eight sails round a hub
        p.put(0, 3, 11, Brush.pillar(LOG, p.ahead.getAxis()));
        for (int u = -3; u <= 3; u++) for (int y = -3; y <= 3; y++) {
            double d = Math.hypot(u, y);
            if (d < 0.5 || d > 3.4 || u != 0 && y != 0 && Math.abs(u) != Math.abs(y) || b.chance(0.05)) continue;
            p.put(u, 3, 11 + y, d < 1.5 ? FENCE.get().defaultBlockState() : Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        }
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (u != 0 || v != 0) p.put(u, v, 1, u == 0 || v == 0 ? Blocks.CAULDRON.defaultBlockState() : Brush.pillar(POST, Direction.Axis.Y));
        p.open(3, 0, 1, Clutter.barrel(Direction.UP));
        Clutter.sign(b, p.at(0, 3, 1), p.ahead, sign);
    }

    /** Points the way to the town, for whoever has got lost among the mesas. */
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), AlmondGulch.TOWN.kind, b.at().getX(), b.at().getZ(), 260);
        if (s == null || !rock(b.get(b.at())) || !land(b, b.at()) || taken(b, 2)) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        if (Math.max(Math.abs(dx), Math.abs(dz)) < 55) return false;
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Clutter.sign(b, b.at().above(), to.getOpposite(), "gulch.way_" + to.getName());
        return true;
    }
}

package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.sweet.GiftMinecart;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.sweet.SweetModule;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** The Glass-Pipe Caramel Gorge: a railway along one ledge with loaded gift carts waiting on it, and overhead a net of glass pipes from cliff to cliff. {@link PipeWorks} has the places along the way. */
final class PipeGorge {
    private static final int BED = Chasm.LEDGE, LAMPS = 14, ROWS = 58;
    private static final ResourceKey<LootTable> CARGO = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/gift_cart"));

    private PipeGorge() {}

    // ------------------------------------------------------------------------- the railway
    static boolean railway(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(Chasm.CLIFF)) return false;
        for (int x = c.x0; x < c.x0 + 16; x++) for (int z = c.z0; z < c.z0 + 16; z++) bed(c, x, z);
        for (int x = c.x0 - 3; x < c.x0 + 19; x++) for (int z = c.z0 - 3; z < c.z0 + 19; z++) {
            if (!c.rail(x, z)) continue;
            int mile = c.mile(x, z);
            if (c.own(x, z)) track(c, x, z);
            if (Math.floorMod(mile, LAMPS) == 4) gallows(c, x, z);
            if (c.own(x, z) && Math.floorMod(mile, ROWS) == 21) train(c, x, z, mile);
        }
        return true;
    }

    /** The ledge is made level where the rails run. What stands in the way is cut through, what is missing is filled up or bridged. */
    private static void bed(Chasm c, int x, int z) {
        Brush b = c.b;
        double v = c.n(x, z);
        if (v < Chasm.BRINK - 0.012 || v > Chasm.CLIFF + 0.004) return;
        int near = 9;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) < near && c.rail(x + dx, z + dz)) near = Math.max(Math.abs(dx), Math.abs(dz));
        boolean way = v > Chasm.BRINK + 0.003 && v < Chasm.CLIFF - 0.004;
        if (near > 2 && (!way || !c.land(x, z))) return;
        int top = c.floor(x, z, BED + 9);
        if (top == Settlement.NONE) return;
        boolean cliff = top > BED + 4;
        BlockState cover = cliff || top < BED - 9 ? Blocks.SNOW_BLOCK.defaultBlockState() : b.get(new BlockPos(x, top, z));
        if (!cover.is(Blocks.GRASS_BLOCK) || b.chance(0.4)) cover = Blocks.SNOW_BLOCK.defaultBlockState();
        if (near <= 2 || !cliff) {
            for (int y = BED + 1; y <= BED + (cliff && near == 2 ? 4 : 5); y++) {
                BlockState s = b.get(new BlockPos(x, y, z));
                if (!s.isAir() && (Chasm.natural(s) || Chasm.soft(s))) c.put(x, y, z, Brush.AIR);
            }
        }
        if (Chasm.natural(b.get(new BlockPos(x, BED, z)))) {
            if (!cliff) c.put(x, BED, z, cover);
            return;
        }
        if (top >= BED - 6) {
            for (int y = top; y < BED; y++) c.put(x, y, z, (y > BED - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
            c.put(x, BED, z, cover);
            return;
        }
        if (near > 1) return;
        c.put(x, BED, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
        if (Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1) for (int y = BED - 1; y > top; y--) c.put(x, y, z, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y));
        else c.put(x, BED - 1, z, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, c.down(x, z).getClockWise().getAxis()));
    }

    private static void track(Chasm c, int x, int z) {
        boolean n = c.rail(x, z - 1), s = c.rail(x, z + 1), w = c.rail(x - 1, z), e = c.rail(x + 1, z);
        RailShape shape = n && s ? RailShape.NORTH_SOUTH : e && w ? RailShape.EAST_WEST : s && e ? RailShape.SOUTH_EAST : s && w ? RailShape.SOUTH_WEST : n && w ? RailShape.NORTH_WEST : n && e ? RailShape.NORTH_EAST
            : e || w ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
        c.put(x, BED + 1, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape));
        if ((n ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0) + (e ? 1 : 0) > 1) return;
        // the end of the line: a beam across, and a lamp on it
        Direction out = n ? Direction.SOUTH : s ? Direction.NORTH : w ? Direction.EAST : Direction.WEST;
        BlockPos p = new BlockPos(x, BED + 1, z).relative(out);
        c.put(p.getX(), p.getY(), p.getZ(), Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, out.getClockWise().getAxis()));
        c.put(p.getX(), p.getY() + 1, p.getZ(), Blocks.LANTERN.defaultBlockState());
    }

    /** A post on the brink with an arm over the rails, and a lantern on it. */
    private static void gallows(Chasm c, int x, int z) {
        Direction d = c.down(x, z);
        BlockPos rail = new BlockPos(x, BED, z), post = rail.relative(d, 2);
        if (!c.b.isOpen(rail.above(8)) || !c.b.isOpen(post.above(8))) return;
        for (int y = BED + 5; y > BED - 12; y--) {
            if (y <= BED && Chasm.natural(c.b.get(post.atY(y)))) break;
            c.put(post.getX(), y, post.getZ(), Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y));
        }
        BlockPos arm = rail.relative(d);
        c.put(arm.getX(), BED + 5, arm.getZ(), Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, d.getAxis()));
        c.put(x, BED + 5, z, Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, d.getAxis()));
        c.put(arm.getX(), BED + 4, arm.getZ(), Brush.stairs(() -> Blocks.SPRUCE_STAIRS, d, true));
        c.put(x, BED + 4, z, Plan.hung(() -> Blocks.LANTERN));
    }

    /** Two to five loaded carts, coupled and waiting. They stand along the track as they would if they had been pushed there. */
    private static void train(Chasm c, int x, int z, int mile) {
        RandomSource dice = Chasm.dice(c.b.level().getSeed(), Math.floorDiv(mile, ROWS), (x >> 6) * 31 + (z >> 6), 4401);
        if (dice.nextDouble() > 0.72) return;
        int carts = 2 + dice.nextInt(4), powder = dice.nextInt(6) == 0 ? 2 : 0;                             // seldom the last but one is not a present
        BlockPos here = new BlockPos(x, BED + 1, z);
        Vec3 from = null;
        double left = 0;
        for (int step = 0; step < 14 && carts > 0; step++) {
            BlockPos next = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = here.relative(d);
                if (c.rail(q.getX(), q.getZ()) && c.mile(q.getX(), q.getZ()) == c.mile(here.getX(), here.getZ()) + 1) next = q;
            }
            if (next == null) return;
            // the track goes from the middle of one side of a rail to the middle of another
            Vec3 to = new Vec3((here.getX() + next.getX() + 1) / 2.0, BED + 1.0625, (here.getZ() + next.getZ() + 1) / 2.0);
            if (from != null) {
                double far = to.subtract(from).horizontalDistance();
                while (left <= far && carts > 0) {
                    Vec3 at = from.lerp(to, far == 0 ? 0 : left / far);
                    AbstractMinecart cart = (carts == powder ? EntityTypes.TNT_MINECART : SweetModule.GIFT_MINECART_TYPE.get()).create(c.b.level().getLevel(), EntitySpawnReason.STRUCTURE);
                    if (cart != null && c.b.reach(BlockPos.containing(at))) {
                        cart.setInitialPos(at.x, at.y, at.z);
                        if (cart instanceof GiftMinecart gifts) gifts.carry(carts).setLootTable(CARGO, dice.nextLong());
                        c.b.level().addFreshEntityWithPassengers(cart);
                    }
                    carts--;
                    left += 1.27;
                }
                left -= far;
            }
            from = to;
            here = next;
        }
    }

    // ------------------------------------------------------------------------- the pipes
    static boolean pipes(Brush b) {
        Chasm c = new Chasm(b);
        if (!c.within(Chasm.RIM)) return false;
        Net above = new Net(c, 26, new int[] {97, 97, 101, 105, 105, 109, 113}, 0.098, 0.66, 5101), below = new Net(c, 40, new int[] {70, 74, 78, 82}, 0.046, 0.55, 5102);
        above.lay();
        below.lay();
        above.build();
        below.build();
        return true;
    }

    /** One storey of the net. It has a knot in every cell of a grid, drawn from the seed, and pipes go from knot to knot round corners. Only this chunk's share of them is built. */
    private static final class Net {
        private record Knot(BlockPos at, boolean open, boolean big, double n, RandomSource dice) {}

        private final Chasm c;
        private final int cell, salt;
        private final int[] levels;
        private final double reach, share;
        private final Map<BlockPos, BlockState> plan = new HashMap<>();
        private final Block copper = SweetBlocks.COPPER_PIPE_JOINT.get();
        private final Settlement.Site town;

        Net(Chasm c, int cell, int[] levels, double reach, double share, int salt) {
            this.c = c;
            this.cell = cell;
            this.levels = levels;
            this.reach = reach;
            this.share = share;
            this.salt = salt;
            town = Settlement.near(c.b.level(), ValveNine.TOWN.kind, c.x0 + 8, c.z0 + 8);
        }

        private Knot knot(int i, int j) {
            RandomSource dice = Chasm.dice(c.b.level().getSeed(), i, j, salt);
            BlockPos at = new BlockPos(i * cell + 4 + dice.nextInt(cell - 10), levels[dice.nextInt(levels.length)], j * cell + 4 + dice.nextInt(cell - 10));
            double n = c.n(at);
            return new Knot(at, Math.abs(n) < reach, dice.nextDouble() < 0.4, n, dice);
        }

        void lay() {
            for (int i = Math.floorDiv(c.x0 - cell - 4, cell) - 1; i <= Math.floorDiv(c.x0 + 20, cell) + 1; i++) for (int j = Math.floorDiv(c.z0 - cell - 4, cell) - 1; j <= Math.floorDiv(c.z0 + 20, cell) + 1; j++) {
                Knot k = knot(i, j);
                boolean used = false;
                for (int way = 0; way < 2; way++) {
                    Knot to = way == 0 ? knot(i + 1, j) : knot(i, j + 1);
                    double wish = k.dice.nextDouble();
                    PipeContents what = contents(k.dice.nextDouble());
                    boolean half = k.dice.nextDouble() < 0.5;
                    if (!k.open && !to.open || wish > share) continue;
                    BlockPos a = k.at, turn = way == 0 ? new BlockPos(to.at.getX(), a.getY(), a.getZ()) : new BlockPos(a.getX(), a.getY(), to.at.getZ()), below = to.at.atY(a.getY());
                    leg(a, turn, what, half);
                    leg(turn, below, what, half);
                    leg(below, to.at, what, false);
                    block(turn, false);
                    block(below, false);
                    block(a, k.big);
                    block(to.at, to.big);
                    used = true;
                }
                if (used && k.open) dress(k);
            }
        }

        private static PipeContents contents(double chance) {
            return chance < 0.42 ? PipeContents.CARAMEL : chance < 0.72 ? PipeContents.CHOCOLATE : chance < 0.93 ? PipeContents.BERRY_SYRUP : PipeContents.EMPTY;
        }

        // ---- where there is room
        private boolean rock(BlockPos p) {
            return Chasm.natural(c.b.get(p)) || ValveNine.clear(town, p.getX(), p.getZ());
        }

        private boolean free(int x, int z) {
            return c.own(x, z) && Math.abs(c.n(x, z)) < Chasm.RIM && c.land(x, z) && !ValveNine.clear(town, x, z);
        }

        // ---- pieces
        private void joint(BlockPos p) {
            if (free(p.getX(), p.getZ())) plan.put(p, copper.defaultBlockState());
        }

        /** Where two pipes run into each other there is copper. */
        private void glass(BlockPos p, BlockState s) {
            if (free(p.getX(), p.getZ()) && plan.putIfAbsent(p, s) != null) plan.put(p, copper.defaultBlockState());
        }

        /** A great box of copper, or an elbow hardly thicker than the pipe. */
        private void block(BlockPos m, boolean big) {
            for (int i = -1; i <= 2; i++) for (int y = -1; y <= 2; y++) for (int j = -1; j <= 2; j++) if (big || edge(i) + edge(y) + edge(j) < 2) joint(m.offset(i, y, j));
        }

        private static int edge(int i) {
            return i == -1 || i == 2 ? 1 : 0;
        }

        private void leg(BlockPos from, BlockPos to, PipeContents what, boolean half) {
            int far = from.distManhattan(to);
            if (far == 0) return;
            Direction d = Direction.getNearest(Integer.signum(to.getX() - from.getX()), Integer.signum(to.getY() - from.getY()), Integer.signum(to.getZ() - from.getZ()), Direction.UP);
            BlockState full = SweetBlocks.GLASS_FLUID_PIPE.get().joined(what, d, d.getOpposite()), upper = half ? SweetBlocks.GLASS_FLUID_PIPE.get().joined(PipeContents.EMPTY, d, d.getOpposite()) : full;
            for (int k = 0; k <= far; k++) {
                BlockPos m = from.relative(d, k);
                if (m.getX() < c.x0 - 3 || m.getX() > c.x0 + 18 || m.getZ() < c.z0 - 3 || m.getZ() > c.z0 + 18) continue;
                if (rock(m)) continue;
                boolean wall = rock(m.relative(d)) || rock(m.relative(d.getOpposite())), collar = wall || far > 12 && Math.floorMod(k, 11) == 9;
                for (int i = -1; i <= 2; i++) for (int j = -1; j <= 2; j++) {
                    boolean core = i >= 0 && i <= 1 && j >= 0 && j <= 1;
                    if (!core && (!collar || !wall && edge(i) + edge(j) > 1)) continue;
                    BlockPos p = switch (d.getAxis()) {
                        case X -> m.offset(0, i, j);
                        case Z -> m.offset(j, i, 0);
                        default -> m.offset(i, 0, j);
                    };
                    if (collar) joint(p);
                    else glass(p, i == 1 && d.getAxis().isHorizontal() ? upper : full);
                }
            }
        }

        /** Chimneys, lamps and ice on the knots, posts under those that lie over a ledge, and pipes from them down to it. */
        private void dress(Knot k) {
            BlockPos m = k.at;
            boolean chimney = k.dice.nextDouble() < 0.4, lamp = k.dice.nextDouble() < 0.45, spout = k.dice.nextDouble() < 0.5;
            int corner = k.dice.nextInt(4), hang = k.dice.nextInt(3);
            PipeContents what = contents(k.dice.nextDouble() * 0.93);
            if (chimney) for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                joint(m.offset(i, 3, j));
                if (free(m.getX() + i, m.getZ() + j)) plan.put(m.offset(i, 4, j), SweetBlocks.STEAM_EXHAUST_VENT.get().defaultBlockState());
            }
            BlockPos under = m.offset(corner % 2 == 0 ? -1 : 2, -2, corner < 2 ? -1 : 2);
            if (lamp && free(under.getX(), under.getZ())) {
                for (int y = 0; y < hang; y++) plan.putIfAbsent(under.below(y), Brush.CHAIN);
                plan.putIfAbsent(under.below(hang), Plan.hung(() -> Blocks.LANTERN));
            }
            double off = Math.abs(k.n);
            if (m.getY() < Chasm.LEDGE || off < Chasm.BRINK + 0.004 || off > Chasm.CLIFF - 0.003 || k.n > 0 && Math.abs(k.n - Chasm.RAILS) < 0.012) return;
            int ledge = c.floor(m.getX(), m.getZ(), Chasm.LEDGE + 5);
            if (ledge < Chasm.LEDGE - 6) return;
            if (spout) {
                BlockState pipe = SweetBlocks.GLASS_FLUID_PIPE.get().joined(what, Direction.UP, Direction.DOWN);
                for (int i = -1; i <= 2; i++) for (int j = -1; j <= 2; j++) {
                    boolean core = i >= 0 && i <= 1 && j >= 0 && j <= 1;
                    for (int y = ledge + 1; y < m.getY() - 1; y++) if (core && y > ledge + 1) glass(new BlockPos(m.getX() + i, y, m.getZ() + j), pipe);
                    joint(new BlockPos(m.getX() + i, ledge + 1, m.getZ() + j));
                }
                Direction out = c.down(m.getX(), m.getZ()).getOpposite();
                BlockPos tap = m.offset(out.getStepX() > 0 ? 2 : out.getStepX(), 0, out.getStepZ() > 0 ? 2 : out.getStepZ()).atY(ledge + 2);
                if (free(tap.getX(), tap.getZ())) plan.put(tap, SweetBlocks.COPPER_PIPE_VALVE.get().defaultBlockState().setValue(DirectionalBlock.FACING, out));
            } else {
                BlockPos foot = new BlockPos(m.getX() - 1, 0, m.getZ() - 1);
                for (int y = ledge + 1; y < m.getY() - 1; y++) if (free(foot.getX(), foot.getZ())) plan.put(foot.atY(y), Brush.pillar(SweetBlocks.TRESTLE_SPRUCE_BEAM, Direction.Axis.Y));
                for (int y = ledge + 1; y <= m.getY() + 2; y++) if (free(foot.getX() - 1, foot.getZ())) plan.put(foot.west().atY(y), Plan.ladder(Direction.WEST));
            }
        }

        void build() {
            plan.forEach((p, s) -> {
                if (s.is(Blocks.LANTERN) || s.is(Blocks.IRON_CHAIN) || s.is(Blocks.LADDER)) return;
                c.b.open(p, s);
            });
            // what hangs on something comes last
            plan.entrySet().stream().sorted(java.util.Comparator.comparingInt(e -> -e.getKey().getY())).forEach(e -> {
                BlockState s = e.getValue();
                if (s.is(Blocks.LADDER) ? c.b.get(e.getKey().east()).canOcclude() : (s.is(Blocks.LANTERN) || s.is(Blocks.IRON_CHAIN)) && !FeatureUtil.isOpen(c.b.get(e.getKey().above()))) c.b.open(e.getKey(), s);
            });
            for (BlockPos p : plan.keySet()) if (plan.get(p).is(copper) && !plan.containsKey(p.below()) && c.b.chance(0.09) && FeatureUtil.isOpen(c.b.get(p.below())) && FeatureUtil.isOpen(c.b.get(p.below(3)))) c.b.icicle(p.below(), c.b.in(1, 3));
        }
    }
}

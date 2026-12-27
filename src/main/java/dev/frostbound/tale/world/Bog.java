package dev.frostbound.tale.world;

import dev.frostbound.tale.BogBlocks;
import dev.frostbound.tale.PotionChimeBlock;
import dev.frostbound.tale.StrandBlock;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The landmarks of the Frosted Apothecary Greenhouse Bog. */
final class Bog {
    private static final Supplier<? extends Block> FRAME = BogBlocks.VERDIGRIS_GREENHOUSE_FRAME, FRAME_STAIRS = BogBlocks.VERDIGRIS_GREENHOUSE_STAIRS, FRAME_SLAB = BogBlocks.VERDIGRIS_GREENHOUSE_SLAB,
            GLASS = BogBlocks.FROSTED_GREENHOUSE_GLASS, PANE = BogBlocks.FROSTED_GREENHOUSE_PANE, WILLOW = BogBlocks.BOG_WILLOW_LOG, LEAVES = BogBlocks.FROSTED_WILLOW_LEAVES,
            STRAND = BogBlocks.FROSTED_WILLOW_STRAND, CHIME = BogBlocks.HANGING_POTION_CHIME, DECK = BogBlocks.MOSSY_BOG_PLANKS;
    private static final int NONE = Integer.MIN_VALUE;

    private Bog() {}

    private static BlockState stone(Brush b) {
        int k = b.random().nextInt(10);
        return (k < 5 ? Blocks.MOSSY_COBBLESTONE : k < 9 ? Blocks.MOSSY_STONE_BRICKS : Blocks.MOSS_BLOCK).defaultBlockState();
    }

    private static BlockState herb(Brush b) {
        int k = b.random().nextInt(10);
        return (k < 5 ? BogBlocks.HEARTH_SAGE : k < 8 ? BogBlocks.EMBER_THYME : BogBlocks.GLACIER_MINT).get().defaultBlockState();
    }

    /** A vial on a chain of its own length. */
    private static void vial(Brush b, BlockPos top, int links) {
        for (int k = 0; k <= links; k++) if (!b.reach(top.below(k)) || !b.get(top.below(k)).isAir()) return;
        for (int k = 0; k < links; k++) b.open(top.below(k), Brush.CHAIN);
        b.open(top.below(links), CHIME.get().defaultBlockState().setValue(PotionChimeBlock.VIAL, b.any(PotionChimeBlock.Vial.values())));
    }

    // ------------------------------------------------------------------------- the greenhouse
    /**
     * A conservatory of dark copper and frosted glass, half of it still whole: a long nave with a gable at either end and a smaller one over the door.
     * Herbs grow on staging along the walls and have gone out through the broken roof.
     */
    static boolean greenhouse(Brush b) {
        if (b.near(FRAME, 14, -3, 8, 2)) return false;
        Direction ahead = b.side();
        int a = b.in(4, 5), c = b.in(5, 7), low = Integer.MAX_VALUE, high = NONE;
        Plan probe = new Plan(b, b.at(), ahead);
        for (int u = -a; u <= a; u += 2) for (int v = -c; v <= c; v += 2) {
            BlockPos q = probe.at(u, v, 0);
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE) return false;
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        int sea = b.level().getSeaLevel();
        if (high - low > 6 || high > sea + 8) return false;
        new Greenhouse(new Plan(b, b.at().atY(Math.max(high, sea)), ahead), a, c, 5).build();
        return true;
    }

    /** a and c are half its width and length; the eaves lie at {@code e}. The door looks to the right of the plan. */
    private record Greenhouse(Plan p, int a, int c, int e) {
        void build() {
            Brush b = p.b;
            BlockState frame = FRAME.get().defaultBlockState();
            for (int u = -a - 1; u <= a + 4; u++) for (int v = -c - 1; v <= c + 1; v++) {
                boolean porch = u > a, inside = Math.abs(u) <= a && Math.abs(v) <= c || porch && u <= a + 3 && Math.abs(v) <= 2;
                for (int y = 1; y <= e + a + 2; y++) if (inside || y > 1) p.clear(u, v, y);
                if (!inside) continue;
                boolean aisle = Math.abs(u) <= 1 || Math.abs(v) <= 1 && u > 0;
                p.put(u, v, 0, aisle && Math.floorMod(u * 3 + v * 5, 7) > 1 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : stone(b));
                b.footing(p.at(u, v, -1), 9, () -> stone(b));
            }
            // walls: a course of mossy stone, then glass between posts
            for (int u = -a; u <= a; u++) for (int v = -c; v <= c; v++) {
                boolean side = Math.abs(u) == a, end = Math.abs(v) == c;
                if (!side && !end) continue;
                boolean post = side && end || side && Math.floorMod(v + c, c == 6 ? 4 : c == 5 ? 5 : 7) == 0 || side && Math.abs(v) == 3 || end && u == 0;
                for (int y = 1; y <= e; y++) p.put(u, v, y, y == 1 ? stone(b) : post || y == e ? frame : PANE.get().defaultBlockState());
                if (end) for (int y = e + 1; y < e + a - Math.abs(u); y++) p.put(u, v, y, u == 0 || y == e + 2 && a == 5 ? frame : PANE.get().defaultBlockState());
            }
            // the roof: ribs of copper every third row, glass between them
            for (int v = -c; v <= c; v++) {
                boolean rib = Math.abs(v) == c || Math.floorMod(v, 3) == 0;
                for (int u = -a - 1; u <= a + 1; u++) {
                    int y = e + a - Math.abs(u);
                    Direction up = u > 0 ? p.right.getOpposite() : p.right;
                    if (u == 0) {
                        p.put(0, v, y, frame);
                        p.put(0, v, y + 1, Plan.slab(FRAME_SLAB, false));
                    } else if (rib || Math.abs(u) == a + 1) {
                        p.put(u, v, y, Brush.stairs(FRAME_STAIRS, up, false));
                        if (rib && Math.abs(u) < a) p.put(u, v, y - 1, Brush.stairs(FRAME_STAIRS, up.getOpposite(), true));
                    } else {
                        p.put(u, v, y, GLASS);
                        if (Math.abs(u) < a) p.put(u, v, y - 1, GLASS);
                    }
                }
            }
            porch(frame);
            inside();
            ruin();
            p.finish();
        }

        private void porch(BlockState frame) {
            Brush b = p.b;
            for (int u = a - 2; u <= a + 3; u++) for (int v = -2; v <= 2; v++) {
                int roof = e + 2 - Math.abs(v);
                for (int y = 1; y < roof; y++) p.clear(u, v, y);
                if (u >= a && Math.abs(v) == 2) for (int y = 1; y < e; y++) p.put(u, v, y, y == 1 ? stone(b) : u == a || u == a + 3 ? frame : PANE.get().defaultBlockState());
                if (u == a + 3) for (int y = 1; y < roof; y++) if (Math.abs(v) == 2 || y >= 4) p.put(u, v, y, y == 4 || Math.abs(v) == 2 ? frame : PANE.get().defaultBlockState());
            }
            for (int u = a - 2; u <= a + 4; u++) for (int v = -3; v <= 3; v++) {
                int y = e + 2 - Math.abs(v);
                if (u <= a && y <= e + a - u) continue;                                                       // under the great roof
                Direction up = v > 0 ? p.ahead.getOpposite() : p.ahead;
                boolean rib = u >= a + 3 || u == a, rim = u == a + 4;
                if (v == 0) p.put(u, v, y, rim ? Plan.slab(FRAME_SLAB, true) : frame);
                else if (rib || Math.abs(v) == 3) p.put(u, v, y, Brush.stairs(FRAME_STAIRS, up, false));
                else {
                    p.put(u, v, y, GLASS);
                    if (Math.abs(v) < 2) p.put(u, v, y - 1, GLASS);
                }
            }
            for (int v = -1; v <= 1; v++) {                                                                  // steps down to the bog
                BlockPos q = p.at(a + 4, v, 0);
                int y = b.ground(q.getX(), q.getZ(), NONE);
                for (int s = 0; s < 6 && y != NONE && y < p.o.getY() - s; s++) {
                    BlockPos step = p.at(a + 4 + s, v, -s);
                    p.set(step, Brush.stairs(() -> Blocks.MOSSY_COBBLESTONE_STAIRS, p.right.getOpposite(), false));
                    b.footing(step.below(), 8, () -> stone(b));
                }
            }
            for (int v = -2; v <= 2; v += 4) b.hang(p.at(a + 4, v, e - 1), 0, () -> Blocks.LANTERN);
        }

        private void inside() {
            Brush b = p.b;
            BlockState soil = Blocks.PODZOL.defaultBlockState();
            for (int u = -a + 1; u <= a - 1; u++) for (int v = -c + 1; v <= c - 1; v++) {
                int away = a - Math.abs(u);
                boolean door = u > 0 && Math.abs(v) <= 2;
                if (door || away > 2) continue;
                p.put(u, v, 1, away == 1 ? soil : DECK.get().defaultBlockState());
                if (away == 1) {
                    p.put(u, v, 2, soil);
                    BlockState bush = (Math.floorMod(Math.floorDiv(v, 2) + (u > 0 ? 1 : 0), 3) == 0 ? BogBlocks.EMBER_THYME_BUSH : BogBlocks.HEARTH_SAGE_BUSH).get().defaultBlockState();
                    int high = b.chance(0.6) ? b.in(1, 3) : 0;
                    for (int y = 3; y < 3 + high; y++) p.put(u, v, y, bush);
                    if (high == 0) p.put(u, v, 3, herb(b));
                } else {
                    p.put(u, v, 1, soil);
                    p.put(u, v, 2, b.chance(0.88) ? herb(b) : Brush.AIR);
                }
            }
            for (int v = -c + 1; v <= c - 1; v++) for (int u = -a + 2; u <= a - 2; u++) {                      // what hangs from the roof
                BlockPos top = p.at(u, v, e + a - Math.abs(u) - 2);
                if (!b.get(top).isAir()) continue;
                boolean rib = Math.floorMod(v, 3) == 0;
                double k = b.random().nextDouble();
                if (u == 0 && rib && Math.floorMod(v, 6) == 0) b.hang(p.at(0, v, e + a - 1), b.in(1, 2), () -> Blocks.LANTERN);
                else if (rib && k < 0.45) vial(b, top, b.in(0, 2));
                else if (k < 0.30) berries(b, top, b.in(1, 4));
            }
            // the apothecary's bench at the far end
            int v = -c + 1;
            p.put(-1, v, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            p.put(-1, v, 2, Blocks.BREWING_STAND.defaultBlockState().setValue(BrewingStandBlock.HAS_BOTTLE[0], false));
            p.put(0, v, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            p.put(1, v, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
            b.stock(p.at(1, v, 1), "apothecary_chest");
            v = c - 1;
            p.put(0, v, 1, Blocks.CRAFTING_TABLE);
            p.put(0, v, 2, Plan.candles(b.in(2, 4)));
            p.put(-1, v, 1, Blocks.COMPOSTER);
            p.put(1, v, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            b.stock(p.at(1, v, 1), "apothecary_chest");
        }

        /** Panes that have fallen in, two places where the bushes have pushed through the roof, and snow. */
        private void ruin() {
            Brush b = p.b;
            for (int u = -a - 1; u <= a + 4; u++) for (int v = -c; v <= c; v++) for (int y = 2; y <= e + a; y++) {
                BlockState s = p.get(u, v, y);
                if (s.is(PANE.get()) && b.chance(0.09) || s.is(GLASS.get()) && b.chance(0.05)) p.clear(u, v, y);
            }
            for (int hole = 0; hole < 2; hole++) {
                int side = b.any(-1, 1), v0 = b.in(-c + 2, c - 2), u0 = side * (a - 1);
                BlockState bush = (b.chance(0.6) ? BogBlocks.HEARTH_SAGE_BUSH : BogBlocks.EMBER_THYME_BUSH).get().defaultBlockState();
                for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) for (int y = -2; y <= 3; y++) {
                    double d = u * u + v * v + (y - 0.5) * (y - 0.5) * 0.6;
                    BlockPos q = p.at(u0 + u, v0 + v, e + 1 + y);
                    if (d > 4.4 || Math.abs(v0 + v) >= c) continue;
                    if (b.get(q).is(GLASS.get())) p.set(q, Brush.AIR);
                    if (d < 3.2 && b.chance(0.72)) b.open(q, bush);
                }
            }
            for (int u = -a - 1; u <= a + 4; u++) for (int v = -c; v <= c; v++) {
                if (!b.chance(0.55)) continue;
                for (int y = e + a + 1; y >= e - 1; y--) {
                    BlockState s = p.get(u, v, y);
                    if (s.isAir()) continue;
                    if ((s.is(GLASS.get()) || s.is(FRAME.get())) && p.get(u, v, y + 1).isAir()) b.open(p.at(u, v, y + 1), Plan.drift(b.in(1, 2)));
                    break;
                }
            }
        }
    }

    /** Glow berries on their vine. */
    private static void berries(Brush b, BlockPos top, int length) {
        int room = 0;
        while (room < length && b.reach(top.below(room)) && b.get(top.below(room)).isAir()) room++;
        for (int k = 0; k < room; k++) {
            BlockState vine = (k == room - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(BlockStateProperties.BERRIES, b.chance(0.6));
            b.open(top.below(k), vine);
        }
    }

    // ------------------------------------------------------------------------- pools
    /** Emerald water that never freezes, in a ring of mossy stone as high as a knee. Some have an arbour of willow with vials over them. */
    static boolean pool(Brush b) {
        if (b.unevenness(5) > 3 || b.near(FRAME, 9, 0, 3, 1)) return false;
        BlockPos c = b.at();
        double r = 1.9 + b.random().nextDouble() * 1.6, lump = b.turn();
        int e = (int) Math.ceil(r + 3);
        for (int pass = 0; pass < 2; pass++) for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double a = Math.atan2(z, x), far = Math.sqrt(x * x + z * z) + 0.35 * Math.sin(3 * a + lump);
            BlockPos q = c.offset(x, 0, z);
            if (far <= r) {
                if (pass == 0) {
                    b.force(q.below(2), stone(b));
                    b.footing(q.below(3), 5, () -> stone(b));
                    for (int y = 2; y <= 4; y++) if (b.isOpen(q.above(y))) b.force(q.above(y), Brush.AIR);
                } else {
                    for (int y = -1; y <= 1; y++) b.force(q.above(y), BogBlocks.CAULDRON_SPRING_WATER);
                }
            } else if (far <= r + 1.25 && pass == 0) {
                for (int y = -2; y <= 1; y++) b.force(q.above(y), stone(b));
                b.footing(q.below(3), 5, () -> stone(b));
                if (b.chance(0.18)) b.force(q.above(2), b.chance(0.4) ? Plan.candles(b.in(1, 3)) : b.chance(0.5) ? Blocks.MOSS_CARPET.defaultBlockState() : Brush.SNOW);
            } else if (far <= r + 2.4 && pass == 0) {
                int y = b.ground(q.getX(), q.getZ(), NONE);
                if (y == NONE || Math.abs(y - c.getY()) > 2) continue;
                b.force(q.atY(y), b.chance(0.6) ? Blocks.MOSS_BLOCK.defaultBlockState() : stone(b));
                if (y == c.getY() && b.chance(0.5)) {
                    b.open(q.above(), b.chance(0.45) ? herb(b) : Brush.stairs(() -> Blocks.MOSSY_COBBLESTONE_STAIRS, Direction.getNearest(-x, 0, -z, Direction.NORTH), false));
                }
            }
        }
        if (b.chance(0.55)) arbour(b, c, (int) Math.ceil(r) + 1);
        return true;
    }

    private static void arbour(Brush b, BlockPos c, int out) {
        Plan p = new Plan(b, c, b.side());
        int h = b.in(5, 6);
        for (int u = -out; u <= out; u += 2 * out) for (int v = -1; v <= 1; v += 2) {
            for (int y = 2; y <= h; y++) p.put(u, v, y, Brush.pillar(WILLOW, Direction.Axis.Y));
            b.footing(p.at(u, v, 1), 9, () -> Brush.pillar(WILLOW, Direction.Axis.Y));
        }
        for (int v = -1; v <= 1; v += 2) for (int u = -out - 1; u <= out + 1; u++) {
            p.put(u, v, h + 1, Brush.pillar(WILLOW, p.right.getAxis()));
            if (Math.abs(u) < out && b.chance(0.55)) vial(b, p.at(u, v, h), b.in(0, 2));
            if (b.chance(0.4)) b.snow(p.at(u, v, h + 1));
        }
        for (int u = -out; u <= out; u += 2) {
            p.open(u, 0, h + 1, Brush.pillar(WILLOW, p.ahead.getAxis()));
            if (u != -out && u != out && b.chance(0.5)) vial(b, p.at(u, 0, h), b.in(0, 1));
        }
    }

    // ------------------------------------------------------------------------- boardwalks
    /** A crooked walk of old planks from tussock to tussock, over the water on posts. */
    static boolean boardwalk(Brush b) {
        int sea = b.level().getSeaLevel(), deck = sea;                                               // the planks lie a block above the ice
        Direction d = b.side();
        BlockPos p = b.at().atY(deck).relative(d, -b.in(8, 13));
        Set<BlockPos> cells = new LinkedHashSet<>();
        List<BlockPos> spine = new ArrayList<>();
        Direction turn = b.chance(0.5) ? d.getClockWise() : d.getCounterClockWise();
        for (int part = 0; part < 4; part++) {
            Direction way = part % 2 == 0 ? d : turn;
            int steps = part % 2 == 0 ? b.in(6, 10) : b.in(2, 5);
            for (int s = 0; s < steps; s++) {
                p = p.relative(way);
                spine.add(p);
                for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) cells.add(p.offset(x, 0, z));
                if (b.chance(0.16)) cells.add(p.relative(way.getClockWise(), b.any(-1, 2)));
            }
        }
        int wet = 0;
        for (BlockPos q : cells) if (b.reach(q) && !b.get(q.below(1)).getFluidState().isEmpty()) wet++;
        if (wet < 14) return false;
        for (BlockPos q : cells) {
            int y = b.ground(q.getX(), q.getZ(), NONE);
            if (y == NONE || y > deck + 1) continue;
            if (y >= deck) q = q.atY(y);
            if (!b.isOpen(q.above()) || b.get(q).is(BogBlocks.CAULDRON_SPRING_WATER.get())) continue;
            boolean mossy = Math.floorMod(Math.floorDiv(q.getX(), 3) * 31 + Math.floorDiv(q.getZ(), 2) * 17, 5) < 2;
            b.force(q, y >= deck - 1 && mossy ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : (mossy ? DECK.get() : Blocks.SPRUCE_PLANKS).defaultBlockState());
            if (!b.get(q.above()).isAir()) b.force(q.above(), Brush.AIR);
            if (b.chance(0.2)) b.snow(q);
        }
        for (int i = 1; i < spine.size(); i += 4) {
            BlockPos s = spine.get(i);
            for (int k = 0; k < 2; k++) {
                BlockPos q = s.offset(k == 0 ? -1 : 2, 0, k == 0 ? b.in(0, 1) : b.in(0, 1));
                if (d.getAxis() == Direction.Axis.X) q = s.offset(b.in(0, 1), 0, k == 0 ? -1 : 2);
                if (cells.contains(q) || !b.reach(q) || !b.isOpen(q.above())) continue;
                int y = b.ground(q.getX(), q.getZ(), NONE);
                if (y == NONE || y >= deck || deck - y > 9) continue;
                int top = deck + b.in(1, 2);
                for (int h = y + 1; h <= top; h++) b.force(q.atY(h), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
                if (b.chance(0.4)) b.force(q.atY(top + 1), Blocks.LANTERN.defaultBlockState());
                else b.snow(q.atY(top));
            }
        }
        return true;
    }

    /** The ponds of the bog are warm. Takes the ice of the first frost away again, all but a crust along some of the banks, and sows the beds with lit pickles, whose light keeps the water open. */
    static boolean thaw(Brush b) {
        int top = b.level().getSeaLevel() - 1, x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            BlockPos p = new BlockPos(x, top, z);
            if (!b.get(p).is(Blocks.ICE) || !b.level().getBiome(p).is(FrostboundBiomes.APOTHECARY_GREENHOUSE_BOG)) continue;
            boolean bank = false, leak = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState beside = b.get(p.relative(d));
                leak |= !beside.is(Blocks.ICE) && beside.getFluidState().isEmpty() && !beside.isFaceSturdy(b.level(), p.relative(d), d.getOpposite());
                bank |= !beside.is(Blocks.ICE) && beside.getFluidState().isEmpty();
            }
            if (leak || bank && Math.floorMod(Math.floorDiv(x, 4) * 7 + Math.floorDiv(z, 4) * 5, 9) < 4) continue;
            b.force(p, Blocks.WATER.defaultBlockState());
            if (!b.get(p.above()).isAir()) b.force(p.above(), Brush.AIR);
            if (Math.floorMod(x * 3 + z, 5) != 0 || Math.floorMod(x + z * 2, 3) == 1) continue;
            int down = 1;
            while (down < 5 && b.get(p.below(down)).is(Blocks.WATER)) down++;
            BlockPos bed = p.below(down);
            if (down < 5 && b.get(bed).canOcclude() && down > 1) b.force(bed.above(), Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, b.in(3, 4)).setValue(SeaPickleBlock.WATERLOGGED, true));
        }
        return true;
    }

    // ------------------------------------------------------------------------- willows
    /** A crooked willow on stilts of root, with a flat roof of frosted leaves that hangs down on all sides, and potion vials among the shoots. */
    static boolean willow(Brush b) {
        BlockPos foot = b.at();
        int sea = b.level().getSeaLevel();
        if (foot.getY() < sea - 4 || b.near(WILLOW, 5, 1, 5, 1) || b.near(FRAME, 7, 0, 7, 1)) return false;
        int h = b.in(8, 12);
        for (int y = Math.max(1, sea - foot.getY()); y <= h + 2; y++) if (!b.isOpen(foot.above(y))) return false;
        Direction lean = b.side();
        BlockPos top = foot;
        for (int y = -2; y <= h; y++) {
            int off = y < h / 3 ? 0 : y < 2 * h / 3 ? 1 : 2;
            for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) {
                BlockPos q = foot.offset(x, y, z).relative(lean, off);
                if (y > 0 || !b.get(q).canOcclude()) b.force(q, Brush.pillar(WILLOW, Direction.Axis.Y));
            }
            top = foot.above(y).relative(lean, off);
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {                                                // roots
            BlockPos q = foot.offset(d == Direction.EAST ? 2 : d == Direction.WEST ? -1 : b.in(0, 1), 0, d == Direction.SOUTH ? 2 : d == Direction.NORTH ? -1 : b.in(0, 1));
            for (int s = 0; s < b.in(1, 3); s++) {
                BlockPos r = q.relative(d, s);
                for (int y = s == 0 ? 2 : 1; y > -5 && !b.get(r.above(y)).canOcclude(); y--) b.force(r.above(y), Brush.pillar(WILLOW, s == 0 || y < 1 ? Direction.Axis.Y : d.getAxis()));
            }
        }
        List<BlockPos> tufts = new ArrayList<>();
        tufts.add(top.above());
        int arms = b.in(4, 6);
        double turn = b.turn();
        for (int k = 0; k < arms; k++) {
            double a = turn + k * 2 * Math.PI / arms + b.random().nextDouble() * 0.4;
            int far = b.in(3, 5), drop = b.in(0, 2);
            BlockPos last = top;
            for (int s = 1; s <= far; s++) {
                BlockPos q = top.offset((int) Math.round(Math.cos(a) * (s + 0.5)), s < 2 ? -drop : 1 - drop, (int) Math.round(Math.sin(a) * (s + 0.5)));
                Direction.Axis axis = Math.abs(Math.cos(a)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z;
                b.open(q, Brush.pillar(WILLOW, axis));
                if (q.getX() != last.getX() && q.getZ() != last.getZ()) b.open(new BlockPos(q.getX(), q.getY(), last.getZ()), Brush.pillar(WILLOW, axis));
                last = q;
            }
            tufts.add(last.above());
        }
        Set<BlockPos> crown = new LinkedHashSet<>();
        for (BlockPos t : tufts) {
            double r = t == tufts.getFirst() ? 3.8 : 2.4 + b.random().nextDouble() * 0.9;
            int e = (int) Math.ceil(r);
            for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) for (int y = 0; y <= 1; y++) {
                double d = Math.sqrt(x * x + z * z) + y * 1.2;
                if (d > r + (b.chance(0.5) ? 0.35 : -0.1)) continue;
                BlockPos q = t.offset(x, y, z);
                if (b.open(q, LEAVES)) crown.add(q);
            }
        }
        for (BlockPos q : crown) {
            BlockPos under = q.below();
            if (crown.contains(under) || !b.get(under).isAir() || !b.reach(under)) continue;
            int beside = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (!crown.contains(q.relative(d))) beside++;
            double k = b.random().nextDouble();
            if (k < (beside > 0 ? 0.62 : 0.14)) strand(b, under, beside > 0 ? b.in(2, 6) : b.in(1, 3));
            else if (k < (beside > 0 ? 0.70 : 0.30)) vial(b, under, b.in(1, 5));
            else if (k < (beside > 0 ? 0.72 : 0.325)) b.hang(under, b.in(1, 4), () -> Blocks.LANTERN);
        }
        return true;
    }

    private static void strand(Brush b, BlockPos top, int length) {
        int room = 0;
        while (room < length && b.reach(top.below(room)) && b.get(top.below(room)).isAir()) room++;
        for (int k = 0; k < room; k++) b.open(top.below(k), STRAND.get().defaultBlockState().setValue(StrandBlock.TIP, k == room - 1));
    }

    // ------------------------------------------------------------------------- mushrooms
    /** A frostcap as tall as a hut, often with a small one beside it. */
    static boolean frostcap(Brush b) {
        if (!cap(b, b.at(), b.in(6, 9), 2.6 + b.random().nextDouble() * 1.6)) return false;
        int more = b.in(0, 2);
        for (int k = 0; k < more; k++) {
            double a = b.turn();
            int far = b.in(5, 7), x = b.at().getX() + (int) Math.round(Math.cos(a) * far), z = b.at().getZ() + (int) Math.round(Math.sin(a) * far), y = b.ground(x, z, NONE);
            if (y != NONE && Math.abs(y - b.at().getY()) < 4) cap(b, new BlockPos(x, y, z), b.in(3, 4), 1.5);
        }
        return true;
    }

    private static boolean cap(Brush b, BlockPos foot, int h, double r) {
        int e = (int) Math.ceil(r);
        for (int y = 1; y < h; y++) if (!b.isOpen(foot.above(y))) return false;
        for (int x = -e; x <= e; x += e) for (int z = -e; z <= e; z += e) for (int y = h - 1; y <= h + 2; y++) if (!b.isOpen(foot.offset(x, y, z))) return false;
        BlockState skin = (b.chance(0.55) ? BogBlocks.RED_FROSTCAP_BLOCK : BogBlocks.TEAL_FROSTCAP_BLOCK).get().defaultBlockState();
        for (int y = 1; y < h; y++) b.open(foot.above(y), Brush.pillar(BogBlocks.FROSTCAP_STEM, Direction.Axis.Y));
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) {
            double d = Math.sqrt(x * x + z * z);
            BlockPos q = foot.offset(x, h, z);
            if (d <= r + 0.3) b.open(q, skin);
            if (d <= r + 0.3 && d > r - 0.75 && r > 2) {                                                  // the rim turns down, with ice on it
                b.open(q.below(), skin);
                if (b.chance(0.6)) b.icicle(q.below(2), b.in(1, 2));
            } else if (d <= r + 0.3 && d > r - 0.75 && b.chance(0.5)) {
                b.icicle(q.below(), 1);
            }
            if (d <= r * 0.62 + 0.2) b.open(q.above(), skin);
            if (r > 3 && d <= 1.1) b.open(q.above(2), skin);
        }
        for (int x = -e; x <= e; x++) for (int z = -e; z <= e; z++) for (int y = h + 2; y >= h; y--) {
            BlockPos q = foot.offset(x, y, z);
            if (!b.get(q).is(skin.getBlock())) continue;
            if (b.chance(0.62)) b.snow(q);
            break;
        }
        return true;
    }
}

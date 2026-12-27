package dev.frostbound.tale.world;

import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.cotton.SugarSpinnerBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.synth.Noise;

/**
 * Spindle Hollow, where the cotton candy is picked, weighed, rolled onto paper and sent off, and where Old Dizzy stands: a copper drum as big as a house that spins what the trees do not give.
 * On the night the furnaces went out it was still turning. There was no sugar left in it, but there was frost. docs/spec/AM13b_plan.md has the story.
 */
final class SpindleHollow {
    private SpindleHollow() {}

    /** Where the brook runs, counted from the heart along the front. */
    private static final int BROOK = 0;
    private static final Settlement.Kind LEVEL = Town.inland(FrostboundBiomes.COTTON_CANDY_ORCHARD, 256, 48, 9108, 26, 11);

    // ------------------------------------------------------------------------- what stands where
    /** The town looks down on the brook. Old Dizzy has the middle, the market lies in front of it, and at the bottom of the lane is the wash-house, as far from the candy as it could be put. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        Noise line = Orchard.line(land.state());
        for (int far = 12; far <= 24; far += 12) for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (Math.abs(line.get(x + (int) (Math.cos(a) * far), 0, z + (int) (Math.sin(a) * far))) < Orchard.BANK + 0.004) return null;
        }
        Direction front = null;
        int brook = 99;
        for (Direction d : Direction.Plane.HORIZONTAL) for (int far = 34; far <= 48; far += 2) {
            if (Math.abs(line.get(x + d.getStepX() * far, 0, z + d.getStepZ() * far)) > Orchard.SHORE * 0.4) continue;
            if (far < brook) {
                brook = far;
                front = d;
            }
            break;
        }
        if (front == null) return null;
        for (Direction d : Direction.Plane.HORIZONTAL) if (!land.is(x + d.getStepX() * 40, z + d.getStepZ() * 40, FrostboundBiomes.COTTON_CANDY_ORCHARD)) return null;
        Settlement.Site s = LEVEL.lie().fit(land, x, z, seed);
        if (s == null || s.heart().getY() > 88) return null;
        int[] lie = layout(line, s.heart(), front, brook);
        for (int k : new int[] {1, 4, 5, 6}) if (lie[1 + 2 * k] == Settlement.NONE && !land.last()) return null;          // not a town without its houses
        return new Settlement.Site(s.heart(), front, lie, seed);
    }

    /** How far it reaches, what it is, and where it would like to stand, the best place first. */
    private record Wish(int half, Town.Part part, int... places) {}

    private static final Wish[] WISHES = {
        new Wish(7, SpindleHollow::motherTree, -18, 12, 18, 12), new Wish(8, SpindleHollow::weigher, 19, 9, -19, 9, 20, 14), new Wish(3, (p, b, t) -> stall(p, b, t, Flavor.PINK), -6, 12, 6, 12),
        new Wish(3, (p, b, t) -> stall(p, b, t, Flavor.LEMON), 6, 12, 8, 14), new Wish(9, SpindleHollow::rollers, -20, -6, 20, -8, -21, -10), new Wish(10, SpindleHollow::lodge, 21, -13, -21, -17, 21, -20, 24, -26),
        new Wish(10, SpindleHollow::barn, 0, -25, 0, -30, -4, -25, 4, -25), new Wish(8, SpindleHollow::bunkhouse, -21, -25, 20, -34, -20, -30, -38, -6), new Wish(6, SpindleHollow::nursery, 17, 25, -17, 27, 34, 8, 34, -28),
        new Wish(5, SpindleHollow::den, -16, 27, 32, 22, -33, 8, 30, 26, 38, 6), new Wish(4, SpindleHollow::green, 8, 22, -8, 22, 9, 23, -9, 23, 9, 21, 24, 22, 33, 2, -33, 4, -32, -14, 14, -33, -14, -38, 26, -38), new Wish(3, (p, b, t) -> stall(p, b, t, Flavor.LILAC), 0, 16, -31, 4, 31, 0, 12, 20, -12, 20),
        new Wish(5, SpindleHollow::parkedCarts, 34, -4, -36, -8, 12, -39, -12, -40), new Wish(4, SpindleHollow::lookout, -36, -22, 36, -26, -12, -40, 14, -40, -34, 18, 34, 18)};

    /** Deals out the lots. None of them may lie in the meadow by the brook, for it winds, and may come back behind the houses. Two numbers for each: where it stands, or that it does not. */
    private static int[] layout(Noise line, BlockPos heart, Direction front, int brook) {
        Settlement.Site s = new Settlement.Site(heart, front, new int[0], 0);
        List<Town.Lot> lots = new ArrayList<>(List.of(new Town.Lot(0, -2, 10, null), new Town.Lot(0, brook - 9, 7, null)));
        int[] lie = new int[1 + 2 * WISHES.length];
        lie[BROOK] = brook;
        for (int k = 0; k < WISHES.length; k++) {
            Wish w = WISHES[k];
            lie[1 + 2 * k] = Settlement.NONE;
            for (int j = 0; j < w.places.length && lie[1 + 2 * k] == Settlement.NONE; j += 2) {
                int u = w.places[j], v = w.places[j + 1];
                boolean dry = Landing.free(lots, u, v, w.half);
                for (int du = -1; du <= 1 && dry; du++) for (int dv = -1; dv <= 1 && dry; dv++) {
                    BlockPos q = s.at(u + du * w.half, v + dv * w.half, 0);
                    dry = Math.abs(line.get(q.getX(), 0, q.getZ())) > Orchard.BANK;
                }
                if (!dry) continue;
                lots.add(new Town.Lot(u, v, w.half, null));
                lie[1 + 2 * k] = u;
                lie[2 + 2 * k] = v;
            }
        }
        return lie;
    }

    /** The town as it was drawn, before any brook had a say in it. */
    static Settlement.Site pattern(BlockPos heart, Direction front) {
        int[] lie = new int[1 + 2 * WISHES.length];
        lie[BROOK] = 44;
        for (int k = 0; k < WISHES.length; k++) System.arraycopy(WISHES[k].places, 0, lie, 1 + 2 * k, 2);
        return new Settlement.Site(heart, front, lie, 4711);
    }

    static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        lots.add(new Town.Lot(0, -2, 10, SpindleHollow::dizzy));
        lots.add(new Town.Lot(0, s.lie()[BROOK] - 9, 7, SpindleHollow::washHouse));
        for (int k = 0; k < WISHES.length; k++) if (s.lie()[1 + 2 * k] != Settlement.NONE) lots.add(new Town.Lot(s.lie()[1 + 2 * k], s.lie()[2 + 2 * k], WISHES[k].half, WISHES[k].part));
        for (int k = 0; k < lots.size(); k++) {
            Town.Lot l = lots.get(k);
            int[] box = box(s, l, k == 1);
            lots.set(k, new Town.Lot(l.u(), l.v(), l.half(), (p, b, t) -> {
                Orchard.shape(b, box);
                l.part().build(p, b, t);
            }));
        }
        return lots.toArray(Town.Lot[]::new);
    }

    /** From the lowest x and z to the highest. The boards of the wash-house go out over the brook. */
    private static int[] box(Settlement.Site s, Town.Lot l, boolean pier) {
        BlockPos one = s.at(l.u() - l.half(), l.v() - l.half(), 0), other = s.at(l.u() + l.half(), l.v() + l.half() + (pier ? 7 : 0), 0);
        return new int[] {Math.min(one.getX(), other.getX()), Math.min(one.getZ(), other.getZ()), Math.max(one.getX(), other.getX()), Math.max(one.getZ(), other.getZ())};
    }

    /** What the other chunks round this one build here, or have built already. */
    static List<int[]> boxes(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        List<int[]> found = new ArrayList<>();
        for (Settlement.Site s : Settlement.around(b.level(), TOWN.kind, x0 + 8, z0 + 8, 72)) {
            Town.Lot[] lots = plan(s);
            for (int k = 0; k < lots.length; k++) {
                BlockPos q = s.at(lots[k].u(), lots[k].v(), 0);
                if ((q.getX() & ~15) != x0 || (q.getZ() & ~15) != z0) found.add(box(s, lots[k], k == 1));
            }
        }
        return found;
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.COTTON_CANDY_ORCHARD, 256, 48, 120, 1.0, 9108, SpindleHollow::fit), 13,
        b -> (b.chance(0.86) ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT).defaultBlockState(), () -> Blocks.PALE_OAK_FENCE, () -> Blocks.LANTERN, SpindleHollow::plan);

    static boolean free(Brush b, int margin) {
        return !TOWN.covers(b, margin);
    }

    // ------------------------------------------------------------------------- how they build
    private static final Supplier<Block> PLANKS = () -> Blocks.PALE_OAK_PLANKS, SEAT = () -> Blocks.PALE_OAK_STAIRS, SLAB = () -> Blocks.PALE_OAK_SLAB, FENCE = () -> Blocks.PALE_OAK_FENCE, LANTERN = () -> Blocks.LANTERN,
        LOG = () -> Blocks.STRIPPED_PALE_OAK_LOG;
    private static final Supplier<Block> PAPER = () -> Cotton.PAPER_STEM.get();

    /** Walls the color of paper between posts of rolled paper, and on each house a roof in one of the three colors that grow here. */
    private static House.Style style(Flavor roof) {
        Supplier<Block> stairs = () -> switch (roof) {
            case PINK -> Blocks.CHERRY_STAIRS;
            case LILAC -> Blocks.PURPUR_STAIRS;
            case LEMON -> Blocks.SMOOTH_SANDSTONE_STAIRS;
        }, slab = () -> switch (roof) {
            case PINK -> Blocks.CHERRY_SLAB;
            case LILAC -> Blocks.PURPUR_SLAB;
            case LEMON -> Blocks.SMOOTH_SANDSTONE_SLAB;
        }, full = () -> switch (roof) {
            case PINK -> Blocks.CHERRY_PLANKS;
            case LILAC -> Blocks.PURPUR_BLOCK;
            case LEMON -> Blocks.SMOOTH_SANDSTONE;
        };
        return new House.Style(b -> Blocks.STONE_BRICKS.defaultBlockState(), b -> Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE).defaultBlockState(), PAPER, PLANKS, SEAT, SLAB, FENCE, stairs, slab, full, () -> Blocks.CHERRY_DOOR, () -> Blocks.CHERRY_TRAPDOOR, LANTERN, 0.0);
    }

    private static House house(Plan p, Flavor roof) {
        return new House(p, style(roof)).iced().lived().sweet();
    }

    private static BlockState candy(Flavor f) {
        return Cotton.CANDY.get(f).get().defaultBlockState();
    }

    static BlockState cloth(DyeColor c) {
        return Blocks.CARPET.pick(c).defaultBlockState();
    }

    static DyeColor dye(Flavor f) {
        return switch (f) {
            case PINK -> DyeColor.PINK;
            case LILAC -> DyeColor.MAGENTA;
            case LEMON -> DyeColor.YELLOW;
        };
    }

    private static BlockState log(Direction.Axis axis) {
        return Brush.pillar(LOG, axis);
    }

    /** The same place, looking at the market. */
    private static Plan inward(Plan p, Settlement.Site s) {
        int u = s.u(p.o.getX(), p.o.getZ()), v = s.v(p.o.getX(), p.o.getZ()) - 7;
        return new Plan(p.b, p.o, Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead);
    }

    private static void plaque(Plan p, int u, int v, int y, String key) {
        Clutter.plaque(p.b, p.at(u, v, y), p.ahead, "hollow." + key);
    }

    private static void sign(Plan p, int u, int v, Direction out, String key) {
        Clutter.sign(p.b, p.at(u, v, 1), out, "hollow." + key);
    }

    static BlockState spinner(Flavor f, int stage) {
        return Cotton.SUGAR_SPINNER.get().defaultBlockState().setValue(SugarSpinnerBlock.FLAVOR, f).setValue(SugarSpinnerBlock.STAGE, stage);
    }

    /** A bale as it leaves the orchard: two by two by two. */
    static void bale(Plan p, int u, int v, int y, Flavor f) {
        for (int k = 0; k < 8; k++) p.put(u + (k & 1), v + (k >> 1 & 1), y + (k >> 2), candy(f));
    }

    // ------------------------------------------------------------------------- Old Dizzy
    private static BlockState swirl(double u, double v, double y) {
        int k = Math.floorMod((int) Math.floor(Math.atan2(v, u) / (2 * Math.PI) * 3 + Math.hypot(u, v) * 0.20 + y * 0.16), 3);
        return candy(Flavor.values()[k]);
    }

    /** A drum of copper with a bowl on top. In the bowl turns the spindle, and over it, on a timber frame, lies the longest paper cone that was ever rolled, with all that came out before the sugar ended. */
    private static void dizzy(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -10, -10, 10, 10);
        BlockState body = Blocks.CUT_COPPER.waxed().unaffected().defaultBlockState(), dull = Blocks.CUT_COPPER.waxed().exposed().defaultBlockState(), plate = Blocks.COPPER_BLOCK.waxed().unaffected().defaultBlockState(),
            old = Blocks.COPPER_BLOCK.waxed().exposed().defaultBlockState(), rib = Blocks.CHISELED_COPPER.waxed().exposed().defaultBlockState(), grate = Blocks.COPPER_GRATE.waxed().unaffected().defaultBlockState(),
            brick = Blocks.STONE_BRICKS.defaultBlockState();
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            double d = Math.hypot(u, v), a = Math.atan2(v, u);
            if (d <= 8.5 || d <= 9.7 && b.chance(0.7)) {
                p.put(u, v, 0, d > 6.6 && b.chance(0.12) ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : brick);
                b.footing(p.at(u, v, -1), 5, () -> brick);
            }
            if (d > 5.6 && d <= 6.6) {
                boolean post = Math.abs(Math.sin(4 * a)) < 0.3, window = Math.abs(Math.cos(4 * a)) < 0.36;
                for (int y = 1; y <= 6; y++) p.put(u, v, y, post ? rib : y == 1 ? old : y == 6 ? plate : window && (y == 3 || y == 4) ? grate : y == 2 ? dull : body);
            }
            if (d <= 5.6) p.put(u, v, 6, plate);
            if (d <= 6.6) p.put(u, v, 7, d < 2.4 ? plate : swirl(u, v, 7));
            if (d > 6.6 && d <= 7.6) p.put(u, v, 7, plate);
            if (d > 3.4 && d <= 7.1 && b.chance(d < 4.6 ? 0.55 : 0.95)) p.put(u, v, 8, swirl(u, v, 8));
            if (d > 7.1 && d <= 8.1) p.put(u, v, 8, plate);
            if (d > 6.0 && d <= 7.6 && b.chance(0.75)) p.put(u, v, 9, swirl(u, v, 9));
            if (d > 7.6 && d <= 8.6) {
                p.put(u, v, 9, plate);
                p.put(u, v, 10, Plan.slab(Blocks.CUT_COPPER_SLAB.waxed().exposed(), false));
                if (b.chance(0.22)) b.open(p.at(u, v, 8), ModBlocks.ICING_DRIP);
            }
        }
        // the spindle
        for (int y = 1; y <= 10; y++) p.put(0, 0, y, rib);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (u != 0 || v != 0) {
            p.put(u, v, 8, plate);
            p.put(u, v, 9, grate);
            p.put(u, v, 10, Plan.slab(Blocks.CUT_COPPER_SLAB.waxed().unaffected(), false));
            if (u == 0 || v == 0) p.put(u, v, 5, grate);
            p.put(u, v, 1, Plan.slab(Blocks.CUT_COPPER_SLAB.waxed().exposed(), false));
        }
        p.put(0, 0, 11, Blocks.LIGHTNING_ROD.waxed().unaffected());
        machineRoom(p, b);
        winder(p, b);
        // up along the outside to the rim, for whoever has to poke at something
        for (int k = 0; k <= 8; k++) {
            int v = 6 - k;
            p.put(-9, v, k + 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
            p.put(-10, v, k + 1, PLANKS);
            p.put(-10, v, k + 2, FENCE);
            if (k % 4 == 3) for (int u = -10; u <= -9; u++) for (int y = 1; y <= k; y++) p.put(u, v, y, log(Direction.Axis.Y));
        }
        for (int u = -10; u <= -8; u++) for (int v = -5; v <= -3; v++) {
            if (Math.hypot(u, v) <= 8.6) continue;
            p.put(u, v, 9, PLANKS);
            if (u == -10 || v == -5) p.put(u, v, 10, FENCE);
        }
        for (int y = 1; y <= 8; y++) p.put(-10, -5, y, log(Direction.Axis.Y));
        p.open(-10, -5, 11, LANTERN);
        Clutter.sign(b, p.at(-9, -4, 10), p.right, "hollow.spindle");
        // the chimney, cold
        for (int y = 1; y <= 13; y++) p.put(-7, -7, y, y < 4 ? old : y % 5 == 0 ? rib : dull);
        for (int k = 1; k <= 2; k++) p.put(-7 + k, -7 + k, 4, dull);
        p.put(-6, -7, 4, dull);
        p.put(-5, -6, 4, dull);
        p.put(-7, -7, 14, Blocks.COPPER_BARS.waxed().exposed());
        p.put(-7, -7, 15, Plan.slab(Blocks.CUT_COPPER_SLAB.waxed().exposed(), false));
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) if (b.chance(0.35)) p.snow(u, v, 16, 9);
        plaque(p, 2, 7, 2, "dizzy");
        plaque(p, -2, 7, 2, "dizzy_rules");
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 2; y++) p.open(side * 4, 8, y, FENCE);
            p.open(side * 4, 8, 3, LANTERN);
        }
    }

    private static void machineRoom(Plan p, Brush b) {
        BlockState door = Blocks.COPPER_DOOR.waxed().exposed().defaultBlockState().setValue(DoorBlock.FACING, p.ahead.getOpposite());
        p.put(0, 6, 1, door);
        p.put(0, 6, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // whatever it was that came out did not use the door
        for (int u = -2; u <= 2; u++) for (int y = 1; y <= 4; y++) {
            boolean through = Math.hypot(u, (y - 1.6) * 1.1) < 1.9;
            for (int v = -7; v <= -5; v++) if (through) p.clear(u, v, y);
        }
        for (int y = 1; y <= 4; y++) for (int u = -2; u <= 2; u++) if (Math.hypot(u, (y - 1.6) * 1.1) < 1.9 && b.chance(0.5)) web(p, b, u, -6, y);
        for (int k = 0; k < 9; k++) {
            int u = b.in(-3, 3), v = b.in(-10, -7);
            if (!b.get(p.at(u, v, 0)).canOcclude()) continue;
            if (b.chance(0.5)) web(p, b, u, v, 1);
            else p.open(u, v, 1, Plan.drift(b.in(1, 3)));
        }
        for (int u = -5; u <= 5; u++) for (int v = -5; v <= 1; v++) {
            double d = Math.hypot(u, v);
            if (d > 5.6 || d < 1.6) continue;
            if (b.chance(d > 4 ? 0.34 : 0.12)) web(p, b, u, v, 5);
            if (d > 4 && b.chance(0.16)) web(p, b, u, v, b.in(2, 4));
        }
        p.put(0, -4, 1, Blocks.SPAWNER);
        if (b.level().getBlockEntity(p.at(0, -4, 1)) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(Cotton.RIME_WEAVER.get(), b.random());
        p.put(3, -4, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
        b.stock(p.at(3, -4, 1), "hollow_dizzy");
        // three cold fires on the left, and on the right the desk where the log is kept
        for (int v = -1; v <= 1; v++) for (int y = 1; y <= 2; y++) p.put(-5, v, y, y == 1 || v == 0 ? Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING, p.right) : Blocks.STONE_BRICKS.defaultBlockState());
        for (int y = 3; y <= 5; y++) p.put(-5, 0, y, Blocks.CUT_COPPER.waxed().exposed());
        p.put(-4, -3, 1, Blocks.COAL_BLOCK);
        p.open(-3, -4, 1, Clutter.barrel(Direction.UP));
        Clutter.lectern(b, p.at(5, 0, 1), p.right.getOpposite(), "dizzy_log");
        p.put(5, 1, 1, Blocks.CRAFTING_TABLE);
        p.put(5, -1, 1, Clutter.barrel(Direction.UP));
        p.open(5, -1, 2, Plan.candles(2));
        // sugar by the sack, all of them empty but these
        for (int[] q : new int[][] {{4, 3, 1}, {3, 4, 1}, {3, 3, 1}, {3, 4, 2}}) p.put(q[0], q[1], q[2], Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE));
        for (int[] q : new int[][] {{-4, 3}, {-3, 4}, {-3, 3}}) p.open(q[0], q[1], 1, Clutter.crate());
        for (int u = -3; u <= 3; u += 6) b.hang(p.at(u, 2, 5), 0, LANTERN);
        Clutter.plaque(b, p.at(-1, 5, 2), p.ahead.getOpposite(), "hollow.dizzy_fires");
    }

    /** Spun ice, but only where it has something to hold on to. */
    private static void web(Plan p, Brush b, int u, int v, int y) {
        BlockPos at = p.at(u, v, y);
        for (Direction side : Direction.values()) if (!b.isOpen(at.relative(side))) {
            p.open(u, v, y, Cotton.SPUN_ICE.get().defaultBlockState());
            return;
        }
    }

    /** The frame, the cone on it, and the cloud round the cone. */
    private static void winder(Plan p, Brush b) {
        for (int v = -6; v <= 0; v += 6) {
            b.footing(p.at(10, v, 0), 5, () -> log(Direction.Axis.Y));
            for (int y = 1; y <= 12; y++) p.put(10, v, y, log(Direction.Axis.Y));
            p.put(9, v, 0, Blocks.STONE_BRICKS);
        }
        for (int v = -6; v <= 0; v++) {
            p.put(10, v, 11, log(p.ahead.getAxis()));
            if (v % 6 != 0) p.put(10, v, 5, log(p.ahead.getAxis()));
        }
        for (int v : new int[] {-5, -1}) {
            for (int y = 10; y >= 7; y--) p.open(10, v, y, Brush.CHAIN);
            p.put(10, v, 6, Clutter.barrel(Direction.UP));
        }
        Flavor[] all = Flavor.values();
        BlockPos middle = p.at(-1, -1, 0);
        CottonTree.cloud(b, p.at(-1, -1, 15), 5.8, 11, b.turn(), q -> {
            double x = q.getX() - middle.getX(), z = q.getZ() - middle.getZ(), y = q.getY() - middle.getY();
            return candy(all[Math.floorMod((int) Math.floor(Math.atan2(z, x) / (2 * Math.PI) * 3 + y * 0.30), 3)]);
        }, null);
        for (int k = 0; k <= 24; k++) {                                          // thin where the hand would be, wide where the candy sits
            double t = k / 24.0, x = 11 - 11.5 * t, y = 12 + 7.5 * t, z = -3 + 2 * t, r = 0.3 + 1.35 * t;
            for (int u = (int) Math.floor(x - r); u <= Math.ceil(x + r); u++) for (int w = (int) Math.floor(y - r); w <= Math.ceil(y + r); w++) for (int v = (int) Math.floor(z - r); v <= Math.ceil(z + r); v++) {
                if (u <= 11 && Math.pow(u - x, 2) + Math.pow(w - y, 2) + Math.pow(v - z, 2) <= Math.max(0.36, r * r) && !(b.get(p.at(u, v, w)).getBlock() instanceof dev.frostbound.cotton.CottonCandyBlock)) p.put(u, v, w, Brush.pillar(PAPER, p.right.getAxis()));
            }
        }
        // the last threads still run from the bowl up into it
        for (int u = -6; u <= 5; u++) for (int v = -6; v <= 5; v++) {
            if (Math.hypot(u, v) > 6.4 || !b.chance(0.24)) continue;
            for (int y = 18; y >= 12; y--) if (b.get(p.at(u, v, y)).isAir() && b.get(p.at(u, v, y + 1)).getBlock() instanceof dev.frostbound.cotton.CottonCandyBlock) {
                CottonTree.strand(b, p.at(u, v, y), b.any(all), b.in(2, 6));
                break;
            }
        }
    }

    // ------------------------------------------------------------------------- the houses
    /** Ambrose Scruple weighs everything that comes in. In the evening he weighs it again, and it is less. */
    private static void weigher(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -8, -8, 8, 8);
        House h = house(p, Flavor.LILAC).wing(-5, -7, 5, 1, 1).wing(-5, -7, 0, 1, 2, false, false).raise();
        h.door(3, 1).hearth(5, -3, true).ladder(-5, -5, 0).windows(1.0);
        for (int u = -3; u <= 1; u++) h.keep(u, -2, 1, u == 1 ? Brush.AIR : Plan.counter(SLAB));                                // the counter
        p.open(-3, -2, 2, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        p.open(-1, -2, 2, candy(Flavor.LEMON));
        p.open(-2, -2, 2, Plan.candles(1));
        h.keep(0, -4, 1, Brush.AIR);
        Clutter.lectern(b, p.at(0, -4, 1), p.ahead, "scruple_ledger");
        h.furnish(House.Room.OFFICE, 0, -4, -6, 4, 0, "hollow_weigher").furnish(House.Room.STUDY, 1, -4, -6, -1, 0, "hollow_weigher").weather();
        plaque(p, 2, 2, 2, "weigher");
        plaque(p, 4, 2, 2, "weigher_rules");
        // the great balance: a bale on one side, and on the other everything heavy he owns
        for (int y = 0; y <= 8; y++) p.put(0, 5, y, y == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : log(Direction.Axis.Y));
        for (int v = 4; v <= 6; v += 2) p.put(0, v, 1, Brush.stairs(() -> Blocks.STONE_BRICK_STAIRS, v == 4 ? p.ahead : p.ahead.getOpposite(), false));
        p.open(0, 5, 9, LANTERN);
        for (int u = 1; u <= 5; u++) {
            p.put(-u, 5, 6, log(p.right.getAxis()));
            p.put(u, 5, 7, log(p.right.getAxis()));
        }
        for (int side = -1; side <= 1; side += 2) {
            int u = side * 5, pan = side < 0 ? 2 : 4;
            for (int y = pan + 1; y < (side < 0 ? 6 : 7); y++) p.put(u, 5, y, Brush.CHAIN);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) p.put(u + x, 5 + z, pan, Plan.slab(() -> Blocks.CUT_COPPER_SLAB.waxed().exposed(), true));
        }
        p.put(-6, 5, 3, Blocks.CHIPPED_ANVIL);
        p.put(-4, 6, 3, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        p.put(-5, 4, 3, Clutter.barrel(Direction.UP));
        p.put(4, 5, 5, candy(Flavor.PINK));
        p.put(6, 5, 5, candy(Flavor.PINK));
        p.put(5, 4, 5, candy(Flavor.PINK));
        sign(p, 0, 7, p.ahead, "balance");
        bale(p, 6, -1, 1, Flavor.LILAC);
        p.open(7, 1, 1, Clutter.crate());
        for (int u = -8; u <= -7; u++) p.open(u, -2, 1, Clutter.crate());
    }

    /** Ream and Quire. Paper comes in by the sheet and goes out as cones. */
    private static void rollers(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -9, -9, 9, 9);
        House h = house(p, Flavor.PINK).wing(-8, -6, 4, 1, 1).wing(-2, 0, 3, 5, 1, false, false).shed(5, -6, 8, 1).raise();
        h.door(1, 5).door(-6, 1).hearth(-8, -2, true).windows(1.0);
        for (int u = -5; u <= -1; u++) {                                         // the long table, with sheets on it and one cone that is nearly done
            h.keep(u, -3, 1, u == -5 ? Plan.table(SEAT, p.right) : u == -1 ? Plan.table(SEAT, p.right.getOpposite()) : Plan.counter(SLAB));
            if (u != -3) p.open(u, -3, 2, cloth(DyeColor.WHITE));
        }
        p.put(-3, -3, 2, Brush.pillar(PAPER, Direction.Axis.Y));
        p.put(-3, -3, 3, candy(Flavor.PINK));
        for (int u = -5; u <= -1; u += 2) h.keep(u, -2, 1, Brush.stairs(SEAT, p.ahead, false));
        h.keep(-7, -5, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        Clutter.plaque(b, p.at(-7, -5, 3), p.ahead, "hollow.glue");
        h.furnish(House.Room.WORKSHOP, 0, -7, -5, 3, 0, "hollow_workshop").furnish(House.Room.PARLOUR, 0, -1, 1, 2, 4, null).weather();
        // rolls under the lean-to, stacked like logs, which they are
        for (int row = 0; row < 3; row++) for (int k = 0; k < 3 - row; k++) for (int v = -5; v <= -2; v++) p.open(6 + k + row / 2, v, 1 + row, Brush.pillar(PAPER, p.ahead.getAxis()));
        p.open(6, 0, 1, Blocks.LOOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        // the sign of the house is a cone for a giant, lying on its side
        for (int k = 0; k <= 6; k++) {
            double r = 0.4 + k * 0.32;
            for (int v = -2; v <= 2; v++) for (int y = 0; y <= 5; y++) if (Math.hypot(v, y - 2.1) <= r + 0.1 && Math.hypot(v, y - 2.1) > r - 1.05) p.open(-8 + k, 6 + v, y + 1, Brush.pillar(PAPER, p.right.getAxis()));
        }
        plaque(p, 0, 6, 2, "rollers");
        plaque(p, 2, 6, 2, "rollers_sizes");
        for (int k = 0; k < 3; k++) {
            p.put(5 + k, 4, 0, SweetBlocks.MINT_SUGAR_GRASS);
            p.open(5 + k, 4, 1, Cotton.CONES.get(Flavor.values()[k]).get().defaultBlockState());
        }
        Clutter.goods(b, p.at(7, 7, 1), 3);
    }

    /** The Loose Thread: soup, beds, and a machine on the bar that anybody may turn on. */
    private static void lodge(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -10, -10, 10, 10);
        House h = house(p, Flavor.LEMON).wing(-8, -6, 8, 2, 2).wing(-7, 1, -1, 7, 1, false, false).shed(0, 3, 7, 6).raise();
        h.door(3, 2).door(-4, 7).hearth(8, -2, true).ladder(-8, -4, 0).windows(1.0);
        for (int u = -1; u <= 3; u++) h.keep(u, -4, 1, Plan.counter(SLAB));
        h.keep(0, -4, 2, spinner(Flavor.PINK, SugarSpinnerBlock.DONE)).keep(2, -4, 2, spinner(Flavor.LEMON, 1));
        p.open(-1, -4, 2, Blocks.CAKE);
        p.open(3, -4, 2, CocoaValley.mugs(b, true));
        for (int u = -1; u <= 3; u += 2) h.keep(u, -3, 1, Brush.stairs(SEAT, p.ahead, false));
        h.furnish(House.Room.TAVERN, 0, -1, -5, 7, 1, "hollow_lodge").furnish(House.Room.KITCHEN, 0, -7, -5, -2, 1, null).furnish(House.Room.PARLOUR, 0, -6, 2, -2, 6, null);
        h.furnish(House.Room.BUNKS, 1, -7, -5, 0, 1, null).furnish(House.Room.BUNKS, 1, 1, -5, 7, 1, "hollow_lodge").weather();
        for (int u = 2; u <= 6; u += 4) {                                        // tables under the roof outside
            p.open(u, 5, 1, FENCE);
            p.open(u, 5, 2, Blocks.PALE_OAK_PRESSURE_PLATE);
            p.open(u - 1, 5, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
            p.open(u + 1, 5, 1, Brush.stairs(SEAT, p.right, false));
        }
        plaque(p, 2, 3, 2, "lodge");
        plaque(p, 4, 3, 2, "lodge_rules");
        Clutter.woodpile(p, 7, 8, 1, LOG);
        for (int k = 0; k < 3; k++) p.open(-10 + k, 8, 1, Clutter.barrel(Direction.UP));
        // a line of washing, and all of it has a little color in it by now
        for (int y = 1; y <= 3; y++) for (int u = 0; u <= 6; u += 6) p.open(u, 9, y, FENCE);
        for (int u = 1; u <= 5; u++) {
            p.open(u, 9, 3, FENCE);
            if (u != 3) p.open(u, 9, 2, Blocks.WOOL.pick(b.any(DyeColor.PINK, DyeColor.YELLOW, DyeColor.WHITE, DyeColor.MAGENTA)).defaultBlockState());
        }
    }

    /** Forty bales went in, each with a number. The raccoons cannot read, but they can count to one. */
    private static void barn(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -10, -9, 10, 9);
        House h = house(p, Flavor.PINK).wing(-8, -7, 8, 3, 1).wing(-2, 2, 2, 5, 1, false, false).raise();
        for (int u = -1; u <= 1; u++) for (int y = 1; y <= 3; y++) p.put(u, 5, y, Brush.AIR);
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 3; y++) p.open(side * 2, 6, y, Blocks.CHERRY_TRAPDOOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        h.windows(0.6);
        Flavor[] all = Flavor.values();
        int n = 0;
        for (int u = -7; u <= 6; u += 3) for (int row = 0; row < 2; row++) {
            int v = row == 0 ? -6 : -3;
            if (row == 1 && Math.abs(u) < 3) continue;
            if (row == 1 && u == 5) continue;                                    // this one has been eaten from the inside
            bale(p, u, v, 1, all[(n + row) % 3]);
            if (b.chance(row == 0 ? 0.75 : 0.35)) bale(p, u, v, 3, all[(n + row + 1) % 3]);
            n++;
        }
        for (int[] q : new int[][] {{4, -3, 1}, {7, -3, 1}, {4, -2, 1}, {7, -1, 1}, {4, -1, 2}, {7, -3, 2}, {5, -4, 1}}) p.open(q[0], q[1], q[2], candy(Flavor.PINK));
        for (int u = 4; u <= 7; u++) for (int v = -3; v <= 1; v++) p.open(u, v, 1, Cotton.FLOSS.get(Flavor.PINK).get().defaultBlockState());
        h.keep(6, -2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(6, -2, 1), "raccoon_den");
        Town.animal(b, p.at(5, 0, 1), Cotton.RACCOON.get());
        Clutter.plaque(b, p.at(7, 2, 2), p.ahead.getOpposite(), "hollow.barn_count");
        for (int u = -7; u <= 7; u++) for (int v = -5; v <= 4; v++) if (b.chance(0.10)) p.open(u, v, 1, Cotton.FLOSS.get(b.any(all)).get().defaultBlockState());
        for (int u = -4; u <= 4; u += 4) {
            int y = 4;
            while (y < 12 && b.get(p.at(u, -1, y)).isAir()) y++;
            b.hang(p.at(u, -1, y - 1), Math.max(0, y - 5), LANTERN);
        }
        h.weather();
        plaque(p, -4, 4, 2, "barn");
        Clutter.cart(p, 5, 8, 1, false);
        bale(p, 5, 6, 3, Flavor.LEMON);
        Clutter.crane(p, -6, 5, 1, 7, 3);
        p.open(-8, 6, 1, Clutter.crate());
        p.open(-8, 5, 1, Clutter.crate());
        p.open(-8, 6, 2, Clutter.crate());
    }

    /** Where the pickers sleep, twelve to a room, with their ladders outside. */
    private static void bunkhouse(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -8, -8, 8, 8);
        House h = house(p, Flavor.LILAC).wing(-7, -5, 7, 2, 1).wing(3, -2, 7, 5, 1, false, false).raise();
        h.door(-2, 2).door(5, 5).hearth(-7, -2, true).windows(1.0);
        h.furnish(House.Room.BUNKS, 0, -6, -4, 2, 1, "hollow_bunks").furnish(House.Room.BUNKS, 0, 3, -4, 6, 0, null).furnish(House.Room.PARLOUR, 0, 4, 1, 6, 4, null).weather();
        plaque(p, -3, 3, 2, "bunks");
        plaque(p, 0, 3, 2, "bunks_ladder");
        for (int k = 0; k < 3; k++) for (int y = 1; y <= 4 - k; y++) p.open(-7 + k, 3, y, Plan.ladder(p.ahead));
        for (int u = -6; u <= -4; u++) p.open(u, 5, 1, u == -5 ? Blocks.COMPOSTER.defaultBlockState() : Clutter.barrel(Direction.UP));
        p.open(-6, 5, 2, candy(Flavor.LILAC));
        Clutter.fire(p, -1, 6, 1, true);
        for (int k = 0; k < 6; k++) p.open(b.in(-7, 2), b.in(3, 8), 1, Cotton.FLOSS.get(b.any(Flavor.values())).get().defaultBlockState());
    }

    // ------------------------------------------------------------------------- outdoors
    /** Somebody once stuck a paper cone into the snow here to mark his field. */
    private static void motherTree(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -7, -7, 7, 7);
        CottonTree.grow(b, Flavor.PINK, CottonTree.Size.GREAT);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            if (Math.max(Math.abs(u), Math.abs(v)) != 2) continue;
            boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2;
            Direction back = Math.abs(u) == 2 ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
            p.put(u, v, 1, corner ? Plan.slab(SLAB, false) : Brush.stairs(SEAT, back, false));
            p.put(u, v, 0, PLANKS);
        }
        int under = 1;
        while (under < 18 && b.get(p.at(4, 0, under)).isAir()) under++;
        if (under > 5 && under < 18) {                                           // a swing for two
            for (int v = -1; v <= 1; v += 2) for (int y = under - 1; y >= 3; y--) p.open(4, v, y, Brush.CHAIN);
            for (int v = -1; v <= 1; v++) p.put(4, v, 2, Plan.slab(SLAB, false));
        }
        for (int[] q : new int[][] {{-4, 1}, {-1, 4}, {1, -4}, {-3, -3}, {3, 3}}) {
            int y = 1;
            while (y < 18 && b.get(p.at(q[0], q[1], y)).isAir()) y++;
            if (y > 6 && y < 18) b.hang(p.at(q[0], q[1], y - 1), Math.min(3, y - 5), LANTERN);
        }
        sign(p, 0, 4, p.ahead, "mother");
        sign(p, 5, 3, p.ahead, "swing");
    }

    /** A counter under an awning, with a small machine on it that still has sugar in it. */
    private static void stall(Plan at, Brush b, Settlement.Site s, Flavor f) {
        Plan p = inward(at, s);
        Town.terrace(p, -3, -3, 3, 3);
        for (int u = -2; u <= 2; u += 4) for (int v = -1; v <= 1; v += 2) for (int y = 1; y <= 3; y++) p.put(u, v, y, FENCE);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 2; v++) p.put(u, v, v == 2 ? 3 : 4, Blocks.WOOL.pick(u % 2 == 0 ? dye(f) : DyeColor.WHITE).defaultBlockState());
        for (int u = -1; u <= 1; u++) p.put(u, 1, 1, u == 0 ? Clutter.barrel(p.ahead) : Plan.counter(SLAB));
        b.stock(p.at(0, 1, 1), "hollow_stall");
        p.open(-1, 1, 2, spinner(f, b.any(2, SugarSpinnerBlock.DONE)));
        p.open(1, 1, 2, Blocks.LANTERN);
        p.open(1, -1, 1, Clutter.crate());
        p.open(-1, -1, 1, Clutter.crate());
        if (b.chance(0.5)) p.open(1, -1, 2, candy(f));
        Clutter.sign(b, p.at(3, 2, 1), p.ahead, "hollow.stall_" + f.getSerializedName());
    }

    /** Young ones in rows, each tied to a stick, and a reminder of what happened to the first lot. */
    private static void nursery(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -6, -6, 6, 6);
        for (int u = -5; u <= 5; u++) for (int v = -5; v <= 5; v++) {
            boolean rim = Math.abs(u) == 5 || Math.abs(v) == 5;
            if (rim) {
                if (v != 5 || u != 0) p.open(u, v, 1, FENCE);
                if (Math.abs(u) == 5 && Math.abs(v) == 5) p.open(u, v, 2, LANTERN);
                continue;
            }
            boolean bed = v % 2 != 0 && u != 0;
            p.put(u, v, 0, bed ? SweetBlocks.MINT_SUGAR_GRASS.get() : Blocks.DIRT_PATH);
            if (!bed || Math.floorMod(u, 2) != 0) continue;
            if (b.chance(0.86)) p.open(u, v, 1, Cotton.CONES.get(Flavor.values()[Math.floorMod(v, 3)]).get().defaultBlockState());
            if (!b.chance(0.4)) continue;
            p.put(u, v - 1, 0, Blocks.COARSE_DIRT);
            p.open(u, v - 1, 1, Cotton.FLOSS.get(b.any(Flavor.values())).get().defaultBlockState());
        }
        Clutter.sign(b, p.at(1, 6, 1), p.ahead, "hollow.nursery");
        p.open(-2, 6, 1, Blocks.CAULDRON);
        p.open(-3, 6, 1, Clutter.barrel(Direction.UP));
    }

    /** Down at the brook, behind a line that no candy may cross. It is where the raccoons live. */
    private static void washHouse(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 1);
        House h = house(p, Flavor.LEMON).shed(-5, -3, 1, 1).raise();
        for (int u = -4; u <= 0; u += 2) p.put(u, -2, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, b.in(1, 3)));
        for (int u = -3; u <= -1; u += 2) p.put(u, -2, 1, PLANKS);
        for (int u = -3; u <= -1; u += 2) p.open(u, -2, 2, cloth(b.any(DyeColor.WHITE, DyeColor.PINK, DyeColor.YELLOW)));
        b.hang(p.at(-2, -1, 3), 0, LANTERN);
        h.weather();
        // the line, and a gate in it
        for (int u = -6; u <= 6; u++) if (Math.abs(u - 3) > 1) p.open(u, -5, 1, FENCE);
        for (int u = 2; u <= 4; u++) p.put(u, -5, 0, Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE));
        for (int u = 1; u <= 5; u += 4) {
            for (int y = 1; y <= 2; y++) p.open(u, -5, y, FENCE);
            p.open(u, -5, u == 1 ? 3 : 2, LANTERN);
        }
        Clutter.sign(b, p.at(1, -6, 1), p.ahead.getOpposite(), "hollow.wash_line");
        Clutter.sign(b, p.at(5, -6, 1), p.ahead.getOpposite(), "hollow.wash_supper");
        p.open(-6, -4, 1, Clutter.barrel(Direction.UP));                          // whatever people had to leave behind here
        b.stock(p.at(-6, -4, 1), "hollow_stall");
        // boards out over the brook, so low that one can kneel on them and wash something
        int shore = 0;
        while (shore < 9 && !CocoaValley.wet(b, p.at(3, shore, 0))) shore++;
        int deck = CocoaValley.LEVEL - p.o.getY();
        for (int v = 2; v <= Math.min(13, shore + 5); v++) for (int u = 2; u <= 4; u++) {
            BlockPos q = p.at(u, v, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE) - p.o.getY();
            int y = v >= shore - 1 ? deck : Math.max(deck, Math.min(0, g));
            if (g > y) continue;
            if (v >= shore - 1) {
                p.put(u, v, y, Plan.slab(SLAB, true));
                if (u != 3 && (v - shore) % 3 == 1) {
                    b.footing(p.at(u, v, y - 1), 7, () -> log(Direction.Axis.Y));
                    for (int k = y - 1; k > y - 7 && !b.level().getFluidState(p.at(u, v, k)).isEmpty(); k--) p.put(u, v, k, log(Direction.Axis.Y));
                }
            }
        }
        int end = Math.min(13, shore + 5);
        for (int u = 2; u <= 4; u += 2) p.open(u, end, deck + 1, FENCE);
        p.open(2, end, deck + 2, LANTERN);
        Clutter.sign(b, p.at(4, Math.min(12, shore), deck + 1), p.right.getOpposite(), "hollow.wash_brook");
        for (int k = 0; k < 3; k++) {
            BlockPos q = p.at(b.in(-5, 5), 2 + k, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g != Settlement.NONE) Town.animal(b, q.atY(g + 1), Cotton.RACCOON.get());
        }
    }

    /** Lost property. The raccoons keep it in better order than anybody else would. */
    private static void den(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -5, -4, 5, 5);
        raccoonHome(p);
        Clutter.sign(b, p.at(3, 3, 1), p.ahead, "hollow.den");
        Town.animal(b, p.at(0, 3, 1), Cotton.RACCOON.get());
    }

    /** A hollow trunk that lies on its side, with a door that is too small, and everything that shines. */
    static void raccoonHome(Plan p) {
        Brush b = p.b;
        for (int v = -3; v <= 1; v++) for (int u = -2; u <= 2; u++) for (int y = 1; y <= 4; y++) {
            double d = Math.hypot(u, y - 2);
            if (d > 2.3) continue;
            boolean shell = d > 1.45 || v == -3;
            p.put(u, v, y, shell ? Brush.pillar(() -> Blocks.PALE_OAK_LOG, p.ahead.getAxis()) : Brush.AIR);
        }
        for (int u = -2; u <= 2; u++) for (int v = -3; v <= 1; v++) if (b.chance(0.5)) p.snow(u, v, 5, 3);
        p.put(-1, -2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-1, -2, 1), "raccoon_den");
        p.open(1, -2, 1, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE);
        p.open(0, -2, 1, Blocks.HAY_BLOCK);
        p.open(1, -1, 1, Blocks.AMETHYST_CLUSTER);
        p.open(-1, 0, 1, Plan.candles(1));
        p.open(-3, 0, 1, Blocks.LANTERN);
        for (int k = 0; k < 5; k++) p.open(b.in(-3, 3), b.in(2, 4), 1, b.any(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState(), Cotton.FLOSS.get(Flavor.PINK).get().defaultBlockState(), Cotton.FLOSS.get(Flavor.LEMON).get().defaultBlockState()));
    }

    /** The children have built him out of snow, larger than he is. Somebody has given him a cone, and it has not been washed yet. */
    private static void green(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -3, -3, 3, 3);
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState(), dark = Blocks.WOOL.pick(DyeColor.GRAY).defaultBlockState(), coat = Blocks.WOOL.pick(DyeColor.LIGHT_GRAY).defaultBlockState();
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 0; v++) for (int y = 1; y <= 2; y++) p.put(u, v, y, u == 0 && v == 0 ? snow : coat);
        // the face from the top: a gray crown, a white brow over either eye, the mask with a gray stripe down to the nose, and white only round the mouth
        String[] face = {"GGGGG", "GWGWG", "DDGDD", "GWWWG"};
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) for (int y = 3; y <= 6; y++) {
            char c = v < 1 ? 'G' : face[6 - y].charAt(u + 2);
            p.put(u, v, y, c == 'W' ? snow : c == 'D' ? dark : coat);
        }
        p.put(0, 2, 3, snow);
        BlockState coal = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, p.ahead);
        p.put(0, 3, 3, coal);
        for (int side = -1; side <= 1; side += 2) {
            p.put(side, 2, 4, coal);
            p.put(side * 2, 0, 7, dark);
            p.put(side, 1, 1, dark);
        }
        p.put(2, -1, 1, coat);
        for (int y = 1; y <= 5; y++) p.put(3, -1, y, y % 2 == 0 ? dark : coat);  // a tail with rings
        p.put(-2, 0, 2, coat);                                                    // one arm, and at the end of it supper
        p.put(-3, 0, 2, dark);
        p.put(-4, 0, 1, FENCE);
        p.put(-4, 0, 2, Brush.pillar(PAPER, Direction.Axis.Y));
        p.put(-4, 0, 3, Brush.pillar(PAPER, Direction.Axis.Y));
        for (int y = 4; y <= 6; y++) p.put(-4, 0, y, candy(Flavor.LEMON));
        p.put(-4, 1, 5, candy(Flavor.LEMON));
        p.put(-4, -1, 5, candy(Flavor.LEMON));
        p.open(-3, 3, 1, FENCE);
        p.open(-3, 3, 2, LANTERN);
        for (int v = 2; v <= 3; v++) p.open(4, v, 1, Brush.stairs(SEAT, p.right, false));
        Clutter.sign(b, p.at(1, 3, 1), p.ahead, "hollow.green");
    }

    /** Three carts that should have left on the morning of the twenty-fifth. */
    private static void parkedCarts(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -5, -4, 5, 4);
        for (int k = 0; k < 2; k++) {
            Clutter.cart(p, -4 + k * 5, 1, 1, false);
            bale(p, -4 + k * 5, -1, 3, Flavor.values()[k * 2]);
        }
        p.open(4, -3, 1, Blocks.HAY_BLOCK);
        p.open(3, -3, 1, Blocks.HAY_BLOCK);
        p.open(4, -3, 2, Blocks.HAY_BLOCK);
        Clutter.sign(b, p.at(0, 3, 1), p.ahead, "hollow.carts");
    }

    /** From up here the pickers were called in when it looked like rain. */
    private static void lookout(Plan at, Brush b, Settlement.Site s) {
        Plan p = inward(at, s);
        Town.terrace(p, -3, -3, 3, 3);
        for (int u = -2; u <= 2; u += 4) for (int v = -2; v <= 2; v += 4) {
            b.footing(p.at(u, v, 0), 5, () -> log(Direction.Axis.Y));
            for (int y = 1; y <= 11; y++) p.put(u, v, y, y == 9 || y == 10 ? FENCE.get().defaultBlockState() : log(Direction.Axis.Y));
        }
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            p.put(u, v, 8, PLANKS);
            if (Math.max(Math.abs(u), Math.abs(v)) == 2 && Math.abs(u) != Math.abs(v) && !(v == 2 && u == 0)) p.put(u, v, 9, FENCE);
        }
        for (int layer = 0; layer <= 2; layer++) for (int u = -3 + layer; u <= 3 - layer; u++) for (int v = -3 + layer; v <= 3 - layer; v++) {
            int rim = 3 - layer;
            if (Math.max(Math.abs(u), Math.abs(v)) != rim) continue;
            Direction rise = Math.abs(u) == rim ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
            p.put(u, v, 11 + layer, Brush.stairs(() -> Blocks.CHERRY_STAIRS, rise, false));
        }
        p.put(0, 0, 13, Blocks.CHERRY_PLANKS);
        p.put(0, 0, 14, Plan.slab(() -> Blocks.SMOOTH_QUARTZ_SLAB, false));
        p.put(0, 0, 12, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
        for (int y = 1; y <= 8; y++) {
            p.put(0, 2, y, log(Direction.Axis.Y));
            p.put(0, 3, y, Plan.ladder(p.ahead));
        }
        p.put(0, 2, 9, Brush.AIR);
        p.open(-1, -1, 9, Clutter.barrel(Direction.UP));
        b.stock(p.at(-1, -1, 9), "hollow_bunks");
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "hollow.lookout");
    }

    // ------------------------------------------------------------------------- on the way there
    static boolean signpost(Brush b) {
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), 220);
        if (s == null || b.at().getY() < CocoaValley.LEVEL + 2 || b.unevenness(1) > 1 || !Orchard.open(b, 1)) return false;
        int u = s.u(b.at().getX(), b.at().getZ()), v = s.v(b.at().getX(), b.at().getZ());
        if (Math.abs(u) < 44 && Math.abs(v) < 44) return false;
        int dx = s.heart().getX() - b.at().getX(), dz = s.heart().getZ() - b.at().getZ();
        Direction to = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Plan p = new Plan(b, b.at(), to.getOpposite());
        for (int y = 1; y <= 3; y++) p.open(0, 0, y, FENCE);
        p.open(0, 0, 4, LANTERN);
        Clutter.sign(b, p.at(0, 1, 1), p.ahead, "hollow.way_" + to.getName());
        p.open(1, 0, 1, b.any(Clutter.crate(), candy(b.any(Flavor.values()))));
        p.open(-1, 0, 1, Cotton.FLOSS.get(b.any(Flavor.values())).get().defaultBlockState());
        p.finish();
        return true;
    }
}

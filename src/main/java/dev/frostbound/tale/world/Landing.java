package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.LollipopDiscBlock;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;

/** Sweetwater Landing, on both banks of the chocolate river: the tasting house, the ferry that stopped half way over, the mill nobody turned off, and the Great Mug. docs/spec/AM10_stories.md has the story. */
final class Landing {
    private static final int LEVEL = CocoaValley.LEVEL, REACH = 28, CELL = 384, NONE = 99, WET = -99;
    /** What {@link Settlement.Site#lie} holds: the width of the river, and after it how far off the near bank is, for every eighth block along it. */
    private static final int WIDTH = 0, BANK = 1, BANKS = 13, MIDDLE = BANK + BANKS / 2;

    private Landing() {}

    // ------------------------------------------------------------------------- where it stands
    /** On dry land with the river right before it, narrow enough for a rope, and low ground behind. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        // not near the edge of a cell, or two of them could end up as neighbours
        if (Math.abs(Math.floorMod(x, CELL) - CELL / 2) > 110 || Math.abs(Math.floorMod(z, CELL) - CELL / 2) > 110) return null;
        Direction front = null;
        int far = 0;
        for (int step = 4; step <= 120 && front == null; step += 4) for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!land.roughly(x, LEVEL, z)) return null;
            if (!land.roughly(x + d.getStepX() * step, LEVEL, z + d.getStepZ() * step)) {
                front = d;
                far = step;
                break;
            }
        }
        if (front == null) return null;
        Settlement.Site s = new Settlement.Site(new BlockPos(x, 0, z), front, new int[BANK + BANKS], seed);
        int near = bank(land, s, 0, far - 7, far + 9), over = near;
        if (near == NONE || near == WET) return null;
        while (over < near + 24 && land.height(at(s, 0, over).getX(), at(s, 0, over).getZ()) < LEVEL) over++;
        int width = over - near;
        if (width < 9 || width > 22) return null;
        BlockPos heart = s.at(0, near - 16, 0);
        int y = land.height(heart.getX(), heart.getZ());
        if (y < LEVEL || y > LEVEL + (land.last() ? 10 : 7) || !land.is(heart.getX(), heart.getZ(), FrostboundBiomes.CHOCOLATE_RIVER_VALLEY)) return null;
        s = new Settlement.Site(heart.atY(y), front, s.lie(), seed);
        s.lie()[WIDTH] = width;
        int good = 0;
        for (int k = 0; k < BANKS; k++) {
            int v = bank(land, s, (k - BANKS / 2) * 8, 0, 34);
            s.lie()[BANK + k] = v;
            if (v >= 6 && v <= 28) good++;
        }
        for (int v = -12; v >= -28; v -= 8) for (int u = -16; u <= 16; u += 16) {
            BlockPos q = s.at(u, v, 0);
            int g = land.height(q.getX(), q.getZ());
            if (g < LEVEL || g > y + (land.last() ? 14 : 10)) return null;
        }
        return good >= (land.last() ? 6 : 8) ? s : null;
    }

    private static BlockPos at(Settlement.Site s, int u, int v) {
        return s.at(u, v, 0);
    }

    /** The first v between the two at which the ground lies under the river; {@link #NONE} if there is no river, {@link #WET} if it is there already at the first. */
    private static int bank(Settlement.Land land, Settlement.Site s, int u, int from, int to) {
        BlockPos q = s.at(u, from, 0);
        if (land.height(q.getX(), q.getZ()) < LEVEL) return WET;
        for (int v = from + 1; v <= to; v++) {
            q = s.at(u, v, 0);
            if (v < to && (v - from) % 2 == 1 && land.roughly(q.getX(), LEVEL - 3, q.getZ()) && land.roughly(q.getX(), LEVEL + 3, q.getZ())) continue;
            if (land.height(q.getX(), q.getZ()) < LEVEL) return v;
        }
        return NONE;
    }

    private static int bank(Settlement.Site s, int u) {
        return s.lie()[Math.clamp(MIDDLE + Math.round(u / 8F), BANK, BANK + BANKS - 1)];
    }

    // ------------------------------------------------------------------------- what stands where
    private static Town.Lot[] plan(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        int river = s.lie()[MIDDLE], width = s.lie()[WIDTH];
        lots.add(new Town.Lot(0, -3, 11, Landing::tastingHouse));
        lots.add(new Town.Lot(0, river - 2, 6, Landing::wharf));
        lots.add(new Town.Lot(0, river + width + 3, 7, Landing::farBank));
        shore(lots, s, 8, 8, Landing::mill, 24, -24, 32, -32, 40, -40);
        shore(lots, s, 8, 8, Landing::store, -24, 24, -32, 32, -40, 40);
        shore(lots, s, 3, 2, Landing::gauge, 9, -9);
        shore(lots, s, 6, 7, Landing::boatyard, 43, -43, 34, -34);
        land(lots, s, 5, Landing::greatMug, -18, -8, 18, -8, -18, -16, 18, -16, -10, -22, 10, -22);
        land(lots, s, 5, Landing::gate, 3, -30, -3, -34);
        land(lots, s, 9, Landing::cooper, -28, -13, 28, -13, -28, -24, 28, -26);
        land(lots, s, 9, Landing::nursery, 23, -18, -23, -20, 24, -30, -24, -34, 42, -16, 6, -48, -16, -48);
        land(lots, s, 6, Landing::drying, -40, 2, 40, 2, 40, -8, -40, -8, 22, -34, -22, -36);
        for (int k = 0; k < 3; k++) land(lots, s, 6, Landing::cottage, 43, -10, -46, -14, -13, -30, 14, -38, 44, -26, -42, -30, 32, -42, -30, -44);
        return lots.toArray(Town.Lot[]::new);
    }

    private static boolean free(List<Town.Lot> lots, int u, int v, int half) {
        for (Town.Lot l : lots) if (Math.abs(l.u() - u) <= l.half() + half && Math.abs(l.v() - v) <= l.half() + half) return false;
        return true;
    }

    /** A lot that keeps to the bank, wherever the river runs there: at the first of these places along it that has room. */
    private static void shore(List<Town.Lot> lots, Settlement.Site s, int back, int half, Town.Part part, int... places) {
        for (int u : places) {
            int v = bank(s, u);
            if (v < 4 || v > REACH || !free(lots, u, v - back, half)) continue;
            lots.add(new Town.Lot(u, v - back, half, part));
            return;
        }
    }

    /** A lot on dry land: at the first of these places, given in pairs, that has room and does not lie in the river. */
    private static void land(List<Town.Lot> lots, Settlement.Site s, int half, Town.Part part, int... places) {
        for (int k = 0; k < places.length; k += 2) {
            int u = places[k], v = places[k + 1], end = Math.min(bank(s, u - half), bank(s, u + half));
            if (v + half + 2 > Math.min(end, bank(s, u)) || !free(lots, u, v, half)) continue;
            lots.add(new Town.Lot(u, v, half, part));
            return;
        }
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY, CELL, 62, 130, 1.0, 9101, Landing::fit), 9,
        b -> (b.chance(0.55) ? Blocks.GRAVEL : b.chance(0.55) ? Blocks.COARSE_DIRT : b.chance(0.6) ? ModBlocks.CHOCOLATE_BRICKS.get() : ModBlocks.CRACKED_CHOCOLATE_BRICKS.get()).defaultBlockState(),
        SweetBlocks.CANDY_CANE_FENCE, () -> Blocks.LANTERN, Landing::plan);

    private static final House.Style STYLE = new House.Style(b -> (b.chance(0.8) ? ModBlocks.CHOCOLATE_BRICKS : ModBlocks.CRACKED_CHOCOLATE_BRICKS).get().defaultBlockState(), b -> Blocks.CALCITE.defaultBlockState(),
        SweetBlocks.DARK_CHOCOLATE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, SweetBlocks.DARK_CHOCOLATE_FENCE,
        SweetBlocks.DARK_CHOCOLATE_STAIRS, SweetBlocks.DARK_CHOCOLATE_SLAB, SweetBlocks.DARK_CHOCOLATE_PLANKS, () -> Blocks.DARK_OAK_DOOR, () -> Blocks.MANGROVE_TRAPDOOR, () -> Blocks.LANTERN, 0.05);

    private static final Supplier<Block> LOG = () -> Blocks.DARK_OAK_LOG, PLANKS = () -> Blocks.DARK_OAK_PLANKS, SLAB = () -> Blocks.DARK_OAK_SLAB, SEAT = () -> Blocks.DARK_OAK_STAIRS;

    private static BlockState chocolate() {
        return SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState();
    }

    private static Block named(String name) {
        return BuiltInRegistries.BLOCK.getValue(Frostbound.id(name));
    }

    /** The first column ahead of the lot in which the river stands, or -1. */
    private static int water(Plan p, int u, int from, int to) {
        for (int v = from; v <= to; v++) if (CocoaValley.wet(p.b, p.at(u, v, 0))) return v;
        return -1;
    }

    // ------------------------------------------------------------------------- the tasting house
    private static void tastingHouse(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -11, -9, 11, 9);
        House h = new House(p, STYLE).iced().wing(-8, -7, 6, 1, 2).wing(2, -5, 9, 4, 1).shed(-8, 1, 2, 5).raise();
        for (int u = -8; u <= 0; u += 4) for (int y = 1; y <= 3; y++) p.put(u, 5, y, ModBlocks.CANDY_CANE_BLOCK);          // the veranda stands on canes
        h.door(-2, 1).door(6, 4).hearth(-8, -3, true).ladder(4, -7, 0).windows(1.0);
        // samples of every day since the house was built, casks in the wall with a date on each
        for (int u = -6; u <= 1; u++) {
            for (int y = 1; y <= 3; y++) {
                p.put(u, -6, y, u == -6 || u == 1 ? Brush.pillar(SweetBlocks.DARK_CHOCOLATE_LOG, Direction.Axis.Y) : Clutter.barrel(p.ahead));
                h.keep(u, -5, 1, Brush.AIR);
            }
        }
        b.stock(p.at(-3, -6, 2), "tasting_dock");
        b.stock(p.at(0, -6, 1), "sweetwater_store");
        Clutter.plaque(b, p.at(-4, -5, 2), p.ahead, "landing.sample_1");
        Clutter.plaque(b, p.at(-1, -5, 2), p.ahead, "landing.sample_2");
        // the counter with today's mugs, and at its end the notebook
        for (int u = -5; u <= -1; u++) {
            h.keep(u, -3, 1, u == -3 ? named("chocolate_cauldron").defaultBlockState() : Plan.slab(SLAB, true));
            if (u != -3 && b.chance(0.75)) p.open(u, -3, 2, CocoaValley.mugs(b, b.chance(0.5)));
        }
        h.keep(1, -2, 1, Brush.AIR);
        Clutter.lectern(b, p.at(1, -3, 1), p.ahead, "taster");
        h.furnish(House.Room.TAVERN, 0, -7, -2, 1, 0, null).furnish(House.Room.KITCHEN, 0, 3, -4, 8, 3, "tasting_dock").furnish(House.Room.STUDY, 1, -7, -6, -2, 0, null).furnish(House.Room.BUNKS, 1, -1, -6, 5, 0, "sweetwater_store").weather();
        for (int u = -7; u <= 1; u++) if (u % 4 != 0) b.open(p.at(u, 6, 3), CocoaValley.garland(p.ahead));
        for (int u = -7; u <= 1; u += 2) b.hang(p.at(u, 4, 3), 0, () -> Blocks.LANTERN);
        for (int u = -7; u <= 1; u += 4) {                                                                               // tables to sit at and look at the river
            p.open(u, 3, 1, SweetBlocks.DARK_CHOCOLATE_FENCE);
            p.open(u, 3, 2, Blocks.DARK_OAK_PRESSURE_PLATE);
            p.open(u - 1, 3, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
            p.open(u + 1, 3, 1, Brush.stairs(SEAT, p.right, false));
        }
        Clutter.plaque(b, p.at(-1, 2, 2), p.ahead, "landing.house");
        b.open(p.at(-8, 7, 1), CocoaValley.mugs(b, true));
        Clutter.goods(b, p.at(9, 6, 1), 5);
        Clutter.snowman(p, 5, 8, 1, p.ahead);
        p.open(5, 9, 1, CocoaValley.mugs(b, true));
        lolly(b, p, -10, 7);
        lolly(b, p, 10, 8);
    }

    private static void lolly(Brush b, Plan p, int u, int v) {
        BlockPos q = p.at(u, v, 0);
        int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
        if (g != Settlement.NONE && Math.abs(g - p.o.getY()) < 5 && !CocoaValley.wet(b, q)) CocoaValley.lolly(b, q.atY(g), p.right.getAxis(), b.any(LollipopDiscBlock.Size.SMALL, LollipopDiscBlock.Size.LARGE, LollipopDiscBlock.Size.LARGE));
    }

    // ------------------------------------------------------------------------- the ferry
    /** A quay on piles, steps down to it, and the rope over to the other side with the ferry on it, half way. */
    private static void wharf(Plan at, Brush b, Settlement.Site s) {
        int edge = water(at, 0, -8, 10);
        if (edge < 0) return;
        Plan p = new Plan(b, at.at(0, edge, 0).atY(LEVEL + 1), at.ahead);
        steps(p, 2);
        for (int u = -5; u <= 5; u++) for (int v = -1; v <= 4; v++) {
            if (v > 2 && Math.abs(u) > 2) continue;
            for (int y = 1; y <= 4; y++) p.clear(u, v, y);
            boolean rim = Math.abs(u) == 5 || v == 4 || v == 2 && Math.abs(u) > 2;
            p.put(u, v, 0, rim ? Brush.pillar(LOG, v >= 2 && Math.abs(u) < 5 ? p.right.getAxis() : p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
        }
        for (int u : new int[] {-5, 0, 5}) for (int v : new int[] {0, u == 0 ? 4 : 2}) for (int y = -1; y > -10 && soft(b, p.at(u, v, y)); y--) p.put(u, v, y, LOG.get());
        // posts with lamps at the corners, a railing between them
        for (int u = -5; u <= 5; u += 10) {
            p.put(u, 2, 1, SweetBlocks.CANDY_CANE_FENCE);
            p.put(u, 2, 2, Blocks.LANTERN);
            p.put(u, 1, 1, SweetBlocks.CANDY_CANE_FENCE);
            p.put(u, 0, 1, SweetBlocks.CANDY_CANE_FENCE);
        }
        Clutter.goods(b, p.at(-3, 0, 1), 6);
        Clutter.goods(b, p.at(4, 0, 1), 4);
        p.put(-2, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-2, 2, 1), "sweetwater_store");
        p.open(-2, 2, 2, CocoaValley.mugs(b, false));
        Clutter.sign(b, p.at(3, 2, 1), p.ahead.getOpposite(), "landing.wharf");
        Clutter.rowboat(p, -8, 2, -1, false);
        // the rope
        int width = 1;
        while (width < 26 && CocoaValley.wet(b, p.at(0, width, 0))) width++;
        for (int y = 1; y <= 3; y++) p.put(2, 3, y, Brush.pillar(LOG, Direction.Axis.Y));
        int mid = Math.max(9, width / 2 + 1);
        for (int v = 4; v <= mid + 1; v++) p.put(2, v, 3, Brush.pillar(() -> Blocks.IRON_CHAIN, p.ahead.getAxis()));
        ferry(p, mid);
    }

    private static boolean soft(Brush b, BlockPos p) {
        BlockState s = b.get(p);
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty();
    }

    /** A way down from wherever the bank is to the planks, three wide. */
    private static void steps(Plan p, int half) {
        Brush b = p.b;
        for (int v = -2; v >= -8; v--) {
            BlockPos q = p.at(0, v, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE) return;
            int want = Math.min(g - p.o.getY(), -v - 1);
            boolean rises = want == -v - 1 && want > 0;
            for (int u = -half; u <= half; u++) {
                for (int y = want + 1; y <= want + 5; y++) p.clear(u, v, y);
                if (Math.abs(u) == half) p.put(u, v, want, Brush.pillar(LOG, p.ahead.getAxis()));
                else p.put(u, v, want, rises ? Brush.stairs(SEAT, p.ahead.getOpposite(), false) : PLANKS.get().defaultBlockState());
                for (int y = want - 1; y > want - 5 && soft(b, p.at(u, v, y)); y--) p.put(u, v, y, Blocks.DIRT);
            }
            if (!rises && want >= 0) return;
        }
    }

    /** Twelve casks for a wedding, and the boots of the man who was to bring them there. */
    private static void ferry(Plan p, int mid) {
        Brush b = p.b;
        for (int u = -2; u <= 2; u++) for (int v = mid - 4; v <= mid + 4; v++) {
            boolean side = Math.abs(u) == 2, end = Math.abs(v - mid) == 4;
            p.put(u, v, -1, side || end ? Brush.pillar(LOG, side ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState());
            for (int y = 0; y <= 2; y++) p.clear(u, v, y);
            if (side && !end) p.put(u, v, 0, SweetBlocks.CANDY_CANE_FENCE);
        }
        for (int v = mid - 2; v <= mid + 2; v += 4) for (int y = 1; y <= 2; y++) p.put(2, v, y, SweetBlocks.CANDY_CANE_FENCE);       // hangs on the rope by these
        int cask = 0;
        for (int v = mid - 2; v <= mid; v++) for (int u = -1; u <= 0; u++) for (int y = 0; y <= 1; y++) {
            p.put(u, v, y, y == 0 && b.chance(0.5) ? Clutter.barrel(p.right) : Clutter.barrel(Direction.UP));
            if (cask++ % 4 == 1) b.stock(p.at(u, v, y), "ferry_cargo");
        }
        p.put(-2, mid - 4, 0, Blocks.LANTERN);
        p.put(-2, mid + 4, 0, Blocks.LANTERN);
        p.put(-1, mid + 3, 0, CocoaValley.mugs(b, false));
        Clutter.sign(b, p.at(1, mid + 3, 0), p.ahead, "landing.ferry");
        BlockPos stand = p.at(1, mid + 1, 0);
        if (!b.reach(stand)) return;
        ArmorStand boots = EntityTypes.ARMOR_STAND.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (boots == null) return;
        boots.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, p.right.toYRot(), 0);
        boots.setInvisible(true);
        boots.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        b.level().addFreshEntityWithPassengers(boots);
    }

    /** The other end of the rope: a hut to wait in, and a bell to call the ferry with. */
    private static void farBank(Plan at, Brush b, Settlement.Site s) {
        Plan p = new Plan(b, at.o, at.ahead.getOpposite());                    // looks back over the river
        int edge = water(p, 0, -4, 12);
        if (edge < 0) return;
        Plan q = new Plan(b, p.at(0, edge, 0).atY(LEVEL + 1), p.ahead);
        steps(q, 1);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 2; v++) {
            for (int y = 1; y <= 4; y++) q.clear(u, v, y);
            q.put(u, v, 0, v == 2 ? Brush.pillar(LOG, q.right.getAxis()) : PLANKS.get().defaultBlockState());
        }
        for (int u = -2; u <= 2; u += 4) for (int y = -1; y > -10 && soft(b, q.at(u, 2, y)); y--) q.put(u, 2, y, LOG.get());
        for (int y = 1; y <= 3; y++) q.put(-2, 1, y, Brush.pillar(LOG, Direction.Axis.Y));
        for (int v = 2; v <= 15 && CocoaValley.wet(b, q.at(-2, v, 0)) && b.isOpen(q.at(-2, v, 3)); v++) q.put(-2, v, 3, Brush.pillar(() -> Blocks.IRON_CHAIN, q.ahead.getAxis()));
        q.put(2, 1, 1, SweetBlocks.CANDY_CANE_FENCE);
        q.put(2, 1, 2, SweetBlocks.CANDY_CANE_FENCE);
        q.put(2, 1, 3, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, q.ahead));
        Clutter.sign(b, q.at(2, 0, 1), q.ahead.getOpposite(), "landing.bell");
        Town.terrace(p, 3, -5, 9, 1);
        new House(p, STYLE).iced().wing(4, -4, 8, 0, 1).raise().door(6, 0).windows(1.0).furnish(House.Room.PARLOUR, 0, 5, -3, 7, -1, "sweetwater_store").weather();
        Clutter.plaque(b, p.at(7, 1, 2), p.ahead, "landing.wait");
        lolly(b, p, -6, 1);
    }

    // ------------------------------------------------------------------------- the mill
    /** Stands with one wall in the river, and on that wall the wheel. */
    private static void mill(Plan at, Brush b, Settlement.Site s) {
        int edge = water(at, 0, -4, 14);
        if (edge < 0) return;
        Plan p = new Plan(b, at.at(0, edge, 0).atY(LEVEL + 1), at.ahead);
        Town.terrace(p, -7, -13, 7, -1);
        House.Style stone = new House.Style(STYLE.base(), c -> (c.chance(0.75) ? ModBlocks.CHOCOLATE_BRICKS : ModBlocks.CRACKED_CHOCOLATE_BRICKS).get().defaultBlockState(), STYLE.log(), STYLE.plank(), STYLE.stairs(), STYLE.slab(), STYLE.fence(),
            STYLE.roofStairs(), STYLE.roofSlab(), STYLE.roof(), STYLE.door(), STYLE.shutter(), STYLE.lamp(), 0.1);
        House h = new House(p, stone).iced().wing(-4, -9, 4, -1, 2).shed(-8, -8, -4, -3).raise();
        for (int u = -6; u <= 6; u++) for (int v = 0; v <= 2; v++) {                                                     // the race the wheel hangs in
            for (int y = -1; y >= -4; y--) p.put(u, v, y, Math.abs(u) == 6 && v < 2 && !CocoaValley.wet(b, p.at(u, v, 0)) ? STYLE.base().apply(b) : chocolate());
            for (int y = 0; y <= 6; y++) p.clear(u, v, y);
        }
        for (int u = -7; u <= 7; u++) if (Math.abs(u) > 4) p.put(u, -1, 0, STYLE.base().apply(b));
        p.put(0, 1, 2, SweetBlocks.MILL_WHEEL.get().defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, p.ahead.getAxis()));
        h.door(0, -9).ladder(4, -6, 0);
        // the axle goes on inside and drives the stones
        for (int v = -5; v <= 0; v++) h.keep(0, v, 2, Brush.pillar(SweetBlocks.DARK_CHOCOLATE_LOG, p.ahead.getAxis()));
        for (int u = -2; u <= 2; u++) for (int y = 1; y <= 3; y++) if (u != 0 || y != 2) h.keep(u, -3, y, Math.abs(u) == 2 ? y == 2 ? wheel(p, u) : Brush.AIR : wheel(p, 0));
        for (int u = -1; u <= 1; u++) {
            h.keep(u, -6, 1, Blocks.SMOOTH_STONE.defaultBlockState());
            h.keep(u, -6, 2, u == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Plan.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        h.keep(0, -6, 3, Blocks.HOPPER.defaultBlockState());
        for (int u = -3; u <= 3; u += 6) h.keep(u, -4, 1, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState());                // sugar, ground very finely
        h.windows(0.9).furnish(House.Room.STORE, 0, -3, -8, 3, -2, "sweetwater_store").furnish(House.Room.BUNKS, 1, -3, -8, 3, -2, "sweetwater_store").weather();
        for (int k = 0; k < 6; k++) p.open(b.in(-7, -5), b.in(-7, -4), 1, Blocks.WOOL.pick(b.chance(0.6) ? DyeColor.WHITE : DyeColor.BROWN).defaultBlockState());
        Clutter.plaque(b, p.at(-1, -10, 2), p.ahead.getOpposite(), "landing.mill");
        Clutter.cart(new Plan(b, p.o, p.ahead.getOpposite()), -7, 12, 1, true);
    }

    /** A cog: trapdoors set on edge, so that the axle seems to pass through a disc. */
    private static BlockState wheel(Plan p, int u) {
        return Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead).setValue(TrapDoorBlock.OPEN, true);
    }

    // ------------------------------------------------------------------------- casks, mugs and beans
    /** The Great Mug: seven across, eight high, and full. The straws are in it already. */
    private static void greatMug(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -5, 6, 6);
        BlockState red = ModBlocks.RED_CANDY_BLOCK.get().defaultBlockState(), white = ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState();
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            int far = Math.abs(u) + Math.abs(v);
            if (far > 4) continue;
            boolean rim = Math.max(Math.abs(u), Math.abs(v)) == 3 || far == 4;
            for (int y = 9; y >= 1; y--) p.clear(u, v, y);
            p.put(u, v, 0, white);
            for (int y = 1; y <= 8; y++) {
                if (rim) p.put(u, v, y, y == 2 || y == 3 || y == 7 ? red : white);
                else if (y < 8) p.put(u, v, y, y == 1 ? white : chocolate());
            }
        }
        for (int y = 2; y <= 6; y++) for (int u = 4; u <= 6; u++) {                                                       // the handle
            boolean ring = y == 2 || y == 6 || u == 6;
            if (ring && !(u == 6 && (y == 2 || y == 6))) p.put(u, 0, y, white);
        }
        p.put(-1, 1, 8, SweetBlocks.MARSHMALLOW_BLOCK);
        p.put(1, -1, 8, SweetBlocks.MARSHMALLOW_BLOCK);
        for (int[] straw : new int[][] {{-2, 0, 11}, {0, 2, 12}, {1, 1, 10}, {0, -2, 11}, {2, 0, 10}}) {
            for (int y = 7; y <= straw[2]; y++) p.put(straw[0], straw[1], y, Brush.pillar(ModBlocks.CANDY_STICK, Direction.Axis.Y));
            Direction out = straw[0] != 0 ? straw[0] > 0 ? p.right : p.right.getOpposite() : straw[1] > 0 ? p.ahead : p.ahead.getOpposite();
            b.open(p.at(straw[0], straw[1], straw[2]).relative(out), Brush.pillar(ModBlocks.CANDY_STICK, out.getAxis()));
        }
        // a gallery to drink from
        for (int u = -4; u <= 4; u++) for (int v = 3; v <= 5; v++) {
            if (Math.abs(u) + v < 5 || p.get(u, v, 7).is(red.getBlock())) continue;
            if (v == 5 && Math.abs(u) == 4) continue;
            p.open(u, v, 7, Plan.slab(SLAB, true));
            if (v == 5 || Math.abs(u) == 4) p.open(u, v, 8, SweetBlocks.CANDY_CANE_FENCE);
        }
        for (int u = -3; u <= 3; u += 6) for (int y = 0; y <= 6; y++) p.put(u, 5, y, Brush.pillar(LOG, Direction.Axis.Y));
        for (int y = 1; y <= 7; y++) p.put(0, 4, y, Plan.ladder(p.ahead));
        Clutter.sign(b, p.at(2, 5, 1), p.ahead, "landing.mug");
        for (int u = -4; u <= 5; u += 3) p.open(u, -5, 1, b.chance(0.5) ? CocoaValley.mugs(b, false) : Clutter.barrel(Direction.UP));
    }

    private static void cooper(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -8, 8, 8);
        House h = new House(p, STYLE.ruined(0.1)).iced().wing(-8, -7, 0, -1, 2).shed(0, -7, 7, 0).raise();
        h.door(-4, -1).hearth(-8, -4, false).ladder(-2, -7, 0).windows(0.9);
        h.furnish(House.Room.WORKSHOP, 0, -7, -6, -1, -2, "sweetwater_store").furnish(House.Room.BUNKS, 1, -7, -6, -1, -2, "sweetwater_store").weather();
        // staves, hoops, and casks in every state of being finished
        for (int u = 2; u <= 6; u += 2) for (int y = 1; y <= 2; y++) p.open(u, -6, y, Brush.pillar(SweetBlocks.DARK_CHOCOLATE_LOG, p.right.getAxis()));
        for (int k = 0; k < 6; k++) p.open(1 + k, -3, 1, k % 3 == 0 ? Clutter.barrel(Direction.UP) : k % 3 == 1 ? Blocks.COMPOSTER.defaultBlockState() : Brush.AIR);
        p.open(2, -1, 1, Blocks.STONECUTTER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.open(5, -1, 1, Blocks.ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right));
        Clutter.plaque(b, p.at(-2, 0, 2), p.ahead, "landing.cooper");
        for (int w = 0; w <= 3; w++) for (int y = 1; y <= 4 - w; y++) for (int k = 0; k < 2; k++) p.open(-7 + w + k * 0, 3 + k, y, Clutter.barrel(p.ahead));
        // the mug that came before: it leaked
        for (int u = 2; u <= 5; u++) for (int v = 3; v <= 6; v++) for (int y = 1; y <= 3; y++) {
            boolean rim = u == 2 || u == 5 || v == 3 || v == 6;
            if (rim && !((u == 2 || u == 5) && (v == 3 || v == 6)) && !b.chance(y * 0.14)) p.open(u, v, y, y == 2 ? ModBlocks.RED_CANDY_BLOCK : ModBlocks.WHITE_CANDY_BLOCK);
        }
        Clutter.sign(b, p.at(1, 5, 1), p.ahead, "landing.leak");
    }

    /** Beans come in at the front and go out over the river. */
    private static void store(Plan at, Brush b, Settlement.Site s) {
        int edge = water(at, 0, -4, 14);
        if (edge < 0) return;
        Plan p = new Plan(b, at.at(0, edge, 0).atY(at.o.getY()), at.ahead);
        if (p.o.getY() > LEVEL + 5) return;
        Town.terrace(p, -8, -11, 8, -2);
        House h = new House(p, STYLE.ruined(0.12)).iced().wing(-6, -10, 2, -3, 1).wing(2, -9, 6, -4, 2).raise();
        h.door(-2, -3).door(-2, -10).ladder(6, -6, 0).windows(0.7).furnish(House.Room.STORE, 0, -5, -9, 5, -4, "sweetwater_store").furnish(House.Room.OFFICE, 1, 3, -8, 5, -5, "sweetwater_store").weather();
        Clutter.plaque(b, p.at(-1, -2, 2), p.ahead, "landing.store");
        int y = LEVEL + 1 - p.o.getY();
        for (int u = -4; u <= 3; u++) for (int v = 0; v <= 3; v++) {                                                      // where the boats are loaded
            for (int k = 1; k <= 3; k++) p.clear(u, v, y + k);
            p.put(u, v, y, u == -4 || u == 3 || v == 3 ? Brush.pillar(LOG, v == 3 ? p.right.getAxis() : p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
            if ((u == -4 || u == 3) && v == 3) for (int k = y - 1; k > y - 10 && soft(b, p.at(u, v, k)); k--) p.put(u, v, k, LOG.get());
        }
        Clutter.crane(p, 1, 0, y + 1, 6, 4);
        for (int k = 0; k < 9; k++) {
            BlockPos q = p.at(b.in(-4, 2), b.in(0, 2), y + 1);
            if (b.isOpen(q) && b.get(q.below()).canOcclude()) b.force(q, b.chance(0.55) ? Blocks.WOOL.pick(DyeColor.BROWN).defaultBlockState() : b.chance(0.5) ? Clutter.crate() : Clutter.barrel(Direction.UP));
        }
        for (int v = -1; v >= -2; v--) for (int u = -2; u <= -1; u++) p.open(u, v, Math.max(1, y + 1), Plan.slab(SLAB, false));
    }

    /** Beans on trays in the sun, turned with a rake twice a day. The last turn is still waiting for somebody. */
    private static void drying(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -5, 6, 4);
        for (int row = 0; row < 3; row++) for (int u = -5; u <= 5; u++) for (int w = 0; w <= 1; w++) {
            int v = -4 + row * 3 + w;
            boolean leg = Math.abs(u) == 5 && w == 0 || u == 0 && w == 0;
            p.open(u, v, 1, leg ? SweetBlocks.DARK_CHOCOLATE_FENCE.get().defaultBlockState() : Brush.AIR);
            if (u == 0) continue;
            p.open(u, v, 2, Plan.slab(SLAB, false));
            if (b.chance(0.8)) p.open(u, v, 3, Blocks.CARPET.pick(b.chance(0.85) ? DyeColor.BROWN : DyeColor.ORANGE).defaultBlockState());
        }
        Clutter.goods(b, p.at(6, 0, 1), 4);
        Clutter.sign(b, p.at(0, 4, 1), p.ahead, "landing.beans");
    }

    // ------------------------------------------------------------------------- lollipops, sown
    /** Four steps cut into the slope, each a winter older than the next. */
    private static void nursery(Plan p, Brush b, Settlement.Site s) {
        for (int t = 0; t < 4; t++) {
            int v1 = 8 - t * 4, v0 = v1 - 3;
            BlockPos mid = p.at(0, (v0 + v1) / 2, 0);
            int g = b.ground(mid.getX(), mid.getZ(), p.o.getY());
            Plan bed = new Plan(b, p.o.atY(Math.clamp(g, p.o.getY() + t / 2, p.o.getY() + t * 2)), p.ahead);
            Town.terrace(bed, -8, v0, 8, v1);
            for (int u = -8; u <= 8; u++) for (int v = v0; v <= v1; v++) {
                boolean end = Math.abs(u) == 8, front = v == v1, path = u == 0;
                if (front && !path) {
                    bed.put(u, v, 0, ModBlocks.CHOCOLATE_BRICKS);
                    if (u % 4 == 0) bed.open(u, v, 1, end ? Blocks.LANTERN : ModBlocks.CANDY_CANE_SPROUT.get());
                    else bed.open(u, v, 1, SweetBlocks.CANDY_CANE_FENCE);
                    continue;
                }
                bed.put(u, v, 0, path ? Blocks.GRAVEL : SweetBlocks.MINT_SUGAR_GRASS.get());
                if (path || end || v == v0) continue;
                boolean plant = Math.floorMod(u, 2) == 1;
                switch (t) {                                                                                             // the lowest bed was sown last
                    case 0 -> bed.open(u, v, 1, plant && b.chance(0.85) ? SweetBlocks.MINT_TUFT.get() : Blocks.AIR);
                    case 1 -> {
                        if (plant && b.chance(0.9)) bed.open(u, v, 1, Brush.pillar(ModBlocks.CANDY_STICK, Direction.Axis.Y));
                    }
                    case 2 -> {
                        if (plant && b.chance(0.9)) bed.open(u, v, 1, ModBlocks.SMALL_LOLLIPOPS.get(b.in(0, ModBlocks.SMALL_LOLLIPOPS.size() - 1)));
                    }
                    default -> {
                        if (Math.abs(u) == 4 && v == v0 + 1) CocoaValley.lolly(b, bed.at(u, v, 0), p.right.getAxis(), LollipopDiscBlock.Size.SMALL);
                    }
                }
            }
            Clutter.sign(b, bed.at(1, v0, 1), p.ahead, "landing.bed_" + (t + 1));
        }
        for (int u = -8; u <= -6; u++) p.open(u, 10, 1, u == -7 ? Blocks.COMPOSTER.defaultBlockState() : Clutter.barrel(Direction.UP));
        b.stock(p.at(-8, 10, 1), "sweetwater_store");
        p.open(-5, 10, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 2));
    }

    // ------------------------------------------------------------------------- homes, boats, the gauge and the gate
    private static void cottage(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        House h = new House(p, STYLE).iced().wing(-4, -4, 3, 1, 1);
        if (b.chance(0.5)) h.wing(-1, -2, 3, 4, 1).raise().door(1, 4);
        else h.shed(-4, 1, 0, 4).raise().door(-2, 1);
        h.hearth(-4, -2, b.chance(0.3)).windows(1.0).furnish(House.Room.KITCHEN, 0, -3, -3, -1, 0, "tasting_dock").furnish(House.Room.BUNKS, 0, 0, -3, 2, 3, "sweetwater_store").weather();
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            if (Math.abs(u) != 6 && v != 6 || Math.abs(u) == 6 && v < -1 || Math.abs(u) < 2) continue;
            p.open(u, v, 1, SweetBlocks.CANDY_CANE_FENCE);
        }
        lolly(b, p, 5, 4);
        Clutter.woodpile(p, 4, -3, 1, ModBlocks.PEPPERMINT_LOG);
        if (b.chance(0.5)) Clutter.snowman(p, -5, 4, 1, p.ahead);
        p.open(-5, 2, 1, CocoaValley.mugs(b, b.chance(0.4)));
    }

    private static void boatyard(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -5, 6, 2);
        Clutter.rowboat(p, -4, -1, 1, true);
        Clutter.rowboat(new Plan(b, p.o, p.right), 1, 1, 1, true);
        for (int l = -3; l <= 3; l++) {                                                                                   // a keel with half its ribs
            p.open(5, l, 1, Brush.pillar(LOG, p.ahead.getAxis()));
            if (l % 2 != 0) for (int side = -1; side <= 1; side += 2) p.open(5 + side, l, 1, Brush.stairs(SEAT, side < 0 ? p.right.getOpposite() : p.right, false));
        }
        Clutter.woodpile(p, 0, -5, 1, LOG);
        p.open(-1, 1, 1, named("chocolate_cauldron"));
        Clutter.sign(b, p.at(0, 2, 1), p.ahead.getOpposite(), "landing.boats");
        int edge = water(p, -1, -2, 12);
        if (edge > 0) CocoaValley.pier(new Plan(b, p.at(-1, edge, 0).atY(LEVEL + 1), p.ahead), 5, true);
    }

    /** Pim's post. Every evening a line; the last ones are drawn on the stone below it. */
    private static void gauge(Plan at, Brush b, Settlement.Site s) {
        int edge = water(at, 0, -4, 8);
        if (edge < 0) return;
        Plan p = new Plan(b, at.at(0, edge, 0).atY(LEVEL + 1), at.ahead);
        for (int y = -4; y <= 4; y++) p.put(0, 0, y, y < 0 ? LOG.get().defaultBlockState() : (Math.floorMod(y, 2) == 0 ? ModBlocks.RED_CANDY_BLOCK : ModBlocks.WHITE_CANDY_BLOCK).get().defaultBlockState());
        p.open(0, 0, 5, Blocks.LANTERN);
        Clutter.plaque(b, p.at(0, -1, 2), p.ahead.getOpposite(), "landing.gauge_1");
        Clutter.plaque(b, p.at(0, -1, 1), p.ahead.getOpposite(), "landing.gauge_2");
        BlockPos stool = p.at(1, -1, 0);
        int g = b.ground(stool.getX(), stool.getZ(), Settlement.NONE);
        if (g != Settlement.NONE && g < LEVEL + 4) b.open(stool.atY(g + 1), Brush.stairs(SEAT, p.ahead.getOpposite(), false));
    }

    /** Two canes that lean together over the lane, and the name between them. */
    private static void gate(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -4, -2, 4, 2);
        BlockState[] tone = {ModBlocks.RED_CANDY_BLOCK.get().defaultBlockState(), ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState()};
        for (int side = -1; side <= 1; side += 2) {
            int k = 0;
            for (int y = 0; y <= 6; y++) p.put(side * 4, 0, y, tone[k++ % 2]);
            p.put(side * 3, 0, 7, tone[k++ % 2]);
            p.put(side * 3, 0, 6, tone[k % 2]);
            p.put(side * 2, 0, 7, tone[(k + 1) % 2]);
            p.put(side, 0, 7, tone[k % 2]);
            b.hang(p.at(side * 2, 0, 6), 1, () -> Blocks.LANTERN);
            for (int a = -1; a <= 1; a += 2) p.open(side * 4, a, 1, tone[0]);
            for (int a = -1; a <= 1; a += 2) for (int y = 2; y <= 5; y++) if (b.chance(0.6)) b.open(p.at(side * 4, a, y), CocoaValley.garland(a > 0 ? p.ahead : p.ahead.getOpposite()));
            p.open(side * 5, 0, 1, tone[1]);
        }
        p.put(0, 0, 7, tone[0]);
        p.put(0, 0, 6, PLANKS);
        Clutter.plaque(b, p.at(0, -1, 6), p.ahead.getOpposite(), "landing.gate");
        Clutter.plaque(b, p.at(0, 1, 6), p.ahead, "landing.leave");
        lolly(b, p, -6, -3);
        lolly(b, p, 6, -3);
    }

    /** A post at the wayside that says which way it is to the landing. Two hundred blocks out one already meets the first. */
    static boolean signpost(Brush b) {
        BlockPos at = b.at();
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, at.getX(), at.getZ(), 220);
        if (s == null || TOWN.covers(b, 6) || CocoaValley.wet(b, at) || b.unevenness(1) > 2 || !b.isOpen(at.above())) return false;
        int x = s.heart().getX() - at.getX(), z = s.heart().getZ() - at.getZ(), far = Math.max(Math.abs(x), Math.abs(z));
        if (far < 50) return false;
        Direction to = Direction.getApproximateNearest(x, 0, z);
        b.force(at, ModBlocks.CHOCOLATE_BRICKS);
        for (int y = 1; y <= 3; y++) b.force(at.above(y), SweetBlocks.CANDY_CANE_FENCE);
        b.force(at.above(4), PLANKS);
        b.force(at.above(5), Blocks.LANTERN.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) if (d.getAxis() != to.getAxis()) Clutter.plaque(b, at.above(4).relative(d), d, "landing.way_" + to.getName());
        if (b.chance(0.6)) b.open(at.relative(to).above(), CocoaValley.mugs(b, false));
        b.finish();
        return true;
    }
}

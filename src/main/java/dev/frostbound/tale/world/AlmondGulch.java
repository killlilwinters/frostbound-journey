package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Almond Gulch, a town of diggers between the cliff and the caramel river. There is a hole in the wall of its bank, and all the bricks lie outside. docs/spec/AM10_stories.md has the story. */
final class AlmondGulch {
    static final int LEVEL = CocoaValley.LEVEL, SPOTS = 23, MIDDLE = SPOTS / 2, REACH = 124;
    private static final int CELL = 400, BANK = 0, CLIFF = SPOTS;

    private static final java.util.Map<Settlement.Site, Town.Lot[]> PLANS = new java.util.concurrent.ConcurrentHashMap<>();

    private AlmondGulch() {}

    // ------------------------------------------------------------------------- where it stands
    /** On the floor of the canyon where it is widest: the river in front, the cliff behind, and a street's length of level ground between them. */
    private static Settlement.Site fit(Settlement.Land land, int x, int z, long seed) {
        BlockPos mid = Praline.river(land.state(), x, z);
        if (mid == null || Math.abs(Math.floorMod(mid.getX(), CELL) - CELL / 2) > 120 || Math.abs(Math.floorMod(mid.getZ(), CELL) - CELL / 2) > 120
            || Math.floorDiv(mid.getX(), CELL) != Math.floorDiv(x, CELL) || Math.floorDiv(mid.getZ(), CELL) != Math.floorDiv(z, CELL) || !land.is(mid.getX(), mid.getZ(), FrostboundBiomes.PRALINE_CARAMEL_BADLANDS)) return null;
        double[] g = Praline.slope(land.state(), mid.getX(), mid.getZ());
        if (Math.max(Math.abs(g[0]), Math.abs(g[1])) / Math.hypot(g[0], g[1]) < (land.last() ? 0.84 : 0.92)) return null;
        Direction up = Math.abs(g[0]) > Math.abs(g[1]) ? g[0] > 0 ? Direction.EAST : Direction.WEST : g[1] > 0 ? Direction.SOUTH : Direction.NORTH;
        for (Direction away : (seed & 1) == 0 ? new Direction[] {up, up.getOpposite()} : new Direction[] {up.getOpposite(), up}) {
            int bank = 0, cliff = 0;
            for (int far = 4; far <= 80 && cliff == 0; far += far < 20 ? 1 : 2) {
                int px = mid.getX() + away.getStepX() * far, pz = mid.getZ() + away.getStepZ() * far;
                if (bank == 0 && land.roughly(px, LEVEL, pz)) bank = far;
                if (land.roughly(px, 80, pz)) cliff = far;
            }
            if (bank == 0 || cliff - bank < (land.last() ? 26 : 32)) continue;
            int far = Math.min(bank + 17, (bank + cliff) / 2 + 2);
            BlockPos heart = mid.relative(away, far);
            Settlement.Site s = new Settlement.Site(heart, away.getOpposite(), new int[2 * SPOTS], seed);
            int good = 0, river = 0;
            for (int k = 0; k < SPOTS; k++) {
                int u = (k - MIDDLE) * 8, b = 0, c = 0;
                for (; b < 30 && land.roughly(s.at(u, b, 0).getX(), LEVEL, s.at(u, b, 0).getZ()); b++);
                for (; c < 34 && !land.roughly(s.at(u, -c, 0).getX(), 78, s.at(u, -c, 0).getZ()); c++);
                if (b < 30 && Math.abs(u) <= 48) river++;
                s.lie()[BANK + k] = b;
                s.lie()[CLIFF + k] = -c;
                if (b >= 8 && c >= 9 && land.is(s.at(u, 0, 0).getX(), s.at(u, 0, 0).getZ(), FrostboundBiomes.PRALINE_CARAMEL_BADLANDS)) good += Math.abs(u) <= 24 ? 100 : Math.abs(u) <= 48 ? 1 : 0;
            }
            if (good < (land.last() ? 601 : 702) || river < 3) continue;                                  // a town by the river has one
            int y = land.height(heart.getX(), heart.getZ());
            if (y <= LEVEL || y > LEVEL + 7) continue;
            s = new Settlement.Site(heart.atY(Math.max(y, LEVEL + 2)), s.front(), s.lie(), seed);
            return new Settlement.Site(s.heart(), s.front(), GulchOutskirts.find(land, s).written(s.lie()), seed);
        }
        return null;
    }

    /** How far off the river is, {@code u} blocks along the street, and how far the cliff (a negative number). */
    static int bank(Settlement.Site s, int u) {
        return s.lie()[BANK + Math.clamp(MIDDLE + Math.round(u / 8F), 0, SPOTS - 1)];
    }

    static int cliff(Settlement.Site s, int u) {
        return s.lie()[CLIFF + Math.clamp(MIDDLE + Math.round(u / 8F), 0, SPOTS - 1)];
    }

    // ------------------------------------------------------------------------- what stands where
    /** The street runs along the canyon. With their backs to the cliff stand the saloon in the middle and the four offices, toward the river the shops, wherever the bank leaves room for them. */
    private static Town.Lot[] plan(Settlement.Site s) {
        return PLANS.computeIfAbsent(s, at -> all(at).toArray(Town.Lot[]::new));
    }

    private static List<Town.Lot> all(Settlement.Site s) {
        List<Town.Lot> lots = town(s);
        GulchOutskirts out = GulchOutskirts.read(s.lie(), 2 * SPOTS);
        for (int k = 0; k < out.lanes().size(); k++) lots.add(new Town.Lot(out.lanes().get(k)[0], out.lanes().get(k)[1], 2, GulchGrounds.lane(k)));
        if (out.ranch() != null) lots.add(new Town.Lot(out.ranch().u(), out.ranch().v(), out.size() + 1, (p, b, at) -> GulchGrounds.ranch(p, b, out.ranch(), out.size()), true));
        if (out.lookout() != null) lots.add(new Town.Lot(out.lookout().u(), out.lookout().v(), 5, (p, b, at) -> GulchGrounds.lookout(p, b, out.lookout()), true));
        if (out.range() == null) return lots;
        lots.add(new Town.Lot(out.range().u(), out.range().v(), 7, (p, b, at) -> GulchGrounds.range(p, b, out.range()), true));
        if (out.rail() != null) lots.add(new Town.Lot(out.rail().u(), out.rail().v(), 6, (p, b, at) -> GulchGrounds.rail(p, b, out.rail()), true));
        for (int k = 0; k < out.targets().size(); k++) {
            int[] q = out.targets().get(k);
            int figure = k;
            lots.add(new Town.Lot(q[0], q[1], 2, (p, b, at) -> GulchGrounds.target(p, b, at, out.range(), q, figure), true));
        }
        for (int[] q : out.marks()) lots.add(new Town.Lot(q[0], q[1], 2, (p, b, at) -> GulchGrounds.mark(p, b, out.range(), q[2]), true));
        return lots;
    }

    /** What stands within the gates. */
    static List<Town.Lot> town(Settlement.Site s) {
        List<Town.Lot> lots = new ArrayList<>();
        int west = end(s, -1) / 8, east = end(s, 1) / 8;
        for (int k = west; k <= east; k++) lots.add(new Town.Lot(k * 8, 0, 4, AlmondGulch::street, true));
        lots.add(new Town.Lot(west * 8 - 5, 0, 5, AlmondGulch::gate, true));
        lots.add(new Town.Lot(east * 8 + 5, 0, 5, AlmondGulch::gate, true));
        // toward the cliff
        List<Integer> free = new ArrayList<>(List.of(16, -16, 32, -32));
        free.removeIf(u -> !dry(s, u) || cliff(s, u) > -9);
        lots.add(new Town.Lot(0, -12, 8, AlmondGulch::saloon, true));
        Integer yard = null;
        for (int u : free) if (yard == null && cliff(s, u) <= -20 && cliff(s, u) >= -32) yard = u;                // the bank needs a yard, or the bricks would have nowhere to lie
        if (yard == null && !free.isEmpty()) yard = free.getFirst();
        if (yard != null) {
            free.remove(yard);
            lots.add(new Town.Lot(yard, -12, 8, AlmondGulch::bank, true));
            lots.add(new Town.Lot(yard + 2, Math.max(-34, cliff(s, yard)), 5, AlmondGulch::trail, true));
        }
        Town.Part[] offices = {AlmondGulch::sheriff, AlmondGulch::dentist, AlmondGulch::assay};
        int teeth = 48;
        for (int k = 0; k < offices.length && !free.isEmpty(); k++) {
            int u = free.removeFirst();
            if (k == 1 && u < 0) teeth = -48;
            lots.add(new Town.Lot(u, -12, 8, offices[k], true));
        }
        if (!(yard(s, teeth) && hole(s, -teeth)) && (yard(s, -teeth) && hole(s, teeth) || !yard(s, teeth) && !hole(s, -teeth))) teeth = -teeth;
        if (yard(s, teeth)) lots.add(new Town.Lot(teeth, -10, 6, AlmondGulch::toothYard, true));
        if (hole(s, -teeth)) lots.add(new Town.Lot(-teeth, cliff(s, -teeth) + 3, 5, AlmondGulch::firstShaft, true));
        // toward the river
        if (bank(s, 0) >= 13) lots.add(new Town.Lot(0, 9, 8, GulchGrounds::square, true));
        List<Integer> shore = new ArrayList<>(List.of(-16, 16, -32, 32));
        shore.removeIf(u -> bank(s, u) < 17 || !dry(s, u));
        Town.Part[] shops = {AlmondGulch::store, AlmondGulch::livery, AlmondGulch::printer, AlmondGulch::rooms};
        for (int k = 0; k < shops.length && !shore.isEmpty(); k++) lots.add(new Town.Lot(shore.removeFirst(), 11, 7, shops[k], true));
        for (int side = -1; side <= 1; side += 2) if (bank(s, side * 48) >= 13 && dry(s, side * 48)) lots.add(new Town.Lot(side * 47, 10, 6, side < 0 ? AlmondGulch::tower : AlmondGulch::depot, true));
        for (int u : new int[] {0, -24, 24}) if (bank(s, u) >= 12 && bank(s, u) < 30) lots.add(new Town.Lot(u + (u == 0 ? 8 : 0), bank(s, u) - 1, 5, AlmondGulch::sluice));
        return lots;
    }

    /** Where the street ends on this side, five blocks short of the gate. */
    static int end(Settlement.Site s, int side) {
        int k = 6;
        while (k > 2 && !dry(s, side * k * 8)) k--;
        return side * k * 8;
    }

    private static boolean yard(Settlement.Site s, int u) {
        return dry(s, u) && cliff(s, u) <= -14;
    }

    private static boolean hole(Settlement.Site s, int u) {
        return dry(s, u) && cliff(s, u) >= -33;
    }

    private static boolean dry(Settlement.Site s, int u) {
        return bank(s, u) >= 6 && cliff(s, u) <= -6;
    }

    /** Whether this is the ground of the town. */
    static boolean near(Brush b, int margin) {
        Settlement.Site s = Settlement.near(b.level(), TOWN.kind, b.at().getX(), b.at().getZ(), REACH);
        if (s == null) return false;
        int u = s.u(b.at().getX(), b.at().getZ()), v = s.v(b.at().getX(), b.at().getZ());
        if (Math.abs(u) < 58 + margin && Math.abs(v) < 8 + margin) return true;
        return TOWN.built(b, margin);
    }

    static final Town TOWN = new Town(new Settlement.Kind(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, CELL, 64, 150, 1.0, 9105, AlmondGulch::fit), 12,
        b -> Blocks.DIRT_PATH.defaultBlockState(), () -> Blocks.DARK_OAK_FENCE, () -> Blocks.LANTERN, AlmondGulch::plan).reaching(REACH);

    // ------------------------------------------------------------------------- how they build
    private static final Supplier<Block> LOG = () -> Blocks.STRIPPED_DARK_OAK_LOG, BEAM = () -> Blocks.DARK_OAK_LOG, PLANKS = () -> Blocks.DARK_OAK_PLANKS, SLAB = () -> Blocks.DARK_OAK_SLAB, SEAT = () -> Blocks.DARK_OAK_STAIRS, ROOF = () -> Blocks.SPRUCE_SLAB,
        FENCE = () -> Blocks.DARK_OAK_FENCE, LANTERN = () -> Blocks.LANTERN, BRICKS = () -> ModBlocks.CHOCOLATE_BRICKS.get();

    static House.Style style(Supplier<? extends Block> boards) {
        return new House.Style(b -> Praline.MILK.get().defaultBlockState(), b -> boards.get().defaultBlockState(), LOG, () -> Blocks.SPRUCE_PLANKS, SEAT, SLAB, FENCE, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_PLANKS,
            () -> Blocks.DARK_OAK_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.0);
    }

    static BlockState facing(Block block, Direction d) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d);
    }

    /** A house as they stand along such a street: low at the back, with the wall toward the street at {@code v}. */
    private static House shop(Plan p, int u0, int u1, int back, int v, int storeys, Supplier<? extends Block> boards) {
        Town.terrace(p, u0 - 1, back - 1, u1 + 1, v + 2);
        return new House(p, style(boards)).iced().lived().low().wing(u0, back, u1, v, storeys, false, false).raise();
    }

    /** The face it shows to the street, taller than there is any need for. {@code crest}: 0 straight, 1 with a step in the middle, 2 with a gable, 3 with raised ends. */
    private static void face(Plan p, int u0, int u1, int v, int storeys, int more, int crest, Supplier<? extends Block> boards, Supplier<? extends Block> board) {
        Brush b = p.b;
        double mid = (u0 + u1) / 2.0, half = (u1 - u0) / 2.0;
        for (int u = u0 - 1; u <= u1 + 1; u++) for (int y = storeys * 4 - 1; y <= storeys * 4 + 8; y++) p.clear(u, v + 1, y);
        for (int u = u0; u <= u1; u++) {
            double off = Math.abs(u - mid);
            int top = storeys * 4 + more + switch (crest) {
                case 1 -> off <= half * 0.45 ? 1 : 0;
                case 2 -> (int) Math.round((half - off) * 0.45);
                case 3 -> off > half - 1.5 ? 1 : 0;
                default -> 0;
            };
            for (int y = storeys * 4 + 1; y <= top; y++) p.put(u, v, y, u == u0 || u == u1 ? Brush.pillar(LOG, Direction.Axis.Y) : boards.get().defaultBlockState());
            p.put(u, v, top + 1, Plan.slab(SLAB, false));
            b.snow(p.at(u, v, top + 1));
        }
        if (board != null) for (int u = (int) Math.ceil(mid - half * 0.6); u <= mid + half * 0.6; u++) p.put(u, v, storeys * 4 + 2, board);
        for (int side = -1; side <= 1; side += 2) GulchGrounds.wreath(b, p.at((int) Math.round(mid + side * (half * 0.6 + 1.4)), v + 1, storeys * 4 + 2), p.ahead);
    }

    /** The covered walk of boards in front of it. */
    private static void walk(Plan p, int u0, int u1, int v, int door) {
        Brush b = p.b;
        for (int u = u0; u <= u1; u++) {
            for (int k = 1; k <= 2; k++) {
                p.put(u, v + k, 0, Blocks.SPRUCE_PLANKS);
                for (int y = 1; y <= 3; y++) if (!b.get(p.at(u, v + k, y)).is(Blocks.LANTERN)) p.clear(u, v + k, y);
            }
            boolean post = u == u0 || u == u1 || Math.floorMod(u - u0, 4) == 0 && Math.abs(u - door) > 1;
            p.put(u, v + 1, 4, PLANKS);
            p.put(u, v + 2, 4, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
            if (b.chance(0.85)) b.snow(p.at(u, v + 1, 4));
            if (post) for (int y = 1; y <= 3; y++) p.put(u, v + 2, y, FENCE);
            else if (Math.abs(u - door) > 2 && b.chance(0.35)) p.put(u, v + 2, 1, FENCE);
        }
        for (int u = u0 + 2; u < u1; u += 5) GulchGrounds.lamp(b, p.at(u, v + 1, 3));
        boolean coloured = b.chance(0.35);
        for (int u = u0; u <= u1; u++) GulchGrounds.lights(b, p.at(u, v + 2, 3), p.ahead, coloured);
    }

    private static void board(Plan p, int u, int v, int y, String key) {
        Clutter.plaque(p.b, p.at(u, v + 1, y), p.ahead, "gulch." + key);
    }

    /** A picture for those who cannot read, in blocks, one step in front of the wall. Rows from the top. */
    private static void emblem(Plan p, int u, int v, int y, Supplier<? extends Block> stuff, String... rows) {
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length(); c++) if (rows[r].charAt(c) != '.') p.put(u + c - rows[r].length() / 2, v, y + rows.length - 1 - r, stuff);
    }

    private static void counter(Plan p, House h, int u0, int u1, int v) {
        for (int u = u0; u <= u1; u++) h.keep(u, v, 1, Plan.counter(SLAB));
    }

    private static Plan turned(Plan p) {
        return new Plan(p.b, p.o, p.ahead.getOpposite());
    }

    // ------------------------------------------------------------------------- the street
    /** Eight blocks of it, trodden by boots and wheels, with a rail to tie a horse to here and there. */
    private static void street(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -4, -3, 3, 3);
        for (int u = -4; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            boolean rut = Math.abs(v) == 1;
            double worn = rut ? 0.96 : Math.abs(v) == 3 ? 0.45 : 0.78;
            p.put(u, v, 0, b.chance(worn) ? b.chance(rut ? 0.35 : 0.12) ? Blocks.PACKED_MUD : Blocks.DIRT_PATH : b.chance(0.7) ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
        }
        int k = Math.floorDiv(s.u(p.o.getX(), p.o.getZ()), 8), side = Math.floorMod(k, 2) == 0 ? 1 : -1;
        if (Math.floorMod(k * 7 + (int) s.seed(), 3) != 0) {
            for (int u = -1; u <= 2; u++) p.open(u, side * 3, 1, FENCE);
            p.open(side * 3 > 0 ? -3 : 3, side * 3, 1, b.chance(0.5) ? Blocks.HAY_BLOCK.defaultBlockState() : GulchGrounds.water(3));
            if (Math.floorMod(k * 5 + (int) (s.seed() >> 8), 4) == 0) GulchGrounds.horse(b, p.at(1, side * 2, 1), p.at(1, side * 3, 1));
        } else if (b.chance(0.6)) p.open(b.in(-3, 2), side * 3, 1, b.chance(0.5) ? Clutter.barrel(Direction.UP) : Clutter.crate());
        if (Math.floorMod(k, 3) == 0) {
            p.open(-2, -side * 3, 1, FENCE);
            p.open(-2, -side * 3, 2, FENCE);
            p.open(-2, -side * 3, 3, LANTERN);
        }
    }

    /** Whether a post of one of the two gates stands in this column. The yards beside it are built by other chunks, before or after. */
    private static boolean gatepost(Settlement.Site s, BlockPos q) {
        int u = s.u(q.getX(), q.getZ()), v = Math.abs(s.v(q.getX(), q.getZ()));
        return (v == 4 || v == 5) && (u == end(s, -1) - 5 || u == end(s, 1) + 5);
    }

    /** Two posts and a beam across the road. The number of inhabitants has been corrected. */
    private static void gate(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -3, -3, 3, 3);
        for (int side = -1; side <= 1; side += 2) Town.terrace(p, 0, Math.min(side * 4, side * 5), 0, Math.max(side * 4, side * 5));
        int out = s.u(p.o.getX(), p.o.getZ()) > 0 ? 1 : -1;
        for (int u = -3; u <= 3; u++) for (int v = -2; v <= 2; v++) if (b.chance(0.75)) p.put(u, v, 0, Blocks.DIRT_PATH);
        for (int v = -4; v <= 4; v += 8) {
            for (int y = 1; y <= 6; y++) p.put(0, v, y, Brush.pillar(BEAM, Direction.Axis.Y));
            for (int d = -1; d <= 1; d += 2) p.put(0, v + d, 1, Praline.MILK);
        }
        for (int v = -5; v <= 5; v++) {
            p.put(0, v, 6, Brush.pillar(BEAM, p.ahead.getAxis()));
            if (Math.abs(v) <= 3) p.put(0, v, 5, Blocks.MANGROVE_PLANKS);
            b.snow(p.at(0, v, 6));
        }
        Direction look = out > 0 ? p.right : p.right.getOpposite();
        Clutter.plaque(b, p.at(out, 0, 5), look, "gulch.name");
        Clutter.plaque(b, p.at(out, 2, 5), look, "gulch.people");
        Clutter.plaque(b, p.at(out, -2, 5), look, "gulch.rules");
        Clutter.plaque(b, p.at(-out, 0, 5), look.getOpposite(), "gulch.leaving");
        for (int v = -3; v <= 3; v += 6) GulchGrounds.lamp(b, p.at(0, v, 4));
        for (int v = -4; v <= 4; v += 8) for (Direction d : new Direction[] {look, look.getOpposite()}) GulchGrounds.wreath(b, p.at(d == look ? out : -out, v, 3), d);
        for (int v = -3; v <= 3; v += 6) GulchGrounds.garland(b, p.at(out, v, 5), look);
        p.open(out * 2, 4, 1, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- the saloon
    /** One room from the floor to the roof, a gallery on two sides of it, and on a cold evening everybody is in here. */
    private static void saloon(Plan p, Brush b, Settlement.Site s) {
        Supplier<Block> red = () -> Blocks.MANGROVE_PLANKS;
        House h = shop(p, -7, 7, -6, 6, 2, red).ladder(-3, -6, 0).windows(1.0);
        face(p, -7, 7, 6, 2, 3, 1, red, () -> Blocks.ACACIA_PLANKS);
        walk(p, -7, 7, 6, 0);
        // the balcony over the walk, and the doors that swing
        for (int u = -7; u <= 7; u++) {
            p.put(u, 8, 4, Brush.pillar(LOG, p.right.getAxis()));
            p.put(u, 8, 5, FENCE);
            p.clear(u, 7, 5);
        }
        for (int side = -7; side <= 7; side += 14) p.put(side, 7, 5, FENCE);
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, p.ahead.getOpposite());
        h.keep(-4, 6, 5, door);
        h.keep(-4, 6, 6, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        for (int u = -1; u <= 0; u++) {
            p.put(u, 6, 1, facing(Blocks.SPRUCE_FENCE_GATE, p.ahead));
            p.clear(u, 6, 2);
            p.put(u, 6, 3, Brush.pillar(LOG, p.right.getAxis()));
        }
        // the gallery over the bar and along the back; the rest is open to the roof
        for (int u = -6; u <= 6; u++) for (int v = -5; v <= 5; v++) {
            boolean gallery = u <= -3 || v <= -3 && u <= 3, edge = u == -3 && v >= -3 || v == -3 && u >= -3 && u <= 3 || u == 3 && v < -3;
            if (!gallery) p.clear(u, v, 4);
            else if (!p.get(u, v, 4).is(Blocks.LADDER)) p.put(u, v, 4, edge ? Brush.pillar(LOG, u == -3 && v > -3 ? p.ahead.getAxis() : u == 3 ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState());
            if (edge) p.put(u, v, 5, FENCE);
        }
        for (int[] post : new int[][] {{-3, -3}, {3, -3}, {-3, 5}}) for (int y = 1; y <= 4; y++) p.put(post[0], post[1], y, Brush.pillar(BEAM, Direction.Axis.Y));
        for (int v = -5; v <= 5; v++) for (int u = -3; u <= 3; u += 6) p.put(u, v, 8, Brush.pillar(BEAM, p.ahead.getAxis()));
        for (int u = -6; u <= 6; u++) p.put(u, 0, 8, Brush.pillar(BEAM, p.right.getAxis()));
        p.put(0, 0, 7, Brush.CHAIN);
        p.put(0, 0, 6, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(dev.frostbound.Frostbound.id("solstice_chandelier")));
        // the chimney: two fires side by side, stockings above them, and it gets slimmer toward the roof
        Supplier<Block> brick = () -> Blocks.BRICKS;
        for (int v = -4; v <= 0; v++) {
            for (int y = 0; y <= 3; y++) p.put(7, v, y, brick);
            for (int y = 0; y <= 3; y++) p.put(6, v, y, brick);
            p.put(5, v, 0, brick);
        }
        for (int y = 4; y <= 13; y++) for (int v = -3; v <= -1; v++) if (y <= 5 || v == -2) p.put(6, v, y, y == 13 ? () -> Blocks.BRICK_WALL : brick);
        for (int v = -3; v <= -1; v += 2) p.put(6, v, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true).setValue(HorizontalDirectionalBlock.FACING, p.right.getOpposite()));
        for (int v = -4; v <= 0; v++) {
            GulchGrounds.garland(b, p.at(5, v, 3), p.right.getOpposite());
            if (v != -2) GulchGrounds.hang(b, p.at(5, v, 2), p.right.getOpposite(), v == -4 || v == -1 ? ModBlocks.RED_STOCKING : ModBlocks.GREEN_STOCKING);
        }
        GulchGrounds.wreath(b, p.at(5, -2, 5), p.right.getOpposite());
        p.open(6, -4, 4, LANTERN);
        p.open(6, 0, 4, LANTERN);
        for (int v = -3; v <= -1; v += 2) h.keep(3, v, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
        p.open(3, -2, 1, Plan.counter(SLAB));
        p.open(3, -2, 2, CocoaValley.mugs(b, true));
        // the bar: a counter down the left side, casks and bottles behind it
        for (int v = -2; v <= 4; v++) {
            h.keep(-4, v, 1, v == 4 || v == -2 ? Brush.pillar(LOG, Direction.Axis.Y) : Plan.counter(SLAB));
            h.keep(-5, v, 1, Brush.AIR);
            h.keep(-6, v, 1, v == 4 ? facing(Blocks.SMOKER, p.right) : Clutter.barrel(p.right));
            p.put(-6, v, 2, v % 2 == 0 ? Clutter.barrel(p.right) : Blocks.BOOKSHELF.defaultBlockState());
            if (v % 2 != 0) h.keep(-3, v, 1, Brush.stairs(SEAT, p.right, false));
        }
        p.open(-4, 0, 2, Blocks.BREWING_STAND);
        for (int v : new int[] {-1, 2, 3}) p.open(-4, v, 2, CocoaValley.mugs(b, b.chance(0.6)));
        p.open(-4, 1, 2, Plan.candles(3));
        b.stock(p.at(-6, 0, 1), "gulch_saloon");
        for (int v = -3; v <= 4; v += 3) GulchGrounds.lamp(b, p.at(-5, v + 1, 3));
        GulchGrounds.lamp(b, p.at(1, -4, 3));
        // the piano, and the lid nobody dares to open
        for (int u = -1; u <= 1; u++) {
            h.keep(u, -5, 1, Blocks.NOTE_BLOCK.defaultBlockState());
            p.open(u, -5, 2, Plan.slab(SLAB, false));
        }
        h.keep(0, -4, 1, Brush.stairs(SEAT, p.ahead, false));
        Clutter.plaque(b, p.at(2, -5, 2), p.ahead, "gulch.piano");
        // long tables with benches, bread and candles
        for (int v : new int[] {-1, 3}) for (int u = 0; u <= 1; u++) {
            int at = v == 3 ? u + 1 : u;
            h.keep(at, v, 1, Plan.table(() -> Blocks.SPRUCE_STAIRS, u == 0 ? p.right : p.right.getOpposite()));
            h.keep(at, v - 1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
            h.keep(at, v + 1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
            p.open(at, v, 2, u == 0 ? Plan.candles(b.in(2, 4)) : b.chance(0.5) ? CocoaValley.mugs(b, true) : Blocks.CAKE.defaultBlockState().setValue(net.minecraft.world.level.block.CakeBlock.BITES, b.in(0, 3)));
        }
        DyeColor[] rug = {DyeColor.RED, DyeColor.YELLOW, DyeColor.BROWN};
        for (int u = -2; u <= -1; u++) for (int v = 1; v <= 4; v++) p.open(u, v, 1, Blocks.CARPET.pick(rug[Math.floorMod(u + v / 2, 3)]));
        for (int u = 4; u <= 5; u++) for (int v = -3; v <= -1; v++) p.open(u, v, 1, Blocks.CARPET.pick(rug[Math.floorMod(u + v, 3)]));
        GulchGrounds.tree(p, 5, 4, 1, 6, 1.5, 3);
        for (int[] w : new int[][] {{-3, 5, 2}, {1, 5, 6}, {5, 5, 6}, {-3, 5, 6}}) GulchGrounds.wreath(b, p.at(w[0], w[1], w[2]), p.ahead.getOpposite());
        // up on the gallery: a bed for whoever cannot find the way home
        GulchGrounds.bed(h, -6, 1, 5, p.ahead, DyeColor.RED);
        GulchGrounds.bed(h, -6, -2, 5, p.ahead.getOpposite(), DyeColor.GREEN);
        p.open(-6, 0, 5, Clutter.barrel(Direction.UP));
        p.open(-6, 0, 6, Plan.candles(2));
        p.open(-6, 4, 5, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, p.right));
        b.stock(p.at(-6, 4, 5), "gulch_room");
        p.open(2, -5, 5, Clutter.barrel(Direction.UP));
        p.open(1, -5, 5, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        h.weather();
        GulchGrounds.resident(b, p.at(-5, 0, 1), VillagerProfession.BUTCHER);
        GulchGrounds.resident(b, p.at(2, 1, 1), VillagerProfession.NONE);
        board(p, 0, 6, 10, "saloon");
        board(p, -2, 6, 2, "saloon_rules");
        board(p, 2, 6, 2, "saloon_tonight");
        for (int u : new int[] {3, 5}) p.open(u, 7, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(4, 7, 1, Clutter.barrel(Direction.UP));
        p.open(4, 7, 2, CocoaValley.mugs(b, true));
        GulchGrounds.snowman(b, p.at(6, 9, 1), p.ahead);
    }

    // ------------------------------------------------------------------------- the bank
    /** Solid chocolate brick. The hole in its back wall was made from the inside, and nothing is missing but one thing. */
    private static void bank(Plan p, Brush b, Settlement.Site s) {
        House h = shop(p, -6, 6, -4, 6, 1, BRICKS).door(0, 6).windows(1.0);
        Town.terrace(p, -6, -8, 6, -5);
        face(p, -6, 6, 6, 1, 4, 2, BRICKS, Praline.WHITE);
        walk(p, -6, 6, 6, 0);
        for (int u = -6; u <= 6; u += 4) for (int y = 1; y <= 3; y++) p.put(u, 8, y, Praline.WHITE);
        // the counter with its bars
        for (int u = -5; u <= 5; u++) if (u != 5) {
            h.keep(u, 2, 1, Plan.counter(SLAB));
            if (u % 2 != 0) p.put(u, 2, 2, Blocks.IRON_BARS);
            p.put(u, 2, 3, Blocks.IRON_BARS);
        }
        h.keep(-3, 1, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        h.keep(2, 1, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(-4, 2, 2, Blocks.LANTERN);
        // the vault: thick walls, a door that weighs a ton, boxes full to the brim, and a cushion with a dent in it
        for (int u = -2; u <= 5; u++) for (int v = -3; v <= 0; v++) {
            boolean wall = u == -2 || v == 0;
            for (int y = 1; y <= 3; y++) if (wall) p.put(u, v, y, u == 0 && v == 0 && y < 3 ? Brush.AIR : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            else h.keep(u, v, y, Brush.AIR);
        }
        p.put(-1, 0, 2, facing(Blocks.IRON_TRAPDOOR, p.ahead));
        for (int y = 1; y <= 2; y++) p.put(1, 1, y, facing(Blocks.IRON_TRAPDOOR, p.right.getOpposite()).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        for (int v = -3; v <= -1; v++) {
            p.put(5, v, 1, Clutter.barrel(p.right.getOpposite()));
            p.put(5, v, 2, Clutter.barrel(p.right.getOpposite()));
            b.stock(p.at(5, v, 1), "gulch_bank");
        }
        p.put(-1, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-1, -3, 1), "gulch_bank");
        p.put(2, -2, 1, Praline.WHITE);
        p.put(2, -2, 2, Blocks.CARPET.pick(DyeColor.RED));
        for (int u = 1; u <= 3; u += 2) p.put(u, -2, 1, FENCE);
        Clutter.plaque(b, p.at(3, -1, 2), p.ahead.getOpposite(), "gulch.dolores");
        // and out she went
        for (int u = -1; u <= 5; u++) for (int y = 1; y <= 4; y++) if (Math.hypot(u - 2, y - 2.3) < 2.2 + (b.chance(0.3) ? 0.5 : 0)) p.clear(u, -4, y);
        for (int u = -2; u <= 6; u++) for (int y = 1; y <= 4; y++) p.clear(u, -5, y);
        for (int k = 0; k < 30; k++) {
            int far = 1 + (int) (3.4 * Math.pow(b.random().nextDouble(), 1.4)), u = 2 + b.in(-1 - far, 1 + far);
            if (!b.isOpen(p.at(u, -4 - far, 1)) || b.isOpen(p.at(u, -4 - far, 0))) continue;
            p.put(u, -4 - far, 1, switch (b.in(0, 5)) {
                case 0, 1 -> BRICKS.get().defaultBlockState();
                case 2 -> ModBlocks.CRACKED_CHOCOLATE_BRICKS.get().defaultBlockState();
                case 3 -> SweetBlocks.CHOCOLATE_PEBBLES.get().defaultBlockState();
                default -> Brush.AIR;
            });
        }
        for (int u = -3; u <= 7; u += 2) p.open(u, -8, 1, FENCE);
        Clutter.sign(b, p.at(-2, -6, 1), p.ahead.getOpposite(), "gulch.evidence");
        // a light that burns here every night, under the lowest of her holes
        p.put(6, -7, 1, Praline.WHITE);
        p.put(6, -7, 2, FENCE);
        p.put(6, -7, 3, FENCE);
        p.put(6, -7, 4, LANTERN);
        p.open(5, -7, 1, Plan.candles(4));
        p.open(6, -6, 1, Plan.candles(3));
        Clutter.sign(b, p.at(4, -7, 1), p.ahead.getOpposite(), "gulch.light");
        h.furnish(House.Room.OFFICE, 0, -5, -3, -3, 1, "gulch_office").furnish(House.Room.PARLOUR, 0, -5, 3, 5, 5, null).weather();
        board(p, 0, 6, 6, "bank");
        board(p, -2, 6, 2, "bank_hours");
        board(p, 2, 6, 2, "bank_calm");
    }

    /** One round hole above the other up the cliff, wherever she rested on the way. On the shelf half way up they had lunch. */
    private static void trail(Plan p, Brush b, Settlement.Site s) {
        BlockPos shelf = null;
        int last = 0;
        for (int k = 0; k < 8; k++) {
            int y = 4 + k * 6, u = 99, v = 0, best = -1;
            for (int t = Math.max(-5, last - 5); t <= Math.min(5, last + 5); t++) {                                 // where the wall is sheer, near the hole below
                int w = 6, sheer = 0;
                while (w > -15 && !Praline.rock(p.get(t, w, y))) w--;
                if (w == -15) continue;
                for (int dy = -2; dy <= 3; dy++) if (!Praline.rock(p.get(t, w + 1, y + dy)) && Praline.rock(p.get(t, w - 1, y + dy))) sheer++;
                if (sheer * 3 - Math.abs(t - last) > best) {
                    best = sheer * 3 - Math.abs(t - last);
                    u = t;
                    v = w;
                }
            }
            if (u == 99) break;
            last = u;
            for (int du = -3; du <= 3; du++) for (int dv = -4; dv <= 1; dv++) for (int dy = -3; dy <= 3; dy++) {
                BlockPos q = p.at(u + du, v + dv, y + dy);
                if (Math.sqrt(du * du + dv * dv * 0.6 + dy * dy) < 2.5 && (Praline.rock(b.get(q)) || b.get(q).is(Blocks.SNOW))) b.force(q, Brush.AIR);
            }
            for (int c = 0; c < 6; c++) {                                                                  // the crumbs lie below it
                BlockPos q = p.at(u + b.in(-2, 2), v + b.in(1, 3), 0);
                int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                if (g != Settlement.NONE && b.isOpen(q.atY(g + 1)) && Praline.rock(b.get(q.atY(g)))) b.force(q.atY(g + 1), b.chance(0.4) ? Praline.FUDGE : Praline.MILK);
            }
            if (b.chance(0.5)) Praline.vein(b, p.at(u, v - 3, y), 1.4);
        }
        for (int v = 2; v >= -13 && shelf == null; v--) {
            BlockPos q = p.at(3, v, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE), next = b.ground(p.at(3, v - 2, 0).getX(), p.at(3, v - 2, 0).getZ(), Settlement.NONE);
            if (g > p.o.getY() + 12 && g < p.o.getY() + 28 && Math.abs(next - g) < 2) shelf = q.relative(p.ahead, -1).atY(g);
        }
        if (shelf == null) return;
        Plan q = new Plan(b.moved(shelf), shelf, p.ahead);
        Praline.level(q, -3, -1, 3, 1);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if ((u + v) % 2 == 0 || b.chance(0.7)) q.open(u, v, 1, Blocks.CARPET.pick((u + v) % 2 == 0 ? DyeColor.RED : DyeColor.YELLOW));
        q.put(0, 0, 1, Clutter.barrel(Direction.UP));
        b.stock(q.at(0, 0, 1), "posse_lunch");
        q.open(0, 0, 2, CocoaValley.mugs(b, false));
        q.open(-3, 0, 1, FENCE);
        q.open(-3, 0, 2, LANTERN);
        Clutter.sign(b, q.at(2, 1, 1), p.ahead, "gulch.lunch");
    }

    // ------------------------------------------------------------------------- the sheriff
    private static void sheriff(Plan p, Brush b, Settlement.Site s) {
        Supplier<Block> boards = () -> Blocks.SPRUCE_PLANKS;
        House h = shop(p, -6, 6, -4, 6, 1, boards).door(-2, 6).hearth(-6, 1, true).windows(1.0);
        face(p, -6, 6, 6, 1, 3, 3, boards, PLANKS);
        walk(p, -6, 6, 6, -2);
        // two cells with a view of the desk; the key hangs inside the first one
        for (int v = -3; v <= 5; v++) for (int y = 1; y <= 3; y++) p.put(1, v, y, v == 1 ? Praline.MILK.get() : Blocks.IRON_BARS);
        for (int u = 2; u <= 5; u++) for (int y = 1; y <= 3; y++) p.put(u, 1, y, Praline.MILK);
        for (int v : new int[] {-1, 3}) {
            boolean ajar = v == 3;
            BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, p.right).setValue(net.minecraft.world.level.block.DoorBlock.OPEN, ajar);
            p.put(1, v, 1, door);
            p.put(1, v, 2, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            BlockState bed = Blocks.BED.pick(DyeColor.LIGHT_GRAY).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right);
            h.keep(4, v == 3 ? 5 : -3, 1, bed);
            h.keep(5, v == 3 ? 5 : -3, 1, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            h.keep(5, v, 1, Blocks.CAULDRON.defaultBlockState());
        }
        Clutter.plaque(b, p.at(3, 2, 2), p.ahead, "gulch.cell_1");
        Clutter.plaque(b, p.at(3, 0, 2), p.ahead.getOpposite(), "gulch.cell_2");
        // the desk, with boots marks on it
        for (int v = -1; v <= 0; v++) h.keep(-2, v, 1, Plan.counter(SLAB));
        h.keep(-3, 0, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));
        p.open(-2, -1, 2, Plan.candles(2));
        p.open(-2, 0, 2, CocoaValley.mugs(b, false));
        h.keep(-1, -3, 1, Blocks.FLETCHING_TABLE.defaultBlockState());
        GulchGrounds.resident(b, p.at(-3, 3, 1), VillagerProfession.FLETCHER);
        h.furnish(House.Room.OFFICE, 0, -5, -3, 0, 5, "gulch_office").weather();
        board(p, 0, 6, 6, "sheriff");
        board(p, 0, 6, 2, "wanted");
        board(p, 3, 6, 2, "deputy");
        p.open(4, 7, 1, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(5, 7, 1, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- the dentist
    private static void dentist(Plan p, Brush b, Settlement.Site s) {
        Supplier<Block> boards = () -> Blocks.BIRCH_PLANKS;
        House h = shop(p, -5, 5, -4, 6, 1, boards).door(3, 6).hearth(5, -1, true).windows(1.0);
        face(p, -5, 5, 6, 1, 4, 0, boards, null);
        walk(p, -5, 5, 6, 3);
        emblem(p, 0, 7, 5, () -> Blocks.CALCITE, "CC.CC", "CCCCC", ".CCC.", ".C.C.");
        // the chair, the lamp over it, the bucket, and the drill, which is a grindstone
        for (int u = -4; u <= -1; u++) for (int v = -3; v <= 0; v++) p.put(u, v, 0, (u + v) % 2 == 0 ? Blocks.CALCITE : Blocks.POLISHED_DEEPSLATE);
        h.keep(-3, -1, 1, Brush.stairs(() -> Blocks.QUARTZ_STAIRS, p.ahead.getOpposite(), false));
        h.keep(-3, -2, 1, Blocks.QUARTZ_BLOCK.defaultBlockState());
        h.keep(-3, 0, 1, Plan.slab(() -> Blocks.QUARTZ_SLAB, false));
        h.keep(-2, -1, 1, Blocks.CAULDRON.defaultBlockState());
        h.keep(-4, -1, 1, facing(Blocks.GRINDSTONE, p.ahead));
        h.keep(-4, -3, 1, Blocks.BONE_BLOCK.defaultBlockState());
        h.keep(-3, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-3, -3, 1), "gulch_dentist");
        GulchGrounds.lamp(b, p.at(-3, -1, 3));
        Clutter.plaque(b, p.at(-1, -3, 2), p.ahead, "gulch.chair");
        for (int v = 2; v <= 4; v++) h.keep(-4, v, 1, Brush.stairs(SEAT, p.right.getOpposite(), false));            // the waiting room; you can hear everything
        Clutter.plaque(b, p.at(-1, 5, 2), p.ahead.getOpposite(), "gulch.waiting");
        h.keep(1, -3, 1, Blocks.BREWING_STAND.defaultBlockState());
        GulchGrounds.bed(h, 3, -3, 1, p.right, DyeColor.LIGHT_GRAY);
        GulchGrounds.resident(b, p.at(-1, 1, 1), VillagerProfession.CLERIC);
        h.furnish(House.Room.STUDY, 0, 0, -3, 4, 4, null).weather();
        board(p, 0, 6, 2, "dentist");
        board(p, -3, 6, 2, "dentist_price");
    }

    /** Where teeth are laid to rest that have been lost to toffee. */
    private static void toothYard(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6, q -> gatepost(s, q));
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            if (gatepost(s, p.at(u, v, 0))) continue;
            boolean rim = Math.max(Math.abs(u), Math.abs(v)) == 6;
            if (rim && !(v == 6 && Math.abs(u) <= 1)) p.put(u, v, 1, FENCE);
            else if (u == 0) p.put(u, v, 0, b.chance(0.7) ? Blocks.DIRT_PATH : Blocks.GRAVEL);
        }
        for (int u = -1; u <= 1; u += 2) for (int y = 1; y <= 3; y++) p.put(u, 6, y, Brush.pillar(LOG, Direction.Axis.Y));
        for (int u = -2; u <= 2; u++) p.put(u, 6, 4, Plan.slab(SLAB, false));
        Clutter.plaque(b, p.at(1, 7, 2), p.ahead, "gulch.yard");
        int sign = 1;
        for (int v = 3; v >= -4; v -= 2) for (int u : new int[] {-4, -2, 2, 4}) {
            if (b.chance(0.12)) continue;
            p.put(u, v, 1, b.chance(0.55) ? Plan.slab(() -> Blocks.QUARTZ_SLAB, false) : Blocks.DIORITE_WALL.defaultBlockState());      // a very small stone for a very small tooth
            if (sign <= 6 && b.chance(0.5)) {
                p.clear(u, v, 1);
                Clutter.sign(b, p.at(u, v, 1), p.ahead, "gulch.tooth_" + sign++);
            } else if (b.chance(0.25)) p.open(u, v - 1, 1, Plan.candles(1));
        }
        p.put(0, -4, 1, Blocks.CALCITE);
        p.put(0, -4, 2, Blocks.CALCITE);
        p.put(0, -4, 3, Plan.slab(() -> Blocks.QUARTZ_SLAB, false));
        Clutter.plaque(b, p.at(0, -3, 2), p.ahead, "gulch.wisdom");
    }

    // ------------------------------------------------------------------------- the assayer
    private static void assay(Plan p, Brush b, Settlement.Site s) {
        Supplier<Block> boards = () -> Blocks.OAK_PLANKS;
        House h = shop(p, -5, 5, -4, 6, 1, boards).door(-3, 6).hearth(-5, -1, true).windows(1.0);
        face(p, -5, 5, 6, 1, 3, 1, boards, null);
        walk(p, -5, 5, 6, -3);
        emblem(p, 1, 7, 6, SweetBlocks.GOLDEN_TRUFFLE_ORE, ".OO.", "OOOO");
        // the scales and what has been weighed: a wall with a piece of every rock in the canyon
        counter(p, h, -2, 3, 2);
        p.open(-1, 2, 2, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        p.open(1, 2, 2, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE);
        p.open(3, 2, 2, Plan.candles(3));
        List<Block> rocks = List.of(Praline.FUDGE.get(), Praline.MILK.get(), Praline.BUTTERSCOTCH.get(), Praline.WHITE.get(), Praline.ALMOND.get(), SweetBlocks.GOLDEN_TRUFFLE_ORE.get());
        for (int k = 0; k < 6; k++) {
            int u = -1 + k % 3 * 2;
            p.put(u, -3, 1 + k / 3 * 2, rocks.get(k));
            h.keep(u, -3, 1, p.get(u, -3, 1));
            p.put(u, -3, 2, k < 3 ? Plan.slab(SLAB, true) : p.get(u, -3, 2));
            if (u < 3) p.put(u + 1, -3, 1, Brush.pillar(LOG, Direction.Axis.Y));
        }
        h.keep(4, 0, 1, facing(Blocks.BLAST_FURNACE, p.right.getOpposite()));
        h.keep(4, 1, 1, Blocks.SMITHING_TABLE.defaultBlockState());
        h.keep(4, -1, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(4, -1, 1), "gulch_assay");
        Clutter.plaque(b, p.at(4, 5, 2), p.ahead.getOpposite(), "gulch.assay_dolores");
        GulchGrounds.bed(h, -4, 3, 1, p.ahead, DyeColor.BROWN);
        GulchGrounds.resident(b, p.at(1, 0, 1), VillagerProfession.ARMORER);
        h.furnish(House.Room.STUDY, 0, -4, -3, 3, 5, null).weather();
        board(p, 0, 6, 2, "assay");
        board(p, 3, 6, 2, "assay_bite");
    }

    // ------------------------------------------------------------------------- toward the river
    private static void store(Plan at, Brush b, Settlement.Site s) {
        Plan p = turned(at);
        Supplier<Block> boards = () -> Blocks.ACACIA_PLANKS;
        House h = shop(p, -6, 6, -4, 5, 1, boards).door(0, 5).windows(1.0);
        face(p, -6, 6, 5, 1, 4, 3, boards, () -> Blocks.BIRCH_PLANKS);
        walk(p, -6, 6, 5, 0);
        counter(p, h, -4, 1, -1);
        p.open(-3, -1, 2, b.chance(0.5) ? ModBlocks.PORCELAIN_ANGEL.get().looking(p.ahead) : CocoaValley.mugs(b, true));
        p.open(-1, -1, 2, Blocks.LANTERN);
        for (int u = -5; u <= 5; u++) if (u != 3) {                                                          // shelves up to the ceiling
            h.keep(u, -3, 1, b.any(Clutter.barrel(p.ahead), Clutter.crate(), Clutter.barrel(p.ahead)));
            p.put(u, -3, 2, b.any(Clutter.barrel(p.ahead), Blocks.BOOKSHELF.defaultBlockState(), Clutter.crate(), PipeWorks.gift(b.random())));
            if (b.chance(0.5)) p.put(u, -3, 3, b.any(Clutter.crate(), Blocks.HAY_BLOCK.defaultBlockState()));
        }
        b.stock(p.at(-4, -3, 1), "gulch_store");
        b.stock(p.at(4, -3, 1), "gulch_store");
        GulchGrounds.bed(h, 4, 3, 1, p.right, DyeColor.GREEN);
        h.keep(5, 0, 1, Blocks.LOOM.defaultBlockState());
        GulchGrounds.resident(b, p.at(-1, -2, 1), VillagerProfession.SHEPHERD);
        h.furnish(House.Room.STORE, 0, -5, 1, 5, 4, null).weather();
        board(p, 0, 5, 6, "store");
        board(p, -2, 5, 2, "store_prices");
        board(p, 2, 5, 2, "store_credit");
        Clutter.goods(b, p.at(-5, 6, 1), 3);
        p.open(4, 6, 1, Clutter.crate());
    }

    /** Four stalls and a llama. He was the law while everybody was away, and sees no reason to stop. */
    private static void livery(Plan at, Brush b, Settlement.Site s) {
        Plan p = turned(at);
        Town.terrace(p, -7, -6, 7, 7);
        Supplier<Block> boards = () -> Blocks.SPRUCE_PLANKS;
        House h = new House(p, style(boards)).iced().lived().low().wing(-6, -5, 6, 4, 1, false, false).raise();
        face(p, -6, 6, 4, 1, 4, 2, boards, null);
        for (int u = -2; u <= 2; u++) for (int y = 1; y <= 3; y++) p.clear(u, 4, y);                           // a door for wagons
        for (int u = -2; u <= 2; u++) p.put(u, 4, 4, Brush.pillar(BEAM, p.right.getAxis()));
        for (int u = -5; u <= 5; u++) for (int v = -4; v <= 3; v++) p.put(u, v, 0, b.chance(0.35) ? Blocks.HAY_BLOCK : Blocks.PACKED_MUD);
        for (int side = -1; side <= 1; side += 2) for (int v = -4; v <= 3; v++) {
            if (v == 0) for (int u = 3; u <= 5; u++) p.put(side * u, v, 1, FENCE);
            else p.put(side * 3, v, 1, v == -2 || v == 2 ? facing(Blocks.DARK_OAK_FENCE_GATE, p.right).setValue(net.minecraft.world.level.block.FenceGateBlock.OPEN, b.chance(0.8)) : FENCE.get().defaultBlockState());
            if (v == -4 || v == 3) p.put(side * 5, v, 1, Blocks.HAY_BLOCK);
            if (v == -1) p.put(side * 5, v, 1, Blocks.CAULDRON);
        }
        for (int v = -4; v <= 3; v += 4) p.put(3, v, 2, FENCE);
        GulchGrounds.lamp(b, p.at(0, 0, 4));
        Clutter.goods(b, p.at(0, -3, 1), 3);
        p.open(1, -4, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(1, -4, 1), "gulch_store");
        emblem(p, 0, 5, 5, () -> Blocks.POLISHED_ANDESITE, "A.A", "A.A", "AAA");
        Clutter.plaque(b, p.at(4, 5, 2), p.ahead, "gulch.livery");
        Clutter.plaque(b, p.at(-4, 5, 2), p.ahead, "gulch.livery_deputy");
        BlockPos stall = p.at(-1, 1, 1);
        if (b.isOpen(stall) && b.reach(stall)) {
            Llama deputy = EntityTypes.LLAMA.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
            if (deputy != null) {
                deputy.snapTo(stall.getX() + 0.5, stall.getY(), stall.getZ() + 0.5, p.ahead.toYRot(), 0);
                deputy.finalizeSpawn(b.level(), b.level().getCurrentDifficultyAt(stall), EntitySpawnReason.STRUCTURE, null);
                deputy.setAge(0);
                deputy.setCustomName(Component.translatable("entity.frostbound.deputy"));
                deputy.setPersistenceRequired();
                b.level().addFreshEntityWithPassengers(deputy);
            }
        }
        h.weather();
    }

    private static void printer(Plan at, Brush b, Settlement.Site s) {
        Plan p = turned(at);
        Supplier<Block> boards = () -> Blocks.PALE_OAK_PLANKS;
        House h = shop(p, -5, 5, -4, 5, 1, boards).door(2, 5).hearth(-5, 0, true).windows(1.0);
        face(p, -5, 5, 5, 1, 3, 1, boards, PLANKS);
        walk(p, -5, 5, 5, 2);
        // the press: a frame, a screw, a bed with the last page still in it
        for (int u = -3; u <= -1; u += 2) for (int y = 1; y <= 3; y++) h.keep(u, -2, y, Brush.pillar(BEAM, Direction.Axis.Y));
        h.keep(-2, -2, 3, Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.DOWN));
        h.keep(-2, -2, 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        p.put(-2, -2, 2, Blocks.CARPET.pick(DyeColor.WHITE));
        h.keep(-2, -1, 1, Plan.counter(SLAB));
        Clutter.lectern(b, p.at(2, -1, 1), p.ahead, "gulch_gazette");
        h.keep(2, -1, 1, p.get(2, -1, 1));
        for (int u = 0; u <= 4; u += 2) h.keep(u, -3, 1, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState());
        for (int v = 0; v <= 2; v++) h.keep(4, v, 1, v == 1 ? Clutter.barrel(Direction.UP) : Blocks.BOOKSHELF.defaultBlockState());
        b.stock(p.at(4, 1, 1), "gulch_office");
        Clutter.plaque(b, p.at(0, -3, 3), p.ahead, "gulch.letters");
        GulchGrounds.bed(h, -4, 3, 1, p.ahead, DyeColor.RED);
        GulchGrounds.resident(b, p.at(2, 1, 1), VillagerProfession.LIBRARIAN);
        h.furnish(House.Room.STUDY, 0, -4, -3, 4, 4, null).weather();
        board(p, 0, 5, 6, "gazette");
        board(p, -1, 5, 2, "gazette_late");
    }

    /** Beds by the week, baths by the bucket. */
    private static void rooms(Plan at, Brush b, Settlement.Site s) {
        Plan p = turned(at);
        Supplier<Block> boards = () -> Blocks.STRIPPED_SPRUCE_WOOD;
        House h = shop(p, -6, 6, -4, 5, 2, boards).door(0, 5).hearth(-6, 1, true).ladder(6, -1, 0).windows(1.0);
        face(p, -6, 6, 5, 2, 2, 0, boards, PLANKS);
        walk(p, -6, 6, 5, 0);
        for (int u = 2; u <= 4; u++) for (int v = -3; v <= -1; v++) p.put(u, v, 0, Blocks.CALCITE);
        h.keep(3, -2, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        h.keep(2, -3, 1, Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState());
        Clutter.plaque(b, p.at(3, -3, 2), p.ahead, "gulch.bath");
        h.furnish(House.Room.PARLOUR, 0, -5, -3, 1, 4, null).furnish(House.Room.BUNKS, 1, -5, -3, 5, 4, "gulch_room").furnish(House.Room.KITCHEN, 0, 2, 0, 5, 4, null).weather();
        GulchGrounds.resident(b, p.at(0, 2, 1), VillagerProfession.BUTCHER);
        GulchGrounds.resident(b, p.at(0, 0, 5), VillagerProfession.NONE);
        board(p, 0, 5, 9, "rooms");
        board(p, 2, 5, 2, "rooms_rules");
    }

    /** The town drinks caramel, or rather it used to until the dentist put a stop to it. */
    private static void tower(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -4, -4, 4, 4);
        for (int u = -2; u <= 2; u += 4) for (int v = -2; v <= 2; v += 4) for (int y = 1; y <= 7; y++) p.put(u, v, y, Brush.pillar(LOG, Direction.Axis.Y));
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            double d = Math.hypot(u, v);
            if (d > 3.7) continue;
            p.put(u, v, 8, PLANKS);
            for (int y = 9; y <= 12; y++) if (d > 2.7) p.put(u, v, y, y == 10 ? Praline.MILK.get().defaultBlockState() : Brush.pillar(BEAM, Direction.Axis.Y)); else p.put(u, v, y, y < 12 ? PipeWorks.caramel() : Brush.AIR);
            int roof = 13 + (d < 1.2 ? 2 : d < 2.4 ? 1 : 0);
            for (int y = 13; y <= roof; y++) p.put(u, v, y, y == roof ? Plan.slab(SLAB, false) : PLANKS.get().defaultBlockState());
            b.snow(p.at(u, v, roof));
        }
        for (int side = -1; side <= 1; side += 2) for (int k = -1; k <= 1; k++) {
            p.put(k, side * 2, 5, Brush.pillar(LOG, p.right.getAxis()));
            p.put(side * 2, k, 5, Brush.pillar(LOG, p.ahead.getAxis()));
        }
        for (int y = 1; y <= 7; y++) {                                                                     // the spout comes down in the middle
            p.put(0, 0, y, y == 1 ? Blocks.CAULDRON.defaultBlockState() : y < 5 ? Brush.AIR : PipeWorks.copper());
            p.put(2, 1, y, y == 5 ? p.get(2, 1, y) : Blocks.AIR.defaultBlockState());
        }
        Clutter.sign(b, p.at(1, -3, 1), p.ahead.getOpposite(), "gulch.tower");
        p.open(-3, 0, 1, Clutter.barrel(Direction.UP));
    }

    /** A platform, a bench, a clock and a bell. All that is missing is a railway. */
    private static void depot(Plan at, Brush b, Settlement.Site s) {
        Plan p = turned(at);
        Town.terrace(p, -6, -4, 6, 6, q -> gatepost(s, q));
        for (int u = -6; u <= 6; u++) for (int v = -1; v <= 3; v++) {
            p.put(u, v, 1, v == 3 || Math.abs(u) == 6 ? Brush.pillar(LOG, v == 3 ? p.right.getAxis() : p.ahead.getAxis()) : Blocks.SPRUCE_PLANKS.defaultBlockState());
            boolean post = (v == -1 || v == 2) && Math.floorMod(u, 5) == 0;
            if (post) for (int y = 2; y <= 4; y++) p.put(u, v, y, FENCE);
            if (v <= 2) {
                p.put(u, v, 5, v == 2 ? Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false) : Plan.slab(() -> Blocks.SPRUCE_SLAB, true));
                if (b.chance(0.8)) b.snow(p.at(u, v, 5));
            }
        }
        for (int u = -7; u <= 7; u += 14) p.open(u, 1, 1, Brush.stairs(SEAT, u < 0 ? p.right : p.right.getOpposite(), false));
        for (int u = -6; u <= 6; u++) for (int v = 4; v <= 5; v++) p.put(u, v, 0, Blocks.GRAVEL);                      // the bed is ready, and has been for six years
        for (int u : new int[] {-3, -2, 2, 3}) p.open(u, -1, 2, Brush.stairs(SEAT, p.ahead.getOpposite(), false));
        p.open(4, 0, 2, Clutter.crate());
        p.open(-4, 0, 2, Clutter.barrel(Direction.UP));
        b.stock(p.at(-4, 0, 2), "stagecoach");
        for (int u = -4; u <= 4; u += 4) {
            p.put(u, 1, 5, PLANKS);
            GulchGrounds.lamp(b, p.at(u, 1, 4));
        }
        Clutter.sign(b, p.at(1, 2, 2), p.ahead, "gulch.depot");
        Clutter.sign(b, p.at(-1, 2, 2), p.ahead, "gulch.depot_delay");
    }

    /** Abel Almond's own: the hole the town grew round. */
    private static void firstShaft(Plan p, Brush b, Settlement.Site s) {
        Praline.dig(p, 1, "gulch.first");
        Clutter.sign(b, p.at(4, 4, 1), p.ahead, "gulch.abel");
    }

    /** Washing the river for whatever the river has washed out. */
    private static void sluice(Plan p, Brush b, Settlement.Site s) {
        for (int u = -4; u <= 4; u++) {
            int y = u < -1 ? 3 : u < 2 ? 2 : 1;
            BlockPos q = p.at(u, 0, 0);
            if (b.ground(q.getX(), q.getZ(), Settlement.NONE) > p.o.getY() + 1) continue;
            for (int v = -1; v <= 1; v++) p.open(u, v, y, v == 0 ? Brush.pillar(LOG, p.right.getAxis()) : facing(Blocks.DARK_OAK_TRAPDOOR, v > 0 ? p.ahead : p.ahead.getOpposite()).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
            if (Math.floorMod(u, 3) == 0) for (int h = y - 1; h > -5 && b.isOpen(p.at(u, 0, h)); h--) p.put(u, 0, h, FENCE);
        }
        p.open(5, -1, 1, Clutter.barrel(Direction.UP));
        p.open(-4, -3, 1, Blocks.CAULDRON);
        Clutter.sign(b, p.at(2, -3, 1), p.ahead.getOpposite(), "praline.sluice_" + b.in(1, 2));
    }
}

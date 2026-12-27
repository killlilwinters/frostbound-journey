package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.FestiveLocomotive;
import dev.frostbound.sweet.GiftMinecart;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.sweet.SweetModule;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Halfway Station: house, platform, goods shed and signal box on one shelf, engine shed, water tower and coal on the other, and under the trestle train No. 7, which lay down in the snow with the
 * presents for a wedding. Nobody was on it. docs/spec/AM10_stories.md has the story. Where there is no station, a line-keeper has a hut.
 */
final class Halfway {
    private static final Supplier<Block> BEAM = Trestle.BEAM, PLANKS = Trestle.PLANKS, SEAT = Trestle.STAIRS, SLAB = Trestle.SLAB, LANTERN = Trestle.LANTERN, FENCE = () -> Blocks.SPRUCE_FENCE;

    private static final House.Style STYLE = new House.Style(Trestle::masonry, b -> Blocks.BRICKS.defaultBlockState(), () -> Blocks.STRIPPED_SPRUCE_LOG, PLANKS, SEAT, SLAB, FENCE,
        () -> Blocks.DEEPSLATE_TILE_STAIRS, () -> Blocks.DEEPSLATE_TILE_SLAB, () -> Blocks.DEEPSLATE_TILES, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.0);
    private static final House.Style TIMBER = new House.Style(Trestle::masonry, b -> Blocks.SPRUCE_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, PLANKS, SEAT, SLAB, FENCE,
        () -> Blocks.DEEPSLATE_TILE_STAIRS, () -> Blocks.DEEPSLATE_TILE_SLAB, () -> Blocks.DEEPSLATE_TILES, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.0);

    private Halfway() {}

    /** A part on a shelf. Its plan looks out over the valley; {@code track} is +1 where the rails lie to its right, -1 where they lie to its left. */
    private interface Part {
        void build(Plan p, Brush b, int track);
    }

    static void plan(List<Town.Lot> lots, Settlement.Site s) {
        shelf(lots, s, 1, 12, 8, 0, Halfway::house);
        shelf(lots, s, 1, -13, 7, 0, Halfway::goods);
        shelf(lots, s, 1, -25, 4, 3, Halfway::box);
        shelf(lots, s, 1, 27, 6, 0, Halfway::quarters);
        shelf(lots, s, -1, -13, 7, 0, Halfway::shed);
        shelf(lots, s, -1, 7, 3, 0, Halfway::water);
        shelf(lots, s, -1, 17, 5, 0, Halfway::coal);
        shelf(lots, s, -1, -29, 4, 0, Halfway::hut);
        shelf(lots, s, -1, 30, 4, 0, Halfway::lookout);
        lots.add(new Town.Lot(17, deepest(s, 17), 8, Halfway::wreck));
    }

    /** What stands at a crossing without a station: a hut on one side, a place to wave from on the other. */
    static void keeper(List<Town.Lot> lots, Settlement.Site s) {
        int side = (s.seed() & 1) == 0 ? 1 : -1, hand = (s.seed() & 2) == 0 ? 1 : -1;
        shelf(lots, s, side, hand * 10, 4, 0, Halfway::hut);
        shelf(lots, s, side, -hand * 8, 3, 0, Halfway::request);
        shelf(lots, s, -side, hand * 8, 3, 0, Halfway::water);
        shelf(lots, s, -side, -hand * 11, 4, 0, Halfway::lookout);
    }

    /** {@code out}: how many blocks nearer to the brink than the middle of the shelf. */
    private static void shelf(List<Town.Lot> lots, Settlement.Site s, int side, int u, int half, int out, Part part) {
        int cliff = Math.abs(Trestle.cliff(s, side, u)), edge = Math.abs(Trestle.edge(s, side, u));
        if (cliff > 82 || cliff - edge < 6 || edge < 7) return;                                           // the valley turns away here
        int v = side * ((cliff + edge) / 2 - out);
        boolean fixed = Math.abs(u) < 16;
        lots.add(new Town.Lot(u, v, half, (p, b, site) -> {
            if (Math.abs(p.o.getY() - site.heart().getY()) > 8) return;
            part.build(new Plan(b, p.o, side > 0 ? p.ahead.getOpposite() : p.ahead), b, side > 0 ? Integer.signum(u) : -Integer.signum(u));
        }, fixed));
    }

    // ------------------------------------------------------------------------- small things
    private static Direction right(Plan p, int way) {
        return way > 0 ? p.right : p.right.getOpposite();
    }

    private static BlockState seat(Direction back) {
        return Brush.stairs(SEAT, back, false);
    }

    private static BlockState rail(Direction along) {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, along.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
    }

    private static BlockState gift(Brush b) {
        return PipeWorks.gift(b.random());
    }

    /** The car nobody has ordered. */
    static void powder(Brush b, BlockPos at, double up, float yaw) {
        if (!b.reach(at)) return;
        MinecartTNT cart = EntityTypes.TNT_MINECART.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (cart == null) return;
        cart.setInitialPos(at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5);
        cart.setYRot(yaw);
        b.level().addFreshEntityWithPassengers(cart);
    }

    static GiftMinecart cart(Brush b, BlockPos at, double up, float yaw, String loot) {
        if (!b.reach(at)) return null;
        GiftMinecart cart = SweetModule.GIFT_MINECART_TYPE.get().create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (cart == null) return null;
        cart.setInitialPos(at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5);
        cart.setYRot(yaw);
        cart.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + loot)), b.random().nextLong());
        b.level().addFreshEntityWithPassengers(cart);
        return cart;
    }

    /** Level ground on a mountain does not stay there by itself: wherever its edge stands free, a wall of stone holds it, keyed into the rock further down. */
    private static void footing(Plan p, Brush b, int u0, int v0, int u1, int v1) {
        Town.terrace(p, u0, v0, u1, v1);
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (u != u0 && u != u1 && v != v0 && v != v1) continue;
            for (int y = 0; y > -9; y--) {
                boolean free = false;
                for (Direction d : Direction.Plane.HORIZONTAL) free |= Chasm.soft(b.get(p.at(u, v, y).relative(d)));
                if (!free || !Chasm.natural(p.get(u, v, y)) || y < -4 && b.chance(0.3)) break;
                p.put(u, v, y, Trestle.masonry(b));
            }
        }
    }

    /** Planks from the building to the track, and gravel in front of the doors. */
    private static void apron(Plan p, int u0, int v0, int u1, int v1, Supplier<? extends Block> of) {
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) for (int v = v0; v <= v1; v++) if (p.get(u, v, 0).canOcclude()) p.put(u, v, 0, of);
    }

    // ------------------------------------------------------------------------- the station house
    private static void house(Plan p, Brush b, int t) {
        footing(p, b, -8, -5, 8, 6);
        apron(p, -6, 4, 6, 6, () -> b.chance(0.7) ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
        House h = new House(p, STYLE).iced().lived().wing(-5, -4, 5, 2, 1).wing(-2, -4, 2, 4, 2).raise();
        h.door(t * 5, 0).door(0, 4).hearth(-t * 5, -1, true).ladder(-2, 2, 0).windows(1);
        // the waiting room: benches back to back, luggage that belongs to somebody, the counter with the book of the day
        for (int v = -2; v <= 0; v++) {
            p.open(t * 2, v, 1, seat(right(p, -t)));
            p.open(t, v, 1, seat(right(p, t)));
        }
        p.open(-t * 2, -3, 1, BEAM);
        for (int u = -t * 4; u != -t * 2; u += t) p.open(u, -3, 1, PLANKS);
        p.open(-t * 3, -3, 2, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, p.ahead));
        p.open(-t * 4, -3, 2, CocoaValley.mugs(b, true));
        Clutter.lectern(b, p.at(-t, -3, 1), p.ahead, "halfway_log");
        p.open(t * 4, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(t * 4, -3, 1), "station_luggage");
        p.open(t * 4, -3, 2, Clutter.crate());
        p.open(t * 3, -3, 1, gift(b));
        p.open(t * 4, -2, 1, Clutter.crate());
        for (int k = 0; k < 3; k++) p.open(t * (3 + k % 2), 1, 1 + k / 2, k == 1 ? Clutter.barrel(right(p, -t)) : CocoaValley.mugs(b, false));
        // where thirty-one children lay in front of the stove, and nobody has folded the blankets
        for (int k = 2; k <= 4; k++) for (int v = 0; v <= 1; v++) if (b.chance(0.8)) p.open(-t * k, v, 1, Blocks.CARPET.pick(b.any(DyeColor.RED, DyeColor.GREEN, DyeColor.YELLOW, DyeColor.BROWN)).defaultBlockState());
        p.open(-1, 3, 1, seat(p.right.getOpposite()));
        p.open(1, 3, 1, Blocks.POTTED_SPRUCE_SAPLING);
        Clutter.plaque(b, p.at(0, -3, 2), p.ahead, "halt.clock");
        Clutter.plaque(b, p.at(t * 2, -3, 2), p.ahead, "halt.children");
        b.hang(p.at(t * 3, -1, 3), 0, LANTERN);
        b.hang(p.at(-t * 3, -1, 3), 0, LANTERN);
        h.furnish(House.Room.OFFICE, 1, -2, -4, 2, 4, "station_office");
        Clutter.plaque(b, p.at(1, 5, 3), p.ahead, "halt.name");
        // the platform with its roof
        for (int v = -5; v <= 5; v++) for (int k = 6; k <= 9; k++) {
            p.put(t * k, v, 0, k == 9 ? Brush.pillar(BEAM, p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
            for (int y = 1; y <= 5; y++) if (k < 9 || y < 5) if (!p.get(t * k, v, y).isAir() && (Chasm.natural(p.get(t * k, v, y)) || Chasm.soft(p.get(t * k, v, y)))) p.clear(t * k, v, y);
            if (k > 6) p.put(t * k, v, 5, Plan.slab(() -> Blocks.DEEPSLATE_TILE_SLAB, false));
            else p.open(t * k, v, 5, Plan.slab(() -> Blocks.DEEPSLATE_TILE_SLAB, true));
        }
        for (int v = -5; v <= 5; v += 5) {
            for (int y = 1; y <= 4; y++) p.put(t * 8, v, y, y < 4 ? FENCE.get().defaultBlockState() : Brush.pillar(BEAM, p.ahead.getAxis()));
            p.open(t * 9, v, 4, Brush.stairs(SEAT, right(p, -t), true));
        }
        for (int v = -5; v <= 5; v++) {
            p.put(t * 8, v, 4, Brush.pillar(BEAM, p.ahead.getAxis()));
            p.open(t * 9, v, 4, CocoaValley.garland(right(p, t)));
        }
        for (int v = -3; v <= 3; v += 3) b.hang(p.at(t * 7, v, 4), 0, LANTERN);
        for (int v : new int[] {-3, -2, 2, 3}) p.open(t * 6, v, 1, seat(right(p, -t)));
        p.open(t * 7, -5, 1, Clutter.crate());
        p.open(t * 6, -5, 1, Clutter.barrel(Direction.UP));
        p.open(t * 6, -5, 2, gift(b));
        p.open(t * 6, 5, 1, gift(b));
        b.stock(p.at(t * 6, -5, 1), "station_luggage");
        Clutter.sign(b, p.at(t * 8, 4, 1), right(p, t), "halt.platform");
        Clutter.sign(b, p.at(t * 7, -4, 1), right(p, t), "halt.lost");
        h.weather();
        Clutter.snowman(p, -t * 7, 5, 1, p.ahead);
    }

    // ------------------------------------------------------------------------- goods
    private static void goods(Plan p, Brush b, int t) {
        footing(p, b, -8, -5, 8, 6);
        new House(p, TIMBER).iced().lived().shed(-4, -4, 4, 2).raise();
        for (int k = 0; k < 17; k++) {
            int u = b.in(-3, 3), v = b.in(-3, 1);
            if (v == 0 && u * t > 0) continue;
            if (b.chance(0.35)) Clutter.goods(b, p.at(u, v, 1), b.in(1, 2));
            else p.open(u, v, 1, b.chance(0.6) ? Clutter.crate() : gift(b));
        }
        p.open(-t * 3, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-t * 3, -3, 1), "station_luggage");
        for (int u = -3; u <= 3; u += 3) b.hang(p.at(u, -1, 3), 0, LANTERN);
        // a siding with one loaded cart; the points to the main line have been frozen since November
        for (int k = 0; k <= 8; k++) {
            p.put(t * k, 0, 0, Blocks.GRAVEL);
            for (int y = 1; y <= 2; y++) p.clear(t * k, 0, y);
            p.put(t * k, 0, 1, k == 8 ? Brush.pillar(BEAM, p.ahead.getAxis()) : rail(p.right));
        }
        p.put(t * 8, 0, 2, LANTERN);
        cart(b, p.at(t * 5, 0, 1), 0.0625, p.right.getAxis() == Direction.Axis.X ? 0 : 90, "gift_cart");
        Clutter.sign(b, p.at(t * 7, 2, 1), right(p, t), "halt.points");
        Clutter.crane(p, -t * 2, 4, 1, 6, 4);
        Clutter.sign(b, p.at(-t * 4, 4, 1), p.ahead, "halt.goods");
        PipeWorks.lamp(p, -t * 6, 4);
    }

    // ------------------------------------------------------------------------- the signal box
    /** On legs at the brink, with glass on all sides: from in here one sees both tunnels, and the levers stand in a row. */
    private static void box(Plan p, Brush b, int t) {
        for (int u = -3; u <= 3; u += 6) for (int v = -3; v <= 3; v += 6) {
            for (int y = 4; y > -14 && !Chasm.natural(p.get(u, v, y)); y--) p.put(u, v, y, Brush.pillar(BEAM, Direction.Axis.Y));
        }
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            for (int y = 1; y <= 10; y++) if (Math.abs(u) + Math.abs(v) < 6 || y > 4) if (!p.get(u, v, y).isAir() && !p.get(u, v, y).is(BEAM.get())) p.clear(u, v, y);
            boolean rim = Math.abs(u) == 3 || Math.abs(v) == 3, corner = Math.abs(u) == 3 && Math.abs(v) == 3;
            p.put(u, v, 5, rim ? Brush.pillar(BEAM, Math.abs(u) == 3 ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState());
            if (rim) {
                p.put(u, v, 6, corner ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y) : Blocks.BRICKS.defaultBlockState());
                for (int y = 7; y <= 8; y++) p.put(u, v, y, corner ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y) : Blocks.GLASS_PANE.defaultBlockState());
                p.put(u, v, 9, Brush.pillar(BEAM, Math.abs(u) == 3 ? p.ahead.getAxis() : p.right.getAxis()));
            }
        }
        for (int ring = 4; ring >= 0; ring--) for (int u = -ring; u <= ring; u++) for (int v = -ring; v <= ring; v++) {                 // a hipped roof
            if (Math.max(Math.abs(u), Math.abs(v)) != ring) continue;
            int y = 9 + 4 - ring;
            Direction in = Math.abs(u) == ring && Math.abs(u) >= Math.abs(v) ? right(p, -Integer.signum(u)) : v > 0 ? p.ahead.getOpposite() : p.ahead;
            p.put(u, v, y, ring == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Brush.stairs(() -> Blocks.DEEPSLATE_TILE_STAIRS, in, false));
        }
        p.put(0, 0, 14, SweetBlocks.STRIPED_RAIL_SIGNAL.get().defaultBlockState().setValue(dev.frostbound.sweet.RailSignalBlock.LAMP, false));
        p.put(0, 0, 15, SweetBlocks.STRIPED_RAIL_SIGNAL);
        // the way up, inside the frame
        p.put(-t * 2, -3, 6, Blocks.BRICKS);
        for (int y = 1; y <= 5; y++) {
            p.put(-t * 2, -3, y, Brush.pillar(BEAM, Direction.Axis.Y));
            p.put(-t * 2, -2, y, Plan.ladder(p.ahead));
        }
        // the levers look out over the valley
        for (int u = -2; u <= 2; u++) {
            p.put(u, 2, 6, u == 0 ? Brush.pillar(BEAM, p.right.getAxis()) : PLANKS.get().defaultBlockState());
            p.put(u, 2, 7, Blocks.LEVER.defaultBlockState().setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR).setValue(HorizontalDirectionalBlock.FACING, p.ahead).setValue(LeverBlock.POWERED, u == 1));
        }
        p.put(t * 2, -2, 6, Clutter.barrel(Direction.UP));
        b.stock(p.at(t * 2, -2, 6), "switch_house");
        p.put(t * 2, -2, 7, CocoaValley.mugs(b, true));
        p.put(0, 0, 6, seat(p.ahead.getOpposite()));
        p.put(t, -2, 6, Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(t * 2, 0, 6, Blocks.CARPET.pick(DyeColor.RED));
        p.put(t * 2, -1, 6, Blocks.CARPET.pick(DyeColor.RED));
        b.hang(p.at(0, -1, 10), 1, LANTERN);
        Clutter.plaque(b, p.at(0, -2, 7), p.ahead, "halt.amber");
        Clutter.sign(b, p.at(-t, -5, 1), p.ahead.getOpposite(), "halt.box");
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v += 6) if (b.chance(0.4)) b.icicle(p.at(u, v, 4), b.in(1, 2));
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) for (int y = 14; y >= 9; y--) if (!p.get(u, v, y).isAir()) {
            b.snow(p.at(u, v, y));
            break;
        }
    }

    // ------------------------------------------------------------------------- where the railway people live
    private static void quarters(Plan p, Brush b, int t) {
        footing(p, b, -6, -5, 6, 5);
        House h = new House(p, TIMBER).iced().lived().wing(-4, -4, 4, 1, 1).wing(-4, -4, 0, 3, 1).raise();
        h.door(-2, 3).hearth(4, -1, true).windows(0.9).furnish(House.Room.BUNKS, 0, 0, -4, 4, 1, "station_luggage").furnish(House.Room.KITCHEN, 0, -4, -4, -1, 3, null).weather();
        Clutter.woodpile(p, 3, 3, 1, () -> Blocks.SPRUCE_LOG);
        Clutter.plaque(b, p.at(-3, 4, 2), p.ahead, "halt.quarters");
        for (int u = 1; u <= 5; u += 4) for (int y = 1; y <= 3; y++) p.open(u, 5, y, FENCE);                // the washing, stiff as a board
        for (int u = 2; u <= 4; u++) {
            p.open(u, 5, 3, Brush.pillar(() -> Blocks.IRON_CHAIN, p.right.getAxis()));
            p.open(u, 5, 2, Blocks.WOOL.pick(b.any(DyeColor.RED, DyeColor.BROWN, DyeColor.GREEN)));
        }
        Clutter.snowman(p, -6, 5, 1, p.ahead);
    }

    // ------------------------------------------------------------------------- the engine shed
    private static void shed(Plan p, Brush b, int t) {
        footing(p, b, -8, -5, 8, 6);
        House h = new House(p, STYLE).iced().lived().wing(-5, -4, 5, 4, 2, true, false).raise();
        for (int v = -1; v <= 1; v++) for (int y = 1; y <= 4; y++) p.clear(t * 5, v, y);
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 4; y++) {                           // the gate, folded back
            p.put(t * 5, side * 2, y, Brush.pillar(BEAM, Direction.Axis.Y));
            p.open(t * 6, side * 2, y, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, right(p, t)).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        }
        for (int v = -2; v <= 2; v++) p.put(t * 5, v, 5, Brush.pillar(BEAM, p.ahead.getAxis()));
        h.windows(0.9);
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 3; v++) {                                      // one tall room: no floor half way up
            p.clear(u, v, 4);
            p.put(u, v, 0, (Math.abs(v) <= 1 ? Blocks.GRAVEL : b.chance(0.7) ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
        }
        for (int k = -3; k <= 9; k++) {
            p.put(t * k, 0, 0, Blocks.GRAVEL);
            p.clear(t * k, 0, 2);
            p.put(t * k, 0, 1, k == 9 || k == -3 ? Brush.pillar(BEAM, p.ahead.getAxis()) : rail(p.right));
        }
        p.put(-t * 4, -2, 1, Blocks.ANVIL);
        p.put(-t * 4, -3, 1, Blocks.SMITHING_TABLE);
        p.put(-t * 3, -3, 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(-t * 2, -3, 1, Blocks.COAL_BLOCK);
        p.put(-t, -3, 1, Blocks.COAL_BLOCK);
        p.put(-t * 2, -3, 2, Blocks.COAL_BLOCK);
        p.put(t * 2, -3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(t * 2, -3, 1), "engine_shed");
        p.put(t * 3, -3, 1, Clutter.crate());
        p.put(t * 3, -3, 2, Clutter.barrel(right(p, t)));
        for (int u = -2; u <= 3; u++) p.open(u, 3, 1, u % 2 == 0 ? Brush.pillar(BEAM, p.right.getAxis()) : Plan.counter(SLAB));     // the bench, with spare wheels
        p.open(0, 3, 2, Blocks.GRINDSTONE.defaultBlockState().setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR).setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.open(2, 3, 2, Blocks.LANTERN);
        p.open(-2, 3, 2, CocoaValley.mugs(b, false));
        for (int u = -3; u <= 3; u += 3) b.hang(p.at(u, 0, 7), 2, LANTERN);
        Clutter.plaque(b, p.at(-t * 4, 0, 3), right(p, t), "halt.seven_out");
        Clutter.sign(b, p.at(t * 7, 3, 1), right(p, t), "halt.shed");
        h.weather();
    }

    /** Four legs, a tub with a lid of snow, and a spout over the edge of the track that has been dripping for a while. */
    private static void water(Plan p, Brush b, int t) {
        footing(p, b, -3, -3, 3, 3);
        for (int u = -1; u <= 1; u += 2) for (int v = -1; v <= 1; v += 2) for (int y = 0; y <= 4; y++) p.put(u, v, y, y == 0 ? masonry(b) : Brush.pillar(BEAM, Direction.Axis.Y));
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2, rim = Math.abs(u) == 2 || Math.abs(v) == 2;
            if (corner) continue;
            p.put(u, v, 5, PLANKS);
            for (int y = 6; y <= 8; y++) p.put(u, v, y, rim ? y == 7 ? Brush.pillar(BEAM, Math.abs(u) == 2 ? p.ahead.getAxis() : p.right.getAxis()) : PLANKS.get().defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
            p.put(u, v, 9, Plan.slab(() -> Blocks.DEEPSLATE_TILE_SLAB, false));
            if (Math.abs(u) + Math.abs(v) < 2) p.put(u, v, 9, u == 0 && v == 0 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Brush.stairs(() -> Blocks.DEEPSLATE_TILE_STAIRS, u != 0 ? right(p, -u) : v > 0 ? p.ahead.getOpposite() : p.ahead, false));
            if (rim && b.chance(0.5)) b.icicle(p.at(u, v, 4), b.in(1, 2));
        }
        p.put(0, 0, 10, Plan.slab(() -> Blocks.DEEPSLATE_TILE_SLAB, false));
        for (int k = 3; k <= 4; k++) p.open(t * k, 0, 6, PipeWorks.copper());
        p.open(t * 4, 0, 5, Brush.CHAIN);
        b.icicle(p.at(t * 3, 0, 5), 3);
        for (int y = 1; y <= 8; y++) {                                                                       // up a post and the side of the tub to its lid
            if (y < 5) p.put(0, 2, y, Brush.pillar(BEAM, Direction.Axis.Y));
            p.put(0, 3, y, Plan.ladder(p.ahead));
        }
        Clutter.sign(b, p.at(2, 3, 1), p.ahead, "halt.water");
    }

    private static BlockState masonry(Brush b) {
        return Trestle.masonry(b);
    }

    private static void coal(Plan p, Brush b, int t) {
        footing(p, b, -5, -4, 5, 4);
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 1; v++) {
            boolean back = v == -3, end = Math.abs(u) == 4;
            if (back || end) for (int y = 1; y <= (back ? 3 : v < -1 ? 3 : 2); y++) p.put(u, v, y, end && back ? Brush.pillar(BEAM, Direction.Axis.Y) : PLANKS.get().defaultBlockState());
            else {
                int high = 3 - v - Math.abs(u) / 2 - (v >= 0 ? 1 : 0) - b.in(0, 1);
                for (int y = 1; y <= Math.min(3, high - 1); y++) p.put(u, v, y, b.chance(0.85) ? Blocks.COAL_BLOCK : Blocks.CONCRETE_POWDER.pick(DyeColor.BLACK));
            }
            p.snow(u, v, 5, 1);
        }
        Clutter.cart(p, -t * 2, 4, 1, false);
        p.open(t * 3, 3, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(t * 3, 3, 1), "engine_shed");
        Clutter.sign(b, p.at(t * 4, 3, 1), p.ahead, "halt.coal");
        PipeWorks.lamp(p, t * 5, 2);
    }

    // ------------------------------------------------------------------------- the line-keeper
    /** One room of brick, and in the chest what a train needs. */
    private static void hut(Plan p, Brush b, int t) {
        footing(p, b, -5, -4, 5, 5);
        House h = new House(p, STYLE).iced().lived().wing(-3, -3, 3, 2, 1).raise();
        h.door(0, 2).hearth(-t * 3, 0, true).windows(1).furnish(House.Room.WORKSHOP, 0, -3, -3, 3, 2, "switch_house").weather();
        p.open(-2, 3, 1, seat(p.ahead.getOpposite()));
        Clutter.woodpile(p, 2, 4, 1, () -> Blocks.SPRUCE_LOG);
        Clutter.plaque(b, p.at(1, 3, 3), p.ahead, "pass.keeper_" + b.in(1, 4));
        PipeWorks.lamp(p, t * 4, 4);
        for (int k = 0; k < 4; k++) p.open(-t * 5, -2 + k, 1, k % 2 == 0 ? Brush.pillar(BEAM, p.ahead.getAxis()) : Brush.pillar(BEAM, p.right.getAxis()));
        p.open(-t * 5, 3, 1, Clutter.crate());
    }

    /** A bench, a roof, a lamp: whoever waves gets taken along, says the sign. */
    private static void request(Plan p, Brush b, int t) {
        footing(p, b, -3, -3, 3, 3);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 1; v++) {
            p.put(u, v, 0, PLANKS);
            if (v == -2 || Math.abs(u) == 2 && v < 1) for (int y = 1; y <= 3; y++) p.put(u, v, y, y == 2 && Math.abs(u) == 2 && v == -1 ? Blocks.GLASS_PANE.defaultBlockState() : PLANKS.get().defaultBlockState());
            p.put(u, v, 4, v == 1 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Plan.slab(() -> Blocks.DEEPSLATE_TILE_SLAB, false));   // the edge is whole, so that the garland holds
            b.snow(p.at(u, v, 4));
        }
        for (int u = -2; u <= 2; u += 4) for (int y = 1; y <= 3; y++) p.put(u, 1, y, FENCE);
        for (int u = -1; u <= 1; u++) p.open(u, -1, 1, seat(p.ahead.getOpposite()));
        for (int u = -2; u <= 2; u++) p.open(u, 2, 4, CocoaValley.garland(p.ahead));
        b.hang(p.at(0, 0, 3), 0, LANTERN);
        Clutter.sign(b, p.at(t * 3, 2, 1), p.ahead, "pass.request");
        if (b.chance(0.6)) p.open(1, 0, 1, gift(b));
    }

    /** A bench at the brink with the best view of the bridge, and somebody's telescope. */
    private static void lookout(Plan p, Brush b, int t) {
        int out = 0;
        while (out < 7 && Chasm.natural(p.get(0, out + 1, 0)) | Chasm.natural(p.get(0, out + 1, 1))) out++;
        for (int u = -3; u <= 3; u++) for (int v = out - 3; v <= out; v++) {
            for (int y = 1; y <= 3; y++) if (Chasm.natural(p.get(u, v, y)) || Chasm.soft(p.get(u, v, y))) p.clear(u, v, y);
            p.put(u, v, 0, b.chance(0.8) ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
            b.footing(p.at(u, v, -1), 5, () -> Blocks.STONE.defaultBlockState());
            if (v == out) p.open(u, v, 1, SweetBlocks.GARLAND_RAILING);
        }
        for (int u = -1; u <= 1; u++) p.open(u, out - 2, 1, seat(p.ahead.getOpposite()));
        p.open(-2, out - 2, 1, CocoaValley.mugs(b, b.chance(0.5)));
        PipeWorks.lamp(p, 3, out - 2);
        Clutter.sign(b, p.at(2, out - 1, 1), p.ahead.getOpposite(), "pass.view_" + b.in(1, 3));
    }

    // ------------------------------------------------------------------------- No. 7
    /** Where No. 7 lay down: the engine up to its lamp in snow, three carts beside it, and a wedding all over the slope. The cake has survived. */
    /** Where the bottom of the valley lies at this distance from the bridge. */
    private static int deepest(Settlement.Site s, int u) {
        return (Trestle.edge(s, -1, u) + Trestle.edge(s, 1, u)) / 2;
    }

    static boolean asleep(Brush b, int x, int z) {
        Settlement.Site s = Settlement.near(b.level(), Trestle.TOWN.kind, x, z, 24);
        return s != null && Trestle.station(s) && Math.abs(s.u(x, z) - 17) <= 8 && Math.abs(s.v(x, z) - deepest(s, 17)) <= 8;
    }

    private static void wreck(Plan far, Brush b, Settlement.Site s) {
        if (s.heart().getY() - far.o.getY() < 14) return;
        BlockPos nose = null;
        double best = 99;
        for (int u = -4; u <= 4; u++) for (int v = -5; v <= 5; v++) {                                      // the most level place at the bottom of the valley
            BlockPos q = far.at(u, v, 0);
            int here = b.ground(q.getX(), q.getZ(), Settlement.NONE), low = here, high = here;
            if (here == Settlement.NONE) continue;
            for (int x = -4; x <= 4; x += 2) for (int z = -4; z <= 4; z += 2) {
                int g = b.ground(q.getX() + x, q.getZ() + z, 999);
                low = Math.min(low, g);
                high = Math.max(high, g);
            }
            double bad = high - low + 0.5 * (here - far.o.getY()) + 0.1 * (Math.abs(u) + Math.abs(v));
            if (bad >= best) continue;
            best = bad;
            nose = q.atY(here);
        }
        if (nose == null) return;
        Plan p = new Plan(b, nose, far.ahead);
        float yaw = p.right.toYRot() + 20;
        double cos = Math.cos(Math.toRadians(20)), sin = Math.sin(Math.toRadians(20));
        for (int u = -12; u <= 7; u++) for (int v = -6; v <= 7; v++) {
            BlockPos q = p.at(u, v, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || Math.abs(g - nose.getY()) > 6) continue;
            double along = u * cos - v * sin, across = u * sin + v * cos, pan = Math.hypot(along / 3.2, across / 2.1);
            if (pan < 1) {                                                                                 // where she lies the snow has melted round the warm boiler
                for (int y = 1; y <= 6; y++) if (!p.get(u, v, y).isAir() && (Chasm.natural(p.get(u, v, y)) || Chasm.soft(p.get(u, v, y)))) p.clear(u, v, y);
                for (int y = -1; y > -6 && !Chasm.natural(p.get(u, v, y)); y--) p.put(u, v, y, Blocks.DIRT);
                p.put(u, v, 0, pan < 0.8 || b.chance(0.4) ? b.chance(0.6) ? Blocks.COARSE_DIRT : b.chance(0.5) ? Blocks.GRAVEL : Blocks.DIRT : Blocks.SNOW_BLOCK);
            } else if (along < 0 && Math.abs(across) < 1.7) {                                              // the furrow, from the foot of the bridge
                for (int y = 1; y <= 2; y++) if (Chasm.soft(b.get(q.atY(g + y)))) b.force(q.atY(g + y), Brush.AIR);
                b.force(q.atY(g), (b.chance(0.7) ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState());
            } else if (pan < 1.7 && g <= nose.getY() + 1) {                                                // and what she has pushed up in front of her
                int high = b.chance(along > 3 ? 0.9 : 0.55) ? 1 : 0;
                for (int y = 1; y <= high; y++) b.force(q.atY(g + y), Blocks.SNOW_BLOCK.defaultBlockState());
                if (b.chance(0.6)) b.force(q.atY(g + high + 1), Plan.drift(b.in(2, 6)));
            }
        }
        FestiveLocomotive engine = SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get().create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (engine != null) {
            engine.setInitialPos(nose.getX() + 0.5, nose.getY() + 1, nose.getZ() + 0.5);
            engine.setYRot(yaw);
            engine.setXRot(14);                                                                            // with her nose in the ground
            b.level().addFreshEntityWithPassengers(engine);
        }
        p.put(-1, -1, 1, LANTERN);                                                                         // seen from the bridge at night
        p.open(-3, 2, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        int[][] carts = {{-5, -3, 40}, {-4, 4, 115}, {5, -4, 70}};
        for (int[] c : carts) {
            BlockPos q = p.at(c[0], c[1], 0);
            int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - p.o.getY()) > 5) continue;
            b.force(q.atY(y + 1), Brush.AIR);
            cart(b, q.atY(y + 1), 0, c[2], "wedding_cargo");
        }
        BlockState[] spilled = {SweetBlocks.GOLDEN_RIBBON_BLOCK.get().defaultBlockState(), gift(b), gift(b), ModBlocks.GOLD_GIFT_BLOCK.get().defaultBlockState(), rail(p.ahead), rail(p.right), Brush.pillar(BEAM, p.right.getAxis()),
            Brush.pillar(BEAM, p.ahead.getAxis()), SweetBlocks.SUGAR_BERRY_TUFT.get().defaultBlockState(), Clutter.crate(), gift(b)};
        for (int k = 0; k < 30; k++) {
            BlockPos q = p.at(b.in(-7, 7), b.in(-6, 6), 0);
            int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (y == Settlement.NONE || Math.abs(y - p.o.getY()) > 6 || q.atY(nose.getY()).closerThan(nose, 2.8) || !b.isOpen(q.atY(y + 1)) || !b.get(q.atY(y)).canOcclude()) continue;
            b.force(q.atY(y + 1), b.any(spilled));
        }
        BlockPos cake = p.at(4, 3, 0);
        int y = b.ground(cake.getX(), cake.getZ(), p.o.getY());
        b.force(cake.atY(y + 1), Clutter.crate());
        b.force(cake.atY(y + 2), Blocks.CAKE.defaultBlockState());
        Clutter.sign(b, cake.atY(y + 1).relative(p.right), p.right, "halt.cake");
        BlockPos note = p.at(1, -3, 0);
        Clutter.sign(b, note.atY(b.ground(note.getX(), note.getZ(), p.o.getY()) + 1), p.right, "halt.seven");
    }
}

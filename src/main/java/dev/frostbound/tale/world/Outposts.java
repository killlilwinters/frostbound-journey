package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.BogBlocks;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.MusicBlocks;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The toymaker's school, the quilters of the downs, the librarians in the woods, the apothecary on her stilts and the night watch on the peaks. */
final class Outposts {
    private Outposts() {}

    private static BlockState stone(Brush b) {
        return (b.chance(0.6) ? Blocks.COBBLESTONE : b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    // ========================================================================= 5. the toymaker's school
    private static final Supplier<? extends Block> LANTERN = () -> Blocks.LANTERN;
    private static final House.Style SCHOOL = new House.Style(Outposts::stone, b -> Blocks.MANGROVE_PLANKS.defaultBlockState(), () -> Blocks.DARK_OAK_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB,
        () -> Blocks.DARK_OAK_FENCE, StarBlocks.WEATHERED_BRASS_STAIRS, StarBlocks.WEATHERED_BRASS_SLAB, StarBlocks.WEATHERED_BRASS_BLOCK, () -> Blocks.DARK_OAK_DOOR, () -> Blocks.DARK_OAK_TRAPDOOR, LANTERN, 0.12);

    static final Town MUSIC_SCHOOL = new Town(Town.inland(FrostboundBiomes.MUSIC_BOX_GLADE, 224, 46, 9025, 22, 11), 9,
        b -> (b.chance(0.5) ? Blocks.MOSSY_COBBLESTONE : b.chance(0.6) ? Blocks.COBBLESTONE : Blocks.MOSS_BLOCK).defaultBlockState(), () -> Blocks.DARK_OAK_FENCE, LANTERN,
        new Town.Lot(0, -15, 10, Outposts::workshop), new Town.Lot(0, 6, 9, Outposts::stage), new Town.Lot(-20, -4, 5, (p, b, s) -> practice(p, b, 0)), new Town.Lot(-20, 10, 5, (p, b, s) -> practice(p, b, 1)),
        new Town.Lot(20, -6, 5, (p, b, s) -> practice(p, b, 2)), new Town.Lot(21, 10, 7, Outposts::players), new Town.Lot(20, -22, 5, Outposts::windingKey));

    private static void workshop(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -11, -7, 11, 8);
        House h = new House(p, SCHOOL).wing(-9, -6, 5, 2, 2).wing(2, -3, 9, 5, 1).raise();
        h.door(-3, 2).door(6, 5).hearth(-9, -2, true).ladder(5, -4, 0).windows(1.0);
        for (int k = 0; k < 9; k++) {                                                                          // toys on the shelves, half of them with their paint still to come
            int u = -7 + k % 5 * 2;
            p.put(u, -5, k < 5 ? 1 : 3, Blocks.SPRUCE_PLANKS);
            p.put(u, -5, k < 5 ? 2 : 3, b.any(ModBlocks.TOY_BLOCK_A.get(), ModBlocks.TOY_BLOCK_B.get(), ModBlocks.TOY_BLOCK_C.get(), ModBlocks.TOY_BLOCK_D.get(), Blocks.NOTE_BLOCK));
        }
        // the music box for the wedding: everything but its lid
        for (int u = -1; u <= 1; u++) h.keep(u, -2, 1, MusicBlocks.MUSIC_BOX_CYLINDER.get().defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, p.right.getAxis()));
        p.put(-1, -2, 2, MusicBlocks.TUNING_PIN);
        p.put(1, -2, 2, Blocks.JUKEBOX);
        Clutter.lectern(b, p.at(3, -1, 1), p.ahead, "waltz");
        h.keep(3, -1, 1, p.get(3, -1, 1)).furnish(House.Room.WORKSHOP, 0, -8, -4, 4, 1, "toymaker_store").furnish(House.Room.STUDY, 0, 4, -2, 8, 4, null).furnish(House.Room.BUNKS, 1, -8, -5, 4, 1, "toymaker_store").weather();
        Clutter.plaque(b, p.at(-2, 3, 2), p.ahead, "school.workshop");
        Clutter.goods(b, p.at(8, 7, 1), 4);
    }

    /** Rows of chairs before a stage. On every chair lies the programme. */
    private static void stage(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -8, 9, 10);
        for (int u = -7; u <= 7; u++) for (int v = -8; v <= -3; v++) {
            double bow = -3 - u * u / 24.0;
            if (v > bow + 0.5) continue;
            p.put(u, v, 1, Blocks.SPRUCE_PLANKS);
            if (v == -8) for (int y = 2; y <= 6 - Math.abs(u) / 3; y++) p.put(u, v, y, Math.abs(u) % 3 == 0 ? Blocks.DARK_OAK_LOG : Blocks.WOOL.red());
        }
        for (int side = -1; side <= 1; side += 2) for (int y = 2; y <= 5; y++) p.put(side * 7, -6, y, y < 5 ? Blocks.DARK_OAK_LOG.defaultBlockState() : LANTERN.get().defaultBlockState());
        for (int k = 0; k < 7; k++) {                                                                          // the orchestra
            int u = -6 + k * 2, v = -6 + Math.abs(k - 3) / 2;
            p.put(u, v - 1, 2, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
            if (k == 3) p.put(u, v, 2, MusicBlocks.RESONANT_TUNING_STONE);
            else p.put(u, v, 2, b.any(Blocks.NOTE_BLOCK, Blocks.NOTE_BLOCK, Blocks.JUKEBOX));
        }
        for (int v = 0; v <= 8; v += 2) for (int u = -6; u <= 6; u++) {
            if (u == 0 || b.chance(0.10)) continue;
            boolean over = b.chance(0.07);
            p.open(u, v, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, over ? p.right : p.ahead, over));
        }
        Clutter.sign(b, p.at(-8, 9, 1), p.ahead, "school.stage");
    }

    private static void practice(Plan p, Brush b, int k) {
        Town.terrace(p, -5, -5, 5, 5);
        House h = new House(p, SCHOOL.ruined(0.25)).wing(-3, -4, 3, 1, 1).raise();
        h.door(0, 1).windows(1.0);
        switch (k) {
            case 0 -> {
                for (int u = -1; u <= 1; u++) for (int y = 1; y <= 2 + Math.abs(u); y++) p.put(u, -3, y, MusicBlocks.BRASS_ORGAN_PIPE);
                p.put(0, -1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
            }
            case 1 -> {
                for (int u = -2; u <= 2; u += 2) p.put(u, -3, 1, Blocks.NOTE_BLOCK);
                p.put(0, -2, 1, Blocks.BELL);
            }
            default -> {
                for (int u = -2; u <= 2; u++) p.put(u, -2, 4, Brush.pillar(() -> Blocks.DARK_OAK_LOG, p.right.getAxis()));       // a beam to hang them on
                for (int u = -2; u <= 2; u++) p.put(u, -2, 3, MusicBlocks.NOTE_CHIMES.get(u + 2).get().defaultBlockState());
                p.put(-1, -3, 1, MusicBlocks.MUSIC_BOX_CYLINDER);
            }
        }
        h.furnish(House.Room.PARLOUR, 0, -2, -3, 2, 0, k == 1 ? "toymaker_store" : null).weather();
        Clutter.plaque(b, p.at(1, 2, 2), p.ahead, "school.hut_" + (k + 1));
    }

    /** Travelling players, whose wagon opens into a stage of its own. */
    private static void players(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -6, 7, 7);
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 0; v++) {
            p.put(u, v, 2, Blocks.CRIMSON_PLANKS);
            if (v == -3) for (int y = 3; y <= 5; y++) p.put(u, v, y, u % 4 == 0 ? Blocks.DARK_OAK_LOG.defaultBlockState() : Blocks.WOOL.pick(Math.floorMod(u, 2) == 0 ? DyeColor.PURPLE : DyeColor.YELLOW).defaultBlockState());
            p.put(u, v, 6, Math.floorMod(u, 2) == 0 ? Blocks.CRIMSON_SLAB.defaultBlockState() : Plan.slab(StarBlocks.WEATHERED_BRASS_SLAB, false));
            if (v == 0 && Math.abs(u) == 4) for (int y = 3; y <= 5; y++) p.put(u, v, y, Blocks.DARK_OAK_FENCE);
        }
        for (int u = -4; u <= 4; u += 4) for (int v = -3; v <= 0; v += 3) p.put(u, v, 1, Blocks.DARK_OAK_LOG);
        p.put(-2, -2, 3, Blocks.JACK_O_LANTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(2, -2, 3, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(0, -2, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
        b.stock(p.at(0, -2, 3), "toymaker_store");
        Clutter.fire(p, 2, 4, 1, false);
        Clutter.tent(p, -4, 5, 1, () -> Blocks.WOOL.pick(DyeColor.PURPLE), "sailor_trunk");
        Clutter.sign(b, p.at(5, 1, 1), p.ahead, "school.players");
    }

    /** It is not certain what it winds up. */
    private static void windingKey(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -4, 5, 4);
        BlockState brass = StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState();
        for (int y = 1; y <= 5; y++) p.put(0, 0, y, brass);
        for (int side = -1; side <= 1; side += 2) for (int u = 0; u <= 4; u++) for (int y = 5; y <= 10; y++) {
            double d = Math.hypot(u - 2.6, y - 7.6);
            if (Math.abs(d - 2.2) < 0.62) p.put(side * u, 0, y, brass);
        }
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) if (Math.hypot(u, v) < 2.6) p.put(u, v, 0, MusicBlocks.MUSIC_BOX_CYLINDER);
        Clutter.sign(b, p.at(3, 2, 1), p.ahead, "school.key");
    }

    static boolean schoolWayside(Brush b) {
        if (b.unevenness(3) > 3 || MUSIC_SCHOOL.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> {                                                                                      // somebody practised here, for the squirrels
                p.open(0, 0, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
                p.open(0, 1, 1, Blocks.NOTE_BLOCK);
                p.open(1, 0, 1, Plan.candles(2));
            }
            case 1 -> {
                Clutter.cart(p, 0, 0, 1, false);
                p.open(0, -1, 2, Blocks.JUKEBOX);
                p.open(1, -1, 2, MusicBlocks.MUSIC_BOX_CYLINDER);
            }
            case 2 -> {                                                                                      // a toy as big as a house cat, or a house
                Supplier<? extends Block> red = ModBlocks.TOY_BLOCK_A, blue = ModBlocks.TOY_BLOCK_B, gold = ModBlocks.TOY_BLOCK_C;
                for (int k = 0; k < 3; k++) p.open(k, 0, 1, k == 0 ? red : k == 1 ? blue : gold);
                p.open(0, 0, 2, gold);
                p.open(1, 0, 2, red);
                p.open(0, 0, 3, blue);
            }
            case 3 -> Clutter.sign(b, p.at(0, 0, 1), p.ahead, "school.way_" + b.in(1, 2));
            default -> {
                Clutter.tent(p, 0, 0, 1, () -> Blocks.WOOL.pick(b.any(DyeColor.PURPLE, DyeColor.ORANGE, DyeColor.GREEN)), b.chance(0.5) ? "toymaker_store" : null);
                Clutter.fire(p, 0, 4, 1, b.chance(0.4));
            }
        }
        p.finish();
        return true;
    }

    // ========================================================================= 6. the quilters
    private static final House.Style QUILTERS = new House.Style(Outposts::stone, b -> Blocks.OAK_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB,
        () -> Blocks.SPRUCE_FENCE, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.08);

    static final Town QUILT_GREEN = new Town(Town.inland(FrostboundBiomes.PATCHWORK_DOWNS, 224, 46, 9026, 20, 23), 11,
        b -> (b.chance(0.6) ? Blocks.COBBLESTONE : b.chance(0.5) ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, LANTERN,
        new Town.Lot(0, 0, 9, Outposts::green), new Town.Lot(-2, -20, 9, Outposts::weavers), new Town.Lot(-22, -4, 8, Outposts::dyers), new Town.Lot(22, -4, 8, Outposts::pens), new Town.Lot(-18, 17, 7, Outposts::washing),
        new Town.Lot(18, 17, 7, Outposts::quiltFrame));

    private static void green(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -8, 9, 8);
        DyeColor[] stripe = {DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE, DyeColor.YELLOW};
        for (int k = 0; k < 4; k++) {                                                                          // stalls round a pole with bunting
            int cu = k % 2 == 0 ? -6 : 6, cv = k < 2 ? -5 : 5;
            for (int u = -1; u <= 2; u++) for (int v = -1; v <= 1; v++) {
                boolean post = (u == -1 || u == 2) && v != 0;
                for (int y = 1; y <= 3; y++) if (post) p.put(cu + u, cv + v, y, Blocks.SPRUCE_FENCE);
                p.put(cu + u, cv + v, 4, Blocks.WOOL.pick(u % 2 == 0 ? stripe[k] : DyeColor.WHITE).defaultBlockState());
                if (v == 0 && !post && u > -1 && u < 2) {
                    p.put(cu + u, cv, 1, WoolBlocks.YARN.get(b.in(0, 4)).get().defaultBlockState());
                    p.put(cu + u, cv, 2, b.chance(0.5) ? Blocks.CARPET.pick(stripe[k]).defaultBlockState() : Plan.candles(1));
                }
            }
            p.open(cu, cv + (k < 2 ? -1 : 1), 1, Clutter.barrel(Direction.UP));
            if (k == 2) b.stock(p.at(cu, cv + 1, 1), "quilter_store");
        }
        for (int y = 1; y <= 8; y++) p.put(0, 0, y, y < 8 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : LANTERN.get().defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) for (int far = 1; far <= 5; far++) {                       // ribbons from the pole
            BlockPos q = p.at(0, 0, 7 - far / 2).relative(d, far);
            if (b.isOpen(q)) b.force(q, Blocks.WOOL.pick(stripe[(d.get2DDataValue() + far) % 4]).defaultBlockState());
        }
        for (int k = 0; k < 3; k++) {
            Clutter.snowman(p, -3 + k * 3, 7, 1, p.ahead);
            p.open(-3 + k * 3, 7, 4, Blocks.CARPET.pick(stripe[k]).defaultBlockState());
        }
        Clutter.sign(b, p.at(3, 2, 1), p.ahead, "quilt.market");
        Town.animal(b, p.at(2, -2, 1), EntityTypes.CAT);
    }

    private static void weavers(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -10, -7, 10, 8);
        House h = new House(p, QUILTERS).wing(-8, -5, 4, 2, 2).wing(1, -3, 8, 4, 1).raise();
        h.door(-3, 2).door(5, 4).hearth(-8, -1, true).ladder(4, -3, 0).windows(1.0);
        for (int k = 0; k < 4; k++) h.keep(-6 + k * 3, -3, 1, Blocks.LOOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead)).keep(-6 + k * 3, -2, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
        for (int k = 0; k < 10; k++) {
            int u = b.in(2, 7), v = b.in(-2, 3);
            p.open(u, v, b.isOpen(p.at(u, v, 1)) ? 1 : 2, WoolBlocks.YARN.get(b.in(0, 4)).get());
        }
        Clutter.lectern(b, p.at(0, 0, 1), p.ahead, "quilt");
        h.keep(0, 0, 1, p.get(0, 0, 1)).furnish(House.Room.NETS, 0, -7, -4, 3, 1, "quilter_store").furnish(House.Room.PARLOUR, 1, -7, -4, 3, 1, null).furnish(House.Room.BUNKS, 1, -7, -4, 3, 1, "quilter_store").weather();
        Clutter.plaque(b, p.at(-2, 3, 2), p.ahead, "quilt.weavers");
    }

    /** Five vats, five colours, and the snow round them has taken a little of each. */
    private static void dyers(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 8, 7);
        DyeColor[] dye = {DyeColor.RED, DyeColor.GREEN, DyeColor.WHITE, DyeColor.BLUE, DyeColor.YELLOW};
        House h = new House(p, QUILTERS.ruined(0.2)).shed(-7, -6, 7, -2).raise();
        for (int k = 0; k < 5; k++) {
            int u0 = -6 + k * 3, v0 = k % 2 == 0 ? 1 : 3;
            for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
                boolean rim = Math.abs(u) + Math.abs(v) > 0;
                if (Math.abs(u) + Math.abs(v) == 2) continue;
                p.put(u0 + u, v0 + v, 1, rim ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.CONCRETE_POWDER.pick(dye[k]).defaultBlockState());
            }
            for (int i = 0; i < 3; i++) {
                BlockPos q = p.at(u0 + b.in(-2, 2), v0 + b.in(-2, 2), 0);
                if (b.isOpen(q.above()) && b.get(q).canOcclude()) b.force(q, Blocks.WOOL.pick(dye[k]).defaultBlockState());
            }
            for (int y = 1; y <= 2; y++) p.open(u0, -4, y, y == 1 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Blocks.WOOL.pick(dye[k]).defaultBlockState());       // hung up under the roof
            p.open(u0, -3, 3, Blocks.CARPET.pick(dye[k]).defaultBlockState());
        }
        p.open(6, -5, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(6, -5, 1), "quilter_store");
        h.weather();
        Clutter.sign(b, p.at(0, 6, 1), p.ahead, "quilt.dye");
    }

    private static void pens(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 8, 7);
        for (int u = -7; u <= 7; u++) for (int v = -6; v <= 5; v++) {
            boolean rim = Math.abs(u) == 7 || v == -6 || v == 5 || u == 0;
            if (rim) p.open(u, v, 1, u == 3 && v == 5 || u == -3 && v == 5 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead) : WoolBlocks.PAINTED_FENCES.get(Math.floorMod(u + v, 4)).get().defaultBlockState());
        }
        for (int k = 0; k < 6; k++) Town.animal(b, p.at(k < 3 ? b.in(-6, -1) : b.in(1, 6), b.in(-4, 3), 1), EntityTypes.SHEEP);
        for (int side = -1; side <= 1; side += 2) {
            for (int v = -5; v <= -3; v++) for (int u = 2; u <= 5; u++) p.open(side * u, v, 3, Plan.slab(Blocks.SPRUCE_SLAB, true));
            for (int u = 2; u <= 5; u += 3) for (int y = 1; y <= 2; y++) p.open(side * u, -3, y, Blocks.SPRUCE_FENCE);
            p.open(side * 3, -5, 1, Blocks.HAY_BLOCK);
            p.open(side * 4, -5, 1, Blocks.CAULDRON);
        }
        Clutter.sign(b, p.at(1, 7, 1), p.ahead, "quilt.sheep");
    }

    private static void washing(Plan p, Brush b, Settlement.Site s) {
        for (int row = 0; row < 3; row++) {
            int v = row * 3 - 3;
            BlockPos o = p.at(0, v, 0);
            int g = b.ground(o.getX(), o.getZ(), Settlement.NONE);
            if (g == Settlement.NONE) continue;
            int y0 = g - p.o.getY();
            for (int u = -5; u <= 5; u++) {
                if (u == -5 || u == 5) {
                    for (int y = 1; y <= 3; y++) p.open(u, v, y0 + y, Blocks.SPRUCE_FENCE);
                    b.footing(p.at(u, v, y0), 12, () -> Blocks.SPRUCE_FENCE.defaultBlockState());                  // down to the ground on a slope
                }
                else {
                    p.open(u, v, y0 + 3, Blocks.SPRUCE_FENCE);
                    if (b.chance(0.75)) p.open(u, v, y0 + 2, Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.RED, DyeColor.CYAN, DyeColor.YELLOW, DyeColor.GREEN)).defaultBlockState());
                }
            }
        }
        Clutter.sign(b, p.at(0, 5, 1), p.ahead, "quilt.washing");
    }

    /** As tall as a barn. One patch is missing, the needle is still in the thread. */
    private static void quiltFrame(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -4, 7, 5);
        for (int u = -6; u <= 6; u++) for (int y = 1; y <= 9; y++) {
            boolean frame = Math.abs(u) == 6 || y == 9;
            if (frame) p.put(u, 0, y, Brush.pillar(() -> Blocks.SPRUCE_LOG, Math.abs(u) == 6 ? Direction.Axis.Y : p.right.getAxis()));
            else if (!(u == 2 && y == 4)) p.put(u, 0, y, WoolBlocks.QUILTED_TURF.get(Math.floorMod(u * 3 + y * 2 + (u * y) / 3, 5)).get().defaultBlockState());
        }
        for (int side = -1; side <= 1; side += 2) for (int k = 1; k <= 3; k++) p.open(side * 6, -k, 4 - k, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
        for (int y = 1; y <= 3; y++) p.open(2, 1, y, Plan.ladder(p.ahead));
        p.open(2, 2, 1, WoolBlocks.QUILTED_TURF.get(0).get());
        p.open(3, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(3, 2, 1), "quilter_store");
        Clutter.sign(b, p.at(-2, 3, 1), p.ahead, "quilt.frame");
    }

    static boolean quiltWayside(Brush b) {
        if (b.unevenness(3) > 3 || QUILT_GREEN.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> {
                Clutter.snowman(p, 0, 0, 1, p.ahead);
                p.open(0, 0, 4, Blocks.CARPET.pick(b.any(DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE)).defaultBlockState());
                if (b.chance(0.4)) Clutter.sign(b, p.at(1, 1, 1), p.ahead, "quilt.snowman");
            }
            case 1 -> washing(p, b, null);
            case 2 -> {
                Clutter.cart(p, 0, 0, 1, false);
                for (int k = 0; k < 4; k++) p.open(k % 2, -k / 2, 2, WoolBlocks.YARN.get(b.in(0, 4)).get());
            }
            case 3 -> {                                                                                      // a bench with a view
                for (int u = 0; u <= 2; u++) p.open(u, 0, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
                p.open(3, 0, 1, Blocks.SPRUCE_FENCE);
                p.open(3, 0, 2, LANTERN);
            }
            default -> Clutter.sign(b, p.at(0, 0, 1), p.ahead, "quilt.way");
        }
        p.finish();
        return true;
    }

    // ========================================================================= 7. the librarians
    private static final Supplier<? extends Block> BRASS_LAMP = ArchiveBlocks.ARCHIVE_BRASS_LANTERN;
    private static final House.Style LIBRARIANS = new House.Style(b -> (b.chance(0.7) ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), b -> (b.chance(0.7) ? Blocks.STONE_BRICKS : b.chance(0.7) ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState(),
        () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_PLANKS,
        () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, BRASS_LAMP, 0.3);

    static final Town SCRIBES = new Town(Town.inland(FrostboundBiomes.SUNKEN_FROST_ARCHIVES, 224, 46, 9027, 18, 14), 13,
        b -> (b.chance(0.7) ? ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get() : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), () -> Blocks.MOSSY_COBBLESTONE_WALL, BRASS_LAMP,
        new Town.Lot(0, -8, 9, Outposts::registry), new Town.Lot(-20, 0, 8, Outposts::bindery), new Town.Lot(20, 0, 7, Outposts::scholars), new Town.Lot(0, 13, 6, Outposts::bookCart), new Town.Lot(-18, -20, 6, Outposts::pavilion),
        new Town.Lot(18, 18, 6, Outposts::pavilion));

    private static void registry(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -7, 9, 9);
        House h = new House(p, LIBRARIANS).wing(-6, -6, 6, 1, 2).wing(-2, -2, 2, 6, 1).raise();
        h.door(0, 6).hearth(-6, -3, false).ladder(6, -3, 0).windows(1.0);
        Clutter.lectern(b, p.at(0, -1, 1), p.ahead, "registry");
        h.keep(0, -1, 1, p.get(0, -1, 1)).keep(-1, -1, 1, Blocks.SPRUCE_PLANKS.defaultBlockState()).keep(1, -1, 1, Blocks.SPRUCE_PLANKS.defaultBlockState()).keep(-1, -1, 2, Plan.candles(3)).keep(1, -1, 2, Plan.candles(1));
        h.furnish(House.Room.STUDY, 0, -5, -5, 5, 0, "archive_cache").furnish(House.Room.STUDY, 1, -5, -5, 5, 0, "archive_cache").weather();
        Clutter.plaque(b, p.at(1, 7, 2), p.ahead, "scribe.registry");
    }

    private static void bindery(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 8, 7);
        House h = new House(p, LIBRARIANS.ruined(0.4)).wing(-6, -5, 2, 3, 1).shed(2, -4, 7, 2).raise();
        h.door(-2, 3).windows(1.0);
        for (int y = 1; y <= 4; y++) for (int side = -1; side <= 1; side += 2) h.keep(-2 + side, -2, y, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());                    // the press, with a page under it
        p.put(-2, -2, 4, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.right.getAxis()));
        p.put(-2, -2, 3, Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.DOWN));
        h.keep(-2, -2, 1, ArchiveBlocks.INSCRIBED_STORYBOOK_BLOCK.get().defaultBlockState());
        for (int k = 0; k < 5; k++) p.open(3 + k % 3 * 2, -3 + k / 3 * 2, 1, k % 2 == 0 ? ArchiveBlocks.BOUND_PAGES.get() : Blocks.BOOKSHELF);
        h.furnish(House.Room.WORKSHOP, 0, -5, -4, 1, 2, "archive_cache").weather();
        Clutter.plaque(b, p.at(-1, 4, 2), p.ahead, "scribe.bindery");
    }

    private static void scholars(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -6, 7, 7);
        Clutter.tent(p, -4, 0, 1, () -> Blocks.WOOL.pick(DyeColor.BROWN), "archive_cache");
        Clutter.tent(p, 3, -1, 1, () -> Blocks.WOOL.pick(DyeColor.GREEN), "sailor_trunk");
        Clutter.fire(p, 0, 4, 1, false);
        for (int k = 0; k < 6; k++) p.open(b.in(-6, 6), b.in(2, 6), 1, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, b.in(1, 4)));
        Clutter.sign(b, p.at(5, 5, 1), p.ahead, "scribe.camp");
    }

    /** It got this far with the books, and no farther. */
    private static void bookCart(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -5, 5, 5);
        Clutter.cart(p, 0, 1, 1, false);
        for (int l = 0; l <= 2; l++) for (int w = 0; w <= 1; w++) p.put(w, 1 - l, 2, b.chance(0.7) ? Blocks.BOOKSHELF.defaultBlockState() : ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, 4));
        for (int l = 0; l <= 2; l++) for (int w = 0; w <= 1; w++) if (!p.get(w, 1 - l, 2).canSurvive(b.level(), p.at(w, 1 - l, 2))) p.put(w, 1 - l, 2, Blocks.BOOKSHELF);
        for (int k = 0; k < 7; k++) p.open(b.in(-4, 4), b.in(-4, 4), 1, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, b.in(1, 3)).setValue(HorizontalDirectionalBlock.FACING, b.side()));
        Clutter.sign(b, p.at(3, 3, 1), p.ahead, "scribe.cart");
    }

    private static void pavilion(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -5, 5, 5);
        House h = new House(p, LIBRARIANS).shed(-3, -3, 3, 3).raise();
        for (int u = -2; u <= 2; u += 4) for (int v = -1; v <= 1; v++) p.open(u, v, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, u > 0 ? p.right : p.right.getOpposite(), false));
        b.force(p.at(0, 0, 1), Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead).setValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK, true));
        if (b.level().getBlockEntity(p.at(0, 0, 1)) instanceof net.minecraft.world.level.block.entity.LecternBlockEntity desk) desk.setBook(LoreBooks.any(b.random()));
        p.open(0, -1, 1, Plan.candles(3));
        for (int u = -3; u <= 3; u++) if (Math.abs(u) != 3 && b.chance(0.8)) for (int y = 1; y <= 2; y++) p.open(u, -3, y, Blocks.BOOKSHELF);
        h.weather();
    }

    static boolean scribeWayside(Brush b) {
        if (b.unevenness(2) > 2 || SCRIBES.covers(b, 4) || Archives.near(b, 9)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 3)) {
            case 0 -> {
                Clutter.tent(p, 0, 0, 1, () -> Blocks.WOOL.pick(b.any(DyeColor.BROWN, DyeColor.GREEN, DyeColor.BLUE)), "archive_cache");
                for (int k = 0; k < 4; k++) p.open(b.in(-3, 3), b.in(1, 4), 1, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, b.in(1, 4)));
            }
            case 1 -> {                                                                                      // an armchair, a lamp and a good book
                p.open(0, 0, 1, Brush.stairs(() -> Blocks.CRIMSON_STAIRS, p.ahead.getOpposite(), false));
                for (int side = -1; side <= 1; side += 2) p.open(side, 0, 1, Blocks.CRIMSON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, side > 0 ? p.right : p.right.getOpposite()));
                p.open(2, 0, 1, ArchiveBlocks.STACKED_TOMES.get().defaultBlockState().setValue(dev.frostbound.tale.TomesBlock.BOOKS, 3));
                p.open(-2, 0, 1, BRASS_LAMP);
            }
            case 2 -> bookCart(p, b, null);
            default -> Clutter.sign(b, p.at(0, 0, 1), p.ahead, "scribe.way_" + b.in(1, 3));
        }
        p.finish();
        return true;
    }

    // ========================================================================= 8. the apothecary
    private static final House.Style REMEDY = new House.Style(b -> (b.chance(0.7) ? BogBlocks.MOSSY_BOG_PLANKS.get() : Blocks.SPRUCE_PLANKS).defaultBlockState(), b -> (b.chance(0.7) ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState(), BogBlocks.BOG_WILLOW_LOG,
        BogBlocks.MOSSY_BOG_PLANKS, BogBlocks.MOSSY_BOG_STAIRS, BogBlocks.MOSSY_BOG_SLAB, BogBlocks.MOSSY_BOG_FENCE, BogBlocks.VERDIGRIS_GREENHOUSE_STAIRS, BogBlocks.VERDIGRIS_GREENHOUSE_SLAB, BogBlocks.VERDIGRIS_GREENHOUSE_FRAME,
        () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, LANTERN, 0.15);

    static final Town CURE = new Town(new Settlement.Kind(FrostboundBiomes.APOTHECARY_GREENHOUSE_BOG, 224, 46, 34, 1.0, 9028, (land, x, z, seed) -> {
        int mid = land.height(x, z);
        if (mid < 63 || mid > 68) return null;
        for (Direction d : Direction.Plane.HORIZONTAL) if (Math.abs(land.height(x + d.getStepX() * 20, z + d.getStepZ() * 20) - mid) > 6) return null;
        return new Settlement.Site(new BlockPos(x, mid, z), Direction.from2DDataValue((int) (seed >>> 20 & 3)), new int[0], seed);
    }), 7, b -> (b.chance(0.7) ? BogBlocks.MOSSY_BOG_PLANKS.get() : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), BogBlocks.MOSSY_BOG_FENCE, LANTERN,
        new Town.Lot(0, -10, 10, Outposts::ward), new Town.Lot(-20, 2, 7, Outposts::remedyShop), new Town.Lot(20, 0, 7, Outposts::herbRacks), new Town.Lot(0, 13, 6, Outposts::landing), new Town.Lot(-19, -18, 6, Outposts::peatCutters),
        new Town.Lot(20, -20, 6, Outposts::mushrooms));

    /** The posts that keep a floor out of the wet. */
    private static void stilts(Plan p, int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u += Math.max(1, (u1 - u0) / 3)) for (int v = v0; v <= v1; v += Math.max(1, (v1 - v0) / 2)) {
            for (int y = -1; y >= -7; y--) {
                BlockState s = p.get(u, v, y);
                if (s.canOcclude() && s.getFluidState().isEmpty()) break;
                p.put(u, v, y, Brush.pillar(BogBlocks.BOG_WILLOW_LOG, Direction.Axis.Y));
            }
        }
    }

    private static Plan raised(Plan p, int up) {
        return new Plan(p.b, p.o.above(up), p.ahead);
    }

    private static void ward(Plan low, Brush b, Settlement.Site s) {
        Plan p = raised(low, 3);
        House h = new House(p, REMEDY).wing(-8, -6, 4, 1, 1).wing(-1, -3, 7, 5, 2).raise();
        h.door(3, 5).door(-5, 1).hearth(-8, -3, true).ladder(7, 0, 0).windows(1.0);
        stilts(p, -8, -6, 7, 5);
        for (int u = -9; u <= 8; u++) for (int v = 2; v <= 8; v++) if ((v >= 6 || u < -1) && v <= 7) {                                                              // a gallery in front, and steps down
            p.open(u, v, 0, BogBlocks.MOSSY_BOG_PLANKS);
            if (v == 7 && Math.abs(u - 1) > 1) p.open(u, v, 1, BogBlocks.MOSSY_BOG_FENCE);
        }
        for (int k = 0; k < 4; k++) for (int u = 0; u <= 2; u++) p.put(u, 8 + k, -k, Brush.stairs(BogBlocks.MOSSY_BOG_STAIRS, p.ahead.getOpposite(), false));
        Clutter.lectern(b, p.at(2, 1, 1), p.ahead, "bills");
        h.keep(2, 1, 1, p.get(2, 1, 1)).furnish(House.Room.BUNKS, 0, -7, -5, -2, 0, null).furnish(House.Room.KITCHEN, 0, 0, -2, 6, 4, "apothecary_chest").furnish(House.Room.STUDY, 1, 0, -2, 6, 4, "apothecary_chest").weather();
        for (int y = 1; y <= 4; y++) p.put(-8, 3, y, Brush.pillar(BogBlocks.BOG_WILLOW_LOG, Direction.Axis.Y));                    // a beam over the gallery for the chimes, from a post to the wall of the ward
        for (int u = -7; u <= -2; u++) p.open(u, 3, 4, Brush.pillar(BogBlocks.BOG_WILLOW_LOG, p.right.getAxis()));
        for (int k = 0; k < 6; k++) b.open(p.at(-7 + k, 3, 3), BogBlocks.HANGING_POTION_CHIME.get().defaultBlockState());
        Clutter.plaque(b, p.at(4, 6, 2), p.ahead, "bog.ward");
        p.finish();
    }

    private static void remedyShop(Plan low, Brush b, Settlement.Site s) {
        Plan p = raised(low, 1);
        House h = new House(p, REMEDY).wing(-5, -5, 5, 2, 1).raise();
        h.door(-3, 2).windows(1.0);
        stilts(p, -5, -5, 5, 2);
        for (int u = 0; u <= 3; u++) {                                                                        // the window one was served at
            for (int y = 2; y <= 3; y++) p.put(u, 2, y, Brush.AIR);
            p.open(u, 3, 1, Plan.table(BogBlocks.MOSSY_BOG_STAIRS, p.ahead.getOpposite()));                // on brackets, there is no floor out here
            if (u % 2 == 0) p.open(u, 3, 2, Blocks.BREWING_STAND);
        }
        for (int u = -1; u <= 4; u++) p.put(u, 4, 4, Blocks.WOOL.pick(u % 2 == 0 ? DyeColor.GREEN : DyeColor.WHITE).defaultBlockState());
        h.furnish(House.Room.OFFICE, 0, -4, -4, 4, 1, "apothecary_chest").weather();
        Clutter.plaque(b, p.at(4, 3, 2), p.ahead, "bog.shop");
        p.finish();
    }

    private static void herbRacks(Plan p, Brush b, Settlement.Site s) {
        for (int row = 0; row < 3; row++) for (int u = -5; u <= 5; u++) {
            BlockPos q = p.at(u, row * 4 - 4, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || g > p.o.getY() + 3) continue;
            int up = p.o.getY() + 3;
            if (u % 5 == 0) for (int y = g + 1; y <= up; y++) b.open(q.atY(y), BogBlocks.MOSSY_BOG_FENCE.get().defaultBlockState());
            b.open(q.atY(up), BogBlocks.MOSSY_BOG_FENCE.get().defaultBlockState());
            if (u % 5 != 0 && b.chance(0.8)) b.open(q.atY(up - 1), (row == 1 ? BogBlocks.EMBER_THYME_BUSH : BogBlocks.HEARTH_SAGE_BUSH).get().defaultBlockState());
        }
        Clutter.sign(b, p.at(0, 6, 1), p.ahead, "bog.racks");
    }

    /** Two punts and a bell to ring for the ferry. */
    private static void landing(Plan p, Brush b, Settlement.Site s) {
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 3; v++) {
            BlockPos q = p.at(u, v, 1);
            if (b.isOpen(q) || !b.get(q).getFluidState().isEmpty()) b.force(q, BogBlocks.MOSSY_BOG_PLANKS.get().defaultBlockState());
        }
        Plan deck = raised(p, 1);
        stilts(deck, -4, -3, 4, 3);
        for (int y = 1; y <= 3; y++) deck.open(4, 3, y, y < 3 ? BogBlocks.MOSSY_BOG_FENCE.get().defaultBlockState() : LANTERN.get().defaultBlockState());
        deck.put(-4, 2, 1, BogBlocks.BOG_WILLOW_LOG);
        deck.open(-4, 2, 2, Blocks.BELL);
        Clutter.rowboat(deck, 7, 0, -1, false);
        Clutter.rowboat(deck, -1, 0, 1, true);
        Clutter.sign(b, deck.at(0, -3, 1), p.ahead, "bog.ferry");
        deck.finish();
    }

    private static void peatCutters(Plan p, Brush b, Settlement.Site s) {
        Clutter.tent(p, 0, 0, 1, () -> Blocks.WOOL.pick(DyeColor.BROWN), "sailor_trunk");
        for (int k = 0; k < 4; k++) for (int y = 1; y <= 2; y++) p.open(-5 + k, 4, y, y == 1 || k % 2 == 0 ? Blocks.PACKED_MUD.defaultBlockState() : Plan.slab(Blocks.MUD_BRICK_SLAB, false));
        Clutter.fire(p, 1, 5, 1, true);
        Clutter.sign(b, p.at(4, 3, 1), p.ahead, "bog.peat");
        Town.animal(b, p.at(3, 5, 1), EntityTypes.FROG);
    }

    private static void mushrooms(Plan p, Brush b, Settlement.Site s) {
        for (int row = 0; row < 4; row++) for (int u = -4; u <= 4; u++) {
            BlockPos q = p.at(u, row * 2 - 3, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || Math.abs(g - p.o.getY()) > 3 || !b.isOpen(q.atY(g + 1))) continue;
            b.force(q.atY(g), Blocks.MYCELIUM.defaultBlockState());
            if (b.chance(0.75)) b.open(q.atY(g + 1), (row % 2 == 0 ? TaleBlocks.FROSTCAP_MUSHROOM.get() : b.chance(0.5) ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState());
        }
        Clutter.sign(b, p.at(0, 6, 1), p.ahead, "bog.mushrooms");
    }

    static boolean cureWayside(Brush b) {
        if (b.unevenness(3) > 3 || CURE.covers(b, 3)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> Clutter.rowboat(p, 0, 0, 1, true);
            case 1 -> {
                p.open(0, 0, 1, BogBlocks.MOSSY_BOG_FENCE);
                p.open(0, 0, 2, LANTERN);
                Clutter.sign(b, p.at(1, 0, 1), p.ahead, "bog.way_" + b.in(1, 3));
            }
            case 2 -> {                                                                                      // a kettle that nobody is watching
                p.open(0, 0, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, b.chance(0.5)));
                p.open(0, 0, 2, Blocks.CAULDRON);
                for (int k = 0; k < 3; k++) p.open(b.in(-2, 2), b.in(1, 2), 1, b.any(BogBlocks.HEARTH_SAGE, BogBlocks.EMBER_THYME, BogBlocks.GLACIER_MINT));
                p.open(2, 0, 1, Clutter.barrel(Direction.UP));
                b.stock(p.at(2, 0, 1), "apothecary_chest");
            }
            case 3 -> peatCutters(p, b, null);
            default -> {
                Clutter.goods(b, p.at(0, 0, 1), 4);
                Town.animal(b, p.at(2, 2, 1), EntityTypes.FROG);
            }
        }
        p.finish();
        return true;
    }

    // ========================================================================= 12. the night watch
    private static final House.Style NIGHT = new House.Style(b -> (b.chance(0.6) ? Blocks.COBBLED_DEEPSLATE : Blocks.STONE_BRICKS).defaultBlockState(), b -> (b.chance(0.9) ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD).defaultBlockState(), () -> Blocks.DARK_OAK_LOG,
        () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.CUT_COPPER_STAIRS.waxed().exposed(), () -> Blocks.CUT_COPPER_SLAB.waxed().exposed(),
        () -> Blocks.CUT_COPPER.waxed().exposed(), () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, StarBlocks.COPPER_OBSERVATORY_LAMP, 0.08);

    static final Town WATCH = new Town(new Settlement.Kind(FrostboundBiomes.ASTRAL_OBSERVATORY_PEAKS, 208, 50, 40, 1.0, 9032, (land, x, z, seed) -> {
        int mx = (x & ~15) + 8, mz = (z & ~15) + 8, mid = land.height(mx, mz), low = mid;
        if (mid < 118) return null;
        Direction front = Direction.NORTH;
        int rough = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int near = land.height(mx + d.getStepX() * 12, mz + d.getStepZ() * 12), far = land.height(mx + d.getStepX() * 26, mz + d.getStepZ() * 26);
            if (Math.abs(near - mid) > 9) rough++;
            if (far < low) {
                low = far;
                front = d;
            }
        }
        return rough > 1 || mid - low < 6 ? null : new Settlement.Site(new BlockPos(mx, mid, mz), front, new int[0], seed);
    }), 24, b -> (b.chance(0.5) ? Blocks.COBBLED_DEEPSLATE : b.chance(0.5) ? Blocks.ANDESITE : Blocks.GRAVEL).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, StarBlocks.COPPER_OBSERVATORY_LAMP,
        new Town.Lot(0, 0, 14, (p, b, s) -> Observatory.grand(b, s.front())), new Town.Lot(-26, -12, 9, Outposts::lodge), new Town.Lot(26, -12, 8, Outposts::lensGrinder), new Town.Lot(24, 12, 6, Outposts::supplyCrane),
        new Town.Lot(-25, 13, 7, Outposts::kennels), new Town.Lot(0, -34, 5, Outposts::weatherMast), new Town.Lot(-40, -32, 6, Outposts::lostCamp));

    private static void lodge(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -10, -7, 9, 8);
        House h = new House(p, NIGHT).wing(-8, -6, 4, 1, 2).wing(0, -3, 7, 5, 1).raise();
        h.door(4, 5).door(-4, 1).hearth(-8, -3, true).ladder(4, -5, 0).windows(1.0);
        Clutter.lectern(b, p.at(-2, -2, 1), p.ahead, "stars");
        h.keep(-2, -2, 1, p.get(-2, -2, 1)).furnish(House.Room.TAVERN, 0, -7, -5, 3, 0, "astronomer_chest").furnish(House.Room.KITCHEN, 0, 1, -2, 6, 4, null).furnish(House.Room.BUNKS, 1, -7, -5, 3, 0, "sailor_trunk")
            .furnish(House.Room.BUNKS, 1, -7, -5, 3, 0, null).weather();
        Clutter.plaque(b, p.at(5, 6, 2), p.ahead, "watch.lodge");
        Clutter.woodpile(p, -3, 3, 1, () -> Blocks.SPRUCE_LOG);
        Clutter.snowman(p, 7, 7, 1, p.ahead);
    }

    private static void lensGrinder(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 8, 7);
        House h = new House(p, NIGHT).wing(-5, -5, 5, 2, 1).raise();
        h.door(-2, 2).hearth(-5, -2, false).windows(1.0);
        for (int k = 0; k < 3; k++) {
            h.keep(-1 + k * 2, -2, 1, Blocks.SPRUCE_FENCE.defaultBlockState());
            p.put(-1 + k * 2, -2, 2, StarBlocks.OBSERVATORY_LENS_GLASS);
        }
        p.put(4, -4, 1, StarBlocks.BRASS_TELESCOPE.get().defaultBlockState().setValue(dev.frostbound.tale.TelescopeBlock.FACING, p.ahead));
        h.furnish(House.Room.WORKSHOP, 0, -4, -4, 4, 1, "astronomer_chest").weather();
        for (int k = 0; k < 4; k++) p.open(-6 + k, 4 + k % 2, 1, k % 2 == 0 ? StarBlocks.WEATHERED_BRASS_BLOCK.get() : Blocks.CUT_COPPER.waxed().unaffected());                    // the next barrel, still in pieces
        Clutter.plaque(b, p.at(-1, 3, 2), p.ahead, "watch.lens");
    }

    private static void supplyCrane(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -5, 5, 4);
        for (int u = -4; u <= 4; u++) for (int v = -3; v <= 5; v++) if (b.isOpen(p.at(u, v, 0)) || p.get(u, v, 0).canOcclude()) p.put(u, v, 0, Blocks.SPRUCE_PLANKS);
        for (int u = -4; u <= 4; u += 4) for (int y = -1; y >= -8; y--) if (b.isOpen(p.at(u, 5, y))) p.put(u, 5, y, Blocks.SPRUCE_LOG); else break;
        Clutter.crane(p, 0, 2, 1, 7, 6);
        Clutter.goods(b, p.at(-3, 0, 1), 6);
        Clutter.goods(b, p.at(3, -1, 1), 5);
        p.open(3, 2, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(3, 2, 1), "astronomer_chest");
        for (int u = -4; u <= 4; u++) if (Math.abs(u) > 1) p.open(u, 5, 1, Blocks.SPRUCE_FENCE);
        Clutter.sign(b, p.at(-2, 3, 1), p.ahead, "watch.crane");
    }

    private static void kennels(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -5, 7, 7);
        for (int k = 0; k < 3; k++) {
            for (int u = 0; u <= 3; u++) for (int v = 0; v <= 3; v++) for (int y = 1; y <= 3; y++) {
                boolean wall = u == 0 || u == 3 || v == 0, roof = y == 3;
                int uu = -6 + k * 5 + u, vv = -4 + v;
                p.put(uu, vv, y, roof ? Plan.slab(() -> Blocks.CUT_COPPER_SLAB.waxed().exposed(), false) : wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : y == 1 && v == 1 ? Blocks.HAY_BLOCK.defaultBlockState() : Brush.AIR);
            }
            Clutter.sign(b, p.at(-5 + k * 5, 1, 1), p.ahead, "watch.dog_" + (k + 1));
            if (k != 1) Town.animal(b, p.at(-4 + k * 5, 2, 1), EntityTypes.WOLF);
        }
        for (int v = 3; v <= 6; v++) for (int u = 0; u <= 1; u++) p.open(u, v, 1, v == 6 ? Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false) : Plan.slab(Blocks.SPRUCE_SLAB, false));
    }

    /** A mast with vanes and bells, and a bench for whoever has to write it all down. */
    private static void weatherMast(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -4, -4, 4, 4);
        for (int y = 1; y <= 11; y++) p.put(0, 0, y, y < 9 ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y) : Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int far = 1; far <= 2; far++) b.open(p.at(0, 0, 7).relative(d, far), Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, d.getAxis()));      // two yards, crossed, with a bell at every end
            b.open(p.at(0, 0, 6).relative(d, 2), TaleBlocks.BRASS_SLEIGH_BELL.get().defaultBlockState());
            if (d.getAxis() == p.right.getAxis()) b.open(p.at(0, 0, 5).relative(d), Blocks.WALL_BANNER.pick(DyeColor.RED).defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, d));
        }
        p.open(2, 2, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.right, false));
        p.open(-2, 2, 1, Blocks.CAULDRON);
        p.open(-3, 0, 1, Blocks.DAYLIGHT_DETECTOR);
        Clutter.sign(b, p.at(0, 3, 1), p.ahead, "watch.mast");
    }

    private static void lostCamp(Plan p, Brush b, Settlement.Site s) {
        Clutter.tent(p, -2, 0, 1, () -> Blocks.WOOL.pick(DyeColor.ORANGE), "astronomer_chest");
        Clutter.tent(p, 4, 1, 1, () -> Blocks.WOOL.pick(DyeColor.ORANGE), null);
        Clutter.fire(p, 1, 5, 1, false);
        Clutter.sign(b, p.at(4, 5, 1), p.ahead, "watch.camp");
        BlockPos flag = p.at(-4, 4, 1);
        if (b.isOpen(flag) && b.isOpen(flag.above()) && b.get(flag.below()).canOcclude()) {
            b.force(flag, Blocks.SPRUCE_LOG.defaultBlockState());
            b.force(flag.above(), Blocks.BANNER.pick(DyeColor.ORANGE).defaultBlockState().setValue(BannerBlock.ROTATION, b.in(0, 15)));
        }
    }

    static boolean watchWayside(Brush b) {
        if (b.unevenness(3) > 4 || WATCH.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> lostCamp(p, b, null);
            case 1 -> {                                                                                      // a stone on the meridian
                p.open(0, 0, 1, StarBlocks.GILDED_CONSTELLATION_TILE);
                p.open(0, 0, 2, Blocks.STONE_BRICK_WALL);
                p.open(0, 0, 3, StarBlocks.COPPER_OBSERVATORY_LAMP);
                Clutter.plaque(b, p.at(0, 1, 1), p.ahead, "watch.meridian");
            }
            case 2 -> {
                for (int y = 1; y <= 3; y++) for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (Math.abs(u) + Math.abs(v) <= 3 - y) p.open(u, v, y, b.any(Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.GRANITE));
                p.open(0, 0, 4, StarBlocks.CELESTIAL_STAR_CRYSTAL);
            }
            case 3 -> Clutter.goods(b, p.at(0, 0, 1), 5);
            default -> {
                p.open(0, 0, 1, StarBlocks.BRASS_TELESCOPE.get().defaultBlockState().setValue(dev.frostbound.tale.TelescopeBlock.FACING, p.ahead));
                p.open(0, -1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
                p.open(1, -1, 1, Plan.candles(1));
            }
        }
        p.finish();
        return true;
    }
}

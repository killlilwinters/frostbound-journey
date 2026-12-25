package dev.frostbound.tale.world;

import dev.frostbound.entity.ModEntities;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The winter post in the birch woods, the wedding feast in the meadow, the baths on the terraces and the chandlers among their candles. What happened to them all is in docs/spec/AM9_stories.md. */
final class Hamlets {
    private Hamlets() {}

    private static BlockState stone(Brush b) {
        return (b.chance(0.6) ? Blocks.COBBLESTONE : b.chance(0.6) ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    // ========================================================================= 1. the winter post
    private static final House.Style BIRCH = new House.Style(Hamlets::stone, b -> TaleBlocks.SILVER_BIRCH_PLANKS.get().defaultBlockState(), () -> Blocks.DARK_OAK_LOG, TaleBlocks.SILVER_BIRCH_PLANKS, TaleBlocks.SILVER_BIRCH_STAIRS,
        TaleBlocks.SILVER_BIRCH_SLAB, TaleBlocks.SILVER_BIRCH_FENCE, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR,
        TaleBlocks.CRIMSON_BERRY_LANTERN, 0.18);

    static final Town POST = new Town(Town.inland(FrostboundBiomes.SLEIGH_BELL_WOODS, 240, 48, 9021, 24, 12), 9,
        b -> (b.chance(0.5) ? Blocks.GRAVEL : b.chance(0.5) ? Blocks.COARSE_DIRT : Blocks.COBBLESTONE).defaultBlockState(), TaleBlocks.SILVER_BIRCH_FENCE, TaleBlocks.CRIMSON_BERRY_LANTERN,
        new Town.Lot(0, -12, 10, Hamlets::postHouse), new Town.Lot(-20, 2, 9, Hamlets::stables), new Town.Lot(20, 0, 9, Hamlets::foundry), new Town.Lot(2, 12, 7, Hamlets::loadedSleigh),
        new Town.Lot(-22, -18, 7, Hamlets::kiln), new Town.Lot(22, -20, 8, Hamlets::woodcutters), new Town.Lot(-10, 24, 5, Hamlets::milestone));

    private static void postHouse(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -11, -8, 11, 10);
        House h = new House(p, BIRCH).wing(-8, -6, 6, 2, 2).wing(1, -3, 8, 5, 1).shed(-8, 2, 1, 5).raise();
        h.door(-3, 2).door(5, 5).hearth(-8, -2, true).ladder(6, -4, 0).windows(1.0);
        // the counter, and behind it a wall of pigeonholes, one for every house in the valley
        for (int u = -6; u <= -1; u++) {
            h.keep(u, -2, 1, u == -4 ? Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true) : TaleBlocks.SILVER_BIRCH_PLANKS.get().defaultBlockState());
            for (int y = 1; y <= 3; y++) p.put(u, -5, y, y == 2 && u % 2 == 0 ? Clutter.barrel(p.ahead) : Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        }
        b.stock(p.at(-2, -5, 2), "post_letters");
        b.stock(p.at(-6, -5, 2), "post_letters");
        Clutter.lectern(b, p.at(0, -1, 1), p.ahead, "post");
        for (int k = 0; k < 7; k++) p.open(b.in(2, 7), b.in(-2, 3), 1, Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.BROWN)).defaultBlockState());   // sacks nobody came for
        h.furnish(House.Room.STORE, 0, 2, -2, 7, 4, "post_parcels").furnish(House.Room.BUNKS, 1, -7, -5, 5, 1, "sailor_trunk").weather();
        for (int u = -7; u <= 0; u += 2) b.open(p.at(u, 5, 3), TaleBlocks.BRASS_SLEIGH_BELL.get().defaultBlockState());
        Clutter.plaque(b, p.at(-2, 3, 2), p.ahead, "post.office");
        Clutter.plaque(b, p.at(4, 6, 2), p.ahead, "post.parcels");
        p.open(-6, 7, 1, Blocks.SPRUCE_FENCE);
        p.open(-6, 7, 2, Clutter.barrel(p.ahead));                                                            // the letter box
        Clutter.goods(b, p.at(8, 7, 1), 5);
        Clutter.snowman(p, 1, 9, 1, p.ahead);
    }

    private static void stables(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -6, 9, 8);
        House h = new House(p, BIRCH.ruined(0.25)).shed(-8, -5, 6, 1).wing(3, -5, 8, 1, 1).raise();
        for (int u = -8; u <= 3; u++) for (int y = 1; y <= 3; y++) p.put(u, -5, y, y == 1 || b.chance(0.92) ? TaleBlocks.SILVER_BIRCH_PLANKS.get().defaultBlockState() : Brush.AIR);
        for (int k = 0; k < 4; k++) {
            int u = -8 + k * 3;
            for (int v = -4; v <= 0; v++) p.put(u, v, 1, TaleBlocks.SILVER_BIRCH_FENCE);
            if (k == 3) break;
            for (int w = 1; w <= 2; w++) p.put(u + w, 0, 1, w == 1 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead) : TaleBlocks.SILVER_BIRCH_FENCE.get().defaultBlockState());
            p.put(u + 1, -4, 1, Blocks.HAY_BLOCK);
            p.put(u + 2, -4, 1, Blocks.CAULDRON);
            if (k != 1) Town.animal(b, p.at(u + 1, -2, 1), ModEntities.REINDEER.get());
            Clutter.plaque(b, p.at(u + 2, 1, 1), p.ahead, "post.stall_" + (k + 1));
        }
        h.door(5, 1).windows(0.8).furnish(House.Room.WORKSHOP, 0, 4, -4, 7, 0, "post_parcels").weather();
        Clutter.woodpile(p, 5, 3, 1, () -> Blocks.DARK_OAK_LOG);
        sleigh(p, -4, 5, 1, false, false);
    }

    /** Where the bells were cast that every driver hung up for a safe journey. */
    private static void foundry(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -7, 9, 9);
        House.Style brick = new House.Style(Hamlets::stone, b2 -> (b2.chance(0.8) ? Blocks.BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), () -> Blocks.DARK_OAK_LOG, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.DARK_OAK_STAIRS,
            () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.DEEPSLATE_TILE_STAIRS, () -> Blocks.DEEPSLATE_TILE_SLAB, () -> Blocks.DEEPSLATE_TILES, () -> Blocks.DARK_OAK_DOOR, () -> Blocks.DARK_OAK_TRAPDOOR,
            TaleBlocks.CRIMSON_BERRY_LANTERN, 0.2);
        House h = new House(p, brick).wing(-6, -6, 3, 1, 1).shed(-6, 1, 6, 6).raise();
        h.door(-2, 1).windows(0.9).hearth(-6, -3, false);
        for (int y = 1; y <= 9; y++) for (int u = 4; u <= 6; u++) for (int v = -5; v <= -3; v++) if (y < 4 || u == 5 && v == -4 || Math.abs(u - 5) + Math.abs(v + 4) == 1 && y < 7) {
            p.put(u, v, y, u == 5 && v == -4 && y > 1 ? Brush.AIR : Blocks.BRICKS.defaultBlockState());
        }
        p.put(5, -3, 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        BlockState brass = StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState();
        for (int u = 0; u <= 4; u++) for (int v = 2; v <= 5; v++) {                                          // the pit, with a bell still in its mould
            boolean rim = u == 0 || u == 4 || v == 2 || v == 5;
            if (rim) continue;
            p.put(u, v, 0, u == 2 ? brass : Blocks.SAND.defaultBlockState());
            p.put(u, v, -1, Blocks.SAND);
        }
        p.put(2, 3, 1, brass);
        for (int u = -5; u <= -1; u++) {                                                                      // a rack of finished ones
            p.open(u, 5, 3, Blocks.DARK_OAK_FENCE);
            if (u % 2 != 0) b.open(p.at(u, 5, 2), TaleBlocks.BRASS_SLEIGH_BELL.get().defaultBlockState());
        }
        p.open(-3, 3, 1, Blocks.CHIPPED_ANVIL);
        p.open(-5, 3, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        h.furnish(House.Room.WORKSHOP, 0, -5, -5, 2, 0, "foundry_store").weather();
        Clutter.plaque(b, p.at(-3, 2, 2), p.ahead, "post.foundry");
    }

    /** Two runners, a box and a bench. {@code over}: it lies on its side, and what it carried lies in the snow. */
    static void sleigh(Plan p, int u, int v, int y, boolean over, boolean loaded) {
        Brush b = p.b;
        Supplier<? extends Block> red = () -> Blocks.CRIMSON_PLANKS;
        if (over) {
            for (int l = -2; l <= 2; l++) for (int h = 0; h <= 2; h++) p.put(u, v + l, y + h, h == 1 && Math.abs(l) < 2 ? red.get().defaultBlockState() : l == 2 || l == -2 ? red.get().defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            for (int h = 0; h <= 2; h += 2) for (int l = -3; l <= 3; l++) p.open(u + 1, v + l, y + h, Blocks.SPRUCE_FENCE);
            for (int k = 0; k < 6; k++) {
                BlockPos q = p.at(u - b.in(1, 4), v + b.in(-3, 3), y);
                if (b.isOpen(q) && b.get(q.below()).canOcclude()) b.force(q, b.chance(0.55) ? Clutter.crate() : Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.BROWN)).defaultBlockState());
            }
            BlockPos gift = p.at(u - 2, v + 1, y);
            if (b.isOpen(gift)) b.force(gift, ModBlocks.RED_GIFT_BLOCK.get().defaultBlockState());
            return;
        }
        for (int side = 0; side <= 3; side += 3) for (int l = -3; l <= 3; l++) p.open(u + side, v + l, y, l == 3 ? Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false) : Plan.slab(Blocks.SPRUCE_SLAB, false));
        for (int w = 0; w <= 3; w++) for (int l = -2; l <= 2; l++) {
            boolean rim = w == 0 || w == 3 || l == -2;
            p.put(u + w, v + l, y + 1, Plan.slab(Blocks.CRIMSON_SLAB, true));
            if (rim) p.put(u + w, v + l, y + 2, l == -2 ? red.get().defaultBlockState() : Plan.slab(Blocks.CRIMSON_SLAB, false));
            else if (loaded && b.chance(0.7)) p.put(u + w, v + l, y + 2, b.chance(0.5) ? Clutter.crate() : Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.GREEN, DyeColor.RED)).defaultBlockState());
        }
        for (int w = 1; w <= 2; w++) if (!loaded) p.put(u + w, v - 1, y + 2, Brush.stairs(() -> Blocks.CRIMSON_STAIRS, p.ahead.getOpposite(), false));
        b.open(p.at(u, v - 2, y + 3), TaleBlocks.CRIMSON_BERRY_LANTERN.get().defaultBlockState());
        for (int l = 4; l <= 6; l++) for (int w = 1; w <= 2; w++) p.open(u + w, v + l, y, l == 5 && w == 1 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Brush.AIR);
    }

    private static void loadedSleigh(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 7, 7);
        sleigh(p, -4, 0, 1, false, true);
        sleigh(p, 3, 1, 1, true, false);
        b.stock(p.at(3, 1, 1), "post_parcels");
        Clutter.sign(b, p.at(0, 5, 1), p.ahead, "post.sleigh");
    }

    /** A mound of turf in which wood turned to charcoal, slowly, under the eye of somebody who slept beside it. */
    private static void kiln(Plan p, Brush b, Settlement.Site s) {
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) for (int y = 0; y <= 4; y++) {
            double d = Math.sqrt(u * u + v * v + y * y * 1.2);
            if (d < 4.4) p.open(u, v, y, d < 3 ? (b.chance(0.2) ? Blocks.COAL_BLOCK : Blocks.STRIPPED_DARK_OAK_WOOD).defaultBlockState() : (b.chance(0.5) ? Blocks.COARSE_DIRT : b.chance(0.5) ? Blocks.PODZOL : Blocks.MOSS_BLOCK).defaultBlockState());
        }
        p.put(0, 0, 4, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        for (int y = 1; y <= 2; y++) p.put(0, 4, y, Brush.AIR);
        Clutter.woodpile(p, 5, -2, 1, () -> Blocks.DARK_OAK_LOG);
        Clutter.tent(p, -3, 9, 1, () -> Blocks.WOOL.pick(DyeColor.BROWN), "sailor_trunk");
        Clutter.sign(b, p.at(2, 6, 1), p.ahead, "post.kiln");
    }

    private static void woodcutters(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 7, 7);
        House h = new House(p, BIRCH.ruined(0.4)).wing(-5, -5, 1, 0, 1).raise();
        h.door(-2, 0).hearth(-5, -3, false).windows(0.8).furnish(House.Room.BUNKS, 0, -4, -4, 0, -1, "sailor_trunk").weather();
        for (int k = 0; k < 4; k++) Clutter.woodpile(p, 2 + k % 2 * 2, -4 + k * 3, 1, k % 2 == 0 ? TaleBlocks.SILVER_BIRCH_LOG : () -> Blocks.DARK_OAK_LOG);
        for (int side = 0; side <= 3; side += 3) p.open(-4 + side, 4, 1, Blocks.SPRUCE_FENCE);                // a saw horse
        for (int w = 0; w <= 3; w++) p.open(-4 + w, 4, 2, Brush.pillar(TaleBlocks.SILVER_BIRCH_LOG, p.right.getAxis()));
        p.open(1, 5, 1, TaleBlocks.STRIPPED_SILVER_BIRCH_LOG.get().defaultBlockState());
    }

    private static void milestone(Plan p, Brush b, Settlement.Site s) {
        p.open(0, 0, 1, Blocks.CHISELED_STONE_BRICKS);
        p.open(0, 0, 2, Blocks.STONE_BRICK_WALL);
        p.open(0, 0, 3, TaleBlocks.CRIMSON_BERRY_LANTERN);
        Clutter.plaque(b, p.at(0, 1, 1), p.ahead, "post.milestone");
    }

    /** Along the old sleigh roads. */
    static boolean postWayside(Brush b) {
        if (b.unevenness(3) > 3 || POST.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 5)) {
            case 0 -> sleigh(p, 0, 0, 1, true, false);
            case 1 -> sleigh(p, -1, 0, 1, false, true);
            case 2 -> {                                                                                      // a hide in the trees, for whoever watches deer
                for (int su = 0; su <= 3; su += 3) for (int sv = 0; sv <= 3; sv += 3) {
                    b.footing(p.at(su, sv, 0), 4, () -> Brush.pillar(TaleBlocks.SILVER_BIRCH_LOG, Direction.Axis.Y));
                    for (int y = 1; y <= 7; y++) p.open(su, sv, y, Brush.pillar(TaleBlocks.SILVER_BIRCH_LOG, Direction.Axis.Y));
                }
                for (int u = -1; u <= 4; u++) for (int v = -1; v <= 4; v++) {
                    boolean rim = u == -1 || u == 4 || v == -1 || v == 4;
                    if (!(rim && b.chance(0.1))) p.open(u, v, 5, TaleBlocks.SILVER_BIRCH_PLANKS);
                    if (rim && !(u == 1 && v == 4)) p.open(u, v, 6, TaleBlocks.SILVER_BIRCH_FENCE);
                    if (b.chance(0.85)) p.open(u, v, 8, Plan.slab(Blocks.SPRUCE_SLAB, false));
                }
                for (int y = 1; y <= 5; y++) p.put(1, 4, y, Plan.ladder(p.ahead));
                p.open(1, 1, 6, Clutter.barrel(Direction.UP));
                b.stock(p.at(1, 1, 6), "sailor_trunk");
            }
            case 3 -> milestone(p, b, null);
            case 4 -> {                                                                                      // a letter box in the middle of nowhere
                p.open(0, 0, 1, Blocks.SPRUCE_FENCE);
                p.open(0, 0, 2, Clutter.barrel(p.ahead));
                b.stock(p.at(0, 0, 2), "post_letters");
                Clutter.sign(b, p.at(1, 0, 1), p.ahead, "post.box");
            }
            default -> {
                Clutter.woodpile(p, 0, 0, 1, TaleBlocks.SILVER_BIRCH_LOG);
                Clutter.snowman(p, 4, 1, 1, p.ahead);
            }
        }
        p.finish();
        return true;
    }

    // ========================================================================= 2. the feast
    private static final Supplier<? extends Block> BLUE_LAMP = TaleBlocks.BELLFLOWER_LAMP;
    private static final House.Style MEADOW = new House.Style(Hamlets::stone, b -> (b.chance(0.92) ? Blocks.CALCITE : Blocks.DIORITE).defaultBlockState(), () -> Blocks.STRIPPED_SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS,
        () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.DARK_PRISMARINE_STAIRS, () -> Blocks.DARK_PRISMARINE_SLAB, () -> Blocks.DARK_PRISMARINE, () -> Blocks.SPRUCE_DOOR, () -> Blocks.SPRUCE_TRAPDOOR, BLUE_LAMP, 0.08);

    static final Town FEAST = new Town(Town.inland(FrostboundBiomes.BELLFLOWER_ICE_MEADOW, 224, 48, 9022, 22, 10), 8,
        b -> (b.chance(0.6) ? Blocks.GRAVEL : b.chance(0.6) ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, BLUE_LAMP,
        new Town.Lot(0, 0, 10, Hamlets::tables), new Town.Lot(0, -19, 7, Hamlets::bandstand), new Town.Lot(-23, -8, 9, Hamlets::beekeeper), new Town.Lot(22, -10, 9, Hamlets::mill),
        new Town.Lot(20, 13, 7, Hamlets::wagons), new Town.Lot(-20, 14, 7, Hamlets::presents), new Town.Lot(0, 20, 5, Hamlets::arch));

    private static void tables(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -10, -8, 10, 9);
        for (int t = -1; t <= 1; t++) {
            int u0 = t * 7;
            for (int v = -6; v <= 5; v++) {
                for (int w = 0; w <= 1; w++) {
                    p.put(u0 + w, v, 1, (v == -6 || v == 5 || v == 0) ? Blocks.SPRUCE_FENCE.defaultBlockState() : Brush.AIR);
                    p.put(u0 + w, v, 2, Plan.slab(Blocks.SPRUCE_SLAB, false));
                }
                int plate = b.in(0, 9);                                                                      // what forty people left on a table
                for (int w = 0; w <= 1; w++) p.put(u0 + w, v, 3, plate == 0 && w == 0 ? BLUE_LAMP.get().defaultBlockState() : plate < 3 ? Plan.candles(b.in(1, 4)) : plate == 3 ? Blocks.FLOWER_POT.defaultBlockState()
                    : Blocks.CARPET.pick(v % 3 == 0 ? DyeColor.LIGHT_BLUE : DyeColor.WHITE).defaultBlockState());
                for (int side = 0; side < 2; side++) if (v % 2 == 0 && b.chance(0.85)) {
                    boolean over = b.chance(0.14);
                    p.put(side == 0 ? u0 - 1 : u0 + 2, v, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, side == 0 ? p.right.getOpposite() : p.right, over));
                }
            }
            Clutter.sign(b, p.at(u0, 7, 1), p.ahead, "feast.table_" + (t + 2));
        }
        // the cake, three tiers, one slice gone; and two chairs that nobody has sat on
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) p.put(3 + u, -7 + v, 1, ModBlocks.WHITE_ICING_BLOCK);
        for (int u = 0; u <= 1; u++) p.put(3 + u, -7, 2, ModBlocks.WHITE_ICING_BLOCK);
        p.put(3, -7, 3, Blocks.CAKE.defaultBlockState().setValue(net.minecraft.world.level.block.CakeBlock.BITES, 1));
        for (int k = 0; k < 2; k++) p.put(-4 + k, -7, 1, Brush.stairs(() -> Blocks.QUARTZ_STAIRS, p.ahead.getOpposite(), false));
        for (int u = -9; u <= 9; u += 9) for (int v = -7; v <= 8; v += 15) {
            for (int y = 1; y <= 4; y++) p.open(u, v, y, y < 4 ? Blocks.SPRUCE_FENCE.defaultBlockState() : BLUE_LAMP.get().defaultBlockState());
        }
        Clutter.lectern(b, p.at(-6, -7, 1), p.ahead, "feast");
        for (int k = 0; k < 2; k++) Town.animal(b, p.at(-8 + k * 16, 0, 1), EntityTypes.RABBIT);
    }

    private static void bandstand(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -6, 7, 7);
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            double d = Math.max(Math.max(Math.abs(u), Math.abs(v)), (Math.abs(u) + Math.abs(v)) * 0.71);
            if (d > 4.3) continue;
            p.put(u, v, 1, Blocks.SPRUCE_PLANKS);
            boolean rim = d > 3.4;
            boolean pole = rim && (Math.abs(u) == 4 && Math.abs(v) == 2 || Math.abs(v) == 4 && Math.abs(u) == 2);
            if (rim && v < 4) p.put(u, v, 2, Blocks.SPRUCE_FENCE);
            if (pole) for (int y = 2; y <= 4; y++) p.put(u, v, y, Blocks.STRIPPED_SPRUCE_LOG);
            int y = 5 + (int) Math.max(0, Math.round(4.2 - d) / 2);
            p.put(u, v, y, d < 0.8 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Plan.slab(Blocks.DARK_PRISMARINE_SLAB, (int) Math.round(4.2 - d) % 2 == 0 ? false : true));
        }
        for (int u = -1; u <= 1; u++) p.put(u, 5, 1, Plan.slab(Blocks.SPRUCE_SLAB, false));
        for (int k = 0; k < 5; k++) {                                                                        // five players, five stools, four instruments
            int u = k - 2, v = -2 + Math.abs(k - 2) % 2;
            p.put(u * 1, v, 2, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), false));
            if (k != 3) p.put(u, v + 1, 2, k % 2 == 0 ? Blocks.NOTE_BLOCK.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        b.hang(p.at(0, 0, 5), 0, BLUE_LAMP);
        for (int u = -6; u <= 6; u++) for (int v = 6; v <= 12; v++) {                                         // the dance floor
            if (Math.hypot(u, (v - 9) * 1.2) > 5.2) continue;
            BlockPos q = p.at(u, v, 0);
            if (b.isOpen(q.above())) b.force(q, (Math.floorMod(u + v, 2) == 0 ? Blocks.SPRUCE_PLANKS : TaleBlocks.SILVER_BIRCH_PLANKS.get()).defaultBlockState());
        }
        Clutter.plaque(b, p.at(3, 5, 1), p.ahead, "feast.band");
    }

    private static void beekeeper(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -7, 9, 9);
        House h = new House(p, MEADOW).wing(-6, -6, 3, 1, 1).wing(-1, -3, 4, 5, 2).raise();
        h.door(2, 5).door(-4, 1).hearth(-6, -3, true).ladder(4, 0, 0).windows(1.0);
        h.furnish(House.Room.KITCHEN, 0, -5, -5, -1, 0, "honey_store").furnish(House.Room.PARLOUR, 0, 0, -2, 3, 4, null).furnish(House.Room.BUNKS, 1, 0, -2, 3, 4, "bride_chest").weather();
        Clutter.plaque(b, p.at(3, 6, 2), p.ahead, "feast.bees");
        for (int k = 0; k < 6; k++) {
            int u = 6 + k % 2 * 2, v = -5 + k / 2 * 3;
            p.open(u, v, 1, Blocks.SPRUCE_FENCE);
            p.open(u, v, 2, k == 4 ? Blocks.BEEHIVE.defaultBlockState() : Blocks.BEE_NEST.defaultBlockState());
            if (b.chance(0.5)) p.open(u, v, 3, Plan.slab(Blocks.SPRUCE_SLAB, false));
        }
        for (int u = -7; u <= -3; u++) for (int v = 4; v <= 7; v++) if (b.chance(0.8)) p.open(u, v, 1, b.any(TaleBlocks.SNOWDROP_CLUSTER, TaleBlocks.FROSTBELL, TaleBlocks.FROST_CROCUS));
    }

    /** The wheel stands in a sheet of ice. */
    private static void mill(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 9, 8);
        House h = new House(p, MEADOW.ruined(0.2)).wing(-5, -5, 2, 2, 2).raise();
        h.door(-2, 2).ladder(-5, -2, 0).windows(1.0);
        for (int v = -7; v <= 6; v++) for (int u = 4; u <= 6; u++) {                                           // the race
            p.put(u, v, 0, Blocks.PACKED_ICE);
            p.put(u, v, -1, Blocks.PACKED_ICE);
        }
        for (int v = -6; v <= 3; v++) for (int y = -1; y <= 8; y++) {
            double d = Math.hypot(v + 1.5, y - 3.5);
            boolean ring = Math.abs(d - 4.2) < 0.55, spoke = d < 4.2 && (Math.abs(v + 1.5 - (y - 3.5)) < 0.8 || Math.abs(v + 1.5 + (y - 3.5)) < 0.8);
            if (ring || spoke) p.put(5, v, y, ring ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_LOG);
        }
        p.put(4, -1, 3, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.right.getAxis()));
        p.put(3, -1, 3, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.right.getAxis()));
        for (int k = 0; k < 5; k++) b.icicle(p.at(5, b.in(-5, 2), b.in(0, 2)), 2);
        h.keep(-1, -2, 1, Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        h.furnish(House.Room.STORE, 0, -4, -4, 1, 1, "honey_store").furnish(House.Room.STORE, 1, -4, -4, 1, 1, null).weather();
        Clutter.plaque(b, p.at(-1, 3, 2), p.ahead, "feast.mill");
        Clutter.cart(p, -6, 6, 1, true);
    }

    private static void wagons(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -7, 7, 7);
        DyeColor[] cloth = {DyeColor.LIGHT_BLUE, DyeColor.WHITE, DyeColor.RED};
        for (int k = 0; k < 3; k++) {                                                                          // covered wagons of the guests
            int u0 = -6 + k * 5, v0 = k % 2 * 3 - 2;
            for (int u = 0; u <= 2; u++) for (int v = 0; v <= 4; v++) {
                p.put(u0 + u, v0 + v, 2, Blocks.SPRUCE_PLANKS);
                if (u != 1) p.put(u0 + u, v0 + v, 3, Blocks.WOOL.pick(cloth[k]).defaultBlockState());
                if (u != 1 || v == 0) p.put(u0 + u, v0 + v, 4, Blocks.WOOL.pick(cloth[k]).defaultBlockState());
                if (u == 1) p.put(u0 + 1, v0 + v, 5, Blocks.CARPET.pick(cloth[k]).defaultBlockState());
                if (u == 1 && v > 0) p.put(u0 + 1, v0 + v, 4, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.ahead.getAxis()));          // the pole the cloth lies on
                if (u == 1 && v == 2) p.put(u0 + 1, v0 + v, 3, Plan.hung(BLUE_LAMP));
            }
            for (int side = 0; side <= 1; side++) for (int v = 0; v <= 4; v += 4) p.put(side == 0 ? u0 - 1 : u0 + 3, v0 + v, 1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true)
                .setValue(HorizontalDirectionalBlock.FACING, side == 0 ? p.right.getOpposite() : p.right));
            for (int v = 0; v <= 4; v += 4) p.put(u0 + 1, v0 + v, 1, Blocks.SPRUCE_LOG);
            p.put(u0 + 1, v0 + 1, 3, k == 1 ? Clutter.barrel(Direction.UP) : Clutter.crate());
            if (k == 1) b.stock(p.at(u0 + 1, v0 + 1, 3), "sailor_trunk");
        }
        Clutter.fire(p, 0, 6, 1, false);
    }

    /** A table of presents. Two of them are for whoever finds them. */
    private static void presents(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -5, 6, 6);
        House h = new House(p, MEADOW).shed(-5, -3, 5, 3).raise();
        for (int u = -3; u <= 3; u++) {
            p.put(u, -1, 1, Math.abs(u) == 3 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState());
            p.put(u, -1, 2, Plan.slab(Blocks.SPRUCE_SLAB, true));
            if (Math.abs(u) % 2 == 1) p.put(u, -1, 3, u == 1 ? ModBlocks.GOLD_GIFT_BLOCK.get().defaultBlockState() : u == -1 ? ModBlocks.BLUE_GIFT_BLOCK.get().defaultBlockState() : Clutter.crate());
        }
        // the quilt from the downs, on its frame, with one patch still missing
        for (int u = -2; u <= 2; u++) for (int y = 1; y <= 3; y++) p.put(u, -3, y, u == 1 && y == 2 ? Brush.AIR : WoolBlocks.QUILTED_TURF.get(Math.floorMod(u * 2 + y, 5)).get().defaultBlockState());
        Clutter.sign(b, p.at(4, 0, 1), p.ahead, "feast.presents");
        h.half();
    }

    private static void arch(Plan p, Brush b, Settlement.Site s) {
        for (int u = -4; u <= 4; u++) for (int v = 0; v <= 1; v++) {
            double y = 6.4 * Math.sqrt(Math.max(0, 1 - u * u / 20.0)), next = 6.4 * Math.sqrt(Math.max(0, 1 - (Math.abs(u) + 1) * (Math.abs(u) + 1) / 20.0));
            for (int h = Math.max(1, (int) Math.round(next)); h <= Math.max(1, Math.round(y)); h++) p.open(u, v, h, b.chance(0.35) ? TaleBlocks.BELLFLOWER_PETAL_BLOCK.get().defaultBlockState() : Blocks.SPRUCE_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        }
        for (int v = -3; v <= 4; v++) for (int u = -1; u <= 1; u++) if (u == 0 || b.chance(0.3)) p.open(u, v, 1, Blocks.CARPET.pick(u == 0 ? DyeColor.WHITE : DyeColor.LIGHT_BLUE).defaultBlockState());
        Clutter.sign(b, p.at(3, 3, 1), p.ahead, "feast.arch");
    }

    static boolean feastWayside(Brush b) {
        if (b.unevenness(3) > 2 || FEAST.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> {                                                                                      // hives by themselves
                for (int k = 0; k < 3; k++) {
                    p.open(k * 2, k % 2, 1, Blocks.SPRUCE_FENCE);
                    p.open(k * 2, k % 2, 2, Blocks.BEE_NEST);
                }
                if (b.chance(0.5)) Clutter.sign(b, p.at(1, 2, 1), p.ahead, "feast.hive");
            }
            case 1 -> {                                                                                      // lunch, some time ago
                for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) p.open(u, v, 1, Blocks.CARPET.pick((u + v) % 2 == 0 ? DyeColor.RED : DyeColor.WHITE).defaultBlockState());
                p.put(0, 0, 1, Blocks.CAKE.defaultBlockState().setValue(net.minecraft.world.level.block.CakeBlock.BITES, b.in(1, 5)));
                p.open(2, 1, 1, Clutter.barrel(Direction.UP));
                b.stock(p.at(2, 1, 1), "honey_store");
            }
            case 2 -> Clutter.cart(p, 0, 1, 1, true);
            case 3 -> {                                                                                      // flowers on a stone
                p.open(0, 0, 1, Blocks.CHISELED_STONE_BRICKS);
                p.open(0, 0, 2, Plan.candles(2));
                for (int k = 0; k < 6; k++) p.open(b.in(-2, 2), b.in(-2, 2), 1, b.any(TaleBlocks.SNOWDROP_CLUSTER, TaleBlocks.FROSTBELL));
            }
            default -> {
                for (int k = 0; k < 4; k++) {                                                                  // the way to the feast is marked
                    int v = k * 5;
                    BlockPos q = p.at(0, v, 0);
                    int y = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                    if (y == Settlement.NONE) continue;
                    b.open(q.atY(y + 1), Blocks.SPRUCE_FENCE.defaultBlockState());
                    b.open(q.atY(y + 2), BLUE_LAMP.get().defaultBlockState());
                }
            }
        }
        p.finish();
        return true;
    }

    // ========================================================================= 3. the baths
    private static final Supplier<? extends Block> SHRINE_LAMP = () -> Blocks.LANTERN;
    private static final House.Style BATHS = new House.Style(b -> (b.chance(0.75) ? TaleBlocks.CARVED_TERRACE_STONE : TaleBlocks.FROSTED_LIMESTONE).get().defaultBlockState(),
        b -> (b.chance(0.9) ? Blocks.CALCITE.defaultBlockState() : TaleBlocks.FROSTED_LIMESTONE.get().defaultBlockState()), TaleBlocks.BONSAI_PINE_LOG, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB,
        () -> Blocks.SPRUCE_FENCE, () -> Blocks.CUT_COPPER_STAIRS.waxed().weathered(), () -> Blocks.CUT_COPPER_SLAB.waxed().weathered(), () -> Blocks.CUT_COPPER.waxed().weathered(), () -> Blocks.SPRUCE_DOOR,
        () -> Blocks.SPRUCE_TRAPDOOR, SHRINE_LAMP, 0.10);

    static final Town BATH_HOUSES = new Town(Town.inland(FrostboundBiomes.SNOWGLOBE_TERRACES, 208, 44, 9023, 18, 18), 14,
        b -> (b.chance(0.7) ? TaleBlocks.CARVED_TERRACE_STONE : TaleBlocks.FROSTED_LIMESTONE).get().defaultBlockState(), TaleBlocks.CARVED_TERRACE_WALL, SHRINE_LAMP,
        new Town.Lot(0, 0, 9, Hamlets::inn), new Town.Lot(-19, 4, 6, Hamlets::bath), new Town.Lot(19, 2, 6, Hamlets::bath), new Town.Lot(2, 19, 6, Hamlets::teaHouse), new Town.Lot(-17, -15, 6, Hamlets::nursery),
        new Town.Lot(18, -16, 6, Hamlets::bath), new Town.Lot(-15, 20, 4, Hamlets::towels));

    private static void inn(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -9, -7, 9, 8);
        House h = new House(p, BATHS).wing(-7, -6, 7, 0, 2).wing(-3, -3, 3, 5, 1).raise();
        h.door(0, 5).hearth(-7, -3, true).ladder(7, -3, 0).windows(1.0);
        Clutter.lectern(b, p.at(-1, 1, 1), p.ahead, "guests");
        h.keep(-1, 1, 1, p.get(-1, 1, 1)).furnish(House.Room.TAVERN, 0, -6, -5, 6, -1, "bath_store").furnish(House.Room.BUNKS, 1, -6, -5, 6, -1, "sailor_trunk").furnish(House.Room.BUNKS, 1, -6, -5, 6, -1, null).weather();
        Clutter.plaque(b, p.at(1, 6, 2), p.ahead, "baths.inn");
        for (int k = 0; k < 2; k++) {
            p.open(-5 + k * 10, 4, 1, TaleBlocks.CARVED_TERRACE_STONE);
            p.open(-5 + k * 10, 4, 2, TaleBlocks.BONSAI_PINE_LOG);
            for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (Math.abs(u) + Math.abs(v) < 2) p.open(-5 + k * 10 + u, 4 + v, 3, TaleBlocks.SNOW_DUSTED_BONSAI_LEAVES);
        }
    }

    /** A pool under a roof on four posts, a bench, a rail for towels. The water is still hot. */
    private static void bath(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        House h = new House(p, BATHS).shed(-5, -5, 5, 4).raise();
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 3; v++) {
            p.put(u, v, 0, TaleBlocks.CARVED_TERRACE_STONE);
            boolean pool = Math.abs(u) <= 2 && v >= -3 && v <= 1, rim = Math.abs(u) <= 3 && v >= -4 && v <= 2;
            if (pool) {
                p.put(u, v, 0, TaleBlocks.THERMAL_SPRING_WATER);
                p.put(u, v, -1, TaleBlocks.THERMAL_SPRING_WATER);
                p.put(u, v, -2, TaleBlocks.FROSTED_LIMESTONE);
            } else if (rim && b.chance(0.3)) p.open(u, v, 1, b.chance(0.5) ? Plan.candles(b.in(1, 3)) : Blocks.CARPET.pick(b.any(DyeColor.WHITE, DyeColor.CYAN)).defaultBlockState());
        }
        for (int u = -4; u <= 4; u += 8) for (int v = -2; v <= 1; v++) p.open(u, v, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, u > 0 ? p.right : p.right.getOpposite(), false));
        for (int u = -3; u <= 3; u++) if (b.chance(0.6)) {
            p.open(u, -5, 1, Blocks.SPRUCE_FENCE);
            p.open(u, -5, 2, Blocks.CARPET.pick(b.any(DyeColor.WHITE, DyeColor.LIGHT_BLUE, DyeColor.CYAN)).defaultBlockState());
        }
        b.hang(p.at(0, -1, 6), 1, SHRINE_LAMP);
        Clutter.sign(b, p.at(3, 5, 1), p.ahead, "baths.rule_" + b.in(1, 3));
        h.weather();
    }

    private static void teaHouse(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        House h = new House(p, BATHS).wing(-4, -4, 4, 3, 1).raise();
        for (int u = -1; u <= 1; u++) for (int y = 1; y <= 3; y++) p.put(u, 3, y, Brush.AIR);                    // open to the view
        h.windows(1.0);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 2; v++) p.open(u, v, 1, Blocks.CARPET.pick(DyeColor.GREEN).defaultBlockState());
        for (int k = 0; k < 2; k++) {
            int u = -2 + k * 4;
            p.put(u, 0, 1, Plan.slab(Blocks.SPRUCE_SLAB, true));
            p.put(u, 0, 2, k == 0 ? Blocks.FLOWER_POT.defaultBlockState() : Plan.candles(2));
        }
        p.put(0, -3, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        p.put(-3, -3, 1, Clutter.barrel(p.ahead));
        b.stock(p.at(-3, -3, 1), "bath_store");
        h.weather();
        Clutter.plaque(b, p.at(3, 4, 2), p.ahead, "baths.tea");
    }

    private static void nursery(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        for (int k = 0; k < 9; k++) {
            int u = -4 + k % 3 * 4, v = -4 + k / 3 * 4, h = b.in(1, 2);
            p.put(u, v, 1, TaleBlocks.CARVED_TERRACE_STONE);
            if (k == 5) continue;                                                                            // one was sold
            for (int y = 2; y <= 1 + h; y++) p.put(u, v, y, TaleBlocks.BONSAI_PINE_LOG);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (Math.abs(x) + Math.abs(z) < 2 || b.chance(0.3)) p.open(u + x, v + z, 2 + h, TaleBlocks.SNOW_DUSTED_BONSAI_LEAVES);
        }
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v += 12) if (Math.abs(u) > 1) p.open(u, v, 1, TaleBlocks.CARVED_TERRACE_WALL);
        Clutter.sign(b, p.at(2, 5, 1), p.ahead, "baths.bonsai");
    }

    private static void towels(Plan p, Brush b, Settlement.Site s) {
        for (int row = 0; row < 3; row++) for (int u = -3; u <= 3; u++) {
            p.open(u, row * 2 - 2, 1, Blocks.SPRUCE_FENCE);
            if (b.chance(0.7)) p.open(u, row * 2 - 2, 2, Blocks.CARPET.pick(b.any(DyeColor.WHITE, DyeColor.LIGHT_BLUE, DyeColor.CYAN, DyeColor.PINK)).defaultBlockState());
        }
        Clutter.sign(b, p.at(0, 4, 1), p.ahead, "baths.towels");
    }

    static boolean bathWayside(Brush b) {
        if (b.unevenness(2) > 2 || BATH_HOUSES.covers(b, 3)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 3)) {
            case 0 -> {
                p.open(0, 0, 1, TaleBlocks.CARVED_TERRACE_WALL);
                p.open(0, 0, 2, SHRINE_LAMP);
            }
            case 1 -> {
                for (int u = 0; u <= 2; u++) p.open(u, 0, 1, Brush.stairs(TaleBlocks.CARVED_TERRACE_STAIRS, p.ahead.getOpposite(), false));
                p.open(-1, 0, 1, TaleBlocks.CARVED_TERRACE_STONE);
                p.open(-1, 0, 2, Plan.candles(b.in(1, 3)));
            }
            case 2 -> {                                                                                      // a cairn, one stone from everybody who came up here
                for (int y = 1; y <= 3; y++) for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (Math.abs(u) + Math.abs(v) <= 3 - y) p.open(u, v, y, y == 3 ? TaleBlocks.CARVED_TERRACE_WALL : TaleBlocks.FROSTED_LIMESTONE);
            }
            default -> Clutter.sign(b, p.at(0, 0, 1), p.ahead, "baths.way");
        }
        p.finish();
        return true;
    }

    // ========================================================================= 4. the chandlers
    private static final Supplier<? extends Block> WAX_LAMP = CandleBlocks.STORMPROOF_WAX_LANTERN;
    private static final House.Style CHANDLERS = new House.Style(Hamlets::stone, b -> (b.chance(0.9) ? Blocks.OAK_PLANKS : Blocks.STRIPPED_OAK_WOOD).defaultBlockState(), CandleBlocks.BEESWAX_PILLAR_BLOCK, () -> Blocks.SPRUCE_PLANKS,
        () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.BRICK_STAIRS, () -> Blocks.BRICK_SLAB, () -> Blocks.BRICKS, () -> Blocks.OAK_DOOR, () -> Blocks.OAK_TRAPDOOR, WAX_LAMP, 0.12);

    static final Town GUILD = new Town(Town.inland(FrostboundBiomes.CANDLELIT_WAXWOOD, 224, 46, 9024, 22, 13), 10,
        b -> (b.chance(0.5) ? CandleBlocks.GOLDEN_WAX_BLOCK.get() : b.chance(0.5) ? Blocks.COARSE_DIRT : Blocks.GRAVEL).defaultBlockState(), () -> Blocks.SPRUCE_FENCE, WAX_LAMP,
        new Town.Lot(0, -12, 10, Hamlets::guildHouse), new Town.Lot(-18, 2, 7, Hamlets::vats), new Town.Lot(18, 0, 7, Hamlets::skeps), new Town.Lot(0, 10, 8, Hamlets::vigil), new Town.Lot(-19, -20, 6, Hamlets::watchHut),
        new Town.Lot(20, -20, 6, Hamlets::watchHut), new Town.Lot(-16, 20, 6, Hamlets::pilgrims));

    private static void guildHouse(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -11, -8, 11, 8);
        House h = new House(p, CHANDLERS).wing(-9, -6, 5, 2, 2).wing(1, -4, 9, 5, 1).raise();
        h.door(-4, 2).door(5, 5).hearth(-9, -2, true).ladder(5, -4, 0).windows(1.0);
        for (int k = 0; k < 6; k++) {                                                                          // long rods with candles hung from them to set
            int u = -7 + k * 2;
            p.put(u, -3, 3, Blocks.SPRUCE_FENCE);
            h.keep(u, -3, 1, CandleBlocks.TAPER_CANDLE_SAPLING.get().defaultBlockState());
        }
        Clutter.lectern(b, p.at(-1, 0, 1), p.ahead, "candles");
        h.keep(-1, 0, 1, p.get(-1, 0, 1)).furnish(House.Room.WORKSHOP, 0, -8, -5, 4, 1, "chandler_store").furnish(House.Room.STORE, 0, 6, -3, 8, 4, "chandler_store").furnish(House.Room.BUNKS, 1, -8, -5, 4, 1, null).weather();
        Clutter.plaque(b, p.at(-3, 3, 2), p.ahead, "wax.guild");
        for (int k = 0; k < 2; k++) p.open(-6 + k * 4, 4, 1, CandleBlocks.EVERBURNING_HEARTH_CANDLE);
    }

    private static void vats(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -7, -6, 7, 7);
        House h = new House(p, CHANDLERS).shed(-6, -5, 6, 3).raise();
        for (int k = 0; k < 3; k++) {                                                                          // three great kettles over their fires
            int u0 = -4 + k * 4;
            for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
                boolean rim = Math.abs(u) + Math.abs(v) > 0;
                p.put(u0 + u, -2 + v, 1, u == 0 && v == 0 ? Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, k == 1) : Math.abs(u) + Math.abs(v) == 2 ? Blocks.BRICKS.defaultBlockState() : Brush.AIR);
                p.put(u0 + u, -2 + v, 2, rim ? Blocks.CUT_COPPER.waxed().exposed().defaultBlockState() : k == 2 ? CandleBlocks.CRIMSON_WAX_BLOCK.get().defaultBlockState() : CandleBlocks.GOLDEN_WAX_BLOCK.get().defaultBlockState());
                if (!rim) p.put(u0, -2, 3, CandleBlocks.MOLTEN_WAX_PUDDLE);
            }
        }
        for (int u = -5; u <= 5; u += 2) p.open(u, 2, 1, u % 4 == 1 ? Blocks.CAULDRON.defaultBlockState() : CandleBlocks.TAPER_CANDLE_SAPLING.get().defaultBlockState());
        h.weather();
        Clutter.sign(b, p.at(0, 5, 1), p.ahead, "wax.vats");
    }

    private static void skeps(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -6, 6, 6);
        for (int row = 0; row < 3; row++) {
            for (int u = -5; u <= 5; u++) p.open(u, -4 + row * 4, 1, Plan.slab(Blocks.SPRUCE_SLAB, false));
            for (int u = -4; u <= 4; u += 2) {
                p.put(u, -4 + row * 4, 1, Blocks.SPRUCE_PLANKS);
                p.open(u, -4 + row * 4, 2, b.chance(0.8) ? Blocks.BEE_NEST : Blocks.HAY_BLOCK);
            }
        }
        p.open(-5, 6, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-5, 6, 1), "honey_store");
        Clutter.sign(b, p.at(3, 6, 1), p.ahead, "wax.bees");
    }

    /** One candle for each ship that did not come home. Somebody has kept them burning. */
    private static void vigil(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -8, -7, 8, 8);
        for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) if (Math.hypot(u, v) < 7.3 && b.chance(0.85)) p.put(u, v, 0, (Math.hypot(u, v) < 2.5 ? CandleBlocks.GOLDEN_WAX_BLOCK.get() : b.chance(0.6) ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE));
        for (int k = 0; k < 9; k++) {
            double a = k * 2 * Math.PI / 9;
            int u = (int) Math.round(6 * Math.sin(a)), v = (int) Math.round(6 * Math.cos(a)), h = 2 + k * 5 % 3;
            for (int y = 1; y <= h; y++) p.put(u, v, y, Brush.pillar(k % 3 == 0 ? CandleBlocks.CRIMSON_WAX_BLOCK : CandleBlocks.BEESWAX_PILLAR_BLOCK, Direction.Axis.Y));
            p.put(u, v, h + 1, CandleBlocks.EVERBURNING_HEARTH_CANDLE);
            Direction out = Math.abs(u) > Math.abs(v) ? u > 0 ? p.right : p.right.getOpposite() : v > 0 ? p.ahead : p.ahead.getOpposite();
            Clutter.plaque(b, p.at(u, v, 1).relative(out.getOpposite()), out.getOpposite(), "wax.ship_" + (k + 1));
        }
        for (int y = 1; y <= 3; y++) p.put(0, 0, y, Brush.pillar(CandleBlocks.BEESWAX_PILLAR_BLOCK, Direction.Axis.Y));
        p.put(0, 0, 4, CandleBlocks.GIANT_WICK_FLAME);
        for (int k = 0; k < 7; k++) p.open(b.in(-3, 3), b.in(-3, 3), 1, b.chance(0.5) ? CandleBlocks.TAPER_CANDLE_SAPLING.get().defaultBlockState() : Plan.candles(b.in(1, 4)));
    }

    private static void watchHut(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -5, -5, 5, 5);
        House h = new House(p, CHANDLERS.ruined(0.3)).wing(-3, -4, 3, 1, 1).raise();
        h.door(0, 1).hearth(-3, -2, b.chance(0.5)).windows(1.0).furnish(House.Room.BUNKS, 0, -2, -3, 2, 0, "chandler_store").weather();
        Clutter.woodpile(p, 4, -2, 1, () -> Blocks.SPRUCE_LOG);
        for (int k = 0; k < 3; k++) p.open(b.in(-4, 4), 3, 1, CandleBlocks.TAPER_CANDLE_SAPLING);
    }

    private static void pilgrims(Plan p, Brush b, Settlement.Site s) {
        Town.terrace(p, -6, -5, 6, 7);
        Clutter.tent(p, -3, 0, 1, () -> Blocks.WOOL.pick(DyeColor.WHITE), "sailor_trunk");
        Clutter.tent(p, 3, -1, 1, () -> Blocks.WOOL.pick(DyeColor.YELLOW), null);
        Clutter.fire(p, 0, 4, 1, true);
        Clutter.sign(b, p.at(4, 5, 1), p.ahead, "wax.pilgrims");
        Clutter.goods(b, p.at(-5, 4, 1), 4);
    }

    static boolean guildWayside(Brush b) {
        if (b.unevenness(3) > 3 || GUILD.covers(b, 4)) return false;
        Plan p = new Plan(b, b.at(), b.side());
        switch (b.in(0, 4)) {
            case 0 -> {
                Clutter.tent(p, 0, 0, 1, () -> Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.YELLOW, DyeColor.RED)), b.chance(0.5) ? "sailor_trunk" : null);
                Clutter.fire(p, 0, 4, 1, b.chance(0.5));
            }
            case 1 -> {
                Clutter.cart(p, 0, 0, 1, false);
                for (int k = 0; k < 3; k++) p.open(k % 2, -k, 2, CandleBlocks.BEESWAX_PILLAR_BLOCK);
            }
            case 2 -> {
                p.open(0, 0, 1, Blocks.COBBLESTONE_WALL);
                p.open(0, 0, 2, Blocks.COBBLESTONE_SLAB);
                p.open(0, 0, 3, Plan.candles(4));
                Clutter.sign(b, p.at(1, 1, 1), p.ahead, "wax.wish_" + b.in(1, 3));
            }
            case 3 -> {
                for (int k = 0; k < 3; k++) {
                    p.open(k * 2 - 2, 0, 1, Blocks.SPRUCE_PLANKS);
                    p.open(k * 2 - 2, 0, 2, Blocks.BEE_NEST);
                }
            }
            default -> {
                for (int k = 0; k < 8; k++) p.open(b.in(-3, 3), b.in(-3, 3), 1, CandleBlocks.TAPER_CANDLE_SAPLING);
                p.open(0, 0, 1, Clutter.crate());
                if (b.chance(0.5)) Town.animal(b, p.at(1, 1, 1), ModEntities.TALLOW_MIMIC.get());
            }
        }
        p.finish();
        return true;
    }
}

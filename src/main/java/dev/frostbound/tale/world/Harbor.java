package dev.frostbound.tale.world;

import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The harbour of the fjord and the cove round the corner. The harbour is a town on stilts along the foot of the cliffs: its lots and its quay are laid out once for
 * the whole town (see {@link Settlement}), every chunk builds what stands in it. Its people left in one night; the lamps are still lit.
 */
final class Harbor {
    private static final Supplier<? extends Block> LAMP = HarborBlocks.HARBOR_STORM_LANTERN, SAIL = HarborBlocks.FROST_RIMED_SAIL, NET = HarborBlocks.HANGING_FISHING_NET, SLATE = HarborBlocks.FJORD_SLATE;
    private static final int DECK = 65, LOT = 16, LOTS = 3, DEEP = 11, NONE = Settlement.NONE;

    private static final Function<Brush, BlockState> STONE = b -> (b.chance(0.75) ? SLATE.get() : b.chance(0.5) ? Blocks.COBBLED_DEEPSLATE : Blocks.STONE_BRICKS).defaultBlockState();
    private static final House.Style TIMBER = new House.Style(STONE, b -> (b.chance(0.88) ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD).defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_PLANKS,
        () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.DARK_OAK_STAIRS, () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.SPRUCE_DOOR,
        () -> Blocks.SPRUCE_TRAPDOOR, LAMP, 0.22);
    /** Whitewashed between dark timber, under slates: the houses of those who had something to say. */
    private static final House.Style PLASTER = new House.Style(STONE, b -> (b.chance(0.93) ? Blocks.CALCITE : Blocks.DIORITE).defaultBlockState(), () -> Blocks.DARK_OAK_LOG, () -> Blocks.SPRUCE_PLANKS,
        () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.DEEPSLATE_TILE_STAIRS, () -> Blocks.DEEPSLATE_TILE_SLAB, () -> Blocks.DEEPSLATE_TILES, () -> Blocks.DARK_OAK_DOOR,
        () -> Blocks.DARK_OAK_TRAPDOOR, LAMP, 0.10);
    private static final House.Style DRIFTWOOD = new House.Style(b -> (b.chance(0.6) ? Blocks.COBBLED_DEEPSLATE : Blocks.DARK_OAK_PLANKS).defaultBlockState(),
        b -> (b.chance(0.6) ? Blocks.DARK_OAK_PLANKS : b.chance(0.6) ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_DARK_OAK_WOOD).defaultBlockState(), () -> Blocks.DARK_OAK_LOG, () -> Blocks.DARK_OAK_PLANKS, () -> Blocks.DARK_OAK_STAIRS,
        () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_PLANKS, () -> Blocks.DARK_OAK_DOOR, () -> Blocks.DARK_OAK_TRAPDOOR, LAMP, 0.38);

    // ------------------------------------------------------------------------- where
    /** A bay under a cliff with open sea before it. {@code lie[k]} is where the ground ends, lot by lot, counted seaward from the heart. */
    static final Settlement.Kind HARBOR = new Settlement.Kind(FrostboundBiomes.FROZEN_LANTERN_FJORD, 208, 64, 26, 1.0, 9001, (land, x, z, seed) -> shore(land, x, z, seed, LOTS, 4));
    static final Settlement.Kind COVE = new Settlement.Kind(FrostboundBiomes.FROZEN_LANTERN_FJORD, 272, 40, 26, 0.85, 9002, (land, x, z, seed) -> shore(land, x, z, seed, 1, 2));

    private Harbor() {}

    private static Settlement.Site shore(Settlement.Land land, int x, int z, long seed, int lots, int needed) {
        if (land.roughly(x, 68, z)) return null;
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Settlement.Site site = new Settlement.Site(new BlockPos(x, DECK, z), out, new int[2 * lots + 1], seed);
            BlockPos sea = site.at(0, 22, 68), cliff = site.at(0, -14, 60);
            if (land.roughly(sea.getX(), sea.getY(), sea.getZ()) || !land.roughly(cliff.getX(), cliff.getY(), cliff.getZ())) continue;
            Settlement.Ground ground = land.ground(site.at(-lots * LOT - 6, -14, 61), site.at(lots * LOT + 6, 24, 70));
            if (ground.solid(site.at(0, 0, 61)) || ground.solid(site.at(0, 22, 61)) || !ground.solid(site.at(0, -14, 70))) continue;
            int good = 0;
            for (int k = -lots; k <= lots; k++) {
                int far = edge(ground, site, k * LOT);
                boolean fits = far != NONE && !ground.solid(site.at(k * LOT, far + DEEP + 6, 62));
                site.lie()[k + lots] = fits ? far : NONE;
                if (fits) good++;
            }
            if (good > needed && site.lie()[lots] != NONE) return site;
        }
        return null;
    }

    /** How far out to sea the land reaches in front of a lot, or NONE if that is too far or not far enough. */
    private static int edge(Settlement.Ground ground, Settlement.Site site, int middle) {
        for (int v = 12; v >= -14; v -= 2) for (int u = -6; u <= 6; u += 4) if (ground.solid(site.at(middle + u, v, DECK - 1))) return v < 8 ? v : NONE;
        return NONE;
    }

    /** True where ships, floes and firs should leave the water to the harbour. */
    static boolean covers(Brush b, BlockPos at, int margin) {
        for (Settlement.Kind kind : new Settlement.Kind[] {HARBOR, COVE}) {
            Settlement.Site s = Settlement.near(b.level(), kind, at.getX(), at.getZ());
            if (s == null) continue;
            int lots = s.lie().length / 2, u = s.u(at.getX(), at.getZ()), v = s.v(at.getX(), at.getZ()), k = Math.floorDiv(u + LOT / 2, LOT);
            if (Math.abs(u) > lots * LOT + LOT / 2 + margin) continue;
            int shore = s.lie()[Math.clamp(k, -lots, lots) + lots];
            if (v < (shore == NONE ? 0 : shore) + DEEP + 7 + margin && v > -24) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------- the quay
    /** The planks of this chunk, on piles that go down to the sea bed. */
    static boolean quay(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Settlement.near(b.level(), HARBOR, x0 + 8, z0 + 8);
        if (s == null) return false;
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = s.u(x, z), v = s.v(x, z), k = Math.floorDiv(u + LOT / 2, LOT);
            if (Math.abs(k) > LOTS || s.lie()[k + LOTS] == NONE) continue;
            int shore = s.lie()[k + LOTS], edge = shore + DEEP + 5 + Math.floorMod(k * 7 + (int) (s.seed() & 7), 3), within = u - k * LOT;
            boolean jetty = Math.floorMod(k, 2) == 0 && within >= 5 && within <= 7;
            int end = jetty ? edge + 9 + Math.floorMod(k * 5 + (int) (s.seed() >> 4 & 7), 6) : edge;
            if (v < shore - 9 || v > end) continue;
            int ground = b.level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
            BlockPos deck = new BlockPos(x, DECK, z);
            if (ground >= DECK) {                                                                       // level the foot of the cliff a little, but leave the wall of it
                if (v <= shore - 3 || ground > DECK + 4) continue;
                for (int y = ground + 2; y > DECK; y--) if (!b.get(deck.atY(y)).isAir()) b.force(deck.atY(y), Brush.AIR);
            }
            any = true;
            boolean rim = v == end || jetty && (within == 5 || within == 7) && v > edge, pile = Math.floorMod(u, 4) == 0 && (v == edge || v == end || Math.floorMod(v, 6) == 0) || jetty && within != 6 && Math.floorMod(v, 5) == 0;
            if (b.chance(rim ? 0.02 : 0.035)) continue;                                                 // a plank that has gone
            b.force(deck, rim ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, jetty && v > edge ? s.front().getAxis() : s.side().getAxis())
                : (b.chance(0.86) ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS).defaultBlockState());
            if (pile) for (int y = DECK - 1; y > ground && y > DECK - 24; y--) b.force(deck.atY(y), Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            else if (rim && b.chance(0.12)) b.icicle(deck.below(), b.in(1, 2));
            // the edge: a rail with gaps, bollards, lamps on posts, and steps down to the ice
            if (!rim) continue;
            BlockPos above = deck.above();
            int beat = Math.floorMod(jetty && v > edge ? v : u, 8);
            if (beat == 0) {
                b.force(above, Blocks.SPRUCE_LOG.defaultBlockState());
                b.force(above.above(), LAMP.get().defaultBlockState());
            } else if (jetty || beat == 4) {
                if (beat == 4) b.force(above, Plan.slab(Blocks.DARK_OAK_SLAB, false));
            } else if (b.chance(0.62)) {
                b.force(above, Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
        for (int k = -LOTS; k <= LOTS; k++) {
            if (s.lie()[k + LOTS] == NONE || Math.floorMod(k, 2) == 0) continue;
            int edge = s.lie()[k + LOTS] + DEEP + 5 + Math.floorMod(k * 7 + (int) (s.seed() & 7), 3);
            BlockPos head = s.at(k * LOT, edge, DECK);
            if ((head.getX() & ~15) != x0 || (head.getZ() & ~15) != z0) continue;
            for (int step = 0; step < 4; step++) for (int w = 0; w <= 1; w++) {
                BlockPos q = head.relative(s.side(), w).relative(s.front(), step).below(step);
                b.force(q, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, s.front().getOpposite(), false));
                if (step == 0) b.force(q.above(), Brush.AIR);
                if (step > 0) b.force(q.above(step), Brush.AIR);
            }
        }
        return any;
    }

    // ------------------------------------------------------------------------- the town
    private interface Building {
        void build(Plan p, Brush b);
    }

    private static final Building[] TOWN = {Harbor::customs, Harbor::tavern, Harbor::warehouse, Harbor::sailLoft, Harbor::slipway, Harbor::fishMarket, Harbor::cottages};

    static int buildings() {
        return TOWN.length;
    }

    static void building(int k, Plan p, Brush b) {
        TOWN[k].build(p, b);
        yard(p, b);
    }

    /** Whatever building of the town has its middle in this chunk. */
    static boolean town(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Settlement.near(b.level(), HARBOR, x0 + 8, z0 + 8);
        if (s == null) return false;
        var random = s.random(1);
        int[] order = {0, 1, 2, 3, 4, 5, 6};                                                            // the customs house has the middle, the tavern is next to it, the rest falls as it may
        for (int i = 2; i < 7; i++) {
            int j = 2 + random.nextInt(5), t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        int[] rank = {0, 1, -1, 2, -2, 3, -3};
        for (int i = 0; i < 7; i++) {
            int k = rank[i], shore = s.lie()[k + LOTS];
            if (shore == NONE) continue;
            BlockPos heart = s.at(k * LOT, shore + 6, DECK);
            if ((heart.getX() & ~15) != x0 || (heart.getZ() & ~15) != z0) continue;
            Brush here = b.moved(heart);
            Plan p = new Plan(here, heart, s.front());
            building(order[i], p, here);
            p.finish();
        }
        return true;
    }

    /** What stands on the quay in front of every house. */
    private static void yard(Plan p, Brush b) {
        for (int k = 0; k < 4; k++) {
            int u = b.in(-7, 7), v = b.in(6, 8);
            if (Math.abs(u) < 2 || !b.isOpen(p.at(u, v, 1)) || !p.get(u, v, 0).canOcclude()) continue;
            switch (b.in(0, 5)) {
                case 0, 1 -> Clutter.goods(b, p.at(u, v, 1), b.in(2, 5));
                case 2 -> {
                    if (b.isOpen(p.at(u + 1, v, 1)) && b.isOpen(p.at(u + 2, v, 1)) && b.isOpen(p.at(u + 3, v, 1))) Clutter.rack(p, u, v, 1, 3);
                }
                case 3 -> {                                                                                      // a net hung out to dry between two posts
                    if (!b.isOpen(p.at(u + 1, v, 1)) || !b.isOpen(p.at(u + 2, v, 1)) || !p.get(u + 2, v, 0).canOcclude()) continue;
                    for (int post = 0; post <= 2; post += 2) for (int y = 1; y <= 2; y++) p.open(u + post, v, y, Blocks.SPRUCE_FENCE);
                    p.open(u + 1, v, 2, NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.right.getAxis()).setValue(HangingNetBlock.TIP, true));
                }
                case 4 -> p.open(u, v, 1, Blocks.CAULDRON);
                default -> Clutter.woodpile(p, u, v, 1, () -> Blocks.SPRUCE_LOG);
            }
        }
    }

    /** Whitewash, slate and a watch turret: here everything that came over the water was counted, weighed and written down. */
    private static void customs(Plan p, Brush b) {
        House h = new House(p, PLASTER).wing(-6, -5, 2, 3, 2).wing(2, -5, 7, 1, 1).wing(-7, 1, -3, 5, 3).raise();
        h.door(0, 3).door(5, 1).hearth(-2, -5, false).ladder(-6, -2, 0).ladder(-7, 3, 1).windows(0.95);
        // the cage for whatever had no papers
        for (int v = -4; v <= 0; v++) for (int y = 1; y <= 3; y++) p.put(4, v, y, v == -1 && y < 3 ? Brush.AIR : Blocks.IRON_BARS.defaultBlockState());
        h.furnish(House.Room.CELLS, 0, 5, -4, 6, 0, "smuggled_goods");
        Clutter.goods(b, p.at(6, -3, 1), 4);
        Clutter.lectern(b, p.at(-1, 0, 1), p.ahead, "ledger");
        h.keep(-2, 0, 1, Blocks.SPRUCE_PLANKS.defaultBlockState()).keep(1, 0, 1, Blocks.SPRUCE_PLANKS.defaultBlockState()).keep(-2, 0, 2, Plan.candles(2)).keep(1, 0, 2, Blocks.BREWING_STAND.defaultBlockState());
        h.furnish(House.Room.OFFICE, 0, -5, -4, 1, 2, "customs_office").furnish(House.Room.STUDY, 1, -5, -4, 1, 2, null).furnish(House.Room.BUNKS, 2, -6, 2, -4, 4, null);
        h.weather();
        Clutter.plaque(b, p.at(1, 4, 2), p.ahead, "harbor.customs");
        Clutter.plaque(b, p.at(6, 2, 2), p.ahead, "harbor.seized");
        // the barrier across the quay, and the scales
        for (int v = 6; v <= 9; v++) p.open(7, v, 1, v == 6 || v == 9 ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.right));
        Clutter.sign(b, p.at(6, 6, 1), p.right.getOpposite(), "harbor.barrier");
        p.open(-1, 6, 1, Blocks.SPRUCE_FENCE);
        p.open(-1, 6, 2, Blocks.SPRUCE_FENCE);
        for (int w = -1; w <= 1; w++) p.open(-1 + w, 6, 3, w == 0 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Plan.slab(Blocks.SPRUCE_SLAB, true));
        for (int w = -1; w <= 1; w += 2) {
            p.open(-1 + w, 6, 2, Brush.CHAIN);
            p.open(-1 + w, 6, 1, w < 0 ? Blocks.CAULDRON.defaultBlockState() : Clutter.crate());
        }
        for (int k = 0; k < 2; k++) {
            BlockPos pole = p.at(k == 0 ? -8 : 3, 6, 1);
            for (int y = 0; y < 5; y++) b.open(pole.above(y), Blocks.SPRUCE_FENCE.defaultBlockState());
            if (b.isOpen(pole.above(5))) b.force(pole.above(5), Blocks.BANNER.pick(k == 0 ? DyeColor.BLUE : DyeColor.WHITE).defaultBlockState().setValue(BannerBlock.ROTATION, b.in(0, 15)));
        }
    }

    /** "The Drowned Bell". They were in the middle of supper. */
    private static void tavern(Plan p, Brush b) {
        House h = new House(p, TIMBER.ruined(0.12)).wing(-7, -5, 5, 2, 2).wing(1, -2, 6, 4, 2).shed(-7, 2, 0, 5).raise();
        h.door(-3, 2).door(4, 4).hearth(-7, -2, true).ladder(5, -3, 0).windows(1.0);
        for (int u = -2; u <= 3; u++) {                                                                  // the bar
            h.keep(u, -2, 1, u == 0 ? Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead, true) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            p.put(u, -2, 2, u % 2 == 0 ? Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState() : u == 1 ? Plan.candles(3) : Brush.AIR);
            p.put(u, -4, 1, Clutter.barrel(p.ahead));
            if (u % 2 != 0) p.put(u, -4, 2, Clutter.barrel(p.ahead));
            h.keep(u, -3, 1, Brush.AIR);
            if (u % 2 == 0) h.keep(u, -1, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
        }
        Clutter.lectern(b, p.at(3, -1, 1), p.ahead, "slate");
        h.furnish(House.Room.TAVERN, 0, -6, -4, 4, 3, "tavern_cellar").furnish(House.Room.BUNKS, 1, -6, -4, 0, 1, "ship_cabin").furnish(House.Room.PARLOUR, 1, 2, -4, 5, 3, null);
        h.weather();
        // the bell that gave the house its name hangs over the porch
        BlockPos hook = p.at(-4, 6, 4);
        b.force(hook.relative(p.ahead.getOpposite()), Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
        b.force(hook, Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
        if (b.isOpen(hook.below())) b.force(hook.below(), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, p.ahead));
        Clutter.plaque(b, p.at(-1, 3, 2), p.ahead, "harbor.tavern");
        Clutter.plaque(b, p.at(5, 5, 2), p.ahead, "harbor.menu");
        for (int k = 0; k < 2; k++) {
            int u = -6 + k * 3;
            p.open(u, 4, 1, Blocks.SPRUCE_FENCE);
            p.open(u, 4, 2, Blocks.SPRUCE_PRESSURE_PLATE);
            p.open(u + 1, 4, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.right, false));
        }
        Clutter.snowman(p, 7, 6, 1, p.ahead);
    }

    private static void warehouse(Plan p, Brush b) {
        House h = new House(p, TIMBER.ruined(0.34)).wing(-7, -5, 5, 3, 2).wing(5, -3, 8, 1, 1).raise();
        for (int u = -2; u <= 0; u++) for (int y = 1; y <= 3; y++) p.put(u, 3, y, Brush.AIR);               // doors wide enough for a cart
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 2; y++) p.open(-1 + side * 2, 4, y, h.half().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        h.door(7, 1).ladder(5, -1, 0).windows(0.5);
        for (int k = 0; k < 7; k++) {
            int u = b.in(-5, 4), v = b.in(-4, 1);
            if (Math.abs(u + 1) > 1) Clutter.goods(b, p.at(u, v, 1), b.in(3, 6));
        }
        for (int k = 0; k < 2; k++) {                                                                      // two of the crates were never opened
            BlockPos q = p.at(k == 0 ? -6 : 3, -4, 1);
            if (b.get(q).hasBlockEntity()) continue;
            b.force(q, Clutter.barrel(Direction.UP));
            b.stock(q, "ship_hold");
        }
        h.furnish(House.Room.STORE, 1, -6, -4, 4, 2, "harbor_store").furnish(House.Room.WORKSHOP, 0, 6, -2, 7, 0, null);
        h.weather();
        Clutter.crane(p, 3, 5, 1, 7, 4);
        Clutter.cart(p, -2, 7, 1, true);
        Clutter.plaque(b, p.at(1, 4, 2), p.ahead, "harbor.warehouse");
        Clutter.goods(b, p.at(6, 5, 1), 6);
    }

    /** Open to the sea on one side. A sail for a small boat lies on the table, one seam short. */
    private static void sailLoft(Plan p, Brush b) {
        House h = new House(p, TIMBER).wing(-7, -5, -1, 3, 1).shed(-1, -4, 7, 3).raise();
        h.door(-4, 3).hearth(-7, 0, false).windows(0.8);
        h.furnish(House.Room.NETS, 0, -6, -4, -2, 2, "harbor_store");
        for (int u = 1; u <= 5; u++) for (int v = -2; v <= 0; v++) {                                        // the cutting table
            p.put(u, v, 1, v == -1 ? Plan.counter(() -> Blocks.SPRUCE_SLAB) : Plan.table(() -> Blocks.SPRUCE_STAIRS, v < -1 ? p.ahead : p.ahead.getOpposite()));
            if (b.chance(0.8)) p.put(u, v, 2, Blocks.CARPET.pick(u == 4 && v == 0 ? DyeColor.RED : DyeColor.WHITE).defaultBlockState());
        }
        for (int u = 1; u <= 6; u++) for (int y = 1; y <= 3; y++) if (b.chance(0.72)) p.open(u, -3, y, SAIL);  // cloth hung up along the back
        for (int u = 0; u <= 6; u += 2) p.open(u, 3, 3, NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.right.getAxis()).setValue(HangingNetBlock.TIP, true));
        for (int k = 0; k < 4; k++) p.open(b.in(0, 6), b.in(1, 2), 1, k < 2 ? Blocks.WOOL.pick(b.any(DyeColor.WHITE, DyeColor.RED)).defaultBlockState() : Clutter.barrel(Direction.UP));
        h.weather();
        Clutter.plaque(b, p.at(-2, 4, 2), p.ahead, "harbor.sails");
        Clutter.rack(p, 1, 6, 1, 5);
    }

    /** Ribs on a cradle, planked half way up: a boat for two. */
    private static void slipway(Plan p, Brush b) {
        for (int v = -5; v <= 7; v++) {
            p.open(0, v, 1, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.ahead.getAxis()));               // the keel
            double t = (v - 1) / 6.5;
            int wide = (int) Math.round(3.2 * Math.sqrt(Math.max(0, 1 - t * t)));
            if (wide < 1) {
                for (int y = 2; y <= 4; y++) p.open(0, v, y, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
                continue;
            }
            boolean rib = Math.floorMod(v, 2) == 1;
            for (int side = -1; side <= 1; side += 2) for (int w = 1; w <= wide; w++) {
                int y = 1 + (w == wide ? 1 : 0);
                boolean planked = side < 0 || w < wide;
                if (rib) p.open(side * w, v, y, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, side > 0 ? p.right : p.right.getOpposite(), false));
                else if (planked && b.chance(0.85)) p.open(side * w, v, y, Blocks.SPRUCE_PLANKS);
                if (w == wide) for (int up = 3; up <= 4; up++) {
                    if (rib) p.open(side * w, v, up, Blocks.DARK_OAK_FENCE);
                    else if (side < 0 && up == 3 && b.chance(0.8)) p.open(side * w, v, up, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        for (int v = -4; v <= 6; v += 5) for (int side = -1; side <= 1; side += 2) {                          // shores and a scaffold
            for (int y = 1; y <= 3; y++) p.open(side * 5, v, y, Blocks.SPRUCE_LOG);
            if (side > 0) for (int l = 0; l < 5; l++) if (v + l <= 6 && b.chance(0.85)) p.open(5, v + l, 4, Plan.slab(Blocks.SPRUCE_SLAB, false));
        }
        for (int y = 1; y <= 3; y++) p.open(6, -4, y, Plan.ladder(p.right));
        Clutter.woodpile(p, -7, -4, 1, () -> Blocks.STRIPPED_SPRUCE_LOG);
        Clutter.woodpile(p, -7, -2, 1, () -> Blocks.SPRUCE_LOG);
        p.open(-6, 1, 1, Blocks.CRAFTING_TABLE);
        p.open(-6, 2, 1, Blocks.CHIPPED_ANVIL);
        p.open(-7, 3, 1, Blocks.CAULDRON);
        p.open(-7, 0, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-7, 0, 1), "harbor_store");
        b.open(p.at(-5, 4, 1), LAMP.get().defaultBlockState());
        Clutter.sign(b, p.at(4, 7, 1), p.ahead, "harbor.hull");
    }

    private static void fishMarket(Plan p, Brush b) {
        DyeColor[] stripe = {DyeColor.RED, DyeColor.BLUE, DyeColor.GREEN};
        for (int s = 0; s < 3; s++) {
            int u0 = -7 + s * 5, v0 = s == 1 ? 1 : 3;
            for (int u = u0; u <= u0 + 3; u++) for (int v = v0 - 3; v <= v0; v++) {
                boolean post = (u == u0 || u == u0 + 3) && (v == v0 || v == v0 - 3);
                for (int y = 1; y <= 3; y++) if (post) p.put(u, v, y, Blocks.SPRUCE_FENCE);
                if (!b.chance(0.08)) p.put(u, v, v >= v0 - 1 ? 3 : 4, Blocks.WOOL.pick((u - u0) % 2 == 0 ? stripe[s] : DyeColor.WHITE).defaultBlockState());
                if (v == v0 - 1 && !post) {
                    p.put(u, v, 1, u == u0 + 1 ? Clutter.barrel(Direction.UP) : Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), true));
                    if (b.chance(0.6)) p.put(u, v, 2, b.chance(0.4) ? LAMP.get().defaultBlockState() : b.chance(0.5) ? Plan.candles(2) : Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
                }
            }
            p.open(u0 + 1, v0 - 3, 1, Clutter.crate());
            if (s == 1) {
                b.stock(p.at(u0 + 1, v0 - 1, 1), "ship_hold");
                Clutter.sign(b, p.at(u0 + 2, v0 + 1, 1), p.ahead, "harbor.fish");
            }
        }
        for (int k = 0; k < 3; k++) Clutter.rack(p, -7 + k * 5, -4, 1, 4);
        Clutter.lectern(b, p.at(7, -2, 1), p.ahead, "tides");
        Clutter.goods(b, p.at(6, 5, 1), 5);
        Clutter.snowman(p, -8, 1, 1, p.ahead);
    }

    /** Two small houses with a line of washing between them. */
    private static void cottages(Plan p, Brush b) {
        House one = new House(p, PLASTER.ruined(0.2)).wing(-7, -5, -2, 1, 1).wing(-5, -1, -2, 3, 1).raise();
        one.door(-4, 3).hearth(-7, -2, false).windows(1.0).furnish(House.Room.KITCHEN, 0, -6, -4, -3, 0, null).furnish(House.Room.BUNKS, 0, -4, 0, -3, 2, "sailor_trunk").weather();
        House two = new House(p, TIMBER.ruined(0.4)).wing(2, -4, 7, 2, 1).raise();
        two.door(4, 2).hearth(7, -1, false).windows(0.9).furnish(House.Room.PARLOUR, 0, 3, -3, 6, 1, "sailor_trunk").weather();
        for (int u = -1; u <= 1; u++) {
            p.open(u, 0, 3, Blocks.SPRUCE_FENCE);
            p.open(u, 0, 2, u == 0 ? SAIL.get().defaultBlockState() : NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.right.getAxis()));
        }
        Clutter.rowboat(p, 0, 5, 1, true);
        Clutter.plaque(b, p.at(-3, 4, 2), p.ahead, "harbor.home");
        p.open(5, 3, 1, Blocks.POTTED_SPRUCE_SAPLING);
        p.open(-6, 2, 1, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- the free traders
    /** A palisade across a gap in the cliffs, tents of black cloth, a gun or two, and more in the cellar than on the table. */
    static boolean cove(Brush b) {
        int x0 = b.at().getX() & ~15, z0 = b.at().getZ() & ~15;
        Settlement.Site s = Settlement.near(b.level(), COVE, x0 + 8, z0 + 8);
        if (s == null || Settlement.near(b.level(), HARBOR, s.heart().getX(), s.heart().getZ()) != null) return false;
        BlockPos heart = s.at(0, s.lie()[1] + 7, DECK - 2);
        if ((heart.getX() & ~15) != x0 || (heart.getZ() & ~15) != z0) return false;
        Brush here = b.moved(heart);
        Plan p = new Plan(here, heart, s.front());
        coveGround(p, here);
        den(p, here);
        p.finish();
        return true;
    }

    static void den(Plan p, Brush here) {
        House h = new House(p, DRIFTWOOD).wing(-8, -6, -2, -1, 1).wing(-6, -4, -3, 2, 1).raise();
        h.door(-4, 2).hearth(-8, -4, true).windows(0.7);
        Clutter.lectern(here, p.at(-4, -2, 1), p.ahead, "wrasse");
        h.furnish(House.Room.TAVERN, 0, -7, -5, -3, 1, null).weather();
        Clutter.plaque(here, p.at(-5, 3, 2), p.ahead, "cove.den");
        Supplier<? extends Block> black = () -> Blocks.WOOL.pick(DyeColor.BLACK), grey = () -> Blocks.WOOL.pick(DyeColor.GRAY);
        Clutter.tent(p, 3, 1, 1, black, "sailor_trunk");
        Clutter.tent(p, 8, 3, 1, grey, null);
        Clutter.fire(p, 3, 5, 1, true);
        // the cellar under the fire-lit table: contraband for the raiders
        for (int u = 2; u <= 7; u++) for (int v = -6; v <= -2; v++) for (int y = -5; y <= -1; y++) {
            boolean shell = u == 2 || u == 7 || v == -6 || v == -2 || y == -5 || y == -1;
            p.put(u, v, y, shell ? (here.chance(0.6) ? Blocks.COBBLED_DEEPSLATE : Blocks.DARK_OAK_PLANKS).defaultBlockState() : Brush.AIR);
        }
        for (int y = -4; y <= -1; y++) p.put(3, -3, y, Plan.ladder(p.ahead.getOpposite()));
        Clutter.hatch(p, 3, -3, 0);
        p.put(5, -4, -4, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
        here.stock(p.at(5, -4, -4), "smuggler_cache");
        Clutter.goods(here, p.at(6, -5, -4), 6);
        Clutter.goods(here, p.at(4, -5, -4), 3);
        p.open(6, -3, -4, LAMP);
        p.open(3, -4, 1, Clutter.barrel(Direction.UP));                                                    // stands beside the hatch, for whoever looks closely
        p.open(4, -3, 1, Blocks.CARPET.pick(DyeColor.BROWN).defaultBlockState());
        guns(p, here);
        gallows(p, here);
        for (int k = 0; k < 5; k++) Clutter.goods(here, p.at(here.in(-9, 10), here.in(3, 8), 1), here.in(2, 5));
        Clutter.rowboat(p, -7, 6, 1, here.chance(0.5));
        Clutter.sign(here, p.at(0, 10, 1), p.ahead, "cove.keepout");
        // X marks the spot
        int xu = here.in(8, 10), xv = here.in(-3, -1);
        if (p.get(xu, xv, 0).canOcclude()) {
            for (int w = -1; w <= 1; w++) for (int l = -1; l <= 1; l++) if (Math.abs(w) == Math.abs(l)) p.open(xu + w, xv + l, 1, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
            p.put(xu, xv, -2, Blocks.CHEST);
            here.stock(p.at(xu, xv, -2), "smuggler_cache");
        }
    }

    private static void coveGround(Plan p, Brush b) {
        for (int u = -11; u <= 12; u++) for (int v = -8; v <= 11; v++) {
            double d = Math.max(Math.abs(u - 0.5) - 9.5, v - 8.5) + 1.2 * Math.sin(u * 0.9) * Math.cos(v * 0.7);
            BlockPos q = p.at(u, v, 0);
            int g = b.ground(q.getX(), q.getZ(), NONE);
            if (d > 1.6 || g == NONE) continue;
            if (g > q.getY()) {                                                                         // the cliff stays, its foot is dug away
                if (v < -6 || g > q.getY() + 12) continue;
                for (int y = g + 1; y > q.getY(); y--) if (!b.get(q.atY(y)).isAir()) b.force(q.atY(y), Brush.AIR);
            }
            b.force(q, (b.chance(0.35) ? Blocks.GRAVEL : b.chance(0.5) ? Blocks.COARSE_DIRT : b.chance(0.5) ? Blocks.SNOW_BLOCK : Blocks.COBBLED_DEEPSLATE).defaultBlockState());
            for (int k = 1; k <= 5; k++) if (!b.get(q.below(k)).canOcclude() || !b.get(q.below(k)).getFluidState().isEmpty()) b.force(q.below(k), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
            for (int y = 1; y <= 9; y++) if (!b.get(q.above(y)).isAir()) b.force(q.above(y), Brush.AIR);
            if (d > 0.4 && d <= 1.6 && !(Math.abs(u) <= 1 && v > 4)) {                                        // sharpened logs, not one like the next
                int h = b.in(2, 4);
                for (int y = 1; y <= h; y++) b.force(q.above(y), Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
                b.force(q.above(h + 1), Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
    }

    /** Two guns behind the palisade, looking out to sea. */
    private static void guns(Plan p, Brush b) {
        for (int s = 0; s < 2; s++) {
            int u = s == 0 ? -4 : 5;
            p.put(u, 8, 1, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, p.ahead.getAxis()));
            p.put(u, 8, 2, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, p.ahead));
            p.put(u, 7, 2, Blocks.POLISHED_BLACKSTONE);
            p.put(u, 7, 1, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, p.ahead, false));
            for (int w = -1; w <= 1; w += 2) p.open(u + w, 8, 1, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, w > 0 ? p.right : p.right.getOpposite()));
            for (int y = 1; y <= 5; y++) if (b.get(p.at(u, 9, y)).is(Blocks.DARK_OAK_LOG) || b.get(p.at(u, 9, y)).is(Blocks.DARK_OAK_FENCE)) if (y > 1) p.put(u, 9, y, Brush.AIR);
            p.open(u + 2, 7, 1, Blocks.COAL_BLOCK);
        }
    }

    /** A cage on a beam by the gate. They keep a lamp in it, which is kinder than what it was made for. */
    private static void gallows(Plan p, Brush b) {
        for (int y = 1; y <= 6; y++) p.put(3, 9, y, Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        for (int w = 0; w <= 2; w++) p.put(3 - w, 9, 7, Brush.pillar(() -> Blocks.STRIPPED_DARK_OAK_LOG, p.right.getAxis()));
        p.put(1, 9, 6, Brush.CHAIN);
        p.put(1, 9, 5, Blocks.DARK_OAK_PLANKS);
        p.put(1, 9, 4, LAMP.get().defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockPos flag = p.at(3, 9, 8);
        if (b.isOpen(flag)) b.force(flag, Blocks.BANNER.pick(DyeColor.BLACK).defaultBlockState().setValue(BannerBlock.ROTATION, b.in(0, 15)));
    }

    // ------------------------------------------------------------------------- along the shore and out on the ice
    static boolean fir(Brush b) {
        return !covers(b, b.at(), 2) && Firs.dark(b);
    }

    /** Whatever people leave between the places they live in. */
    static boolean flotsam(Brush b) {
        int sea = b.level().getSeaLevel() - 1;
        BlockPos at = b.at();
        boolean ice = at.getY() <= sea + 1 && at.getY() >= sea - 1;
        if (!b.level().getBiome(at).is(FrostboundBiomes.FROZEN_LANTERN_FJORD) || covers(b, at, 1)) return false;
        BlockPos o = ice ? at.atY(sea) : at;
        Plan p = new Plan(b, o, b.side());
        int flat = 0;
        for (int u = -2; u <= 2; u += 2) for (int v = -2; v <= 2; v += 2) {
            BlockPos q = p.at(u, v, 0);
            if (b.isOpen(q.above()) && (b.get(q).canOcclude() || ice && !b.get(q).getFluidState().isEmpty())) flat++;
        }
        if (flat < 7) return false;
        if (ice) for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) if (u * u + v * v < 13 && !p.get(u, v, 0).getFluidState().isEmpty()) p.put(u, v, 0, Blocks.PACKED_ICE);
        switch (ice ? b.in(0, 8) : b.in(5, 11)) {
            case 0, 1, 2 -> Clutter.rowboat(p, 0, 0, b.chance(0.5) ? 0 : 1, b.chance(0.25));
            case 3 -> {                                                                                 // a sledge that was on its way to a ship
                for (int v = -2; v <= 1; v++) for (int u = 0; u <= 1; u++) p.put(u, v, 1, Plan.slab(Blocks.SPRUCE_SLAB, false));
                for (int v = -2; v <= 1; v++) for (int u = 0; u <= 1; u++) if (b.chance(0.6)) p.put(u, v, 1, b.chance(0.6) ? Clutter.crate() : Clutter.barrel(Direction.UP));
                for (int u = 0; u <= 1; u++) p.put(u, 2, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, false));
                p.open(0, 4, 1, Blocks.SPRUCE_FENCE);
                p.open(0, 4, 2, LAMP);
            }
            case 4 -> {                                                                                 // the way across, marked with lamps
                for (int k = 0; k < 3; k++) {
                    int v = -8 + k * 8;
                    if (!p.get(0, v, 0).canOcclude() || !b.isOpen(p.at(0, v, 1))) continue;
                    for (int y = 1; y <= 2; y++) p.put(0, v, y, Blocks.SPRUCE_FENCE);
                    p.put(0, v, 3, LAMP);
                }
            }
            case 5 -> {
                Clutter.tent(p, 0, 1, 1, b.chance(0.3) ? () -> Blocks.WOOL.pick(DyeColor.RED) : SAIL, b.chance(0.5) ? "sailor_trunk" : null);
                Clutter.fire(p, 0, 5, 1, b.chance(0.4));
            }
            case 6 -> Clutter.goods(b, p.at(0, 0, 1), b.in(4, 8));
            case 7 -> {
                for (int k = 0; k < 2; k++) Clutter.rack(p, -2, k * 2 - 1, 1, 4);
            }
            case 8 -> {
                Clutter.snowman(p, 0, 0, 1, p.ahead);
                p.open(0, 0, 4, Blocks.CARPET.pick(DyeColor.BLACK).defaultBlockState());                     // somebody gave him a hat
                if (b.chance(0.5)) Clutter.sign(b, p.at(1, 1, 1), p.ahead, "fjord.captain_snow");
            }
            case 9 -> {
                for (int k = 0; k < b.in(1, 3); k++) Clutter.grave(p, k * 2 - 2, 0, 1, k == 0 ? "fjord.grave_" + b.in(1, 4) : null);
            }
            case 10 -> {
                Clutter.woodpile(p, -1, 0, 1, () -> Blocks.SPRUCE_LOG);
                Clutter.sign(b, p.at(0, 2, 1), p.ahead, "fjord.way_" + b.in(1, 3));
            }
            default -> {
                House h = new House(p, TIMBER.ruined(0.45)).wing(-2, -3, 2, 2, 1).raise();
                h.door(0, 2).windows(0.8).furnish(House.Room.BUNKS, 0, -1, -2, 1, 1, "sailor_trunk").weather();
                Clutter.rack(p, 3, 0, 1, 3);
            }
        }
        p.finish();
        return true;
    }
}

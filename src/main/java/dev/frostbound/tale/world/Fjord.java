package dev.frostbound.tale.world;

import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.worldgen.feature.CanyonWalls;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

/** The landmarks of the Frozen Lantern Fjord: a jammed sea, the ships caught in it, and the timber that ties them to the cliffs. */
final class Fjord {
    private static final Supplier<? extends Block> SLATE = HarborBlocks.FJORD_SLATE, NET = HarborBlocks.HANGING_FISHING_NET, RAIL = HarborBlocks.ROPE_NET_BRIDGE, SAIL = HarborBlocks.FROST_RIMED_SAIL,
            LAMP = HarborBlocks.HARBOR_STORM_LANTERN;
    private static final Catwalk.Timber PIER = new Catwalk.Timber(b -> Blocks.SPRUCE_PLANKS.defaultBlockState(), () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_STAIRS, RAIL, () -> Blocks.SPRUCE_FENCE, LAMP);
    private static final int NONE = Integer.MIN_VALUE;

    private Fjord() {}

    // ------------------------------------------------------------------------- the jammed sea
    private static long cell(long seed, int cx, int cz) {
        return Mth.getSeed(cx * 341873, (int) (seed & 0xFFFF), cz * 132897) * 6364136223846793005L ^ seed;
    }

    /**
     * Floes as wide as a room, packed so tightly that some have ridden up over others. Each is all of one ice, with a dark seam where it meets the next. Every column asks the same map of
     * floes, so they run on from chunk to chunk.
     */
    static boolean floes(Brush b) {
        long seed = b.level().getSeed();
        int x0 = SectionPos.blockToSectionCoord(b.at().getX()) << 4, z0 = SectionPos.blockToSectionCoord(b.at().getZ()) << 4, top = b.level().getSeaLevel() - 1, size = 8;
        BlockState blue = Blocks.BLUE_ICE.defaultBlockState(), packed = Blocks.PACKED_ICE.defaultBlockState(), snow = Blocks.SNOW_BLOCK.defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            if (!b.level().getBlockState(new BlockPos(x, top, z)).getFluidState().isSource()) continue;
            double first = 1e9, second = 1e9, ox = 0, oz = 0;
            long own = 0;
            for (int cx = Math.floorDiv(x, size) - 1; cx <= Math.floorDiv(x, size) + 1; cx++) for (int cz = Math.floorDiv(z, size) - 1; cz <= Math.floorDiv(z, size) + 1; cz++) {
                long h = cell(seed, cx, cz);
                double px = (cx + 0.15 + 0.7 * ((h >>> 8 & 255) / 255.0)) * size, pz = (cz + 0.15 + 0.7 * ((h >>> 24 & 255) / 255.0)) * size, d = Math.hypot(x + 0.5 - px, z + 0.5 - pz);
                if (d < first) {
                    second = first;
                    first = d;
                    own = h;
                    ox = x + 0.5 - px;
                    oz = z + 0.5 - pz;
                } else if (d < second) {
                    second = d;
                }
            }
            int kind = (int) (own >>> 40 & 127), lie = (int) (own >>> 48 & 127);
            if (kind < 7 && first < 2.6) continue;                                                       // a breathing hole, kept open by a seal
            boolean seam = second - first < 0.9;
            BlockState ice = kind < 78 ? blue : kind < 112 ? packed : snow;
            int up = 0;
            if (!seam && lie >= 58) {                                                                    // ridden up: flat, or tilted toward one side
                double a = (own >>> 56 & 63) / 10.0, tilt = lie < 88 ? 0 : 0.42;
                up = lie < 88 ? 1 : (int) Math.floor(1.4 + tilt * (ox * Math.cos(a) + oz * Math.sin(a)) + (lie > 112 ? 1 : 0));
            }
            BlockPos p = new BlockPos(x, top, z);
            if (seam) {
                b.force(p.below(), Blocks.PACKED_ICE.defaultBlockState());
                b.force(p, blue);
                continue;
            }
            for (int y = -1; y <= Math.max(0, up); y++) b.force(p.above(y), ice);
            if (up >= 0 && lie % 3 != 0 && b.chance(0.5)) b.snow(p.above(Math.max(0, up)));
        }
        return true;
    }

    // ------------------------------------------------------------------------- ships
    /** An old sailing ship, frozen in where the ice lifted it: heeled over, with its masts bare or in rags, lamps in the rigging and planks laid across to the cliffs. */
    static boolean ship(Brush b) {
        int sea = b.level().getSeaLevel() - 1;
        if (b.at().getY() > sea + 3 || Harbor.covers(b, b.at(), 13)) return false;
        BlockPos o = b.at().atY(sea);
        Direction ahead = null;
        int best = 0;
        for (Direction d : new Direction[] {Direction.NORTH, Direction.EAST}) {
            int room = 0;
            for (int l = -14; l <= 14; l += 2) for (int w = -4; w <= 4; w += 4) {
                BlockPos q = o.relative(d, l).relative(d.getClockWise(), w);
                if (b.reach(q) && !b.get(q.above(2)).canOcclude() && !b.get(q.above(5)).canOcclude()) room++;
            }
            if (room > best) {
                best = room;
                ahead = d;
            }
        }
        if (ahead == null || best < 39 || b.near(LAMP, 15, 1, 18, 1) || b.near(() -> Blocks.DARK_OAK_PLANKS, 15, -2, 8, 2)) return false;
        if (b.chance(0.5)) ahead = ahead.getOpposite();
        new Ship(new Plan(b, o, ahead), b.in(10, 13), b.in(3, 4), b.any(-1, 1) * (0.05 + 0.07 * b.random().nextDouble()), b.any(-1, 1) * (0.14 + 0.16 * b.random().nextDouble()), false).build();
        return true;
    }

    /** On the plan v runs from stern to bow, u across. {@code pitch} and {@code roll} are how far it rises with every block forward and to the side. */
    record Ship(Plan p, int half, int beam, double pitch, double roll, boolean sunk) {
        private static final int DECK = 5;
        private static final BlockState DARK = Blocks.DARK_OAK_PLANKS.defaultBlockState(), LIGHT = Blocks.SPRUCE_PLANKS.defaultBlockState();

        BlockPos at(int u, int v, int h) {
            int lean = h > DECK + 4 ? (int) Math.round((h - DECK - 4) * roll * 0.8) : 0;
            return p.at(u - lean, v, h - 3 + (int) Math.round(v * pitch + u * roll));
        }

        void put(int u, int v, int h, BlockState s) {
            p.set(at(u, v, h), s);
        }

        void open(int u, int v, int h, BlockState s) {
            p.add(at(u, v, h), s);
        }

        /** Half the width of the hull at deck height. */
        double wide(int v) {
            double t = (double) v / half;
            if (t > 0.15) return (beam + 0.45) * Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.15) / 0.85, 2.2)));
            return t < -0.6 ? beam + 0.45 - (-t - 0.6) * 2 : beam + 0.45;
        }

        boolean hull(int u, int v, int h) {
            if (v < -half || v > half + 1 || h < 0 || h > DECK + 4) return false;
            double tuck = h == 0 ? 2.2 : h == 1 ? 1.1 : h == 2 ? 0.4 : 0, back = v < -half + 2 && h < 3 ? 3 - h : 0;
            return Math.abs(u) <= wide(v) - tuck - back && (h > 0 || Math.abs(v) < half * 0.8);
        }

        boolean cabin(int v) {
            return v <= -half + 6;
        }

        boolean bow(int v) {
            return v >= half - 4;
        }

        void build() {
            Brush b = p.b;
            for (int v = -half; v <= half + 1; v++) for (int u = -beam - 1; u <= beam + 1; u++) {
                int top = cabin(v) ? DECK + 4 : bow(v) ? DECK + 1 : DECK;
                for (int h = 0; h <= top; h++) {
                    if (!hull(u, v, Math.min(h, DECK))) continue;
                    int g = Math.min(h, DECK);
                    boolean shell = h == 0 || !hull(u + 1, v, g) || !hull(u - 1, v, g) || !hull(u, v + 1, g) || !hull(u, v - 1, g) || !hull(u, v, g - 1);
                    boolean floor = h == DECK || h == top, front = cabin(v) && !cabin(v + 1) && h > DECK;
                    if (shell || floor || front) put(u, v, h, h == DECK - 1 || h == DECK + 4 && shell ? DARK : h < 2 || floor && !shell && h == top && cabin(v) ? h < 2 ? DARK : LIGHT : LIGHT);
                    else put(u, v, h, Brush.AIR);
                }
                if (hull(u, v, DECK)) for (int h = top + 1; h <= top + 4; h++) if (!b.get(at(u, v, h)).isAir() && h < DECK + 6) put(u, v, h, Brush.AIR);
            }
            keel();
            rail();
            quarters();
            hold();
            if (sunk) {
                breach();
                stump((int) Math.round(half * 0.02), b.in(9, 12), beam + 1);
                stump((int) Math.round(half * 0.58), b.in(3, 6), 0);
                overgrow();
                p.finish();
                return;
            }
            int main = (int) Math.round(half * 0.02), fore = (int) Math.round(half * 0.58), tall = b.in(15, 18), less = tall - b.in(2, 3), nest = b.in(8, 9);
            mast(main, tall, nest, beam + 1);
            mast(fore, less, nest, beam);
            if (b.chance(0.75)) between(main, fore, nest);
            rigging(main, tall, -half + 6);
            rigging(fore, less, half);
            bowsprit();
            snow();
            p.finish();
            for (int side = -1; side <= 1; side += 2) gangway(side, b.in(-2, 1) - 3);
        }

        /** Two or three holes that the ice has pressed into the hull. */
        private void breach() {
            Brush b = p.b;
            for (int k = b.in(2, 3); k > 0; k--) {
                int side = k % 2 == 0 ? 1 : -1, v = b.in(-half / 2, half - 3), h = b.in(1, 4);
                double r = 1.5 + 1.1 * b.random().nextDouble();
                for (int a = -3; a <= 3; a++) for (int c = -3; c <= 3; c++) for (int u = beam - 2; u <= beam + 1; u++) {
                    if (Math.hypot(a, c) + 0.5 * b.random().nextDouble() > r) continue;
                    BlockPos q = at(side * u, v + a, h + c);
                    BlockState s = b.get(q);
                    if (s.is(BlockTags.PLANKS) || s.is(RAIL.get()) || s.is(Blocks.SPRUCE_FENCE)) b.force(q, Brush.AIR);
                }
            }
            for (int v = half - b.in(2, 4); v <= half + 1; v++) for (int u = -beam - 1; u <= beam + 1; u++) for (int h = DECK; h <= DECK + 3; h++) {
                BlockPos q = at(u, v, h);
                if (b.chance(0.5) && (b.get(q).is(BlockTags.PLANKS) || b.get(q).is(RAIL.get()) || b.get(q).is(Blocks.SPRUCE_FENCE))) b.force(q, Brush.AIR);
            }
        }

        /** What is left of a mast. */
        private void stump(int v, int tall, int yard) {
            Brush b = p.b;
            for (int h = 1; h <= DECK + tall; h++) p.set(at(0, v, h), Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
            if (yard == 0) return;
            BlockPos c = at(0, v, DECK + tall - 2).relative(p.ahead);
            for (int x = -yard; x <= yard; x++) {
                if (x == yard && b.chance(0.5)) continue;
                BlockPos q = c.relative(p.right, x).above((int) Math.round(x * roll * 0.8));
                p.set(q, Brush.pillar(() -> Blocks.DARK_OAK_LOG, p.right.getAxis()));
                if (Math.abs(x) == yard - 1) b.hang(q.below(), b.in(0, 1), LAMP);
                else if (b.chance(0.45)) p.add(q.below(), SAIL.get().defaultBlockState());
                else if (b.chance(0.5)) b.icicle(q.below(), b.in(1, 3));
            }
        }

        /** Clear ice and coral have grown over whatever lay still long enough. */
        private void overgrow() {
            Brush b = p.b;
            BlockState glass = ReefBlocks.GLACIER_GLASS_ICE.get().defaultBlockState();
            for (int k = b.in(5, 8); k > 0; k--) {
                int v = b.in(-half, half), side = b.any(-1, 1), h = b.in(2, DECK + 2);
                BlockPos c = at(side * ((int) wide(v) + 1), v, h);
                for (BlockPos q : BlockPos.betweenClosed(c, c.offset(b.in(0, 1), b.in(0, 1), b.in(0, 1)))) if (b.isOpen(q)) b.force(q, glass);
            }
            ReefBlocks.Hue one = b.any(ReefBlocks.Hue.values()), two = b.any(ReefBlocks.Hue.CYAN, ReefBlocks.Hue.MAGENTA);
            for (int v = -half; v <= half; v++) for (int u = -beam - 1; u <= beam + 1; u++) {
                int top = cabin(v) ? DECK + 4 : bow(v) ? DECK + 1 : DECK;
                BlockPos deck = at(u, v, top);
                boolean rim = !hull(u + 1, v, DECK) || !hull(u - 1, v, DECK);
                if (!b.get(deck).canOcclude() || !hull(u, v, DECK)) continue;
                if (b.chance(rim ? 0.16 : 0.07)) b.force(deck, ReefBlocks.CORAL.get(b.chance(0.5) ? one : two));
                if (b.isOpen(deck.above()) && b.chance(rim ? 0.24 : 0.13)) b.force(deck.above(), Reef.fan(b.chance(0.5) ? one : two, Direction.UP));
                if (rim && b.chance(0.3)) {                                                                // blooms on the outer planks
                    Direction out = u > 0 ? p.right : p.right.getOpposite();
                    BlockPos side = at(u, v, b.in(1, 4)).relative(out);
                    if (b.isOpen(side) && b.get(side.relative(out.getOpposite())).canOcclude()) b.force(side, Reef.fan(b.any(one, two), out));
                }
            }
        }

        private void keel() {
            for (int v = -half + 2; v <= half + 1; v++) {
                if (v < half) open(0, v, -1, DARK);
                else for (int h = 0; h <= DECK + 2; h++) if (!hull(0, v, Math.min(DECK, h))) open(0, v, h, DARK);
            }
        }

        private void rail() {
            Brush b = p.b;
            for (int v = -half; v <= half + 1; v++) for (int u = -beam - 1; u <= beam + 1; u++) {
                if (!hull(u, v, DECK) || hull(u + 1, v, DECK) && hull(u - 1, v, DECK) && hull(u, v + 1, DECK) && hull(u, v - 1, DECK)) continue;
                int top = cabin(v) ? DECK + 4 : bow(v) ? DECK + 1 : DECK;
                boolean post = Math.floorMod(v, 4) == 0 || v == -half && Math.abs(u) == beam - 1;
                if (cabin(v)) put(u, v, top + 1, Blocks.SPRUCE_FENCE.defaultBlockState());
                else put(u, v, top + 1, bow(v) ? LIGHT : post ? Blocks.SPRUCE_FENCE.defaultBlockState() : RAIL.get().defaultBlockState());
                if (post && b.chance(cabin(v) ? 0.9 : 0.45)) put(u, v, top + 2, LAMP.get().defaultBlockState());
            }
        }

        private void quarters() {
            Brush b = p.b;
            int front = -half + 6;
            BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
            for (int u = -beam; u <= beam; u++) if (Math.abs(u) <= wide(-half) - 1 && Math.floorMod(u, 2) == 0) for (int h = DECK + 1; h <= DECK + 2; h++) put(u, -half, h, pane);
            for (int v = -half + 2; v < front; v += 2) for (int side = -1; side <= 1; side += 2) {
                int u = side * (int) Math.floor(wide(v));
                put(u, v, DECK + 2, pane);
            }
            for (int h = DECK + 1; h <= DECK + 2; h++) put(0, front, h, Brush.AIR);
            BlockPos sill = at(0, front, DECK);
            p.set(sill.above(), Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, p.ahead.getOpposite()));
            p.set(sill.above(2), Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, p.ahead.getOpposite()).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            for (int side = -1; side <= 1; side += 2) open(side * 2, front + 1, DECK + 3, net.minecraft.world.level.block.Blocks.SPRUCE_FENCE.defaultBlockState());
            for (int side = -1; side <= 1; side += 2) b.open(at(side * 2, front + 1, DECK + 3).below(), Plan.hung(LAMP));
            // inside: the captain's table, bed and chest
            int back = -half + 1;
            put(-1, back + 1, DECK + 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
            b.stock(at(-1, back + 1, DECK + 1), sunk ? "sunken_cabin" : "ship_cabin");
            put(0, back + 1, DECK + 1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            put(1, back + 1, DECK + 1, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, p.ahead).setValue(LecternBlock.HAS_BOOK, true));
            if (b.reach(at(1, back + 1, DECK + 1)) && b.level().getBlockEntity(at(1, back + 1, DECK + 1)) instanceof LecternBlockEntity desk) {
                desk.setBook(sunk ? LoreBooks.of("reef") : b.chance(0.6) ? LoreBooks.of("harbor") : LoreBooks.any(b.random()));
            }
            b.hang(at(0, back + 3, DECK + 4).below(), 0, LAMP);
            for (int u = -1; u <= 1; u++) for (int v = back + 2; v <= back + 3; v++) if (b.isOpen(at(u, v, DECK + 1))) put(u, v, DECK + 1, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
            // a way up to the quarterdeck, and the wheel
            int side = b.any(-1, 1) * 2;
            for (int h = DECK + 1; h <= DECK + 4; h++) {
                BlockPos q = at(side, front + 1, h);
                if (b.get(q.relative(p.ahead.getOpposite())).canOcclude()) p.set(q, Plan.ladder(p.ahead));
            }
            put(side, front, DECK + 5, Brush.AIR);
            put(0, front - 2, DECK + 5, Blocks.SPRUCE_FENCE.defaultBlockState());
            p.set(at(0, front - 2, DECK + 5).above(), Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead).setValue(TrapDoorBlock.OPEN, true));
        }

        private void hold() {
            Brush b = p.b;
            for (int k = 0; k < 9; k++) {
                int v = b.in(-half + 3, half - 4), u = b.in(-beam + 1, beam - 1);
                BlockPos q = at(u, v, 1);
                if (!b.get(q).isAir() || !b.get(q.below()).canOcclude()) continue;
                boolean stocked = k < 3;
                p.set(q, k == 5 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, k % 3 == 0 ? Direction.UP : b.side()));
                if (stocked) b.stock(q, sunk ? "sunken_hold" : "ship_hold");
                if (!stocked && b.chance(0.4) && b.get(q.above()).isAir()) p.set(q.above(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            }
            int hatch = (int) Math.round(half * 0.3);
            for (int u = -1; u <= 1; u++) for (int v = hatch - 1; v <= hatch; v++) put(u, v, DECK, Brush.AIR);
            BlockPos rope = at(-1, hatch, DECK);
            for (int k = 0; k < 6 && b.get(rope.below(k)).isAir(); k++) p.set(rope.below(k), net(p.right.getAxis()));
            b.hang(at(0, -1, DECK).below(), 0, LAMP);
            b.hang(at(0, half / 2 + 1, DECK).below(), 0, LAMP);
            for (int k = 0; k < 4; k++) open(b.in(-beam + 1, beam - 1), b.in(-half + 7, half - 5), DECK + 1, k < 2 ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP) : Blocks.COBWEB.defaultBlockState());
        }

        BlockState net(Direction.Axis across) {
            return NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, across).setValue(HangingNetBlock.TIP, false);
        }

        private void mast(int v, int tall, int nest, int yard) {
            Brush b = p.b;
            BlockPos last = null;
            for (int h = 1; h <= DECK + tall; h++) {
                BlockPos q = at(0, v, h);
                if (h == DECK + tall) {
                    p.set(q, Blocks.SPRUCE_FENCE.defaultBlockState());
                    break;
                }
                p.set(q, Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
                last = q;
            }
            // the crow's nest
            int h = DECK + nest;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) == 4) continue;
                BlockPos q = level(at(0, v, h), x, z);
                if (x != 0 || z != 0) p.set(q, Blocks.SPRUCE_PLANKS.defaultBlockState());
                boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2;
                if (rim) p.set(q.above(), Blocks.SPRUCE_FENCE.defaultBlockState());
                if (Math.abs(x) == 1 && Math.abs(z) == 1) p.set(q.below(), Brush.stairs(() -> Blocks.SPRUCE_STAIRS, x > 0 ? p.right.getOpposite() : p.right, true));
                if (rim && Math.abs(x) == 1 && b.chance(0.5)) b.hang(q.below(), b.in(0, 2), LAMP);
                if (rim && b.chance(0.2)) b.icicle(q.below(), b.in(1, 2));
            }
            BlockPos climb = level(at(0, v, h), 0, 1);                                                   // the net goes up through the floor of the nest
            for (int k = 0; k < nest + 3 && !b.get(climb.below(k)).is(Blocks.SPRUCE_PLANKS) || k == 0; k++) p.set(climb.below(k), net(p.right.getAxis()));
            // yards: one below the nest and one above, with what is left of the sails
            yard(v, DECK + nest - 2, yard + 1, 4);
            yard(v, DECK + tall - 2, yard - 1, tall - nest - 5);
            if (last != null && b.chance(0.6)) {
                p.set(last.above(), Blocks.BANNER.pick(b.any(DyeColor.RED, DyeColor.RED, DyeColor.WHITE)).defaultBlockState().setValue(BannerBlock.ROTATION, b.in(0, 15)));
            }
        }

        /** Level with a point of the mast, whatever the slope of the deck. */
        private BlockPos level(BlockPos mast, int x, int z) {
            return mast.relative(p.right, x).relative(p.ahead, z);
        }

        private void yard(int v, int h, int reach, int drop) {
            Brush b = p.b;
            BlockPos c = at(0, v, h).relative(p.ahead);
            boolean furled = drop < 2 || b.chance(0.45);
            for (int x = -reach; x <= reach; x++) {
                BlockPos q = c.relative(p.right, x).above((int) Math.round(x * roll * 0.8));
                p.set(q, Math.abs(x) == reach ? Blocks.SPRUCE_FENCE.defaultBlockState() : Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.right.getAxis()));
                if (Math.abs(x) == reach) {
                    b.hang(q.below(), b.in(0, 1), LAMP);
                    continue;
                }
                if (furled) {
                    if (b.chance(0.8)) p.add(q.below(), SAIL.get().defaultBlockState());
                    if (b.chance(0.45)) b.icicle(q.below(2), b.in(1, 2));
                } else {
                    int long_ = drop - (Math.abs(x) == reach - 1 ? b.in(0, 2) : b.in(0, 1));
                    boolean torn = b.chance(0.18);
                    for (int k = 1; k <= long_; k++) if (!(torn && k > long_ / 2)) p.add(q.below(k).relative(p.ahead, k == long_ || k == 1 ? 0 : 1), SAIL.get().defaultBlockState());
                    if (long_ > 2) p.add(q.below(2), SAIL.get().defaultBlockState());
                }
            }
        }

        /** Planks from nest to nest. */
        private void between(int from, int to, int nest) {
            Brush b = p.b;
            BlockPos start = level(at(0, from, DECK + nest), 0, 3), end = level(at(0, to, DECK + nest), 0, -3);
            int length = Math.abs(end.get(p.ahead.getAxis()) - start.get(p.ahead.getAxis())) + 1;
            if (length < 2) return;
            for (int k = 0; k < length; k++) {
                int y = start.getY() + (int) Math.round((end.getY() - start.getY()) * (k + 0.5) / length);
                for (int x = -1; x <= 1; x++) {
                    BlockPos q = start.relative(p.ahead, k).relative(p.right, x).atY(y);
                    if (b.get(q).is(Blocks.STRIPPED_SPRUCE_LOG)) continue;
                    p.set(q, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    if (x != 0) p.set(q.above(), RAIL.get().defaultBlockState());
                    else for (int up = 1; up <= 2; up++) p.set(q.above(up), Brush.AIR);
                }
                if (k == length / 2) b.hang(start.relative(p.ahead, k).atY(y - 1), 1, LAMP);
            }
            for (BlockPos gate : new BlockPos[] {start.relative(p.ahead, -1), end.relative(p.ahead)}) p.set(gate.above(), Brush.AIR);
        }

        /** Rope ladders that run slantwise from a masthead to the rail. */
        private void rigging(int v, int tall, int to) {
            Brush b = p.b;
            BlockPos from = at(0, v, DECK + tall - 2), down = at(0, to, (cabin(to) ? DECK + 5 : DECK + 2));
            int along = Math.abs(down.get(p.ahead.getAxis()) - from.get(p.ahead.getAxis()));
            Direction d = to > v ? p.ahead : p.ahead.getOpposite();
            BlockPos q = from;
            for (int k = 1; k <= along; k++) {
                int y = from.getY() + Math.round((float) (down.getY() - from.getY()) * k / along);
                BlockPos next = from.relative(d, k).relative(p.right, Math.round((float) offset(down, from) * k / along)).atY(y);
                for (int h = q.getY(); h >= y; h--) {
                    BlockPos r = next.atY(h);
                    if (h < q.getY() || k == 1 || h == y) p.add(r, RAIL.get().defaultBlockState());
                }
                if (k % 4 == 2) b.hang(next.below(), b.in(0, 1), LAMP);
                q = next;
            }
            for (int side = -1; side <= 1; side += 2) {                                                  // shrouds down to both sides, to climb by
                int u = side * beam;
                BlockPos foot = at(u, v, DECK + 2);
                int top = at(0, v, DECK + 6).getY();
                for (int y = foot.getY(); y <= top; y++) {
                    BlockPos s = new BlockPos(foot.getX(), y, foot.getZ());
                    int in = (y - foot.getY()) / 3;
                    p.add(s.relative(side > 0 ? p.right.getOpposite() : p.right, Math.min(in, beam - 1)), RAIL.get().defaultBlockState());
                }
            }
        }

        private int offset(BlockPos a, BlockPos b) {
            return p.right.getAxis() == Direction.Axis.X ? (a.getX() - b.getX()) * p.right.getStepX() : (a.getZ() - b.getZ()) * p.right.getStepZ();
        }

        private void bowsprit() {
            BlockPos stem = at(0, half + 1, DECK + 1);
            for (int k = 1; k <= 5; k++) {
                BlockPos q = stem.relative(p.ahead, k).above(k / 2 + 1);
                p.set(q, k == 5 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
                if (k % 2 == 0) p.add(q.below(), Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
                if (k == 4) p.b.hang(q.below(2), 0, LAMP);
            }
        }

        private void snow() {
            Brush b = p.b;
            for (int v = -half; v <= half; v++) for (int u = -beam - 1; u <= beam + 1; u++) {
                int top = cabin(v) ? DECK + 4 : bow(v) ? DECK + 1 : DECK;
                if (hull(u, v, DECK) && b.chance(0.4)) b.snow(at(u, v, top));
            }
        }

        /** Planks from the rail to the cliff, or a net over the side where the cliff is too far. */
        private void gangway(int side, int v) {
            Brush b = p.b;
            int edge = (int) Math.floor(wide(v)) + 1;
            BlockPos deck = at(side * (edge - 1), v, DECK), from = deck.relative(side > 0 ? p.right : p.right.getOpposite());
            Direction out = side > 0 ? p.right : p.right.getOpposite();
            if (Catwalk.span(b, from, out, 15, 1, PIER)) {
                for (int w = 0; w <= 1; w++) {
                    BlockPos gate = deck.relative(out.getClockWise(), w);
                    for (int y = 0; y <= 3; y++) if (b.get(gate.above(y)).is(RAIL.get()) || b.get(gate.above(y)).is(Blocks.SPRUCE_FENCE) || b.get(gate.above(y)).is(LAMP.get())) b.force(gate.above(y), Brush.AIR);
                }
                return;
            }
            BlockPos rail = deck.above();
            if (b.get(rail).is(RAIL.get()) || b.get(rail).is(Blocks.SPRUCE_FENCE)) b.force(rail, Brush.AIR);
            for (int k = 0; k < 9 && b.isOpen(from.below(k)); k++) p.set(from.below(k), net(p.ahead.getAxis()));
            p.finish();
        }
    }

    // ------------------------------------------------------------------------- piers
    /** A landing stage along the foot of the cliff, a few blocks above the ice. */
    static boolean pier(Brush b) {
        int sea = b.level().getSeaLevel(), y = sea + b.in(3, 7);
        CanyonWalls.Spot s = CanyonWalls.find(b.level(), b.random(), b.at(), 8, 40);
        if (s == null || s.rim() < y + 2 || s.foot() > y - 2 || Harbor.covers(b, s.open(), 6)) return false;
        int[] face = Catwalk.faces(b, s.open(), s.out(), b.in(7, 11), y);
        if (!Catwalk.along(b, s.open(), s.out(), face, y, PIER, 26)) return false;
        for (int k = 0; k < 5; k++) {                                                                    // nets hung up below it to dry
            int i = b.random().nextInt(face.length);
            if (face[i] == NONE) continue;
            BlockPos under = s.open().relative(s.out().getClockWise(), i - face.length / 2).relative(s.out(), face[i] + 2).atY(y - 1);
            if (!b.get(under.above()).is(Blocks.SPRUCE_PLANKS)) continue;
            int deep = b.in(2, 3);
            for (int w = 0; w <= 2; w++) for (int d = 0; d < deep; d++) {
                BlockPos q = under.relative(s.out().getClockWise(), w).below(d);
                if (b.get(q.above()).isAir() || !b.get(q).isAir()) break;
                b.open(q, NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, s.out().getClockWise().getAxis()).setValue(HangingNetBlock.TIP, d == deep - 1));
            }
        }
        BlockPos stand = s.open().relative(s.out(), face[face.length / 2] + 1).atY(y + 1);
        b.open(stand, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        b.stock(stand, "ship_hold");
        return true;
    }

    /** From one wall of the narrows to the other. */
    static boolean crossing(Brush b) {
        int sea = b.level().getSeaLevel(), y = sea + b.in(9, 20);
        CanyonWalls.Spot s = CanyonWalls.find(b.level(), b.random(), b.at(), 10, 40);
        if (s == null || s.rim() < y || s.foot() > y - 4) return false;
        int[] face = Catwalk.faces(b, s.open(), s.out(), 1, y);
        if (face[1] == NONE) return false;
        return Catwalk.span(b, s.open().relative(s.out(), face[1] + 1).atY(y), s.out(), 30, 3, PIER);
    }

    // ------------------------------------------------------------------------- the light
    private static BlockState masonry(Brush b, int y) {
        int k = b.random().nextInt(12);
        if (y % 7 == 0 && y > 0) return Blocks.STONE_BRICKS.defaultBlockState();
        if (y < 5) return (k < 5 ? SLATE.get() : k < 9 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
        return (k < 9 ? SLATE.get() : k < 11 ? Blocks.COBBLESTONE : Blocks.ANDESITE).defaultBlockState();
    }

    /** A round tower of slate on the edge of the cliff, a little out of true, with a winding stair and a lamp that still turns. */
    static boolean lighthouse(Brush b) {
        int sea = b.level().getSeaLevel(), rim = b.at().getY();
        if (rim < sea + 12 || Harbor.covers(b, b.at(), 8) || b.near(HarborBlocks.LIGHTHOUSE_BEACON_BLOCK, 16, 0, 30, 1)) return false;
        Direction out = null;
        for (Direction d : Direction.Plane.HORIZONTAL) for (int far = 7; far <= 14 && out == null; far += 3) {
            if (b.ground(b.at().getX() + d.getStepX() * far, b.at().getZ() + d.getStepZ() * far, sea + 60) < rim - 9) out = d;
        }
        if (out == null) return false;
        Plan p = new Plan(b, b.at(), out);
        int h = b.in(16, 22);
        double tilt = 0.05 + 0.05 * b.random().nextDouble();
        for (int y = -14; y <= h; y++) {
            double r = y < 0 ? 4.6 - y * 0.09 : 4.5 - 1.1 * y / h;
            int e = (int) Math.ceil(r), off = y < 0 ? 0 : (int) Math.round(y * tilt);
            for (int u = -e; u <= e; u++) for (int v = -e; v <= e; v++) {
                double d = Math.sqrt(u * u + v * v);
                if (d > r) continue;
                BlockPos q = p.at(u, v + off, y);
                if (y <= 0) {
                    if (y == 0 || !b.get(q).canOcclude()) p.set(q, y == 0 && d < r - 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : masonry(b, y));
                } else if (d > r - 1.05) {
                    p.set(q, masonry(b, y));
                } else {
                    p.set(q, u == 0 && v == 0 ? Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y) : Brush.AIR);
                }
            }
        }
        stair(p, h, tilt);
        // the door looks away from the water, windows look every way
        int back = -4;
        for (int y = 1; y <= 2; y++) {
            for (int v = back - 1; v <= back + 1; v++) p.clear(0, v, y);
            p.put(0, back, y, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out).setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        }
        p.put(0, back, 0, Blocks.STONE_BRICKS);
        p.put(0, back - 1, 0, Blocks.STONE_BRICKS);
        for (int side = -1; side <= 1; side += 2) p.open(side, back - 1, 2, Plan.hung(LAMP));
        for (int side = -1; side <= 1; side++) p.open(side, back - 1, 3, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, out, false));
        for (int y = 5, k = b.in(0, 3); y < h - 2; y += 4, k++) {
            Direction d = switch (k % 4) {
                case 0 -> p.right;
                case 1 -> out;
                case 2 -> p.right.getOpposite();
                default -> out.getOpposite();
            };
            double r = 4.5 - 1.1 * y / h;
            BlockPos q = p.at(0, (int) Math.round(y * tilt), y).relative(d, (int) Math.floor(r));
            for (int t = 0; t < 2; t++) p.set(q.above(t), Blocks.GLASS_PANE.defaultBlockState());
            p.add(q.relative(d).above(2), Plan.slab(HarborBlocks.FJORD_SLATE_SLAB, false));
        }
        // the keeper's room
        p.put(2, 1, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.right.getOpposite()));
        b.stock(p.at(2, 1, 1), "lighthouse_keeper");
        p.put(2, 0, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        b.stock(p.at(2, 0, 1), "ship_hold");
        p.put(2, 0, 2, Plan.candles(2));
        BlockState bed = Blocks.BED.blue().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out);
        p.put(-2, 0, 1, bed.setValue(BedBlock.PART, BedPart.FOOT));
        p.put(-2, 1, 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
        crown(p, h, (int) Math.round(h * tilt));
        Doorway.lead(b, p.at(0, back - 1, 1), out.getOpposite(), () -> masonry(b, 1), () -> Blocks.SPRUCE_PLANKS, () -> Blocks.COBBLESTONE_STAIRS);
        p.finish();
        return true;
    }

    private static final int[][] ROUND = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};

    /** Slabs round the middle post, each half a block higher than the one before. */
    private static void stair(Plan p, int h, double tilt) {
        for (int s = 0; s <= 2 * h + 1; s++) {
            int[] c = ROUND[s % 8];
            int y = 1 + s / 2, off = (int) Math.round(Math.min(y, h) * tilt);
            if (y > h + 1) break;
            p.put(c[0], c[1] + off, y, Plan.slab(() -> Blocks.SPRUCE_SLAB, s % 2 == 1));
        }
    }

    private static void crown(Plan p, int h, int off) {
        Brush b = p.b;
        int last = (2 * h + 1) % 8;
        for (int u = -5; u <= 5; u++) for (int v = -5; v <= 5; v++) {
            double d = Math.sqrt(u * u + v * v);
            int w = v + off;
            if (d <= 4.4) {                                                                              // the gallery, on brackets
                boolean way = false;
                for (int k = 0; k < 4; k++) {
                    int[] c = ROUND[Math.floorMod(last - k, 8)];
                    way |= c[0] == u && c[1] == v;
                }
                if (!way) p.put(u, w, h + 1, u == 0 && v == 0 ? Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y) : SLATE.get().defaultBlockState());
                if (d > 3.4) {
                    p.put(u, w, h + 2, Blocks.SPRUCE_FENCE);
                    Direction in = Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
                    p.open(u, w, h, Brush.stairs(HarborBlocks.FJORD_SLATE_STAIRS, in, true));
                    if (b.chance(0.25)) b.icicle(p.at(u, w, h - 1), b.in(1, 3));
                }
            }
            if (d > 1.9 && d <= 2.9) {                                                                   // the lantern room: glass between posts
                boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2;
                for (int y = h + 2; y <= h + 4; y++) p.put(u, w, y, corner ? Blocks.STONE_BRICK_WALL : Blocks.GLASS_PANE);
            } else if (d < 1.9) {
                for (int y = h + 2; y <= h + 4; y++) p.clear(u, w, y);
            }
            for (int k = 0; k < 4; k++) {                                                                // the roof
                double r = 3.7 - k * 1.05;
                if (d > r || d <= r - 1.45 && k < 3) continue;
                Direction in = Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
                boolean rim = d > r - 1.05;
                p.put(u, w, h + 5 + k, rim && k < 3 ? Brush.stairs(HarborBlocks.FJORD_SLATE_STAIRS, in, false) : SLATE.get().defaultBlockState());
            }
        }
        for (int k = 2; k <= 3; k++) p.put(0, off, h + k, HarborBlocks.LIGHTHOUSE_BEACON_BLOCK);
        p.put(0, off - 2, h + 2, Brush.AIR);                                                             // out onto the gallery
        p.put(0, off - 2, h + 3, Brush.AIR);
        p.put(0, off, h + 9, Blocks.STONE_BRICK_WALL);
        p.put(0, off, h + 10, Blocks.LIGHTNING_ROD.weathering().unaffected());
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) if (b.chance(0.8)) p.snow(u, v + off, h + 9, h + 1);
    }

    // ------------------------------------------------------------------------- on the ice
    /** Somebody has been fishing here: a hole, a stool, a line of nets, and a fire that has not gone out. */
    static boolean fishingHole(Brush b) {
        int top = b.level().getSeaLevel() - 1;
        BlockPos c = b.at().atY(top);
        if (!b.reach(c) || !b.get(c.above(2)).isAir() || b.level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, c.getX(), c.getZ()) > top + 4) return false;
        int flat = 0;
        for (int x = -4; x <= 4; x += 2) for (int z = -4; z <= 4; z += 2) if (b.get(c.offset(x, 0, z)).canOcclude() || !b.get(c.offset(x, 0, z)).getFluidState().isEmpty()) flat++;
        if (flat < 22 || b.near(() -> Blocks.SPRUCE_PLANKS, 6, 0, 6, 1)) return false;
        Plan p = new Plan(b, c, b.side());
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            if (u * u + v * v > 18) continue;
            for (int y = 1; y <= 4; y++) if (!p.get(u, v, y).isAir()) p.clear(u, v, y);
            p.put(u, v, 0, Blocks.PACKED_ICE);
            if (b.chance(0.6)) b.snow(p.at(u, v, 0));
        }
        for (int u = 0; u <= 1; u++) for (int v = 0; v <= 1; v++) for (int y = 0; y >= -1; y--) {
            p.clear(u, v, 1);
            p.put(u, v, y, Blocks.WATER);
        }
        p.put(-1, 0, 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.right.getOpposite(), false));
        p.put(-1, 2, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        b.stock(p.at(-1, 2, 1), "ship_hold");
        p.put(-1, 2, 2, LAMP);
        p.put(-3, 0, 1, Blocks.CAMPFIRE);
        for (int v = -3; v <= 3; v += 3) for (int y = 1; y <= 3; y++) p.put(3, v, y, Blocks.SPRUCE_FENCE);
        for (int v = -3; v <= 3; v++) if (v % 3 != 0) for (int y = 2; y <= 3; y++) {
            p.put(3, v, y, y == 3 ? Blocks.SPRUCE_FENCE.defaultBlockState() : NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.ahead.getAxis()));
        }
        p.finish();
        return true;
    }
}

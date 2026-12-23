package dev.frostbound.tale.world;

import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.StainedLightBlock;
import dev.frostbound.tale.StainedLightBlock.Tint;
import dev.frostbound.tale.TallFrostPlantBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/** What the cathedral glade is made of besides the cathedral itself (see {@link Dom}): the altar and the crypt, stretches of old cloister in the woods, and the shrines somebody still tends. */
final class Cathedral {
    private static final Supplier<? extends Block> ASHLAR = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR, STAIRS = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_STAIRS, SLAB = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_SLAB,
        WALL = CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR_WALL, PILLAR = CathedralBlocks.CARVED_GOTHIC_PILLAR, SHRINE = CathedralBlocks.SANCTUARY_CANDLE_SHRINE;
    private static final BlockState LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final Glass[] LIGHTS = {Glass.RUBY, Glass.EMERALD, Glass.GOLD, Glass.AMETHYST, Glass.SAPPHIRE};
    private static final int NONE = Integer.MIN_VALUE;

    private Cathedral() {}

    static BlockState stone(Brush b) {
        double k = b.random().nextDouble();
        return (k < 0.84 ? ASHLAR.get() : k < 0.92 ? Blocks.MOSSY_STONE_BRICKS : k < 0.97 ? Blocks.MOSSY_COBBLESTONE : Blocks.CRACKED_STONE_BRICKS).defaultBlockState();
    }

    private static BlockState shaft() {
        return Brush.pillar(PILLAR, Direction.Axis.Y);
    }

    private static BlockState glass(Glass g) {
        return CathedralBlocks.STAINED.get(g).get().defaultBlockState();
    }

    static Tint tint(Glass g) {
        return switch (g) {
            case RUBY, ROSE_MOSAIC -> Tint.RUBY;
            case GOLD -> Tint.GOLD;
            case EMERALD -> Tint.EMERALD;
            case SAPPHIRE -> Tint.SAPPHIRE;
            case AMETHYST -> Tint.AMETHYST;
        };
    }

    /** Height of a pointed arch above its springers, {@code x} blocks from the middle: two arcs that meet at {@code rise}. */
    static double pointed(double x, double half, double rise) {
        double r = (rise * rise + half * half) / (2 * half), d = Math.abs(x) + r - half;
        return Math.sqrt(Math.max(0, r * r - d * d));
    }

    // ------------------------------------------------------------------------- small growth
    /** Ivy down a face, from {@code top} as far as the wall goes. {@code wall} is the side the stone is on. */
    static void ivy(Brush b, BlockPos top, Direction wall, int length) {
        BlockState vine = Blocks.VINE.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(wall), true);
        for (int k = 0; k < length; k++) {
            BlockPos q = top.below(k);
            BlockState behind = b.get(q.relative(wall));
            if (!b.get(q).isAir() || !behind.isFaceSturdy(b.level(), q.relative(wall), wall.getOpposite()) || behind.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock) return;
            b.force(q, vine);
        }
    }

    static void rose(Brush b, BlockPos at) {
        if (!b.isOpen(at) || !b.isOpen(at.above()) || !b.get(at.below()).canOcclude()) return;
        if (!b.get(at.below()).is(Blocks.GRASS_BLOCK)) b.force(at.below(), Blocks.PODZOL.defaultBlockState());
        if (b.chance(0.72)) {
            BlockState tall = CathedralBlocks.TALL_CRIMSON_FROST_ROSE.get().defaultBlockState();
            b.force(at, tall.setValue(TallFrostPlantBlock.HALF, DoubleBlockHalf.LOWER));
            b.force(at.above(), tall.setValue(TallFrostPlantBlock.HALF, DoubleBlockHalf.UPPER));
        } else {
            b.force(at, CathedralBlocks.CRIMSON_FROST_ROSE.get().defaultBlockState());
        }
    }

    // ------------------------------------------------------------------------- the altar and what lies under it
    private static final int EAST = 18;

    /** The steps, the altar and the crypt, for a church that stands already. {@code at} is the floor beneath the altar, {@code ahead} the way one looks at it. */
    static void sanctuary(Brush at, Direction ahead) {
        Plan p = new Plan(at, at.at().relative(ahead, -15), ahead);
        altar(at, p);
        crypt(at, p);
    }

    private static void altar(Brush b, Plan p) {
        for (int u = -6; u <= 6; u++) for (int v = 11; v < EAST; v++) {
            int h = v >= 13 && Math.abs(u) <= 5 ? 2 : 1;
            for (int y = 1; y <= h; y++) p.put(u, v, y, stone(b));
            if (v == 11 && Math.abs(u) <= 5) p.put(u, v, 1, Brush.stairs(STAIRS, p.ahead, false));
            if (v == 13 && Math.abs(u) <= 4) p.put(u, v, 2, Brush.stairs(STAIRS, p.ahead, false));
        }
        for (int u = -2; u <= 2; u++) {
            p.put(u, 15, 3, Math.abs(u) == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Brush.pillar(PILLAR, p.right.getAxis()));
            p.put(u, 15, 4, u == 0 ? Blocks.CANDLE_CAKE.defaultBlockState() : Plan.candles(b.in(2, 4)));
        }
        p.put(0, 15, 4, Blocks.GOLD_BLOCK.defaultBlockState());
        p.put(0, 15, 5, Plan.candles(3));
        for (int s = -1; s <= 1; s += 2) {
            p.put(s * 4, 14, 3, SHRINE);
            p.put(s * 5, 16, 3, shaft());
            p.put(s * 5, 16, 4, SHRINE);
            p.put(s * 3, 16, 3, Plan.candles(b.in(2, 4)));
        }
        p.put(-2, 14, 3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, p.ahead.getOpposite()).setValue(LecternBlock.HAS_BOOK, true));
        if (b.level().getBlockEntity(p.at(-2, 14, 3)) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(b.chance(0.6) ? "king" : "warmth"));
        p.put(2, 16, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead.getOpposite()));
        b.stock(p.at(2, 16, 3), "altar");
    }

    /** Behind the altar one of the flagstones is a trapdoor. */
    private static void crypt(Brush b, Plan p) {
        int deep = -9;
        if (!b.reach(p.at(0, EAST - 1, deep))) return;
        for (int u = -5; u <= 5; u++) for (int v = 3; v <= 14; v++) for (int y = deep - 1; y <= deep + 5; y++) {           // the vault itself
            boolean shell = Math.abs(u) == 5 || v == 3 || v == 14 || y == deep - 1 || y == deep + 5;
            boolean corbel = y == deep + 4 && Math.abs(u) == 4;
            p.put(u, v, y, shell ? stone(b) : corbel ? Brush.stairs(STAIRS, u > 0 ? p.right : p.right.getOpposite(), true) : Brush.AIR);
        }
        // a stair that winds down round a pillar
        int[][] round = {{1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        Direction[] up = {p.ahead, p.ahead, p.right, p.right, p.ahead.getOpposite(), p.ahead.getOpposite(), p.right.getOpposite(), p.right.getOpposite()};
        for (int y = 2; y >= deep - 1; y--) for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            int vv = 16 + v;
            if (vv > EAST - 1 && y > 0) continue;
            if (u == 0 && v == 0) p.put(u, vv, y, shaft());
            else if (Math.max(Math.abs(u), Math.abs(v)) == 2 || y == deep - 1) {
                if (y < 1) p.put(u, vv, y, stone(b));
            } else p.put(u, vv, y, Brush.AIR);
        }
        int step = 0;
        for (int y = 1; y >= deep; y--, step++) {
            int[] c = round[Math.floorMod(step + 7, 8)];
            p.put(c[0], 16 + c[1], y, Brush.stairs(STAIRS, up[Math.floorMod(step + 7, 8)], false));
            if (y > deep) p.put(c[0], 16 + c[1], y - 1, stone(b));
        }
        for (int u = -1; u <= 1; u++) for (int v = 15; v <= 17; v++) p.put(u, v, 2, v == 15 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Plan.slab(SLAB, true));
        p.put(0, 17, 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, p.ahead.getOpposite()).setValue(TrapDoorBlock.HALF, Half.TOP));
        for (int y = 1; y >= 0; y--) if (!b.get(p.at(0, 17, y)).getBlock().equals(STAIRS.get())) p.put(0, 17, y, Brush.AIR);
        for (int y = deep; y <= deep + 2; y++) for (int v = 14; v <= 14; v++) p.put(0, v, y, Brush.AIR);
        p.put(0, 14, deep + 2, Brush.stairs(STAIRS, p.right, true));
        // two tombs, shrines in the corners and what they kept
        for (int s = -1; s <= 1; s += 2) {
            for (int v = 6; v <= 8; v++) {
                p.put(s * 3, v, deep, Blocks.CHISELED_STONE_BRICKS);
                p.put(s * 3, v, deep + 1, v == 7 ? Plan.slab(SLAB, false) : Brush.stairs(STAIRS, v == 6 ? p.ahead : p.ahead.getOpposite(), false));
            }
            for (int v = 4; v <= 12; v += 8) p.put(s * 4, v, deep, SHRINE);
            for (int y = deep; y <= deep + 3; y++) p.put(s * 4, 10, y, shaft());
            p.put(s * 2, 4, deep, Plan.candles(b.in(2, 4)));
        }
        p.put(0, 4, deep, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.ahead));
        b.stock(p.at(0, 4, deep), "reliquary");
        for (int s = -1; s <= 1; s += 2) p.put(s, 4, deep, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int y = deep + 1; y <= deep + 3; y++) for (int u = -1; u <= 1; u++) if (y < deep + 3 || u == 0) p.put(u, 3, y, glass(Glass.GOLD));
        for (int v = 5; v <= 13; v++) if (b.chance(0.8)) p.put(0, v, deep, Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
    }

    // ------------------------------------------------------------------------- cloisters
    /** A row of pointed arches that once led somewhere. Some still have their glass, one may have a bell. */
    static boolean cloister(Brush b) {
        if (b.unevenness(6) > 5) return false;
        Plan p = new Plan(b, b.at(), b.side());
        int arches = b.in(2, 4), bell = b.in(0, 5), start = -(arches * 6) / 2;
        for (int k = 0; k <= arches; k++) {                                                             // the piers
            int u = start + k * 6, h = k == 0 || k == arches ? b.in(4, 8) : b.in(8, 10);
            for (int w = 0; w <= 1; w++) for (int v = 0; v <= 1; v++) {
                b.footing(p.at(u + w, v, 0), 7, () -> stone(b));
                for (int y = 1; y <= h - (w == 1 ? 1 : 0); y++) p.put(u + w, v, y, y > 1 && y < h - 1 && v == 0 && w == 0 ? shaft() : stone(b));
            }
            if (b.chance(0.5)) p.put(u, 0, h + 1, WALL);
        }
        for (int k = 0; k < arches; k++) {
            int u0 = start + k * 6;
            double half = 2;
            boolean broken = b.chance(0.35), glazed = !broken && b.chance(0.7), ring = !broken && k == bell;
            Glass g = b.any(LIGHTS);
            for (int u = u0 + 2; u <= u0 + 5; u++) {
                double x = u - (u0 + 3.5);
                int arch = 6 + (int) Math.round(pointed(x, half + 0.1, 3));
                boolean gap = broken && Math.abs(x) < 1;
                b.footing(p.at(u, 0, 0), 6, () -> stone(b));
                if (!gap) for (int y = arch; y <= 10 + (Math.abs(x) < 1 ? 1 : 0); y++) for (int v = 0; v <= 1; v++) p.put(u, v, y, stone(b));
                if (glazed && !ring) for (int y = 3; y < arch; y++) if (!b.chance(0.1)) p.put(u, 1, y, glass((y + u) % 4 == 0 ? Glass.ROSE_MOSAIC : g));
                if (glazed && !ring) for (int y = 1; y <= 2; y++) p.put(u, 1, y, stone(b));
                if (glazed && !ring) for (int v = 1; v <= 3; v++) if (b.chance(1.1 - v * 0.2)) {
                    BlockPos q = p.at(u, -v, 0);
                    int y = b.ground(q.getX(), q.getZ(), NONE);
                    if (y != NONE && b.get(q.atY(y)).canOcclude()) b.open(q.atY(y + 1), CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, tint(g)));
                }
                if (gap && b.chance(0.5)) p.open(u, b.any(-1, 2), 1, stone(b));
            }
            if (ring) {
                BlockPos q = p.at(u0 + 3, 0, 6 + (int) Math.round(pointed(-0.5, 2.1, 3)) - 1);
                b.open(q, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
            }
            if (b.chance(0.65)) rose(b, p.at(u0 + b.in(2, 5), -1, 1));
        }
        p.open(start + 1, -1, 1, SHRINE);
        p.finish();
        for (int k = 0; k < 14; k++) {
            int u = b.in(start, start + arches * 6 + 1);
            ivy(b, p.at(u, -1, b.in(4, 10)), p.ahead, b.in(2, 7));
            ivy(b, p.at(u, 2, b.in(4, 10)), p.ahead.getOpposite(), b.in(2, 7));
        }
        return true;
    }

    /** A lone shrine under a gable of stone, with roses on both sides. */
    static boolean shrine(Brush b) {
        if (b.unevenness(3) > 3) return false;
        Plan p = new Plan(b, b.at(), b.side());
        for (int u = -2; u <= 2; u++) {
            b.footing(p.at(u, 1, 0), 5, () -> stone(b));
            int h = 5 - Math.abs(u);
            for (int y = 1; y <= h; y++) p.put(u, 1, y, Math.abs(u) == 2 ? shaft() : stone(b));
            if (u != 0) p.put(u, 1, h + 1, Brush.stairs(STAIRS, u > 0 ? p.right.getOpposite() : p.right, false));
        }
        Glass g = b.any(LIGHTS);
        p.put(0, 1, 3, glass(g));
        p.put(0, 1, 4, glass(Glass.ROSE_MOSAIC));
        p.put(0, 1, 6, WALL);
        p.put(0, 0, 1, SHRINE);
        for (int s = -1; s <= 1; s += 2) {
            p.open(s, 0, 1, Plan.candles(b.in(1, 4)));
            rose(b, p.at(s * 2, 0, 1));
            if (b.chance(0.6)) rose(b, p.at(s * 3, b.in(0, 1), 1));
        }
        for (int u = -1; u <= 1; u++) for (int v = -2; v <= 0; v++) {
            BlockPos q = p.at(u, v, 0);
            if (b.get(q).canOcclude() && b.chance(0.7)) b.force(q, ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get().defaultBlockState());
        }
        p.finish();
        ivy(b, p.at(-1, 2, 4), p.ahead.getOpposite(), 3);
        ivy(b, p.at(1, 2, 4), p.ahead.getOpposite(), 4);
        return true;
    }
}

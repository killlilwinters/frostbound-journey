package dev.frostbound.tale.world;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.LoreSigns;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;

/** The things that lie about where people have lived: boats, carts, crates, racks, tents, graves, and signs with something written on them. */
final class Clutter {
    private Clutter() {}

    // ------------------------------------------------------------------------- words
    /** The lines of a sign are in the language file under {@code sign.frostbound.<key>.1} and so on. */
    static void write(Brush b, BlockPos at, String key) {
        if (b.level().getBlockEntity(at) instanceof SignBlockEntity sign) LoreSigns.write(sign, key);
    }

    /** Against a wall, looking {@code out}. The wall has to be one: the board is as deep as a finger, and on a fence post it would hang in front of it in the air. So the post gets a log to carry it. */
    static void plaque(Brush b, BlockPos at, Direction out, String key) {
        BlockPos wall = at.relative(out.getOpposite());
        if (!b.isOpen(at)) return;
        if (b.get(wall).getBlock() instanceof FenceBlock) b.force(wall, log(b.get(wall)));
        if (!b.get(wall).isFaceSturdy(b.level(), wall, out)) return;
        b.force(at, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, out));
        write(b, at, key);
    }

    /** The log a fence was made from, if there is one. */
    private static BlockState log(BlockState fence) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(fence.getBlock());
        return BuiltInRegistries.BLOCK.getOptional(id.withPath(p -> p.replace("_fence", "_log"))).orElse(Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState();
    }

    static void sign(Brush b, BlockPos at, Direction out, String key) {
        if (!b.isOpen(at)) return;
        if (b.get(at.below()).is(Blocks.DIRT_PATH)) b.force(at.below(), Blocks.COARSE_DIRT.defaultBlockState());          // a trodden path lies a finger lower than the foot of a post
        if (!b.get(at.below()).isFaceSturdy(b.level(), at.below(), Direction.UP, SupportType.CENTER)) return;
        int turn = switch (out) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            default -> 12;
        };
        b.force(at, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, Math.floorMod(turn + b.in(-1, 1), 16)));
        write(b, at, key);
    }

    static void lectern(Brush b, BlockPos at, Direction reader, String book) {
        b.force(at, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, reader).setValue(LecternBlock.HAS_BOOK, true));
        if (b.reach(at) && b.level().getBlockEntity(at) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(book));
    }

    /** What stands on a table is what it always is, except that now and then somebody has put a porcelain angel there instead. The place decides, so that nothing else in the house is dealt out differently. */
    static BlockState keepsake(BlockPos at, Direction out, BlockState else_) {
        return Math.floorMod(Mth.getSeed(at) >> 5, 5) == 0 ? ModBlocks.PORCELAIN_ANGEL.get().looking(out) : else_;
    }

    // ------------------------------------------------------------------------- goods
    static BlockState barrel(Direction d) {
        return Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, d);
    }

    static BlockState crate() {
        return CandleBlocks.WAX_SEALED_CRATE.get().defaultBlockState();
    }

    /** A heap of crates and casks round a place on level ground. */
    static void goods(Brush b, BlockPos at, int n) {
        for (int k = 0; k < n; k++) {
            BlockPos q = at.offset(b.in(-1, 1), 0, b.in(-1, 1));
            while (!b.isOpen(q) && q.getY() < at.getY() + 3) q = q.above();
            if (!b.isOpen(q) || !b.get(q.below()).canOcclude()) continue;
            b.force(q, b.chance(0.45) ? barrel(b.chance(0.6) ? Direction.UP : b.side()) : b.chance(0.8) ? crate() : Blocks.HAY_BLOCK.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------------- boats and carts
    /** A rowing boat with its bow at v + 2. {@code y} is the level it lies on. */
    static void rowboat(Plan p, int u, int v, int y, boolean keelUp) {
        Brush b = p.b;
        BlockState keel = Plan.slab(Blocks.SPRUCE_SLAB, keelUp);
        for (int l = -1; l <= 1; l++) {
            p.put(u, v + l, y, keelUp ? Blocks.SPRUCE_PLANKS.defaultBlockState() : keel);
            p.put(u - 1, v + l, y, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, keelUp ? p.right : p.right.getOpposite(), false));
            p.put(u + 1, v + l, y, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, keelUp ? p.right.getOpposite() : p.right, false));
        }
        p.put(u, v + 2, y, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, keelUp ? p.ahead.getOpposite() : p.ahead, false));
        p.put(u, v - 2, y, Brush.stairs(() -> Blocks.DARK_OAK_STAIRS, keelUp ? p.ahead : p.ahead.getOpposite(), false));
        if (keelUp) return;
        switch (b.in(0, 4)) {
            case 0 -> p.put(u, v + 1, y + 1, HarborBlocks.HARBOR_STORM_LANTERN);
            case 1 -> {
                p.put(u, v, y, barrel(Direction.UP));
                b.stock(p.at(u, v, y), "ship_hold");
            }
            case 2 -> p.put(u, v, y, Blocks.POWDER_SNOW.defaultBlockState());
            case 3 -> p.put(u, v - 1, y, crate());
            default -> p.put(u, v, y, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
    }

    /** The same cart where the ground is not quite level: it stands as high as its wheels need, and not at all on a slope. */
    static void parkedCart(Plan p, int u, int v, boolean loaded) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int l = -1; l <= 2; l++) for (int w = -1; w <= 2; w++) {
            BlockPos q = p.at(u + w, v - l, 0);
            int g = p.b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE) return;
            low = Math.min(low, g);
            high = Math.max(high, g);
        }
        if (high - low <= 1) cart(p, u, v, high - p.o.getY() + 1, loaded);
    }

    /** A hand cart with its shafts toward v + . Millstones serve as its wheels. */
    static void cart(Plan p, int u, int v, int y, boolean loaded) {
        Brush b = p.b;
        for (int l = 0; l <= 2; l++) for (int w = 0; w <= 1; w++) p.put(u + w, v - l, y + 1, l == 0 ? Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead, true) : Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int side = 0; side < 2; side++) {
            p.put(side == 0 ? u - 1 : u + 2, v - 1, y, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.WALL).setValue(HorizontalDirectionalBlock.FACING, side == 0 ? p.right.getOpposite() : p.right));
            p.put(u + side, v + 1, y, Blocks.SPRUCE_FENCE);
            p.put(u + side, v - 1, y, Blocks.SPRUCE_FENCE);
        }
        if (loaded) for (int l = 0; l <= 2; l++) for (int w = 0; w <= 1; w++) if (b.chance(0.7)) p.put(u + w, v - l, y + 2, b.chance(0.5) ? crate() : b.chance(0.5) ? barrel(Direction.UP) : Blocks.HAY_BLOCK.defaultBlockState());
    }

    /** A crane of heavy timber that reaches toward v +, with something still on the hook. */
    static void crane(Plan p, int u, int v, int y, int high, int arm) {
        for (int k = 0; k <= high; k++) p.put(u, v, y + k, Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
        for (int l = -1; l <= arm; l++) if (l != 0) p.put(u, v + l, y + high, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.ahead.getAxis()));
        p.put(u, v, y + high + 1, Blocks.SPRUCE_FENCE);
        p.put(u, v + 1, y + high - 1, Brush.stairs(() -> Blocks.SPRUCE_STAIRS, p.ahead.getOpposite(), true));
        p.put(u, v - 1, y + high - 1, Blocks.COBBLED_DEEPSLATE_WALL);
        int rope = p.b.in(2, Math.max(2, high - 3));
        for (int k = 1; k <= rope; k++) p.open(u, v + arm, y + high - k, Brush.CHAIN);
        p.open(u, v + arm, y + high - rope - 1, p.b.chance(0.5) ? crate() : barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- nets, racks, wood
    /** Posts with a beam on them, and nets hung over it to dry. */
    static void rack(Plan p, int u, int v, int y, int wide) {
        Brush b = p.b;
        for (int w = 0; w <= wide; w++) {
            boolean post = w == 0 || w == wide;
            for (int k = 0; k <= 2; k++) if (post) p.put(u + w, v, y + k, Blocks.SPRUCE_FENCE);
            if (post) continue;
            p.put(u + w, v, y + 2, Blocks.SPRUCE_FENCE);
            if (b.chance(0.8)) {
                p.put(u + w, v, y + 1, HarborBlocks.HANGING_FISHING_NET.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.right.getAxis()).setValue(HangingNetBlock.TIP, true));
            }
        }
    }

    static void woodpile(Plan p, int u, int v, int y, Supplier<? extends Block> log) {
        for (int w = 0; w < 3; w++) for (int k = 0; k <= (w == 1 ? 1 : p.b.in(0, 1)); k++) p.open(u + w, v, y + k, Brush.pillar(log, p.ahead.getAxis()));
    }

    // ------------------------------------------------------------------------- camps
    /** A ridge tent, its mouth toward v +. Four blocks deep, five wide. */
    static void tent(Plan p, int u, int v, int y, Supplier<? extends Block> cloth, String chest) {
        Brush b = p.b;
        for (int l = 0; l < 4; l++) for (int w = -2; w <= 2; w++) {
            int k = 2 - Math.abs(w);
            if (b.chance(0.05)) continue;
            p.put(u + w, v - l, y + k, cloth);
            if (l == 3) for (int h = 0; h < k; h++) p.put(u + w, v - l, y + h, cloth);
        }
        p.put(u, v + 1, y, Blocks.SPRUCE_FENCE);
        p.put(u, v + 1, y + 1, Blocks.SPRUCE_FENCE);
        p.put(u, v + 1, y + 2, Blocks.SPRUCE_FENCE);
        BlockState bed = Blocks.BED.pick(b.any(DyeColor.BROWN, DyeColor.GREEN, DyeColor.LIGHT_GRAY)).defaultBlockState().setValue(BedBlock.FACING, p.ahead.getOpposite());
        if (b.isOpen(p.at(u - 1, v - 1, y)) && b.isOpen(p.at(u - 1, v - 2, y))) {
            p.put(u - 1, v - 1, y, bed.setValue(BedBlock.PART, BedPart.FOOT));
            p.put(u - 1, v - 2, y, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        if (chest != null) {
            p.put(u + 1, v - 2, y, barrel(p.right.getOpposite()));                                            // no chest: under the slope of the cloth its lid would not open
            b.stock(p.at(u + 1, v - 2, y), chest);
        }
        b.hang(p.at(u, v - 2, y + 1), 0, HarborBlocks.HARBOR_STORM_LANTERN);                                      // at the back, so that nobody walks into it
    }

    /** A ring of logs to sit on, round a fire that is out more often than not. */
    static void fire(Plan p, int u, int v, int y, boolean lit) {
        Brush b = p.b;
        p.put(u, v, y, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!b.chance(0.7)) continue;
            BlockPos q = p.at(u, v, y).relative(d, 2);
            if (b.isOpen(q) && b.get(q.below()).canOcclude()) b.force(q, b.chance(0.5) ? Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, d.getClockWise().getAxis()) : Brush.stairs(() -> Blocks.SPRUCE_STAIRS, d, false));
        }
    }

    /** A headstone, a mound, and something somebody left there. */
    static void grave(Plan p, int u, int v, int y, String key) {
        Brush b = p.b;
        BlockState stone = b.any(Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.STONE_BRICK_WALL).defaultBlockState();
        p.put(u, v, y, b.chance(0.5) ? stone : Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        if (b.chance(0.5)) p.put(u, v, y + 1, Plan.slab(Blocks.STONE_BRICK_SLAB, false));
        for (int l = 1; l <= 2; l++) p.put(u, v + l, y - 1, b.chance(0.5) ? Blocks.COARSE_DIRT : Blocks.PODZOL);
        if (key != null) plaque(b, p.at(u, v + 1, y), p.ahead, key);
        if (b.chance(0.4)) p.open(u, v + 2, y, b.chance(0.5) ? Plan.candles(1) : Blocks.POTTED_POPPY.defaultBlockState());
    }

    /** Two balls of snow and a pumpkin. */
    static void snowman(Plan p, int u, int v, int y, Direction look) {
        p.put(u, v, y, Blocks.SNOW_BLOCK);
        p.put(u, v, y + 1, Blocks.SNOW_BLOCK);
        p.put(u, v, y + 2, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, look));
    }

    static void hatch(Plan p, int u, int v, int y) {
        p.put(u, v, y, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(HorizontalDirectionalBlock.FACING, p.ahead));
    }
}

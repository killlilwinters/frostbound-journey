package dev.frostbound.tale.world;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** A building plan that can be turned any way round: u counts to the right of {@code ahead}, v ahead and y up, all from {@code o}. */
final class Plan {
    final Brush b;
    final BlockPos o;
    final Direction ahead, right;

    Plan(Brush b, BlockPos o, Direction ahead) {
        this.b = b;
        this.o = o;
        this.ahead = ahead;
        this.right = ahead.getClockWise();
    }

    BlockPos at(int u, int v, int y) {
        return new BlockPos(o.getX() + right.getStepX() * u + ahead.getStepX() * v, o.getY() + y, o.getZ() + right.getStepZ() * u + ahead.getStepZ() * v);
    }

    void set(BlockPos p, BlockState s) {
        b.force(p, s);
    }

    void add(BlockPos p, BlockState s) {
        b.open(p, s);
    }

    void put(int u, int v, int y, BlockState s) {
        set(at(u, v, y), s);
    }

    void put(int u, int v, int y, Block s) {
        set(at(u, v, y), s.defaultBlockState());
    }

    void put(int u, int v, int y, Supplier<? extends Block> s) {
        set(at(u, v, y), s.get().defaultBlockState());
    }

    /** Only where nothing stands yet. */
    void open(int u, int v, int y, BlockState s) {
        add(at(u, v, y), s);
    }

    void open(int u, int v, int y, Block s) {
        add(at(u, v, y), s.defaultBlockState());
    }

    void open(int u, int v, int y, Supplier<? extends Block> s) {
        add(at(u, v, y), s.get().defaultBlockState());
    }

    BlockState get(int u, int v, int y) {
        return b.get(at(u, v, y));
    }

    void clear(int u, int v, int y) {
        if (!get(u, v, y).isAir()) put(u, v, y, Brush.AIR);
    }

    void finish() {
        b.finish();
    }

    // ---- small things
    /** The direction in the world of a direction on the plan: north is ahead, east is right. */
    Direction turned(Direction onPlan) {
        return switch (onPlan) {
            case NORTH -> ahead;
            case SOUTH -> ahead.getOpposite();
            case EAST -> right;
            case WEST -> right.getOpposite();
            default -> onPlan;
        };
    }

    static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState slab(Supplier<? extends Block> block, boolean top) {
        return slab(block.get(), top);
    }

    /** A counter, a bench or a desk: a table top at y 1 has to reach the floor, a top slab would leave half a block of air under it. */
    static BlockState counter(Supplier<? extends Block> slab) {
        return slab.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    }

    /** One end of a table that is wider than its foot. {@code inward}: from here to the middle of the table. */
    static BlockState table(Supplier<? extends Block> stairs, Direction inward) {
        return Brush.stairs(stairs, inward, true);
    }

    static BlockState hung(Supplier<? extends Block> lantern) {
        return lantern.get().defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true);
    }

    static BlockState ladder(Direction out) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out);
    }

    static BlockState drift(int layers) {
        return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
    }

    /** Snow on whatever lies open to the sky here. */
    void snow(int u, int v, int from, int to) {
        for (int y = from; y >= to; y--) {
            BlockState s = get(u, v, y);
            if (s.isAir()) continue;
            b.snow(at(u, v, y));
            return;
        }
    }
}

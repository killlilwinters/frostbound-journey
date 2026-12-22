package dev.frostbound.block;

import dev.frostbound.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A flanged pipe: straight along its axis, or an elbow between any two sides that meet at a right angle. Pipes laid round a corner bend by themselves. */
public class BrassPipeBlock extends RotatedPillarBlock {
    public enum Bend implements StringRepresentable {
        NONE(null, null),
        UP_NORTH(Direction.UP, Direction.NORTH), UP_EAST(Direction.UP, Direction.EAST), UP_SOUTH(Direction.UP, Direction.SOUTH), UP_WEST(Direction.UP, Direction.WEST),
        DOWN_NORTH(Direction.DOWN, Direction.NORTH), DOWN_EAST(Direction.DOWN, Direction.EAST), DOWN_SOUTH(Direction.DOWN, Direction.SOUTH), DOWN_WEST(Direction.DOWN, Direction.WEST),
        NORTH_EAST(Direction.NORTH, Direction.EAST), SOUTH_EAST(Direction.SOUTH, Direction.EAST), SOUTH_WEST(Direction.SOUTH, Direction.WEST), NORTH_WEST(Direction.NORTH, Direction.WEST);

        final Direction a, b;

        Bend(Direction a, Direction b) {
            this.a = a;
            this.b = b;
        }

        static Bend of(Direction a, Direction b) {
            for (Bend bend : values()) if (bend.a == a && bend.b == b || bend.a == b && bend.b == a) return bend;
            throw new IllegalArgumentException(a + " " + b);
        }

        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final EnumProperty<Bend> BEND = EnumProperty.create("bend", Bend.class);

    public BrassPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BEND, Bend.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BEND));
    }

    /** The piece that joins these two sides. */
    public static BlockState between(Direction a, Direction b) {
        var state = ModBlocks.BRASS_PIPE.get().defaultBlockState();
        return a.getAxis() == b.getAxis() ? state.setValue(AXIS, a.getAxis()) : state.setValue(AXIS, a.getAxis()).setValue(BEND, Bend.of(a, b));
    }

    public static boolean opens(BlockState state, Direction side) {
        if (state.getBlock() instanceof SteamVentBlock) return side == Direction.DOWN;
        if (!(state.getBlock() instanceof BrassPipeBlock)) return false;
        Bend bend = state.getValue(BEND);
        return bend == Bend.NONE ? state.getValue(AXIS) == side.getAxis() : bend.a == side || bend.b == side;
    }

    private static boolean linked(LevelReader level, BlockPos pos, Direction side) {
        return opens(level.getBlockState(pos.relative(side)), side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction out = context.getClickedFace();
        List<Direction> links = new ArrayList<>();
        for (Direction side : Direction.values()) if (linked(context.getLevel(), context.getClickedPos(), side)) links.add(side);
        // The pipe it was clicked onto always counts, even if that one still has to bend towards this one.
        if (context.getLevel().getBlockState(context.getClickedPos().relative(out.getOpposite())).is(this)) links.remove(out.getOpposite());
        else if (links.size() >= 2) return between(links.get(0), links.get(1));
        for (Direction link : links) if (link != out) return between(out.getOpposite(), link);
        return between(out.getOpposite(), out);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos otherPos, BlockState other, RandomSource random) {
        if (!opens(other, side.getOpposite()) || opens(state, side)) return state;
        Direction kept = null;
        int linked = 0;
        for (Direction end : Direction.values()) {
            if (!opens(state, end)) continue;
            if (linked(level, pos, end)) linked++;
            if (kept == null || linked(level, pos, end)) kept = end;
        }
        return linked > 1 || kept == null ? state : between(kept, side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(BEND) != Bend.NONE) return box(1, 1, 1, 15, 15, 15);
        return switch (state.getValue(AXIS)) {
            case X -> box(0, 1, 1, 16, 15, 15);
            case Y -> box(1, 0, 1, 15, 16, 15);
            case Z -> box(1, 1, 0, 15, 15, 16);
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Bend bend = state.getValue(BEND);
        return bend == Bend.NONE ? super.rotate(state, rotation) : between(rotation.rotate(bend.a), rotation.rotate(bend.b));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Bend bend = state.getValue(BEND);
        return bend == Bend.NONE ? state : between(mirror.mirror(bend.a), mirror.mirror(bend.b));
    }
}

package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A sloping piece of an open book. Two pages of four by five pieces and the fold between them make a whole spread; a piece laid beside another carries on where that one stops. */
public class StorybookPageBlock extends Block {
    public static final int WIDE = 4, HIGH = 5, FOLD = 2 * WIDE * HIGH;
    /** The way the page climbs; whoever reads it looks that way. */
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** Left page from its top left corner, then the right page, then the fold. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, FOLD);
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape s = Shapes.empty();
            for (int k = 0; k < 4; k++) {
                int back = 4 * k;
                s = Shapes.or(s, switch (d) {
                    case NORTH -> Block.box(0, 0, 0, 16, 4 * k + 4, 16 - back);
                    case SOUTH -> Block.box(0, 0, back, 16, 4 * k + 4, 16);
                    case WEST -> Block.box(0, 0, 0, 16 - back, 4 * k + 4, 16);
                    default -> Block.box(back, 0, 0, 16, 4 * k + 4, 16);
                });
            }
            SHAPES[d.get2DDataValue()] = s;
        }
    }

    public StorybookPageBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 5));
    }

    /** @param page 0 for the left one, 1 for the right one */
    public static int part(int page, int column, int row) {
        return page * WIDE * HIGH + row * WIDE + column;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction ahead = context.getHorizontalDirection(), right = ahead.getClockWise();
        BlockState state = defaultBlockState().setValue(FACING, ahead);
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        int at = column(level.getBlockState(pos.relative(right.getOpposite())), ahead), row = -1;
        if (at >= 0) {
            row = row(level.getBlockState(pos.relative(right.getOpposite())));
            at++;
        } else if ((at = column(level.getBlockState(pos.relative(right)), ahead)) >= 0) {
            row = row(level.getBlockState(pos.relative(right)));
            at--;
        } else if ((at = column(level.getBlockState(pos.relative(ahead.getOpposite()).below()), ahead)) >= 0) {
            row = row(level.getBlockState(pos.relative(ahead.getOpposite()).below())) - 1;
        } else if ((at = column(level.getBlockState(pos.relative(ahead).above()), ahead)) >= 0) {
            row = row(level.getBlockState(pos.relative(ahead).above())) + 1;
        }
        if (row < 0 || row >= HIGH) return at == WIDE ? state.setValue(PART, FOLD) : state;
        at = Math.floorMod(at, 2 * WIDE + 1);
        return state.setValue(PART, at == WIDE ? FOLD : part(at > WIDE ? 1 : 0, at > WIDE ? at - WIDE - 1 : at, row));
    }

    /** Which column of the spread this is, the fold being the fifth, or -1 for anything else. */
    private static int column(BlockState s, Direction ahead) {
        if (!(s.getBlock() instanceof StorybookPageBlock) || s.getValue(FACING) != ahead) return -1;
        int part = s.getValue(PART);
        return part == FOLD ? WIDE : part % WIDE + (part >= WIDE * HIGH ? WIDE + 1 : 0);
    }

    private static int row(BlockState s) {
        int part = s.getValue(PART);
        return part == FOLD ? 2 : part % (WIDE * HIGH) / WIDE;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState beside, Direction side) {
        return beside.is(this) && beside.getValue(FACING) == state.getValue(FACING) && side.getAxis().isHorizontal() && side.getAxis() != state.getValue(FACING).getAxis()
                || super.skipRendering(state, beside, side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}

package dev.frostbound.sweet;

import dev.frostbound.block.LollipopBlock;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of a lollipop on a stalk. Nine of them make the disc with its spiral, three wide and three high, or twenty-five a great one of five by five; each breaks off as a small one to eat. */
public class LollipopDiscBlock extends LollipopBlock {
    public enum Size implements StringRepresentable {
        SMALL(3), LARGE(3), GIANT(5);

        /** How many blocks across. */
        public final int wide;

        Size(int wide) { this.wide = wide; }

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Counted from left to right, row by row from the foot up; left is where the axis across the disc begins. The small ones use the first nine only. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 24);
    public static final EnumProperty<Size> SIZE = EnumProperty.create("size", Size.class);
    /** The way through the hole, if it had one. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape ACROSS_X = box(0, 0, 5, 16, 16, 11), ACROSS_Z = box(5, 0, 0, 11, 16, 16);

    public LollipopDiscBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 4).setValue(AXIS, Direction.Axis.Z).setValue(SIZE, Size.LARGE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART, AXIS, SIZE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    /** The piece {@code u} to the side and {@code v} up from the middle of a disc that is looked at along {@code axis}. */
    public BlockState piece(Size size, Direction.Axis axis, boolean lit, int u, int v) {
        int half = size.wide / 2;
        return defaultBlockState().setValue(SIZE, size).setValue(AXIS, axis).setValue(LIT, lit).setValue(PART, (v + half) * size.wide + half + (axis == Direction.Axis.X ? -u : u));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state; }
}

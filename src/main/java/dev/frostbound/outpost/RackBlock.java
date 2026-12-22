package dev.frostbound.outpost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A low timber stand against a wall that holds two real weapons. Racks side by side share one frame: only the ends have posts. */
final class RackBlock extends BaseEntityBlock {
    static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** Left and right as seen by someone standing in front of the rack: true if the frame goes on there. */
    static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");

    RackBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LEFT, false).setValue(RIGHT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, RIGHT);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RackEntity(pos, state); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> box(0, 0, 6, 16, 13, 16);
            case SOUTH -> box(0, 0, 0, 16, 13, 10);
            case EAST -> box(0, 0, 0, 10, 13, 16);
            default -> box(6, 0, 0, 16, 13, 16);
        };
    }

    private static boolean joins(BlockState state, BlockState other) {
        return other.is(state.getBlock()) && other.getValue(FACING) == state.getValue(FACING);
    }

    private static BlockState joined(LevelReader level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.setValue(LEFT, joins(state, level.getBlockState(pos.relative(facing.getClockWise()))))
                .setValue(RIGHT, joins(state, level.getBlockState(pos.relative(facing.getCounterClockWise()))));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()));
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                               BlockPos otherPos, BlockState other, RandomSource random) {
        return side.getAxis().isHorizontal() ? joined(level, pos, state) : state;
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return rotate(state, mirror.getRotation(state.getValue(FACING))); }

    /** World generation: sets a stocked rack and joins it with the ones already standing beside it. */
    static void place(ServerLevelAccessor level, BlockPos pos, Direction facing, boolean vault) {
        var state = OutpostModule.RACK.get().defaultBlockState().setValue(FACING, facing);
        level.setBlock(pos, joined(level, pos, state), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Direction side : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            var beside = level.getBlockState(pos.relative(side));
            if (joins(state, beside)) level.setBlock(pos.relative(side), joined(level, pos.relative(side), beside), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (level.getBlockEntity(pos) instanceof RackEntity rack) rack.stock(RandomSource.create(pos.asLong()), vault);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                   InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof RackEntity rack)) return InteractionResult.PASS;
        // seen from the front, slot 0 is on the left
        var at = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        int slot = switch (state.getValue(FACING)) {
            case NORTH -> at.x > 0.5;
            case SOUTH -> at.x < 0.5;
            case EAST -> at.z > 0.5;
            default -> at.z < 0.5;
        } ? 0 : 1;
        ItemStack held = rack.items.get(slot);
        if (stack.isEmpty() ? held.isEmpty() : !held.isEmpty() || !stack.has(DataComponents.MAX_DAMAGE)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            rack.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.split(1));
            if (!held.isEmpty()) player.setItemInHand(hand, held);
            level.playSound(null, pos, held.isEmpty() ? SoundEvents.SHELF_PLACE_ITEM : SoundEvents.SHELF_TAKE_ITEM, SoundSource.BLOCKS, 1, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }
}

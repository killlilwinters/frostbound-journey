package dev.frostbound.citadel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A belt that carries parcels for show, and whoever stands on it for real. */
public class ToyConveyorBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** Blocks the belt moves in a tick. The texture scrolls sixteen pixels in 32 ticks to match. */
    public static final double SPEED = 1 / 32.0;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 7, 16);

    public ToyConveyorBlock(Properties properties) { super(properties); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity.isSteppingCarefully()) return;
        Direction way = state.getValue(FACING);
        var motion = entity.getDeltaMovement();
        if (motion.dot(way.getUnitVec3()) < 0.06) entity.setDeltaMovement(motion.add(way.getUnitVec3().scale(0.03)));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineEntity(pos, state); }
}

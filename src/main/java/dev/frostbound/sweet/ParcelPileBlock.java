package dev.frostbound.sweet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A heap of small wrapped parcels, as it lies in a gift minecart and on the platforms beside the rails. */
public class ParcelPileBlock extends Block {
    /** Heaps 0 to 3 are full loads, 4 is what is left when everything worth having has been taken out. */
    public static final IntegerProperty PILE = IntegerProperty.create("pile", 0, 4);
    public static final int LOADS = 4;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16), LOW = Block.box(0, 0, 0, 16, 7, 16);

    public ParcelPileBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PILE, 0).setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PILE, HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PILE, context.getLevel().getRandom().nextInt(LOADS)).setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(PILE) == LOADS ? LOW : SHAPE;
    }

    @Override protected boolean isPathfindable(BlockState state, PathComputationType type) { return false; }
}

package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Something that dangles from the block above: tinsel vines, lantern fruit, icing drips. Survives under any
 * sturdy bottom face, under leaves, or under another hanging decoration (so tinsel can form long strands).
 */
public class HangingDecorBlock extends Block {
    private final VoxelShape shape;

    public HangingDecorBlock(Properties properties, double width, double height) {
        super(properties);
        double inset = (16.0 - width) / 2.0;
        this.shape = Block.box(inset, 16.0 - height, inset, 16.0 - inset, 16.0, 16.0 - inset);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        return aboveState.isFaceSturdy(level, above, Direction.DOWN)
            || aboveState.is(BlockTags.LEAVES)
            || aboveState.getBlock() instanceof HangingDecorBlock
            || aboveState.getBlock() instanceof DecorLeavesBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}

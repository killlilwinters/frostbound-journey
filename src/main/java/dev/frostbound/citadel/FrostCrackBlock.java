package dev.frostbound.citadel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A glowing crack in the floor of the Great Hall. Only the Frost King's last stand draws them. */
public class FrostCrackBlock extends Block {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 0.5, 16);

    public FrostCrackBlock(Properties properties) { super(properties); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}

package dev.frostbound.cotton;

import dev.frostbound.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/** A cone of cotton candy, stuck into the ground. It also takes in snow and in mint turf, which is how the first ones were found to grow. */
public class ConeBlock extends SaplingBlock {
    public ConeBlock(TreeGrower grower, Properties properties) { super(grower, properties); }

    @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) { return state.is(ModTags.Blocks.SUPPORTS_FROST_PLANTS) || super.mayPlaceOn(state, level, pos); }
}

package dev.frostbound.block;

import dev.frostbound.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Small ground plant that is happy on snow, icing and frozen soils (cross model, no collision). */
public class FrostPlantBlock extends VegetationBlock {
    private final VoxelShape shape;

    public FrostPlantBlock(Properties properties, double width, double height) {
        super(properties);
        double inset = (16.0 - width) / 2.0;
        this.shape = Block.box(inset, 0.0, inset, 16.0 - inset, height, 16.0 - inset);
    }

    public FrostPlantBlock(Properties properties) {
        this(properties, 12.0, 13.0);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ModTags.Blocks.SUPPORTS_FROST_PLANTS) || state.is(BlockTags.SUPPORTS_VEGETATION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}

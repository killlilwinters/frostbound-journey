package dev.frostbound.tale;

import dev.frostbound.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Grass two blocks tall that is happy on snow. */
public class TallFrostPlantBlock extends DoublePlantBlock {
    public TallFrostPlantBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ModTags.Blocks.SUPPORTS_FROST_PLANTS) || state.is(BlockTags.SUPPORTS_VEGETATION);
    }
}

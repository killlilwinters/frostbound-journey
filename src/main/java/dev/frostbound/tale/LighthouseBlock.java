package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The great lens of a lighthouse. Two shafts of light go round from it (tale/client/LighthouseRenderer) as long as nothing solid stands beside it all round. */
public class LighthouseBlock extends BaseEntityBlock {
    public LighthouseBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Lens(pos, state);
    }

    /** Holds nothing: it is there so that the light has something to be drawn from. */
    public static class Lens extends BlockEntity {
        public Lens(BlockPos pos, BlockState state) {
            super(HarborBlocks.LIGHTHOUSE_LENS.get(), pos, state);
        }
    }
}

package dev.frostbound.nether;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IcicleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;

/**
 * An icicle of the Frost King's own ice. A vanilla icicle longer than one block drops as soon as a lantern stands near it
 * or it hangs in the Nether; this one neither melts nor grows, so castles and the Frozen Nether keep their shape.
 */
public class EverfrostIcicleBlock extends IcicleBlock {
    public EverfrostIcicleBlock(Properties properties) {
        super(Blocks.PACKED_ICE.defaultBlockState(), properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

    /** The {@code i}-th block, counted from the root, of an icicle {@code length} blocks long. */
    public static BlockState segment(BlockState icicle, Direction tip, int i, int length) {
        SpeleothemThickness thickness = i == length - 1 ? SpeleothemThickness.TIP : i == length - 2 ? SpeleothemThickness.FRUSTUM
            : i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE;
        return icicle.setValue(TIP_DIRECTION, tip).setValue(THICKNESS, thickness).setValue(BlockStateProperties.ATTACHED, i == 0);
    }
}

package dev.frostbound.realm;

import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class FrostTuft extends VegetationBlock {
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 9, 14);

    FrostTuft(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ModBlocks.CLOUD_BLOCK.get());
    }

    // Leave a few plants as seed. Only colonise snow-covered cloud, never paths, bridges or empty rooms.
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.dimension() != RealmModule.REALM || random.nextInt(4) != 0) return;
        BlockPos next = pos.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
        if (level.hasChunkAt(next) && level.getBlockState(next).is(Blocks.SNOW) && state.canSurvive(level, next))
            level.setBlockAndUpdate(next, state);
    }
}

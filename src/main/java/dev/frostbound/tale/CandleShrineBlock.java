package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A low stepped pedestal with vigil candles. Within its light the blizzard is quiet and nothing hostile rises from the stones (HallowedGround). */
public class CandleShrineBlock extends Block {
    /** Where the wicks burn: x, y, z in sixteenths. The model in tools/assets/tale_assets_10_12.py has the same. */
    private static final int[][] WICKS = {{8, 18, 7}, {4, 14, 6}, {12, 15, 5}, {5, 12, 12}, {11, 13, 11}};
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(2, 4, 2, 14, 8, 14), Block.box(3, 8, 4, 13, 14, 13));

    public CandleShrineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        int[] w = WICKS[random.nextInt(WICKS.length)];
        level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, pos.getX() + w[0] / 16.0, pos.getY() + w[1] / 16.0, pos.getZ() + w[2] / 16.0, 0, 0, 0);
    }
}

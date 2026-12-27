package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The foliage of our own trees and hedges: peppermint leaves, holly, fairy-lit and ornament-hung spruce boughs. It stands by itself, unlike the leaves of the game, and withers
 * only when the trunk it hangs on is felled ({@link Crowns}). Optionally sheds a gentle sparkle so lit trees twinkle at night.
 */
public class DecorLeavesBlock extends Block {
    /** Whether somebody has put it there. Then it stays whatever happens to the logs near it. */
    public static final BooleanProperty PERSISTENT = LeavesBlock.PERSISTENT;
    private final boolean twinkles, bush;

    /** {@code bush}: grows out of the ground and needs no trunk. */
    public DecorLeavesBlock(Properties properties, boolean twinkles, boolean bush) {
        super(properties);
        this.twinkles = twinkles;
        this.bush = bush;
        registerDefaultState(stateDefinition.any().setValue(PERSISTENT, false));
    }

    boolean withers(BlockState state) {
        return !bush && !state.getValue(PERSISTENT);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PERSISTENT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PERSISTENT, true);
    }

    /** Its time has come, unless somebody has put a log back. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!withers(state) || Crowns.held(level, pos)) return;
        dropResources(state, level, pos);
        level.removeBlock(pos, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (twinkles && random.nextInt(40) == 0 && level.getBlockState(pos.below()).isAir()) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() - 0.05,
                pos.getZ() + random.nextDouble(), 0.0, -0.01, 0.0);
        }
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}

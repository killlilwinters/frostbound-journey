package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Non-decaying decorative foliage: peppermint leaves, holly, fairy-lit and ornament-hung spruce boughs.
 * Optionally sheds a gentle sparkle so lit trees twinkle at night.
 */
public class DecorLeavesBlock extends Block {
    private final boolean twinkles;

    public DecorLeavesBlock(Properties properties, boolean twinkles) {
        super(properties);
        this.twinkles = twinkles;
    }

    public DecorLeavesBlock(Properties properties) {
        this(properties, false);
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

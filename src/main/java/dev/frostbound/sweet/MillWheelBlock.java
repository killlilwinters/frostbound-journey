package dev.frostbound.sweet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The axle of a mill wheel seven blocks across. It turns for as long as something flows or stands under it; the wheel itself can be walked through. */
public class MillWheelBlock extends RotatedPillarBlock implements EntityBlock {
    /** Ticks for one turn of the wheel, and how far down its paddles reach. */
    public static final int PERIOD = 320, RADIUS = 4;

    public MillWheelBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweetModule.WheelEntity(pos, state); }

    public static boolean driven(BlockGetter level, BlockPos axle) {
        return !level.getFluidState(axle.below(RADIUS - 1)).isEmpty() || !level.getFluidState(axle.below(RADIUS)).isEmpty();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!driven(level, pos)) return;
        if (random.nextInt(14) == 0) level.playLocalSound(pos, SoundEvents.LADDER.stepSound().orElseThrow().value(), SoundSource.BLOCKS, 0.5F, 0.42F + random.nextFloat() * 0.12F, false);
        // what the rising paddles have scooped up runs off them again
        var below = level.getBlockState(pos.below(RADIUS - 1));
        if (below.getFluidState().isEmpty()) return;
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        for (int k = 0; k < 2; k++) {
            double out = 2.6 + random.nextDouble(), up = random.nextDouble() * 4 - 2.5, side = random.nextDouble() * 1.6 - 0.8;
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, below), pos.getX() + 0.5 + (alongX ? side : out), pos.getY() + 0.5 + up, pos.getZ() + 0.5 + (alongX ? out : side), 0, 0, 0);
        }
    }
}

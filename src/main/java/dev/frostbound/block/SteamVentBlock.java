package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Brass vent that puffs warm white steam in a rhythmic beat (Clockwork Frostwood Gorge, mineral brooks). */
public class SteamVentBlock extends Block {
    public SteamVentBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) return;
        // Puff in bursts: a few ticks of every ~3 seconds, offset per block so a field of vents ripples.
        long phase = (level.getGameTime() + (pos.asLong() & 63)) % 60;
        if (phase < 8) {
            for (int i = 0; i < 2; i++) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                    pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05, pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                    (random.nextDouble() - 0.5) * 0.01, 0.06 + random.nextDouble() * 0.04, (random.nextDouble() - 0.5) * 0.01);
            }
            if (phase == 0 && random.nextInt(3) == 0) {
                level.playLocalSound(pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.15f, 1.6f + random.nextFloat() * 0.3f, false);
            }
        }
    }
}

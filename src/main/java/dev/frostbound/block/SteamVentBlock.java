package dev.frostbound.block;

import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Brass vent that lets go of a burst of warm steam every few seconds, with a hiss (Clockwork Frostwood Gorge, mineral brooks). */
public class SteamVentBlock extends Block {
    private static final int PUFFS = 5;

    public SteamVentBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0 || level.getBlockState(pos.above()).isCollisionShapeFullBlock(level, pos.above())) return;
        for (int i = 0; i < PUFFS; i++) {
            level.addAlwaysVisibleParticle(ModParticles.STEAM.get(), true, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.05 + i * 0.12,
                pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, 0.012 * i, 0.0);
        }
        level.playLocalSound(pos, ModSounds.STEAM_HISS.get(), SoundSource.BLOCKS, 0.3F, 0.9F + random.nextFloat() * 0.25F, false);
    }
}

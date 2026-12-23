package dev.frostbound.tale;

import dev.frostbound.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Petals of the giant bellflowers. Shining pollen trickles out from under them; whoever walks through it takes some along (TaleEvents). */
public class BlossomBlock extends Block {
    public BlossomBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0 && level.getBlockState(pos.below()).isAir()) {
            level.addParticle(ModParticles.POLLEN.get(), pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(),
                (random.nextDouble() - 0.5) * 0.01, -0.03, (random.nextDouble() - 0.5) * 0.01);
        }
    }
}

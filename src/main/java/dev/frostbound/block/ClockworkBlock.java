package dev.frostbound.block;

import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A block full of small wheels. Now and then one of them moves on by a tooth, and one hears it from nearby. */
public class ClockworkBlock extends Block {
    /** A wheel of forty such blocks beside a player ticks about every three seconds. */
    private static final int RARE = 400;

    public ClockworkBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(RARE) == 0) level.playLocalSound(pos, ModSounds.GEAR_TICK.get(), SoundSource.BLOCKS, 0.3F, 0.9F + random.nextFloat() * 0.2F, false);
    }
}

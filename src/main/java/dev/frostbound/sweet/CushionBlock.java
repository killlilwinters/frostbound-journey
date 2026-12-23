package dev.frostbound.sweet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Marshmallow and spun sugar: only a part of a fall hurts, and a puff of sugar flies up. */
public class CushionBlock extends Block {
    private final float hurts;

    public CushionBlock(Properties properties, float hurts) {
        super(properties);
        this.hurts = hurts;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        entity.causeFallDamage(fallDistance, this.hurts, level.damageSources().fall());
        if (level instanceof ServerLevel server && fallDistance > 1.5) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), entity.getX(), pos.getY() + 1.05, entity.getZ(), Math.min(30, 6 + (int) fallDistance * 2), 0.35, 0.05, 0.35, 0.06);
        }
    }
}

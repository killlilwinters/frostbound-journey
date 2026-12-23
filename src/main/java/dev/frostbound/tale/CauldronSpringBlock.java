package dev.frostbound.tale;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/** What seeps up through the mire has steeped in roots for ages: it warms who sits in it, and bottled it is an awkward potion already (TaleEvents). */
public class CauldronSpringBlock extends LiquidBlock {
    public CauldronSpringBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effects, isPrecise);
        if (level.isClientSide() || !(entity instanceof Player player) || player.tickCount % 10 != 0) return;
        player.removeEffect(ModEffects.FLASH_FREEZE);
        player.setTicksFrozen(0);
        WarmthManager.add(player, 4.0F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (!state.getFluidState().isSource() || !level.getBlockState(pos.above()).isAir()) return;
        double x = pos.getX() + random.nextDouble(), z = pos.getZ() + random.nextDouble();
        if (random.nextInt(3) == 0) level.addParticle(ModParticles.STEAM.get(), x, pos.getY() + 0.95, z, 0.0, 0.03 + random.nextDouble() * 0.03, 0.0);
        if (random.nextInt(5) == 0) level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.92, z, 0.0, 0.01, 0.0);
        if (random.nextInt(140) == 0) {
            level.playLocalSound(x, pos.getY() + 0.9, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.5F, 0.6F + random.nextFloat() * 0.3F, false);
        }
    }
}

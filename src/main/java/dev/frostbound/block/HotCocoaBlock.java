package dev.frostbound.block;

import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Steaming Hot Cocoa. Bathing in it grants Cozy Regeneration; WarmthManager additionally refills warmth to 100%.
 */
public class HotCocoaBlock extends LiquidBlock {
    public HotCocoaBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effects, isPrecise);
        if (!level.isClientSide() && entity instanceof LivingEntity living) {
            int seconds = FrostboundConfig.SERVER.cozyRegenerationSeconds.get();
            MobEffectInstance current = living.getEffect(ModEffects.COZY_REGENERATION);
            if (seconds > 0 && (current == null || current.getDuration() <= 20 * Math.max(0, seconds - 5))) {
                living.addEffect(new MobEffectInstance(ModEffects.COZY_REGENERATION, 20 * seconds, 0, true, true, true));
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir() && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextDouble(), pos.getY() + 0.95,
                pos.getZ() + random.nextDouble(), 0.0, 0.03 + random.nextDouble() * 0.02, 0.0);
        }
    }
}

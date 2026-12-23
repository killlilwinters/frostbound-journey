package dev.frostbound.tale;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/** Water from deep under the terraces. It takes the frost out of anybody at once, and Steaming Vigor keeps the cold off for a while after. */
public class ThermalSpringBlock extends LiquidBlock {
    private static final int VIGOR = 20 * 90;

    public ThermalSpringBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effects, isPrecise);
        if (level.isClientSide() || !(entity instanceof LivingEntity living)) return;
        living.removeEffect(ModEffects.FLASH_FREEZE);
        living.removeEffect(ModEffects.CHILLED);
        living.setTicksFrozen(0);
        if (living instanceof Player player && WarmthManager.get(player) < WarmthManager.MAX) WarmthManager.set(player, WarmthManager.MAX);
        MobEffectInstance now = living.getEffect(ModEffects.STEAMING_VIGOR);
        if (now == null || now.getDuration() < VIGOR - 100) living.addEffect(new MobEffectInstance(ModEffects.STEAMING_VIGOR, VIGOR, 0, true, true, true));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (state.getFluidState().isSource() && random.nextInt(3) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ModParticles.STEAM.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.95, pos.getZ() + random.nextDouble(),
                0.0, 0.03 + random.nextDouble() * 0.03, 0.0);
        }
    }
}

package dev.frostbound.sweet;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

/** The four warm liquids. All of them take the frost out of whoever wades in; each has a manner of its own besides. */
public class SweetLiquidBlock extends LiquidBlock {
    public enum Manner {
        /** Heats quickly, is slow to drown in, and thaws the ice it touches. */ CHOCOLATE(2.0F),
        /** Holds monsters fast. */ CARAMEL(1.2F),
        SYRUP(0.6F),
        /** Hot spring: heats at once. */ MINT(4.0F);

        final float warmth;
        Manner(float warmth) { this.warmth = warmth; }
    }

    private final Manner manner;

    public SweetLiquidBlock(FlowingFluid fluid, Manner manner, Properties properties) {
        super(fluid, properties);
        this.manner = manner;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effects, isPrecise);
        if (this.manner == Manner.CARAMEL && entity instanceof Enemy) entity.makeStuckInBlock(state, new Vec3(0.35, 0.25, 0.35));
        if (level.isClientSide() || !(entity instanceof LivingEntity living) || !living.blockPosition().equals(pos)) return;       // once a tick, however many blocks it stands in
        living.removeEffect(ModEffects.CHILLED);
        living.setTicksFrozen(Math.max(0, living.getTicksFrozen() - 4));
        if (this.manner == Manner.MINT) living.removeEffect(ModEffects.FLASH_FREEZE);
        if (living instanceof Player player) {
            if (WarmthManager.get(player) < WarmthManager.MAX) WarmthManager.add(player, this.manner.warmth);
            // Chocolate is so rich that a breath lasts three times as long in it.
            if (this.manner == Manner.CHOCOLATE && player.isUnderWater() && level.getGameTime() % 3 != 0) player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 1));
        }
        if (this.manner == Manner.CARAMEL && living instanceof Enemy) living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, true));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (this.manner == Manner.CHOCOLATE && state.getFluidState().isSource() && !level.isClientSide()) {
            for (Direction side : Direction.values()) {
                BlockPos ice = pos.relative(side);
                if (level.getBlockState(ice).is(BlockTags.ICE) && level.getBlockState(ice).is(Blocks.ICE)) {
                    level.setBlockAndUpdate(ice, Blocks.WATER.defaultBlockState());
                    level.playSound(null, ice, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.6F);
                }
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(this.manner == Manner.SYRUP ? 24 : 9) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ModParticles.STEAM.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.95, pos.getZ() + random.nextDouble(), 0.0, 0.02 + random.nextDouble() * 0.03, 0.0);
        }
    }
}

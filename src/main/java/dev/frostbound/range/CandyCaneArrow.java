package dev.frostbound.range;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Boiled sugar with a flint in it. It breaks on whomever it hits, and the splinters stick: for a while they can hardly lift their feet. */
public final class CandyCaneArrow extends AbstractArrow {
    private static final int STICKY = 120;

    public CandyCaneArrow(EntityType<? extends CandyCaneArrow> type, Level level) {
        super(type, level);
        setBaseDamage(2.5);
    }

    public CandyCaneArrow(Level level, LivingEntity owner, ItemStack stack, @Nullable ItemStack weapon) {
        super(RangeModule.CANDY_CANE_ARROW_ENTITY.get(), owner, level, stack, weapon);
        setBaseDamage(2.5);
    }

    public CandyCaneArrow(Level level, double x, double y, double z, ItemStack stack) {
        super(RangeModule.CANDY_CANE_ARROW_ENTITY.get(), x, y, z, level, stack, null);
        setBaseDamage(2.5);
    }

    @Override protected void doPostHurtEffects(LivingEntity victim) {
        super.doPostHurtEffects(victim);
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, STICKY, 2), getEffectSource());
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STICKY, 0), getEffectSource());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dev.frostbound.registry.ModBlocks.CANDY_CANE_BLOCK.get().defaultBlockState()), getX(), getY(), getZ(), 14, 0.15, 0.15, 0.15, 0.05);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.5F);
        }
    }

    @Override protected ItemStack getDefaultPickupItem() { return new ItemStack(RangeModule.CANDY_CANE_ARROW.get()); }
}

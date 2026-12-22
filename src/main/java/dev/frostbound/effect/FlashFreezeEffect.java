package dev.frostbound.effect;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.nether.NetherSounds;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * What an Ice Blaze's volley does (spec section 11): Slowness II, no sprinting, a slower swing and heavy frostbite for five or six
 * seconds, with three seconds of Mining Fatigue on top. The client adds blue hearts and ice creeping in from the screen edges. It
 * takes a shield, cover or a friend to get out of it; a hot drink thaws it at once.
 */
public class FlashFreezeEffect extends MobEffect {
    private static final int BITE = 30;

    public FlashFreezeEffect() {
        super(MobEffectCategory.HARMFUL, 0xBFF3FF, ParticleTypes.FREEZING);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Frostbound.id("effect.flash_freeze.speed"), -0.30, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, Frostbound.id("effect.flash_freeze.attack_speed"), -0.20, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        mob.setSprinting(false);
        if (mob.tickCount % BITE != 0) return true;
        if (mob instanceof Player player) WarmthManager.add(player, -3.0F);
        if (mob.getHealth() > 1.0F) mob.hurtServer(level, level.damageSources().freeze(), 1.0F);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        return true;
    }

    /** Freeze a victim. Frost Resistance shrugs it off and a full winter outfit halves the time. */
    public static void apply(LivingEntity target, @Nullable Entity source) {
        if (target.hasEffect(ModEffects.FROST_RESISTANCE) || target.is(EntityTypeTags.IMMUNE_TO_FREEZING)) return;
        float warmth = target instanceof Player player ? WarmthManager.insulation(player) : target.canFreeze() ? 0.0F : 1.0F;
        int ticks = Math.round(FrostboundConfig.SERVER.flashFreezeSeconds.get().floatValue() * 20.0F * (1.0F - 0.5F * warmth));
        if (!target.addEffect(new MobEffectInstance(ModEffects.FLASH_FREEZE, ticks), source)) return;
        target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, Math.min(ticks, 60)), source);
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), NetherSounds.FLASH_FREEZE.get(), target.getSoundSource(), 1.0F, 1.0F);
    }
}

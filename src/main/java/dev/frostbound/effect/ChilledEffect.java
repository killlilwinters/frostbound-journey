package dev.frostbound.effect;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * The Ice Legion's signature debuff (spec section 9): Slowness I plus frostbite. Each level slows by 15%, drains warmth
 * and nips for half a heart every three seconds, but like poison it never lands the killing blow.
 */
public class ChilledEffect extends MobEffect {
    public ChilledEffect() {
        super(MobEffectCategory.HARMFUL, 0x8FE3FF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Frostbound.id("effect.chilled.speed"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, Frostbound.id("effect.chilled.attack_speed"), -0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        if (mob instanceof Player player) {
            WarmthManager.add(player, -(1.5F + amplification));
        }
        if (mob.getHealth() > 1.0F && mob.canFreeze()) {
            mob.hurtServer(level, level.damageSources().freeze(), 1.0F);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        return tickCount % 60 == 0;
    }

    /** Chill a victim. Frost Resistance shrugs it off; cold-proof clothing halves it. */
    public static void apply(LivingEntity target, int seconds, int amplifier, @Nullable Entity source) {
        if (target.hasEffect(ModEffects.FROST_RESISTANCE)) return;
        int ticks = seconds * 20;
        if (target.canFreeze()) {
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() - 1, target.getTicksFrozen() + 50));
        } else {
            ticks /= 2;
        }
        target.addEffect(new MobEffectInstance(ModEffects.CHILLED, ticks, amplifier), source);
    }
}

package dev.frostbound.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Gentle regeneration from Hot Cocoa Springs and hearths: half a heart every 2.5 seconds. */
public class CozyRegenerationEffect extends MobEffect {
    public CozyRegenerationEffect() {
        this(0xC77B3B);
    }

    public CozyRegenerationEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        if (mob.getHealth() < mob.getMaxHealth()) {
            mob.heal(1.0F);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        int interval = 50 >> amplification;
        return interval <= 0 || tickCount % interval == 0;
    }
}

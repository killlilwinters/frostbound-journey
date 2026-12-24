package dev.frostbound.effect;

import dev.frostbound.entity.mob.GlacialForeman;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.InstantaneousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Ice melts off at once: Flash Freeze, the chill in the limbs, the frost on the skin. Some warmth comes back with it. */
public class ThawEffect extends InstantaneousMobEffect {
    public ThawEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF0C45C);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        mob.removeEffect(ModEffects.FLASH_FREEZE);
        mob.removeEffect(ModEffects.CHILLED);
        mob.setTicksFrozen(0);
        if (mob instanceof Player player) WarmthManager.add(player, 40.0F);
        if (mob instanceof GlacialForeman foreman) foreman.steamed(level);
        return true;
    }
}

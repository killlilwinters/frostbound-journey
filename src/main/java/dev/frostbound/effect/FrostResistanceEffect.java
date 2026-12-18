package dev.frostbound.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** The cold cannot touch you: no warmth is lost to climate, wind or blizzards. WarmthManager applies it. */
public class FrostResistanceEffect extends MobEffect {
    public FrostResistanceEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8FE3FF);
    }
}

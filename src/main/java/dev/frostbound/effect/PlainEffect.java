package dev.frostbound.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** An effect that does nothing by itself. Attribute modifiers, or whoever asks for it, give it its meaning. */
public class PlainEffect extends MobEffect {
    public PlainEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}

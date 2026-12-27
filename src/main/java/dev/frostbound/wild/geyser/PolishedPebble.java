package dev.frostbound.wild.geyser;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Rock candy that somebody has carried under one arm for a year. For a moment one feels like jumping, and comes down slowly. */
public class PolishedPebble extends Item {
    private static final int LASTS = 20 * 12;

    public PolishedPebble(Properties properties) { super(properties); }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide()) {
            eater.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, LASTS, 1));
            eater.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LASTS));
        }
        return super.finishUsingItem(stack, level, eater);
    }
}

package dev.frostbound.wild.apothecary;

import dev.frostbound.registry.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What the Apothecary was once paid with. It takes a chill away, and it gives somebody who has been distilled their strength back. */
public class HoneyDrops extends Item {
    public HoneyDrops(Properties properties) { super(properties); }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity who) {
        if (level instanceof ServerLevel) {
            who.removeEffect(ModEffects.CHILLED);
            who.removeEffect(Distilled.EFFECT);
        }
        return super.finishUsingItem(stack, level, who);
    }
}

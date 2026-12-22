package dev.frostbound.village;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Burns for a minute once it is lit. The sparks and the light come from the client, in {@code SparklerGlow}. */
public final class SparklerItem extends Item {
    // Damage zero is unlit. Lighting it takes the first point, and every second takes another.
    static final int DURABILITY = 61;

    SparklerItem(Properties properties) {
        super(properties.durability(DURABILITY));
    }

    public static boolean burning(ItemStack stack) {
        return stack.getItem() instanceof SparklerItem && stack.isDamaged();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isDamaged()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            stack.setDamageValue(1);
            server.playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.4F, 1.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!stack.isDamaged()) return;
        if (slot != null && level.getGameTime() % 10 == 0)
            level.playSound(null, owner.getX(), owner.getEyeY(), owner.getZ(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.18F, 1.8F);
        if (level.getGameTime() % 20 != 0) return;
        int damage = stack.getDamageValue() + 1;
        if (damage >= stack.getMaxDamage()) stack.shrink(1);
        else stack.setDamageValue(damage);
    }

    /** It burns down every second, and the hand must not drop out of sight each time. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack) || oldStack.isDamaged() != newStack.isDamaged();
    }
}

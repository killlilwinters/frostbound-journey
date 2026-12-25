package dev.frostbound.range;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Taller than whoever it was made for. It takes half as long again to draw, and then shoots a third faster, and dead straight. */
public final class LongbowItem extends BowItem {
    static final int DRAW = 30;
    private static final float SPEED = 4.0F;

    LongbowItem(Properties properties) { super(properties); }

    static float power(int held) {
        float pull = held / (float) DRAW;
        return Math.min(1, (pull * pull + pull * 2) / 3);
    }

    @Override public boolean releaseUsing(ItemStack bow, Level level, LivingEntity entity, int left) {
        if (!(entity instanceof Player player)) return false;
        ItemStack ammo = player.getProjectile(bow);
        if (ammo.isEmpty()) return false;
        int held = net.neoforged.neoforge.event.EventHooks.onArrowLoose(bow, level, player, getUseDuration(bow, entity) - left);
        float power = held < 0 ? 0 : power(held);
        if (power < 0.1F) return false;
        List<ItemStack> shots = draw(bow, ammo, player);
        if (level instanceof ServerLevel server && !shots.isEmpty()) shoot(server, player, player.getUsedItemHand(), bow, shots, power * SPEED, power == 1 ? 0 : 1, power == 1, null);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, 0.8F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.35F);
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}

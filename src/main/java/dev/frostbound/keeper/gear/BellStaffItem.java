package dev.frostbound.keeper.gear;

import dev.frostbound.citadel.FrostNova;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The Arch-Deacon's bell staff. Set down hard on the ground it rings, and a ring of frost runs out from it that spares friends and cattle. */
public class BellStaffItem extends Item {
    static final int COOLDOWN = 180;

    public BellStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.onGround()) return InteractionResult.PASS;
        ItemStack staff = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            FrostNova.spread(server, player, 10.0F);
            server.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2.0F, 0.55F);
            player.getCooldowns().addCooldown(staff, COOLDOWN);
            staff.hurtAndBreak(2, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}

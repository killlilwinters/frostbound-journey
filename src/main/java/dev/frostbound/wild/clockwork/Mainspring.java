package dev.frostbound.wild.clockwork;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The spring of a hare. Whoever winds it up in his hand is, for ten seconds, as quick as it was. */
public class Mainspring extends Item {
    private static final int LASTS = 200;

    public Mainspring(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, LASTS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, LASTS, 1));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ClockworkLife.SPRING.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(stack, LASTS);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}

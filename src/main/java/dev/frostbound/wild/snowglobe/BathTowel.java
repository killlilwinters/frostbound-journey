package dev.frostbound.wild.snowglobe;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Rubs one dry. Whoever is dry is not cold any more. */
public class BathTowel extends Item {
    private static final float WARMTH = 25;

    public BathTowel(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack towel = player.getItemInHand(hand);
        level.playSound(player, player.blockPosition(), SnowglobeLife.FOLD.get(), SoundSource.PLAYERS, 0.8F, 0.8F);
        if (player instanceof ServerPlayer) {
            player.removeEffect(ModEffects.CHILLED);
            player.setTicksFrozen(0);
            WarmthManager.add(player, WARMTH);
            player.getCooldowns().addCooldown(towel, 300);
            towel.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }
}

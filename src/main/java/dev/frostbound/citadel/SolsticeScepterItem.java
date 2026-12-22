package dev.frostbound.citadel;

import dev.frostbound.survival.BlizzardManager;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Scepter of the Solstice: the Frost King's scepter, reforged. It strikes like a heavy sword, throws three arcing stars,
 * and when its bearer crouches and lifts it to the sky the storm overhead breaks up.
 */
public class SolsticeScepterItem extends Item {
    static final int COOLDOWN = 60, SKY_COOLDOWN = 1200;
    /** How steeply one has to look up, in degrees. */
    private static final float SKYWARD = -50.0F;

    public SolsticeScepterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack scepter = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() && player.getXRot() < SKYWARD) return clearSky(level, player, hand, scepter);
        if (level instanceof ServerLevel server) {
            for (int i = -1; i <= 1; i++) {
                SolsticeStar star = new SolsticeStar(server, player);
                star.shootFromRotation(player, player.getXRot() - 4.0F, player.getYRot() + i * 9.0F, 0.0F, 1.5F, 0.4F);
                server.addFreshEntity(star);
            }
            server.playSound(null, player.blockPosition(), CitadelSounds.STAR_BOLT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(scepter, COOLDOWN);
            scepter.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult clearSky(Level level, Player player, InteractionHand hand, ItemStack scepter) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer bearer)) return InteractionResult.SUCCESS;
        boolean storm = level.dimension() == Level.OVERWORLD && (BlizzardManager.isActive(server.getServer()) || level.isRaining());
        if (!storm || !level.canSeeSky(player.blockPosition().above())) {
            bearer.sendOverlayMessage(Component.translatable("item.frostbound.solstice_scepter.calm"));
            return InteractionResult.FAIL;
        }
        BlizzardManager.stop(server.getServer(), true);
        for (int i = 0; i < 60; i++) {
            server.sendParticles(Liberation.aurora(server.getRandom()), player.getX(), player.getEyeY() + i * 0.6, player.getZ(), 3, 0.15 + i * 0.03, 0.2, 0.15 + i * 0.03, 0.0);
        }
        server.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getEyeY() + 1.0, player.getZ(), 80, 0.2, 0.5, 0.2, 0.3);
        server.playSound(null, player.blockPosition(), CitadelSounds.CHIMES.get(), SoundSource.PLAYERS, 3.0F, 0.8F);
        player.getCooldowns().addCooldown(scepter, SKY_COOLDOWN);
        scepter.hurtAndBreak(20, player, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.frostbound.solstice_scepter.stars").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.frostbound.solstice_scepter.sky").withStyle(ChatFormatting.GRAY));
    }
}

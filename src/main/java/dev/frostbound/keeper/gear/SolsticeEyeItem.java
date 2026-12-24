package dev.frostbound.keeper.gear;

import dev.frostbound.citadel.Advances;
import dev.frostbound.keeper.Church;
import dev.frostbound.keeper.KeeperModule;
import dev.frostbound.keeper.SolsticeEye;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An aurora star that looks for the light it came from. Thrown into the air it shows the way to the cathedral. */
public class SolsticeEyeItem extends Item {
    public SolsticeEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack eye = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer thrower)) return InteractionResult.SUCCESS;
        Church church = Church.of(server).orElse(null);
        if (church == null) {
            thrower.sendOverlayMessage(Component.translatable("item.frostbound.eye_of_the_solstice.lost"));
            return InteractionResult.FAIL;
        }
        SolsticeEye flight = new SolsticeEye(KeeperModule.EYE_IN_FLIGHT.get(), level);
        flight.setPos(player.getX(), player.getY(0.6), player.getZ());
        flight.toward(church.point(0, 0, 53));
        level.addFreshEntity(flight);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.7F, 1.4F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.4F, 1.3F);
        Advances.grant(List.of(thrower), "eye_of_the_solstice");
        eye.consume(1, player);
        return InteractionResult.SUCCESS_SERVER;
    }
}

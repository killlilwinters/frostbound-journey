package dev.frostbound.village;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class PartyPopperItem extends Item {
    private static final int[] CONFETTI = {0xFF3546, 0xFFE165, 0x35DE89, 0xFEFAEA, 0x59DBFD};

    PartyPopperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.2));
            for (int color : CONFETTI) {
                server.sendParticles(new DustParticleOptions(color, 1.2F), p.x, p.y, p.z, 12, 0.28, 0.26, 0.28, 0.42);
            }
            server.playSound(null, p.x, p.y, p.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.55F, 1.7F);
            player.getItemInHand(hand).consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}

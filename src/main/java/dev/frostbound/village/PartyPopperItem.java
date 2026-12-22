package dev.frostbound.village;

import dev.frostbound.party.PartyModule;
import dev.frostbound.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One loud pop and a cone of paper that floats down on everybody. */
final class PartyPopperItem extends Item {
    private static final int SCRAPS = 140;

    PartyPopperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            RandomSource random = server.getRandom();
            Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(look.scale(0.7)).add(0.0, -0.15, 0.0);
            for (int i = 0; i < SCRAPS; i++) {
                double speed = 0.15 + random.nextDouble() * 0.7, wide = 0.8;
                Vec3 way = look.add((random.nextDouble() - 0.5) * wide, (random.nextDouble() - 0.35) * wide, (random.nextDouble() - 0.5) * wide).scale(speed);
                server.sendParticles(ModParticles.CONFETTI.get(), from.x, from.y, from.z, 0, way.x, way.y, way.z, 1.0);
            }
            server.playSound(null, from.x, from.y, from.z, PartyModule.POP.get(), SoundSource.PLAYERS, 1.0F, 0.9F + random.nextFloat() * 0.2F);
            player.getItemInHand(hand).consume(1, player);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 8);
        }
        return InteractionResult.SUCCESS;
    }
}

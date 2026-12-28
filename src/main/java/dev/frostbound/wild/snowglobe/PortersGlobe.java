package dev.frostbound.wild.snowglobe;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Shake it, and it snows round whoever holds it. For as long as that takes, nothing that is after them can see where they are. */
public class PortersGlobe extends Item {
    private static final double FAR = 8;
    /** What has more health than that has seen snow before. */
    private static final float SMALL = 60;
    /** How long it snows, and how long it takes until one can shake it again. */
    static final int SNOWS = 100, RESTS = 600;

    public PortersGlobe(Properties properties) { super(properties); }

    /** A monster looks for its target again and again: to forget it once is not enough. */
    static void hides(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && event.getEntity().getMaxHealth() <= SMALL
            && player.getCooldowns().getCooldownPercent(SnowglobeLife.PORTERS_GLOBE.toStack(), 0) > 1 - SNOWS / (float) RESTS) event.setCanceled(true);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        level.playSound(player, player.blockPosition(), SnowglobeLife.GLOBE_SHAKE.get(), SoundSource.PLAYERS, 1, 1.5F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.2, player.getZ(), 220, 1.6, 0.9, 1.6, 0.06);
            List<Mob> near = server.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FAR, 4, FAR), m -> m.getTarget() == player && m.getMaxHealth() <= SMALL);
            for (Mob one : near) {
                one.setTarget(null);
                one.setLastHurtByMob(null);
                one.getNavigation().stop();
                if (one instanceof Globebearer) one.playSound(SnowglobeLife.HOIST.get(), 0.6F, 1.4F);                    // that is one of his
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), RESTS);
        }
        return InteractionResult.SUCCESS;
    }
}

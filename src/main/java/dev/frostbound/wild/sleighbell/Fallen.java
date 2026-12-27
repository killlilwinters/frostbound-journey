package dev.frostbound.wild.sleighbell;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/** Those who have been taken off their feet lie in the snow for a moment. They can crawl, and hit, and eat. Both sides keep count, for a player decides for themselves how they stand. */
final class Fallen {
    private static final Map<Player, Integer> LEFT = Collections.synchronizedMap(new WeakHashMap<>());

    private Fallen() {}

    static void lay(LivingEntity one, int ticks) {
        if (one instanceof Player player) {
            if (player.getForcedPose() != null && !LEFT.containsKey(player)) return;                              // somebody else has a say in it already
            LEFT.put(player, ticks);
            player.setForcedPose(Pose.SWIMMING);
        } else one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 5, false, false));
    }

    static boolean lies(LivingEntity one) { return one instanceof Player player && LEFT.containsKey(player); }

    static void tick(Player player) {
        Integer left = LEFT.get(player);
        if (left == null) return;
        if (left > 1 && player.isAlive() && !player.isPassenger() && !player.isSpectator()) LEFT.put(player, left - 1);
        else {
            LEFT.remove(player);
            player.setForcedPose(null);
        }
    }
}

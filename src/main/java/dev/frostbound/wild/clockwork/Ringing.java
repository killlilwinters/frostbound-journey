package dev.frostbound.wild.clockwork;

import dev.frostbound.Frostbound;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Whoever the hour has struck goes on ringing with it, and for as long as that lasts can walk only as the clock walks: on the beat. Jumping is not touched by it. It ends by itself after four beats, with the death of the
 * striker, or at once if a friend lays a hand on whoever rings, as one silences a bell.
 *
 * <p>The change of speed is a transient one: it is never saved, so nobody can be left with it.
 */
public final class Ringing {
    public static final Identifier BETWEEN_BEATS = Frostbound.id("between_beats");
    static final double HOLD = -0.85;
    private static final int LASTS = 4 * FrozenJack.BEAT;
    private static final AttributeModifier STILL = new AttributeModifier(BETWEEN_BEATS, HOLD, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final Map<LivingEntity, Struck> ALL = new HashMap<>();

    private record Struck(FrozenJack by, long until) {}

    private Ringing() {}

    static void install(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> { if (!ALL.isEmpty()) tick(); });
        bus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (event.getLevel() instanceof ServerLevel && event.getTarget() instanceof LivingEntity one && event.getEntity() != one) calm(one);
        });
    }

    static void strike(LivingEntity who, FrozenJack by) { ALL.put(who, new Struck(by, who.level().getGameTime() + LASTS)); }

    public static boolean rings(LivingEntity who) { return ALL.containsKey(who); }

    /** A hand on the bell. */
    static boolean calm(LivingEntity who) {
        if (ALL.remove(who) == null) return false;
        release(who);
        if (who.level() instanceof ServerLevel level) level.playSound(null, who.getX(), who.getY(), who.getZ(), ClockworkLife.TOCK.get(), who.getSoundSource(), 0.8F, 0.7F);
        return true;
    }

    private static void release(LivingEntity who) {
        AttributeInstance speed = who.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(BETWEEN_BEATS);
    }

    private static void tick() {
        for (Iterator<Map.Entry<LivingEntity, Struck>> it = ALL.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            LivingEntity who = entry.getKey();
            Struck struck = entry.getValue();
            if (!(who.level() instanceof ServerLevel level) || !who.isAlive() || who.isRemoved() || struck.by.isRemoved() || !struck.by.isAlive() || level != struck.by.level() || level.getGameTime() >= struck.until) {
                it.remove();
                release(who);
                continue;
            }
            AttributeInstance speed = who.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed == null) continue;
            boolean walks = FrozenJack.onTheMove(level.getGameTime());
            if (walks == speed.hasModifier(BETWEEN_BEATS)) {
                if (walks) speed.removeModifier(BETWEEN_BEATS);
                else speed.addOrUpdateTransientModifier(STILL);
            }
            if (level.getGameTime() % FrozenJack.BEAT != 0) continue;
            level.playSound(null, who.getX(), who.getY(), who.getZ(), ClockworkLife.RING.get(), who.getSoundSource(), 0.6F, 1.0F);
            level.sendParticles(ParticleTypes.NOTE, who.getX(), who.getY() + who.getBbHeight() + 0.3, who.getZ(), 0, 0.5, 0, 0, 1);
        }
    }
}

package dev.frostbound.wild;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Whoever cannot walk, or only slowly, because something holds them by the feet. Whatever it is lets go of them itself. But whoever is somewhere else at one stroke leaves it behind where nothing moves any more, and
 * not everything is told when its part of the world goes to sleep: so there is somebody here who looks after them all, and frees those whose holder is gone or stands still.
 */
public final class Rooted {
    /** For so many ticks a holder may stand still. */
    static final int PATIENCE = 3;
    private static final List<Rooted> ALL = new ArrayList<>();

    private final LivingEntity one;
    private final Identifier weight;
    private final Entity holder;
    private int seen, still;

    private Rooted(LivingEntity one, Identifier weight, Entity holder) {
        this.one = one;
        this.weight = weight;
        this.holder = holder;
        this.seen = holder.tickCount;
    }

    static void install(IEventBus gameBus) {
        gameBus.addListener((ServerTickEvent.Post event) -> ALL.removeIf(Rooted::over));
        gameBus.addListener((ServerStoppedEvent event) -> ALL.clear());
    }

    /** From now on this holder is answerable for the modifiers of that name, on walking and on jumping. */
    public static void by(LivingEntity one, Identifier weight, Entity holder) {
        ALL.removeIf(r -> r.one == one && r.weight.equals(weight));
        ALL.add(new Rooted(one, weight, holder));
    }

    private boolean over() {
        AttributeInstance speed = one.getAttribute(Attributes.MOVEMENT_SPEED), jump = one.getAttribute(Attributes.JUMP_STRENGTH);
        if ((speed == null || !speed.hasModifier(weight)) && (jump == null || !jump.hasModifier(weight))) return true;       // it has let go
        if (!holder.isRemoved()) {
            if (holder.tickCount != seen) {
                seen = holder.tickCount;
                still = 0;
                return false;
            }
            if (++still < PATIENCE) return false;
        }
        if (speed != null) speed.removeModifier(weight);
        if (jump != null) jump.removeModifier(weight);
        return true;
    }
}

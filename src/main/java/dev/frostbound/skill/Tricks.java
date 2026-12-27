package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Monsters that have something else on their mind for a moment: snow in the eyes, or something sweet. While it lasts they go for nobody. */
final class Tricks {
    /** Bosses, wardens, foremen and captains. They fall for nothing. */
    static final TagKey<EntityType<?>> TOO_GRAND = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("too_grand_for_tricks"));

    private record Trick(long until, long again, boolean gentle) {}

    private static final Map<Entity, Trick> PLAYED = new WeakHashMap<>();

    private Tricks() {}

    static void install(IEventBus bus) {
        bus.addListener((LivingChangeTargetEvent event) -> { if (event.getNewAboutToBeSetTarget() != null && busy(event.getEntity())) event.setCanceled(true); });
    }

    static boolean grand(Entity entity) { return entity.typeHolder().is(TOO_GRAND); }

    static boolean busy(Entity mob) {
        Trick trick = PLAYED.get(mob);
        return trick != null && mob.level().getGameTime() < trick.until;
    }

    /** Whether one could try it on this one now. */
    static boolean falls(Entity mob) {
        Trick trick = PLAYED.get(mob);
        return mob instanceof Enemy && mob instanceof Mob && mob.isAlive() && !grand(mob) && (trick == null || mob.level().getGameTime() >= trick.again);
    }

    /** It forgets whom it was after for so many ticks, and cannot be tricked again before the rest is over. A blow ends a gentle trick. */
    static void play(Mob mob, int ticks, int rest, boolean gentle) {
        long now = mob.level().getGameTime();
        PLAYED.put(mob, new Trick(now + ticks, now + ticks + rest, gentle));
        mob.setTarget(null);
        mob.setAggressive(false);
        mob.getNavigation().stop();
        if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    static void struck(Entity mob) {
        Trick trick = PLAYED.get(mob);
        if (trick != null && trick.gentle) PLAYED.put(mob, new Trick(0, trick.again, true));
    }
}

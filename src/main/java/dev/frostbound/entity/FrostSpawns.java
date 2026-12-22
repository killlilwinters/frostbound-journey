package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * Spawns Frostbound mobs by id, so structures, traps and events can place a garrison without depending on the entity
 * classes. The ids are listed in {@code docs/ENTITIES.md}. An id that is not registered is logged and skipped.
 */
public final class FrostSpawns {
    private FrostSpawns() {}

    public static @Nullable EntityType<?> type(String path) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Frostbound.id(path)).orElse(null);
    }

    /** Spawn one mob standing at {@code pos}, facing {@code yaw}. Garrison mobs never despawn. */
    public static @Nullable Entity garrison(ServerLevel level, String path, BlockPos pos, float yaw) {
        return spawn(level, path, pos, yaw, EntitySpawnReason.STRUCTURE, true, e -> {});
    }

    public static @Nullable Entity spawn(ServerLevel level, String path, BlockPos pos, float yaw, EntitySpawnReason reason,
                                         boolean persistent, Consumer<Entity> setup) {
        EntityType<?> type = type(path);
        if (type == null) {
            Frostbound.LOGGER.warn("No entity type frostbound:{} to spawn at {}", path, pos.toShortString());
            return null;
        }
        Entity entity = type.spawn(level, pos, reason);
        if (entity == null) return null;
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        if (persistent && entity instanceof Mob mob) mob.setPersistenceRequired();
        setup.accept(entity);
        return entity;
    }
}

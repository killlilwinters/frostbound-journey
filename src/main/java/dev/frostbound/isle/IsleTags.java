package dev.frostbound.isle;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

final class IsleTags {
    /** Whoever keeps the ward on the lamp up by being there. */
    static final TagKey<EntityType<?>> LAMP_KEEPERS = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("lamp_keepers"));

    private IsleTags() {}
}

package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    private ModTags() {}

    public static final class Blocks {
        public static final TagKey<Block> SUPPORTS_FROST_PLANTS = TagKey.create(Registries.BLOCK, Frostbound.id("supports_frost_plants"));
        public static final TagKey<Block> GIFTS = TagKey.create(Registries.BLOCK, Frostbound.id("gifts"));
        /** Blocks that feel warm to stand near (WarmthManager). */
        public static final TagKey<Block> WARMTH_SOURCES = TagKey.create(Registries.BLOCK, Frostbound.id("warmth_sources"));
        /** Weak heat (torches, lanterns, glowstone): takes the edge off, will not thaw you in a blizzard. */
        public static final TagKey<Block> MILD_WARMTH_SOURCES = TagKey.create(Registries.BLOCK, Frostbound.id("mild_warmth_sources"));
        /** Ground our landmark features may sit on or bury themselves into. */
        public static final TagKey<Block> FEATURE_GROUND = TagKey.create(Registries.BLOCK, Frostbound.id("feature_ground"));
        private Blocks() {}
    }

    public static final class Biomes {
        public static final TagKey<Biome> IS_FROSTBOUND = TagKey.create(Registries.BIOME, Frostbound.id("is_frostbound"));
        public static final TagKey<Biome> EXTREME_COLD = TagKey.create(Registries.BIOME, Frostbound.id("extreme_cold"));
        private Biomes() {}
    }
}

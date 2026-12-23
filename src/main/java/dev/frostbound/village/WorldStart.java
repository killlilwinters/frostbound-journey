package dev.frostbound.village;

import com.mojang.datafixers.util.Pair;
import dev.frostbound.Frostbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;

/** A new world begins at the edge of the nearest festive village, looking at its lights: friends who start together should not have to find it first. */
public final class WorldStart {
    private static final ResourceKey<Structure> VILLAGE = ResourceKey.create(Registries.STRUCTURE, Frostbound.id("festive_village"));
    /** In steps of the villages' own grid. */
    private static final int SEARCH = 32;
    private static final int OUTSIDE = 104, DIRECTIONS = 12;

    private WorldStart() {}

    static void install(IEventBus gameBus) {
        gameBus.addListener(WorldStart::choose);
    }

    private static void choose(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        Holder<Structure> village = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(VILLAGE).orElse(null);
        if (village == null || !level.getServer().getWorldGenSettings().options().generateStructures()) return;
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos usual = generator.getOrigin(level.getChunkSource().randomState()).getWorldPosition();
        Pair<BlockPos, Holder<Structure>> found = generator.findNearestMapStructure(level, HolderSet.direct(village), usual, SEARCH, false);
        if (found == null) return;

        BlockPos middle = found.getFirst();
        double toUsual = Math.atan2(usual.getZ() - middle.getZ(), usual.getX() - middle.getX());
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = toUsual + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 2 * Math.PI / DIRECTIONS;
            BlockPos edge = middle.offset((int) Math.round(Math.cos(angle) * OUTSIDE), 0, (int) Math.round(Math.sin(angle) * OUTSIDE));
            BlockPos stand = PlayerSpawnFinder.getSpawnPosInChunk(level, ChunkPos.containing(edge));
            if (stand == null) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(stand.getX() - middle.getX(), middle.getZ() - stand.getZ()));
            event.getSettings().setSpawn(LevelData.RespawnData.of(level.dimension(), stand, yaw, 0.0F));
            event.setCanceled(true);
            Frostbound.LOGGER.info("The world begins at {}, outside the village at {}", stand.toShortString(), middle.toShortString());
            if (level.getServer().getWorldGenSettings().options().generateBonusChest()) {
                level.registryAccess().lookupOrThrow(Registries.FEATURE).get(MiscOverworldFeatures.BONUS_CHEST)
                    .ifPresent(chest -> chest.value().place(level, generator, level.getRandom(), stand));
            }
            return;
        }
    }
}

package dev.frostbound.keeper;

import dev.frostbound.entity.MobTags;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.tale.world.Minster;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** The silence round the church. As long as the keeper holds the seal, nothing is born there but the Legion, no flock comes near, and the cold bites harder than anywhere. */
public final class Hush {
    /** What the zone takes from a player every second, on top of the cold of the land. */
    public static final float BITE = 0.24F;

    private Hush() {}

    static void init(IEventBus gameBus) {
        gameBus.addListener(Hush::onChoose);
        gameBus.addListener(Hush::onSpawn);
    }

    private static List<Weighted<SpawnerData>> legion() {
        return List.of(spawn(ModEntities.ICE_WALKER.get(), 1, 3, 70), spawn(ModEntities.ICE_ARCHER.get(), 1, 2, 25), spawn(ModEntities.FROST_WRAITH.get(), 1, 1, 30));
    }

    private static Weighted<SpawnerData> spawn(EntityType<?> type, int least, int most, int weight) {
        return new Weighted<>(new SpawnerData(type, UniformInt.of(least, most)), weight);
    }

    private static void onChoose(LevelEvent.PotentialSpawns event) {
        if (!(event.getLevel() instanceof ServerLevel level) || Minster.chill(level, event.getPos()) < 0.7) return;
        for (var old : List.copyOf(event.getSpawnerDataList())) event.removeSpawnerData(old);
        if (event.getMobCategory() == MobCategory.MONSTER) legion().forEach(event::addSpawnerData);
    }

    /** The herds that come with new land. Whoever was there on the solstice still is (tale/world/Caught); nobody has come since. */
    private static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() != EntitySpawnReason.CHUNK_GENERATION || event.getEntity().is(MobTags.FROST_LEGION) || !(event.getLevel() instanceof WorldGenLevel level)) return;
        BlockPos at = event.getEntity().blockPosition();
        if (Minster.touches(level, at.getX(), at.getZ(), 0)) event.setSpawnCancelled(true);
    }
}

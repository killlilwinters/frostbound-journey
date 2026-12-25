package dev.frostbound.survival;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.network.FrostboundNetworking;
import dev.frostbound.raid.LegionRaids;
import dev.frostbound.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The nighttime blizzard engine (spec section 7). Server-authoritative: it rolls each night at dusk, drives the
 * vanilla snow/thunder weather for the dark overcast sky, shows the "BLIZZARD IN PROGRESS" boss bar, syncs the state
 * to clients (who draw the whiteout fog, snow sheets and wind) and, while the world is cursed, sends cold mobs after
 * anyone caught outdoors, even in yards lit up to light level 11.
 */
public final class BlizzardManager {
    public static final long DUSK = 12_000L;
    public static final long DAWN = 23_500L;
    /** Entity types sent at exposed players during cursed blizzards. Datapacks may add to the tag. */
    public static final TagKey<EntityType<?>> BLIZZARD_SPAWNS = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("blizzard_spawns"));

    private static final ServerBossEvent BAR = new ServerBossEvent(
        UUID.fromString("6f0c3b8e-6a1d-4c55-9a0e-f2b1c4d8e901"),
        Component.translatable("frostbound.blizzard.bar"), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_12);

    /** A blizzard started by command keeps going (even by day) until this game time. Not saved. */
    private static long forcedUntil = -1L;

    private BlizzardManager() {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener(BlizzardManager::onServerTick);
        gameBus.addListener((ServerStoppedEvent e) -> {
            BAR.removeAllPlayers();
            forcedUntil = -1L;
        });
    }

    public static boolean isActive(MinecraftServer server) {
        return FrostboundWorldData.get(server).blizzardActive();
    }

    /** Is the blizzard a dangerous one (the world is still cursed)? */
    public static boolean isFierce(MinecraftServer server) {
        FrostboundWorldData data = FrostboundWorldData.get(server);
        return data.blizzardActive() && !data.isSantaRescued();
    }

    public static long timeOfDay(MinecraftServer server) {
        return Math.floorMod(server.overworld().getOverworldClockTime(), 24_000L);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % 20 != 0) return;

        FrostboundWorldData data = FrostboundWorldData.get(server);
        long tod = timeOfDay(server);
        long day = FrostboundServerEvents.currentDay(server);
        boolean night = tod >= DUSK && tod < DAWN;
        boolean forced = forcedUntil > server.overworld().getGameTime();

        if (night && data.blizzardRolledForDay() != day) {
            roll(server, data, day);
        } else if (!night && !forced && data.blizzardActive()) {
            stop(server, true);
        }

        updateBar(server, data, tod, forced);

        if (tick % 200 == 0 && data.blizzardActive() && !data.isSantaRescued()) {
            for (ServerPlayer player : server.overworld().players()) {
                trySpawnWave(server.overworld(), player);
            }
        }
    }

    private static void roll(MinecraftServer server, FrostboundWorldData data, long day) {
        RandomSource random = server.overworld().getRandom();
        boolean liberated = data.isSantaRescued();
        int grace = FrostboundConfig.SERVER.graceDays.get();
        double chance = liberated ? FrostboundConfig.SERVER.liberatedBlizzardNightChance.get()
            : day <= grace ? 0.0 : FrostboundConfig.SERVER.cursedBlizzardNightChance.get();

        if (random.nextDouble() < chance) {
            data.setBlizzard(true, day);
            beginWeather(server, liberated);
            announce(server, liberated ? "frostbound.blizzard.start_scenic" : "frostbound.blizzard.start");
        } else {
            data.setBlizzard(false, day);
            // Grace & wonder: some evenings bring a gentle snowfall and nothing more.
            if (!liberated && day <= grace && random.nextFloat() < 0.4F) {
                server.setWeatherParameters(0, (int) (DAWN - DUSK), true, false);
            }
        }
        FrostboundNetworking.syncWorldState(server);
    }

    /** Start a blizzard right now (operator command). It lasts at least half a day, even by daylight. */
    public static void start(MinecraftServer server) {
        FrostboundWorldData data = FrostboundWorldData.get(server);
        data.setBlizzard(true, FrostboundServerEvents.currentDay(server));
        forcedUntil = server.overworld().getGameTime() + 12_000L;
        beginWeather(server, data.isSantaRescued());
        announce(server, "frostbound.blizzard.start");
        FrostboundNetworking.syncWorldState(server);
    }

    public static void stop(MinecraftServer server, boolean announce) {
        FrostboundWorldData data = FrostboundWorldData.get(server);
        forcedUntil = -1L;
        data.setBlizzard(false, data.blizzardRolledForDay());
        server.setWeatherParameters(6_000 + server.overworld().getRandom().nextInt(6_000), 0, false, false);
        BAR.removeAllPlayers();
        if (announce) announce(server, "frostbound.blizzard.end");
        FrostboundNetworking.syncWorldState(server);
    }

    private static void beginWeather(MinecraftServer server, boolean liberated) {
        // Snowfall plus a thunderhead sky: the darkened sky is what lets the cold march into lit yards.
        server.setWeatherParameters(0, 13_000, true, !liberated);
    }

    private static void announce(MinecraftServer server, String key) {
        for (ServerPlayer player : server.overworld().players()) {
            player.sendSystemMessage(Component.translatable(key));
            player.level().playSound(null, player.blockPosition(), ModSounds.BLIZZARD_GUST.get(), SoundSource.WEATHER, 0.8F, 0.9F);
        }
    }

    private static void updateBar(MinecraftServer server, FrostboundWorldData data, long tod, boolean forced) {
        if (!data.blizzardActive() || data.isSantaRescued()) {
            if (!BAR.getPlayers().isEmpty()) BAR.removeAllPlayers();
            return;
        }
        float progress = forced && !(tod >= DUSK && tod < DAWN)
            ? Math.clamp((forcedUntil - server.overworld().getGameTime()) / 12_000F, 0F, 1F)
            : Math.clamp((DAWN - tod) / (float) (DAWN - DUSK), 0F, 1F);
        BAR.setProgress(progress);
        List<ServerPlayer> shouldSee = List.copyOf(server.overworld().players());
        for (ServerPlayer p : new ArrayList<>(BAR.getPlayers())) {
            if (!shouldSee.contains(p)) BAR.removePlayer(p);
        }
        for (ServerPlayer p : shouldSee) {
            if (!BAR.getPlayers().contains(p)) BAR.addPlayer(p);
        }
    }

    /** Send a few cold mobs at a player caught outdoors. Lit yards are no protection below the configured light level. */
    private static void trySpawnWave(ServerLevel level, ServerPlayer player) {
        if (player.isSpectator() || player.isCreative() || !Exposure.isOutdoors(level, player)) return;
        if (LegionRaids.near(level, player.blockPosition())) return;                                                   // the stage belongs to the warband
        int nearby = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(player.blockPosition()).inflate(40),
            m -> m instanceof Enemy).size();
        if (nearby >= 10) return;

        List<EntityType<?>> pool = new ArrayList<>();
        BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(BLIZZARD_SPAWNS).forEach(h -> pool.add(h.value()));
        if (pool.isEmpty()) return;

        RandomSource random = level.getRandom();
        int maxLight = FrostboundConfig.SERVER.blizzardSpawnMaxLight.get();
        int count = 1 + random.nextInt(3);
        for (int attempt = 0; attempt < 12 && count > 0; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 14 + random.nextDouble() * 12;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (Math.abs(y - player.getBlockY()) > 12 || !level.isLoaded(pos)) continue;
            BlockState below = level.getBlockState(pos.below());
            if (!below.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) || !below.getFluidState().isEmpty()) continue;
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
            if (!level.getFluidState(pos).isEmpty() || level.getBrightness(LightLayer.BLOCK, pos) > maxLight) continue;
            EntityType<?> type = LegionSpawns.pickForBlizzard(pool, random);
            if (type.spawn(level, pos, EntitySpawnReason.EVENT) != null) count--;
        }
    }
}

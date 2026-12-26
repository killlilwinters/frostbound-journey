package dev.frostbound.client;

import dev.frostbound.citadel.Whiteout;
import dev.frostbound.client.sound.WindLoopSound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.raid.RaidModule;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import dev.frostbound.survival.StormFog;
import dev.frostbound.survival.Exposure;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector4f;

/**
 * Client side of the blizzard: slanting wind-driven snow sheets and wind streaks, the whiteout fog clamped to about
 * 32 blocks, an icy fog tint, and layered wind that muffles into a dull roar indoors (spec section 7).
 * The server only says "a blizzard is on"; everything here eases in and out over a few seconds.
 */
public final class BlizzardClient {
    /** 0..1, eases toward 1 while a blizzard is on. */
    private static float intensity;
    /** 0..1, how exposed the camera player is (eased). */
    private static float exposure;
    /** While the Legion marches on a village the storm lets one see a little further. */
    private static float clearing;
    /** The Frost King's storm: the same weather, but under a roof. */
    private static boolean whiteout;
    private static WindLoopSound outdoorLoop;
    private static WindLoopSound indoorLoop;
    private static int gustCooldown = 200;
    /** 0..1, how much of the storm lies over the last drawn chunks, and so over all the land behind them. */
    private static float beyond;

    private BlizzardClient() {}

    public static float intensity() { return intensity; }
    public static float exposure() { return exposure; }
    public static float beyond() { return beyond; }
    /** How thick the Frost King's own storm is around the camera; it hides the sky even indoors. */
    public static float whiteout() { return whiteout ? intensity : 0.0F; }

    public static void install(IEventBus gameBus) {
        gameBus.addListener(BlizzardClient::onClientTick);
        gameBus.addListener(BlizzardClient::onRenderFog);
        gameBus.addListener(BlizzardClient::onFogColor);
        gameBus.addListener(BlizzardClient::onExtractSky);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            intensity = 0.0F;
            return;
        }
        if (mc.isPaused()) return;

        whiteout = Whiteout.at(player.position());
        boolean on = whiteout || ClientFrostState.blizzard() && level.dimension() == Level.OVERWORLD;
        float full = !whiteout && level.getBiome(player.blockPosition()).is(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE) ? 0.25F : 1.0F;       // it hardly reaches into a solstice glade
        intensity = approach(intensity, on ? full : 0.0F, whiteout || level.dimension() != Level.OVERWORLD ? 1.0F / 40.0F : 1.0F / 160.0F);
        clearing = approach(clearing, player.getData(RaidModule.UNDER_RAID) ? 1.0F : 0.0F, 1.0F / 200.0F);
        exposure = approach(exposure, whiteout ? 1.0F : Exposure.of(level, player), 0.06F);
        if (intensity <= 0.001F) return;

        spawnSnow(mc, level, player);
        ensureSounds(mc);
        if (--gustCooldown <= 0) {
            gustCooldown = 160 + level.getRandom().nextInt(240);
            if (exposure > 0.4F) {
                level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), ModSounds.BLIZZARD_GUST.get(), SoundSource.WEATHER,
                    0.55F * intensity * exposure, 0.85F + level.getRandom().nextFloat() * 0.3F, false);
            }
        }
    }

    /** Wind direction drifts slowly over the night; every client derives the same value from the world clock. */
    public static double windAngle(ClientLevel level) {
        long t = level.getOverworldClockTime();
        long day = Math.floorDiv(t, 24_000L);
        double base = (day * 2654435761L % 6283L) / 1000.0;
        return base + Math.sin(t / 1800.0) * 0.6;
    }

    private static void spawnSnow(Minecraft mc, ClientLevel level, LocalPlayer player) {
        RandomSource random = level.getRandom();
        ParticleStatus setting = mc.options.particles().get();
        int density = setting == ParticleStatus.ALL ? 36 : setting == ParticleStatus.DECREASED ? 16 : 5;
        double angle = windAngle(level);
        double gust = 0.75 + 0.35 * Math.sin(level.getGameTime() / 23.0) * Math.sin(level.getGameTime() / 61.0);
        double wx = Math.cos(angle) * gust;
        double wz = Math.sin(angle) * gust;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        int flakes = Math.round(density * intensity);
        for (int i = 0; i < flakes; i++) {
            // spawn upwind so the snow sweeps past the camera
            double x = player.getX() + (random.nextDouble() - 0.5) * 26 - wx * 10;
            double y = player.getEyeY() + (random.nextDouble() - 0.35) * 14;
            double z = player.getZ() + (random.nextDouble() - 0.5) * 26 - wz * 10;
            cursor.set(x, y, z);
            if (!open(level, cursor)) continue;
            double speed = 0.8 + random.nextDouble() * 0.45;
            level.addParticle(ModParticles.BLIZZARD_FLAKE.get(), x, y, z, wx * speed, -0.12 - random.nextDouble() * 0.12, wz * speed);
        }
        int streaks = Math.round(density / 6.0F * intensity);
        for (int i = 0; i < streaks; i++) {
            double x = player.getX() + (random.nextDouble() - 0.5) * 20 - wx * 8;
            double y = player.getY() + random.nextDouble() * 4.0 - 0.5;
            double z = player.getZ() + (random.nextDouble() - 0.5) * 20 - wz * 8;
            cursor.set(x, y, z);
            if (!open(level, cursor)) continue;
            level.addParticle(ModParticles.WIND_STREAK.get(), x, y, z, wx * 1.7, 0.0, wz * 1.7);
        }
    }

    private static boolean open(ClientLevel level, BlockPos pos) {
        return whiteout ? level.getBlockState(pos).isAir() : level.canSeeSky(pos);
    }

    private static void ensureSounds(Minecraft mc) {
        var sounds = mc.getSoundManager();
        if (outdoorLoop == null || !sounds.isActive(outdoorLoop)) {
            outdoorLoop = new WindLoopSound(ModSounds.BLIZZARD_WIND.get(), () -> intensity * exposure * 0.85, () -> intensity);
            sounds.play(outdoorLoop);
        }
        if (indoorLoop == null || !sounds.isActive(indoorLoop)) {
            indoorLoop = new WindLoopSound(ModSounds.BLIZZARD_WIND_MUFFLED.get(), () -> intensity * (1.0 - exposure) * 0.55, () -> intensity);
            sounds.play(indoorLoop);
        }
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        beyond = 0.0F;
        if (intensity <= 0.001F) return;
        if (event.getType() != FogType.ATMOSPHERIC && event.getType() != FogType.NONE) return;
        float scale = FrostboundConfig.CLIENT.blizzardFogIntensity.get().floatValue();
        // Indoors you still see the whiteout through the windows, just less of it.
        float strength = intensity * (0.55F + 0.45F * exposure) * Math.min(1.0F, scale);
        float targetFar = Mth.lerp(clearing, 32.0F, 96.0F) / Math.max(0.1F, scale);
        if (Minecraft.getInstance().player != null && Skills.has(Minecraft.getInstance().player, WinterSkill.STORM_EYES)) targetFar *= 2.0F;
        var fog = event.getFogData();
        float edge = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F;
        // Vanilla's rain fog starts 160 blocks behind the camera, which would gray out even the walker in your face.
        StormFog storm = StormFog.of(strength, fog.environmentalStart, fog.environmentalEnd, targetFar, edge);
        float far = storm.end();
        fog.environmentalStart = storm.start();
        fog.environmentalEnd = far;
        beyond = storm.over(edge);
        fog.skyEnd = Math.min(fog.skyEnd, Mth.lerp(strength, fog.skyEnd, far));
        fog.cloudEnd = Math.min(fog.cloudEnd, Mth.lerp(strength, fog.cloudEnd, far));
    }

    private static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (intensity <= 0.001F) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        long tod = Math.floorMod(level.getOverworldClockTime(), 24_000L);
        // 1 at noon, 0 at midnight, smooth through dusk and dawn
        float day = (float) (0.5 + 0.5 * Math.cos((tod - 6000) / 24000.0 * Math.PI * 2));
        float r = Mth.lerp(day, 0.145F, 0.80F);
        float g = Mth.lerp(day, 0.195F, 0.85F);
        float b = Mth.lerp(day, 0.225F, 0.92F);
        // Nearly opaque: the sunset would otherwise tint the whole storm purple.
        float t = Math.min(1.0F, intensity * 1.6F) * 0.97F;
        event.setRed(Mth.lerp(t, event.getRed(), r));
        event.setGreen(Mth.lerp(t, event.getGreen(), g));
        event.setBlue(Mth.lerp(t, event.getBlue(), b));
    }

    /** No sunset band and no stars behind a whiteout. */
    private static void onExtractSky(ExtractLevelRenderStateEvent event) {
        var sky = event.getRenderState().skyRenderState;
        if (intensity <= 0.001F || sky.sunriseAndSunsetColor == null) return;
        Vector4f glow = new Vector4f(sky.sunriseAndSunsetColor);
        glow.w *= 1.0F - intensity;
        sky.sunriseAndSunsetColor = glow;
        sky.starBrightness *= 1.0F - intensity;
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
    }
}

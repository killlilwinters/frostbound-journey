package dev.frostbound.client.sound;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.FrostKing;
import dev.frostbound.client.BlizzardClient;
import dev.frostbound.network.MusicCue;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.registry.ModSounds;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jspecify.annotations.Nullable;

/**
 * Every land has its own piece, and what happens there may take over: a boss, then a raid or the labyrinth, then a village; a blizzard lies over whatever
 * the land plays. Vanilla's music is silent in the Overworld and in Santa's realm and untouched everywhere else.
 */
public final class BiomeMusicController {
    /** Four seconds from one land to the next. */
    private static final int CROSSFADE = 80;
    /** Ten seconds on the other side of a border before the music believes it. */
    private static final int PATIENCE = 200;
    private static final int BOSS_FADE = 24, LONG_FADE = 160;
    private static final double TELEPORT = 64.0, EARSHOT = 48.0, DEEP = 45.0;
    private static final int SEA = 60;
    /** How long a land plays before it lets the wind have a turn, in seconds. */
    private static final int SITTING = 230;
    private static final double UNDER_WATER = 850.0, UNDER_GROUND = 550.0, FAR_ABOVE = 260.0;
    private static final Set<String> SANCTUARIES = Set.of("candlelit_waxwood", "stained_glass_cathedral_glade");
    private static final Set<String> CAVES = Set.of("solstice_crystal_caverns", "frost_coral_caverns");
    private static final String FIRST = "frosted_pine_valley", STORM = "whiteout", SILENCE = "";
    /** Seconds until each piece comes round again. */
    private static final Map<String, Integer> LENGTHS = lengths();

    private static final List<MusicVoice> LEAVING = new ArrayList<>();
    private static final List<SoundInstance> RECORDS = new ArrayList<>();
    private static MusicCue cue = MusicCue.NONE;
    private static @Nullable MusicVoice voice, storm;
    private static @Nullable String land;
    private static @Nullable String nextLand;
    private static @Nullable ClientLevel where;
    private static Vec3 stood = Vec3.ZERO;
    private static int time, waited, restUntil, retryAt;
    /** The player did not walk here and the land has not been looked at yet. */
    private static boolean arrived;
    private static boolean kingNear;

    private BiomeMusicController() {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
        gameBus.addListener(EventPriority.HIGH, BiomeMusicController::onSelectMusic);
        gameBus.addListener(BiomeMusicController::onPlaySound);
        gameBus.addListener(BiomeMusicController::onPauseScreen);
    }

    public static void accept(MusicCue now) { cue = now; }

    /** For the screenshot tool and the debug command: what is playing, what is on its way out, and where the music thinks it is. */
    public static String report() {
        return "music: " + (voice == null ? "rest" : voice.track + " " + voice.age() / 20 + "s vol " + Math.round(voice.getVolume() * 100))
            + LEAVING.stream().map(v -> ", leaving " + v.track + " vol " + Math.round(v.getVolume() * 100)).reduce("", String::concat)
            + (storm == null ? "" : ", storm " + Math.round(storm.getVolume() * 100)) + ", land " + land
            + (nextLand == null ? "" : ", next " + nextLand + " " + waited + "/" + PATIENCE) + ", cue " + cue;
    }

    /** The translation key of the piece now playing. */
    static @Nullable String title() {
        return voice == null ? null : "music.frostbound." + voice.track;
    }

    private static boolean ours(Level level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == RealmModule.REALM;
    }

    private static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {          // the engine has already stopped everything
            forget();
            return;
        }
        if (mc.isPaused() || mc.gui.screen() instanceof LevelLoadingScreen) return;
        time++;
        LEAVING.removeIf(MusicVoice::isStopped);
        RECORDS.removeIf(record -> !mc.getSoundManager().isActive(record));
        if (!ours(level) || mc.options.getFinalSoundSourceVolume(SoundSource.MUSIC) <= 0.0F) {
            play(mc, null, CROSSFADE / 2);
            blow(mc, 0.0F);
            land = nextLand = null;
            return;
        }
        String here = follow(level, player);
        boolean boss = mc.gui.hud.getBossOverlay().shouldPlayMusic();
        String event = event(level, player, boss);
        if (event != null) restUntil = 0;
        String wanted = event != null ? event : SILENCE.equals(land) || time < restUntil ? null : land;
        if (event == null && voice != null && voice.track.equals(land) && tired(mc, voice)) {
            restUntil = time + rest(mc, level);
            wanted = null;
        }
        play(mc, wanted, boss ? BOSS_FADE : wanted == null ? LONG_FADE : CROSSFADE);
        float gale = event == null || cue == MusicCue.BAZAAR && !boss ? BlizzardClient.intensity() * (0.3F + 0.7F * BlizzardClient.exposure()) : 0.0F;
        blow(mc, SANCTUARIES.contains(here) ? 0.0F : gale);
        boolean record = !boss && RECORDS.stream().anyMatch(r -> player.getEyePosition().closerThan(new Vec3(r.getX(), r.getY(), r.getZ()), EARSHOT));
        if (voice != null) {
            voice.duck(record ? 0.0F : storm == null ? 1.0F : 1.0F - 0.8F * gale);
            voice.muffle(edge(level, player, event != null || CAVES.contains(voice.track)));
        }
        if (storm != null) storm.duck(record ? 0.0F : gale);
        boolean below = voice != null && CAVES.contains(voice.track);
        for (MusicVoice old : LEAVING) if (below) old.muffle(FAR_ABOVE);
    }

    /** Which land the player is in. The music follows it once they have stayed for a while, or at once when they did not walk there. */
    private static String follow(ClientLevel level, LocalPlayer player) {
        if (where != level || !player.position().closerThan(stood, TELEPORT)) arrived = true;
        where = level;
        stood = player.position();
        if (!level.hasChunk(player.chunkPosition().x(), player.chunkPosition().z())) return land == null ? SILENCE : land;     // nothing to see yet
        String here = landAt(level, player.blockPosition());
        if (land == null || arrived) {
            settle(here);
            arrived = false;
        } else if (here.equals(land)) {
            nextLand = null;
            waited = 0;
        } else if (!here.equals(nextLand)) {
            nextLand = here;
            waited = 1;
        } else if (++waited >= PATIENCE) {
            settle(here);
        }
        return here;
    }

    private static void settle(String here) {
        if (!here.equals(land)) restUntil = 0;
        land = here;
        nextLand = null;
        waited = 0;
    }

    /** Rivers and beaches belong to the land they run through; the sea has a piece of its own. */
    private static String landAt(ClientLevel level, BlockPos pos) {
        var key = level.getBiome(pos).unwrapKey();
        String path = key.isEmpty() ? "" : key.get().identifier().getPath();
        if (LENGTHS.containsKey(path)) return path;
        if (path.contains("ocean")) return "frozen_sea";
        if (path.equals("deep_dark")) return SILENCE;
        return land == null || land.equals(SILENCE) ? FIRST : land;
    }

    private static @Nullable String event(ClientLevel level, LocalPlayer player, boolean boss) {
        if (boss) {
            if (time % 10 == 0 || voice == null || !voice.track.startsWith("boss"))
                kingNear = !level.getEntitiesOfClass(FrostKing.class, player.getBoundingBox().inflate(96.0)).isEmpty();
            return kingNear ? "boss_frost_king" : "boss_beast";
        }
        return switch (cue) {
            case RAID -> "raid";
            case LABYRINTH -> "labyrinth";
            case BAZAAR -> "bazaar";
            case NONE -> null;
        };
    }

    /** Under water everything is dull. Below ground the music of the land above sinks away with every step; a cave with a piece of its own is clear. */
    private static double edge(ClientLevel level, LocalPlayer player, boolean clear) {
        if (player.isUnderWater()) return UNDER_WATER;
        double depth = SEA - player.getEyeY();
        if (clear || depth <= 0.0 || level.getBrightness(LightLayer.SKY, BlockPos.containing(player.getEyePosition())) > 0) return MuffledStream.OPEN;
        return MuffledStream.OPEN * Math.pow(UNDER_GROUND / MuffledStream.OPEN, Math.min(1.0, depth / DEEP));
    }

    // -------------------------------------------------------------------------------------------- voices

    private static void play(Minecraft mc, @Nullable String wanted, int fade) {
        var sounds = mc.getSoundManager();
        if (voice != null && voice.age() > 40 && !sounds.isActive(voice)) voice = null;     // a reload or a stall has cut it off
        if (voice != null) {
            if (voice.track.equals(wanted)) return;
            voice.leave(fade);
            LEAVING.add(voice);
            voice = null;
        }
        if (wanted == null || time < retryAt) return;
        for (MusicVoice old : LEAVING) if (old.track.equals(wanted)) {                      // they have turned round: so does the music
            old.comeBack(fade);
            LEAVING.remove(old);
            voice = old;
            return;
        }
        MusicVoice next = new MusicVoice(wanted, ModSounds.MUSIC.get(wanted).get(), fade, CAVES.contains(wanted) ? FAR_ABOVE : MuffledStream.OPEN);
        if (sounds.play(next) == SoundEngine.PlayResult.NOT_STARTED) {
            retryAt = time + 100;
            return;
        }
        voice = next;
        if (mc.options.musicToast().get().renderToast()) mc.gui.toastManager().addToast(new MusicToast(title()));
    }

    private static void blow(Minecraft mc, float gale) {
        var sounds = mc.getSoundManager();
        if (storm != null && (storm.isStopped() || storm.age() > 40 && !sounds.isActive(storm))) storm = null;
        if (storm == null && gale > 0.05F && time >= retryAt) {
            storm = new MusicVoice(STORM, ModSounds.MUSIC.get(STORM).get(), CROSSFADE, MuffledStream.OPEN);
            if (sounds.play(storm) == SoundEngine.PlayResult.NOT_STARTED) {
                storm = null;
                retryAt = time + 100;
            }
        } else if (storm != null) {
            if (gale > 0.02F) storm.comeBack(CROSSFADE);
            else storm.leave(CROSSFADE);
        }
    }

    private static boolean tired(Minecraft mc, MusicVoice playing) {
        if (mc.options.musicFrequency().get() == MusicManager.MusicFrequency.CONSTANT) return false;
        int length = LENGTHS.get(playing.track);
        return playing.age() >= Math.max(1, Math.round((float) SITTING / length)) * length * 20 - LONG_FADE;
    }

    private static int rest(Minecraft mc, ClientLevel level) {
        int longest = mc.options.musicFrequency().get() == MusicManager.MusicFrequency.FREQUENT ? 1200 : 3600;
        return longest / 2 + level.getRandom().nextInt(longest / 2);
    }

    private static void forget() {
        LEAVING.clear();
        RECORDS.clear();
        voice = storm = null;
        land = nextLand = null;
        where = null;
        cue = MusicCue.NONE;
        restUntil = 0;
        retryAt = 0;
        time = 0;
    }

    // -------------------------------------------------------------------------------------------- vanilla

    private static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ours(mc.level)) return;
        if (mc.gui.screen() != null && mc.gui.screen().getBackgroundMusic() != null) return;
        event.overrideMusic(null);
    }

    private static void onPlaySound(PlaySoundEvent event) {
        if (event.getSound() != null && event.getSound().getSource() == SoundSource.RECORDS) RECORDS.add(event.getSound());
    }

    private static void onPauseScreen(ScreenEvent.Render.Post event) {
        if (title() != null && event.getScreen() instanceof PauseScreen pause && pause.rendersNowPlayingToast())
            MusicToast.draw(event.getGuiGraphics(), pause.getFont(), title());
    }

    private static Map<String, Integer> lengths() {
        Map<String, Integer> out = new HashMap<>();
        try (var in = BiomeMusicController.class.getResourceAsStream("/assets/frostbound/music_lengths.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            json.entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsInt()));
        } catch (Exception e) {
            Frostbound.LOGGER.error("No list of music", e);
        }
        return Map.copyOf(out);
    }
}

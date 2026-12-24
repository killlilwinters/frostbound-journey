package dev.frostbound.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import dev.frostbound.core.MusicTimetable.Hour;
import dev.frostbound.core.MusicTimetable.Occasion;
import dev.frostbound.core.MusicTimetable.Pace;
import dev.frostbound.core.MusicTimetable.Performance;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Days of music without a sound: whole days of the timetable, and the list of pieces against the files that are really there. */
public final class MusicTests {
    private static final int DAY = 24_000;
    /** Two minutes for the long hours and one for the short ones; the cave has one piece for all of them. */
    private static final MusicTimetable.Book BOOK = new MusicTimetable.Book() {
        @Override
        public String piece(String land, Hour hour) { return land.equals("cave") ? land : land + "_" + hour.key(); }

        @Override
        public int length(String piece) { return piece.endsWith("morning") || piece.endsWith("evening") ? 1_200 : 2_400; }
    };

    private record Heard(int time, Performance what) {}

    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("music_timetable", () -> t -> {
            patience(t);
            days(t);
            journey(t);
            doorstep(t);
            event(t);
            relief(t);
            repertoire(t);
            t.succeed();
        });
        tests.register(bus);
    }

    private static MusicTimetable timetable(long seed) {
        RandomSource random = RandomSource.create(seed);
        return new MusicTimetable(BOOK, (from, to) -> from + random.nextInt(to - from));
    }

    /** Nobody is met with music. Those who stay for some minutes hear the piece, never at more than half its strength. */
    private static void patience(GameTestHelper t) {
        for (int seed = 0; seed < 20; seed++) {
            List<Heard> heard = listen(timetable(seed), 0, 7_000, "wood", 2_000, true, Pace.DEFAULT);
            Heard first = heard.getFirst();
            t.assertTrue(first.time >= 3_600 && first.time <= 6_000 && first.what.occasion() == Occasion.STAY, "the land plays after " + first.time);
            t.assertTrue(first.what.piece().equals("wood_day") && first.what.until() - first.time == 2_400 - MusicTimetable.FALL, "the piece is not whole");
        }
        for (Occasion o : Occasion.values()) t.assertTrue(o.loudness <= 0.5F, o + " is too loud");
    }

    /** Five days in one place: always the right hour, more music than vanilla has, and much more wind than music. */
    private static void days(GameTestHelper t) {
        for (Pace pace : new Pace[] {Pace.DEFAULT, Pace.FREQUENT}) for (int seed = 0; seed < 12; seed++) {
            List<Heard> heard = listen(timetable(seed), 0, 5 * DAY, "wood", seed * 2_000L, true, pace);
            int playing = 0, turns = 0;
            for (Heard h : heard) {
                Hour hour = Hour.at(h.time + seed * 2_000L);
                t.assertTrue(h.what.piece().equals("wood_" + hour.key()), h.what.piece() + " at " + hour);
                if (h.what.occasion() == Occasion.TURN) turns++;
                playing += h.what.until() - h.time;
            }
            double share = playing / (5.0 * DAY);
            t.assertTrue(pace == Pace.DEFAULT ? share > 0.10 && share < 0.28 : share > 0.18 && share < 0.45, pace + ": there is music " + Math.round(share * 100) + "% of the time");
            t.assertTrue(turns >= 2, "the sun rises and sets unheard, " + turns);
            for (int i = 1; i < heard.size(); i++)
                t.assertTrue(heard.get(i).time - heard.get(i - 1).what.until() >= (heard.get(i).what.occasion() == Occasion.TURN || pace != Pace.DEFAULT ? 3_000 : 6_000), "no peace between two pieces");
        }
        List<Heard> cave = listen(timetable(3), 0, 2 * DAY, "cave", 0, false, Pace.DEFAULT);
        t.assertTrue(cave.size() >= 3 && cave.stream().noneMatch(h -> h.what.occasion() == Occasion.TURN), "the sun rises in a cave");
    }

    /** A long walk through one land after another is a quiet walk, and even slow travellers never get two pieces in a row. */
    private static void journey(GameTestHelper t) {
        for (int seed = 0; seed < 10; seed++) {
            t.assertTrue(walk(seed, 3_000, 5 * DAY).isEmpty(), "music for somebody who only passes through");
            List<Heard> slow = walk(seed, 6_600, 5 * DAY);
            t.assertTrue(!slow.isEmpty(), "no music on a slow journey");
            for (int i = 1; i < slow.size(); i++) t.assertTrue(slow.get(i).time - slow.get(i - 1).time >= 6_000, "two pieces back to back on the way");
        }
    }

    private static List<Heard> walk(long seed, int each, int whole) {
        MusicTimetable table = timetable(seed);
        List<Heard> heard = new ArrayList<>();
        Performance last = null;
        for (int time = 0; time < whole; time++) {
            Performance now = table.tick(time, "land" + time / each, 2_000 + time, false, false, Pace.DEFAULT);
            if (now != null && now != last) heard.add(new Heard(time, now));
            last = now;
        }
        return heard;
    }

    /** Whoever lives at a border and steps over it now and then still lives there. */
    private static void doorstep(GameTestHelper t) {
        MusicTimetable table = timetable(5);
        int first = -1;
        for (int time = 0; time < 12_000 && first < 0; time++) if (table.tick(time, time % 2_000 < 1_500 ? "wood" : "hill", 2_000, true, false, Pace.DEFAULT) != null) first = time;
        t.assertTrue(first > 3_600 && first < 9_000, "music on the doorstep after " + first);
    }

    /** After a fight the land does not go straight on as if nothing had been. */
    private static void event(GameTestHelper t) {
        MusicTimetable table = timetable(8);
        listen(table, 0, 6_100, "wood", 2_000, true, Pace.DEFAULT);
        t.assertTrue(table.now() != null, "nothing to interrupt");
        for (int time = 6_100; time < 9_000; time++) table.interrupt(time);
        t.assertTrue(table.now() == null, "the land plays through the fight");
        List<Heard> after = listen(table, 9_000, 14_000, "wood", 2_000, true, Pace.DEFAULT);
        t.assertTrue(!after.isEmpty() && after.getFirst().time >= 11_300, "the land has no patience");
    }

    /** Out of the frozen wing: the Works begin again at once, but not every time somebody goes through that door. */
    private static void relief(GameTestHelper t) {
        MusicTimetable table = timetable(4);
        for (int time = 0; time < 300; time++) {
            table.interrupt(time);
            t.assertTrue(table.now() == null, "the Works play in the frozen wing");
        }
        table.relieve(300);
        List<Heard> warm = listen(table, 300, 600, "cave", 2_000, false, Pace.DEFAULT);
        t.assertTrue(warm.size() == 1 && warm.getFirst().time <= 360, "no relief");
        for (int time = 600; time < 700; time++) table.interrupt(time);
        table.relieve(700);
        t.assertTrue(listen(table, 700, 2_900, "cave", 2_000, false, Pace.DEFAULT).isEmpty(), "music at every turn of the door");
    }

    /** Everything on the list is there to be played, every land has something to play, and a land that knows one hour knows all four. */
    private static void repertoire(GameTestHelper t) {
        JsonObject list = json("/assets/frostbound/music.json"), sounds = json("/assets/frostbound/sounds.json"), words = json("/assets/frostbound/lang/en_us.json");
        JsonObject lengths = list.getAsJsonObject("lengths"), hours = list.getAsJsonObject("hours");
        t.assertTrue(lengths.size() > 90 && hours.size() >= 23, "only " + lengths.size() + " pieces for " + hours.size() + " lands");
        for (String piece : lengths.keySet()) {
            t.assertTrue(MusicTests.class.getResource("/assets/frostbound/sounds/music/" + piece + ".ogg") != null, piece + " has no file");
            t.assertTrue(sounds.has("music." + piece) && words.has("music.frostbound." + piece), piece + " has no sound event or no name");
        }
        t.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).keySet().stream().filter(id -> id.getNamespace().equals(Frostbound.MODID)).map(id -> id.getPath())
            .filter(land -> !land.equals("hushed_parish")).forEach(land -> t.assertTrue(lengths.has(land), "no music in " + land));
        for (String piece : List.of("confectionery_works", "confectionery_works_frozen")) t.assertTrue(lengths.has(piece), "no " + piece);
        hours.entrySet().forEach(land -> {
            JsonObject by = land.getValue().getAsJsonObject();
            t.assertTrue(by.size() == 3 && lengths.has(land.getKey()), land.getKey() + " does not know every hour");
            by.entrySet().forEach(h -> t.assertTrue(lengths.has(h.getValue().getAsString()), h + " is not on the list"));
        });
    }

    private static JsonObject json(String path) {
        try (var in = MusicTests.class.getResourceAsStream(path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    private static List<Heard> listen(MusicTimetable table, int from, int to, String land, long clock, boolean sky, Pace pace) {
        List<Heard> heard = new ArrayList<>();
        Performance last = null;
        for (int time = from; time < to; time++) {
            Performance now = table.tick(time, land, clock + time, sky, false, pace);
            if (now != null && now != last) heard.add(new Heard(time, now));
            last = now;
        }
        return heard;
    }

    private MusicTests() {}
}

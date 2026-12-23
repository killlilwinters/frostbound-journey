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
            greeting(t);
            days(t);
            border(t);
            event(t);
            repertoire(t);
            t.succeed();
        });
        tests.register(bus);
    }

    private static MusicTimetable timetable(long seed) {
        RandomSource random = RandomSource.create(seed);
        return new MusicTimetable(BOOK, (from, to) -> from + random.nextInt(to - from));
    }

    /** A land greets quietly, settles, and plays the whole piece to those who have stayed. */
    private static void greeting(GameTestHelper t) {
        for (int seed = 0; seed < 20; seed++) {
            MusicTimetable table = timetable(seed);
            List<Heard> heard = listen(table, 0, 9_000, "wood", 2_000, true, Pace.DEFAULT);
            t.assertTrue(heard.get(0).time < 40 && heard.get(0).what.occasion() == Occasion.ARRIVAL && heard.get(0).what.piece().equals("wood_day"), "nobody is greeted");
            t.assertTrue(heard.get(0).what.until() - heard.get(0).time <= MusicTimetable.GREETING, "the greeting goes on for too long");
            Heard stay = heard.get(1);
            t.assertTrue(stay.what.occasion() == Occasion.STAY && stay.time >= 3_000 && stay.time <= 4_300, "the whole piece comes at " + stay.time);
            t.assertTrue(stay.what.until() - stay.time == 2_400 - MusicTimetable.FALL, "the whole piece is not whole");
        }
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
            t.assertTrue(pace == Pace.DEFAULT ? share > 0.12 && share < 0.33 : share > 0.2 && share < 0.5, pace + ": there is music " + Math.round(share * 100) + "% of the time");
            t.assertTrue(turns >= 3, "the sun rises and sets unheard, " + turns);
            for (int i = 1; i < heard.size(); i++)
                t.assertTrue(heard.get(i).time - heard.get(i - 1).what.until() >= (heard.get(i).what.occasion() == Occasion.TURN ? 2_400 : 1_800), "no peace between two pieces");
        }
        List<Heard> cave = listen(timetable(3), 0, DAY, "cave", 0, false, Pace.DEFAULT);
        t.assertTrue(cave.size() >= 3 && cave.stream().noneMatch(h -> h.what.occasion() == Occasion.TURN), "the sun rises in a cave");
    }

    /** Somebody who walks to and fro over a border is greeted once on each side. */
    private static void border(GameTestHelper t) {
        MusicTimetable table = timetable(5);
        int greetings = 0;
        Performance last = null;
        for (int time = 0; time < 9_000; time++) {
            Performance now = table.tick(time, time / 700 % 2 == 0 ? "wood" : "hill", 2_000, true, false, Pace.DEFAULT);
            if (now != null && now != last && now.occasion() == Occasion.ARRIVAL) greetings++;
            last = now;
        }
        t.assertTrue(greetings == 2, greetings + " greetings at one border");
    }

    /** After a fight the land does not go straight on as if nothing had been. */
    private static void event(GameTestHelper t) {
        MusicTimetable table = timetable(8);
        listen(table, 0, 500, "wood", 2_000, true, Pace.DEFAULT);
        for (int time = 500; time < 6_000; time++) table.interrupt(time);
        t.assertTrue(table.now() == null, "the land plays through the fight");
        List<Heard> after = listen(table, 6_000, 9_000, "wood", 2_000, true, Pace.DEFAULT);
        t.assertTrue(!after.isEmpty() && after.get(0).time >= 7_100 && after.get(0).what.occasion() == Occasion.STAY, "the land has no patience");
    }

    /** Everything on the list is there to be played, and a land that knows one hour knows all four. */
    private static void repertoire(GameTestHelper t) {
        JsonObject list = json("/assets/frostbound/music.json"), sounds = json("/assets/frostbound/sounds.json"), words = json("/assets/frostbound/lang/en_us.json");
        JsonObject lengths = list.getAsJsonObject("lengths"), hours = list.getAsJsonObject("hours");
        t.assertTrue(lengths.size() > 90 && hours.size() >= 23, "only " + lengths.size() + " pieces for " + hours.size() + " lands");
        for (String piece : lengths.keySet()) {
            t.assertTrue(MusicTests.class.getResource("/assets/frostbound/sounds/music/" + piece + ".ogg") != null, piece + " has no file");
            t.assertTrue(sounds.has("music." + piece) && words.has("music.frostbound." + piece), piece + " has no sound event or no name");
        }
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

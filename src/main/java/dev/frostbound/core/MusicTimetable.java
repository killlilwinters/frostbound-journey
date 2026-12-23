package dev.frostbound.core;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import org.jspecify.annotations.Nullable;

/**
 * When a land may play and how loud. A land greets whoever comes in: its piece rises quietly, goes on for a little while and settles. To those who stay it plays the
 * whole of it, later, once they have got a feel for the place, and then again after a good long rest. The turning of the day has a short piece of its own. In between
 * there is the wind. Every hour has its own arrangement, and nothing is begun that the sun would cut short.
 * <p>Knows nothing of sounds or of the client: it is told where the player is and what the clock says, and answers with what should be heard. Times are in ticks.
 */
public final class MusicTimetable {
    /** As the light changes, not as the clock is divided. */
    public enum Hour {
        MORNING(22_800), DAY(1_600), EVENING(11_300), NIGHT(13_500);

        private static final int LONG = 24_000;
        private final int from;

        Hour(int from) { this.from = from; }

        public static Hour at(long clock) {
            int t = (int) Math.floorMod(clock, (long) LONG);
            return t >= MORNING.from || t < DAY.from ? MORNING : t < EVENING.from ? DAY : t < NIGHT.from ? EVENING : NIGHT;
        }

        /** Ticks until the next one begins. */
        public static int left(long clock) {
            Hour next = values()[(at(clock).ordinal() + 1) % 4];
            return (int) Math.floorMod(next.from - clock, (long) LONG);
        }

        public String key() { return name().toLowerCase(java.util.Locale.ROOT); }

        /** Short pieces, for the short hours. */
        boolean brief() { return this == MORNING || this == EVENING; }
    }

    public enum Occasion {
        /** Somebody has come into the land. */
        ARRIVAL(0.5F, 160),
        /** The sun has just come up, or is about to go down. */
        TURN(0.8F, 160),
        /** They have been here for a while. */
        STAY(1.0F, 100);

        public final float loudness;
        /** Ticks in which it rises. */
        public final int rise;

        Occasion(float loudness, int rise) {
            this.loudness = loudness;
            this.rise = rise;
        }
    }

    /** How often, after vanilla's own option: `rest` lies between the two. */
    public enum Pace {
        DEFAULT(6_000, 9_600), FREQUENT(3_000, 4_800), CONSTANT(100, 101);

        final int least, most;

        Pace(int least, int most) {
            this.least = least;
            this.most = most;
        }
    }

    public record Performance(String piece, Occasion occasion, int until) {}

    /** What there is to play. */
    public interface Book {
        String piece(String land, Hour hour);

        int length(String piece);
    }

    /** Ticks in which a piece goes away, at its end or anywhere else. */
    public static final int FALL = 160;
    static final int GREETING = 1_100;
    private static final int GREET_AGAIN = 9_600, BETWEEN_GREETINGS = 1_500, QUIET_BEFORE_TURN = 2_400, TURN_LASTS = 500;
    private static final int[] FEEL = {3_000, 4_200}, AFTER_EVENT = {1_200, 2_400};

    private final Book book;
    private final IntBinaryOperator dice;
    private final Map<String, Integer> greeted = new HashMap<>();
    private @Nullable String land;
    private @Nullable Hour hour;
    private @Nullable Performance now;
    private int greetAt = -1, stayAt, turned = -1, quietSince = -QUIET_BEFORE_TURN, lastGreeting = -BETWEEN_GREETINGS;

    /** @param dice a number from the first (included) to the second (excluded) */
    public MusicTimetable(Book book, IntBinaryOperator dice) {
        this.book = book;
        this.dice = dice;
    }

    /**
     * Once a tick.
     * @param where  the land, or null where there is no music
     * @param sky    whether the player can see what the sun is doing
     * @param grand  a place that does not begin quietly
     */
    public @Nullable Performance tick(int time, @Nullable String where, long clock, boolean sky, boolean grand, Pace pace) {
        if (where == null) {
            stop(time);
            land = null;
            return null;
        }
        Hour before = hour;
        hour = Hour.at(clock);
        if (before != null && before != hour && hour.brief() && sky) turned = time;
        if (!where.equals(land)) enter(where, time, grand, pace);
        if (now != null) {
            if (time < now.until) return now;
            Occasion was = now.occasion;
            stop(time);
            if (was != Occasion.ARRIVAL) stayAt = time + FALL + dice.applyAsInt(pace.least, pace.most);
        }
        if (greetAt >= 0 && time >= greetAt) {
            greetAt = -1;
            greeted.put(where, time);
            lastGreeting = time;
            return begin(Occasion.ARRIVAL, where, time);
        }
        if (greetAt >= 0) return null;
        if (turned >= 0 && time - turned > TURN_LASTS) turned = -1;
        if (turned >= 0 && sky && time - quietSince >= QUIET_BEFORE_TURN) {
            turned = -1;
            return begin(Occasion.TURN, where, time);
        }
        String piece = book.piece(where, hour);
        boolean hourless = piece.equals(book.piece(where, Hour.values()[(hour.ordinal() + 2) % 4]));
        if (time >= stayAt && (hourless || Hour.left(clock) >= book.length(piece) / 2)) return begin(Occasion.STAY, where, time);
        return null;
    }

    /** Something louder than a land has happened: whatever was playing is over, and the land takes its time to come back. */
    public void interrupt(int time) {
        stop(time);
        greetAt = -1;
        stayAt = Math.max(stayAt, time + dice.applyAsInt(AFTER_EVENT[0], AFTER_EVENT[1]));
    }

    public @Nullable Performance now() { return now; }

    /** For the debug line: ticks until the land plays the whole piece, if nothing comes between. */
    public int untilStay(int time) { return Math.max(0, stayAt - time); }

    private void enter(String where, int time, boolean grand, Pace pace) {
        stop(time);
        land = where;
        if (grand || pace == Pace.CONSTANT) {
            greetAt = -1;
            stayAt = time;
            return;
        }
        boolean known = greeted.containsKey(where) && time - greeted.get(where) < GREET_AGAIN;
        greetAt = known ? -1 : Math.max(time, lastGreeting + BETWEEN_GREETINGS);
        int feel = Math.max(time, greetAt) + dice.applyAsInt(FEEL[0], FEEL[1]);
        stayAt = known ? Math.max(stayAt, feel) : feel;
    }

    private Performance begin(Occasion occasion, String where, int time) {
        String piece = book.piece(where, hour);
        int whole = book.length(piece) - FALL;
        now = new Performance(piece, occasion, time + (occasion == Occasion.ARRIVAL ? Math.min(GREETING, whole) : whole));
        return now;
    }

    private void stop(int time) {
        if (now != null) quietSince = time;
        now = null;
    }
}

package dev.frostbound.core;

import java.util.Objects;
import java.util.function.IntBinaryOperator;
import org.jspecify.annotations.Nullable;

/**
 * When a land may play. Walking through is not enough: only those who have stayed for a good while hear its piece, softly, once, and then there is only the wind again for
 * longer than it lasted. The rest between two pieces belongs to the player and not to the land, so whoever crosses five borders does not get five songs. The turning of the
 * day has a short piece of its own, on the same terms. Every hour has its own arrangement, and nothing is begun that the sun would cut short.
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
        /** The sun has just come up, or is about to go down. */
        TURN(0.4F),
        /** They have been here for a long while. */
        STAY(0.45F);

        public final float loudness;

        Occasion(float loudness) {
            this.loudness = loudness;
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

    /** Ticks in which a piece rises, and in which it goes away, at its end or anywhere else. */
    public static final int RISE = 240, FALL = 200;
    /** How long somebody has to be in a land before it plays: three to five minutes, and hardly any time where the land itself is the event. */
    private static final int[] FEEL = {3_600, 6_000}, FEEL_GRAND = {300, 500}, AFTER_EVENT = {2_400, 3_600};
    /** Back over the border within this time, and it is as if they had never left. */
    private static final int STEPPED_OUT = 1_200;
    private static final int QUIET_BEFORE_TURN = 3_600, TURN_LASTS = 500;
    /** Relief comes this soon, and not again within this time. */
    private static final int RELIEF = 40, RELIEVED = 6_000;

    private final Book book;
    private final IntBinaryOperator dice;
    private @Nullable String land, before;
    private @Nullable Hour hour;
    private @Nullable Performance now;
    /** When they will have been here for long enough, the same for the land they have come from, and until when there is silence in any case. */
    private int feltAt, feltBefore, left = -STEPPED_OUT, restUntil, quietSince = -QUIET_BEFORE_TURN, turned = -1, began = -RELIEVED, relief = -1;

    /** @param dice a number from the first (included) to the second (excluded) */
    public MusicTimetable(Book book, IntBinaryOperator dice) {
        this.book = book;
        this.dice = dice;
    }

    /**
     * Once a tick.
     * @param where  the land, or null where there is no music
     * @param sky    whether the player can see what the sun is doing
     * @param grand  a place that is an event in itself
     */
    public @Nullable Performance tick(int time, @Nullable String where, long clock, boolean sky, boolean grand, Pace pace) {
        if (now != null && (time >= now.until || !Objects.equals(where, land))) {
            now = null;
            quietSince = time;
            restUntil = time + FALL + dice.applyAsInt(pace.least, pace.most);
        }
        if (where == null) {
            if (land != null) leave(time);
            return null;
        }
        Hour earlier = hour;
        hour = Hour.at(clock);
        if (earlier != null && earlier != hour && hour.brief() && sky) turned = time;
        if (turned >= 0 && time - turned > TURN_LASTS) turned = -1;
        if (!where.equals(land)) enter(where, time, grand, pace);
        if (now != null) return now;
        if (time < feltAt) return null;
        if (turned >= 0 && sky && time - quietSince >= QUIET_BEFORE_TURN) {
            turned = -1;
            return begin(Occasion.TURN, where, time);
        }
        String piece = book.piece(where, hour);
        boolean hourless = piece.equals(book.piece(where, Hour.values()[(hour.ordinal() + 2) % 4]));
        if (time >= restUntil && (hourless || Hour.left(clock) >= book.length(piece) / 2)) return begin(Occasion.STAY, where, time);
        return null;
    }

    /** Something louder than a land is happening: whatever was playing is over, and the land takes its time to come back. */
    public void interrupt(int time) {
        quietSince = time;
        now = null;
        restUntil = Math.max(restUntil, time + dice.applyAsInt(AFTER_EVENT[0], AFTER_EVENT[1]));
    }

    /** Out of the cold and into the warm: the land need not wait, unless they have heard it only just now. */
    public void relieve(int time) {
        if (now == null && time - began >= RELIEVED) feltAt = restUntil = relief = time + RELIEF;
    }

    public @Nullable Performance now() { return now; }

    /** For the debug line: ticks until the land plays, if nothing comes between. */
    public int untilStay(int time) { return Math.max(0, Math.max(feltAt, restUntil) - time); }

    private void enter(String where, int time, boolean grand, Pace pace) {
        boolean back = where.equals(before) && time - left < STEPPED_OUT;
        int felt = back ? feltBefore + time - left : 0;
        if (land != null) leave(time);
        land = where;
        int[] feel = grand || pace == Pace.CONSTANT ? FEEL_GRAND : FEEL;
        feltAt = time <= relief ? relief : back ? felt : time + dice.applyAsInt(feel[0], feel[1]);
    }

    private void leave(int time) {
        before = land;
        feltBefore = feltAt;
        left = time;
        land = null;
    }

    private Performance begin(Occasion occasion, String where, int time) {
        String piece = book.piece(where, hour);
        began = time;
        now = new Performance(piece, occasion, time + book.length(piece) - FALL);
        return now;
    }
}

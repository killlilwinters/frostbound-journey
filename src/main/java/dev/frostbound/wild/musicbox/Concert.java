package dev.frostbound.wild.musicbox;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jspecify.annotations.Nullable;

/**
 * What the crickets have agreed on. Each of them walks to its place; who does not get there does not play, and two are enough. Then they tune, and play eight bars of a waltz. In the last one there should be a
 * ting. There is none. Everybody looks at the one with the triangle, who has been watching the snow. Ting. The end of the piece, a bow, and one more bow, when nobody is bowing anymore.
 *
 * <p>Whoever walks about near them makes them stop in the middle of a bar. They go on when everybody stands still, and if nobody does for ten seconds they go home. Whoever sneaks may come as near as they like. The first
 * of them that is still there keeps the time.
 */
final class Concert {
    enum Part { GATHER, TUNE, PLAY, SILENCE, TING, LAST, BOW }

    /** For how long they have had enough of it afterward. */
    static final int REST = 6000;
    /** One beat, one bar, and the whole piece as far as the ting. */
    private static final int BEAT = 8, BAR = 3 * BEAT, PIECE = 7 * BAR;
    /** At this bar the triangle begins to look at the snow. In this tick of the silence it notices, and in this one of its part it strikes. */
    private static final int DREAMS = 3 * BAR, WAKES = 26, STRIKES = 8;
    /** How near is too near, how fast is walking (sneaking is slower), for how long it has to be quiet, and when they have had enough. */
    private static final double NEAR = 6, WALKS = 0.09;
    private static final int QUIET = 30, PATIENCE = 200;

    /** {tick, half tones above the lowest note of a note block}. A tune of their own, in D. */
    private static final int[][] MELODY = {{0, 8}, {8, 12}, {12, 13}, {16, 15}, {24, 17}, {32, 15}, {40, 12}, {48, 13}, {56, 10}, {60, 12}, {64, 13}, {72, 15}, {88, 12}, {96, 8}, {104, 12}, {108, 13}, {112, 15},
        {120, 20},
        {128, 17}, {136, 13}, {144, 15}, {148, 13}, {152, 12}, {156, 10}, {160, 7}};
    /** For each bar: the note the bass begins it with, and the two the second fiddle puts after it. */
    private static final int[][] BARS = {{8, 12, 15}, {5, 8, 12}, {1, 5, 8}, {3, 7, 13}, {8, 12, 15}, {1, 8, 13}, {3, 7, 13}};

    final List<FiddleCricket> band;
    private final Map<FiddleCricket, Vec3> seats = new HashMap<>();
    private final List<FiddleCricket> there = new ArrayList<>();
    private final Map<ServerPlayer, Vec3> stood = new HashMap<>();
    private final Vec3 middle;
    private final float yaw;
    private Part part = Part.GATHER;
    private int clock, hushed, quiet;
    private @Nullable FiddleCricket late;

    Concert(List<FiddleCricket> band, Vec3 middle, float yaw, Vec3[] seats) {
        this.band = new ArrayList<>(band);
        this.middle = middle;
        this.yaw = yaw;
        List<Vec3> left = new ArrayList<>(List.of(seats));
        for (FiddleCricket one : band) {                                                                           // each takes the nearest place there still is
            Vec3 best = left.getFirst();
            for (Vec3 seat : left) if (one.distanceToSqr(seat) < one.distanceToSqr(best)) best = seat;
            left.remove(best);
            this.seats.put(one, best);
        }
    }

    Part part() { return part; }
    boolean hushed() { return hushed > 0; }
    @Nullable Vec3 seat(FiddleCricket one) { return seats.get(one); }
    @Nullable FiddleCricket late() { return late; }

    /** They set out, all who can. False, and nothing has happened, if that is only one. */
    boolean gather() {
        FiddleCricket triangle = band.getFirst();                                                                   // whoever has the triangle, or else whoever has the longest way
        for (FiddleCricket one : band) if (one.distanceToSqr(seats.get(one)) > triangle.distanceToSqr(seats.get(triangle))) triangle = one;
        for (FiddleCricket one : band) if (one.isLate()) triangle = one;
        for (FiddleCricket one : band) one.late(one == triangle);
        for (FiddleCricket one : List.copyOf(band)) {
            one.concert = this;
            if (!one.errand().begin(seats.get(one), null, 0.4, one.isLate() ? 0.9 : 1.1, 200, () -> arrived(one), one::letItBe)) {
                one.concert = null;
                band.remove(one);
            }
        }
        if (band.size() >= 2) return true;
        for (FiddleCricket one : List.copyOf(band)) one.leave(false);
        band.clear();
        return false;
    }

    private void arrived(FiddleCricket one) {
        there.add(one);
        one.acts().start(one.isLate() ? FiddleCricket.WAIT_LATE : FiddleCricket.WAIT);
    }

    /** One of them does not come. */
    void without(FiddleCricket one) {
        if (part != Part.GATHER) {
            end();
            return;
        }
        band.remove(one);
        there.remove(one);
        one.leave(false);
        if (band.size() < 2) end();
    }

    void end() { end(false); }

    private void end(boolean played) {
        for (FiddleCricket one : List.copyOf(band)) if (one.concert == this) one.leave(played);
        band.clear();
    }

    // ------------------------------------------------------------------------- the clock
    void tick(ServerLevel level, FiddleCricket asks) {
        for (FiddleCricket one : List.copyOf(band)) {
            if (one.isAlive() && !one.isRemoved() && one.concert == this) continue;
            if (part == Part.GATHER) without(one);
            else end();
            return;
        }
        if (band.isEmpty() || asks != band.getFirst()) return;
        if (part == Part.GATHER) {
            if (there.size() == band.size()) begin();
            else for (FiddleCricket one : there) settle(one);
            return;
        }
        for (FiddleCricket one : band) settle(one);
        if ((part == Part.TUNE || part == Part.PLAY) && disturbed(level)) return;
        Part was = part;
        play(level);
        if (part == was) clock++;                                                                                   // the first tick of a part is one of its own: the tune begins on it
    }

    /** Only now is it clear who is there, and exactly one of them has the triangle: whoever always has it, or else whoever came last. */
    private void begin() {
        for (FiddleCricket one : there) if (one.isLate()) late = one;
        if (late == null) late = there.getLast();
        for (FiddleCricket one : band) one.late(one == late);
        next(Part.TUNE);
    }

    private void next(Part to) {
        part = to;
        clock = 0;
        switch (to) {
            case TUNE -> all(FiddleCricket.TUNE, FiddleCricket.TUNE_LATE);
            case PLAY -> {
                for (FiddleCricket one : band) one.acts().start(one == late ? FiddleCricket.COUNT : one == fiddle(1) ? FiddleCricket.SECOND : one == fiddle(2) ? FiddleCricket.BASS : FiddleCricket.PLAY);
            }
            case SILENCE -> all(FiddleCricket.LOOK, null);
            case TING -> all(null, FiddleCricket.TING);
            case LAST -> all(FiddleCricket.LAST, FiddleCricket.PROUD);
            case BOW -> all(FiddleCricket.BOW, FiddleCricket.BOW_LATE);
            default -> {}
        }
    }

    private void all(@Nullable Act fiddles, @Nullable Act triangle) {
        for (FiddleCricket one : band) {
            Act act = one == late ? triangle : fiddles;
            if (act != null) one.acts().start(act);
        }
    }

    /** The last hand's breadth to its place, and where it looks: ahead, or at the one everybody is waiting for. */
    private void settle(FiddleCricket one) {
        Vec3 off = seats.get(one).subtract(one.position()).multiply(1, 0, 1);
        if (off.lengthSqr() > 0.0004) one.move(MoverType.SELF, off.scale(Math.min(1, 0.06 / off.length())));
        Vec3 to = middle.add(Vec3.directionFromRotation(0, yaw).scale(1.6));
        if (one != late && late != null && (part == Part.SILENCE && clock > 6 || part == Part.TING && clock < STRIKES + 16)) to = late.position();
        float want = (float) (Mth.atan2(to.z - one.getZ(), to.x - one.getX()) * Mth.RAD_TO_DEG) - 90, turn = Mth.wrapDegrees(want - one.getYRot());
        one.setYRot(Math.abs(turn) < 1 ? want : one.getYRot() + Math.clamp(turn * 0.3F, -16, 16));                     // quick at first, and then slower
        one.yBodyRot = one.yHeadRot = one.getYRot();
        one.setXRot(0);
    }

    // ------------------------------------------------------------------------- those who listen
    /** Has anybody taken a step? Then not a sound until it is quiet again; and then from the beginning of the bar. */
    private boolean disturbed(ServerLevel level) {
        boolean steps = false;
        for (ServerPlayer one : level.players()) {
            if (one.isSpectator() || one.distanceToSqr(middle) > NEAR * NEAR) {
                stood.remove(one);
                continue;
            }
            Vec3 was = stood.put(one, one.position());
            if (was != null && was.subtract(one.position()).horizontalDistanceSqr() > WALKS * WALKS) steps = true;
        }
        if (hushed == 0) {
            if (!steps) return false;
            quiet = 0;
            all(FiddleCricket.HUSH, FiddleCricket.HUSH_LATE);
        }
        hushed++;
        quiet = steps ? 0 : quiet + 1;
        if (quiet >= QUIET) {
            hushed = 0;
            int bar = clock / BAR * BAR;
            next(part);
            if (part == Part.PLAY) {
                clock = bar;
                if (bar >= DREAMS && late != null) late.acts().start(FiddleCricket.DREAM);
            }
            return false;
        }
        if (hushed > PATIENCE) end();
        return true;
    }

    // ------------------------------------------------------------------------- the piece
    private void play(ServerLevel level) {
        FiddleCricket first = fiddle(0), second = fiddle(1), third = fiddle(2);
        switch (part) {
            case TUNE -> {
                if (clock == 14 || clock == 21 || clock == 27) for (FiddleCricket one : band) if (one != late) one.playSound(MusicBoxLife.SCRAPE.get(), 0.5F, 0.8F + 0.1F * band.indexOf(one) + clock * 0.01F);
                if (over(FiddleCricket.TUNE, 0)) next(Part.PLAY);
            }
            case PLAY -> {
                for (int[] note : MELODY) {
                    if (note[0] != clock) continue;
                    note(level, first, MusicBoxLife.MELODY, note[1], 1);
                    if (note[0] % BEAT == 0) note(level, null, MusicBoxLife.SECOND, note[1], 1);                      // a bow holds a note longer than a guitar does
                }
                int bar = clock / BAR, in = clock % BAR;
                if (bar < BARS.length && in % BEAT == 0) {
                    if (in == 0) note(level, third != null ? third : second, MusicBoxLife.BASS, BARS[bar][0], 1);
                    else if (second != null) for (int k = 1; k <= 2; k++) note(level, second, MusicBoxLife.MELODY, BARS[bar][k], 0.35F);
                }
                if (clock == DREAMS && late != null) late.acts().start(FiddleCricket.DREAM);
                if (clock >= PIECE) next(Part.SILENCE);
            }
            case SILENCE -> {
                if (clock == WAKES && late != null) {
                    late.acts().start(FiddleCricket.START);
                    late.playSound(MusicBoxLife.STARTLE.get(), 0.8F, 1);
                }
                if (over(FiddleCricket.START, WAKES)) next(Part.TING);
            }
            case TING -> {
                if (clock == STRIKES && late != null) {
                    note(level, late, MusicBoxLife.TING, 20, 1);
                    for (ServerPlayer one : level.players()) if (one.distanceToSqr(middle) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "ting");
                }
                if (over(FiddleCricket.TING, 0)) next(Part.LAST);
            }
            case LAST -> {
                if (clock == 7) chord(level, first, 7, 10, 15);
                if (clock == 15) chord(level, first, 8, 12, 20);
                if (clock == 15) note(level, null, MusicBoxLife.BASS, 8, 1);
                if (over(FiddleCricket.LAST, 0)) next(Part.BOW);
            }
            case BOW -> { if (clock >= FiddleCricket.BOW_LATE.ticks() - 1) end(true); }
            default -> {}
        }
    }

    /**
     * Is it time for what comes after this act, which began at that time of the part? Those who have their tick after the one that keeps the time are one tick ahead with it, and they must not be done before the next begins,
     * or they put their fiddles away for a moment.
     */
    private boolean over(Act act, int since) { return clock >= since + act.ticks() - (since == 0 ? 2 : 1); }

    private @Nullable FiddleCricket fiddle(int k) {
        for (FiddleCricket one : band) if (one != late && k-- == 0) return one;
        return null;
    }

    private void chord(ServerLevel level, @Nullable FiddleCricket one, int... tones) {
        for (int tone : tones) note(level, one, MusicBoxLife.MELODY, tone, 0.8F);
    }

    private void note(ServerLevel level, @Nullable FiddleCricket one, DeferredHolder<SoundEvent, SoundEvent> what, int tone, float loud) {
        FiddleCricket plays = one == null ? band.getFirst() : one;
        plays.playSound(what.get(), loud, (float) Math.pow(2, (tone - 12) / 12.0));
        if (one != null && loud > 0.5F) level.sendParticles(ParticleTypes.NOTE, one.getX(), one.getY() + 1.2, one.getZ(), 0, tone / 24.0, 0, 0, 1);
    }
}

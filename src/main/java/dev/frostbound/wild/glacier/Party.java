package dev.frostbound.wild.glacier;

import dev.frostbound.citadel.Advances;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Two to five penguins at the top of a slope. The first of them keeps the time for all. Everybody walks to their place in line, and nothing begins before the last one stands there. The first looks over the edge and leaves
 * it to the second; the second returns it. The last one pushes, and the push goes from belly to back through the whole line: all but it go down, on their bellies. It dusts itself off and is alone at the top. Then it
 * takes one dignified step, comes down on its back, and does not stop before it has met somebody.
 *
 * <p>If one of them is hurt or gets lost it is over for all, wherever they are by then: they lie on real ground all the time, so they only have to get up.
 */
final class Party {
    static final int MOST = 5;
    private static final double FASTEST = 0.52, SLOWEST = 0.05, BRAKES = 0.022;
    /** Ticks of talk: when the first one offers, when the others answer, when the last one has had enough, and when its belly arrives. */
    private static final int OFFER = 44, ANSWER = 68, ENOUGH = 104, HIT = ENOUGH + 12;
    /** How far a belly pushes, how many ticks later the next one loses its balance for good, and how near one comes that lies on its back before it takes the feet from under somebody. */
    private static final double PUSH = 0.26, TOUCH = 0.68;
    private static final int FOLLOWS = 11;
    /** Nobody slides along a ruler: so far to either side, and never off the row of blocks the slope is made of. */
    private static final double SWAY = 0.16;

    enum Part { GATHER, TALK, SLIDE, ALONE, DOWN, COMPOSE }

    final Slope slope;
    final List<TobogganPenguin> line;
    private final double[] gone, fast, rest;
    private final int[] held;
    private Part part = Part.GATHER;
    private int clock, there;
    private boolean seen;
    private double skids;

    Party(Slope slope, List<TobogganPenguin> all) {
        this.slope = slope;
        line = all.stream().sorted(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(slope.top))).toList();
        int n = line.size();
        gone = new double[n];
        fast = new double[n];
        rest = new double[n];
        held = new int[n];
        for (int k = 0; k < n; k++) {
            gone[k] = -k * Slope.ROOM;
            rest[k] = slope.end - k * Slope.APART;
        }
    }

    Part part() { return part; }

    private int last() { return line.size() - 1; }

    boolean begin(ServerLevel level) {
        for (int k = 0; k < line.size(); k++) {
            TobogganPenguin one = line.get(k);
            one.party = this;
            Vec3 place = slope.at(gone[k]);
            if (one.errand().begin(place, place.add(slope.way), 0.45, 1.15, 260, () -> arrived(one), one::letItBe)) continue;
            end(null);
            return false;
        }
        return true;
    }

    private void arrived(TobogganPenguin one) {
        there++;
        one.acts().start(one == line.getLast() ? TobogganPenguin.TAP : TobogganPenguin.WAIT);
    }

    // ------------------------------------------------------------------------- every tick
    void tick(ServerLevel level, TobogganPenguin asks) {
        for (TobogganPenguin one : line) {
            if (one.isAlive() && !one.isRemoved() && one.party == this && !one.isPassenger() && !one.isLeashed()) continue;
            end(null);
            return;
        }
        if (asks != line.getFirst()) return;
        clock++;
        switch (part) {
            case GATHER -> {
                for (int k = 0; k < line.size(); k++) if (!line.get(k).errand().busy()) keep(k);
                if (there == line.size()) next(Part.TALK);
                else if (clock > 400) end(null);
            }
            case TALK -> talk(level);
            case SLIDE -> {
                boolean all = true;
                for (int k = 0; k < last(); k++) all &= slide(level, k);
                if (!line.getLast().acts().busy()) line.getLast().acts().start(clock < 20 ? TobogganPenguin.DUST : TobogganPenguin.WAIT);
                keep(last());
                if (all && clock > 30) next(Part.ALONE);
            }
            case ALONE -> alone(level);
            case DOWN -> {
                if (skids > 0.01) {
                    gone[last() - 1] += skids;
                    step(last() - 1, 0.3);
                    skids *= 0.7;
                }
                boolean all = true;
                for (TobogganPenguin one : line) {
                    if (!one.acts().busy()) one.acts().start(TobogganPenguin.WAIT);
                    all &= one.acts().is(TobogganPenguin.WAIT);
                }
                if (all) next(Part.COMPOSE);
            }
            case COMPOSE -> {
                boolean all = clock > 7 * line.size();
                for (int k = 0; k < line.size(); k++) {                                                           // whoever has been bowled over is the first to have noticed nothing
                    TobogganPenguin one = line.get(k);
                    if (clock == 1 + 7 * Math.abs(last() - 1 - k)) one.acts().start(TobogganPenguin.COMPOSE);
                    all &= !one.acts().is(TobogganPenguin.COMPOSE);
                }
                if (all) end(null);
            }
        }
    }

    private void next(Part to) {
        part = to;
        clock = 0;
    }

    /** Where number {@code k} is when it has come so far. The last one takes the track of the one before it, and that is its misfortune. */
    private Vec3 at(int k, double s) {
        double aside = s <= 0 ? 0 : SWAY * Math.min(1, s / 2) * Math.sin(0.9 * s + 2.4 * Math.min(k, Math.max(0, last() - 1)));
        return slope.at(s).add(-slope.way.z * aside, 0, slope.way.x * aside);
    }

    /** The last hand's breadth to where it belongs, and the face to the front. */
    private void keep(int k) { keep(k, 0.05); }

    private void keep(int k, double fast) {
        step(k, fast);
        line.get(k).turn(slope.to.toYRot(), 12);
    }

    private void step(int k, double fast) {
        TobogganPenguin one = line.get(k);
        Vec3 off = at(k, gone[k]).subtract(one.position()).multiply(1, 0, 1);
        if (off.lengthSqr() > 0.0004) one.move(MoverType.SELF, off.scale(Math.min(1, fast / off.length())));
    }

    private void talk(ServerLevel level) {
        for (int k = 0; k < line.size(); k++) keep(k, clock > HIT - 4 ? 0.1 : 0.05);
        TobogganPenguin first = line.getFirst(), last = line.getLast();
        if (clock == 1) first.acts().start(TobogganPenguin.PEER);
        else if (clock == OFFER + 1) first.acts().start(TobogganPenguin.AFTER_YOU);
        else if (clock == OFFER + 20) first.playSound(GlacierLife.BOW.get(), 0.8F, first.voice());
        for (int k = 1; k < last(); k++) if (clock == ANSWER - 4 + 5 * k) {
            line.get(k).acts().start(TobogganPenguin.BOW);
            line.get(k).playSound(GlacierLife.BOW.get(), 0.7F, line.get(k).voice());
        }
        for (TobogganPenguin one : line) if (one != last && !one.acts().busy()) one.acts().start(TobogganPenguin.WAIT);
        if (clock == ENOUGH) {
            if (!slope.stands(level)) {
                end(null);
                return;
            }
            last.acts().start(TobogganPenguin.SHOVE);
        }
        if (clock == HIT - 3) gone[last()] += PUSH;                                                               // one step, and all of its weight behind it
        if (clock < HIT) return;
        int along = last() - (clock - HIT) / 3;                                                                   // the push goes through the line, from the back to the front
        if ((clock - HIT) % 3 != 0) return;
        if (along == last()) last.playSound(GlacierLife.SHOVE.get(), 1, 1);
        else if (along > 0) {
            line.get(along).acts().start(TobogganPenguin.JOLT);
            gone[along] += PUSH;
        } else next(Part.SLIDE);
    }

    // ------------------------------------------------------------------------- down
    /** One tick of the way down. True when it has got to its feet again. */
    private boolean slide(ServerLevel level, int k) {
        TobogganPenguin one = line.get(k);
        int own = clock - FOLLOWS * k;
        if (own < 1) {
            keep(k, 0.1);
            if (!one.acts().busy()) one.acts().start(TobogganPenguin.TEETER);
            return false;
        }
        if (own == 1) {
            one.acts().start(TobogganPenguin.FLOP);
            one.playSound(GlacierLife.FLOP.get(), 0.9F, one.voice());
            fast[k] = 0.1;
        }
        if (one.acts().is(TobogganPenguin.SLIDE) || one.acts().is(TobogganPenguin.FLOP)) {
            if (one.acts().is(TobogganPenguin.FLOP) && one.acts().gone() >= 13) one.acts().start(TobogganPenguin.SLIDE);
            if (go(level, k, k == 0 ? rest[0] : Math.min(rest[k], gone[k - 1] - Slope.APART), 0)) one.acts().start(TobogganPenguin.RISE);
            return false;
        }
        if (one.acts().is(TobogganPenguin.RISE)) return false;
        if (!one.acts().busy()) one.acts().start(TobogganPenguin.WAIT);
        one.turn(slope.to.getOpposite().toYRot(), 10);                                                            // and where is the other one?
        return true;
    }

    /**
     * A little farther: faster where it is steep, slower where it is not. True when it is there or before whatever has got in the way.
     * @param over how much farther it would go if nobody stood there: 0 for one that comes to rest by itself
     */
    private boolean go(ServerLevel level, int k, double until, double over) {
        TobogganPenguin one = line.get(k);
        Vec3 along = at(k, gone[k] + 0.3).subtract(at(k, gone[k]));
        one.turn((float) (Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG) - 90, 30);
        double steep = (slope.high(gone[k]) - slope.high(gone[k] + 0.5)) * 2, left = until - gone[k];
        fast[k] = Math.clamp(fast[k] + 0.02 * steep - 0.003, SLOWEST, FASTEST);
        fast[k] = Math.min(fast[k], Math.sqrt(2 * BRAKES * Math.max(0, left + over)) + 0.02);
        if (left < 0.04) {
            if (over > 0 || until > rest[k] - 0.1) return true;
            fast[k] = 0;                                                                                          // the one before it is still under way
        }
        Vec3 to = at(k, gone[k] + Math.min(fast[k], Math.max(0, left))), step = to.subtract(one.position());
        if (step.horizontalDistance() > 0.9) {
            if (++held[k] > 6) return true;                                                                       // it is stuck on something, so it stays where it is
        } else {
            held[k] = 0;
            gone[k] = Math.min(until, gone[k] + fast[k]);
        }
        one.setDeltaMovement(step.length() > 0.8 ? step.scale(0.8 / step.length()) : step);
        one.resetFallDistance();
        BlockState on = level.getBlockState(one.getOnPos());
        if (!on.isAir() && fast[k] > 0.12) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on), one.getX(), one.getY() + 0.1, one.getZ(), 2, 0.2, 0.05, 0.2, 0.05);
        if (clock % 7 == k && fast[k] > 0.1) one.playSound(GlacierLife.SLIDE.get(), 0.6F, 0.8F + (float) fast[k]);
        return false;
    }

    // ------------------------------------------------------------------------- and one is left
    private void alone(ServerLevel level) {
        int k = last();
        TobogganPenguin one = line.get(k);
        for (int n = 0; n < k; n++) {
            if (!line.get(n).acts().busy()) line.get(n).acts().start(TobogganPenguin.WAIT);
            line.get(n).turn(slope.to.getOpposite().toYRot(), 10);
        }
        if (one.acts().is(TobogganPenguin.DUST)) return;
        if (gone[k] < -0.02 && fast[k] == 0) {                                                                    // the place at the edge is free now
            gone[k] = Math.min(0, gone[k] + 0.045);
            keep(k);
            if (gone[k] >= -0.02) {
                one.acts().start(TobogganPenguin.PEER);
                clock = 0;
            }
            return;
        }
        if (fast[k] == 0) {
            keep(k);
            if (one.acts().is(TobogganPenguin.PEER)) return;
            if (!one.acts().is(TobogganPenguin.SLIP)) {
                if (!slope.stands(level)) {
                    end(null);
                    return;
                }
                one.acts().start(TobogganPenguin.SLIP);
            } else if (one.acts().gone() >= 14) {
                fast[k] = 0.12;
                one.playSound(GlacierLife.FLOP.get(), 1, 0.8F);
            }
            return;
        }
        if (one.acts().is(TobogganPenguin.SLIP) && one.acts().gone() >= 24) one.acts().start(TobogganPenguin.SLIDE_BACK);
        TobogganPenguin before = line.get(k - 1);
        if (!go(level, k, gone[k - 1] - TOUCH, 0.5)) return;
        one.acts().start(TobogganPenguin.RISE_BACK);
        if (one.distanceToSqr(before) < 1) {
            before.acts().start(TobogganPenguin.BOWLED);
            skids = 0.08;
            before.playSound(GlacierLife.BUMP.get(), 1, before.voice());
        }
        for (ServerPlayer who : level.players()) if (who.distanceToSqr(one) < 32 * 32 && !who.isSpectator()) Advances.grant(List.of(who), "after_you");
        seen = true;
        next(Part.DOWN);
    }

    boolean seen() { return seen; }

    /** Is the slope still what it was? Once they are all down it no longer matters. */
    boolean holds(ServerLevel level) { return part == Part.DOWN || part == Part.COMPOSE || slope.stands(level); }

    /** All of them stay where they are. Whoever has been struck goes where the blow sends it. */
    void end(@Nullable TobogganPenguin struck) {
        for (TobogganPenguin one : line) {
            if (one.party != this) continue;
            one.party = null;
            if (one != struck) one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
            if (one.errand().busy()) {
                one.errand().forget();
                one.getNavigation().stop();
            }
            if (one.acts().busy()) one.acts().stop();
        }
    }
}

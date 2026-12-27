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

/**
 * Two to five penguins at the top of a slope. The first of them keeps the time for all. Everybody walks to their place in line, and nothing begins before the last one stands there. The first looks over the edge and leaves
 * it to the second; the second returns it. The last one pushes, and all but it go down, on their bellies. Then it is alone at the top, takes one dignified step, and comes down on its back.
 *
 * <p>If one of them is hurt or gets lost it is over for all, wherever they are by then: they lie on real ground all the time, so they only have to get up.
 */
final class Party {
    static final int MOST = 5;
    private static final double FASTEST = 0.52, SLOWEST = 0.05, BRAKES = 0.022;
    /** Ticks of talk: when the first one offers, when the others answer, when the last one has had enough, and when its belly arrives. */
    private static final int OFFER = 44, ANSWER = 68, ENOUGH = 104, HIT = ENOUGH + 12;

    enum Part { GATHER, TALK, SLIDE, ALONE, DOWN, COMPOSE }

    final Slope slope;
    final List<TobogganPenguin> line;
    private final double[] gone, fast, rest;
    private final int[] held;
    private Part part = Part.GATHER;
    private int clock, there;
    private boolean seen;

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
            end();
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
            end();
            return;
        }
        if (asks != line.getFirst()) return;
        clock++;
        switch (part) {
            case GATHER -> {
                for (int k = 0; k < line.size(); k++) if (!line.get(k).errand().busy()) keep(k);
                if (there == line.size()) next(Part.TALK);
                else if (clock > 400) end();
            }
            case TALK -> talk(level);
            case SLIDE -> {
                boolean all = true;
                for (int k = 0; k < last(); k++) all &= slide(level, k);
                if (last() > 0 && !line.getLast().acts().busy()) line.getLast().acts().start(TobogganPenguin.TAP);
                keep(last());
                if (all && clock > 30) next(Part.ALONE);
            }
            case ALONE -> alone(level);
            case DOWN -> {
                boolean all = true;
                for (int k = 0; k < line.size(); k++) all &= !line.get(k).acts().busy() || line.get(k).acts().is(TobogganPenguin.WAIT);
                if (!all) return;
                for (TobogganPenguin one : line) one.acts().start(TobogganPenguin.COMPOSE);
                next(Part.COMPOSE);
            }
            case COMPOSE -> { if (!line.getFirst().acts().busy()) end(); }
        }
    }

    private void next(Part to) {
        part = to;
        clock = 0;
    }

    /** The last hand's breadth to where it belongs, and the face to the front. */
    private void keep(int k) {
        TobogganPenguin one = line.get(k);
        Vec3 off = slope.at(gone[k]).subtract(one.position()).multiply(1, 0, 1);
        if (off.lengthSqr() > 0.0004) one.move(MoverType.SELF, off.scale(Math.min(1, 0.05 / off.length())));
        one.turn(slope.to.toYRot(), 12);
    }

    private void talk(ServerLevel level) {
        for (int k = 0; k < line.size(); k++) keep(k);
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
                end();
                return;
            }
            last.acts().start(TobogganPenguin.SHOVE);
        }
        if (clock < HIT) return;
        int along = last() - (clock - HIT) / 3;                                                                   // the push goes through the line, from the back to the front
        if ((clock - HIT) % 3 != 0) return;
        if (along == last()) last.playSound(GlacierLife.SHOVE.get(), 1, 1);
        else if (along > 0) line.get(along).acts().start(TobogganPenguin.JOLT);
        else next(Part.SLIDE);
    }

    // ------------------------------------------------------------------------- down
    /** One tick of the way down. True when it has got to its feet again. */
    private boolean slide(ServerLevel level, int k) {
        TobogganPenguin one = line.get(k);
        int own = clock - 13 * k;
        if (own < 1) {
            keep(k);
            return false;
        }
        if (own == 1) {
            one.acts().start(TobogganPenguin.FLOP);
            one.playSound(GlacierLife.FLOP.get(), 0.9F, one.voice());
            fast[k] = 0.1;
        }
        if (one.acts().is(TobogganPenguin.SLIDE) || one.acts().is(TobogganPenguin.FLOP)) {
            if (one.acts().is(TobogganPenguin.FLOP) && one.acts().gone() >= 10) one.acts().start(TobogganPenguin.SLIDE);
            if (go(level, k, k == 0 ? rest[0] : Math.min(rest[k], gone[k - 1] - 0.8))) one.acts().start(TobogganPenguin.RISE);
            return false;
        }
        if (one.acts().is(TobogganPenguin.RISE)) return false;
        if (!one.acts().busy()) one.acts().start(TobogganPenguin.WAIT);
        one.turn(slope.to.getOpposite().toYRot(), 10);                                                            // and where is the other one?
        return true;
    }

    /** A little farther: faster where it is steep, slower where it is not. True when it lies still, at its place or before whatever has got in the way. */
    private boolean go(ServerLevel level, int k, double until) {
        TobogganPenguin one = line.get(k);
        one.turn(slope.to.toYRot(), 30);
        double steep = (slope.high(gone[k]) - slope.high(gone[k] + 0.5)) * 2, left = until - gone[k];
        fast[k] = Math.clamp(fast[k] + 0.02 * steep - 0.003, SLOWEST, FASTEST);
        fast[k] = Math.min(fast[k], Math.sqrt(2 * BRAKES * Math.max(0, left)) + 0.02);
        if (left < 0.04) {
            if (until > rest[k] - 0.1) return true;
            fast[k] = 0;                                                                                          // the one before it is still under way
        }
        Vec3 to = slope.at(gone[k] + Math.min(fast[k], Math.max(0, left))), step = to.subtract(one.position());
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
        if (one.acts().is(TobogganPenguin.TAP)) one.acts().start(TobogganPenguin.WAIT);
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
                    end();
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
        if (!go(level, k, rest[k])) return;
        one.acts().start(TobogganPenguin.RISE_BACK);
        if (one.distanceToSqr(before) < 1.5 * 1.5) {
            before.acts().start(TobogganPenguin.BOWLED);
            before.playSound(GlacierLife.BUMP.get(), 1, before.voice());
        }
        for (ServerPlayer who : level.players()) if (who.distanceToSqr(one) < 32 * 32 && !who.isSpectator()) Advances.grant(List.of(who), "after_you");
        seen = true;
        next(Part.DOWN);
    }

    boolean seen() { return seen; }

    void end() {
        for (TobogganPenguin one : line) {
            if (one.party != this) continue;
            one.party = null;
            if (one.errand().busy()) {
                one.errand().forget();
                one.getNavigation().stop();
            }
            if (one.acts().busy()) one.acts().stop();
        }
    }
}

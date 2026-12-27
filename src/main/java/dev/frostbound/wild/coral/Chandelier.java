package dev.frostbound.wild.coral;

import dev.frostbound.citadel.Advances;
import dev.frostbound.survival.WarmthManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Four to six of them make a chandelier: one is the crown, the others go round below it and hold on to it, and the lowest one hangs from a long string, just over the ground. When all are there, and not before, they join, and one after
 * the other lights up, each with its note. The last note does not come. It tries. It tries again, harder. Its neighbor lets go, comes over, pokes it, and goes back to its place as if nothing had happened. Then it lights.
 *
 * <p>For a while all of it hangs there and turns, and it is warm underneath. Then the lights go out one by one, and each goes its way. If one of them is hurt, or does not come, it is over for all.
 */
final class Chandelier {
    enum Part { GATHER, JOIN, LIGHT, DUD, OVER, POKE, BACK, START, SHINE, OUT, FOLD }

    static final int REST = 6000;
    /** In blocks, as in the model: how far out and how far below the crown the ring is, and how far below it the lowest one. */
    private static final double RING_OUT = 1.75, RING_DOWN = 1.25, LOW_DOWN = 3.625, CROWN = 3.95;
    /** Ticks between two lights, how long it shines, and how fast it turns, in degrees. */
    private static final int STEP = 13, SHINES = 240;
    private static final double TURNS = 0.35;

    final List<ChandelierJelly> all;
    private final List<ChandelierJelly> there = new ArrayList<>();
    private final Map<ChandelierJelly, Vec3> places = new HashMap<>();
    private final Vec3 foot;
    private double angle;
    private Part part = Part.GATHER;
    private int clock, waited;

    Chandelier(List<ChandelierJelly> all, Vec3 foot) {
        this.all = new ArrayList<>(all);
        this.foot = foot;
        // who is highest takes the crown and who is lowest the lowest place: that is the shortest way for everybody
        this.all.sort((a, b) -> Double.compare(b.getY(), a.getY()));
        ChandelierJelly low = this.all.removeLast();
        this.all.add(1, low);
        arrange();
    }

    /** Level ground, and nothing in the way up to the crown. */
    static boolean fits(ServerLevel level, ChandelierJelly one, BlockPos p) {
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
        Vec3 foot = Vec3.atBottomCenterOf(p);
        double wide = RING_OUT + 0.6;
        return level.noCollision(one, new AABB(foot.x - 0.9, foot.y + 0.02, foot.z - 0.9, foot.x + 0.9, foot.y + CROWN + 1, foot.z + 0.9))
            && level.noCollision(one, new AABB(foot.x - wide, foot.y + CROWN - RING_DOWN - 0.2, foot.z - wide, foot.x + wide, foot.y + CROWN + 1, foot.z + wide));
    }

    /** 0 is the crown, 1 hangs lowest, and all the others are the ring. */
    private void arrange() {
        int ring = all.size() - 2;
        for (int k = 0; k < all.size(); k++) {
            double a = Math.toRadians(angle + 360.0 * (k - 2) / Math.max(1, ring));
            places.put(all.get(k), k == 0 ? foot.add(0, CROWN, 0) : k == 1 ? foot.add(0, CROWN - LOW_DOWN, 0) : foot.add(Math.cos(a) * RING_OUT, CROWN - RING_DOWN, Math.sin(a) * RING_OUT));
        }
    }

    Part part() { return part; }
    Vec3 place(ChandelierJelly one) { return places.get(one); }

    /** The deepest note hangs lowest. */
    int tone(ChandelierJelly one) {
        int k = all.indexOf(one);
        return ChandelierJelly.tone(k == 1 ? 0 : k == 0 ? all.size() - 1 : k - 1);
    }

    private ChandelierJelly dud() { return all.getLast(); }
    private ChandelierJelly neighbor() { return all.get(all.size() - 2); }

    boolean gather() {
        for (ChandelierJelly one : List.copyOf(all)) {
            one.chandelier = this;
            if (one.errand().begin(places.get(one), null, 0.6, 1.1, 260, () -> arrived(one), one::letItBe)) continue;
            end(false);
            return false;
        }
        return true;
    }

    private void arrived(ChandelierJelly one) {
        there.add(one);
        one.acts().start(ChandelierJelly.HANG);
    }

    void without(ChandelierJelly one) { end(false); }

    void end(boolean finished) {
        for (ChandelierJelly one : List.copyOf(all)) if (one.chandelier == this) one.leave(finished);
        all.clear();
        there.clear();
    }

    // ------------------------------------------------------------------------- the clock
    void tick(ServerLevel level, ChandelierJelly asks) {
        for (ChandelierJelly one : all) {
            if (one.isAlive() && !one.isRemoved() && one.chandelier == this) continue;
            end(false);
            return;
        }
        if (all.isEmpty() || asks != all.getFirst()) return;
        if (part == Part.GATHER) {
            for (ChandelierJelly one : there) settle(one, places.get(one), 0.05);
            if (there.size() == all.size() && home()) next(Part.JOIN);
            else if (++waited > 320) end(false);
            return;
        }
        if (part == Part.SHINE) {
            angle += TURNS;
            arrange();
        }
        for (ChandelierJelly one : all) {
            boolean away = one == neighbor() && (part == Part.OVER || part == Part.POKE);
            settle(one, away ? beside() : places.get(one), away || part == Part.BACK ? 0.14 : 0.05);
        }
        play(level);
        clock++;
    }

    private boolean home() {
        for (ChandelierJelly one : all) if (one.position().distanceToSqr(places.get(one)) > 0.01) return false;
        return true;
    }

    /** An arm's length from the one that will not light, on the side its neighbor comes from. */
    private Vec3 beside() {
        Vec3 at = places.get(dud()), way = places.get(neighbor()).subtract(at);
        return at.add(way.normalize().scale(0.95));
    }

    /** The last bit of the way, and where it turns to: the ring looks at the crown it holds on to; whoever pokes turns their left side. */
    private void settle(ChandelierJelly one, Vec3 at, double fast) {
        Vec3 off = at.subtract(one.position());
        if (off.lengthSqr() > 0.0001) one.move(MoverType.SELF, off.scale(Math.min(1, fast / off.length())));
        one.setDeltaMovement(Vec3.ZERO);
        int k = all.indexOf(one);
        if (k < 2) return;
        Vec3 to = foot.subtract(one.position());
        float want = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        if (one == neighbor() && (part == Part.OVER || part == Part.POKE)) {
            to = places.get(dud()).subtract(one.position());
            want = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG);
        }
        one.setYRot(Mth.approachDegrees(one.getYRot(), want, 12));
        one.yBodyRot = one.yHeadRot = one.getYRot();
        one.setXRot(0);
    }

    private void next(Part to) {
        part = to;
        clock = 0;
        switch (to) {
            case JOIN -> all.forEach(one -> one.acts().start(ChandelierJelly.SPREAD));
            case DUD -> dud().acts().start(ChandelierJelly.DUD);
            case OVER -> neighbor().place(ChandelierJelly.ALONE);
            case POKE -> neighbor().acts().start(ChandelierJelly.NUDGE);
            case START -> {
                dud().acts().start(ChandelierJelly.START);
                dud().lit(true);
            }
            case FOLD -> all.forEach(one -> one.acts().start(ChandelierJelly.FOLD));
            default -> {}
        }
    }

    private void play(ServerLevel level) {
        switch (part) {
            case JOIN -> {
                if (clock == 14) for (int k = 0; k < all.size(); k++) all.get(k).place(k == 0 ? ChandelierJelly.ALONE : k == 1 ? ChandelierJelly.LOW : ChandelierJelly.RING);
                if (clock % 5 == 1 && clock / 5 < all.size()) all.get(clock / 5).playSound(CoralLife.SPREAD.get(), 0.7F, 0.9F + clock * 0.02F);
                if (clock >= ChandelierJelly.SPREAD.ticks() + 6) next(Part.LIGHT);
            }
            // from the lowest one up: the last note is missing at the end of it
            case LIGHT -> {
                int k = (clock - 1) / STEP;                                                                         // the first tick of a part is 1
                if (clock % STEP == 1 && k < all.size() - 1) light(level, all.get(order(k)));
                if (clock >= STEP * all.size() + 6) next(Part.DUD);
            }
            case DUD -> {
                if (clock == 11 || clock == 25) {
                    dud().playSound(CoralLife.TRY.get(), 0.8F, clock == 11 ? 1 : 1.15F);
                    level.sendParticles(ParticleTypes.SMOKE, dud().getX(), dud().getY() + 0.7, dud().getZ(), 3, 0.05, 0.05, 0.05, 0.01);
                }
                if (clock >= ChandelierJelly.DUD.ticks()) next(Part.OVER);
            }
            case OVER -> { if (clock > 60 || neighbor().position().distanceToSqr(beside()) < 0.01 && clock > 12) next(Part.POKE); }
            case POKE -> {
                if (clock == 17) neighbor().playSound(CoralLife.NUDGE.get(), 0.9F, 1);
                if (clock == 18) next(Part.START);
            }
            case START -> {
                if (clock == 1) {
                    dud().playSound(CoralLife.LIGHT.get(), 1, ChandelierJelly.pitch(tone(dud())));
                    level.sendParticles(ParticleTypes.WAX_ON, dud().getX(), dud().getY() + 0.6, dud().getZ(), 16, 0.5, 0.4, 0.5, 0.5);
                }
                if (clock >= 14) next(Part.BACK);
            }
            case BACK -> {
                if (neighbor().position().distanceToSqr(places.get(neighbor())) > 0.01 && clock < 60) return;
                neighbor().place(ChandelierJelly.RING);
                next(Part.SHINE);
                for (ChandelierJelly one : all) {
                    one.acts().start(ChandelierJelly.FLARE);
                    one.playSound(CoralLife.LIGHT.get(), 0.6F, ChandelierJelly.pitch(tone(one)));
                }
                for (ServerPlayer one : level.players()) if (one.distanceToSqr(foot) < 18 * 18 && !one.isSpectator()) Advances.grant(List.of(one), "house_lights");
            }
            case SHINE -> {
                if (clock % 20 == 0) for (Player one : level.getEntitiesOfClass(Player.class, AABB.ofSize(foot.add(0, 2, 0), 10, 7, 10))) WarmthManager.add(one, 1);
                if (clock >= SHINES) next(Part.OUT);
            }
            case OUT -> {
                int k = (clock - 1) / 11;
                if (clock % 11 == 1 && k < all.size()) {
                    all.get(k).lit(false);
                    all.get(k).playSound(CoralLife.OUT.get(), 0.8F, 1);
                    level.sendParticles(ParticleTypes.SMOKE, all.get(k).getX(), all.get(k).getY() + 0.6, all.get(k).getZ(), 5, 0.4, 0.1, 0.4, 0.01);
                }
                if (k == all.size() + 1) next(Part.FOLD);
            }
            case FOLD -> {
                if (clock == 8) all.forEach(one -> one.place(ChandelierJelly.ALONE));
                if (clock >= ChandelierJelly.FOLD.ticks()) end(true);
            }
            default -> {}
        }
    }

    /** The lowest one, the ring as far as the neighbor, and the crown. */
    private int order(int k) { return k == 0 ? 1 : k == all.size() - 2 ? 0 : k + 1; }

    private void light(ServerLevel level, ChandelierJelly one) {
        one.lit(true);
        one.acts().start(ChandelierJelly.FLARE);
        one.playSound(CoralLife.LIGHT.get(), 0.9F, ChandelierJelly.pitch(tone(one)));
        level.sendParticles(ParticleTypes.WAX_ON, one.getX(), one.getY() + 0.6, one.getZ(), 6, 0.5, 0.3, 0.5, 0.2);
    }

    /** Is anybody poking anybody? */
    @Nullable ChandelierJelly late() { return all.isEmpty() ? null : dud(); }
}

package dev.frostbound.wild.cathedral;

import dev.frostbound.citadel.Advances;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A round window, and nobody to hold it. First it is decided where it is to hang and who gets which quarter; each of them flies to its own place, and whoever is there first waits there, wings beating. When all four are there, the
 * first three swing up into the plane, one after the other: click, click, click. The fourth one has it the wrong way round, and tries once more, harder. The three look at it. It turns. Click. And then the light comes through, falls on the snow in colors, and
 * the whole window goes round once.
 *
 * <p>If one of them is hurt, or does not come, it is no window, and they let it be.
 */
final class RoseWindow {
    enum Part { GATHER, ENTER, WRONG, SHINE, LEAVE }

    /** From the middle of the window to the middle of a moth, how much lower its feet are than its middle, and how high the middle hangs. */
    private static final double RADIUS = 9 / 16.0, FEET = 0.25, HIGH = 2.4;
    /** Half as wide as the room it needs. */
    private static final double HALF = 1.3;
    static final int NEXT = 14, CLICK = 15, AGAIN = 26, REST = 4800;
    private static final double WHOLE = 99;
    private static final int[] COLORS = {0x9C5552, 0xB0935A, 0x5B8A70, 0x7B6592};

    final List<RoseWindowMoth> moths = new ArrayList<>();
    private final Vec3 middle;
    private final float yaw;
    private final boolean[] there = new boolean[4];
    private final StainedLight light;
    private Part part = Part.GATHER;
    private int clock;
    private boolean over;

    private RoseWindow(Vec3 middle, float yaw) {
        this.middle = middle;
        this.yaw = yaw;
        light = new StainedLight(middle.add(ahead(yaw).scale(2)).subtract(0, HIGH - 0.2, 0), 2.3);
    }

    Part part() { return part; }
    Vec3 middle() { return middle; }
    float yaw() { return yaw; }
    StainedLight light() { return light; }

    private static Vec3 ahead(float yaw) { return Vec3.directionFromRotation(0, yaw); }

    /** 0 at the top, then the one to its own left, the one below, and the one to its right: who has it wrong comes from there. */
    Vec3 seat(int k) {
        Vec3 out = switch (k) {
            case 0 -> new Vec3(0, 1, 0);
            case 1 -> ahead(yaw - 90);
            case 2 -> new Vec3(0, -1, 0);
            default -> ahead(yaw + 90);
        };
        return middle.add(out.scale(RADIUS)).subtract(0, FEET, 0);
    }

    // ------------------------------------------------------------------------- where it hangs
    private record Place(Vec3 middle, float yaw, double worth) {}

    /** False, and nothing has happened, if there is no room for it or one of them cannot get there. */
    static boolean begin(ServerLevel level, List<RoseWindowMoth> moths, @Nullable Player sees) {
        Vec3 about = Vec3.ZERO;
        for (RoseWindowMoth one : moths) about = about.add(one.position().scale(0.25));
        List<Place> places = new ArrayList<>();
        BlockPos from = BlockPos.containing(about);
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            BlockPos ground = Footing.near(level, from.offset(dx, 0, dz), 3, 6, 3);
            if (ground == null) continue;
            Vec3 at = Vec3.atBottomCenterOf(ground).add(0, HIGH, 0);
            double far = sees == null ? 6 : Math.hypot(sees.getX() - at.x, sees.getZ() - at.z);
            if (far < 3.5 || far > 13) continue;
            float yaw = sees == null ? moths.getFirst().getYRot() : (float) (Mth.atan2(sees.getZ() - at.z, sees.getX() - at.x) * Mth.RAD_TO_DEG) - 90;
            double worth = -Math.abs(far - 6) - 0.4 * Math.hypot(dx, dz);
            for (int back = 1; back <= 4; back++) if (masonry(level.getBlockState(BlockPos.containing(at.subtract(ahead(yaw).scale(back)))))) worth += 3;      // it knows where a window belongs
            places.add(new Place(at, yaw, worth));
        }
        places.sort(Comparator.comparingDouble(p -> -p.worth));
        int tried = 0;
        for (Place p : places) {
            if (!roomy(level, p.middle)) continue;
            if (sees != null && !Footing.clear(level, sees.getEyePosition(), p.middle, sees)) continue;
            if (new RoseWindow(p.middle, p.yaw).gather(moths)) return true;
            if (++tried >= 4) return false;
        }
        return false;
    }

    private static boolean masonry(BlockState state) { return state.is(CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR) || state.is(CathedralBlocks.CARVED_GOTHIC_PILLAR) || state.is(CathedralBlocks.SOOT_BLACKENED_ASHLAR); }

    private static boolean roomy(ServerLevel level, Vec3 at) { return level.noBlockCollision(null, new AABB(at.x - HALF, at.y - HALF - 0.2, at.z - HALF, at.x + HALF, at.y + HALF, at.z + HALF)); }

    /** Has nobody built anything into it since? */
    boolean fits(ServerLevel level) { return roomy(level, middle); }

    /** Each takes the nearest place there still is, and all of them have to be able to get to theirs. */
    private boolean gather(List<RoseWindowMoth> all) {
        List<RoseWindowMoth> left = new ArrayList<>(all);
        for (int k = 0; k < 4; k++) {
            Vec3 seat = seat(k);
            RoseWindowMoth best = left.stream().min(Comparator.comparingDouble(one -> one.distanceToSqr(seat))).orElseThrow();
            left.remove(best);
            moths.add(best);
        }
        for (int k = 0; k < 4; k++) {
            RoseWindowMoth one = moths.get(k);
            int seat = k;
            if (one.errand().begin(seat(k), null, 0.9, 1.1, 300, () -> arrived(seat), () -> end(false))) {
                one.window = this;
                continue;
            }
            for (RoseWindowMoth other : moths) {
                other.errand().forget();
                other.getNavigation().stop();
                other.window = null;
            }
            over = true;
            return false;
        }
        return true;
    }

    private void arrived(int k) {
        if (over) return;
        there[k] = true;
        moths.get(k).acts().start(RoseWindowMoth.WAIT);
    }

    // ------------------------------------------------------------------------- the clock
    /** Asked by each of them, once a tick; the one at the top keeps the time. */
    void tick(ServerLevel level, RoseWindowMoth asks) {
        if (over) return;
        for (RoseWindowMoth one : moths) if (!one.isAlive() || one.isRemoved() || one.level() != level || one.window != this || one.isLeashed() || one.isPassenger() || part != Part.GATHER && !one.acts().busy()) {
            end(false);
            return;
        }
        int k = moths.indexOf(asks);
        if (there[k]) {
            asks.settle(seat(k), yaw);
            if (asks.acts().is(RoseWindowMoth.WAIT) && asks.acts().gone() > 300) asks.acts().start(RoseWindowMoth.WAIT);
        }
        if (k != 0) return;
        switch (part) {
            case GATHER -> {
                for (int i = 0; i < 4; i++) if (!there[i] || moths.get(i).position().distanceToSqr(seat(i)) > 0.0016 || Math.abs(Mth.wrapDegrees(moths.get(i).getYRot() - yaw)) > 2) return;
                next(Part.ENTER);
            }
            case ENTER -> {
                for (int i = 0; i < 3; i++) {
                    if (clock == i * NEXT) moths.get(i).acts().start(RoseWindowMoth.ENTER[i]);
                    if (clock == i * NEXT + CLICK) click(i, 0.9F + 0.12F * i);
                }
                if (clock++ >= 2 * NEXT + 26) next(Part.WRONG);
            }
            case WRONG -> {
                if (clock == 0) {
                    moths.get(3).acts().start(RoseWindowMoth.WRONG);
                    for (int i = 0; i < 3; i++) moths.get(i).acts().start(RoseWindowMoth.STARE[i]);
                }
                if (clock == CLICK || clock == AGAIN) moths.get(3).playSound(CathedralLife.WRONG.get(), 1, clock == AGAIN ? 0.9F : 1);
                if (clock == 69) click(3, 1.3F);
                if (clock++ >= 78) next(Part.SHINE);
            }
            case SHINE -> shine(level);
            case LEAVE -> {
                if (clock == 0) {
                    light.gone(level);
                    for (int i = 0; i < 4; i++) moths.get(i).acts().start(RoseWindowMoth.LEAVE[i]);
                    asks.playSound(CathedralLife.FLAP.get(), 1, 1);
                }
                if (clock++ >= 14) end(true);
            }
        }
    }

    private void next(Part to) {
        part = to;
        clock = 0;
    }

    private void click(int who, float pitch) { moths.get(who).playSound(CathedralLife.CLICK.get(), 1, pitch); }

    private void shine(ServerLevel level) {
        if (clock == 0) for (int i = 0; i < 4; i++) moths.get(i).acts().start(RoseWindowMoth.SHINE[i]);
        if (clock == 2) moths.getFirst().playSound(CathedralLife.SHINE.get(), 1.4F, 1);
        int[] chord = {0, 4, 7, 12};
        for (int i = 0; i < 4; i++) if (clock == 4 + 7 * i || clock == 84 + 7 * i) moths.get(i).playSound(CathedralLife.CHORD.get(), 0.9F, (float) Math.pow(2, (chord[i] - 5) / 12.0));
        if (clock == 6) for (ServerPlayer one : level.players()) if (one.distanceToSqr(middle) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "rose_window");
        if (clock >= 6 && clock < 132) {
            if (clock < 15 ? clock % 3 == 0 : clock < 126 && clock % 9 == 6) light.show(level, Math.clamp((clock - 14) / 27, 0, 4), clock < 15 ? 0.5 + 0.2 * (clock - 6) : WHOLE);     // from the middle; and then again and again: somebody may have come only now
            if (clock >= 126 && clock % 3 == 0) light.fade(level, 1.7 - 0.2 * (clock - 126));
            if (clock % 2 == 0) {
                int k = clock / 2 % 4;
                Vec3 p = middle.add(seat(k).subtract(middle).multiply(0.8, 0.8, 0.8)), down = light.middle().subtract(middle).scale(moths.getFirst().getRandom().nextDouble());
                level.sendParticles(new DustParticleOptions(COLORS[k], 0.7F), p.x + down.x, p.y + down.y, p.z + down.z, 1, 0.25, 0.25, 0.25, 0);
            }
        }
        if (clock++ >= 136) next(Part.LEAVE);
    }

    /** Whatever has happened: everybody is let go, and the snow is white again. */
    void end(boolean played) {
        if (over) return;
        over = true;
        for (RoseWindowMoth one : moths) {
            if (one.window != this) continue;
            one.window = null;
            one.errand().forget();
            if (one.acts().busy()) one.acts().stop();
            one.tired = one.level().getGameTime() + (played ? REST : 400);
            if (!(one.level() instanceof ServerLevel level)) continue;
            light.gone(level);
            int k = moths.indexOf(one);
            if (played && one.isAlive()) one.scatter(level, k == 0 ? ahead(yaw).reverse() : k == 2 ? ahead(yaw) : seat(k).subtract(middle));
        }
    }
}

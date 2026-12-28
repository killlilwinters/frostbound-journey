package dev.frostbound.wild.toybox;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Where the three on the string are. They are only drawn, so this is reckoned on the client alone. Each of them goes exactly the way its mother has gone, so none of them ever rolls through a tree she has gone round; and
 * it starts only when its string is taut.
 */
final class Ducklings {
    static final int MANY = 3;
    /** The distance from the one before, as in the model: see FIRST and NEXT in tools/mobs/wild/frozen_toybox_valley.py. */
    static final double FIRST = 17 / 16.0, NEXT = 12 / 16.0;
    private static final double GRAIN = 0.08, TOO_FAR = 4, APART = 0.8;
    private static final int LONGEST = 80;

    /** The way she has come, the newest point last, and how long it is up to each point. */
    private final List<Vec3> path = new ArrayList<>();
    private final List<Double> length = new ArrayList<>();
    private final double[] gone = new double[MANY];
    private final Vec3[] now = new Vec3[MANY], before = new Vec3[MANY];
    /** How far the wheels have rolled, and how much they are rolling. */
    private float rolled, rolledBefore, busy;

    void tick(PullAlongDuck duck) {
        Vec3 at = duck.position();
        if (path.isEmpty() || path.getLast().distanceToSqr(at) > TOO_FAR * TOO_FAR) begin(at, Vec3.directionFromRotation(0, duck.yBodyRot));
        double step = path.getLast().distanceTo(at);
        if (step > GRAIN) {
            path.add(at);
            length.add(length.getLast() + step);
            if (path.size() > LONGEST && length.get(1) < gone[MANY - 1]) {
                path.removeFirst();
                length.removeFirst();
            }
        }
        double whole = length.getLast();
        Vec3 leader = at;
        for (int k = 0; k < MANY; k++) {
            before[k] = now[k];
            double taut = k == 0 ? FIRST : NEXT;
            for (int n = 0; n < 40 && gone[k] < whole && flat(on(gone[k]), leader) > taut; n++) gone[k] = Math.min(whole, gone[k] + 0.04);
            now[k] = beside(on(gone[k]), at, duck.yBodyRot);
            if (before[k] == null) before[k] = now[k];
            leader = now[k];
        }
        double dx = at.x - duck.xo, dz = at.z - duck.zo;
        float moved = (float) Math.sqrt(dx * dx + dz * dz);
        rolledBefore = rolled;
        rolled += Math.min(1, moved);                                                                              // also while she brakes: no wheel stands still as long as its duck does not
        busy += ((moved > 0.01F ? 1 : 0) - busy) * 0.3F;
    }

    private void begin(Vec3 at, Vec3 ahead) {
        path.clear();
        length.clear();
        double whole = FIRST + (MANY - 1) * NEXT;
        for (double d = whole; d >= 0; d -= 0.25) {
            path.add(at.subtract(ahead.scale(d)));
            length.add(whole - d);
        }
        path.add(at);
        length.add(whole);
        for (int k = 0; k < MANY; k++) {
            gone[k] = whole - FIRST - k * NEXT;
            now[k] = before[k] = on(gone[k]);
        }
    }

    private static double flat(Vec3 a, Vec3 b) { return Math.sqrt(Mth.square(a.x - b.x) + Mth.square(a.z - b.z)); }

    private Vec3 on(double far) {
        for (int k = path.size() - 1; k > 0; k--) {
            double from = length.get(k - 1);
            if (far < from) continue;
            double long_ = length.get(k) - from;
            return path.get(k - 1).lerp(path.get(k), long_ < 1.0E-6 ? 1 : Math.min(1, (far - from) / long_));
        }
        return path.getFirst();
    }

    /** When she turns back she comes past them, and then they make a little room. */
    private static Vec3 beside(Vec3 one, Vec3 mother, float yaw) {
        double off = flat(one, mother);
        if (off >= APART) return one;
        Vec3 aside = off > 0.05 ? new Vec3(one.x - mother.x, 0, one.z - mother.z).scale(1 / off) : Vec3.directionFromRotation(0, yaw + 90);
        return one.add(aside.scale(APART - off));
    }

    // ------------------------------------------------------------------------- for the renderer
    boolean known() { return now[0] != null && before[0] != null; }

    Vec3 at(int k, float partial) { return before[k].lerp(now[k], partial); }

    float rolled(float partial) { return Mth.lerp(partial, rolledBefore, rolled); }

    float busy() { return busy; }
}

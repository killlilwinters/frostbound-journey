package dev.frostbound.wild.train;

import dev.frostbound.wild.Errand;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A scent does not lie in a straight line. It winds over the snow, and the dog goes after it with its nose down: slowly at first, slower where it bends. More than halfway it has lost it, stands there with one paw up and asks the
 * wind; then it knows, and is quicker. The whole way is looked at before it sets out, so it never winds into a tree.
 */
final class Scent extends Goal {
    /** From one point of the way to the next, and how far ahead of itself it goes for. */
    private static final double STEP = 0.25, AHEAD = 0.9;

    private final KegDog dog;
    private @Nullable List<Vec3> way;
    private int at, halt, gone, stuck;
    private boolean turned;
    private Vec3 last = Vec3.ZERO;
    private Runnable there = () -> {};

    Scent(KegDog dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Is there a winding way to it over open snow? If so it follows it, and then {@code there} happens. */
    boolean follow(ServerLevel level, Vec3 to, Runnable there) {
        double far = to.subtract(dog.position()).horizontalDistance();
        if (far < 4) return false;
        int side = dog.getRandom().nextBoolean() ? 1 : -1;
        for (double bend : new double[] {far * 0.24, -far * 0.24, far * 0.14, -far * 0.14}) {
            List<Vec3> found = lay(level, to, bend * side);
            if (found == null) continue;
            way = found;
            this.there = there;
            at = gone = stuck = 0;
            halt = found.size() * 3 / 4;
            turned = false;
            last = dog.position();
            return true;
        }
        return false;
    }

    private @Nullable List<Vec3> lay(ServerLevel level, Vec3 to, double bend) {
        Vec3 from = dog.position(), line = to.subtract(from).multiply(1, 0, 1), aside = line.normalize().yRot(Mth.HALF_PI);
        List<Vec3> all = new ArrayList<>();
        double y = from.y;
        int count = Mth.ceil(line.length() * 1.2 / STEP);
        for (int k = 1; k <= count; k++) {
            double u = (double) k / count;
            Vec3 p = from.add(line.scale(u)).add(aside.scale(bend * Math.sin(u * Math.PI * 2)));
            BlockPos feet = BlockPos.containing(p.x, y + 0.01, p.z);
            if (!KegDog.snow(level, feet)) feet = KegDog.snow(level, feet.above()) ? feet.above() : feet.below();
            if (k > 3 && !KegDog.snow(level, feet)) return null;                                                 // the first steps lead away from wherever it stood
            y = k > 3 ? feet.getY() : y;
            Vec3 here = new Vec3(p.x, y, p.z);
            if (k > 3 && !level.noBlockCollision(dog, dog.getDimensions(dog.getPose()).makeBoundingBox(here).deflate(0.05, 0, 0.05).move(0, 0.2, 0))) return null;
            all.add(here);
        }
        return all;
    }

    boolean on() { return way != null; }

    /** The point it stands at when it asks the wind has been passed. */
    boolean asked() { return halt < 0; }

    void lose() {
        way = null;
        if (dog.acts().is(KegDog.TRACK)) dog.acts().stop();
    }

    @Override public boolean canUse() { return way != null && !dog.acts().still(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        gone = 0;
        last = dog.position();
    }

    @Override
    public void stop() {
        dog.getNavigation().stop();
        if (way != null && !dog.acts().still()) lose();                                                        // frightened, or called away
    }

    @Override
    public void tick() {
        if (way == null) return;
        gone++;
        while (at < way.size() - 1 && way.get(at).subtract(dog.position()).horizontalDistance() < AHEAD) at++;
        Vec3 next = way.get(at);
        if (!turned) {                                                                                         // first it looks where the scent goes
            turned = Errand.turn(dog, next);
            gone = 0;
            return;
        }
        if (!dog.acts().busy()) dog.acts().start(KegDog.TRACK);
        if (halt >= 0 && at >= halt) {
            halt = -1;
            dog.acts().start(KegDog.WIND);
            return;
        }
        double left = (way.size() - 1 - at) * STEP + next.subtract(dog.position()).horizontalDistance();
        if (left < 0.4) {
            way = null;
            there.run();
            return;
        }
        if (gone % 20 == 19) {
            stuck = dog.position().distanceToSqr(last) < 0.04 ? stuck + 1 : 0;
            last = dog.position();
            if (stuck >= 2) {
                lose();
                return;
            }
        }
        double off = Math.abs(Mth.wrapDegrees(Mth.atan2(next.z - dog.getZ(), next.x - dog.getX()) * Mth.RAD_TO_DEG - 90 - dog.getYRot()));
        double toHalt = halt < 0 ? left : Math.min(left, (halt - at) * STEP + AHEAD);
        double quick = (asked() ? 0.98 : 0.8) * (1 - Math.min(0.3, off / 90));
        double speed = Math.min(quick, Math.min(0.45 + gone * 0.035, 0.42 + toHalt * 0.3));                          // it starts softly, and is slow again before it stands
        dog.getMoveControl().setWantedPosition(next.x, next.y, next.z, speed);
        Vec3 farther = way.get(Math.min(way.size() - 1, at + 4));
        dog.getLookControl().setLookAt(farther.x, dog.getEyeY(), farther.z, 12, 20);                                  // the head goes into the bend before the body does
    }
}

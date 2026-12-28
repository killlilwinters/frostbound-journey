package dev.frostbound.wild;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The way to where a scene is to be played. It is walked as every other way in the game, round trees and walls. The scene begins when the creature is there and never on the way. If there is no way it does not even set
 * out; if it takes too long, because somebody has put a fence there or stands in the way, it gives up, and there is no scene this time.
 */
public final class Errand extends Goal {
    private final PathfinderMob mob;
    private @Nullable Vec3 spot;
    private @Nullable Vec3 facing;
    private double near, speed;
    private int patience, stuck;
    private Vec3 last = Vec3.ZERO;
    private Runnable there = () -> {}, otherwise = () -> {};

    public Errand(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /**
     * @param spot where its feet are to be
     * @param facing what it looks at when it has arrived, or null
     * @param near how far from the spot is near enough; 0.7 is as exact as walking gets
     * @param patience after how many ticks it has had enough
     * @param there what happens when it has arrived: an act begins
     * @param otherwise what happens if it does not get there
     * @return false if there is no way, and then nothing happens at all
     */
    public boolean begin(Vec3 spot, @Nullable Vec3 facing, double near, double speed, int patience, Runnable there, Runnable otherwise) {
        if (mob.position().distanceToSqr(spot) > near * near) {
            Path way = way(spot);
            if (way == null) return false;
            mob.getNavigation().moveTo(way, speed);
        }
        this.spot = spot;
        this.facing = facing;
        this.near = near;
        this.speed = speed;
        this.patience = patience;
        this.there = there;
        this.otherwise = otherwise;
        stuck = 0;
        last = mob.position();
        return true;
    }

    /** The whole way, or null. An animal of the game looks no farther than sixteen blocks, and a wall makes that less: too short for anything that stands behind one. */
    private @Nullable Path way(Vec3 to) {
        PathNavigation legs = mob.getNavigation();
        legs.setMaxVisitedNodesMultiplier(2);
        Path way = legs.createPath(BlockPos.containing(to), 0, 32);
        legs.resetMaxVisitedNodesMultiplier();
        return way != null && way.canReach() ? way : null;
    }

    /** Is it on its way? */
    public boolean busy() { return spot != null; }

    /** It has changed its mind. */
    public void forget() { spot = null; }

    @Override public boolean canUse() { return spot != null; }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        if (spot != null) end(otherwise);                                                                       // frightened, or called away
    }

    @Override
    public void tick() {
        if (spot == null) return;
        double far = mob.position().distanceToSqr(spot);
        if (far <= near * near && Math.abs(mob.getY() - spot.y) < 1) {
            mob.getNavigation().stop();
            if (facing == null || turn(mob, facing)) end(there);                                               // first it looks where it has to look, then it begins
            return;
        }
        if (patience % 20 == 0) {
            stuck = mob.position().distanceToSqr(last) < 0.04 ? stuck + 1 : 0;
            last = mob.position();
        }
        if (--patience <= 0 || stuck >= 4) {
            mob.getNavigation().stop();
            end(otherwise);
            return;
        }
        if (mob.getNavigation().isDone()) {
            if (far < last()) mob.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, speed);                  // a path ends a little before its last block does
            else if (patience % 10 == 0) mob.getNavigation().moveTo(way(spot), speed);                           // none: it stands there until it has had enough
        }
    }

    /**
     * So near, squared, may a path end before its goal; the rest it walks straight. For the game a wide animal stands on several blocks at once and has arrived when their middle is less than half its own width away: that can be a good
     * two blocks from the spot. Nothing is in the way there, for it has room on all of them.
     */
    private double last() {
        double wide = mob.getBbWidth(), off = wide < 1 ? 0 : (int) (wide + 1) * 0.5 + wide / 2;
        return Math.max(2.6, 2 * off * off);
    }

    /**
     * A little farther round towards something, once a tick: quick at first and then slower, never at one go. Half a turn takes about a second.
     *
     * @return does it look there now?
     */
    public static boolean turn(PathfinderMob mob, Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - mob.getZ(), to.x - mob.getX()) * Mth.RAD_TO_DEG) - 90, off = Mth.wrapDegrees(yaw - mob.yBodyRot);
        boolean there = Math.abs(off) < 3;
        float now = there ? yaw : mob.yBodyRot + Math.clamp(off * 0.3F, -16, 16);
        mob.setYRot(now);
        mob.yBodyRot = mob.yHeadRot = now;
        return there;
    }

    private void end(Runnable how) {
        spot = null;
        how.run();
    }
}

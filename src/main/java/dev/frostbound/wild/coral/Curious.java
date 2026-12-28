package dev.frostbound.wild.coral;

import dev.frostbound.wild.Errand;
import dev.frostbound.wild.Performer;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * An animal has seen something shine in the ice. It comes nearer on its own legs, stops, comes nearer still, and puts its nose to it. Then the ground opens, and it runs, and running does not help. What comes out of the mouth again
 * has not come to harm, but it has something to say about it.
 *
 * <p>{@link TheLure} gives this to an ordinary animal of the game for as long as it lasts, and takes it away again afterward. Whoever watches learns how the trap works before they stand in it.
 */
final class Curious extends Goal {
    enum Part { COME, WONDER, NEARER, SNIFF, RUN, INSIDE, HUFF, LEAVE, OVER }

    /** From here it looks for a while before it dares to go on, and from here its nose gets at the thing. */
    private static final double WARY = 3.6, NOSE = 1.75;
    private static final int PATIENCE = 200;

    final PathfinderMob who;
    private final TheLure trap;
    private Part part = Part.COME;
    private int gone, landed;

    Curious(PathfinderMob who, TheLure trap) {
        this.who = who;
        this.trap = trap;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    Part part() { return part; }

    /** Does it still think that this is something nice? */
    boolean trusts() { return part.ordinal() < Part.RUN.ordinal(); }

    void turnTo(Part next) {
        part = next;
        gone = 0;
        who.getNavigation().stop();
    }

    @Override public boolean canUse() { return part != Part.OVER && who.isAlive() && !trap.isRemoved(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void stop() { who.getNavigation().stop(); }

    private double far() { return who.position().subtract(trap.position()).horizontalDistance(); }

    private void walk(Vec3 to, double speed) {
        if (gone % 10 == 1 || who.getNavigation().isDone()) who.getNavigation().moveTo(to.x, to.y, to.z, speed);
        who.getNavigation().setSpeedModifier(speed);
    }

    /** So far from the trap, on the side it is on. */
    private Vec3 at(double far) {
        Vec3 way = who.position().subtract(trap.position()).multiply(1, 0, 1);
        return trap.position().add(way.lengthSqr() < 0.01 ? new Vec3(far, 0, 0) : way.normalize().scale(far));
    }

    @Override
    public void tick() {
        gone++;
        Vec3 bait = trap.hangs();
        if (part != Part.INSIDE && who.hurtTime > 0 || trusts() && gone > PATIENCE) {                          // somebody has hit it, or it does not get there
            turnTo(Part.OVER);
            return;
        }
        switch (part) {
            case COME, NEARER -> {
                who.getLookControl().setLookAt(bait.x, bait.y, bait.z);
                double near = part == Part.COME ? WARY : NOSE;
                if (far() < near + 0.12) turnTo(part == Part.COME ? Part.WONDER : Part.SNIFF);
                else if (part == Part.COME) walk(trap.position(), 1 - 0.35 * Math.clamp(1 - (far() - WARY) / 2, 0, 1));             // slower and slower
                else who.getMoveControl().setWantedPosition(at(near).x, who.getY(), at(near).z, 0.6);
            }
            case WONDER -> {
                double side = gone < 9 ? 0 : gone < 18 ? 0.5 : -0.4;                                            // first with the one eye, then with the other
                Vec3 way = bait.subtract(who.position());
                who.getLookControl().setLookAt(bait.x - way.z * side, bait.y + 0.3, bait.z + way.x * side);
                if (gone > 28) turnTo(Part.NEARER);
            }
            case SNIFF -> {
                Errand.turn(who, bait);
                who.getLookControl().setLookAt(bait.x, bait.y - 0.35 * (gone / 5 % 2), bait.z, 30, 60);
                if (gone == 6) who.playAmbientSound();
                if (gone > 34) trap.spring(this);
            }
            case RUN -> {
                if (gone == 2 && who.onGround()) who.getJumpControl().jump();
                if (gone < 7) return;
                Vec3 off = at(far() + 6);
                who.getMoveControl().setWantedPosition(off.x, who.getY(), off.z, trap.breathes() ? 0.6 : 1.3);       // there is nothing in its head now but away
            }
            case INSIDE -> {}
            case HUFF -> {
                if (landed == 0 && (gone < 4 || !who.onGround())) return;
                landed++;
                if (landed < 12) return;
                boolean looks = Errand.turn(who, trap.position());
                who.getLookControl().setLookAt(trap.getX(), trap.getY() + 0.6, trap.getZ());
                if (looks && landed % 11 == 0 && who.onGround()) {
                    who.getJumpControl().jump();
                    who.playAmbientSound();
                }
                if (landed > 46) turnTo(Part.LEAVE);
            }
            case LEAVE -> {
                walk(at(far() + 5), 1.15);
                if (gone > 50) turnTo(Part.OVER);
            }
            case OVER -> {}
        }
    }

    /** Would this one come? Something of a size that fits, that belongs to nobody and has nothing else to do. */
    static boolean innocent(LivingEntity one) {
        return one instanceof Animal a && a.isAlive() && !a.isBaby() && a.onGround() && a.getBbWidth() <= 1 && !a.isLeashed() && !a.isPassenger() && !a.isVehicle() && !a.isInLove() && a.hurtTime == 0
            && !(a instanceof TamableAnimal pet && pet.isTame()) && !(a instanceof ChandelierJelly) && !(a instanceof Performer busy && busy.acts().busy()) && a.getNavigation() instanceof GroundPathNavigation;
    }
}

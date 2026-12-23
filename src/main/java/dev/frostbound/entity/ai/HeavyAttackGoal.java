package dev.frostbound.entity.ai;

import com.geckolib.animatable.GeoEntity;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * Melee for heavy fighters. Every move has a wind-up the players can read: the animation starts, the mob plants its
 * feet, and the blow only lands when the weapon does. Moves are picked at random by weight among those in range.
 */
public class HeavyAttackGoal<T extends PathfinderMob & GeoEntity> extends Goal {
    /** @param anim triggered on the mob's "action" controller; ranges are measured between the two hitboxes. */
    public record Move(String anim, int windup, int length, double minRange, double maxRange, int cooldown, int weight, Impact impact) {}

    @FunctionalInterface
    public interface Impact {
        void land(ServerLevel level, LivingEntity target);
    }

    private final T mob;
    private final double speed;
    private final List<Move> moves;
    private final int[] readyAt;
    private @Nullable Move current;
    private int timer;
    private int repath;
    private int rest;

    public HeavyAttackGoal(T mob, double speed, List<Move> moves) {
        this.mob = mob;
        this.speed = speed;
        this.moves = moves;
        this.readyAt = new int[moves.size()];
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target);
    }

    @Override
    public boolean canContinueToUse() {
        return current != null || canUse();
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        repath = 0;
        rest = 5;
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
        current = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (current != null) {
            timer++;
            if (target != null && timer < current.windup() - 3) {
                mob.getLookControl().setLookAt(target, 40.0F, 30.0F);
                mob.yBodyRot = mob.yHeadRot;
                mob.setYRot(mob.yHeadRot);
            }
            if (timer == current.windup() && target != null && mob.level() instanceof ServerLevel level) {
                current.impact().land(level, target);
            }
            if (timer >= current.length()) {
                current = null;
                rest = 6;
            }
            return;
        }
        if (target == null) return;

        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double gap = Math.sqrt(mob.distanceToSqr(target)) - (mob.getBbWidth() + target.getBbWidth()) / 2.0;
        if (--rest <= 0 && mob.getSensing().hasLineOfSight(target)) {
            Move next = pick(gap);
            if (next != null) {
                current = next;
                timer = 0;
                readyAt[moves.indexOf(next)] = mob.tickCount + next.cooldown();
                mob.getNavigation().stop();
                mob.triggerAnim("action", next.anim());
                begun(next, target);
                return;
            }
        }
        if (--repath <= 0) {
            repath = 6 + mob.getRandom().nextInt(6);
            if (gap > standoff()) mob.getNavigation().moveTo(target, speed);
            else if (standoff() > 1.0) mob.getNavigation().stop();
        }
    }

    /** How near the mob goes by itself, measured between the two hitboxes. */
    protected double standoff() {
        return 1.0;
    }

    /** Called as a move's wind-up starts: the place for a warning the players can see. */
    protected void begun(Move move, LivingEntity target) {}

    private @Nullable Move pick(double gap) {
        List<Move> usable = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < moves.size(); i++) {
            Move move = moves.get(i);
            if (gap >= move.minRange() && gap <= move.maxRange() && mob.tickCount >= readyAt[i]) {
                usable.add(move);
                total += move.weight();
            }
        }
        if (usable.isEmpty()) return null;
        int roll = mob.getRandom().nextInt(total);
        for (Move move : usable) {
            roll -= move.weight();
            if (roll < 0) return move;
        }
        return usable.getLast();
    }
}

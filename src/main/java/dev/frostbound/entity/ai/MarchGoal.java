package dev.frostbound.entity.ai;

import dev.frostbound.entity.mob.LegionMob;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** On the way to wherever the warband sends it, as long as there is nobody to fight. */
public class MarchGoal extends Goal {
    private final LegionMob mob;
    private int wait;

    public MarchGoal(LegionMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        BlockPos to = mob.orders();
        return to != null && mob.getTarget() == null && !to.closerToCenterThan(mob.position(), 3.0);
    }

    @Override
    public void start() { wait = 0; }

    @Override
    public void stop() { mob.getNavigation().stop(); }

    @Override
    public void tick() {
        BlockPos to = mob.orders();
        if (to == null || --wait > 0 && !mob.getNavigation().isDone()) return;
        wait = 12 + mob.getRandom().nextInt(10);
        Vec3 there = Vec3.atBottomCenterOf(to);
        if (mob.getNavigation().moveTo(there.x, there.y, there.z, 1.0) && !mob.getNavigation().isDone()) return;
        Vec3 near = DefaultRandomPos.getPosTowards(mob, 12, 6, there, Math.PI / 2);
        if (near != null) mob.getNavigation().moveTo(near.x, near.y, near.z, 1.0);
    }
}

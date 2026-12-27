package dev.frostbound.wild;

import java.util.EnumSet;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** Keeps a creature where it is while a {@code still} act lasts. */
public final class StandStill extends Goal {
    private final Mob mob;
    private final Performer performer;

    public <T extends Mob & Performer> StandStill(T mob) {
        this.mob = mob;
        this.performer = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override public boolean canUse() { return performer.acts() != null && performer.acts().still(); }

    @Override public void start() { mob.getNavigation().stop(); }
}

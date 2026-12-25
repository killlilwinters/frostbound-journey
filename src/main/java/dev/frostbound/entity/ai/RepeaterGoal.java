package dev.frostbound.entity.ai;

import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.entity.projectile.FrostBolt;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

/** Close to range, reload, then a three-bolt burst. Steps back when someone gets in its face. */
public class RepeaterGoal<T extends LegionMob & RepeaterGoal.Gunner> extends Goal {
    /** Whoever carries a Frost Repeater. */
    public interface Gunner {
        /** Told when the bow is being wound, and when that is done. */
        void reloading(boolean now);

        /** Whether it has the thing in its hands. */
        default boolean armed() { return true; }
    }

    private static final double RANGE = 16.0;
    private static final int RELOAD_TICKS = 28;
    private static final int BURST = 3;
    private static final int BOLT_GAP = 5;
    private final T mob;
    private int reload;
    private int burstTimer = -1;
    private int unseen;
    private int repath;

    public RepeaterGoal(T mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return mob.armed() && target != null && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        reload = 0;
        burstTimer = -1;
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.reloading(false);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || !(mob.level() instanceof ServerLevel level)) return;
        boolean sees = mob.getSensing().hasLineOfSight(target);
        unseen = sees ? 0 : unseen + 1;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double distance = mob.distanceTo(target);

        if (burstTimer >= 0) {
            mob.getNavigation().stop();
            if (burstTimer % BOLT_GAP == 0 && sees) fire(level, target);
            if (++burstTimer > BOLT_GAP * (BURST - 1)) {
                burstTimer = -1;
                reload = 0;
            }
            return;
        }

        // Footwork while reloading: advance when far or blind, give ground when rushed.
        if (--repath <= 0) {
            repath = 8;
            if (distance > RANGE || unseen > 10) {
                mob.getNavigation().moveTo(target, 1.05);
            } else if (distance < 6.0) {
                mob.getNavigation().moveTo(mob.getX() + (mob.getX() - target.getX()), mob.getY(), mob.getZ() + (mob.getZ() - target.getZ()), 1.15);
            } else {
                mob.getNavigation().stop();
            }
        }

        reload++;
        mob.reloading(reload < RELOAD_TICKS);
        if (reload == 8) mob.playSound(SoundEvents.CROSSBOW_LOADING_START.value(), 0.7F, 0.8F);
        if (reload == RELOAD_TICKS) mob.playSound(SoundEvents.CROSSBOW_LOADING_END.value(), 0.9F, 0.8F);
        if (reload >= RELOAD_TICKS + 10 && sees && distance <= RANGE + 4.0) burstTimer = 0;
    }

    private void fire(ServerLevel level, LivingEntity target) {
        FrostBolt bolt = new FrostBolt(level, mob, mob.getMainHandItem());
        double dx = target.getX() - mob.getX();
        double dy = target.getY(0.45) - bolt.getY();
        double dz = target.getZ() - mob.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        Projectile.spawnProjectileUsingShoot(bolt, level, ItemStack.EMPTY, dx, dy + flat * 0.06, dz, 2.4F,
            Math.max(1.0F, 9.0F - level.getDifficulty().getId() * 2.5F));
        mob.playSound(MobSounds.FROST_BOLT.get(), 1.0F, 0.9F + mob.getRandom().nextFloat() * 0.25F);
    }
}

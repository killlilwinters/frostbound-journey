package dev.frostbound.nether;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A pale spectre that weeps sleet and spits {@link SleetCharge}s. Otherwise a ghast: same health, same reach, same trick to beat it. */
public class FrostGhast extends Ghast {
    public FrostGhast(EntityType<? extends FrostGhast> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(5, new RandomFloatAroundGoal(this));
        goalSelector.addGoal(7, new GhastLookGoal(this));
        goalSelector.addGoal(7, new SpitGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, level) -> Math.abs(target.getY() - getY()) <= 4.0));
    }

    /** Other mobs leave ghasts alone, this one included. */
    @Override
    public boolean is(EntityType<?> type) {
        return type == EntityTypes.GHAST || super.is(type);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) return;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double ahead = 2.15, aside = random.nextBoolean() ? 0.95 : -0.95;         // sleet runs from both eyes
        if (random.nextInt(3) != 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getX() - Mth.sin(yaw) * ahead + Mth.cos(yaw) * aside, getY() + 1.9 + random.nextDouble() * 0.3,
                getZ() + Mth.cos(yaw) * ahead + Mth.sin(yaw) * aside, 0.0, -0.12, 0.0);
        }
        if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.WHITE_SMOKE, getRandomX(0.7), getY() + random.nextDouble() * 0.6, getRandomZ(0.7), 0.0, -0.02, 0.0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NetherSounds.voice("frost_ghast", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("frost_ghast", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("frost_ghast", "death");
    }

    /** Vanilla's timing: a cry at half a second, the shot at one second, two seconds of rest. */
    private static final class SpitGoal extends Goal {
        private final FrostGhast ghast;
        private int charge;

        SpitGoal(FrostGhast ghast) {
            this.ghast = ghast;
        }

        @Override
        public boolean canUse() {
            return ghast.getTarget() != null;
        }

        @Override
        public void start() {
            charge = 0;
        }

        @Override
        public void stop() {
            ghast.setCharging(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = ghast.getTarget();
            if (target == null) return;
            if (target.distanceToSqr(ghast) < 4096.0 && ghast.hasLineOfSight(target)) {
                charge++;
                if (charge == 10 && !ghast.isSilent()) ghast.level().levelEvent(null, 1015, ghast.blockPosition(), 0);
                if (charge == 20) {
                    if (!ghast.isSilent()) ghast.level().levelEvent(null, 1016, ghast.blockPosition(), 0);
                    Vec3 mouth = new Vec3(ghast.getX(), ghast.getY(0.5) + 0.5, ghast.getZ()).add(ghast.getViewVector(1.0F).multiply(4.0, 0.0, 4.0));
                    SleetCharge.launch(ghast, mouth, new Vec3(target.getX(), target.getY(0.5), target.getZ()).subtract(mouth), 0.1);
                    charge = -40;
                }
            } else if (charge > 0) {
                charge--;
            }
            ghast.setCharging(charge > 10);
        }
    }
}

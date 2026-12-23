package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.MobSounds;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Tallow Mimic: sits beside a pool of wax with its arms drawn in, three candles burning on its head, until somebody comes to pick them. Whoever it hits sticks fast for a moment. */
public class TallowMimic extends LegionMob {
    private static final EntityDataAccessor<Boolean> LURKING = SynchedEntityData.defineId(TallowMimic.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation LURK = looping("misc.lurk"), WALK = looping("move.walk");
    private static final double WAKES_AT = 3.6;
    private int calm = 200;

    public TallowMimic(EntityType<? extends TallowMimic> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.ARMOR, 3.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 14.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LURKING, true);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new SitGoal());
    }

    @Override
    protected void addIdleGoals() {}

    public boolean isLurking() {
        return entityData.get(LURKING);
    }

    @Override
    protected boolean notices(LivingEntity target) {
        return !isLurking() || distanceToSqr(target) < WAKES_AT * WAKES_AT;
    }

    @Override
    protected double rallyRadius() {
        return 6.0;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null && isLurking()) wake();
    }

    private void wake() {
        entityData.set(LURKING, false);
        calm = 0;
        SoundEvent slurp = MobSounds.voice(this, "ambient");
        if (slurp != null) playSound(slurp, 1.4F, 0.8F);
        if (level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.DRIPPING_HONEY, getX(), getY(0.7), getZ(), 14, 0.5, 0.3, 0.5, 0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isLurking()) wake();
        calm = 0;
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        calm = getTarget() == null ? calm + 1 : 0;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("action", "swing");
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity victim) victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2), this);
        return hurt;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isLurking() ? null : super.getAmbientSound();
    }

    @Override
    public boolean isPushable() {
        return !isLurking() && super.isPushable();
    }

    @Override
    protected RawAnimation loop() {
        return isLurking() ? LURK : walkAnimation.speed() > 0.08F ? WALK : IDLE;
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing"));
    }

    private class SitGoal extends Goal {
        SitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && calm > 100 && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && isLurking();
        }

        @Override
        public void start() {
            getNavigation().stop();
            entityData.set(LURKING, true);
        }
    }
}

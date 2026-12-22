package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Undead Ice Man: a petrified soldier of the labyrinth. In the dark it slumps against the wall, silent and still, until
 * someone comes within a few steps; then it lunges.
 */
public class UndeadIceman extends LegionMob {
    private static final EntityDataAccessor<Boolean> LURKING = SynchedEntityData.defineId(UndeadIceman.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation HUNT = looping("move.hunt");
    private static final RawAnimation LURK = looping("misc.lurk");
    private static final double WAKE_DISTANCE = 7.0;

    private int calmTicks = 60;

    public UndeadIceman(EntityType<? extends UndeadIceman> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 30.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.ATTACK_DAMAGE, 3.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(LURKING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.38F));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new LurkGoal());
    }

    public boolean isLurking() {
        return entityData.get(LURKING);
    }

    @Override
    protected boolean notices(LivingEntity target) {
        return !isLurking() || distanceToSqr(target) < WAKE_DISTANCE * WAKE_DISTANCE && !target.isDiscrete()
            || distanceToSqr(target) < 6.0;
    }

    @Override
    protected double rallyRadius() {
        return 9.0;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null && isLurking()) {
            entityData.set(LURKING, false);
            calmTicks = 0;
            SoundEvent wake = MobSounds.voice(this, "ambient");
            if (wake != null) playSound(wake, 1.3F, 0.7F);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        calmTicks = getTarget() == null ? calmTicks + 1 : 0;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        entityData.set(LURKING, false);
        calmTicks = 0;
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isLurking() ? null : super.getAmbientSound();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("action", "swing");
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity victim && getRandom().nextFloat() < 0.5F) ChilledEffect.apply(victim, 4, 0, this);
        return hurt;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        float roll = random.nextFloat();
        if (roll < 0.35F) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        else if (roll < 0.55F) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    protected RawAnimation loop() {
        return isLurking() ? LURK : isAggressive() ? HUNT : IDLE;
    }

    @Override
    public boolean armsBusy() {
        return isLurking() || isAggressive();
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing"));
    }

    /** Stand slumped and motionless in the dark while nothing is happening. */
    private class LurkGoal extends Goal {
        LurkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && calmTicks > 80 && onGround() && level().getMaxLocalRawBrightness(blockPosition()) <= 9;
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

        @Override
        public void stop() {
            entityData.set(LURKING, false);
        }
    }
}

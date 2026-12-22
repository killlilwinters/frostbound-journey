package dev.frostbound.nether;

import java.util.EnumSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * The frozen Nether's signature menace. It hovers and circles like a vanilla blaze and is no tougher, but every {@link FlashBolt} of its
 * volleys that gets past a shield freezes its victim in place (spec section 11). A cloud of cold light gathers before it fires.
 */
public class IceBlaze extends Monster {
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(IceBlaze.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions WISP = new DustParticleOptions(0x5FC8E6, 1.0F);
    private float hoverAbove = 0.5F;
    private int nextHover;

    public IceBlaze(EntityType<? extends IceBlaze> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, -1.0F);
        setPathfindingMalus(PathType.LAVA, 8.0F);
        setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
        setPathfindingMalus(PathType.FIRE, 0.0F);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.MOVEMENT_SPEED, 0.23F).add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(4, new VolleyGoal(this));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CHARGED, false);
    }

    /** True while a volley is on its way. */
    public boolean isCharged() {
        return entityData.get(CHARGED);
    }

    @Override
    public void aiStep() {
        if (!onGround() && getDeltaMovement().y < 0.0) setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
        if (level().isClientSide()) mist();
        super.aiStep();
    }

    private void mist() {
        if (random.nextInt(60) == 0 && !isSilent()) {
            level().playLocalSound(getX(), getY() + 0.5, getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1.0F, 0.6F + random.nextFloat() * 0.5F, false);
        }
        level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, -0.03, 0.0);
        for (int i = isCharged() ? 5 : 1; i > 0; i--) {
            level().addParticle(WISP, getRandomX(0.45), getY() + random.nextDouble() * 1.2, getRandomZ(0.45), 0.0, 0.0, 0.0);
        }
        if (random.nextInt(isCharged() ? 2 : 5) == 0) {                          // a cold flame on the crown
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.25), getY() + 1.95, getRandomZ(0.25), 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (--nextHover <= 0) {
            nextHover = 100;
            hoverAbove = (float) random.triangle(0.5, 6.891);
        }
        LivingEntity target = getTarget();
        if (target != null && target.getEyeY() > getEyeY() + hoverAbove && canAttack(target)) {
            addDeltaMovement(0.0, (0.3F - getDeltaMovement().y) * 0.3F, 0.0);
            needsSync = true;
        }
        super.customServerAiStep(level);
    }

    @Override
    public float getLightLevelDependentMagicValue() {
        return 1.0F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NetherSounds.voice("ice_blaze", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("ice_blaze", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("ice_blaze", "death");
    }

    /** Vanilla's blaze rhythm: three seconds of gathering cold, three quick bolts, five seconds of peace. */
    private static final class VolleyGoal extends Goal {
        private final IceBlaze blaze;
        private int step;
        private int cooldown;
        private int unseen;

        VolleyGoal(IceBlaze blaze) {
            this.blaze = blaze;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = blaze.getTarget();
            return target != null && target.isAlive() && blaze.canAttack(target);
        }

        @Override
        public void start() {
            step = 0;
        }

        @Override
        public void stop() {
            blaze.entityData.set(CHARGED, false);
            unseen = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            cooldown--;
            LivingEntity target = blaze.getTarget();
            if (target == null) return;
            boolean seen = blaze.getSensing().hasLineOfSight(target);
            unseen = seen ? 0 : unseen + 1;
            double distance = blaze.distanceToSqr(target);
            double range = blaze.getAttributeValue(Attributes.FOLLOW_RANGE);
            if (distance < 4.0) {
                if (!seen) return;
                if (cooldown <= 0) {
                    cooldown = 20;
                    blaze.doHurtTarget(getServerLevel(blaze), target);
                }
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            } else if (distance < range * range && seen) {
                if (cooldown <= 0) nextStep(target, distance);
                blaze.getLookControl().setLookAt(target, 10.0F, 10.0F);
            } else if (unseen < 5) {
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            }
        }

        private void nextStep(LivingEntity target, double distance) {
            step++;
            if (step == 1) {
                cooldown = 60;
                blaze.entityData.set(CHARGED, true);
                return;
            }
            if (step <= 4) {
                cooldown = 6;
            } else {
                cooldown = 100;
                step = 0;
                blaze.entityData.set(CHARGED, false);
                return;
            }
            double spread = 2.297 * Math.sqrt(Math.sqrt(distance)) * 0.35;
            Vec3 aim = new Vec3(blaze.random.triangle(target.getX() - blaze.getX(), spread), target.getY(0.5) - blaze.getY(0.5) - 0.5,
                blaze.random.triangle(target.getZ() - blaze.getZ(), spread));
            blaze.level().addFreshEntity(new FlashBolt(blaze, aim));
            blaze.playSound(NetherSounds.ICE_BLAZE_SHOOT.get(), 2.0F, 0.95F + blaze.random.nextFloat() * 0.15F);
        }
    }
}

package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.survival.WarmthManager;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Frost Wraith: a silent, ragged spirit that floats over fences. A hit makes it phase out for a moment; its shriek
 * snuffs campfires and candles, darkens the victims' sight and tears the warmth out of them.
 */
public class FrostWraith extends LegionMob {
    private static final EntityDataAccessor<Boolean> PHASED = SynchedEntityData.defineId(FrostWraith.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = looping("move.fly");
    private static final int PHASE_TICKS = 14;
    private static final int PHASE_COOLDOWN = 60;
    private static final double SHRIEK_RADIUS = 10.0;

    private int phaseTimer;
    private int nextPhase;

    public FrostWraith(EntityType<? extends FrostWraith> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        xpReward = 8;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 22.0)
            .add(Attributes.FLYING_SPEED, 0.55)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setRequiredPathLength(48.0F);
        return navigation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(PHASED, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new ShriekGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
    }

    @Override
    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
    }

    public boolean isPhased() {
        return entityData.get(PHASED);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level) {
            if (phaseTimer > 0 && --phaseTimer == 0) entityData.set(PHASED, false);
            if (tickCount % 12 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.4), getZ(), 1, 0.25, 0.4, 0.25, 0.01);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isPhased() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.6), getZ(), 8, 0.3, 0.5, 0.3, 0.05);
            return false;
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive() && tickCount >= nextPhase) {
            phaseTimer = PHASE_TICKS;
            nextPhase = tickCount + PHASE_COOLDOWN;
            entityData.set(PHASED, true);
            // Slip aside, away from whoever struck.
            Vec3 look = getLookAngle();
            double side = getRandom().nextBoolean() ? 1.0 : -1.0;
            addDeltaMovement(new Vec3(-look.z * side * 0.7, 0.18, look.x * side * 0.7));
            needsSync = true;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.6), getZ(), 24, 0.4, 0.7, 0.4, 0.06);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("action", "swing");
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity victim) {
            ChilledEffect.apply(victim, 4, 0, this);
            if (victim instanceof Player player) WarmthManager.add(player, -6.0F);
        }
        return hurt;
    }

    private void shriek(ServerLevel level) {
        playSound(MobSounds.WRAITH_SHRIEK.get(), 1.6F, 0.95F + getRandom().nextFloat() * 0.1F);
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * 1.2, getY(0.7), getZ() + Math.sin(a) * 1.2, 0,
                Math.cos(a), 0.05, Math.sin(a), 0.6);
        }
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(SHRIEK_RADIUS),
            p -> !p.isCreative() && !p.isSpectator())) {
            float strength = 1.0F - 0.5F * (float) (distanceTo(player) / SHRIEK_RADIUS);
            WarmthManager.add(player, -18.0F * Math.max(0.3F, strength));
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0), this);
            ChilledEffect.apply(player, 6, 0, this);
        }
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) snuffFlames(level);
    }

    /** Campfires and candles go out. They can be relit; torches and lanterns are left alone. */
    private void snuffFlames(ServerLevel level) {
        BlockPos centre = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-7, -4, -7), centre.offset(7, 3, 7))) {
            BlockState state = level.getBlockState(pos);
            boolean flame = state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof CandleBlock;
            if (flame && state.getValue(BlockStateProperties.LIT)) {
                level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, false));
                level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.HOSTILE, 0.5F, 1.4F);
            }
        }
    }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected RawAnimation loop() {
        return walkAnimation.speed() > 0.25F || isAggressive() ? FLY : IDLE;
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing")).triggerableAnim("shriek", once("attack.shriek"));
    }

    private class ShriekGoal extends Goal {
        private static final int WINDUP = 9;
        private static final int LENGTH = 22;
        private int timer;
        private int readyAt = 60;

        ShriekGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return tickCount >= readyAt && target != null && target.isAlive() && distanceToSqr(target) < 64.0
                && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return timer < LENGTH;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            timer = 0;
            getNavigation().stop();
            triggerAnim("action", "shriek");
        }

        @Override
        public void stop() {
            readyAt = tickCount + 200 + getRandom().nextInt(80);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) getLookControl().setLookAt(target, 30.0F, 30.0F);
            setDeltaMovement(getDeltaMovement().scale(0.7));
            if (++timer == WINDUP && level() instanceof ServerLevel level) shriek(level);
        }
    }
}

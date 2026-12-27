package dev.frostbound.raid;

import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.effect.ChilledEffect;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The beast that walks in front when the Legion marches on a village: what the ravager is to the pillagers. It paws the ground, lowers its horns and runs in a straight line. Whoever steps aside in time
 * lets it run into a wall, and then it does not know for a while where it is.
 */
public class Rimehorn extends LegionMob {
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Rimehorn.class, EntityDataSerializers.BYTE);
    private static final RawAnimation CHARGE = looping("move.charge"), DAZED = looping("misc.stunned");
    static final byte CALM = 0, CHARGING = 1, STUNNED = 2;
    private static final float BUTT = 11.0F, RAM = 14.0F;

    private int stunned, bellow;

    public Rimehorn(EntityType<? extends Rimehorn> type, Level level) {
        super(type, level);
        xpReward = 25;
        setPathfindingMalus(PathType.LEAVES, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 125.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.ATTACK_DAMAGE, BUTT)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(MOOD, CALM);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(3, new HeavyAttackGoal<>(this, 1.15, List.of(
            new HeavyAttackGoal.Move("butt", 6, 14, 0.0, 1.5, 0, 6, this::butt),
            new HeavyAttackGoal.Move("roar", 8, 26, 0.0, 3.5, 320, 3, (level, target) -> push(level)))));
    }

    byte mood() { return entityData.get(MOOD); }

    // ------------------------------------------------------------------------------------------------------ its horns
    private void butt(ServerLevel level, LivingEntity target) {
        playSound(SoundEvents.RAVAGER_ATTACK, 1.2F, 0.75F);
        HeavyAttacks.sweep(level, this, 1.9, 110.0F, BUTT, 1.3, v -> {
            v.addDeltaMovement(new Vec3(0.0, 0.32, 0.0));
            v.needsSync = true;
            ChilledEffect.apply(v, 3, 0, this);
        });
    }

    /** Everybody round it is thrown back by its voice alone. */
    private void push(ServerLevel level) {
        playSound(MobSounds.RIMEHORN_BELLOW.get(), 3.0F, 0.95F + getRandom().nextFloat() * 0.1F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.5, 1.5, 4.5), this::worthIt)) {
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
            away = away.scale(1.1 / Math.max(0.6, away.length()));
            e.addDeltaMovement(new Vec3(away.x, 0.25, away.z));
            e.needsSync = true;
            ChilledEffect.apply(e, 4, 0, this);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.6), getZ(), 60, 1.6, 0.6, 1.6, 0.25);
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.4), getZ(), 24, 1.4, 0.4, 1.4, 0.12);
    }

    private boolean worthIt(LivingEntity e) {
        return e != this && e.isAlive() && canAttack(e) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e) && (e == getTarget() || e instanceof Player || e instanceof AbstractVillager || e instanceof IronGolem);
    }

    // ------------------------------------------------------------------------------------------------------ when it hits something harder
    void stun(int ticks) {
        if (!(level() instanceof ServerLevel) || stunned > 0) return;
        stunned = ticks;
        entityData.set(MOOD, STUNNED);
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        playSound(SoundEvents.RAVAGER_STUNNED, 1.4F, 0.75F);
    }

    @Override
    protected boolean isImmobile() { return super.isImmobile() || mood() == STUNNED; }

    @Override
    protected void blockedByItem(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked) {
        if (mood() == CHARGING || getRandom().nextFloat() < 0.35F) stun(50);
        Vec3 away = defender.position().subtract(position()).multiply(1, 0, 1).normalize();
        defender.addDeltaMovement(new Vec3(away.x * 1.1, 0.2, away.z * 1.1));
        defender.needsSync = true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, stunned > 0 ? damage * 1.5F : damage);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (stunned > 0) {
            Vec3 head = HeavyAttacks.inFrontOf(this, 1.6).add(0, 2.0, 0);
            if (stunned % 4 == 0) level.sendParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 3, 0.35, 0.15, 0.35, 0.02);
            if (--stunned == 0) {
                entityData.set(MOOD, CALM);
                triggerAnim("action", "roar");
                bellow = 8;
            }
        }
        if (bellow > 0 && --bellow == 0) push(level);
        if (horizontalCollision && EventHooks.canEntityGrief(level, this)) trample(level);
    }

    /** Leaves, crops and drifts do not stop it. Walls do. */
    private void trample(ServerLevel level) {
        var box = getBoundingBox().inflate(0.3, 0.0, 0.3);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY + 0.1), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)))
            if (level.getBlockState(pos).is(RaidModule.TRAMPLED)) level.destroyBlock(pos, false, this);
    }

    // ------------------------------------------------------------------------------------------------------ the charge
    private class ChargeGoal extends Goal {
        private static final int PAW = 24, RUN = 34;
        private final Set<Entity> struck = new HashSet<>();
        private int timer, readyAt = 60;
        private Vec3 way = Vec3.ZERO;
        private boolean done;

        ChargeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || tickCount < readyAt || !onGround() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target)) return false;
            double far = distanceTo(target);
            return far > 6 && far < 20 && Math.abs(target.getY() - getY()) < 3 && getSensing().hasLineOfSight(target) && getRandom().nextInt(reducedTickDelay(24)) == 0;
        }

        @Override
        public boolean canContinueToUse() { return !done && timer < PAW + RUN && stunned == 0; }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = 0;
            done = false;
            struck.clear();
            getNavigation().stop();
            triggerAnim("action", "paw");
            playSound(SoundEvents.RAVAGER_AMBIENT, 2.0F, 0.6F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            timer++;
            if (!(level() instanceof ServerLevel level)) return;
            if (timer < PAW) {
                if (target != null && timer < PAW - 5) {                                                             // the last moment belongs to whoever has to jump aside
                    getLookControl().setLookAt(target, 40.0F, 30.0F);
                    way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                    turn();
                }
                if (timer % 5 == 0) {
                    HeavyAttacks.crackGround(level, HeavyAttacks.inFrontOf(Rimehorn.this, 0.8), 1);
                    playSound(SoundEvents.RAVAGER_STEP, 0.8F, 0.6F);
                }
                return;
            }
            if (timer == PAW) {
                if (way.lengthSqr() < 0.5) done = true;
                entityData.set(MOOD, CHARGING);
                playSound(MobSounds.RIMEHORN_BELLOW.get(), 1.8F, 1.25F);
            }
            turn();
            double pace = timer < PAW + 4 ? 0.35 : 0.58;
            setDeltaMovement(way.x * pace, getDeltaMovement().y, way.z * pace);
            if (timer % 4 == 0 && onGround()) {
                playSound(SoundEvents.RAVAGER_STEP, 1.2F, 0.7F);
                level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 6, 0.8, 0.1, 0.8, 0.02);
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.45, 0.1, 0.45), Rimehorn.this::worthIt)) {
                if (!struck.add(e)) continue;
                DamageSource source = level.damageSources().mobAttack(Rimehorn.this);
                if (e.hurtServer(level, source, RAM)) {
                    e.knockback(1.9, -way.x, -way.z, source, RAM);
                    e.addDeltaMovement(new Vec3(0.0, 0.3, 0.0));
                    e.needsSync = true;
                    ChilledEffect.apply(e, 4, 0, Rimehorn.this);
                }
            }
            if (horizontalCollision && timer > PAW + 3 && wall(level)) {
                HeavyAttacks.crackGround(level, HeavyAttacks.inFrontOf(Rimehorn.this, 1.4), 2);
                playSound(MobSounds.GROUND_SLAM.get(), 1.4F, 1.1F);
                stun(70);
                done = true;
            }
        }

        /** Whether there is really something ahead at the height of its head. A step up is no wall. */
        private boolean wall(ServerLevel level) {
            for (int side = -1; side <= 1; side++) {
                BlockPos at = BlockPos.containing(getX() + way.x * 1.6 - way.z * side * 0.8, getY() + 1.4, getZ() + way.z * 1.6 + way.x * side * 0.8);
                BlockState s = level.getBlockState(at);
                if (!s.getCollisionShape(level, at).isEmpty() && !s.is(RaidModule.TRAMPLED)) return true;
            }
            return false;
        }

        private void turn() {
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }

        @Override
        public void stop() {
            readyAt = tickCount + 160 + getRandom().nextInt(80);
            if (mood() == CHARGING) entityData.set(MOOD, CALM);
        }
    }

    // ------------------------------------------------------------------------------------------------------ looks and sounds
    @Override
    public int getMaxHeadYRot() { return 40; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.RAVAGER_STEP, 0.4F, 0.75F); }

    @Override
    protected RawAnimation loop() {
        return switch (mood()) {
            case CHARGING -> CHARGE;
            case STUNNED -> DAZED;
            default -> IDLE;
        };
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("butt", once("attack.butt")).triggerableAnim("paw", once("attack.paw")).triggerableAnim("roar", once("attack.roar"));
    }
}

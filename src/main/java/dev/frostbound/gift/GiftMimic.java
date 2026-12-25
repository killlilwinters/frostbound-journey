package dev.frostbound.gift;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.LegionMob;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Gift Mimic: a present that has been lying in the snow for too long. It sits still, square to the world like any block, and one can stand on it. When somebody comes to open it the lid lifts by itself,
 * and there are icicles where the paper should be. What it swallowed before falls out of it at the end.
 */
public class GiftMimic extends LegionMob {
    private static final EntityDataAccessor<Boolean> LURKING = SynchedEntityData.defineId(GiftMimic.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> WRAP = SynchedEntityData.defineId(GiftMimic.class, EntityDataSerializers.INT);
    private static final RawAnimation LURK = looping("misc.lurk"), WALK = looping("move.walk");
    private static final double WAKES_AT = 2.4;
    private int calm = 200;

    public GiftMimic(EntityType<? extends GiftMimic> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.ARMOR, 4.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.FOLLOW_RANGE, 18.0);
    }

    /** By itself it turns up in the open at night, and never two of them near each other. */
    static boolean maySettle(EntityType<? extends GiftMimic> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (reason == EntitySpawnReason.NATURAL && (random.nextInt(3) != 0 || !level.getEntitiesOfClass(GiftMimic.class, new AABB(pos).inflate(64)).isEmpty())) return false;
        return Monster.checkSurfaceMonstersSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LURKING, true);
        data.define(WRAP, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.42F));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new SitGoal());
    }

    @Override
    protected void addIdleGoals() {}

    public GiftTier wrap() { return GiftTier.values()[Math.clamp(entityData.get(WRAP), 0, GiftTier.values().length - 1)]; }

    public GiftMimic wrap(GiftTier tier) {
        entityData.set(WRAP, tier.ordinal());
        return this;
    }

    public boolean isLurking() { return entityData.get(LURKING); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group);
        float roll = getRandom().nextFloat();
        wrap(roll < 0.4F ? GiftTier.RED : roll < 0.75F ? GiftTier.GREEN : roll < 0.95F ? GiftTier.BLUE : GiftTier.GOLD);
        settle();
        return data;
    }

    // ------------------------------------------------------------------------------------------------- a present among others
    /** Square to the world and in the middle of its block. */
    private void settle() {
        float yaw = Mth.floor(getYRot() / 90F + 0.5F) * 90F;
        snapTo(Mth.floor(getX()) + 0.5, getY(), Mth.floor(getZ()) + 0.5, yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        yBodyRotO = yHeadRotO = yaw;
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected boolean notices(LivingEntity target) { return !isLurking() || distanceToSqr(target) < WAKES_AT * WAKES_AT; }

    @Override
    protected double rallyRadius() { return 0; }

    /** Whoever calls the others together does not wake this one: it waits for somebody who comes near enough. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && isLurking() && distanceToSqr(target) >= WAKES_AT * WAKES_AT) return;
        super.setTarget(target);
        if (getTarget() != null && isLurking()) wake();
    }

    void wake() {
        entityData.set(LURKING, false);
        calm = 0;
        triggerAnim("action", "open");
        SoundEvent growl = MobSounds.voice(this, "ambient");
        if (growl != null) playSound(growl, 1.4F, 0.8F);
        SoundEvents.WOOL.breakSound().ifPresent(tear -> playSound(tear.value(), 1.0F, 0.7F));
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.9), getZ(), 18, 0.4, 0.2, 0.4, 0.05);
            level.sendParticles(new DustParticleOptions(wrap().rgb, 1.0F), getX(), getY(0.8), getZ(), 14, 0.5, 0.2, 0.5, 0);
        }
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
        triggerAnim("action", "bite");
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            playSound(SoundEvents.EVOKER_FANGS_ATTACK, 0.7F, 1.3F);
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, target.getTicksFrozen() + 60));
        }
        return hurt;
    }

    /** It gives back what it ate. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        super.dropAllDeathLoot(level, source);
        if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player player)) return;
        Unwrapping u = new Unwrapping(level, blockPosition(), player, wrap());
        u.paper();
        u.loot(wrap().lootTable("good"), 1);
    }

    // ------------------------------------------------------------------------------------------------- as solid as a block
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) { return isLurking() && isAlive(); }

    @Override
    public boolean isPushable() { return !isLurking() && super.isPushable(); }

    @Override
    protected void pushEntities() { if (!isLurking()) super.pushEntities(); }

    @Override
    protected @Nullable SoundEvent getAmbientSound() { return isLurking() ? null : super.getAmbientSound(); }

    // ------------------------------------------------------------------------------------------------- memory and movement
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("wrap", entityData.get(WRAP));
        output.putBoolean("lurking", isLurking());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(WRAP, input.getIntOr("wrap", 0));
        entityData.set(LURKING, input.getBooleanOr("lurking", true));
    }

    @Override
    protected RawAnimation loop() { return isLurking() ? LURK : walkAnimation.speed() > 0.08F ? WALK : IDLE; }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("bite", once("attack.bite")).triggerableAnim("open", once("misc.open"));
    }

    private class SitGoal extends Goal {
        SitGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return getTarget() == null && calm > 120 && onGround(); }

        @Override public boolean canContinueToUse() { return getTarget() == null && isLurking(); }

        @Override
        public void start() {
            getNavigation().stop();
            settle();
            entityData.set(LURKING, true);
        }
    }
}

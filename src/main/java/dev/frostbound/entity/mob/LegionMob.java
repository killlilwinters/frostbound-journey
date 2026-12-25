package dev.frostbound.entity.mob;

import dev.frostbound.keeper.IceBound;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.citadel.WorkshopFolk;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.MobTags;
import dev.frostbound.entity.ai.MarchGoal;
import dev.frostbound.keeper.KeeperModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Common ground for the Frost Legion Alliance (spec section 9): GeckoLib animation, one side in every fight, pack
 * tactics (a member that finds prey calls its neighbours), immunity to cold and a weakness to fire. After Santa is
 * rescued the ones left wandering the open Overworld crumble to snow.
 */
public abstract class LegionMob extends Monster implements GeoEntity {
    protected static final RawAnimation IDLE = looping("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int nextRally;
    private @Nullable BlockPos orders;
    private int ordersUntil;

    protected LegionMob(EntityType<? extends LegionMob> type, Level level) {
        super(type, level);
    }

    // ------------------------------------------------------------------------------------------------------------ AI
    /** Goals every member shares; subclasses add their own way of fighting. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new MarchGoal(this));
        goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 0.9));                     // whoever belongs to a camp goes back to it
        addIdleGoals();
        targetSelector.addGoal(1, new HurtByTargetGoal(this, LegionMob.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (t, l) -> notices(t)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, true, false, (t, l) -> notices(t)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, 10, true, false, (t, l) -> notices(t)));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, SnowGolem.class, 10, true, false, (t, l) -> notices(t)));
    }

    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Where a warband sends it. The order has to be repeated, or it is forgotten after a few seconds. */
    public void march(@Nullable BlockPos to) {
        orders = to;
        ordersUntil = tickCount + 100;
    }

    public @Nullable BlockPos orders() {
        return tickCount < ordersUntil ? orders : null;
    }

    /** Whether this mob is alert enough to pick a fight with someone it can see. */
    protected boolean notices(LivingEntity target) {
        return !target.getItemBySlot(EquipmentSlot.HEAD).is(KeeperModule.MITRE.get()) || distanceToSqr(target) < 49.0;
    }

    /** How far this mob's battle cry carries when it finds prey; 0 for loners. */
    protected double rallyRadius() {
        return 14.0;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean fresh = target != null && getTarget() == null;
        super.setTarget(target);
        if (fresh && getTarget() != null && !level().isClientSide() && tickCount >= nextRally && rallyRadius() > 0.0) {
            nextRally = tickCount + 100;
            rally(target, rallyRadius());
        }
    }

    /** Point idle Legion members nearby at the same target. They do not pass the call on, so a fortress stays asleep. */
    public int rally(LivingEntity target, double radius) {
        int answered = 0;
        for (LegionMob mob : level().getEntitiesOfClass(LegionMob.class, getBoundingBox().inflate(radius, 8.0, radius),
            m -> m != this && m.isAlive() && m.getTarget() == null && m.canAttack(target))) {
            mob.nextRally = mob.tickCount + 100;
            mob.setTarget(target);
            answered++;
        }
        return answered;
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return super.considersEntityAsAlly(other) || other.is(MobTags.FROST_LEGION);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !target.is(MobTags.FROST_LEGION) && !(target instanceof WorkshopFolk) && super.canAttack(target);
    }

    // ------------------------------------------------------------------------------------------------------ elements
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, source.is(DamageTypeTags.IS_FIRE) ? damage * 1.5F : damage);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 100 == 50 && level.dimension() == Level.OVERWORLD && !isPersistenceRequired() && !hasCustomName()
            && level.canSeeSky(blockPosition()) && FrostboundWorldData.get(level.getServer()).isSantaRescued()) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 30, 0.3, 0.6, 0.3, 0.05);
            level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 12, 0.2, 0.5, 0.2, 0.02);
            discard();
        }
    }

    // -------------------------------------------------------------------------------------------------------- voices
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return MobSounds.voice(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        SoundEvent own = MobSounds.voice(this, "hurt");
        return own == null ? super.getHurtSound(source) : own;
    }

    @Override
    protected SoundEvent getDeathSound() {
        SoundEvent own = MobSounds.voice(this, "death");
        return own == null ? super.getDeathSound() : own;
    }

    // ----------------------------------------------------------------------------------------------------- animation
    /** The looping animation for the mob's current state. Runs on the client: read synced data only. */
    protected RawAnimation loop() {
        return IDLE;
    }

    /** One-shot animations started from the server with {@code triggerAnim("action", name)}. */
    protected abstract void addActions(AnimationController<LegionMob> action);

    /** True while the looping animation poses the arms, so the walk cycle must leave them alone. */
    public boolean armsBusy() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<LegionMob>("loop", 5, test -> IceBound.holds(this) ? PlayState.STOP : test.setAndContinue(loop())));
        AnimationController<LegionMob> action = new AnimationController<>("action", 2, test -> PlayState.STOP);
        addActions(action);
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    protected static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(name);
    }

    protected static RawAnimation looping(String name) {
        return RawAnimation.begin().thenLoop(name);
    }
}

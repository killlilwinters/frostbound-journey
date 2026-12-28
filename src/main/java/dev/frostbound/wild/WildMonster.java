package dev.frostbound.wild;

import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the frost has made of a land. It has one attack that nobody else has: {@link #perform}, tried whenever {@link #ready} says so and {@link #rest} is over.
 *
 * <p>{@link #repertoire} and {@link #registerGoals} are called while the object is still being made: before the fields of the class that extends this one have their values. Constants are fine.
 */
public abstract class WildMonster extends Monster implements Performer {
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WildMonster.class, EntityDataSerializers.INT);
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    /** A shorter rest than this is a step of its attack and none. */
    private static final int LONG = 80;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Acts acts = new Acts(this, ACT, repertoire());
    /** Made while the object is: it must not get a value here. */
    private Errand errand;
    private int restLeft = 40;

    protected WildMonster(EntityType<? extends WildMonster> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    /** Not every fight begins with the same thing. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance how, EntitySpawnReason why, @Nullable SpawnGroupData group) {
        restLeft = 20 + random.nextInt(180);
        return super.finalizeSpawn(level, how, why, group);
    }

    /** Every act it knows, always in the same order. */
    protected abstract Act[] repertoire();

    /** How long it needs between two of its special attacks, in ticks. Twice as long for those who can strike with their bare hands as well: they do that most of the time, and the special one stays special. */
    protected int rest() { return 140 + random.nextInt(60); }

    /** Is this the moment? Not too close, not too far, and in sight. */
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 9 && far < 144 && hasLineOfSight(target);
    }

    @Override public final Acts acts() { return acts; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
    }

    /** 0 swim, 1 walk to where an act begins and stand still for it, 8 stroll, 9 and 10 look about. How it gets at people between its attacks (a MeleeAttackGoal, keeping its distance, circling) is for each one to say: 2 to 7. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandStill(this));
        goalSelector.addGoal(1, errand = new Errand(this));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Walks to where its attack begins (behind somebody, onto a ledge) and starts it there and only there. False if there is no way. After five seconds it lets it be. */
    protected boolean goThen(Vec3 spot, @Nullable Vec3 facing, double speed, Runnable there) { return errand.begin(spot, facing, 0.7, speed, 100, there, this::letItBe); }

    public final Errand errand() { return errand; }

    /** It did not get there, or something its attack takes is gone. */
    protected void letItBe() {}

    /** Whoever stands still for an attack needs something to stand on. What else it takes is for each one to add. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return !act.still() || isNoGravity() || fallDistance < 1.5; }

    @Override public void brokenOff(ServerLevel level, Act act) { letItBe(); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) acts.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        acts.tick();
        if (acts.busy() || errand.busy()) return;
        LivingEntity target = getTarget();
        if (target != null && atArmsLength(target) && goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof MeleeAttackGoal)) getNavigation().stop();
        if (restLeft > 0) restLeft--;
        else if (target != null && target.isAlive() && ready(target) && perform(level)) {
            int rest = rest();
            restLeft = rest >= LONG && goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof MeleeAttackGoal) ? rest * 2 : rest;
        }
    }

    /** Near enough to strike. The game would have it walk on until it stands in its victim, and most of these are broader than what they bump with: one would look out of the inside of a coat. */
    private boolean atArmsLength(LivingEntity target) {
        double near = (getBbWidth() + target.getBbWidth()) / 2 + 0.5;
        return target.position().subtract(position()).horizontalDistanceSqr() < near * near;
    }

    @Override public boolean canFreeze() { return false; }

    @Override public boolean canAttack(LivingEntity target) { return !Blows.ownSide(target) && super.canAttack(target); }

    @Override protected @Nullable SoundEvent getAmbientSound() { return acts.busy() ? null : Wild.voice(this, "ambient"); }
    @Override protected @Nullable SoundEvent getHurtSound(DamageSource source) { return Wild.voice(this, "hurt"); }
    @Override protected @Nullable SoundEvent getDeathSound() { return Wild.voice(this, "death"); }

    /** What it does when it does nothing in particular. */
    protected RawAnimation loop() { return IDLE; }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { acts.controller(controllers, this::loop); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

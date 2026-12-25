package dev.frostbound.cotton;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.citadel.CitadelSounds;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.registry.ModEffects;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What Old Dizzy spun on the night when it got frost instead of sugar. It carries its spindle behind it like the body of a spider. After dark it hangs in the crowns of the orchard, head down, and lets itself
 * down on its thread behind whoever walks below. It bites cold, and what it spits holds one fast until it melts.
 */
public class RimeWeaver extends Spider implements GeoEntity {
    private static final EntityDataAccessor<Boolean> HANGING = SynchedEntityData.defineId(RimeWeaver.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), HANG = RawAnimation.begin().thenLoop("misc.hang"), BITE = RawAnimation.begin().thenPlay("attack.bite"),
        SPIT = RawAnimation.begin().thenPlay("attack.spit");
    /** How far to the side somebody may pass under it, and how long its thread is. */
    private static final double SIDE = 4.5;
    private static final int THREAD = 14;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int spitIn = 60;
    private boolean falling;

    public RimeWeaver(EntityType<? extends RimeWeaver> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(HANGING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Hang());
        goalSelector.addGoal(2, new Spit());
        super.registerGoals();
    }

    // ------------------------------------------------------------------------- up in the crown
    public boolean isHanging() { return entityData.get(HANGING); }

    void hang(boolean on) {
        entityData.set(HANGING, on);
        setNoGravity(on);
        if (on) setDeltaMovement(Vec3.ZERO);
    }

    private static boolean holds(LevelReader level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof CottonCandyBlock || s.is(BlockTags.LEAVES);
    }

    /** Looks for a crown close by with room under it for eight legs, and hangs there. The crowns are lumpy, so sometimes it needs a little more thread. */
    boolean climb(LevelReader level) {
        BlockPos foot = blockPosition();
        Vec3 before = position();
        for (int go = 0; go < 48; go++) {
            BlockPos.MutableBlockPos p = foot.offset(go == 0 ? 0 : random.nextInt(11) - 5, 0, go == 0 ? 0 : random.nextInt(11) - 5).mutable();
            for (int k = 1; k < THREAD; k++) {
                if (level.getBlockState(p.move(0, 1, 0)).getCollisionShape(level, p).isEmpty()) continue;
                if (k < 5 || !holds(level, p)) break;
                for (double thread = 0.6; thread < 2.8; thread += 0.7) {
                    double y = p.getY() - getBbHeight() - thread;
                    if (y < foot.getY() + 3) break;
                    snapTo(p.getX() + 0.5, y, p.getZ() + 0.5, getYRot(), 0);
                    if (!level.noCollision(this)) continue;
                    hang(true);
                    return true;
                }
                break;
            }
        }
        snapTo(before.x, before.y, before.z, getYRot(), 0);
        return false;
    }

    /** Those that come into being under a tree climb it before anybody sees them. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) climb(level);
        // no rider: it would hang upside down with it
        return group == null ? new SpiderEffectsGroupData() : group;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (spitIn > 0) spitIn--;
        if (falling && onGround()) falling = false;
    }

    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return !falling && super.causeFallDamage(distance, by, source); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isHanging()) drop();
        return super.hurtServer(level, source, amount);
    }

    private void drop() {
        hang(false);
        falling = true;
        playSound(MobSounds.voice(this, "ambient"), 1.0F, 1.5F);
    }

    /** Waits, and comes down on its thread. Everything else has to wait as well. */
    private final class Hang extends Goal {
        private boolean coming;
        private int slack;

        Hang() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return isHanging(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { coming = false; }

        @Override
        public void tick() {
            Level level = level();
            getNavigation().stop();
            if (!coming) {
                setDeltaMovement(Vec3.ZERO);
                if (tickCount % 5 != 0) return;
                if (!level.isDarkOutside() && level.canSeeSky(blockPosition().above(6)) || !anchored()) {
                    drop();
                    return;
                }
                Player prey = level.getNearestPlayer(getX(), getY(), getZ(), 24, p -> p instanceof Player one && !one.isCreative() && !one.isSpectator() && below(one));
                if (prey == null) return;
                coming = true;
                slack = 0;
                setTarget(prey);
                playSound(CitadelSounds.vanilla("block.chain.step"), 0.35F, 1.9F);
                return;
            }
            LivingEntity prey = getTarget();
            slack++;
            boolean reached = onGround() || !level.getBlockState(blockPosition().below()).getCollisionShape(level, blockPosition().below()).isEmpty();
            if (reached || prey == null || !prey.isAlive() || getY() < prey.getY() + 0.8 || slack > 70) {
                drop();
                return;
            }
            Vec3 aside = new Vec3(prey.getX() - getX(), 0, prey.getZ() - getZ());
            setDeltaMovement(aside.lengthSqr() > 0.05 ? aside.normalize().scale(0.05).add(0, -0.24, 0) : new Vec3(0, -0.24, 0));                      // it swings a little on its thread
        }

        private boolean anchored() {
            for (int k = 0; k < 6; k++) if (holds(level(), blockPosition().above(k))) return true;
            return false;
        }

        private boolean below(Player p) {
            double dx = p.getX() - getX(), dz = p.getZ() - getZ();
            return p.getY() < getY() - 1 && p.getY() > getY() - THREAD && dx * dx + dz * dz < SIDE * SIDE && hasLineOfSight(p);
        }
    }

    // ------------------------------------------------------------------------- teeth and thread
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("act", "bite");
        if (!super.doHurtTarget(level, target)) return false;
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(ModEffects.CHILLED, 100), this);
            living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze() + 40, living.getTicksFrozen() + 60));
        }
        return true;
    }

    /** Throws a line at somebody's feet. */
    private final class Spit extends Goal {
        private int left;
        private @Nullable BlockPos at;

        Spit() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            LivingEntity prey = getTarget();
            if (spitIn > 0 || isHanging() || prey == null || !prey.isAlive() || !onGround()) return false;
            double far = distanceToSqr(prey);
            return far > 9 && far < 144 && hasLineOfSight(prey);
        }

        @Override public boolean canContinueToUse() { return left > 0 && getTarget() != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            left = 14;
            at = null;
            getNavigation().stop();
            triggerAnim("act", "spit");
            playSound(MobSounds.voice(RimeWeaver.this, "ambient"), 1.0F, 1.7F);
        }

        @Override public void stop() { spitIn = 110 + random.nextInt(70); }

        @Override
        public void tick() {
            LivingEntity prey = getTarget();
            if (prey == null || !(level() instanceof ServerLevel level)) return;
            getLookControl().setLookAt(prey, 30, 30);
            left--;
            if (left == 7) at = prey.blockPosition();                                                                       // whoever keeps moving is not there any more when it lands
            if (left != 3 || at == null) return;
            Vec3 from = getEyePosition(), to = Vec3.atCenterOf(at), way = to.subtract(from);
            BlockParticleOption thread = new BlockParticleOption(ParticleTypes.BLOCK, Cotton.SPUN_ICE.get().defaultBlockState());
            for (double d = 0.5; d < way.length(); d += 0.4) {
                Vec3 p = from.add(way.normalize().scale(d));
                level.sendParticles(d % 0.8 < 0.4 ? thread : ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
            }
            level.playSound(null, at, CitadelSounds.vanilla("block.glass.hit"), getSoundSource(), 0.9F, 1.6F);
            if (level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty()) level.setBlockAndUpdate(at, Cotton.SPUN_ICE.get().defaultBlockState().setValue(SpunIceBlock.THROWN, true));
            if (prey.blockPosition().closerThan(at, 1.1)) prey.addEffect(new MobEffectInstance(ModEffects.CHILLED, 80), RimeWeaver.this);
        }
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override public boolean canFreeze() { return false; }

    @Override public void makeStuckInBlock(BlockState state, Vec3 slower) { if (!state.is(Cotton.SPUN_ICE)) super.makeStuckInBlock(state, slower); }

    @Override protected @Nullable SoundEvent getAmbientSound() { return isHanging() ? null : MobSounds.voice(this, "ambient"); }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return MobSounds.voice(this, "hurt"); }

    @Override protected SoundEvent getDeathSound() { return MobSounds.voice(this, "death"); }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(CitadelSounds.vanilla("block.packed_ice.step"), 0.18F, 1.8F); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("hanging", isHanging());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        hang(input.getBooleanOr("hanging", false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RimeWeaver>("loop", 5, test -> test.setAndContinue(isHanging() ? HANG : IDLE)));
        controllers.add(new AnimationController<RimeWeaver>("act", 2, test -> PlayState.STOP).triggerableAnim("bite", BITE).triggerableAnim("spit", SPIT));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

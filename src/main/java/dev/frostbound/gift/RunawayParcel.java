package dev.frostbound.gift;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.MobSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A parcel with other plans. Whoever lays a hand on it may open it, and there is nothing bad in it. If nobody does it is over the hills in less than a minute. */
public class RunawayParcel extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> WRAP = SynchedEntityData.defineId(RunawayParcel.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), RUN = RawAnimation.begin().thenLoop("move.walk");
    static final int PATIENCE = 900;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int left = PATIENCE;

    public RunawayParcel(EntityType<? extends RunawayParcel> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(WRAP, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 14.0F, 1.15, 1.3, p -> !p.isSpectator()));
        goalSelector.addGoal(2, new PanicGoal(this, 1.3));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0, 10));
    }

    public GiftTier wrap() { return GiftTier.values()[Math.clamp(entityData.get(WRAP), 0, GiftTier.values().length - 1)]; }

    public RunawayParcel wrap(GiftTier tier) {
        entityData.set(WRAP, tier.ordinal());
        return this;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 5 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.004) {
            level.sendParticles(new DustParticleOptions(wrap().rgb, 0.7F), getX(), getY(0.4), getZ(), 2, 0.2, 0.2, 0.2, 0);
            if (tickCount % 20 == 0) playSound(MobSounds.SLEIGH_BELLS.get(), 0.35F, 1.7F);
        }
        if (--left > 0) return;
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 14, 0.3, 0.3, 0.3, 0.03);
        playSound(SoundEvents.CHICKEN_EGG, 1, 0.8F);
        Player near = level.getNearestPlayer(this, 40);
        if (near != null) near.sendOverlayMessage(Unwrapping.text("runaway.gone"));
        discard();
    }

    /** Caught. */
    private void unwrap(ServerLevel level, Player player) {
        if (isRemoved()) return;
        BlockPos at = blockPosition();
        discard();
        playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.6F);
        LuckyGifts.open(level, at, player, wrap(), true);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level() instanceof ServerLevel level) unwrap(level, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() instanceof Player player && !player.isSpectator()) {
            unwrap(level, player);
            return true;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override public boolean canFreeze() { return false; }

    @Override public boolean removeWhenFarAway(double distSqr) { return true; }

    @Override protected @Nullable SoundEvent getAmbientSound() { return null; }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.CHICKEN_EGG; }

    @Override protected SoundEvent getDeathSound() { return SoundEvents.CHICKEN_EGG; }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { SoundEvents.SNOW.stepSound().ifPresent(step -> playSound(step.value(), 0.25F, 1.6F)); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("wrap", entityData.get(WRAP));
        output.putInt("left", left);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(WRAP, input.getIntOr("wrap", 0));
        left = input.getIntOr("left", PATIENCE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RunawayParcel>("loop", 3, test -> test.setAndContinue(walkAnimation.speed() > 0.05F ? RUN : IDLE)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

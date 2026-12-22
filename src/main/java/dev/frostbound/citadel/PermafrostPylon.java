package dev.frostbound.citadel;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.registry.ModEffects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One of the three hovering shards that feed the Frost King's shield. Hearthfire melts it twice as fast. */
public class PermafrostPylon extends Mob implements GeoEntity {
    private static final EntityDataAccessor<Optional<BlockPos>> FEEDS = SynchedEntityData.defineId(PermafrostPylon.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public PermafrostPylon(EntityType<? extends PermafrostPylon> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        setPersistenceRequired();
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Ties the pylon to the king's place and makes it as tough as his challengers are many. */
    void feed(BlockPos king, int headCount) {
        entityData.set(FEEDS, Optional.of(king.immutable()));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0 + (headCount - 1) * 30.0);
        setHealth(getMaxHealth());
    }

    /** Where its beam ends, for the renderer. */
    public @Nullable Vec3 feeds() {
        return entityData.get(FEEDS).map(pos -> Vec3.atBottomCenterOf(pos).add(0.0, 1.9, 0.0)).orElse(null);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FEEDS, Optional.empty());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        entityData.get(FEEDS).ifPresent(king -> output.store("Feeds", BlockPos.CODEC, king));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(FEEDS, input.read("Feeds", BlockPos.CODEC));
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel level) {
            // Left over from a fight that never ended.
            if (tickCount % 100 == 0 && level.getEntitiesOfClass(FrostKing.class, getBoundingBox().inflate(80.0), k -> k.mood() == FrostKing.Mood.SHIELDED).isEmpty()) discard();
        } else if (getRandom().nextInt(3) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0.0, -0.02, 0.0);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FREEZING) || source.getEntity() instanceof FrostKing) return false;
        if (source.getEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.HEARTHFIRE)) {
            damage *= 2.0F;
            level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 14, 0.4, 0.7, 0.4, 0.04);
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), getX(), getY(0.5), getZ(), 12, 0.4, 0.7, 0.4, 0.1);
        }
        return hurt;
    }

    @Override
    protected void tickDeath() {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), getX(), getY(0.5), getZ(), 120, 0.6, 1.0, 0.6, 0.3);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 60, 0.8, 1.0, 0.8, 0.15);
        level.playSound(null, blockPosition(), CitadelSounds.PYLON_SHATTERS.get(), getSoundSource(), 4.0F, 1.0F);
        remove(RemovalReason.KILLED);
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return SoundEvents.BEACON_AMBIENT; }
    @Override public int getAmbientSoundInterval() { return 60; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return CitadelSounds.vanilla("block.glass.hit"); }
    @Override protected @Nullable SoundEvent getDeathSound() { return null; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity entity) {}
    @Override public boolean removeWhenFarAway(double distSqr) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PermafrostPylon>("loop", 0, test -> test.setAndContinue(IDLE)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

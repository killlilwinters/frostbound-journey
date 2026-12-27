package dev.frostbound.wild.ornament;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bauble nobody is in at the moment. It lies there until a hermit gets into it, or somebody breaks it for its glass. */
public class HermitBauble extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(HermitBauble.class, EntityDataSerializers.INT);
    private static final RawAnimation ROCK = RawAnimation.begin().thenPlayAndHold("misc.rock");
    /** As long as a thing somebody has dropped. */
    private static final int STAYS = 6000;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int age;

    public HermitBauble(EntityType<? extends HermitBauble> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(COLOR, 0); }

    public Bauble color() { return Bauble.of(entityData.get(COLOR)); }

    void color(Bauble color) { entityData.set(COLOR, color.ordinal()); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        if (!onGround()) {
            setDeltaMovement(getDeltaMovement().multiply(0.9, 0.98, 0.9).add(0, -0.04, 0));
            move(MoverType.SELF, getDeltaMovement());
        } else if (tickCount % 10 == 0) move(MoverType.SELF, new net.minecraft.world.phys.Vec3(0, -0.04, 0));         // is the ground still there?
        if (++age > STAYS || getY() < level().getMinY() - 16) discard();
    }

    @Override public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || source.getEntity() == null) return false;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, color().glass().defaultBlockState()), getX(), getY() + 0.4, getZ(), 24, 0.2, 0.2, 0.2, 0.1);
        playSound(dev.frostbound.citadel.CitadelSounds.vanilla("block.glass.break"), 0.8F, 1.2F);
        spawnAtLocation(level, color().glass());
        discard();
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        color(Bauble.of(input.getIntOr("color", 0)));
        age = input.getIntOr("age", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("color", entityData.get(COLOR));
        output.putInt("age", age);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<HermitBauble>("rock", 0, test -> test.setAndContinue(ROCK))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

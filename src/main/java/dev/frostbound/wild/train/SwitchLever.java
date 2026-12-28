package dev.frostbound.wild.train;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The lever of the points, where the {@link TheSwitchman} has planted it. A hand, a blow or an arrow throws it, and then the train takes the other way. Only once: it is frozen too. He throws it there out of his hand, and
 * when he has no more use for it, it comes back to him. */
public class SwitchLever extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> THROWN = SynchedEntityData.defineId(SwitchLever.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation STANDS = RawAnimation.begin().thenLoop("misc.idle"), OVER = RawAnimation.begin().thenPlayAndHold("misc.thrown");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TheSwitchman man;
    private int age, flies;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private boolean home;
    static final int FLIGHT = 6, BACK = 8;

    public SwitchLever(EntityType<? extends SwitchLever> type, Level level) { super(type, level); }

    static SwitchLever plant(ServerLevel level, TheSwitchman man, Vec3 hand, Vec3 at) {
        SwitchLever one = new SwitchLever(TrainLife.SWITCH_LEVER.get(), level);
        one.man = man;
        one.setPos(hand);
        one.from = hand;
        one.to = at;
        one.flies = FLIGHT;
        one.setYRot(man.yBodyRot);
        level.addFreshEntity(one);
        return one;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(THROWN, false); }

    /** On firm ground, or still in the air on its way there? */
    boolean stands(Level level) { return flies > 0 || IceTrack.firm(level, blockPosition()); }

    boolean thrown() { return entityData.get(THROWN); }

    /** Into the hand it came from, and there it is his again. */
    void comeBack() {
        home = true;
        from = position();
        flies = BACK;
    }

    boolean pull(@Nullable Entity by) {
        if (flies > 0 || thrown() || man == null || !(level() instanceof ServerLevel level) || by instanceof TheSwitchman) return false;
        entityData.set(THROWN, true);
        playSound(TrainLife.THROWN.get(), 1.2F, 1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 16, 0.2, 0.6, 0.2, 0.05);
        man.thrown(by instanceof LivingEntity one ? one : null);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        return pull(player) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return pull(source.getEntity()); }

    @Override
    public void tick() {
        super.tick();
        if (flies > 0 && level() instanceof ServerLevel level && man != null && man.isAlive() && !man.isRemoved()) {
            flies--;
            double t = 1 - flies / (double) (home ? BACK : FLIGHT);
            setPos(from.lerp(home ? man.hand() : to, t).add(0, Math.sin(t * Math.PI) * (home ? 0.6 : 0.9), 0));
            if (flies > 0) return;
            if (home) discard();
            else {
                playSound(TrainLife.PLANT.get(), 1.2F, 1);
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.2, getZ(), 20, 0.4, 0.1, 0.4, 0.05);
            }
            return;
        }
        if (level() instanceof ServerLevel level && (man == null || !man.isAlive() || man.isRemoved() || man.level() != level || !man.owns(this) || ++age > 500)) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 16, 0.2, 0.6, 0.2, 0.02);
            discard();
        }
    }

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public boolean isPickable() { return true; }
    @Override public boolean isAttackable() { return true; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<SwitchLever>("lever", 0, test -> test.setAndContinue(thrown() ? OVER : STANDS))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

package dev.frostbound.wild.gingerbread;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A head, an arm or a leg of a {@link StaleMan}, on its way to the others. One can stamp on it, or hit it. */
public class StaleCrumb extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(StaleCrumb.class, EntityDataSerializers.INT);
    /** Each shows one kind of piece and hides the others. */
    private static final RawAnimation HEAD = RawAnimation.begin().thenLoop("misc.head"), ARM = RawAnimation.begin().thenLoop("misc.arm"), LEG = RawAnimation.begin().thenLoop("misc.leg");
    private static final double SPEED = 0.33, HURRY = 0.42;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable StaleMan whose;
    private boolean mirrored;
    private int age;

    public StaleCrumb(EntityType<? extends StaleCrumb> type, Level level) { super(type, level); }

    StaleCrumb(ServerLevel level, StaleMan whose, int part) {
        this(GingerbreadLife.STALE_CRUMB.get(), level);
        this.whose = whose;
        entityData.set(PART, part);
        mirrored = part % 2 == 1;
        setPos(whose.position().add(0, 0.1, 0));
        setYRot(whose.getYRot());
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(PART, 0); }

    public int part() { return entityData.get(PART); }

    @Nullable StaleMan whose() { return whose; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (whose == null || !whose.isAlive() || whose.isRemoved() || ++age > 200) {
            fallApart(null);
            return;
        }
        Player foot = age > 3 ? StaleMan.stamping(this) : null;                                                    // they have to get out from under each other first
        if (foot != null) {
            fallApart(damageSources().playerAttack(foot));
            return;
        }
        boolean home = whose.collects();
        Vec3 goal = home ? whose.position() : whose.follow(3 + (StaleMan.LEG_L - part()) * 2, mirrored);                    // the legs are the first to go, and the head comes last
        if (!whose.clear(position(), goal)) {                                                                     // where the largest piece has got through there is a way
            mirrored = false;
            goal = whose.wayFrom(position());
        }
        Vec3 to = goal.subtract(position());
        double far = to.horizontalDistance();
        if (home && far < 0.3 && Math.abs(to.y) < 1.5) {
            whose.joins();
            discard();                                                                                            // it is part of him again
            return;
        }
        Vec3 step = far < 0.05 ? Vec3.ZERO : to.multiply(1, 0, 1).scale(Math.min(far > 2.5 || home ? HURRY : SPEED, far) / far);
        move(MoverType.SELF, step.add(0, -0.3, 0));
        if (far > 0.05) setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90);
    }

    /** @param by who has done it, or null if it has only been left behind */
    void fallApart(@Nullable DamageSource by) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        level.sendParticles(StaleMan.crumbs(), getX(), getY() + 0.15, getZ(), by == null ? 5 : 16, 0.18, 0.08, 0.18, 0.05);
        if (by != null) playSound(GingerbreadLife.CRUNCH.get(), 1.0F, 0.9F + random.nextFloat() * 0.3F);
        discard();
        if (whose != null && whose.isAlive() && !whose.isRemoved()) whose.lose(level, part(), by);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!(source.getEntity() instanceof LivingEntity one) || Blows.ownSide(one)) return false;
        fallApart(source);
        return true;
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isAttackable() { return true; }
    @Override public float maxUpStep() { return 1; }

    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<StaleCrumb>("loop", 0, test -> test.setAndContinue(part() == StaleMan.HEAD ? HEAD : part() == StaleMan.ARM_R || part() == StaleMan.ARM_L ? ARM : LEG)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

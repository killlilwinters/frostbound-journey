package dev.frostbound.wild.crystal;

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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One of the three lenses, out in the air. Strike it, and it turns round, and its light goes back to where it has come from. */
public class PrismFacet extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> LETTER = SynchedEntityData.defineId(PrismFacet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TURNED = SynchedEntityData.defineId(PrismFacet.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), STRUCK = RawAnimation.begin().thenPlayAndHold("misc.struck");
    private static final int LONGEST = 120;
    /** Its middle, above its feet. */
    static final double MIDDLE = 0.44;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Zigzag of;
    /** Whose it is when it is on its way home, how long that takes, and whether it goes back to its arm or right into the ice, because there is no arm to be found at the moment. */
    private @Nullable Prism home;
    private int left, takes;
    private boolean inside;
    private Vec3 from = Vec3.ZERO;

    public PrismFacet(EntityType<? extends PrismFacet> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(LETTER, 0);
        data.define(TURNED, false);
    }

    void belongs(Zigzag of, int letter) {
        this.of = of;
        entityData.set(LETTER, letter);
    }

    public int letter() { return entityData.get(LETTER); }

    public boolean isTurned() { return entityData.get(TURNED); }

    @Override
    public void tick() {
        super.tick();
        if (home != null) fly(home);
        else if (level() instanceof ServerLevel && (of == null || of.isOver() || tickCount > LONGEST)) discard();
    }

    /** Back to where it belongs. It is let out again only with the next light. */
    void goHome(Prism home, int takes, boolean inside) {
        if (this.home != null) return;
        this.home = home;
        this.takes = left = takes;
        this.inside = inside;
        from = position();
    }

    private void fly(Prism to) {
        if (--left < 0 || !to.isAlive()) {
            discard();
            return;
        }
        double t = 1 - left / (double) takes, ease = t * t * (3 - 2 * t);
        setPos(from.lerp((inside ? to.heart() : to.arm(letter())).subtract(0, MIDDLE, 0), ease));
        setYRot(Mth.rotLerp(0.3F, getYRot(), to.armYaw(letter())));
    }

    @Override public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isTurned() || of == null || home != null || source.getEntity() == null || source.getEntity() instanceof Prism) return false;
        entityData.set(TURNED, true);
        playSound(CrystalLife.TURN.get(), 1.0F, 1.4F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.45, getZ(), 8, 0.15, 0.25, 0.15, 0.04);
        of.turned(level, this, source.getEntity());
        return true;
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<PrismFacet>("turn", 0, test -> test.setAndContinue(isTurned() ? STRUCK : IDLE))); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

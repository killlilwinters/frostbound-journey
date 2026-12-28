package dev.frostbound.wild.apothecary;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A flask of the {@link BogDistiller}, and the puddle that comes of it. One of them does nothing at all; one can stand in it. But where an amber one and a teal one touch, they begin to foam, and a second later all of it goes up.
 *
 * <p>It is only a picture on the ground, never a block. It is not saved, it dries up after a while, and at once when the one who has thrown it is gone.
 */
public class BogDraught extends Entity implements GeoEntity {
    static final int FLIES = 0, LIES = 1, FOAMS = 2, DRIES = 3;
    /** Ticks: through the air, on the ground, from the first bubble until it goes up, and until it is gone. */
    static final int FLIGHT = 14, LASTS = 180, FUSE = 28, DRYING = 20;
    /** From middle to middle: nearer than this they touch. And how far it goes round the place where they do. */
    static final double TOUCH = 2.7, REACH = 2.2;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(BogDraught.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TEAL = SynchedEntityData.defineId(BogDraught.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("puddle.fly"), LAND = RawAnimation.begin().thenPlay("puddle.land").thenLoop("misc.idle"), REACT = RawAnimation.begin().thenPlayAndHold("puddle.react"),
        DRY = RawAnimation.begin().thenPlayAndHold("puddle.dry");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable BogDistiller owner;
    private @Nullable BogDraught other;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private int age;
    /** For the client: how high the ground is under each of its nine pieces, in pixels from its own height; NaN where there is none. */
    final float[] ground = new float[9];

    public BogDraught(EntityType<? extends BogDraught> type, Level level) {
        super(type, level);
        java.util.Arrays.fill(ground, Float.NaN);
        ground[4] = 0;
    }

    BogDraught(ServerLevel level, BogDistiller owner, boolean teal, Vec3 from, Vec3 to) {
        this(ApothecaryLife.BOG_DRAUGHT.get(), level);
        this.owner = owner;
        this.from = from;
        this.to = to;
        entityData.set(TEAL, teal);
        setPos(from);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(STATE, FLIES);
        data.define(TEAL, false);
    }

    public boolean isTeal() { return entityData.get(TEAL); }
    @Nullable BogDistiller getOwner() { return owner; }
    int state() { return entityData.get(STATE); }
    boolean lies() { return state() == LIES && !isRemoved(); }
    int color() { return isTeal() ? 0x4BA893 : 0xDDA646; }

    private void become(int state) {
        entityData.set(STATE, state);
        age = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (state() != FLIES && tickCount % 10 == 1) feel();
            return;
        }
        age++;
        if (state() != DRIES && (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level)) dry();
        switch (state()) {
            case FLIES -> fly(level);
            case LIES -> {
                if (age >= LASTS || age % 10 == 0 && top(level, position(), 0.3, 0.3) == null) dry();
                else if (age % 2 == 0) meet(level);
            }
            case FOAMS -> {
                if (age % 4 == 0 && top(level, position(), 0.3, 0.3) == null) dry();                                 // the ground is gone from under it, and the other one stops foaming too
                else foam(level);
            }
            default -> { if (age >= DRYING) discard(); }
        }
    }

    private void dry() {
        if (state() == FLIES) discard();
        else if (state() != DRIES) become(DRIES);
        if (other != null && other.other == this) {
            BogDraught was = other;
            other = null;
            was.other = null;
            if (was.state() == FOAMS) was.become(LIES);
        }
    }

    // ------------------------------------------------------------------------- through the air
    private void fly(ServerLevel level) {
        float t = age / (float) FLIGHT;
        Vec3 next = from.lerp(to, t).add(0, Mth.sin(t * Mth.PI) * 1.3, 0);
        HitResult hit = level.clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS || t >= 1) land(level, hit.getType() == HitResult.Type.MISS ? next : hit.getLocation().add(position().subtract(next).normalize().scale(0.2)));
        else setPos(next);
    }

    private void land(ServerLevel level, Vec3 at) {
        playSound(ApothecaryLife.SPLASH.get(), 1, isTeal() ? 1.1F : 0.95F);
        level.sendParticles(new DustParticleOptions(color(), 1.4F), at.x, at.y + 0.2, at.z, 16, 0.5, 0.1, 0.5, 0);
        Vec3 on = top(level, Vec3.atBottomCenterOf(BlockPos.containing(at)).with(Direction.Axis.Y, at.y), 0.7, 3.2);
        if (on == null) {                                                                                              // over the edge, or into the water
            discard();
            return;
        }
        setPos(on);
        become(LIES);
    }

    /** The ground at or below a place: where it would run to. Null over nothing, and over water. */
    static @Nullable Vec3 top(BlockGetter level, Vec3 at, double up, double down) {
        for (int y = Mth.floor(at.y + up); y >= Mth.floor(at.y - down) - 1; y--) {
            BlockPos p = BlockPos.containing(at.x, y, at.z);
            if (!level.getFluidState(p).isEmpty()) return null;
            VoxelShape shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            double high = y + shape.max(Direction.Axis.Y);
            return high > at.y + up + 0.01 || high < at.y - down ? null : new Vec3(at.x, high, at.z);
        }
        return null;
    }

    private void feel() {
        for (int k = 0; k < 9; k++) {
            Vec3 on = top(level(), position().add(k % 3 - 1, 0, k / 3 - 1), 1.05, 1.05);
            ground[k] = on == null ? Float.NaN : (float) (on.y - getY()) * 16;
        }
    }

    // ------------------------------------------------------------------------- two of them
    private void meet(ServerLevel level) {
        for (BogDraught one : level.getEntitiesOfClass(BogDraught.class, new AABB(position(), position()).inflate(TOUCH, 1.3, TOUCH), d -> d != this && d.lies() && d.isTeal() != isTeal() && d.owner == owner)) {
            if (one.position().subtract(position()).horizontalDistance() > TOUCH) continue;
            other = one;
            one.other = this;
            become(FOAMS);
            one.become(FOAMS);
            playSound(ApothecaryLife.FIZZ.get(), 1.3F, 1);
            return;
        }
    }

    Vec3 middle() { return other == null ? position() : position().lerp(other.position(), 0.5); }

    /** The amber one does it for both. */
    private void foam(ServerLevel level) {
        if (other == null || other.isRemoved() || other.state() != FOAMS) {
            other = null;
            become(LIES);
            return;
        }
        if (isTeal()) return;
        Vec3 mid = middle();
        if (age % 3 == 1) Blows.ring(level, mid.add(0, 0.05, 0), REACH, age % 2 == 0 ? new DustParticleOptions(0xDDA646, 1) : new DustParticleOptions(0x4BA893, 1), 26);
        if (age % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, mid.x, mid.y + 0.2, mid.z, 1 + age / 9, 0.6, 0.05, 0.6, 0.01);
        if (age < FUSE) return;
        playSound(ApothecaryLife.BURST.get(), 1.4F, 1);
        for (int k = 0; k < 5; k++) level.sendParticles(ParticleTypes.CLOUD, mid.x, mid.y + 0.3 + k * 0.4, mid.z, 10, REACH * 0.45 - k * 0.12, 0.15, REACH * 0.45 - k * 0.12, 0.02);
        level.sendParticles(new DustParticleOptions(0xE2EBD0, 2), mid.x, mid.y + 0.5, mid.z, 40, REACH * 0.45, 0.5, REACH * 0.45, 0);
        List<LivingEntity> caught = new ArrayList<>();
        if (owner != null) for (LivingEntity one : Blows.around(owner, mid, REACH, 2.2)) if (reaches(level, mid, one)) caught.add(one);
        BogDistiller by = owner;
        boolean itself = by != null && by.position().subtract(mid).horizontalDistance() < REACH + by.getBbWidth() / 2 && Math.abs(by.getY() - mid.y) < 1.5;
        other.discard();
        discard();
        if (by == null) return;
        if (itself) by.boil(level);
        by.drawn(level, caught, mid, !itself);
    }

    private boolean reaches(ServerLevel level, Vec3 mid, LivingEntity one) {
        return level.clip(new ClipContext(mid.add(0, 0.5, 0), one.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------------- nothing to it otherwise
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BogDraught>("puddle", 0, test -> test.setAndContinue(switch (state()) {
            case FLIES -> FLY;
            case LIES -> LAND;
            case FOAMS -> REACT;
            default -> DRY;
        })));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

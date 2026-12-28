package dev.frostbound.wild.glacier;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A piece of a {@link Serac}, on its own for a while. First it shoots away over the ice and takes the feet from under whoever is in its way; then it comes back, from one corner onto the other, as one walks a heavy cupboard. A blow does not break it, it sends it off, in the
 * direction one looks. Then it is the one who has struck it who throws: it bursts on a wall, on another piece or on the foot of the tower, and in a deep hole. At the third blow it bursts anyway.
 */
public class Growler extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> PIECE = SynchedEntityData.defineId(Growler.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WALKS = SynchedEntityData.defineId(Growler.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ONE = RawAnimation.begin().thenLoop("misc.idle"), TWO = RawAnimation.begin().thenLoop("misc.two"), THREE = RawAnimation.begin().thenLoop("misc.three");
    static final double STRUCK = 0.85;
    /** Faster than this it hurts, itself or others. How it comes home, how soon it is as fast as that, and for how long it may be stuck. */
    private static final double HARD = 0.24, HOME = 0.14, SOONER = 0.012;
    private static final int GLIDES = 44, STUCK = 60, HOP = 10, BLOWS = 3;
    /** From one corner onto the other and back, in blocks. */
    static final float STEP = 0.62F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<LivingEntity> met = new HashSet<>();
    private @Nullable Serac tower;
    private Vec3 pace = Vec3.ZERO, from = Vec3.ZERO;
    private @Nullable DamageSource by;
    private int age, glides = GLIDES, blows, stuck, hop = -1;
    private double fell, walks;
    private float went, wentBefore, rocks, rocksBefore;

    public Growler(EntityType<? extends Growler> type, Level level) { super(type, level); }

    Growler(ServerLevel level, Serac tower, int piece, Vec3 at, Vec3 pace) {
        this(GlacierLife.GROWLER.get(), level);
        this.tower = tower;
        this.pace = pace;
        entityData.set(PIECE, piece);
        setPos(at);
        setYRot(tower.getYRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(PIECE, 1);
        data.define(WALKS, false);
    }

    int piece() { return entityData.get(PIECE); }

    boolean isStruck() { return by != null; }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            rock();
            return;
        }
        if (tower == null || !tower.isAlive() || tower.isRemoved() || tower.level() != level || ++age > 400) {
            melt();
            return;
        }
        if (hop >= 0) hop(level);
        else if (glides > 0) glide(level);
        else home(level);
    }

    /** For the one who draws it: does it walk, and how far has it got? Slower than it glides, faster than nothing. */
    private void rock() {
        float far = (float) Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo));
        wentBefore = went;
        rocksBefore = rocks;
        went += far;
        rocks = Mth.approach(rocks, entityData.get(WALKS) && far > 0.02F ? 1 : 0, 0.15F);
    }

    /** How far it has come from one corner to the other, in turns. */
    float went(float partial) { return Mth.lerp(partial, wentBefore, went) / STEP; }

    /** How much of that one sees, from 0 to 1. */
    float rocks(float partial) { return Mth.lerp(partial, rocksBefore, rocks); }

    private void glide(ServerLevel level) {
        glides--;
        walks = 0;
        entityData.set(WALKS, false);
        double before = getY(), fast = pace.horizontalDistance();
        move(MoverType.SELF, pace.add(0, -0.35, 0));
        fell = onGround() ? 0 : fell + before - getY();
        if (fell > 3) {
            burst(level, by, false);
            return;
        }
        if (fast > HARD) {
            if (by == null) sweep(level);
            else if (tower.getBoundingBox().inflate(0.15).intersects(getBoundingBox())) {
                burst(level, by, true);
                return;
            } else for (Growler other : level.getEntitiesOfClass(Growler.class, getBoundingBox().inflate(0.12), g -> g != this && g.tower == tower && g.hop < 0)) {
                other.burst(level, by, false);
                burst(level, by, false);
                return;
            }
            if (tickCount % 6 == 0) playSound(GlacierLife.GLIDE.get(), 0.7F, 0.7F + (float) fast);
        }
        if (horizontalCollision && fast > HARD) {
            if (by != null) {
                burst(level, by, false);
                return;
            }
            pace = pace.scale(-0.35);
            playSound(GlacierLife.KNOCK.get(), 0.7F, 0.8F);
        }
        BlockPos under = getBlockPosBelowThatAffectsMyMovement();
        boolean ice = onGround() && level.getBlockState(under).getFriction(level, under, this) > 0.9F;
        pace = pace.scale(by == null ? ice ? 0.93 : 0.9 : ice ? 0.975 : 0.94);                                     // broken off it is rough underneath, and stays where people are; whoever strikes it strikes it flat
        setYRot(getYRot() + (float) fast * 14);
        if (pace.horizontalDistance() < 0.05) glides = Math.min(glides, 8);
    }

    /** On its way out it knocks people over, each of them once. */
    private void sweep(ServerLevel level) {
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.1), e -> Blows.victim(tower, e) && !met.contains(e))) {
            met.add(one);
            for (Growler other : tower.loose()) other.met.add(one);                                                // one of them is enough for anybody
            if (Blows.strike(level, tower, one, 0.4, position(), 0)) Footing.push(level, one, aside(one).scale(0.45).add(0, 0.2, 0), Footing.GLIDE * 0.45);
        }
    }

    /** Forward with it, but out of its way as well: it is not to run over whoever it has just thrown down. */
    private Vec3 aside(LivingEntity one) {
        Vec3 way = pace.normalize(), off = one.position().subtract(position()).multiply(1, 0, 1), side = off.subtract(way.scale(off.dot(way)));
        return way.add(side.lengthSqr() < 1.0E-4 ? new Vec3(-way.z, 0, way.x) : side.normalize()).normalize();
    }

    private void home(ServerLevel level) {
        by = null;
        boolean turn = tower.waitsFor(piece());
        Vec3 to = tower.position().subtract(position());
        double far = to.horizontalDistance();
        entityData.set(WALKS, true);
        if (turn && far < 1.45 && Math.abs(to.y) < 1.3) {
            hop = 0;
            from = position();
            playSound(GlacierLife.KNOCK.get(), 0.6F, 1.3F);
            return;
        }
        Vec3 step = far < (turn ? 0.1 : 1.7) ? Vec3.ZERO : to.multiply(1, 0, 1).scale(Math.min(walks = Math.min(HOME, walks + SOONER), far) / far), before = position();
        move(MoverType.SELF, step.add(0, -0.35, 0));
        if (step == Vec3.ZERO) walks = 0;
        stuck = step.length() > 0.05 && position().subtract(before).horizontalDistance() < 0.03 ? stuck + 1 : Math.max(0, stuck - 1);
        if (stuck > 12) move(MoverType.SELF, new Vec3(-to.z, 0, to.x).normalize().scale((stuck / 24) % 2 == 0 ? 0.15 : -0.15));  // round whatever is in the way
        if (stuck > STUCK) {
            melt();
            return;
        }
        if (step != Vec3.ZERO && tickCount % 9 == 0) playSound(GlacierLife.GLIDE.get(), 0.35F, 0.7F);
        setYRot(Mth.approachDegrees(getYRot(), tower.getYRot(), 5));
    }

    /** Up onto the others, in a bow. */
    private void hop(ServerLevel level) {
        entityData.set(WALKS, false);
        double t = ++hop / (double) HOP;
        Vec3 top = tower.summit();
        double over = t * t * (3 - 2 * t), up = 1 - (1 - t) * (1 - t);                                             // first up, then over: there are others standing where it wants to get to
        setPos(from.x + (top.x - from.x) * over, from.y + (top.y - from.y) * up + Math.sin(Math.PI * t) * 0.45, from.z + (top.z - from.z) * over);
        setYRot(Mth.approachDegrees(getYRot(), tower.getYRot(), 30));
        if (hop < HOP) return;
        boolean fits = tower.take(this);
        if (!fits) level.sendParticles(Serac.splinters(), getX(), getY() + 0.4, getZ(), 16, 0.3, 0.3, 0.3, 0.08);
        discard();
    }

    // ------------------------------------------------------------------------- its end
    void burst(ServerLevel level, @Nullable DamageSource by, boolean ownGoal) {
        if (isRemoved()) return;
        level.sendParticles(Serac.splinters(), getX(), getY() + 0.4, getZ(), 40, 0.35, 0.3, 0.35, 0.16);
        playSound(GlacierLife.BURST.get(), 1.2F, ownGoal ? 0.7F : 1);
        discard();
        if (tower != null) tower.lost(level, this, by, ownGoal);
    }

    /** It goes without anybody having done anything. */
    void melt() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(Serac.splinters(), getX(), getY() + 0.3, getZ(), 10, 0.3, 0.2, 0.3, 0.05);
            discard();
            if (tower != null) tower.lost(level, this, null, false);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (tower == null || hop >= 0 || !(source.getEntity() instanceof LivingEntity one) || Blows.ownSide(one)) return false;
        Vec3 look = source.getDirectEntity() == one || source.getDirectEntity() == null ? one.getLookAngle() : source.getDirectEntity().getDeltaMovement(), flat = look.multiply(1, 0, 1);
        if (flat.lengthSqr() < 0.01) flat = position().subtract(one.position()).multiply(1, 0, 1);
        by = source;
        if (++blows >= BLOWS) {
            burst(level, source, false);
            return true;
        }
        pace = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(STRUCK);
        glides = GLIDES;
        stuck = 0;
        playSound(GlacierLife.KNOCK.get(), 1, 0.8F + 0.2F * blows);
        level.sendParticles(Serac.splinters(), getX(), getY() + 0.5, getZ(), 8, 0.25, 0.2, 0.25, 0.08);
        return true;
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isAttackable() { return true; }
    @Override public float maxUpStep() { return 0.6F; }
    @Override public boolean fireImmune() { return true; }

    // it is never saved: the tower counts it as standing
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Growler>("loop", 0, test -> test.setAndContinue(List.of(ONE, TWO, THREE).get(Math.clamp(piece(), 1, 3) - 1))));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

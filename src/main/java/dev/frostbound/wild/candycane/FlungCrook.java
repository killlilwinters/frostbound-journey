package dev.frostbound.wild.candycane;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The crook of a {@link Crookback}, thrown. It flies straight ahead until it meets somebody or something. Whoever hangs on it is only pushed, every tick anew, and nothing about it is kept with them: if the crook
 * is gone, they are free. They get free too when a friend (or they themselves) strikes the crook three times, when the shepherd has had enough, when they are caught behind a block or a ledge,
 * and after five seconds in any case.
 */
public class FlungCrook extends Entity implements GeoEntity {
    static final double RANGE = 13;
    private static final double FLIGHT = 0.9, EMPTY = 0.65, OVER_ICE = 0.36, OVER_SNOW = 0.19;
    private static final int LONGEST = 100, BLOWS = 3, MOST = 4;
    /** How far behind its middle he holds it, and how much lower than his hand the middle of the model stands. */
    private static final double GRIP = 13 / 16.0, LOWER = 2 / 16.0;
    private static final EntityDataAccessor<Integer> SHEPHERD = SynchedEntityData.defineId(FlungCrook.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TUGGED = SynchedEntityData.defineId(FlungCrook.class, EntityDataSerializers.INT);

    /** BACK: he has it in his hand again. It stays for as long as the one in his hand needs to be seen. */
    private enum State { FLYING, STUCK, COMING, BACK }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final List<LivingEntity> caught = new ArrayList<>(), spared = new ArrayList<>();
    private @Nullable Crookback shepherd;
    private State state = State.FLYING;
    private Vec3 way = Vec3.ZERO;
    /** What it is stuck in. */
    private BlockPos in = BlockPos.ZERO;
    private double flown, sinking;
    private int hauled, blows, held, age, stays = 3;

    public FlungCrook(EntityType<? extends FlungCrook> type, Level level) { super(type, level); }

    /** @param from where his hand is
     *  @param above how far over its way it is let go; it comes down to it within the first ticks */
    FlungCrook(ServerLevel level, Crookback shepherd, Vec3 from, Vec3 way, double above) {
        this(CandyCaneLife.FLUNG_CROOK.get(), level);
        this.shepherd = shepherd;
        this.way = way;
        sinking = above - LOWER;
        entityData.set(SHEPHERD, shepherd.getId());
        setPos(from.add(way.scale(GRIP)).add(0, -LOWER, 0));
        turn(way);
    }

    static ClipContext sight(Vec3 from, Vec3 to, Entity who) { return new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(SHEPHERD, -1);
        data.define(TUGGED, 0);
    }

    public @Nullable Crookback shepherd() { return shepherd != null ? shepherd : level().getEntity(entityData.get(SHEPHERD)) instanceof Crookback one ? one : null; }

    /** How many times he has pulled at it; it shakes. */
    int tugs() { return entityData.get(TUGGED); }

    boolean isStuck() { return state == State.STUCK; }
    /** If it is stuck: is that still there? */
    boolean isFast() { return !isStuck() || !level().getBlockState(in).getCollisionShape(level(), in).isEmpty(); }
    List<LivingEntity> caught() { return caught; }

    private void turn(Vec3 to) { setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90); }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (shepherd == null || !shepherd.isAlive() || shepherd.isRemoved() || ++age > 400) {
            discard();
            return;
        }
        switch (state) {
            case FLYING -> fly(level);
            case STUCK -> {}
            case COMING -> come(level);
            case BACK -> { if (--stays <= 0) discard(); }
        }
    }

    private void fly(ServerLevel level) {
        double down = Math.min(sinking, 0.25);
        sinking -= down;
        Vec3 to = position().add(way.scale(FLIGHT)).add(0, -down, 0), from = flown == 0 ? position().subtract(way.scale(GRIP)) : position();     // at first also what is between his hand and it
        BlockHitResult wall = level.clip(sight(from, to.add(way.scale(0.4)), this));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        LivingEntity first = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(0.4, 0.5, 0.4), this::canCatch).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        if (first != null) {
            setPos(first.getX() - way.x * 0.4, first.getY() + 0.05, first.getZ() - way.z * 0.4);
            hook(level, first);
            state = State.COMING;
            return;
        }
        flown += FLIGHT;
        if (wall.getType() != HitResult.Type.MISS) {
            setPos(end.subtract(way.scale(0.75)));
            state = State.STUCK;
            in = wall.getBlockPos();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wall.getBlockPos())), end.x, end.y, end.z, 20, 0.15, 0.15, 0.15, 0.1);
            playSound(CandyCaneLife.STUCK.get(), 1.2F, 0.75F);
        } else {
            setPos(to);
            if (flown >= RANGE) state = State.COMING;
        }
    }

    private boolean canCatch(LivingEntity e) {
        return shepherd != null && Blows.victim(shepherd, e) && !caught.contains(e) && !spared.contains(e) && !e.isPassenger() && !e.isSleeping() && e.level() == level();
    }

    private void hook(ServerLevel level, LivingEntity one) {
        caught.add(one);
        Blows.strike(level, shepherd, one, 0.4, position(), 0);
        level.sendParticles(ParticleTypes.CRIT, one.getX(), one.getY() + 0.2, one.getZ(), 10, 0.3, 0.1, 0.3, 0.1);
        playSound(CandyCaneLife.HOOK.get(), 1.0F, 0.9F);
    }

    /** Back to him: through the air on the way it went if it is empty, else over the ground with everybody it can find. */
    private void come(ServerLevel level) {
        caught.removeIf(e -> !e.isAlive() || e.isRemoved() || e.isPassenger() || e.isSleeping() || e.level() != level || e.distanceToSqr(this) > 7);
        Vec3 home = shepherd.taking(shepherd.hand(1).subtract(position()).horizontalDistance()).add(0, -LOWER, 0).subtract(position());
        double far = home.horizontalDistance();
        if (caught.isEmpty()) {
            double left = home.length() - GRIP;                                                                   // its end comes first, and he takes it where he always holds it
            if (left > 0.02) setPos(position().add(home.normalize().scale(Math.min(EMPTY, left))));
            if (left <= EMPTY) arrive(false);
            return;
        }
        if (far < 0.5) {
            arrive(true);
            return;
        }
        Vec3 ahead = home.multiply(1, 0, 1).normalize();
        LivingEntity first = caught.getFirst();
        if (++hauled > LONGEST || abyss(level, first, ahead)) {
            letGo();
            return;
        }
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.7, 0.6, 0.7), this::canCatch)) if (caught.size() < MOST) hook(level, one);
        double speed = slippery(level, first) ? OVER_ICE : OVER_SNOW;
        Vec3 before = position();
        move(MoverType.SELF, ahead.scale(speed).add(0, -0.2, 0));
        held = position().subtract(before).horizontalDistance() < speed * 0.4 || first.horizontalCollision ? held + 1 : 0;
        if (held > 12) {                                                                                          // there is something between them and him
            letGo();
            return;
        }
        turn(ahead.reverse());
        for (int k = 0; k < caught.size(); k++) {
            LivingEntity one = caught.get(k);
            Vec3 place = position().subtract(ahead.scale(0.4 + 0.35 * k)).subtract(one.position()), pull = ahead.scale(speed).add(place.x * 0.25, 0, place.z * 0.25);
            double most = Math.min(1, 0.6 / Math.max(0.01, pull.horizontalDistance()));
            if (abyss(level, one, pull)) {                                                                        // everybody goes their own way behind it, and each of them looks where that leads
                if (one == first) {
                    letGo();
                    return;
                }
                free(one);
                continue;
            }
            one.setDeltaMovement(pull.x * most, Math.min(one.getDeltaMovement().y, 0.1), pull.z * most);
            one.needsSync = true;
        }
        caught.removeAll(spared);
        if (hauled % 3 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, slippery(level, first) ? ModBlocks.CHERRY_SYRUP_ICE.get().defaultBlockState() :
            ModBlocks.ICING_SNOW.get().defaultBlockState()),
            first.getX(), first.getY() + 0.1, first.getZ(), 5, 0.3, 0.05, 0.3, 0.05);
        if (hauled % 10 == 0) playSound(CandyCaneLife.SCRAPE.get(), 0.6F, 0.8F + random.nextFloat() * 0.2F);
    }

    private static boolean slippery(ServerLevel level, LivingEntity one) {
        BlockPos under = one.getBlockPosBelowThatAffectsMyMovement();
        return level.getBlockState(under).getFriction(level, under, one) > 0.9F;
    }

    /** He lets nobody fall, and draws nobody into a fire. */
    private static boolean abyss(ServerLevel level, LivingEntity one, Vec3 pull) {
        Vec3 ahead = pull.multiply(1, 0, 1).normalize(), aside = new Vec3(-ahead.z, 0, ahead.x).scale(one.getBbWidth() / 2 + 0.1);
        for (double far : new double[] {0.55, 1.1}) {
            Vec3 next = one.position().add(ahead.scale(far)).add(0, 0.2, 0);
            if (under(level, next) != Under.GROUND || under(level, next.add(aside)) == Under.FIRE || under(level, next.subtract(aside)) == Under.FIRE) return true;
        }
        return false;
    }

    private enum Under { GROUND, NOTHING, FIRE }

    private static Under under(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int k = 0; k < 4; k++, p.move(0, -1, 0)) {
            BlockState there = level.getBlockState(p);
            if (there.getFluidState().is(FluidTags.LAVA) || there.is(BlockTags.FIRE)) return Under.FIRE;
            if (!there.getCollisionShape(level, p).isEmpty() || !there.getFluidState().isEmpty()) return Under.GROUND;
        }
        return Under.NOTHING;
    }

    private void arrive(boolean somebody) {
        state = State.BACK;
        caught.clear();
        if (shepherd != null) shepherd.fetched(somebody);
    }

    // ------------------------------------------------------------------------- free again
    void letGo() {
        if (caught.isEmpty()) return;
        caught.forEach(this::free);
        caught.clear();
        playSound(CandyCaneLife.LOOSE.get(), 1.0F, 1.2F);
    }

    /** They stop where they are: on frozen syrup they would slide on, over the very edge he has let them go for. */
    private void free(LivingEntity one) {
        spared.add(one);
        one.setDeltaMovement(0, one.getDeltaMovement().y, 0);
        one.needsSync = true;
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (!level().isClientSide()) letGo();
    }

    void tugged() {
        entityData.set(TUGGED, tugs() + 1);
        playSound(CandyCaneLife.TUG_AT.get(), 1.0F, 0.6F + 0.15F * tugs());
    }

    void comeLoose() {
        tugged();
        state = State.COMING;
        playSound(CandyCaneLife.LOOSE.get(), 1.0F, 0.8F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (caught.isEmpty() || source.getEntity() instanceof LivingEntity one && Blows.ownSide(one)) return false;
        playSound(CandyCaneLife.STUCK.get(), 0.7F, 1.1F + 0.2F * blows);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.CANDY_CANE_BLOCK.get().defaultBlockState()), getX(), getY() + 0.2, getZ(), 8, 0.3, 0.1, 0.3, 0.05);
        if (++blows >= BLOWS) letGo();
        return true;
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isAttackable() { return true; }
    @Override public float maxUpStep() { return 1; }

    // it is never saved, and neither is that he has thrown it
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

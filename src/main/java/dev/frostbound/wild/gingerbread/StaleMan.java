package dev.frostbound.wild.gingerbread;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Every winter they baked one more than there were guests and set it on the sill, for whoever might come late. Nobody ever came for this one. It has been waiting for so long that it has gone looking.
 *
 * <p>It cracks, falls into six pieces, and they run past its enemy on both sides ({@link StaleCrumb}; the largest is it itself). Behind him they climb onto each other, the arms go wide open, and it embraces
 * him. Every piece somebody has stamped on by then hurts it and is missing for good.
 */
public class StaleMan extends WildMonster {
    static final Act SLAP = Act.moving("attack.slap", 10), CRUMBLE = Act.still("attack.crumble", 28), RUN = Act.looping("misc.run", 110, false), RISE = Act.still("attack.rise", 28),
        EMBRACE = Act.still("attack.embrace", 16);
    /** What can come off, in the order of its numbers. */
    static final List<String> PARTS = List.of("head", "arm_r", "arm_l", "leg_r", "leg_l");
    static final int HEAD = 0, ARM_R = 1, ARM_L = 2, LEG_R = 3, LEG_L = 4;
    private static final EntityDataAccessor<Integer> MISSING = SynchedEntityData.defineId(StaleMan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HEAP = SynchedEntityData.defineId(StaleMan.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDimensions LOW = EntityDimensions.scalable(0.6F, 0.45F);
    /** Ticks of rising after which it waits for no piece any more. */
    private static final int COMPLETE = 14;
    private static final float PIECE = 3, MIDDLE = 4;
    private static final double BEHIND = 1.9, ASIDE = 1.9;

    private @Nullable Vec3 spot;
    private Vec3 roomy = Vec3.ZERO, start = Vec3.ZERO, axis = Vec3.ZERO;
    private List<Vec3> trail = new ArrayList<>();
    private boolean bothSides;
    private int painAt = -1000, stampedAt = -1000;

    public StaleMan(EntityType<? extends StaleMan> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 22).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SLAP, CRUMBLE, RUN, RISE, EMBRACE}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MISSING, 0);
        data.define(HEAP, false);
    }

    public boolean lacks(int part) { return (entityData.get(MISSING) & 1 << part) != 0; }
    int missing() { return Integer.bitCount(entityData.get(MISSING)); }
    public boolean isHeap() { return entityData.get(HEAP); }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return entityData.get(HEAP) ? LOW : super.getDefaultDimensions(pose); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> what) {
        super.onSyncedDataUpdated(what);
        if (HEAP.equals(what)) refreshDimensions();
    }

    // ------------------------------------------------------------------------- when, and where to
    /** Pain is what loosens it. Unhurt it does so only to somebody it cannot get at. */
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 2 && far < 100 && (tickCount - painAt < 100 || far > 25) && hasLineOfSight(target);
    }

    @Override protected int rest() { return 160 + random.nextInt(40); }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround()) return false;
        spot = behind(level, target);
        if (spot == null) return false;
        acts().start(CRUMBLE);
        return true;
    }

    /** A place on the far side of somebody where it can stand up and to which there is a way. */
    private @Nullable Vec3 behind(ServerLevel level, LivingEntity target) {
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        for (float turn : new float[] {0, 0.6F, -0.6F, 1.1F, -1.1F}) {
            Vec3 at = ground(level, target.position().add(to.yRot(turn).scale(BEHIND)));
            if (at != null && reaches(at)) return at;
        }
        return null;
    }

    private @Nullable Vec3 ground(ServerLevel level, Vec3 near) {
        for (double up : new double[] {0, 1, -1, -2}) {
            BlockPos p = BlockPos.containing(near.x, near.y + up + 0.1, near.z);
            if (level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) continue;
            Vec3 at = new Vec3(near.x, p.getY() - 1 + level.getBlockState(p.below()).getCollisionShape(level, p.below()).max(Direction.Axis.Y), near.z);
            if (level.noCollision(this, whole(at))) return at;
        }
        return null;
    }

    private AABB whole(Vec3 at) { return getType().getDimensions().makeBoundingBox(at.add(0, 0.01, 0)); }

    private boolean reaches(Vec3 at) {
        Path way = getNavigation().createPath(BlockPos.containing(at.add(0, 0.1, 0)), 0);
        return way != null && way.canReach();
    }

    // ------------------------------------------------------------------------- to pieces, and whole again
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == CRUMBLE) {
            if (gone == 1 || gone == 7 || gone == 13 || gone == 16) {
                playSound(GingerbreadLife.CRACK.get(), 1.0F, 0.7F + gone * 0.02F);
                level.sendParticles(crumbs(), getX(), getY(1 - gone * 0.03), getZ(), 6, 0.35, 0.3, 0.2, 0.02);
            }
            if (gone == 20) playSound(GingerbreadLife.COLLAPSE.get(), 1.2F, 0.8F);
            if (gone >= 8 && gone % 5 == 3 && spot != null) Blows.ring(level, spot, 0.9, crumbs(), 14);
        } else if (act == RUN) {
            trail.add(position());
            if (level.noCollision(this, whole(position()))) roomy = position();
            if (gone % 4 == 0) playSound(GingerbreadLife.PATTER.get(), 0.6F, 1.1F + random.nextFloat() * 0.4F);
            if (gone % 5 == 3 && spot != null) Blows.ring(level, spot, 0.9, crumbs(), 14);
            Player foot = tickCount - stampedAt > 8 ? stamping(this) : null;
            if (foot != null) {
                stampedAt = tickCount;
                playSound(GingerbreadLife.CRUNCH.get(), 1.0F, 0.7F);
                pain(level, foot, MIDDLE);
            }
        } else if (act == RISE) {
            if (target != null && gone < 20) face(target.position());
            if (gone == 2 || gone == 6 || gone == 11 || gone == 15) playSound(GingerbreadLife.CLICK.get(), 1.0F, 0.7F + gone * 0.03F);
            if (gone == COMPLETE) for (StaleCrumb one : pieces(level)) one.fallApart(null);
            if (gone >= 16 && gone % 4 == 0) Blows.ring(level, position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.4)), 1.1, ParticleTypes.SNOWFLAKE, 14);
            if (gone == 20) playSound(GingerbreadLife.OPEN.get(), 1.0F, 0.6F);
        } else if (act == EMBRACE) {
            if (gone < 3) move(MoverType.SELF, Vec3.directionFromRotation(0, yBodyRot).scale(0.25));                // one step, with its arms still open
            if (gone != 3) return;
            playSound(GingerbreadLife.EMBRACE.get(), 1.0F, 0.7F);
            int arms = (lacks(ARM_R) ? 0 : 1) + (lacks(ARM_L) ? 0 : 1);
            for (LivingEntity one : Blows.before(this, 1.9, 140)) if (hasLineOfSight(one) && Blows.strike(level, this, one, 0.4 + 0.5 * arms, position(), 0.4 + 0.4 * arms)) Blows.chill(one, 3, this);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == CRUMBLE) run(level);
        else if (act == RUN) {
            errand().forget();
            rise();
        } else if (act == RISE) acts().start(EMBRACE);
    }

    private void run(ServerLevel level) {
        LivingEntity target = getTarget();
        Vec3 anew = target == null ? null : behind(level, target);
        if (anew != null) spot = anew;
        roomy = start = position();
        trail = new ArrayList<>();
        entityData.set(HEAP, true);
        acts().start(RUN);
        axis = spot.subtract(start).multiply(1, 0, 1).normalize();
        bothSides = false;
        for (int part = 0; part < PARTS.size(); part++) if (!lacks(part)) level.addFreshEntity(new StaleCrumb(level, this, part));
        Vec3 aside = new Vec3(-axis.z, 0, axis.x).scale(random.nextBoolean() ? ASIDE : -ASIDE), by = target == null ? spot : target.position();
        for (int side = 1; side >= -1; side -= 2) {                                                               // past him on the one side, or on the other
            Vec3 at = ground(level, by.add(aside.scale(side)));
            if (at == null || !reaches(at) || !goThen(at, null, 1.9, this::onward)) continue;
            Vec3 other = by.add(aside.scale(-side));
            bothSides = clear(start, other) && clear(other, spot);
            return;
        }
        onward();
    }

    private void onward() { if (spot == null || !goThen(spot, null, 1.9, this::rise)) rise(); }

    @Override protected void letItBe() { if (acts().is(RUN)) rise(); }

    /** Wherever it has got to. It never stands up inside anything. */
    private void rise() {
        if (!level().noCollision(this, whole(position()))) snapTo(roomy.x, roomy.y, roomy.z, getYRot(), 0);
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        entityData.set(HEAP, false);
        acts().start(RISE);
    }

    private List<StaleCrumb> pieces(ServerLevel level) { return level.getEntitiesOfClass(StaleCrumb.class, getBoundingBox().inflate(24, 8, 24), c -> c.whose() == this); }

    /** Where a piece is to be: some way behind the largest one, and every other piece on the far side of whoever they run past, if nothing stands there. */
    Vec3 follow(int behind, boolean mirrored) {
        if (trail.isEmpty()) return position();
        Vec3 at = trail.get(Math.max(0, trail.size() - 1 - behind));
        if (!mirrored || !bothSides) return at;
        Vec3 off = at.subtract(start), along = axis.scale(off.dot(axis));
        return start.add(along).add(along.subtract(off).multiply(1, 0, 1)).with(Direction.Axis.Y, at.y);
    }

    /** Nothing higher than a step between the two. */
    boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from.add(0, 1.2, 0), to.add(0, 1.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** The farthest place on the way of the largest piece that can be got at from here. */
    Vec3 wayFrom(Vec3 from) {
        for (int k = trail.size() - 1; k > 0; k--) if (clear(from, trail.get(k))) return trail.get(k);
        return start;
    }

    boolean collects() { return acts().is(RISE); }

    /** A piece will not come. Whoever has stamped on it has hurt the whole of it. */
    void lose(ServerLevel level, int part, @Nullable DamageSource by) {
        entityData.set(MISSING, entityData.get(MISSING) | 1 << part);
        if (by != null) {
            setInvulnerableTime(0);
            hurtServer(level, by, PIECE);
        }
    }

    private void pain(ServerLevel level, Player by, float much) {
        setInvulnerableTime(0);
        hurtServer(level, damageSources().playerAttack(by), much);
    }

    /** Somebody who comes down on it, or walks over it. Standing beside it is not enough. */
    static @Nullable Player stamping(Entity on) {
        for (Player p : on.level().getEntitiesOfClass(Player.class, on.getBoundingBox().inflate(0.08, 0.15, 0.08), p -> p.isAlive() && !p.isSpectator())) {
            if (p.getY() < on.getY() + on.getBbHeight() + 0.2 && (p.fallDistance > 0.05 || p.getKnownMovement().horizontalDistanceSqr() > 0.008)) return p;
        }
        return null;
    }

    static ParticleOptions crumbs() { return new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.GINGERBREAD_STONE.get().defaultBlockState()); }

    private void face(Vec3 what) {
        float yaw = (float) (Mth.atan2(what.z - getZ(), what.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) painAt = tickCount;
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(SLAP);
        return super.doHurtTarget(level, target);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("missing", entityData.get(MISSING));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(MISSING, input.getIntOr("missing", 0));
    }
}

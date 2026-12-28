package dev.frostbound.wild.marshmallow;

import dev.frostbound.core.Gaze;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * They told a story at Camp Toastwood, and at eight minutes to twelve they were called home to bed, in the middle of it. The smoke of the fire froze with the story still in it. It has been telling itself ever since.
 * Whenever nobody looks it gets longer, and stronger with it. Whenever somebody looks it is only as big as it is. It knows that, and runs from eyes until it is out of sight.
 *
 * <p>When it is tall enough it lays its arms on the ground, and they come: a shadow with hands, which creeps on until it has somebody. It cannot go where the light of a fire falls.
 *
 * <p>Out: into the light. Or bring the light: a torch put down where the arms lie burns them away, and it is stunned. Or look at it; best is a friend who does nothing else: as long as they look it cannot pull, and it is soon too short to hold on. Or jump when the hands are there.
 */
public class TallTale extends WildMonster {
    static final Act SWAT = Act.moving("attack.swat", 18), LAY = Act.still("attack.lay", 24), CREEP = Act.looping("attack.creep", 100, true), HOLD = Act.looping("attack.hold", 60, true), OVER = Act.still("attack.over", 24),
        BURNT = Act.still("misc.burnt", 52);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TallTale.class, EntityDataSerializers.FLOAT);
    /** How much higher it is when it is as tall as it gets: as in the model, six times seven and a half pixels. */
    static final float LOW = 1.35F, MORE = 2.8F;
    /** From this size on its arms are long enough. */
    static final float ENOUGH = 0.45F;
    private static final float GROWS = 0.008F, SHRINKS = 0.012F, CAUGHT = 0.03F, SHY = 0.4F;
    private static final double SEEN_FROM = 28;

    private float exact = 0.25F;
    private int watchers, calm, fleeing;
    /** Somebody looks at it who is not in its hands. */
    private boolean friend;
    private @Nullable ServerPlayer watcher;
    private @Nullable LongArms arms;
    private @Nullable LivingEntity held;
    private float pain;
    /** For whoever draws it. */
    float shown = 0.25F, shownBefore = 0.25F;

    public TallTale(EntityType<? extends TallTale> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {SWAT, LAY, CREEP, HOLD, OVER, BURNT}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SIZE, 0.25F);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new Shy(this));
        goalSelector.addGoal(3, new Nearer(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        size(0.2F + random.nextFloat() * 0.2F);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    // ------------------------------------------------------------------------- how tall it is
    /** Between 0, the size of a child's drawing, and 1. */
    public float size() { return entityData.get(SIZE); }

    void size(float to) {
        exact = Math.clamp(to, 0, 1);
        float now = Math.round(exact * 64) / 64F;
        if (now != size()) entityData.set(SIZE, now);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> what) {
        super.onSyncedDataUpdated(what);
        if (SIZE.equals(what)) refreshDimensions();
    }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return EntityDimensions.scalable(0.8F, LOW + MORE * size()).withEyeHeight(LOW - 0.2F + MORE * size()); }

    /** How far its arms get. */
    double reach() { return 3 + 9 * size(); }

    /** How far before it its hands lie on the ground when it bends down. What creeps on from there begins there; as in the model, attack.lay in tools/mobs/wild/marshmallow_snowdrifts.py. */
    double hands() { return 0.3 + 0.8 * size(); }

    /** How long the shadow may get: together with the arms themselves it is no longer than {@link #reach}. */
    private double longest() { return reach() + 0.4 - hands(); }

    boolean watched() { return watchers > 0; }

    private void look(ServerLevel level) {
        int before = watchers;
        watchers = 0;
        watcher = null;
        friend = false;
        Vec3 head = position().add(0, getBbHeight() - 0.4, 0), chest = position().add(0, getBbHeight() * 0.5, 0);
        for (ServerPlayer p : level.players()) {
            if (!Gaze.sees(p, head, SEEN_FROM, 35) && !Gaze.sees(p, chest, SEEN_FROM, 35)) continue;
            if (hidden(level, p, head) && hidden(level, p, chest)) continue;
            watchers++;
            if (p != held) friend = true;
            if (watcher == null || distanceToSqr(p) < distanceToSqr(watcher)) watcher = p;
        }
        if (before == 0 && watchers > 0 && calm <= 0 && size() > 0.35F) {
            playSound(MarshmallowLife.SHORTER.get(), 0.9F, 1.1F);
            calm = 100;
        }
    }

    private boolean hidden(ServerLevel level, ServerPlayer p, Vec3 what) { return level.clip(new ClipContext(p.getEyePosition(), what, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS; }

    /** By day, and by a fire, nobody is afraid of it. */
    private boolean bright(ServerLevel level) { return level.getBrightness(LightLayer.BLOCK, blockPosition()) >= LongArms.LIGHT || level.isBrightOutside() && level.canSeeSky(blockPosition()); }

    private void tell(ServerLevel level) {
        if (calm > 0) calm--;
        if (tickCount % 3 == 0) look(level);
        if (watchers > 0) size(exact - SHRINKS * Math.min(3, watchers));
        else if (bright(level)) size(exact - GROWS);
        else if (exact < 1 && !acts().is(BURNT) && !acts().is(HOLD) && level.noBlockCollision(this, getBoundingBox().inflate(-0.05, 0, -0.05).expandTowards(0, 0.25, 0))) {
            size(exact + GROWS);
            if (getTarget() != null && calm <= 0) {
                playSound(MarshmallowLife.LONGER.get(), 0.7F, 1.1F - 0.5F * size());
                calm = 60;
            }
        }
        if (tickCount % 5 == 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0.12, 0.1, 0.12, 0.01);
    }

    // ------------------------------------------------------------------------- the arms
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceTo(target);
        return tickCount % 5 == 0 && size() >= ENOUGH && far > 2.6 && far < reach() - 0.5 && onGround() && Math.abs(target.getY() - getY()) < 4 && !target.isPassenger() && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (getTarget() == null || acts().busy()) return false;
        letGo();
        acts().start(LAY);
        playSound(MarshmallowLife.LAY.get(), 1.2F, 0.8F);
        return true;
    }

    boolean lays(LongArms one) { return arms == one && (acts().is(CREEP) || acts().is(HOLD)); }

    @Nullable LongArms arms() { return arms; }

    @Nullable LivingEntity held() { return held; }

    private void letGo() {
        if (arms != null) arms.retreat();
        arms = null;
        held = null;
        pain = 0;
    }

    /** There was light, and it had never been any longer than this. */
    private void burnt(ServerLevel level) {
        if (arms != null) arms.burn(level);
        arms = null;
        held = null;
        size(exact - 0.35F);
        acts().start(BURNT);
        playSound(MarshmallowLife.BURNT.get(), 1.2F, 1);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight() * 0.5, getZ(), 14, 0.3, getBbHeight() * 0.3, 0.3, 0.02);
    }

    private void stopIt() {
        letGo();
        acts().stop();
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == SWAT) {
            if (gone == 9) playSound(MarshmallowLife.SWAT.get(), 0.9F, 1.2F - 0.5F * size());
            if (gone == 12) for (LivingEntity one : Blows.before(this, near() + 0.4, 110)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 0.5 + 0.85 * size(), position(), 0.4);
        } else if (act == LAY) {
            if (target == null || !target.isAlive()) stopIt();
            else {
                if (gone < 14) turnTo(target.position());
                if (gone > 14 && gone % 2 == 0) Blows.line(level, position().add(0, 0.1, 0), position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2)).add(0, 0.1, 0), ParticleTypes.SMOKE, 0.5);
            }
        } else if (act == CREEP) {
            if (arms == null || arms.isRemoved() || size() < 0.3F) {
                stopIt();
                return;
            }
            if (gone % 2 == 0 && arms.lit(level)) {
                burnt(level);
                return;
            }
            double most = longest();
            if (arms.length() > most) arms.pull(Math.min(0.3, arms.length() - most + 0.1));
            else arms.creep(level, target == null || !target.isAlive() ? null : target.position(), most);
            if (gone % 14 == 3) arms.playSound(MarshmallowLife.CREEP.get(), 0.8F, 0.7F + gone * 0.004F);
            LivingEntity one = arms.catches();
            if (one != null) grab(level, one);
        } else if (act == HOLD) hold(level, gone);
        else if (act == OVER && gone == 12) {
            for (LivingEntity one : Blows.before(this, 2.9, 120)) if (hasLineOfSight(one) && Blows.strike(level, this, one, 0.5 + 0.9 * size(), position(), 0.2)) {
                one.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0), this);
                Blows.chill(one, 3, this);
            }
            playSound(MarshmallowLife.DARK.get(), 1.2F, 0.7F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, tipOver().x, tipOver().y, tipOver().z, 16, 0.6, 0.3, 0.6, 0.02);
        } else if (act == BURNT && gone % 4 == 0 && gone < 44) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() * 0.6, getZ(), 2, 0.3, getBbHeight() * 0.3, 0.3, 0.01);
    }

    /** Somebody to reach for, and under the arms the ground they were laid on. Whom it holds it looks after every tick: {@link #hold}. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == CREEP && (getTarget() == null || !getTarget().isAlive())) return false;
        return act != CREEP && act != HOLD || arms == null || arms.lie();
    }

    @Override protected void letItBe() { letGo(); }

    private Vec3 tipOver() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.5)).add(0, 0.5, 0); }

    private void turnTo(Vec3 what) {
        float yaw = (float) (Mth.atan2(what.z - getZ(), what.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
        yBodyRot = yHeadRot = getYRot();
    }

    private void grab(ServerLevel level, LivingEntity one) {
        held = one;
        pain = 0;
        Blows.strike(level, this, one, 0.25, position(), 0);
        acts().start(HOLD);
        if (arms != null) arms.playSound(MarshmallowLife.GRAB.get(), 1.2F, 0.8F);
    }

    /** Hand over hand along the way they have come. It has ground under it all the way: nobody is pulled over an edge. */
    private void hold(ServerLevel level, int gone) {
        LivingEntity one = held;
        if (arms == null || arms.isRemoved() || one == null || !one.isAlive() || one.isRemoved() || one.level() != level || one.isPassenger() || one.isSleeping() || !Blows.victim(this, one)
            || one.position().distanceToSqr(arms.tip()) > 6 || arms.length() > longest() + 0.4 || pain >= 5) {
            stopIt();
            return;
        }
        if (arms.lit(level) || level.getBrightness(LightLayer.BLOCK, one.blockPosition()) > LongArms.LIGHT) {
            burnt(level);
            return;
        }
        if (arms.length() + hands() < 2.1 || gone > 56) {
            boolean near = distanceTo(one) < 3.4;
            letGo();
            if (near) acts().start(OVER);
            else acts().stop();
            return;
        }
        if (friend) {                                                                                             // caught in the act: it stands there, and gets shorter and shorter
            size(exact - CAUGHT);
            if (gone % 3 == 0) level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight(), getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        } else if (gone % 5 != 0) arms.pull(0.2);
        Vec3 to = arms.tip().subtract(one.position());
        double flat = to.horizontalDistance(), fast = flat < 0.05 ? 0 : Math.min(flat, 0.28) / flat;
        double up = to.y > 0.35 && one.onGround() ? 0.42 : Math.min(one.getDeltaMovement().y, 0.1);
        one.setDeltaMovement(to.x * fast, up, to.z * fast);
        if (up > 0.2) one.setDeltaMovement(to.x * fast * 0.8, 0.42, to.z * fast * 0.8);
        one.needsSync = true;
        one.fallDistance = 0;
        if (gone % 12 == 4) arms.playSound(MarshmallowLife.CREEP.get(), 0.9F, 0.6F);
        if (gone % 3 == 0) level.sendParticles(ParticleTypes.SMOKE, one.getX(), one.getY() + 0.2, one.getZ(), 2, 0.25, 0.1, 0.25, 0.005);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == LAY) {
            LivingEntity target = getTarget();
            arms = target == null ? null : LongArms.lay(level, this, target.position());
            if (arms != null) acts().start(CREEP);
        } else if (act == CREEP || act == HOLD) letGo();
    }

    // ------------------------------------------------------------------------- the rest of it
    /** The taller it is the less it feels: most of it is only made up. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(BURNT) ? amount * 1.5F : amount * (1.2F - 0.6F * size()));
        if (hurt) {
            pain += amount;
            if (size() < SHY) fleeing = 40;
        }
        return hurt;
    }

    /** How near it has to be for an ordinary blow. */
    private double near() { return 1.3 + 1.3 * size(); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        tell(level);
        if (fleeing > 0) fleeing--;
        if (arms != null && !acts().is(CREEP) && !acts().is(HOLD)) letGo();
        super.customServerAiStep(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        shownBefore = shown;
        shown += Math.clamp(size() - shown, -0.03F, 0.03F);
        if (tickCount < 3) shown = shownBefore = size();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Size", exact);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        size(input.getFloatOr("Size", exact));
    }

    /** Somebody looks at it, and it is small: away, and out of sight. */
    private static final class Shy extends Goal {
        private final TallTale tale;

        Shy(TallTale tale) {
            this.tale = tale;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override public boolean canUse() { return !tale.acts().busy() && tale.size() < SHY && (tale.watched() || tale.fleeing > 0) && from() != null; }

        private @Nullable LivingEntity from() { return tale.watcher != null ? tale.watcher : tale.getTarget(); }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity from = from();
            if (from == null || !tale.getNavigation().isDone() && tale.tickCount % 15 != 0) return;
            Vec3 to = DefaultRandomPos.getPosAway(tale, 14, 5, from.position());
            if (to != null) tale.getNavigation().moveTo(to.x, to.y, to.z, 1.35);
        }

        @Override public void stop() { tale.getNavigation().stop(); }
    }

    /** Nobody looks: nearer. Somebody looks: it stands there as if it had always stood there. It does not step into the light of a fire. */
    private static final class Nearer extends Goal {
        private final TallTale tale;
        private int wait;

        Nearer(TallTale tale) {
            this.tale = tale;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() { return tale.getTarget() != null && tale.getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { tale.getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity target = tale.getTarget();
            if (target == null) return;
            tale.getLookControl().setLookAt(target, 30, 30);
            if (wait > 0) wait--;
            double far = tale.distanceTo(target) - target.getBbWidth() / 2;
            if (far < tale.near() && wait == 0 && !tale.acts().busy() && tale.hasLineOfSight(target)) {
                tale.getNavigation().stop();
                tale.turnTo(target.position());
                tale.yBodyRot = tale.getYRot();
                tale.acts().start(SWAT);
                wait = 34;
                return;
            }
            Vec3 way = tale.getDeltaMovement().multiply(1, 0, 1), ahead = way.lengthSqr() < 1.0E-4 ? target.position().subtract(tale.position()).multiply(1, 0, 1).normalize() : way.normalize();
            if (tale.watched() || far < tale.near() * 0.8 || lit(ahead)) tale.getNavigation().stop();
            else if (tale.tickCount % 8 == 0) tale.getNavigation().moveTo(target, 1.0);
        }

        private boolean lit(Vec3 ahead) {
            Level level = tale.level();
            int there = level.getBrightness(LightLayer.BLOCK, net.minecraft.core.BlockPos.containing(tale.position().add(ahead.scale(1.3)).add(0, 0.5, 0)));
            return there >= LongArms.LIGHT && there >= level.getBrightness(LightLayer.BLOCK, tale.blockPosition());
        }
    }
}

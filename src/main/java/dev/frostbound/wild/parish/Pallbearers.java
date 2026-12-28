package dev.frostbound.wild.parish;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.glacier.Footing;
import dev.frostbound.wild.parish.Room.Fit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * Four figures, carved to carry a tomb that was never needed. The frost has burst the stone and kept the cloth; under the hoods there is nobody, and in the coffin of ice there is nobody either, only cold. They still carry it. They
 * walk in step, the one in front on the right has the bell, and it is he who says where to.
 *
 * <p>They are one creature with four bodies and one attack. The bell tolls once; two lines in the snow show the way they are going to take; then they run, the coffin in front of them. Whoever stands in the way is struck by it and shoved a step back. If it
 * strikes a wall or a tree instead, they are stunned. When they stop, those in front kneel, the lid flies open, and cold hands take whoever is right in front of it by the ankles, for three seconds at most. A blow of a friend on the
 * coffin shuts the lid at once; whoever is held can strike themselves free.
 *
 * <p>Each of the four can fall. With three one corner drags, and they no longer run straight. Two cannot carry it: they let it down and kneel beside it. Because it is so long they turn slowly, walk sideways where they cannot turn,
 * and never put a corner of it into a wall or a foot over an edge ({@link Room}).
 */
public class Pallbearers extends WildMonster {
    static final Act KNELL = Act.still("attack.knell", 30), RAM = Act.looping("attack.ram", 24, true), OPEN = Act.still("attack.open", 14), GRASP = Act.still("attack.grasp", 60), CLOSE = Act.still("attack.close", 22),
        CRASH = Act.still("misc.crash", 56), NUDGE = Act.moving("attack.nudge", 14), DROP = Act.still("misc.drop", 28), LAST = Act.still("attack.last", 68);
    private static final RawAnimation WAKE = RawAnimation.begin().thenLoop("misc.wake");
    private static final EntityDataAccessor<Integer> FALLEN = SynchedEntityData.defineId(Pallbearers.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(Pallbearers.class, EntityDataSerializers.BOOLEAN);
    /** Dark enough to be seen on snow. */
    private static final DustParticleOptions TRACK = new DustParticleOptions(0x4A5F69, 1.1F);

    /** What each of them can take. */
    static final float LIFE = 10;
    /** Until this tick of the toll they turn; then it is decided where they run. */
    static final int FIXED = 15;
    private static final double PACE = 0.5, RUN = 9, VEER = 2.4, NOSE = 1.45;
    /** They gather way and lose it again: so many ticks it takes for the nine blocks. */
    private static final int STEPS = 21;
    /** How far ahead of the middle the coffin ends while they run, how far to both sides somebody is in the way of the four, and how hard it shoves. */
    static final double FRONT = 1.55;
    private static final double LANE = 0.86, SHOVE = 0.42;
    /** How far the hands reach from the middle, how wide in degrees, and how many people there are hands for. */
    private static final double REACH = 3.7, WIDE = 74;
    private static final int HANDS = 2, SLOW = 4;
    private static final double RAMS = 0.8, COLD = 0.35;

    private final Part[] parts;
    private final float[] lives = {LIFE, LIFE, LIFE, LIFE};
    /** How much higher than the middle each of them stands, on the clients: they do not float over a step. */
    final float[] lift = new float[4], liftOld = new float[4];
    private final List<ColdGrasp> grasps = new ArrayList<>();
    private final List<Vec3> track = new ArrayList<>();
    private Fit end = Fit.YES;
    /** Whom the bell tolls for. */
    private @Nullable LivingEntity whom;
    private int blocked, swerving;
    private Vec3 swerve = Vec3.ZERO;

    public Pallbearers(EntityType<? extends Pallbearers> type, Level level) {
        super(type, level);
        moveControl = new Procession(this);
        setPathfindingMalus(PathType.WATER, -1);
        setPathfindingMalus(PathType.LAVA, -1);
        xpReward = 16;
        parts = new Part[7];
        for (int k = 0; k < 4; k++) parts[k] = new Part(this, k, 0.62F, 1.85F);
        for (int k = 4; k < 7; k++) parts[k] = new Part(this, k, 0.95F, 0.75F);
        if (!level.isClientSide()) setId(getId());                                                              // a player's side has no number yet, it comes with the packet
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 4 * LIFE).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {KNELL, RAM, OPEN, GRASP, CLOSE, CRASH, NUDGE, DROP, LAST}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FALLEN, 0);
        data.define(DOWN, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new Goal() {                                                                      // a wake is kept where the coffin is
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return isDown(); }
            @Override public void start() { getNavigation().stop(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1, true));
    }

    @Override protected int rest() { return isDown() ? 60 : 130 + random.nextInt(50); }
    @Override protected RawAnimation loop() { return isDown() ? WAKE : IDLE; }

    /** A bit for each of them who is no longer there. */
    public int fallen() { return entityData.get(FALLEN); }
    public boolean stands(int k) { return (fallen() & 1 << k) == 0; }
    public int standing() { return 4 - Integer.bitCount(fallen()); }
    /** The coffin is on the ground, and stays there. */
    public boolean isDown() { return entityData.get(DOWN); }
    /** The corner that drags, or -1. */
    public int drags() {
        if (standing() != 3) return -1;
        for (int k = 0; k < 4; k++) if (!stands(k)) return k;
        return -1;
    }

    List<ColdGrasp> grasps() { return grasps; }
    List<Vec3> track() { return track; }
    Part part(int k) { return parts[k]; }

    // ------------------------------------------------------------------------- they come
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        for (int k = 0; k < 8; k++) {
            float yaw = getYRot() + 45 * k;
            if (Room.fits(level, this, position(), yaw, 0) != Fit.YES) continue;
            setYRot(yaw);
            break;
        }
        yBodyRot = yHeadRot = getYRot();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    // ------------------------------------------------------------------------- how one walks with something that long
    /** Turns no faster than four can walk round it, and walks sideways in the meantime. */
    private static final class Procession extends MoveControl<Pallbearers> {
        Procession(Pallbearers mob) { super(mob); }

        @Override
        public void tick() {
            Vec3 way = Vec3.ZERO;
            if (operation == Operation.MOVE_TO) {
                operation = Operation.WAIT;
                way = new Vec3(wantedX - mob.getX(), 0, wantedZ - mob.getZ());
            }
            if (mob.swerving > 0) {
                mob.swerving--;
                way = mob.swerve;
            }
            if (way.lengthSqr() < 0.01 || mob.isDown() || mob.acts().still()) {
                mob.setZza(0);
                mob.setXxa(0);
                return;
            }
            float want = Room.toward(Vec3.ZERO, way), off = Math.abs(Mth.wrapDegrees(want - mob.getYRot()));
            boolean turned = mob.swerving > 0 || mob.turn(want, SLOW);
            double speed = speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * (mob.standing() < 4 ? 0.75 : 1) * (off > 100 && turned ? 0.25 : off > 40 ? 0.6 : 1);
            Vec3 d = way.normalize();
            mob.setSpeed((float) speed);
            mob.setZza((float) (d.dot(Vec3.directionFromRotation(0, mob.getYRot())) * speed));
            mob.setXxa((float) (d.dot(Vec3.directionFromRotation(0, mob.getYRot() - 90)) * speed));
        }
    }

    /** The coffin says where they look, all of them. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override public void clientTick() { yBodyRot = yHeadRot = getYRot(); }
        };
    }

    /** False if the coffin would strike something. */
    private boolean turn(float want, float most) {
        float next = Mth.approachDegrees(getYRot(), want, most);
        if (Math.abs(Mth.wrapDegrees(next - getYRot())) < 0.01) return true;
        if (fits(position(), next) != Fit.YES && fits(position(), getYRot()) == Fit.YES) return false;
        setYRot(next);
        yBodyRot = yHeadRot = next;
        return true;
    }

    Fit fits(Vec3 middle, float yaw) { return Room.fits(level(), this, middle, yaw, fallen()); }

    /** Not one of them steps into a wall or over an edge, wherever the others would like to go. */
    @Override
    public void move(MoverType type, Vec3 way) {
        if (type == MoverType.SELF && level() instanceof ServerLevel && isAlive() && way.horizontalDistanceSqr() > 1.0E-7) {
            if (isDown()) way = new Vec3(0, way.y, 0);
            else if (onGround()) way = held(way);
        }
        super.move(type, way);
    }

    private Vec3 held(Vec3 way) {
        float yaw = getYRot();
        Vec3 from = position();
        if (fits(from.add(way.x, 0, way.z), yaw) == Fit.YES || fits(from, yaw) != Fit.YES) {
            blocked = Math.max(0, blocked - 1);
            return way;
        }
        blocked++;
        boolean x = Math.abs(way.x) > 0.005 && fits(from.add(way.x, 0, 0), yaw) == Fit.YES, z = Math.abs(way.z) > 0.005 && fits(from.add(0, 0, way.z), yaw) == Fit.YES;
        if (x && (!z || Math.abs(way.x) >= Math.abs(way.z))) return new Vec3(way.x, way.y, 0);
        return z ? new Vec3(0, way.y, way.z) : new Vec3(0, way.y, 0);
    }

    /** They have run into something they do not get past: a few steps to where there is room, and then on. */
    private void roundIt() {
        blocked = 0;
        LivingEntity target = getTarget();
        Vec3 to = target == null ? getForward() : target.position().subtract(position()).multiply(1, 0, 1).normalize(), best = null;
        double worth = -9;
        for (int k = 0; k < 16; k++) {
            Vec3 d = Vec3.directionFromRotation(0, 22.5F * k);
            boolean free = true;
            for (double s = 0.5; s <= 2 && free; s += 0.5) free = fits(position().add(d.scale(s)), getYRot()) == Fit.YES;
            double much = d.dot(to) + 0.4 * random.nextDouble();
            if (!free || much <= worth) continue;
            worth = much;
            best = d;
        }
        if (best == null) return;
        swerve = best.scale(4);
        swerving = 28;
        getNavigation().stop();
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isDown() || acts().still()) return;
        if (blocked > 14) roundIt();
        int k = drags();
        if (k >= 0 && getDeltaMovement().horizontalDistanceSqr() > 0.0004 && tickCount % 6 == 0) {
            Vec3 at = Room.slot(position(), getYRot(), k);
            dust(level, at, 5);
            if (tickCount % 18 == 0) playSound(ParishLife.DRAG.get(), 0.7F, 1);
        }
    }

    // ------------------------------------------------------------------------- the attack
    @Override
    protected boolean ready(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        double far = to.horizontalDistance(), off = Math.abs(Mth.wrapDegrees(Room.toward(position(), target.position()) - getYRot()));
        if (isDown()) return far < REACH - 0.4 && off < WIDE / 2 && Math.abs(to.y) < 1.6;
        return far > 3.4 && far < RUN + 1 && Math.abs(to.y) < 2.2 && off < 70 && onGround() && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (getTarget() == null || acts().still()) return false;
        if (isDown()) {
            acts().start(LAST);
            return true;
        }
        if (!onGround()) return false;
        track.clear();
        whom = getTarget();
        acts().start(KNELL);
        return true;
    }

    /** They do not run for nobody. Whoever has only stepped aside is still there. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act != KNELL && act != RAM || whom != null && whom.isAlive() && !whom.isRemoved() && whom.level() == level && canAttack(whom) && whom.distanceToSqr(this) < 32 * 32);
    }

    /** The ground is gone from under them, or whoever they were after: nobody is held any longer. */
    @Override
    protected void letItBe() {
        letGo();
        track.clear();
        whom = null;
    }

    /** Where they are going to run: straight ahead, or, if one of them is missing, in a bow toward the corner that drags. It ends where they do not fit anymore. */
    private void decide() {
        track.clear();
        end = Fit.YES;
        Vec3 at = position();
        float yaw = getYRot();
        int k = drags();
        for (int i = 0; i < STEPS; i++) {
            yaw += veer(k);
            Vec3 next = at.add(Vec3.directionFromRotation(0, yaw).scale(pace(i)));
            double y = Room.ground(level(), next.x, at.y, next.z);
            Fit fit = Double.isFinite(y) ? fits(next = new Vec3(next.x, y, next.z), yaw) : Double.isNaN(y) ? Fit.EDGE : Fit.WALL;
            if (fit != Fit.YES) {
                end = fit;
                break;
            }
            track.add(at = next);
        }
    }

    static double pace(int step) { return Math.min(PACE, 0.14 + 0.12 * Math.min(step, STEPS - 1 - step)); }

    private static float veer(int missing) { return missing < 0 ? 0 : (float) (Room.SLOTS[missing][0] > 0 ? -VEER : VEER); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == KNELL) {
            LivingEntity target = getTarget();
            if (gone < FIXED && target != null) turn(Room.toward(position(), target.position()), 6);
            if (gone == 3) playSound(ParishLife.KNELL.get(), 2, 1);
            if (gone == 21) playSound(ParishLife.CLOSE.get(), 0.4F, 1.4F);                                         // something in there wants to come along
            if (gone >= FIXED && (gone - FIXED) % 3 == 0) {
                if (gone == FIXED) decide();
                lines(level);
            }
        } else if (act == RAM) run(level, gone);
        else if (act == OPEN) {
            if (gone == 4) playSound(ParishLife.OPEN.get(), 1.4F, 1);
            if (gone >= 5) level.sendParticles(ParticleTypes.SNOWFLAKE, nose().x, nose().y + 0.4, nose().z, 6, 0.5, 0.3, 0.5, 0.05);
        } else if (act == GRASP) {
            if (gone == 4) grasp(level);
            holds(level, gone, 12);
            if (gone > 8 && grasps.isEmpty()) acts().start(CLOSE);
        } else if (act == CLOSE) {
            if (gone == 0) letGo();
            if (gone == 6) playSound(ParishLife.CLOSE.get(), 1.3F, 1);
        } else if (act == CRASH) {
            if (gone == 0) playSound(ParishLife.CRASH.get(), 1.5F, 1);
            if (gone % 10 == 5) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.9, getZ(), 6, 0.7, 0.2, 0.7, 0.02);
        } else if (act == NUDGE && gone == 5) playSound(ParishLife.STEP.get(), 0.8F, 0.7F);
        else if (act == DROP && gone == 7) {
            playSound(ParishLife.DROP.get(), 1.5F, 1);
            for (double ahead = -1; ahead <= 1; ahead += 0.5) dust(level, Room.at(position(), getYRot(), 0, ahead), 8);
        } else if (act == LAST) {
            if (gone == 5 || gone == 9) playSound(ParishLife.CLOSE.get(), 0.5F, 1.4F);
            if (gone == 16) playSound(ParishLife.OPEN.get(), 1.3F, 1);
            if (gone == 23) grasp(level);
            holds(level, gone, 30);
            if (gone >= 58) letGo();
            if (gone == 62) playSound(ParishLife.CLOSE.get(), 1.3F, 1);
        }
    }

    private Vec3 nose() { return Room.at(position(), getYRot(), 0, NOSE).add(0, 1.2, 0); }

    /** As the runners of a hearse would leave them. */
    private void lines(ServerLevel level) {
        Vec3 last = position();
        for (int i = 0; i < track.size(); i++) {
            Vec3 at = track.get(i);
            float yaw = Room.toward(last, at);
            last = at;
            for (double aside : new double[] {-0.75, 0.75}) {
                Vec3 p = Room.at(at, yaw, aside, 1.2);
                double y = Room.ground(level, p.x, at.y, p.z);
                if (Double.isFinite(y)) level.sendParticles(TRACK, p.x, y + 0.1, p.z, 1, 0.03, 0.01, 0.03, 0);
            }
        }
    }

    private void run(ServerLevel level, int gone) {
        if (gone == 0 && track.isEmpty() || gone >= track.size()) {
            stops(gone > 2 && end == Fit.WALL);
            return;
        }
        Vec3 before = position(), way = track.get(gone).subtract(before);
        float yaw = getYRot() + veer(drags() >= 0 && way.horizontalDistance() > 0.05 && Math.abs(Mth.wrapDegrees(Room.toward(before, track.get(gone)) - getYRot())) > 0.5 ? drags() : -1);
        if (fits(new Vec3(track.get(gone).x, getY(), track.get(gone).z), yaw) == Fit.WALL) {                         // somebody has put something there since
            stops(gone > 2);
            return;
        }
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        double step = way.horizontalDistance(), free = step;
        List<LivingEntity> met = new ArrayList<>();
        for (LivingEntity one : Blows.around(this, Room.at(before, yaw, 0, FRONT), 1.6, 2)) {                      // no farther than to where the ice touches them
            Vec3 to = one.position().subtract(before);
            double on = to.dot(ahead) - FRONT - one.getBbWidth() / 2, aside = Math.abs(to.x * ahead.z - to.z * ahead.x) - one.getBbWidth() / 2;
            if (on > step || aside > LANE || to.dot(ahead) < -0.3) continue;
            met.add(one);
            free = Math.clamp(on, 0, free);
        }
        double goes = step < 1.0E-4 ? 0 : free / step;
        move(MoverType.SELF, new Vec3(way.x * goes, 0, way.z * goes));
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (gone % 4 == 0) playSound(ParishLife.RUN.get(), 0.9F, 1);
        dust(level, position(), 3);
        for (LivingEntity one : met) if (blow(level, one, RAMS)) Footing.push(level, one, ahead.scale(SHOVE), 1.6);
        if (!met.isEmpty()) stops(false);
        else if (position().subtract(before).horizontalDistance() < step * 0.4) stops(gone > 2);
    }

    private void stops(boolean hard) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        acts().start(hard ? CRASH : OPEN);
    }

    /** Whoever is still standing right in front of it. They are held where they are, and not moved by an inch. */
    private void grasp(ServerLevel level) {
        playSound(ParishLife.HANDS.get(), 1.3F, 1);
        Blows.before(this, REACH, WIDE).stream().filter(one -> !one.isPassenger() && Math.abs(one.getY() - getY()) < 1.7 && hasLineOfSight(one) && !isHeld(one)).sorted(Comparator.comparingDouble(this::distanceToSqr)).limit(HANDS)
            .forEach(one -> {
                ColdGrasp hands = new ColdGrasp(level, this, one);
                grasps.add(hands);
                level.addFreshEntity(hands);
                Blows.chill(one, 4, this);
            });
        if (!grasps.isEmpty()) playSound(ParishLife.HOLD.get(), 1, 1);
    }

    static boolean isHeld(LivingEntity one) {
        var speed = one.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(ColdGrasp.HELD);
    }

    private void holds(ServerLevel level, int gone, int from) {
        grasps.removeIf(Entity::isRemoved);
        if (gone < from || (gone - from) % 18 != 0) return;
        for (ColdGrasp one : List.copyOf(grasps)) if (one.victim() != null) blow(level, one.victim(), COLD);
    }

    /** It hurts and throws nobody anywhere, least of all over an edge. Only the coffin shoves, by one step and where there is ground: whoever does not run then is still there when the lid opens. */
    private boolean blow(ServerLevel level, LivingEntity one, double times) {
        Vec3 was = one.getDeltaMovement();
        boolean hurt = Blows.strike(level, this, one, times, position(), 0);
        one.setDeltaMovement(0, Math.min(was.y, 0), 0);
        one.needsSync = true;
        return hurt;
    }

    private void letGo() {
        for (ColdGrasp one : List.copyOf(grasps)) one.discard();
        grasps.clear();
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == KNELL) acts().start(RAM);
        else if (act == RAM) acts().start(OPEN);
        else if (act == OPEN) acts().start(GRASP);
        else if (act == GRASP) acts().start(CLOSE);
        else if (act == LAST) letGo();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (acts().busy()) return false;
        boolean hurt = super.doHurtTarget(level, target);
        acts().start(NUDGE);
        if (hurt && target instanceof LivingEntity one) Footing.steady(level, one);
        return hurt;
    }

    // ------------------------------------------------------------------------- they are struck
    /** A blow from nowhere in particular is for the nearest of them. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        Vec3 from = source.getSourcePosition() == null ? position() : source.getSourcePosition();
        int best = -1;
        for (int k = 0; k < 4; k++) if (stands(k) && (best < 0 || parts[k].distanceToSqr(from) < parts[best].distanceToSqr(from))) best = k;
        return best >= 0 && strike(level, best, source, amount);
    }

    /** @param at 0 to 3 one of them, 4 to 6 the coffin */
    boolean strikePart(ServerLevel level, int at, DamageSource source, float amount) {
        if (!isAlive() || source.getEntity() == this) return false;
        Entity by = source.getEntity();
        for (ColdGrasp one : List.copyOf(grasps)) if (one.victim() == by && by != null) {
            if (one.pull()) one.discard();
            return hurtServer(level, source, amount);
        }
        boolean open = acts().is(GRASP) || acts().is(OPEN) || acts().is(LAST);
        if (at >= 4) {
            if (by == null || by instanceof LivingEntity one && Blows.ownSide(one)) return false;
            if (open && !grasps.isEmpty() || acts().is(GRASP)) {                                                  // somebody helps
                letGo();
                if (isDown()) acts().stop();
                else acts().start(CLOSE);
                playSound(ParishLife.CLOSE.get(), 1.4F, 1.1F);
                return true;
            }
            playSound(ParishLife.CRASH.get(), 0.4F, 1.6F);                                                        // it is only ice, and there is a lot of it
            return hurtServer(level, source, amount * 0.5F);
        }
        return stands(at) ? strike(level, at, source, amount) : hurtServer(level, source, amount);
    }

    private boolean strike(ServerLevel level, int k, DamageSource source, float amount) {
        if (acts().is(CRASH)) amount *= 1.5F;
        float before = getHealth();
        boolean hurt = super.hurtServer(level, source, Math.min(amount, lives[k]));                               // one blow is for one of them
        float took = before - getHealth();
        if (took <= 0) return hurt;
        lives[k] -= took;
        if (lives[k] < 0.05F) falls(level, k);
        return hurt;
    }

    private void falls(ServerLevel level, int k) {
        lives[k] = 0;
        entityData.set(FALLEN, fallen() | 1 << k);
        Vec3 at = Room.slot(position(), getYRot(), k);
        playSound(ParishLife.FALL.get(), 1.2F, 1);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BLACK).defaultBlockState()), at.x, at.y + 1, at.z, 40, 0.2, 0.5, 0.2, 0.05);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 1, at.z, 16, 0.2, 0.5, 0.2, 0.05);
        if (!isAlive()) return;
        float left = 0;
        for (float one : lives) left += one;
        setHealth(left);
        if (standing() >= 3 || isDown()) return;
        letGo();
        entityData.set(DOWN, true);
        getNavigation().stop();
        acts().start(DROP);
    }

    /** What is left of them is a heap of cloth, and a lid that closes. */
    @Override
    protected void tickDeath() {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        for (int k = 0; k < 4; k++) if (stands(k)) dust(level, Room.slot(position(), getYRot(), k), 12);
        for (double ahead = -1; ahead <= 1; ahead += 0.4) {
            Vec3 at = Room.at(position(), getYRot(), 0, ahead);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.5, at.z, 24, 0.3, 0.3, 0.3, 0.05);
        }
        remove(RemovalReason.KILLED);
    }

    @Override
    public void die(DamageSource source) {
        letGo();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) letGo();
        super.remove(reason);
    }

    private static void dust(ServerLevel level, Vec3 at, int how) { level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), at.x, at.y + 0.1, at.z, how, 0.3, 0.05, 0.3, 0.05); }

    @Override protected void playStepSound(BlockPos pos, BlockState on) { playSound(ParishLife.STEP.get(), 0.7F, 1); }

    // ------------------------------------------------------------------------- four bodies and a coffin
    @Override
    public void tick() {
        super.tick();
        place();
        if (!level().isClientSide()) return;
        for (int k = 0; k < 4; k++) {
            liftOld[k] = lift[k];
            Vec3 at = Room.slot(position(), getYRot(), k);
            double y = Room.ground(level(), at.x, getY(), at.z);
            lift[k] += ((Double.isFinite(y) ? (float) (y - getY()) : 0) - lift[k]) * 0.4F;
        }
    }

    private void place() {
        for (Part part : parts) {
            Vec3 at = part.which < 4 ? Room.slot(position(), getYRot(), part.which) : Room.at(position(), getYRot(), 0, (part.which - 5) * 0.86).add(0, isDown() ? 0.05 : 1.2, 0);
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(at);
        }
    }

    static final class Part extends PartEntity<Pallbearers> {
        final int which;
        private final net.minecraft.world.entity.EntityDimensions size;

        Part(Pallbearers whose, int which, float wide, float high) {
            super(whose);
            this.which = which;
            size = net.minecraft.world.entity.EntityDimensions.scalable(wide, high);
            refreshDimensions();
        }

        @Override public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) { return size; }
        @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
        @Override protected void readAdditionalSaveData(ValueInput input) {}
        @Override protected void addAdditionalSaveData(ValueOutput output) {}
        @Override public boolean shouldBeSaved() { return false; }
        @Override public boolean isPickable() { return getParent().isAlive() && (which >= 4 || getParent().stands(which)); }
        @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return getParent().strikePart(level, which, source, amount); }
    }

    /** One strikes one of them, never all of them. */
    @Override public boolean isPickable() { return false; }
    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    /** The bodies are known to both sides by the numbers after its own, as those of the dragon are. */
    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int k = 0; k < parts.length; k++) parts[k].setId(id + k + 1);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setId(packet.getId());
        place();
    }

    // ------------------------------------------------------------------------- saved
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        for (int k = 0; k < 4; k++) output.putFloat("life_" + k, lives[k]);
        output.putBoolean("down", isDown());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int gone = 0;
        for (int k = 0; k < 4; k++) if ((lives[k] = input.getFloatOr("life_" + k, LIFE)) <= 0) gone |= 1 << k;
        entityData.set(FALLEN, gone);
        entityData.set(DOWN, input.getBooleanOr("down", false));
    }
}

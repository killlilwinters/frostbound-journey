package dev.frostbound.wild.sleighbell;

import dev.frostbound.registry.ModSounds;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Two hounds of a sleigh that never came home, and the trace that is still between them. They take up their places left and right of a line that goes through their victim. All bells of the wood fall silent. Then they run
 * past on both sides, and the rope takes away whatever stands between them. Whoever jumps lets it pass below. Whoever has a tree in front of them sees what happens to hounds whose rope catches on it.
 *
 * <p>One of the two thinks for both: the one whose number is smaller. If one of them dies, the other howls, drags the loose end along, and looks for somebody else who has lost theirs.
 */
public class TraceHound extends WildMonster {
    static final Act BITE = Act.moving("attack.bite", 10), WAIT = Act.looping("misc.idle", 110, true), BRACE = Act.still("attack.brace", 28), RUN = Act.looping("attack.run", 40, true), HALT = Act.still("attack.halt", 18), STUNNED = Act.still("attack.stunned", 60),
        HOWL = Act.still("attack.howl", 40);
    private static final EntityDataAccessor<Integer> PARTNER = SynchedEntityData.defineId(TraceHound.class, EntityDataSerializers.INT), TRIPPED = SynchedEntityData.defineId(TraceHound.class, EntityDataSerializers.INT);
    /** How long the rope is, how high it runs above the ground, and how far each of them keeps from the line in the middle. */
    static final double ROPE = 5, HIGH = 0.5, LANE = 1.7;
    /** How far before their victim they begin, how far they run altogether, and how fast. */
    private static final double START = 6.5, FAR = 13;
    private static final double SPEED = 0.62;
    /** So long somebody lies in the snow, and so long they are dragged. */
    static final int LIES = 26, DRAG = 7;

    private @Nullable UUID partner;
    private int lost;
    /** What the leading one knows about a run. */
    private Vec3 way = Vec3.ZERO;
    private final List<LivingEntity> down = new ArrayList<>();
    private final ArrayDeque<Integer> news = new ArrayDeque<>();
    /** What each one knows for itself. */
    private Vec3 start = Vec3.ZERO, before = Vec3.ZERO;
    private int blocked;
    /** How tight the rope is, from 0 to 1, now and a tick ago. Only for those who look at it. */
    private float taut, tautBefore;

    public TraceHound(EntityType<? extends TraceHound> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 8).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override protected Act[] repertoire() { return new Act[] {BITE, WAIT, BRACE, RUN, HALT, STUNNED, HOWL}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PARTNER, 0);
        data.define(TRIPPED, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new Together(this));
    }

    // ------------------------------------------------------------------------- two of them
    public @Nullable TraceHound partner() { return level().getEntity(entityData.get(PARTNER)) instanceof TraceHound other && other.isAlive() && other != this ? other : null; }

    boolean leads() {
        TraceHound other = partner();
        return other != null && getUUID().compareTo(other.getUUID()) < 0;
    }

    void pair(TraceHound other) {
        partner = other.getUUID();
        other.partner = getUUID();
        entityData.set(PARTNER, other.getId());
        other.entityData.set(PARTNER, getId());
        lost = other.lost = 0;
    }

    private record Second(TraceHound first) implements SpawnGroupData {}

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group instanceof Second ? null : group);
        if (group instanceof Second || reason == EntitySpawnReason.CONVERSION) return result;
        TraceHound other = SleighBellLife.TRACE_HOUND.get().create(level.getLevel(), reason);
        if (other == null) return result;
        BlockPos beside = Footing.near(level, blockPosition().offset(random.nextBoolean() ? 2 : -2, 0, random.nextInt(3) - 1), 2, 2, 1);
        other.snapTo(beside == null ? position() : Vec3.atBottomCenterOf(beside), getYRot(), 0);
        other.finalizeSpawn(level, difficulty, reason, new Second(this));
        level.addFreshEntityWithPassengers(other);
        pair(other);
        return result;
    }

    /** They stay together, for they have to. */
    private static final class Together extends net.minecraft.world.entity.ai.goal.Goal {
        private final TraceHound hound;

        Together(TraceHound hound) {
            this.hound = hound;
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            TraceHound other = hound.partner();
            return other != null && !hound.leads() && hound.getTarget() == null && hound.distanceToSqr(other) > 3.2 * 3.2;
        }

        @Override
        public boolean canContinueToUse() {
            TraceHound other = hound.partner();
            return other != null && hound.getTarget() == null && hound.distanceToSqr(other) > 2 * 2 && !hound.getNavigation().isDone();
        }

        @Override
        public void start() {
            TraceHound other = hound.partner();
            if (other != null) hound.getNavigation().moveTo(other, 1.15);
        }

        @Override public void stop() { hound.getNavigation().stop(); }
    }

    private void bond(ServerLevel level) {
        TraceHound other = partner();
        if (other != null) {
            lost = 0;
            LivingEntity theirs = other.getTarget();
            if (getTarget() == null && theirs != null && theirs.isAlive() && canAttack(theirs)) setTarget(theirs);
            return;
        }
        if (tickCount % 20 != 0) return;
        if (partner != null) {                                                                                    // it may still be asleep in the next chunk
            if (level.getEntity(partner) instanceof TraceHound again && again.isAlive()) pair(again);
            else if (++lost > 10) partner = null;
        } else if (!acts().busy()) level.getEntitiesOfClass(TraceHound.class, getBoundingBox().inflate(16, 6, 16), one -> one != this && one.isAlive() && one.partner == null).stream().findFirst().ifPresent(this::pair);
    }

    /** The other one is no more. */
    private void alone() {
        partner = null;
        entityData.set(PARTNER, 0);
        errand().forget();
        if (isAlive()) acts().start(HOWL);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy()) mourn();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) mourn();
        super.die(source);
    }

    private void mourn() {
        if (level().getEntity(entityData.get(PARTNER)) instanceof TraceHound other && getUUID().equals(other.partner)) other.alone();
        partner = null;
        entityData.set(PARTNER, 0);
    }

    // ------------------------------------------------------------------------- the attack
    @Override protected int rest() { return 150 + random.nextInt(60); }

    @Override
    protected boolean ready(LivingEntity target) {
        TraceHound other = partner();
        return other != null && leads() && !other.acts().busy() && !other.errand().busy() && target.onGround() && !target.isPassenger() && distanceToSqr(target) < 16 * 16 && Math.abs(getY() - target.getY()) < 3 && hasLineOfSight(target);
    }

    /** Five ways to come at somebody, the shortest first. On each there has to be ground for both of them, and a way to where they begin. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        TraceHound other = partner();
        if (target == null || other == null) return false;
        Vec3 at = target.position(), from = at.subtract(position().add(other.position()).scale(0.5)).multiply(1, 0, 1).normalize();
        if (from.lengthSqr() < 0.5) from = getForward().multiply(1, 0, 1).normalize();
        int tried = 0;
        for (float turn : new float[] {0, 0.6F, -0.6F, 1.3F, -1.3F, 2.2F, -2.2F}) {
            Vec3 along = from.yRot(turn), side = new Vec3(-along.z, 0, along.x);
            Vec3 right = lane(level, at, along, side.scale(LANE)), left = lane(level, at, along, side.scale(-LANE));
            if (right == null || left == null || !Footing.clear(level, right.add(0, HIGH + 0.2, 0), left.add(0, HIGH + 0.2, 0), this)) continue;
            boolean cross = position().distanceToSqr(right) + other.position().distanceToSqr(left) > position().distanceToSqr(left) + other.position().distanceToSqr(right);
            Vec3 mine = cross ? left : right, theirs = cross ? right : left;
            if (goThen(mine, mine.add(along), 1.35, () -> arrived(this)) && other.goThen(theirs, theirs.add(along), 1.35, () -> arrived(other))) return true;
            errand().forget();
            getNavigation().stop();
            if (++tried == 3) return false;                                                                        // looking for ways is work
        }
        return false;
    }

    /** Where one of them begins, or null if it could not run past there. */
    private static @Nullable Vec3 lane(ServerLevel level, Vec3 at, Vec3 along, Vec3 aside) {
        BlockPos p = Footing.near(level, BlockPos.containing(at.add(aside)), 1, 2, 1), first = null;
        if (p == null) return null;
        int y = p.getY();
        for (double d = 0; d <= START; d += 0.5) {
            Vec3 spot = at.add(aside).subtract(along.scale(d));
            BlockPos q = Footing.near(level, BlockPos.containing(spot.x, y, spot.z), 1, 1, 1);
            if (q == null) return null;
            y = q.getY();
            first = q;
        }
        Vec3 spot = at.add(aside).subtract(along.scale(START));
        return new Vec3(spot.x, first.getY(), spot.z);
    }

    private static void arrived(TraceHound one) {
        TraceHound other = one.partner();
        if (other == null) return;
        if (!other.acts().is(WAIT)) {
            if (other.errand().busy()) one.acts().start(WAIT);
            return;
        }
        one.acts().start(BRACE);
        other.acts().start(BRACE);
    }

    /** One of them has not found its place. Then the other one need not wait. */
    @Override
    protected void letItBe() {
        TraceHound other = partner();
        if (other == null) return;
        other.errand().forget();
        if (other.acts().is(WAIT)) other.acts().stop();
    }

    /** It takes two for this, and somebody it is meant for. Once they run they run. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        TraceHound other = partner();
        if (act == WAIT) return other != null && (other.errand().busy() || other.acts().is(WAIT));
        if (act != BRACE) return true;
        LivingEntity target = leads() || other == null ? getTarget() : other.getTarget();
        return other != null && (other.acts().is(BRACE) || other.acts().is(RUN)) && target != null && target.isAlive();
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == BRACE) brace(level, gone);
        else if (act == RUN) run(level, gone);
        else if (act == HALT) halt(level, gone);
        else if (act == STUNNED) {
            if (gone % 10 == 5) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.9, getZ(), 3, 0.3, 0.1, 0.3, 0.01);
        } else if (act == HOWL && gone == 8) playSound(SleighBellLife.HOWL.get(), 1.4F, 1);
    }

    private void face(Vec3 along) {
        float yaw = (float) Math.toDegrees(Math.atan2(along.z, along.x)) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private void brace(ServerLevel level, int gone) {
        TraceHound other = partner();
        if (other == null || !leads()) return;
        LivingEntity target = getTarget();
        if (gone == 0) {
            playSound(SleighBellLife.HUSH.get(), 1.5F, 1);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 24 * 24) {
                one.connection.send(new ClientboundStopSoundPacket(ModSounds.SLEIGH_BELL.getId(), null));
                one.connection.send(new ClientboundStopSoundPacket(SleighBellLife.JINGLE.getId(), null));
            }
        }
        if (gone < 12 && (target != null || gone == 0)) {                                                          // after that they do not change their minds
            Vec3 to = target == null ? getForward() : target.position().subtract(position().add(other.position()).scale(0.5));
            way = to.multiply(1, 0, 1).normalize();
            face(way);
            other.face(way);
        }
        if (gone >= 12 && gone % 4 == 0) for (TraceHound one : List.of(this, other)) Blows.line(level, one.position().add(way), one.position().add(way.scale(FAR)), ParticleTypes.SNOWFLAKE, 0.8);
    }

    private void run(ServerLevel level, int gone) {
        TraceHound other = partner();
        if (other == null || !other.acts().is(RUN)) {
            acts().stop();
            return;
        }
        if (gone == 0) {
            start = before = position();
            blocked = 0;
            if (leads()) {
                down.clear();
                playSound(SleighBellLife.RUN.get(), 1.2F, 1);
            } else way = other.way;
        }
        face(way);
        blocked = gone > 4 && position().subtract(before).multiply(1, 0, 1).length() < SPEED * 0.35 ? blocked + 1 : 0;
        before = position();
        double fast = SPEED * Math.min(1, (gone + 1) / 5.0);                                                        // they have to get going, and they have a rope to pull
        setDeltaMovement(way.x * fast, getDeltaMovement().y, way.z * fast);
        if (gone % 2 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX(), getY() + 0.1, getZ(), 3, 0.2, 0.05, 0.2, 0.05);
        if (!leads()) return;
        Vec3 a = rope(), b = other.rope();
        if (blocked > 1 || other.blocked > 1 || a.distanceTo(b) > ROPE + 1.2 || !Footing.clear(level, a, b, this)) {
            snag(level, other);
            return;
        }
        for (LivingEntity one : Blows.around(this, a.lerp(b, 0.5).subtract(0, HIGH, 0), a.distanceTo(b) / 2 + 1, 1.5)) if (!down.contains(one) && !one.isPassenger() && one != other && caught(one, a, b)) trip(level, one);
        for (LivingEntity one : down) drag(level, one);
        if (position().subtract(start).multiply(1, 0, 1).length() > FAR || cliff(level) || other.cliff(level)) {
            acts().start(HALT);
            other.acts().start(HALT);
        }
    }

    /** Nobody stops at once at such a speed: they brace all four legs and slide. But not over an edge. */
    private void halt(ServerLevel level, int gone) {
        if (gone == 0 && way == Vec3.ZERO) way = getForward();
        double fast = cliff(level) ? 0 : gone < 9 ? SPEED * Math.pow(0.7, gone + 1) : 0;
        setDeltaMovement(way.x * fast, getDeltaMovement().y, way.z * fast);
        if (gone < 7) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX() + way.x * 0.4, getY() + 0.1, getZ() + way.z * 0.4, 5, 0.2, 0.05, 0.2, 0.05);
    }

    private boolean strains() { return acts().is(RUN) || acts().is(BRACE) && acts().gone() > 3 || acts().is(HALT) && acts().gone() < 6; }

    float taut(float partialTick) {
        float t = Mth.lerp(partialTick, tautBefore, taut);
        return t * t * (3 - 2 * t);
    }

    @Override
    public void tick() {
        super.tick();
        tautBefore = taut;
        taut = Math.clamp(taut + (strains() ? 0.15F : -0.09F), 0, 1);                                              // a rope is not tight all at once, and does not drop all at once
    }

    Vec3 rope() { return position().add(0, HIGH, 0); }

    /** They are not so blind that they would run over an edge. */
    private boolean cliff(ServerLevel level) { return Footing.near(level, BlockPos.containing(position().add(way.scale(1.3)).add(0, 0.1, 0)), 2, 4, 1) == null; }

    /** The rope is where the feet are. Whoever has jumped has it under them. */
    private static boolean caught(LivingEntity one, Vec3 a, Vec3 b) {
        Vec3 line = b.subtract(a), to = one.position().subtract(a);
        double t = Math.clamp((to.x * line.x + to.z * line.z) / Math.max(0.01, line.x * line.x + line.z * line.z), 0, 1);
        Vec3 p = a.add(line.scale(t));
        double reach = 0.42 + one.getBbWidth() / 2;
        return one.getY() < p.y - 0.02 && one.getY() + one.getBbHeight() > p.y && (one.getX() - p.x) * (one.getX() - p.x) + (one.getZ() - p.z) * (one.getZ() - p.z) < reach * reach;
    }

    private void trip(ServerLevel level, LivingEntity one) {
        down.add(one);
        if (!Blows.strike(level, this, one, 1, position(), 0) || !one.isAlive()) return;                          // a shield held in front of one stops a rope as well
        one.playSound(SleighBellLife.TRIP.get(), 1, 1);
        Fallen.lay(one, LIES);
        news.add(one.getId());
        level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY() + 0.2, one.getZ(), 10, 0.4, 0.1, 0.4, 0.05);
    }

    /** A little way through the snow, but not over an edge and not through a wall. */
    private void drag(ServerLevel level, LivingEntity one) {
        if (one.tickCount - one.getLastHurtByMobTimestamp() >= DRAG || one.getLastHurtByMob() != this || !one.isAlive() || one.isPassenger()) return;
        Vec3 next = one.position().add(way.scale(1.2));
        if (Footing.near(level, BlockPos.containing(next.x, next.y + 0.1, next.z), 1, 2, 1) == null) return;
        one.setDeltaMovement(way.x * 0.42, Math.min(0.1, one.getDeltaMovement().y), way.z * 0.42);
        one.needsSync = true;
        one.syncVelocity = true;
    }

    /** That was a tree. */
    private void snag(ServerLevel level, TraceHound other) {
        LivingEntity target = getTarget();
        playSound(SleighBellLife.SNAG.get(), 1.3F, 1);
        Vec3 middle = rope().lerp(other.rope(), 0.5);
        level.sendParticles(ParticleTypes.CRIT, middle.x, middle.y, middle.z, 12, 0.5, 0.2, 0.5, 0.1);
        for (TraceHound one : List.of(this, other)) {
            one.setDeltaMovement(way.scale(-0.25).add(0, 0.2, 0));
            one.acts().start(STUNNED);
        }
        for (TraceHound one : List.of(this, other)) {
            if (target instanceof Player player) one.setLastHurtByPlayer(player, 100);
            one.hurtServer(level, damageSources().generic(), 4);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        TraceHound other = partner();
        if (act != BRACE || other == null) return;
        acts().start(RUN);
        if (!other.acts().is(RUN)) other.acts().start(RUN);                                                       // both at once, whoever of them counts faster
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return super.hurtServer(level, source, acts().is(STUNNED) ? amount * 1.5F : amount); }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (acts().busy()) return false;
        acts().start(BITE);
        return super.doHurtTarget(level, target);
    }

    // ------------------------------------------------------------------------- the rest
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bond(level);
        Integer next = news.poll();                                                                               // their own computers have to know it as well, one after the other
        if (next != null || entityData.get(TRIPPED) != 0 && tickCount % 5 == 0) entityData.set(TRIPPED, next == null ? 0 : next);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (level().isClientSide() && TRIPPED.equals(accessor) && level().getEntity(entityData.get(TRIPPED)) instanceof Player one && one.isLocalPlayer()) Fallen.lay(one, LIES);
    }

    /** One hears them before one sees them. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        super.playStepSound(pos, block);
        if (!acts().is(RUN) && random.nextInt(3) == 0) playSound(SleighBellLife.JINGLE.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (partner != null) output.store("partner", UUIDUtil.CODEC, partner);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        partner = input.read("partner", UUIDUtil.CODEC).orElse(null);
    }
}

package dev.frostbound.wild.toybox;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It was given away, wound up, and forgotten in the snow before anybody had heard the end of its tune. Now it lies in the drift, only the lid and the crank look out, and it is not itself that turns the crank: every step
 * somebody takes nearby is a turn. The nearer, the faster. Whoever stands still, or goes on tiptoe, hears nothing. With the last note but one it falls silent, and then it springs.
 *
 * <p>The way out: stop, and all of you have to; or, when the tune has ended, step aside. The answer: go up to it on tiptoe and turn the crank back.
 */
public class DriftJack extends WildMonster {
    private static final EntityDataAccessor<Integer> TUNE = SynchedEntityData.defineId(DriftJack.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BACK = SynchedEntityData.defineId(DriftJack.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPRUNG = SynchedEntityData.defineId(DriftJack.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(DriftJack.class, EntityDataSerializers.FLOAT);

    static final Act SHUT = Act.looping("misc.shut", 1 << 30, true), HUSH = Act.still("attack.hush", 24), POP = Act.still("attack.pop", 32), LASH = Act.still("attack.lash", 20), HOP = Act.still("misc.hop", 20),
        LIMP = Act.still("misc.limp", 120), SHUTTING = Act.still("misc.shutting", 28), SLINK = Act.still("misc.slinking", 36);
    /** An old song about a spinning wheel and an animal that is sold for bread, in a minor key. In half tones above F sharp; the note that is missing is the one everybody waits for. */
    private static final int[] SONG = {6, 6, 8, 8, 9, 13, 9, 6, 1, 6, 6, 8, 8, 9, 6, 6, 6, 8, 8, 9, 13, 9};
    static final int NOTES = SONG.length;
    /** From where it hears steps, how far it springs, and on which tick it is there. */
    static final double HEARS = 12, REACH = 6.5;
    private static final int THERE = 5, AIMS_UNTIL = 10, OUT = 200;
    static final float TURNS = 24;
    private static final double CREEP = 0.02;

    private final Map<UUID, Vec3> feet = new HashMap<>();
    private double wound;
    private long lastStep, lastNote;
    private int outLeft, turnedBack;
    private boolean low;
    private @Nullable LivingEntity loudest;
    private Vec3 aim = Vec3.ZERO;

    public DriftJack(EntityType<? extends DriftJack> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override protected Act[] repertoire() { return new Act[] {SHUT, HUSH, POP, LASH, HOP, LIMP, SHUTTING, SLINK}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TUNE, 0);
        data.define(BACK, 0);
        data.define(SPRUNG, (float) REACH);
        data.define(TILT, 0F);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new Bounce());
    }

    /** The box lies there until it is woken; there is no better moment to wait for. */
    @Override protected boolean ready(LivingEntity target) { return false; }

    int tune() { return entityData.get(TUNE); }
    /** How often somebody has turned the crank back. Without it nothing would move once the tune is at its beginning. */
    int back() { return entityData.get(BACK); }
    float sprung() { return entityData.get(SPRUNG); }
    float tilt() { return entityData.get(TILT); }

    // ------------------------------------------------------------------------- under the snow
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        if (outLeft > 1) outLeft = Math.max(1, outLeft - (target == null || !target.isAlive() ? 3 : 1));                    // the time runs while it hops, too
        if (acts().busy()) {
            if (acts().is(SHUT) && tickCount % 2 == 0) listen(level);
        } else if (outLeft == 0) shut();
        else if (outLeft == 1 && onGround()) {
            outLeft = 0;
            acts().start(SHUTTING);
        }
    }

    private void shut() {
        entityData.set(TUNE, 0);
        wound = 0;
        turnedBack = 0;
        feet.clear();
        acts().start(SHUT);
    }

    /** Everybody's steps count, and they add up. */
    private void listen(ServerLevel level) {
        double most = 0;
        for (ServerPlayer one : level.players()) {
            Vec3 at = one.position(), last = feet.put(one.getUUID(), at);
            double far = one.distanceTo(this);
            if (last == null || far > HEARS || Math.abs(at.y - getY()) > 4 || !Blows.victim(this, one) || one.isSteppingCarefully()) continue;
            double step = Math.min(0.8, Math.hypot(at.x - last.x, at.z - last.z));
            if (step < CREEP) continue;
            hear(step, far);
            if (step / far > most) {
                most = step / far;
                loudest = one;
            }
        }
        if (feet.size() > 40) feet.clear();
        long time = level.getGameTime();
        if (wound >= 1 && time - lastNote >= 3) note(level, time);
        else if (time - lastStep > 60 && tune() > 0 && time % 8 < 2) entityData.set(TUNE, tune() - 1);                       // it runs back by itself, without a sound. It listens every other tick, so one of two
    }

    /** Half a note for a block at the edge of its hearing, more than two beside it. */
    void hear(double step, double far) {
        wound = Math.min(3, wound + step * Mth.clampedMap(far, 2, HEARS, 2.2, 0.55));
        lastStep = level().getGameTime();
    }

    private void note(ServerLevel level, long time) {
        wound--;
        lastNote = time;
        int k = tune(), tone = SONG[Math.floorMod(k, NOTES)];
        playSound(ToyboxLife.NOTE.get(), 1.0F, (float) Math.pow(2, (tone - 6) / 12.0));
        level.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.1, getZ(), 0, tone / 24.0, 0, 0, 1);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.6, getZ(), 2 + k / 3, 0.35, 0.05, 0.35, 0.03);
        entityData.set(TUNE, k + 1);
        if (k + 1 < NOTES) return;
        if (loudest == null || !loudest.isAlive() || !spring(loudest)) shut();
    }

    /** Without room for it the lid does not come up. */
    private boolean spring(LivingEntity at) {
        if (!level().noCollision(this, super.getDefaultDimensions(Pose.STANDING).makeBoundingBox(position()).deflate(0.05))) return false;
        setTarget(at);
        acts().start(HUSH);
        return true;
    }

    /** Springs at whoever is nearest, without waiting for the tune. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!acts().is(SHUT)) return false;
        LivingEntity target = getTarget() != null ? getTarget() : level.getNearestPlayer(this, HEARS);
        return target != null && target.isAlive() && spring(target);
    }

    /** On tiptoe, and against the grain: turned back as far as it goes, there is no spring left in it. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!acts().is(SHUT)) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level && hand == InteractionHand.MAIN_HAND) {
            playSound(ToyboxLife.BACK.get(), 1.0F, 1.2F - turnedBack * 0.12F);
            if (tune() < 4) entityData.set(BACK, back() + 1);
            entityData.set(TUNE, Math.max(0, tune() - 4));
            wound = 0;
            lastStep = level.getGameTime();
            if (tune() == 0 && ++turnedBack >= 3) {
                playSound(ToyboxLife.LIMP.get(), 1.0F, 1.0F);
                turnedBack = 0;
                acts().start(LIMP);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------------- and out
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == HUSH) {
            if (gone == 0) playSound(ToyboxLife.HUSH.get(), 1.0F, 1.0F);
            LivingEntity target = getTarget();
            if (gone <= AIMS_UNTIL && target != null) aim(level, target);
            if (gone >= AIMS_UNTIL && gone % 3 == 1) Blows.line(level, muzzle(), aim, ParticleTypes.SNOWFLAKE, 0.35);
            if (gone >= AIMS_UNTIL && gone % 3 == 1) Blows.ring(level, aim.subtract(0, 0.6, 0), 0.7, ParticleTypes.SNOWFLAKE, 8);
        } else if (act == POP) {
            if (gone == 0) {
                entityData.set(TUNE, 0);                                                                                    // whatever was wound up runs out at once, and the crank with it
                playSound(ToyboxLife.POP.get(), 1.4F, 1.0F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.9, getZ(), 40, 0.4, 0.2, 0.4, 0.2);
            }
            if (gone == THERE) hit(level);
        } else if (act == LASH) {
            if (gone == 5) playSound(ToyboxLife.LASH.get(), 0.8F, 1.0F);
            if (gone == 9) for (LivingEntity one : Blows.before(this, 2.9, 90)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.4);
        } else if (act == HOP) {
            LivingEntity target = getTarget();
            if (gone == 4 && target != null && onGround()) {
                Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
                double how = Math.min(0.42, to.length() * 0.14);
                if (to.lengthSqr() > 0.01) setDeltaMovement(to.normalize().scale(how).add(0, 0.42, 0));
                playSound(ToyboxLife.HOP.get(), 0.8F, 1.1F);
            }
            if (gone == 16) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.1, getZ(), 10, 0.4, 0.05, 0.4, 0.08);
        } else if (act == SHUTTING && gone == 15 || act == SLINK && gone == 26) {
            playSound(ToyboxLife.SHUT.get(), 1.0F, 1.0F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.3, getZ(), 24, 0.5, 0.1, 0.5, 0.08);
        }
    }

    private Vec3 muzzle() { return position().add(0, 1, 0); }

    /** It takes aim at where somebody is now. A wall in between is as far as it will get. */
    private void aim(ServerLevel level, LivingEntity target) {
        Vec3 from = muzzle(), to = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(from);
        double flat = Math.max(0.01, to.horizontalDistance()), up = Math.clamp(Math.atan2(to.y, flat), -0.6, 0.6);
        Vec3 way = new Vec3(to.x / flat * Math.cos(up), Math.sin(up), to.z / flat * Math.cos(up));
        HitResult wall = level.clip(new ClipContext(from, from.add(way.scale(REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double far = wall.getType() == HitResult.Type.MISS ? REACH : Math.max(1, wall.getLocation().distanceTo(from) - 0.3);
        aim = from.add(way.scale(far));
        entityData.set(SPRUNG, (float) far);
        entityData.set(TILT, (float) up);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        float off = Mth.wrapDegrees(yaw - getYRot());
        setYRot(acts().gone() >= AIMS_UNTIL ? yaw : getYRot() + Math.clamp(off * 0.35F, -TURNS, TURNS));                   // it gropes its way round; the aim itself is always exact
        yBodyRot = yHeadRot = getYRot();
    }

    /** Whoever has put up a wall since it took aim is behind it. */
    private void shorten(ServerLevel level) {
        Vec3 from = muzzle(), way = aim.subtract(from);
        HitResult wall = level.clip(new ClipContext(from, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() == HitResult.Type.MISS) return;
        double far = Math.max(1, wall.getLocation().distanceTo(from) - 0.3);
        if (far >= way.length()) return;
        aim = from.add(way.normalize().scale(far));
        entityData.set(SPRUNG, (float) far);
    }

    /** Everybody on the line, not only the one it was meant for. A shield stops it. */
    private void hit(ServerLevel level) {
        Vec3 from = muzzle(), way = aim.subtract(from);
        double far = way.length();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, aim).inflate(1.2), e -> Blows.victim(this, e))) {
            Vec3 body = one.position().add(0, one.getBbHeight() * 0.5, 0);
            double along = Math.clamp(body.subtract(from).dot(way) / (far * far), 0.0, 1.0);
            Vec3 off = body.subtract(from.add(way.scale(along)));
            if (off.horizontalDistance() > 0.45 + one.getBbWidth() / 2 || Math.abs(off.y) > 0.4 + one.getBbHeight() / 2) continue;
            if (!Blows.strike(level, this, one, 2, from, 0)) continue;
            Vec3 push = way.multiply(1, 0, 1).normalize();
            one.setDeltaMovement(push.x * 1.15, 0.6, push.z * 1.15);
            one.needsSync = true;
            one.setIgnoreFallDamageFromCurrentImpulse(true, one.position());
            one.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, true), this);                   // it is meant to throw people, not to kill them
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == HUSH) {
            shorten(level);
            acts().start(POP);
        }
        else if (act == POP) outLeft = OUT;
        else if (act == LIMP) acts().start(SLINK);
        else if (act == SHUTTING || act == SLINK) shut();
    }

    /** Out of the snow it comes after people, a box on no feet: hop, and hop, and if one is near enough it lashes. */
    private final class Bounce extends Goal {
        private int wait;

        Bounce() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return outLeft > 0 && !acts().busy() && getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { wait = 6; }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || acts().busy() || !onGround()) return;
            float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 14));
            yBodyRot = yHeadRot = getYRot();
            if (--wait > 0) return;
            acts().start(distanceToSqr(target) < 2.7 * 2.7 ? LASH : HOP);
        }
    }

    // ------------------------------------------------------------------------- what can be done to it
    /** In its box it is hard to hurt, and every blow on the lid is worth four notes. Slack over the rim it is the other way round. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean shut = acts().is(SHUT);
        boolean hurt = super.hurtServer(level, source, shut ? amount * 0.5F : acts().is(LIMP) || acts().is(SLINK) ? amount * 1.5F : amount);
        if (hurt && shut && source.getEntity() instanceof LivingEntity by) {
            loudest = by;
            lastStep = level.getGameTime();
            entityData.set(TUNE, Math.min(NOTES - 1, tune() + 4));
        }
        return hurt;
    }

    private boolean buried() { return acts() != null && (acts().is(SHUT) || acts().is(HUSH)); }

    @Override public boolean isPushable() { return !buried() && super.isPushable(); }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions whole = super.getDefaultDimensions(pose);
        return buried() ? whole.scale(1, 0.32F) : whole;
    }

    // ------------------------------------------------------------------------- for the one who draws it
    private float crank, crankBefore, jolt;
    private int heard;

    float crank(float partial) { return Mth.lerp(partial, crankBefore, crank); }

    /** The lid jumps a little with every note. */
    float jolt() { return jolt; }

    @Override
    public void tick() {
        super.tick();
        if (low != buried()) {
            low = !low;
            refreshDimensions();
        }
        if (!level().isClientSide()) return;
        crankBefore = crank;
        crank += (tune() - 4 * back() - crank) * 0.35F;
        if (tune() > heard) jolt = 1;
        else jolt *= 0.7F;
        heard = tune();
    }
}

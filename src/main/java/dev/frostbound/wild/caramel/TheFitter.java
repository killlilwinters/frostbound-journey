package dev.frostbound.wild.caramel;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A diving suit from the workshop of the pipe crews. It hung on a hook, and nobody was in it, and nobody is in it now. A pipe has leaked into it, that has frozen, and there is pressure on it.
 *
 * <p>The gauge on its chest says how much. It rises as long as the thing is after somebody, and with every blow from the front. In the red it stands still, holds its helmet, swells, and lets everything out at once, on all sides.
 *
 * <p>Out: five steps away. Or something solid to stand behind. Or the wheel on its back: whoever strikes it from behind while there is enough pressure opens the valve, and then the suit goes off forward like a balloon and lies on its
 * face for a while. It is easier to get behind it when it is after somebody else.
 *
 * <p>It changes nothing in the world, and it throws nobody where there is no ground.
 */
public class TheFitter extends WildMonster {
    static final Act SWING = Act.moving("wrench.swing", 22), STRAIN = Act.still("steam.strain", 40), BURST = Act.still("steam.burst", 20), DRAINED = Act.still("steam.drained", 40), JET = Act.still("steam.jet", 16), TIPPED = Act.still("steam.tipped", 80);
    private static final EntityDataAccessor<Float> PRESSURE = SynchedEntityData.defineId(TheFitter.class, EntityDataSerializers.FLOAT);
    /** From here on the valve is worth hitting, and from here on the needle is in the red. */
    static final float ENOUGH = 60, RED = 75, ALL = 100;
    static final double REACH = 5;
    private static final float RISES = 0.5F, BLOW = 9;
    private static final double BEHIND = -0.35;
    /** How far the head of the wrench gets when it comes down, from the middle of the suit. */
    static final double WRENCH = 2.2;
    /** How far it is driven in each tick of the jet, in blocks: it gathers way, and it loses it again. 4.6 altogether. */
    private static final double[] DRIVEN = {0.1, 0.24, 0.38, 0.48, 0.54, 0.56, 0.54, 0.48, 0.4, 0.32, 0.24, 0.16, 0.1, 0.06};

    /** On the client only: the needle goes after the pressure and does not jump. */
    private float needle, needleBefore;
    /** With how much the valve was opened. */
    private float opened;

    public TheFitter(EntityType<? extends TheFitter> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SWING, STRAIN, BURST, DRAINED, JET, TIPPED}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PRESSURE, 0F);
    }

    /** 0 to 100, as one can read it on its chest. */
    public float pressure() { return entityData.get(PRESSURE); }
    public float needle(float partial) { return Mth.lerp(partial, needleBefore, needle); }
    void setPressure(float now) { entityData.set(PRESSURE, Math.clamp(now, 0, ALL)); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.05, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(SWING);
            }
        });
    }

    // ------------------------------------------------------------------------- under pressure
    /** The gauge is what says when. */
    @Override protected int rest() { return 20; }
    @Override protected boolean ready(LivingEntity target) { return pressure() >= ALL && onGround() && distanceToSqr(target) < 4 * 4 && Math.abs(target.getY() - getY()) < 2.5; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        needleBefore = needle;
        needle += (pressure() - needle) * 0.6F;
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy()) return false;
        setPressure(ALL);
        acts().start(STRAIN);
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (acts().still()) return;
        float was = pressure();
        LivingEntity target = getTarget();
        setPressure(was + (target != null && target.isAlive() ? RISES : -RISES));
        float now = pressure();
        if (now >= ENOUGH && tickCount % (now >= RED ? 16 : 32) == 0) {
            playSound(CaramelLife.WHISTLE.get(), now >= RED ? 0.8F : 0.5F, 0.7F + now * 0.006F);
            Vec3 back = back();
            level.sendParticles(ParticleTypes.CLOUD, back.x, back.y, back.z, now >= RED ? 5 : 2, 0.1, 0.15, 0.1, 0.03);
        }
    }

    private Vec3 back() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(-0.5)).add(0, 1.1, 0); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SWING) {
            if (gone == 9) playSound(CaramelLife.SWING.get(), 0.9F, 1);
            if (gone == 11) for (LivingEntity victim : Blows.before(this, WRENCH, 90)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 1, position(), 0.4);
        } else if (act == STRAIN) {
            setPressure(ALL);
            if (gone == 0 || gone == 14 || gone == 27) playSound(CaramelLife.STRAIN.get(), 1.1F, 0.9F + gone * 0.01F);
            if (gone % 8 == 0) playSound(CaramelLife.WHISTLE.get(), 1, 1.2F + gone * 0.012F);
            if (gone % 4 == 0) Blows.ring(level, position(), REACH, ParticleTypes.CLOUD, 34);
            if (gone % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.4, getZ(), 2, 0.4, 0.4, 0.4, 0.02 + gone * 0.002);
        } else if (act == BURST) {
            if (gone == 1) burst(level);
            setPressure(ALL - gone * 10);
        } else if (act == DRAINED && gone == 27) playSound(CaramelLife.FILL.get(), 0.8F, 1);
        else if (act == JET) {
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot), back = back();
            if (gone < 12) level.sendParticles(ParticleTypes.CLOUD, back.x - ahead.x * 0.4, back.y, back.z - ahead.z * 0.4, 6, 0.12, 0.12, 0.12, 0.12);
            setPressure(opened * (1 - gone / 13F));
            double on = gone < DRIVEN.length ? DRIVEN[gone] : 0;
            if (on > 0 && footing(level, position().add(ahead.scale(1.3)), 1.2) && footing(level, position().add(ahead.scale(0.7)), 1.2)) setDeltaMovement(ahead.x * on, Math.min(getDeltaMovement().y, 0.1), ahead.z * on);
            else setDeltaMovement(0, getDeltaMovement().y, 0);                                                                 // it does not go over the edge either
            if (gone == 14) playSound(CaramelLife.FALL.get(), 1.2F, 1);
        } else if (act == TIPPED && gone == 0) level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 12, 0.6, 0.05, 0.6, 0.03);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == STRAIN) acts().start(BURST);
        else if (act == BURST) acts().start(DRAINED);
        else if (act == JET) acts().start(TIPPED);
        if (act != SWING && act != STRAIN) setPressure(0);
    }

    private void burst(ServerLevel level) {
        playSound(CaramelLife.BURST.get(), 1.6F, 1);
        for (int k = 0; k < 60; k++) {
            double a = Math.PI * 2 * k / 60, fast = 0.35 + random.nextDouble() * 0.25;
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5 + k % 4 * 0.4, getZ(), 0, Math.cos(a), 0.03, Math.sin(a), fast);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 40, REACH * 0.4, 0.5, REACH * 0.4, 0.05);
        for (LivingEntity victim : Blows.around(this, position(), REACH, 2.6)) {
            if (!reaches(level, victim) || !Blows.strike(level, this, victim, 1.5, position(), 0)) continue;
            Blows.chill(victim, 4, this);
            Vec3 way = victim.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, yBodyRot) : way.normalize();
            boolean ground = true;
            for (double far = 1; far <= 6 && ground; far++) ground = footing(level, victim.position().add(way.scale(far)), 2.2);
            victim.setDeltaMovement(ground ? new Vec3(way.x * 0.7, 0.32, way.z * 0.7) : new Vec3(0, 0.1, 0));                    // where the ledge ends nobody is thrown at all
            victim.needsSync = true;
        }
    }

    /** Is there anything solid between them? */
    private boolean reaches(ServerLevel level, LivingEntity one) {
        return level.clip(new ClipContext(position().add(0, 1.1, 0), one.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Is there dry ground here, not much lower than this? What stands in the way is no matter: one is stopped by it. */
    static boolean footing(BlockGetter level, Vec3 at, double down) {
        for (int y = (int) Math.floor(at.y + 1.2); y >= (int) Math.floor(at.y - down) - 1; y--) {
            BlockPos p = BlockPos.containing(at.x, y, at.z);
            if (!level.getFluidState(p).isEmpty()) return false;
            VoxelShape shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y) >= at.y - down;
        }
        return false;
    }

    // ------------------------------------------------------------------------- the wheel on its back
    private boolean fromBehind(DamageSource source) {
        if (source.getDirectEntity() == null) return false;
        Vec3 from = source.getSourcePosition() == null ? source.getDirectEntity().position() : source.getSourcePosition();
        return from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) < BEHIND;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean down = acts().is(TIPPED) || acts().is(DRAINED), behind = fromBehind(source);
        boolean hurt = super.hurtServer(level, source, down ? amount * 1.5F : amount);
        if (!hurt || !isAlive() || down || acts().is(JET) || acts().is(BURST) || source.getDirectEntity() == null) return hurt;
        if (!behind) {
            if (!acts().still()) setPressure(pressure() + BLOW);
        } else if (pressure() >= ENOUGH) open(level);
        else {
            setPressure(pressure() - 25);                                                                                         // too early: it only hisses
            playSound(CaramelLife.WHISTLE.get(), 0.6F, 0.7F);
            level.sendParticles(ParticleTypes.CLOUD, back().x, back().y, back().z, 4, 0.1, 0.1, 0.1, 0.05);
        }
        return true;
    }

    private void open(ServerLevel level) {
        float was = opened = pressure();
        playSound(CaramelLife.VALVE.get(), 1.4F, 1);
        acts().start(JET);
        if (was >= RED) for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "off_steam");

        if (getHealth() > 1) setHealth(Math.max(1, getHealth() - was * 0.08F));                                                                      // it falls hard, but it does not die of that
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(CaramelLife.STEP.get(), 0.5F, 1); }
}

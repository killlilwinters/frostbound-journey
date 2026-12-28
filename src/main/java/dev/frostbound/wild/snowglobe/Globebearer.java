package dev.frostbound.wild.snowglobe;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import com.geckolib.animation.RawAnimation;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * He was the porter of the baths. He carried the trunks up all those stairs, and at the top he sold small snow globes to those who went home. The one on his back is bigger, and the stand in it is empty.
 *
 * <p>He lifts it over his head and throws it over somebody ({@link SnowGlobe}). Then he goes up to it, puts both hands on the glass, and shakes it, to see how it snows.
 */
public class Globebearer extends WildMonster {
    static final Act HOIST = Act.still("globe.hoist", 32), THROW = Act.still("globe.throw", 20), SHAKING = Act.still("globe.shake", 58), STAGGER = Act.still("globe.stagger", 50), GROW = Act.still("globe.grow", 40), SWING = Act.moving("attack.swing", 18);
    private static final EntityDataAccessor<Boolean> LADEN = SynchedEntityData.defineId(Globebearer.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation BARE = RawAnimation.begin().thenLoop("misc.bare");
    /** Tick of {@link #HOIST} from which on the place no longer changes, and tick of {@link #THROW} in which it leaves his hands. */
    static final int SETTLED = 16, LET_GO = 5;
    /** How long it takes the cold to make him another. */
    private static final int BARE_FOR = 130;
    /** How near he stands to it when he shakes it: his palms are on the glass, and not in it. */
    private static final double ARMS_LENGTH = 2.55;

    private @Nullable SnowGlobe globe;
    private Vec3 aim = Vec3.ZERO;
    private int bare, shaken;

    public Globebearer(EntityType<? extends Globebearer> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {HOIST, THROW, SHAKING, STAGGER, GROW, SWING}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LADEN, true);
    }

    public boolean isLaden() { return entityData.get(LADEN); }
    @Nullable SnowGlobe globe() { return globe; }
    @Override protected RawAnimation loop() { return isLaden() ? IDLE : BARE; }

    /** With the globe on his back he only comes near enough; with empty hands he comes all the way. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return globe == null && super.canUse(); }
            @Override public boolean canContinueToUse() { return globe == null && super.canContinueToUse(); }

            @Override
            public void tick() {
                super.tick();
                LivingEntity target = getTarget();
                if (isLaden() && target != null && distanceToSqr(target) < 20 && hasLineOfSight(target)) getNavigation().stop();
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (isLaden() || !canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(SWING);
            }
        });
    }

    // ------------------------------------------------------------------------- the globe
    @Override
    protected boolean ready(LivingEntity target) { return isLaden() && globe == null && onGround() && distanceToSqr(target) < 56 && Math.abs(target.getY() - getY()) < 3 && !target.isPassenger() && hasLineOfSight(target); }

    /** It needs room over his head: up there it grows until a grown man fits into it. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || globe != null || !isLaden() || !level.noCollision(this, getBoundingBox().inflate(0.4, 0, 0.4).expandTowards(0, 2.4, 0).move(0, 0.1, 0))) return false;
        settle(target);
        acts().start(HOIST);
        return true;
    }

    private void settle(LivingEntity target) {
        Vec3 to = target.position(), way = to.subtract(position()).multiply(1, 0, 1);
        double far = way.length();
        aim = far < 2.6 ? position().add((far < 0.01 ? Vec3.directionFromRotation(0, yBodyRot) : way.scale(1 / far)).scale(2.6)).with(net.minecraft.core.Direction.Axis.Y, to.y) : to;       // not over his own feet: who stands close to him is safe
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == HOIST) {
            if (gone == 0) playSound(SnowglobeLife.HOIST.get(), 1.2F, 1);
            if (gone < SETTLED) {
                if (target == null || !target.isAlive()) {
                    acts().stop();
                    return;
                }
                settle(target);
            }
            face(aim);
            if (gone % 3 == 0) {
                Vec3 on = SnowGlobe.ground(level, aim);
                Blows.ring(level, on == null ? aim : on, SnowGlobe.HALF, ParticleTypes.SNOWFLAKE, 26);
            }
        } else if (act == THROW && gone == LET_GO) {
            entityData.set(LADEN, false);
            bare = 0;
            shaken = 0;
            playSound(SnowglobeLife.THROW.get(), 1.2F, 1);
            globe = new SnowGlobe(level, this, position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.7)).add(0, 1.9, 0), aim);
            level.addFreshEntity(globe);
        } else if (act == SHAKING && globe != null) {
            face(globe.position());
            if (gone < 8) {                                                                                         // the last half step, with his hands already out
                Vec3 aside = beside(globe).subtract(position()).multiply(0.3, 0, 0.3);
                setDeltaMovement(aside.x, getDeltaMovement().y, aside.z);
            }
            if (gone == 10 || gone == 24 || gone == 38) globe.shake(level, this);
        } else if (act == SWING && gone == 8) {
            for (LivingEntity victim : Blows.before(this, 2.6, 80)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 1, position(), 0.4);
        } else if (act == GROW) {
            if (gone == 8) playSound(SnowglobeLife.GROW.get(), 1, 1);
            if (gone > 8 && gone % 3 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2.3, getZ(), 3, 0.5, 0.4, 0.5, 0.01);
            if (gone == 30) entityData.set(LADEN, true);
        }
    }

    @Override public void onActEnd(ServerLevel level, Act act) { if (act == HOIST) acts().start(THROW); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (globe != null && globe.isRemoved()) globe = null;
        if (globe != null) {
            if (globe.isClosed() && shaken == 0 && !acts().busy() && !errand().busy() && onGround()) {
                Vec3 spot = beside(globe);
                shaken = 1;
                if (!goThen(new Vec3(spot.x, getY(), spot.z), globe.position(), 1.5, () -> { if (globe != null && distanceTo(globe) < 3.4) acts().start(SHAKING); })) shaken = 2;                      // no way to it: he can only look at it
            }
        } else if (!isLaden() && !acts().busy() && ++bare >= BARE_FOR && onGround()) acts().start(GROW);
    }

    /** Where he stands to shake it, on his side of it. */
    private Vec3 beside(SnowGlobe globe) {
        Vec3 way = position().subtract(globe.position()).multiply(1, 0, 1);
        return globe.position().add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(ARMS_LENGTH));
    }

    /** It has been broken. If he stood close to it he has all of it in his face. */
    void broken(boolean fromOutside) {
        globe = null;
        errand().forget();
        if (!isAlive()) return;
        if (acts().is(SHAKING)) acts().stop();
        if (fromOutside) acts().start(STAGGER);
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** With his face full of glass he cannot defend himself. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return super.hurtServer(level, source, acts().is(STAGGER) ? amount * 1.5F : amount); }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        letGo();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        letGo();
        super.remove(reason);
    }

    private void letGo() {
        SnowGlobe was = globe;
        globe = null;
        if (was != null && level() instanceof ServerLevel level) was.shatter(level, false);
    }

    /** Whoever has thrown it does not have it again because somebody has come back. */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Laden", isLaden());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(LADEN, input.getBooleanOr("Laden", true));
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SnowglobeLife.STEP.get(), 0.5F, 0.9F); }
}

package dev.frostbound.wild.orchard;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.patchwork.Falls;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Nobody in Spindle Hollow carded as finely as this one. Wool, flax, sugar: it all came off the combs lying one way. In the shed there has been nothing left to card for a long time, so it combed its own hair, and when that was
 * straight it went out to look for something with knots in it.
 *
 * <p>It draws its combs apart above its head, so that one hears it all over the orchard, and strikes in a straight line. Whoever has stepped aside sees both combs close on each other, and it has to pull them apart. Out of
 * whoever is hit it pulls a {@link CardedThread}.
 */
public class Carder extends WildMonster {
    static final Act COMB = Act.still("attack.comb", 26), HOOK = Act.still("attack.hook", 8), WIND = Act.looping("attack.wind", 120, true), SNAP = Act.still("attack.snap", 16), SNARLED = Act.still("attack.snarled", 50),
        SWIPE = Act.still("attack.swipe", 14);
    /** Until this tick it follows whoever it is looking at. After that one can step aside. */
    static final int AIM = 16;
    private static final double FAR = 7.5, WIDE = 0.45;
    /** There is no blue in the orchard, and its frost is made of sugar. */
    private static final ParticleOptions DUST = new DustParticleOptions(0xDFB1BD, 0.9F), FLUFF = new DustParticleOptions(0xE2D1C1, 0.9F);
    private static final int BLOWS = 3, CASTS = 2;

    private @Nullable CardedThread thread, top;
    private Vec3 aim = Vec3.ZERO;
    private int blows;

    public Carder(EntityType<? extends Carder> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    @Override protected Act[] repertoire() { return new Act[] {COMB, HOOK, WIND, SNAP, SNARLED, SWIPE}; }
    public @Nullable CardedThread thread() { return thread != null && !thread.isRemoved() ? thread : null; }
    boolean winds(CardedThread one) { return isAlive() && one == thread && (acts().is(WIND) || acts().is(HOOK)); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Goal() {                                                                       // as long as somebody spins it stands there and watches
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

            @Override public boolean canUse() { return admires() && !acts().busy(); }
            @Override public boolean requiresUpdateEveryTick() { return true; }
            @Override public void start() { getNavigation().stop(); }

            @Override
            public void tick() {
                LivingEntity who = top == null ? null : top.victim();
                if (who != null) getLookControl().setLookAt(who, 10, 20);
            }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || admires() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(SWIPE);
            }
        });
    }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 5 && far < 6.5 * 6.5 && Math.abs(target.getY() - getY()) < 2 && !target.isPassenger() && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround() || thread() != null || admires() || !ready(target)) return false;
        aim = target.position();
        acts().start(COMB);
        return true;
    }

    /** A good part of the way round towards it, once a tick. */
    private void face(Vec3 to) {
        float yaw = Mth.rotLerp(0.4F, yBodyRot, (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- comb, hook, wind
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == COMB) comb(level, gone);
        else if (act == HOOK) {
            if (gone == 0) playSound(OrchardLife.SWING.get(), 1, 0.7F);
            if (gone == CASTS) hook(level);
            if (gone == CASTS + CardedThread.FLIES && thread() != null) bites(level, thread());
        } else if (act == WIND) wind(level, gone);
        else if (act == SNARLED) {
            if (gone == 1) playSound(OrchardLife.SNARL.get(), 1, 0.8F);
            if (gone == 13 || gone == 23 || gone == 33) playSound(OrchardLife.TWANG.get(), 0.8F, 0.6F);
            if (gone == 43) playSound(OrchardLife.COMB.get(), 1, 1.4F);
        } else if (act == SWIPE && gone == 6) {
            playSound(OrchardLife.SWING.get(), 0.8F, 1);
            for (LivingEntity one : Blows.before(this, 2.7, 100)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.4);
        }
    }

    private void comb(ServerLevel level, int gone) {
        LivingEntity target = getTarget();
        if (gone < AIM && target != null && target.isAlive()) {
            aim = target.position();
            face(aim);
        }
        if (gone == 8 || gone == 12 || gone == 16) {                                                               // the combs go through each other
            playSound(OrchardLife.COMB.get(), 1.3F, 0.7F + gone * 0.03F);
            Vec3 combs = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.5)).add(0, 2.9, 0);
            level.sendParticles(DUST, combs.x, combs.y, combs.z, 10, 0.35, 0.15, 0.35, 0);
        }
        if (gone >= 6 && gone % 3 == 0) {                                                                          // where it is going to strike
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
            Blows.line(level, position().add(way).add(0, 0.12, 0), position().add(way.scale(FAR)).add(0, 0.12 + Math.clamp(aim.y - getY(), -1.5, 1.5), 0), gone < AIM ? FLUFF : DUST, 0.4);
        }
    }

    /** It throws a thread at the first one on that line, if nothing is in between. */
    private void hook(ServerLevel level) {
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
        LivingEntity one = Blows.around(this, position(), FAR, 3).stream().filter(e -> {
            Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
            double ahead = to.dot(way);
            return ahead > 0 && to.subtract(way.scale(ahead)).horizontalDistance() < WIDE + e.getBbWidth() / 2 && !e.isPassenger() && !e.isSleeping() && hasLineOfSight(e);
        }).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (one == null) return;
        blows = 0;
        thread = new CardedThread(level, this, one);
        level.addFreshEntity(thread);
    }

    /** It has got there, and it has a hook. */
    private void bites(ServerLevel level, CardedThread thread) {
        LivingEntity one = thread.victim();
        if (one == null) return;
        Falls.hurt(level, this, one, 0.4);
        playSound(OrchardLife.HOOK.get(), 1, 1);
        level.sendParticles(FLUFF, one.getX(), one.getY() + 0.9, one.getZ(), 12, 0.3, 0.3, 0.3, 0);
    }

    private void wind(ServerLevel level, int gone) {
        CardedThread one = thread();
        LivingEntity victim = one == null ? null : one.victim();
        if (victim == null) {
            snapped();
            return;
        }
        float yaw = (float) (Mth.atan2(victim.getZ() - getZ(), victim.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.rotLerp(0.25F, getYRot(), yaw));
        yBodyRot = yHeadRot = getYRot();
        if (gone % 8 == 0) playSound(OrchardLife.WIND.get(), 0.9F, 0.8F + 0.6F * one.wound());
        if (gone % 24 == 20) Falls.hurt(level, this, victim, 0.25);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == COMB) acts().start(HOOK);
        else if (act == HOOK) acts().start(thread() == null ? SNARLED : WIND);
        else if (act == WIND && thread() != null) thread().snap();                                                 // its arms get tired as well
    }

    /** There is nothing at the other end any more. */
    void snapped() {
        thread = null;
        if (isAlive() && (acts().is(WIND) || acts().is(HOOK))) acts().start(SNAP);
    }

    /** As long as somebody spins it only watches: whoever cannot tell left from right cannot defend themselves either. */
    private boolean admires() {
        if (top != null && top.isRemoved()) top = null;
        return top != null;
    }

    /** All of it, and not one knot. */
    void woundUp() {
        top = thread;
        thread = null;
        acts().stop();
    }

    /** Whoever strikes it while it winds makes it let go: a friend at once, whoever hangs on it after the third blow. While its combs are stuck in each other it feels everything half as much again. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(SNARLED) || acts().is(SNAP) ? amount * 1.5F : amount);
        CardedThread one = thread();
        if (hurt && one != null && source.getEntity() != null && (source.getEntity() != one.victim() || ++blows >= BLOWS)) one.snap();
        return hurt;
    }

    @Override
    public void remove(RemovalReason reason) {
        CardedThread one = thread();
        thread = null;
        if (one != null && !level().isClientSide()) one.discard();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        CardedThread one = thread();
        thread = null;
        if (one != null && !level().isClientSide()) one.discard();
        super.die(source);
    }
}

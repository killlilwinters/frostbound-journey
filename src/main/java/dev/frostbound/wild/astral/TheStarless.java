package dev.frostbound.wild.astral;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It drew the sky for the observatory, out here where no lamp is in the way. At eight minutes to twelve it was looking up, and for the length of one breath there was nothing there. The stars have come back. Not in there.
 *
 * <p>So it takes five from wherever it still finds some, hangs them round somebody, and draws until it has a picture again ({@link Constellation}).
 */
public class TheStarless extends WildMonster {
    static final Act PLOT = Act.still("misc.plot", 36), JOIN = Act.looping("misc.join", 70, true), CLOSE = Act.still("misc.close", 24), ERASED = Act.still("misc.erased", 50), STAB = Act.moving("attack.stab", 16);
    /** Tick of {@link #PLOT} from which on it no longer follows the one it means, and tick in which it throws. */
    private static final int SETTLED = 16, THROW = 23;
    /** So much pain, and its hand slips. */
    private static final float SLIPS = 8;

    private @Nullable Constellation picture;
    private Vec3 middle = Vec3.ZERO;
    private float pain;

    public TheStarless(EntityType<? extends TheStarless> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 26).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {PLOT, JOIN, CLOSE, ERASED, STAB}; }

    @Override protected int rest() { return 170 + getRandom().nextInt(50); }

    @Nullable Constellation picture() { return picture; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(STAB);
            }
        });
    }

    // ------------------------------------------------------------------------- the attack
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 10 == 0 && far > 9 && far < 121 && Math.abs(target.getY() - getY()) < 5 && !target.isPassenger() && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || picture != null || Constellation.find(level, this, target.position(), away(target.position())) == null) return false;
        middle = target.position();
        pain = 0;
        acts().start(PLOT);
        playSound(AstralLife.THROW.get(), 1.2F, 1);
        return true;
    }

    private Vec3 away(Vec3 from) { return from.subtract(position()).multiply(1, 0, 1); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == PLOT) {
            if (gone < SETTLED && target != null && target.isAlive() && target.distanceToSqr(this) < 196) middle = target.position();
            Errand.turn(this, middle);
            if (gone % 4 == 0 && gone < THROW) Blows.ring(level, middle, Constellation.RADIUS, ParticleTypes.SNOWFLAKE, 28);
            if (gone == THROW) {
                picture = Constellation.find(level, this, middle, away(middle));
                if (picture == null || !picture.take(level, hand())) {
                    put(level);
                    acts().stop();
                    return;
                }
            }
            if (picture != null) picture.tick(level);
        } else if (act == JOIN && picture != null) {
            Errand.turn(this, picture.middle());
            picture.tick(level);
            if (picture != null) picture.draw(level, gone);
        } else if (act == CLOSE && gone <= 4 && picture != null) {
            picture.tick(level);
            if (gone < 4) return;
            picture.close(level);
            picture = null;
        } else if (act == STAB && gone == 9) {
            for (LivingEntity victim : Blows.before(this, 2.8, 80)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 1, position(), 0.35);
        }
    }

    /** Somebody to draw it round, and ground under every star. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (picture != null) return picture.wanted(level) && picture.stands(level);
        LivingEntity target = getTarget();
        return act != PLOT || target != null && target.isAlive() && target.level() == level;
    }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        if (picture != null && picture.wanted(level)) picture.broken(level);                                       // as if somebody had struck the star out
        super.brokenOff(level, act);
    }

    @Override protected void letItBe() { if (level() instanceof ServerLevel level) put(level); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PLOT && picture != null) acts().start(JOIN);
        else if (act == JOIN && picture != null) acts().start(CLOSE);
    }

    /** Where its left hand is in misc.plot when it lets go of them. */
    private Vec3 hand() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.4)).add(Vec3.directionFromRotation(0, yBodyRot - 90).scale(0.27)).add(0, 2.7, 0); }

    /** Something is wrong with it, and now it has to look for what it is. */
    void mistake(ServerLevel level) {
        picture = null;
        if (isAlive()) acts().start(ERASED);
        playSound(AstralLife.OUT.get(), 1.2F, 0.6F);
    }

    private void put(ServerLevel level) {
        if (picture != null) picture.end(level);
        picture = null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(ERASED) ? amount * 1.5F : amount);
        if (hurt && isAlive() && (acts().is(PLOT) || acts().is(JOIN)) && (pain += amount) >= SLIPS) {
            put(level);
            mistake(level);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (picture != null && !acts().is(PLOT) && !acts().is(JOIN) && !acts().is(CLOSE)) put(level);
    }

    /** Also when it is only unloaded: remove is not called for that. */
    @Override
    public void onRemoval(RemovalReason reason) {
        if (level() instanceof ServerLevel level) put(level);
        super.onRemoval(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) put(level);
        super.die(source);
    }

    @Override public boolean isPushable() { return picture == null && super.isPushable(); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(AstralLife.STEP.get(), 0.35F, 0.9F + random.nextFloat() * 0.2F); }
}

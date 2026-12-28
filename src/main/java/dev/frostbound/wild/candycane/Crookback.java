package dev.frostbound.wild.candycane;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * He herded the cane trees of the canyon, and never lost one. When the cold came he put the youngest under his coat, where it still is. Now he counts whatever moves.
 *
 * <p>He swings his crook over his head and throws it, flat over the ground and straight ahead ({@link FlungCrook}). Whom it catches is drawn to him, slowly over snow and fast over frozen syrup, together
 * with everybody who stands in the way. If it hits a tree or a wall instead it is stuck, and until he has pulled it out he stands there with empty hands and feels every blow.
 */
public class Crookback extends WildMonster {
    static final Act JAB = Act.moving("attack.jab", 10), THROW = Act.still("attack.throw", 34), HAUL = Act.looping("misc.haul", 160, true), STUCK = Act.still("misc.stuck", 72), COUNT = Act.still("attack.count", 18),
        CATCH = Act.still("misc.catch", 16);
    /** Ticks of the throw: until when he still follows his victim with his eyes, and when it leaves his hand. */
    static final int AIM = 18, LET_GO = 26;
    /** How high over the ground it flies. */
    private static final double LOW = 0.45;
    /** Ticks of being stuck: the three tugs, the last of which gets it out. */
    private static final int TUG_1 = 12, TUG_2 = 28, TUG_3 = 48;
    /** What it takes to make him let go while he hauls. */
    private static final float ENOUGH = 6;

    private @Nullable FlungCrook crook;
    private Vec3 aim = Vec3.ZERO;
    private float felt;

    public Crookback(EntityType<? extends Crookback> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {JAB, THROW, HAUL, STUCK, COUNT, CATCH}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override protected int rest() { return 160 + random.nextInt(40); }

    /** Where his hands are when he hauls, for the rope. */
    Vec3 hand(float partialTick) { return getPosition(partialTick).add(Vec3.directionFromRotation(0, yBodyRot).scale(0.72)).add(0, 1.36, 0); }

    /** Where the crook has to go when it comes back and is this far away: over its last two blocks it swings to his right side, where he takes it, and does not run into his chest. */
    Vec3 taking(double far) { return hand(1).add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.5 * Math.clamp((2.4 - far) / 1.2, 0, 1))); }

    /** Where his right hand is at the moment he lets go. It goes past him on that side and not through him. */
    private Vec3 release() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.09)).add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.4)).add(0, 1.44, 0); }

    @Nullable FlungCrook crook() { return crook; }

    // ------------------------------------------------------------------------- the throw
    /** It takes room to swing a crook as long as that. */
    @Override
    public boolean perform(ServerLevel level) {
        if (getTarget() == null || !onGround() || !level.noCollision(this, new AABB(position(), position()).inflate(1.1, 0, 1.1).move(0, 2.3, 0).expandTowards(0, 0.8, 0))) return false;
        acts().start(THROW);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == THROW) swing(level, gone);
        else if (act == HAUL) {
            if (crook == null || crook.isRemoved()) acts().stop();
            else if (crook.isStuck()) acts().start(STUCK);                                                        // it has flown for longer than he has swung
            else {
                Errand.turn(this, crook.position());
                if (gone % 12 == 2) playSound(CandyCaneLife.HAUL.get(), 0.9F, 0.8F + random.nextFloat() * 0.15F);
            }
        } else if (act == STUCK) {
            if (crook == null || crook.isRemoved()) return;
            Errand.turn(this, crook.position());
            if (gone == TUG_1 || gone == TUG_2) crook.tugged();
            if (gone == TUG_3) crook.comeLoose();
        } else if (act == COUNT && gone == 10) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
            playSound(CandyCaneLife.COUNT.get(), 1.0F, 0.9F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + way.x * 1.8, getY() + 0.4, getZ() + way.z * 1.8, 24, 0.5, 0.2, 0.5, 0.06);
            for (LivingEntity one : Blows.before(this, 3.4, 130)) if (hasLineOfSight(one) && Blows.strike(level, this, one, 1.2, position(), 0.9)) Blows.chill(one, 3, this);
        }
    }

    /** Stuck is only what is stuck in something: if the tree is felled he has his crook again. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (act != STUCK || crook != null && !crook.isRemoved() && crook.isFast()); }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        if (crook == null || crook.isRemoved()) return;
        if (crook.isStuck()) crook.comeLoose();
        else crook.letGo();
        if (act == STUCK && fallDistance < 1.5) acts().start(HAUL);
    }

    private void swing(ServerLevel level, int gone) {
        LivingEntity target = getTarget();
        if (gone < LET_GO && (target == null || !target.isAlive())) {
            acts().stop();
            return;
        }
        if (gone <= AIM) {
            aim = target.position().add(0, LOW - 0.05, 0);
            Errand.turn(this, aim);
        }
        if (gone % 6 == 3 && gone < LET_GO) playSound(CandyCaneLife.SWING.get(), 1.0F, 0.6F + gone * 0.02F);
        Vec3 from = release(), low = new Vec3(from.x, getY() + LOW, from.z), way = aim.subtract(low).normalize();                  // as flat as the ground is: past somebody it flies on
        if (gone >= 6 && gone < LET_GO && gone % 3 == 0) {                                                        // once he has made up his mind the line is a thick one
            double far = Math.min(FlungCrook.RANGE, level.clip(FlungCrook.sight(low, low.add(way.scale(FlungCrook.RANGE)), this)).getLocation().distanceTo(low));
            Blows.line(level, low.add(0, -0.2, 0), low.add(way.scale(far)).add(0, -0.2, 0), gone < AIM ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD, gone < AIM ? 0.8 : 0.35);
        }
        if (gone != LET_GO) return;
        playSound(CandyCaneLife.THROW.get(), 1.1F, 0.7F);
        crook = new FlungCrook(level, this, from, way, from.y - low.y);
        level.addFreshEntity(crook);
        felt = 0;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == JAB || act == COUNT || act == CATCH || crook == null || crook.isRemoved()) return;
        if (act == HAUL) crook.discard();                                                                         // it has been long enough
        else acts().start(act == THROW && crook.isStuck() ? STUCK : HAUL);
    }

    /** The crook is back in his hand. */
    void fetched(boolean somebody) {
        crook = null;
        if (somebody) acts().start(COUNT);
        else if (acts().is(HAUL) || acts().is(STUCK)) acts().start(CATCH);
    }

    // ------------------------------------------------------------------------- what it is to be hit
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean helpless = acts().is(STUCK);
        boolean hurt = super.hurtServer(level, source, helpless ? amount * 1.5F : amount);
        if (hurt && helpless) level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.7), getZ(), 8, 0.4, 0.4, 0.4, 0.2);
        if (hurt && acts().is(HAUL) && crook != null && (felt += amount) >= ENOUGH) crook.letGo();
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(JAB);
        return super.doHurtTarget(level, target);
    }

    /** Dead, unloaded or gone to another dimension: nobody hangs on a crook that nobody holds. */
    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (crook != null) crook.discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (crook != null) crook.discard();
    }
}

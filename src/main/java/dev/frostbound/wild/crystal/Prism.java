package dev.frostbound.wild.crystal;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It hung in the middle of the great chandelier, and all the light of the caverns went through it. At eight minutes to twelve there was none any more. The chain has not held; it has been looking for something to break ever
 * since. Its light goes from crystal to crystal, through three lenses, and comes out in three colors ({@link Zigzag}). Stand between them, break a crystal on the way, or strike a lens and send the light home.
 */
public class Prism extends WildMonster {
    static final Act FOCUS = Act.still("misc.focus", 36), BURN = Act.still("misc.burn", 36), GATHER = Act.still("misc.gather", 24), DAZED = Act.still("misc.dazed", 60), FLICK = Act.moving("attack.flick", 14);
    /** The light goes out a little before the act is over, so that the lenses have time to come home. */
    private static final int OUT = 31;

    private @Nullable Zigzag light;

    public Prism(EntityType<? extends Prism> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.12).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override protected Act[] repertoire() { return new Act[] {FOCUS, BURN, GATHER, DAZED, FLICK}; }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
        wings.setCanOpenDoors(false);
        return wings;
    }

    @Override public void travel(Vec3 input) {
        if (isNoGravity()) travelFlying(input, getSpeed());
        else super.travel(input);
    }

    /** Where its light comes from. */
    Vec3 heart() { return position().add(0, 1.2, 0); }

    /** Where one of its lenses is when it lets go of it, and where it takes it back: at the end of its arm, a block from the heart. */
    Vec3 arm(int k) { return heart().add(Vec3.directionFromRotation(0, armYaw(k))); }

    float armYaw(int k) { return yBodyRot - 120 * (k + 1); }

    @Nullable Zigzag light() { return light; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof WaterAvoidingRandomStrollGoal);
        goalSelector.addGoal(3, new Circle());
        goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 0.7));
    }

    // ------------------------------------------------------------------------- the attack
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 15 == 0 && far > 9 && far < 169 && hasLineOfSight(target);                               // looking for a way is not for every tick
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || light != null) return false;
        light = Zigzag.find(level, this, target);
        if (light == null) return false;
        getNavigation().stop();
        acts().start(FOCUS);
        playSound(CrystalLife.FOCUS.get(), 1.2F, 1);
        return true;
    }

    /** Somebody to send its light to, and every crystal on the way. Broken, the light goes astray for a moment, and then it goes out. While it is dazed it may fall as far as it likes. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (act == DAZED) return true;
        if (act != FOCUS && act != BURN) return super.goesOn(level, act, gone);
        LivingEntity target = getTarget();
        return light != null && !light.isLost(level) && target != null && target.isAlive() && target.level() == level;
    }

    /** Its lenses are still out there: it takes them back. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        put(level);
        if (act == FOCUS || act == BURN) acts().start(GATHER);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == FOCUS) {
            if (light == null) return;
            Errand.turn(this, target == null ? light.lens() : target.position());
            light.announce(level, gone, target);
            if (gone % 6 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 2, 0.5, 0.5, 0.5, 0);
        } else if (act == BURN) {
            if (light == null || !light.burn(level, gone, OUT)) return;
            Entity by = light.turner();
            put(level);
            acts().start(DAZED);
            setNoGravity(false);
            playSound(CrystalLife.FAIL.get(), 1.2F, 0.6F);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 24, 0.3, 0.3, 0.3, 0.12);
            hurtServer(level, damageSources().indirectMagic(this, by), 7);                                          // its own light, and it counts for whoever has turned the lens
        } else if (act == FLICK && gone == 7) {
            for (LivingEntity victim : Blows.around(this, position().add(0, -0.8, 0), 2.1, 3)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 0.85, position(), 0.7);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == FOCUS) acts().start(BURN);
        else if (act == BURN) {
            put(level);
            acts().start(GATHER);
        } else if (act == DAZED) setNoGravity(true);
    }

    /** Out with it, and with everything that belongs to it. */
    private void put(ServerLevel level) {
        if (light != null) light.end(level);
        light = null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return super.hurtServer(level, source, acts().is(DAZED) && source.getDirectEntity() != this ? amount * 1.5F : amount); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!acts().is(DAZED) && !isNoGravity()) setNoGravity(true);                                              // also if it was saved while it lay there
        if (light != null && !acts().is(FOCUS) && !acts().is(BURN)) put(level);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) put(level);
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) put(level);
        super.die(source);
    }

    /** Keeps at a distance from which it can see, over the heads, now here and now there. Whoever comes too near gets the long icicle. */
    private final class Circle extends Goal {
        private int next, flickIn;

        Circle() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { next = 0; }
        @Override public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            if (flickIn > 0) flickIn--;
            else if (!acts().busy() && distanceToSqr(target) < 5.5) {
                acts().start(FLICK);
                flickIn = 34;
            }
            if (--next > 0 && !(getNavigation().isDone() && next < 30)) return;
            next = 50;
            for (int go = 0; go < 6; go++) {
                double a = random.nextDouble() * Math.PI * 2, far = 5.5 + random.nextDouble() * 3;
                Vec3 at = target.position().add(Math.cos(a) * far, 1 + random.nextDouble() * 1.8, Math.sin(a) * far);
                if (!level().noCollision(Prism.this, getDimensions(getPose()).makeBoundingBox(at)) || !hasLineTo(target, at)) continue;
                if (getNavigation().moveTo(at.x, at.y, at.z, 1)) return;
            }
        }

        private boolean hasLineTo(LivingEntity target, Vec3 at) {
            return level().clip(new net.minecraft.world.level.ClipContext(at.add(0, 1.2, 0), target.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, Prism.this))
                .getType() == net.minecraft.world.phys.HitResult.Type.MISS;
        }
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}
}

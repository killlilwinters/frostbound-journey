package dev.frostbound.wild.clockwork;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * For two hundred years he struck the hours on the tower above the works. When the clock stopped at eight minutes to twelve he waited for the next stroke, and then he climbed down to look for it. He still has the
 * pendulum, and the roof. He moves only on the beat, all of his kind on the same one, and one can see it swing under his coat.
 *
 * <p>Tick, he lifts the hammer; tick, he has it over his head; and on the third beat it comes down, and a ring runs out over the ground from it. Three times. One has to jump it. It does not get over
 * a wall, and whom it catches goes on ringing ({@link Ringing}). Afterward the hammer has frozen to the ground, and that is the time to hit him.
 */
public class FrozenJack extends WildMonster {
    /** One beat of the great clock, in ticks. */
    static final int BEAT = 12;
    static final Act HOURS = Act.still("attack.hours", 9 * BEAT), HEAVE = Act.still("attack.heave", 5 * BEAT), BLOW = Act.still("attack.blow", 2 * BEAT);
    static final int FAR = 9;
    private static final int RAYS = 32, MOVES = 5, LOOSE = 3 * BEAT + 6;
    private static final double FAST = 0.45, HIGH = 0.45;
    /** So much pain while he counts, and he has to begin again. */
    private static final float OUT_OF_TIME = 8;

    private final List<Ring> rings = new ArrayList<>();
    private @Nullable Act due;
    private float pain;

    /** A ring under way: how high the ground is along each of its rays, block by block. Where a wall stood in the way there is nothing beyond it. */
    private static final class Ring {
        final Vec3 at;
        final double[][] ground = new double[RAYS][FAR + 1];
        final Set<LivingEntity> met = new HashSet<>();
        double wide;
        int known;

        Ring(Vec3 at) { this.at = at; }
    }

    public FrozenJack(EntityType<? extends FrozenJack> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override protected Act[] repertoire() { return new Act[] {HOURS, HEAVE, BLOW}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (due != null || !canPerformAttack(target)) return;
                resetAttackCooldown();
                due = BLOW;
            }
        });
    }

    // ------------------------------------------------------------------------- the beat
    static boolean onTheMove(long time) { return Math.floorMod(time, BEAT) < MOVES; }

    /** A jerk, and then nothing until the next one. */
    @Override public float getSpeed() { return onTheMove(level().getGameTime()) ? super.getSpeed() * 2.1F : 0; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        long time = level.getGameTime();
        if (Math.floorMod(time, BEAT) == 0) {
            if (due != null && !acts().busy()) {
                pain = 0;
                acts().start(due);
                due = null;
            }
            if (getTarget() != null || acts().busy()) {
                boolean even = Math.floorMod(time, 2 * BEAT) == 0;
                playSound(even ? ClockworkLife.TICK.get() : ClockworkLife.TOCK.get(), acts().is(HOURS) ? 1.2F : 0.6F, 1.0F);
            }
            if (!getNavigation().isDone() && onGround() && !acts().busy()) playSound(ClockworkLife.STEP.get(), 0.5F, 1.0F);
        }
        super.customServerAiStep(level);
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) if (!run(level, it.next())) it.remove();
    }

    /** On the first beat of what he does he turns to whom it is meant for: with a jerk, as with everything, but one can see him turn. */
    private void face() {
        LivingEntity target = getTarget();
        if (target == null) return;
        float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90, off = Mth.wrapDegrees(yaw - yBodyRot);
        yaw = yBodyRot + Math.clamp(off * 0.5F, -36F, 36F);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- the hour
    @Override protected boolean ready(LivingEntity target) { return due == null && distanceToSqr(target) < 8 * 8 && Math.abs(target.getY() - getY()) < 3 && hasLineOfSight(target); }

    /** He needs room to lift the hammer. He begins on the next beat and not before. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || acts().busy() || !level.noCollision(this, getBoundingBox().expandTowards(0, 0.9, 0))) return false;
        due = HOURS;
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act != HEAVE && gone < BEAT - 2) face();
        if (act == HOURS) {
            int beat = gone / BEAT;
            if (gone % BEAT == 1 && beat % 3 != 2 || gone % 3 == 0 && beat % 3 == 1) {                               // what is about to happen starts here, and this is how far it will get
                Vec3 at = head();
                Blows.ring(level, at.add(0, 0.05, 0), 0.8 + beat % 3 * 0.5, ParticleTypes.SNOWFLAKE, 10);
            }
            if (gone % BEAT == 0 && beat % 3 == 2) strike(level);
        } else if (act == HEAVE && (gone == BEAT || gone == 2 * BEAT || gone == 3 * BEAT || gone == LOOSE)) {                    // he pulls, he pulls harder, he pulls with all he has, and there it comes
            Vec3 at = head();
            boolean loose = gone == LOOSE;
            playSound(ClockworkLife.STUCK.get(), loose ? 1.2F : 0.8F, loose ? 1.2F : 0.6F + 0.12F * gone / BEAT);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.2, at.z, loose ? 30 : 4 * gone / BEAT, 0.3, 0.1, 0.3, loose ? 0.15 : 0.05);
        } else if (act == BLOW && gone == BEAT) {
            for (LivingEntity one : Blows.before(this, 3.2, 110)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.9);
        }
    }

    /** Where the hammer comes down. */
    private Vec3 head() {
        Vec3 ahead = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.6));
        return level().noCollision(this, getBoundingBox().move(ahead.subtract(position())).deflate(0.3)) ? ahead : position();
    }

    private void strike(ServerLevel level) {
        Vec3 at = head();
        playSound(ClockworkLife.STRIKE.get(), 1.4F, 1.0F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(at).below())), at.x, at.y + 0.1, at.z, 26, 0.4, 0.05, 0.4, 0.12);
        Ring ring = new Ring(at);
        for (int k = 0; k < RAYS; k++) ring.ground[k][0] = ground(level, at.x, at.y, at.z);
        rings.add(ring);
    }

    /** It feels its way over the ground as it goes: a wall that somebody has put up in front of it by then stops it as well. */
    private static void feel(ServerLevel level, Ring ring, int far) {
        for (; ring.known < Math.min(FAR, far); ring.known++) for (int k = 0; k < RAYS; k++) {
            double a = Math.PI * 2 * k / RAYS, y = ring.ground[k][ring.known], d = ring.known + 1;
            ring.ground[k][ring.known + 1] = Double.isNaN(y) ? y : ground(level, ring.at.x + Math.cos(a) * d, y, ring.at.z + Math.sin(a) * d);
        }
    }

    /** The ground at the next step of a ray: one block up or two down it follows, a wall or a drop is the end of it. */
    private static double ground(ServerLevel level, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y + 0.02, z);
        double top = top(level, p);
        if (!Double.isNaN(top)) return top - y <= 1.02 && Double.isNaN(top(level, p.above())) ? top : Double.NaN;
        for (int k = 1; k <= 2; k++) {
            top = top(level, p.below(k));
            if (!Double.isNaN(top)) return top;
        }
        return Double.NaN;
    }

    private static double top(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        VoxelShape shape = state.getCollisionShape(level, p);
        return shape.isEmpty() ? Double.NaN : p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
    }

    /** One tick of a ring. Whoever is off the ground when it comes by has not been met. */
    private boolean run(ServerLevel level, Ring ring) {
        ring.wide += FAST;
        if (ring.wide > FAR) return false;
        int far = (int) Math.round(ring.wide);
        feel(level, ring, far + 2);
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        for (int k = 0; k < RAYS; k++) {
            double y = ring.ground[k][far], a = Math.PI * 2 * k / RAYS;
            if (Double.isNaN(y)) continue;
            double x = ring.at.x + Math.cos(a) * ring.wide, z = ring.at.z + Math.sin(a) * ring.wide;
            level.sendParticles(crumbs, x, y + 0.15, z, 2, 0.12, 0.05, 0.12, 0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.25, z, 1, 0.05, 0.1, 0.05, 0.01);
        }
        for (LivingEntity one : Blows.around(this, ring.at, ring.wide + 0.4, 4)) {
            double dx = one.getX() - ring.at.x, dz = one.getZ() - ring.at.z, off = Math.sqrt(dx * dx + dz * dz);
            if (off < ring.wide - 0.6 || ring.met.contains(one)) continue;
            double y = ring.ground[Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI * 2) * RAYS), RAYS)][Math.min(FAR, (int) Math.round(off))];
            if (Double.isNaN(y) || one.getY() > y + HIGH || one.getY() < y - 1) continue;
            ring.met.add(one);
            if (Blows.strike(level, this, one, 0.6, ring.at, 0.25)) Ringing.strike(one, this);
        }
        return true;
    }

    @Override public void onActEnd(ServerLevel level, Act act) { if (act == HOURS) acts().start(HEAVE); }

    /** With both hands on a hammer that does not come up he cannot defend himself. And enough blows while he counts make him lose count. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(HEAVE) ? amount * 1.5F : amount);
        if (hurt && acts().is(HOURS) && (pain += amount) >= OUT_OF_TIME) {
            acts().stop();
            playSound(ClockworkLife.STUCK.get(), 1.0F, 0.6F);
        }
        return hurt;
    }

    // ------------------------------------------------------------------------- for the one who draws him
    private float stride;
    private int walked;

    /** How much he is walking, from 0 to 1. Between two beats he is walking too, he only does not move. */
    float stride() { return stride; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        if (Mth.square(getX() - xo) + Mth.square(getZ() - zo) > 1.0E-4) walked = tickCount;
        stride += ((tickCount - walked <= BEAT ? 1 : 0) - stride) * 0.25F;
    }
}

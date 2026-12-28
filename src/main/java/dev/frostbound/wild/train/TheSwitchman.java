package dev.frostbound.wild.train;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * He had the lever in his hand when it struck 11:52, and one minute later the train was to come. That minute never came to an end. So he makes trains himself: he plants the lever, swings his lantern, and rails of ice run
 * over the ground after whoever is there. Then he whistles.
 *
 * <p>Out: off the rails when it whistles, two steps are enough, or a jump over them. Or throw the lever, by hand, with a blow or an arrow: then the train takes the other way, and that one goes through himself. Best is a
 * friend who does it while one is running. Or hit him so hard that he forgets about it, or break the ground under the rails.
 */
public class TheSwitchman extends WildMonster {
    static final Act SWING = Act.moving("attack.swing", 20), PLANT = Act.still("attack.plant", 32), SIGNAL = Act.looping("attack.signal", 56, true), WHISTLE = Act.still("attack.whistle", 20), WAIT = Act.looping("attack.wait", 120, true),
        PULL = Act.still("misc.pull", 20), STRUCK = Act.still("misc.struck", 68);
    /** How far beside him the points lie, how long the trunk before them is, and how much farther than its victim the train goes. */
    static final int BESIDE = 3, TRUNK = 6, BEYOND = 4;
    private static final int MOST = 18;
    /** When the lever leaves his hand. It stands in the ground {@link SwitchLever#FLIGHT} ticks later. */
    private static final int THROWS = 13;
    private static final float ENOUGH = 10;

    private @Nullable Plan plan;
    private @Nullable IceTrack track;
    private @Nullable SwitchLever lever;
    private @Nullable LivingEntity puller;
    private final List<PaleTrain> train = new ArrayList<>();
    private final Set<LivingEntity> hit = new HashSet<>();
    private final List<BlockPos> out = new ArrayList<>();
    private Direction heading = Direction.NORTH;
    private boolean ended, climbs;
    private float pain;

    /** Where everything goes: the points, in which direction the trunk comes in, on which side of him they are, and where the lever stands. */
    record Plan(Vec3 stand, List<BlockPos> trunk, List<BlockPos> home, Direction way, Direction side, BlockPos lever) {}

    public TheSwitchman(EntityType<? extends TheSwitchman> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 2).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override protected Act[] repertoire() { return new Act[] {SWING, PLANT, SIGNAL, WHISTLE, WAIT, PULL, STRUCK}; }

    @Override protected int rest() { return 170 + getRandom().nextInt(60); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(SWING);
            }
        });
    }

    // ------------------------------------------------------------------------- where the rails go
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 10 == 0 && far > 12 && far < 15 * 15 && onGround() && target.onGround() && Math.abs(target.getY() - getY()) < 4 && hasLineOfSight(target);
    }

    /** From where he stands if it goes there, or else he walks to where it does. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || acts().busy() || errand().busy() || !onGround()) return false;
        clear();
        for (int k = 0; k < 14; k++) {
            BlockPos at = k == 0 ? blockPosition() : IceTrack.ground(level, blockPosition().offset(random.nextInt(11) - 5, 0, random.nextInt(11) - 5));
            if (at == null || k > 0 && at.distToCenterSqr(target.position()) < 16) continue;
            Plan one = plan(level, at, target.blockPosition());
            if (one == null) continue;
            if (!goThen(one.stand, target.position(), 1.2, () -> {
                plan = one;
                acts().start(PLANT);
            })) continue;
            return true;
        }
        return false;
    }

    /** The points beside him, a straight piece before them, a way from them to him, and at least the first block of the way to the other one. */
    static @Nullable Plan plan(ServerLevel level, BlockPos him, BlockPos whom) {
        BlockPos stand = IceTrack.ground(level, him);
        if (stand == null) return null;
        int dx = whom.getX() - him.getX(), dz = whom.getZ() - him.getZ();
        Direction way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Direction toward = way.getAxis() == Direction.Axis.X ? dz >= 0 ? Direction.SOUTH : Direction.NORTH : dx >= 0 ? Direction.EAST : Direction.WEST;
        for (Direction side : new Direction[] {toward, toward.getOpposite()}) {
            List<BlockPos> home = straight(level, stand, side, BESIDE);
            if (home.size() < BESIDE) continue;
            BlockPos fork = home.getLast();
            List<BlockPos> trunk = straight(level, fork, way.getOpposite(), TRUNK), first = straight(level, fork, way, 1);
            if (trunk.size() < 4 || first.isEmpty() || trunk.getFirst().getY() != fork.getY() || first.getFirst().getY() != fork.getY() || home.get(BESIDE - 2).getY() != fork.getY()) continue;      // the points themselves are level
            BlockPos lever = IceTrack.ground(level, stand.relative(side, BESIDE - 1).relative(way));
            if (lever == null || new Vec3(lever.getX() - whom.getX(), 0, lever.getZ() - whom.getZ()).lengthSqr() < 2) continue;
            List<BlockPos> back = new ArrayList<>(home.reversed().subList(1, BESIDE));                                // from the points to him, and one farther if there is room
            back.add(stand);
            List<BlockPos> beyond = straight(level, stand, side.getOpposite(), 2);
            back.addAll(beyond);
            List<BlockPos> all = new ArrayList<>(trunk.reversed());
            all.add(fork);
            return new Plan(Vec3.atBottomCenterOf(stand), all, back, way, side, lever);
        }
        return null;
    }

    /** So many blocks in a row over which rails can be laid; fewer if something is in the way. It does not go down and up again within one block. */
    private static List<BlockPos> straight(Level level, BlockPos from, Direction d, int most) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos before = null, at = from;
        for (int k = 0; k < most; k++) {
            BlockPos next = IceTrack.ground(level, at.relative(d));
            if (next == null || before != null && before.getY() > at.getY() && next.getY() > at.getY()) break;
            all.add(next);
            before = at;
            at = next;
        }
        return all;
    }

    /** One block nearer to them: straight on, or round a corner, and a corner is always level. */
    private void creep(ServerLevel level, Vec3 toward, boolean through) {
        if (track == null || ended || out.size() >= MOST) {
            ended = true;
            return;
        }
        BlockPos at = out.isEmpty() ? track.blocks(IceTrack.TRUNK).getLast() : out.getLast(), before = out.size() > 1 ? out.get(out.size() - 2) : track.blocks(IceTrack.TRUNK).get(out.isEmpty() ? track.trunk() - 1 : track.trunk());
        if (!through && !out.isEmpty() && at.closerToCenterThan(toward, 0.95)) return;                                // it is under their feet: there it waits
        Set<BlockPos> taken = new HashSet<>(out);
        for (int which : new int[] {IceTrack.TRUNK, IceTrack.BACK}) taken.addAll(track.blocks(which));
        BlockPos best = null;
        Direction where = heading;
        double least = Double.MAX_VALUE;
        for (Direction d : new Direction[] {heading, heading.getClockWise(), heading.getCounterClockWise()}) {
            if (d != heading && (through || out.isEmpty() || climbs)) continue;
            BlockPos next = IceTrack.ground(level, at.relative(d));
            if (next == null || taken.stream().anyMatch(p -> p.getX() == next.getX() && p.getZ() == next.getZ()) || lever != null && lever.blockPosition().getX() == next.getX() && lever.blockPosition().getZ() == next.getZ()) continue;
            if (d != heading && next.getY() != at.getY() || before.getY() > at.getY() && next.getY() > at.getY()) continue;
            double far = Mth.square(next.getX() + 0.5 - toward.x) + Mth.square(next.getZ() + 0.5 - toward.z) + (d == heading ? 0 : 0.4);
            if (far < least) {
                least = far;
                best = next;
                where = d;
            }
        }
        if (best == null) {
            ended = true;
            return;
        }
        track.add(IceTrack.OUT, where, best.getY() - at.getY());
        climbs = best.getY() != at.getY();
        heading = where;
        out.add(best);
        level.sendParticles(ParticleTypes.SNOWFLAKE, best.getX() + 0.5, best.getY() + 0.15, best.getZ() + 0.5, 4, 0.3, 0.03, 0.3, 0.01);
        track.level().playSound(null, best, TrainLife.RAILS.get(), getSoundSource(), 0.6F, 0.9F + random.nextFloat() * 0.3F);
    }

    // ------------------------------------------------------------------------- the attack
    boolean owns(IceTrack one) { return one == track; }

    boolean owns(SwitchLever one) { return one == lever; }

    @Nullable IceTrack track() { return track; }

    @Nullable SwitchLever lever() { return lever; }

    List<PaleTrain> train() { return train; }

    /** One train hits everybody only once, however many wagons it has. */
    boolean hits(LivingEntity one) { return hit.add(one); }

    void thrown(@Nullable LivingEntity by) {
        puller = by;
        if (track != null) track.set(true);
    }

    private void clear() {
        if (track != null) track.melt();
        track = null;
        lever = null;
        puller = null;
        plan = null;
        train.clear();
        hit.clear();
        out.clear();
        ended = climbs = false;
        pain = 0;
    }

    private void look(Vec3 at) {
        float yaw = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 10));
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        boolean there = target != null && target.isAlive() && target.level() == level;
        if (act == SWING) {
            if (gone == 9) playSound(TrainLife.SWING.get(), 0.9F, 1);
            if (gone == 12) for (LivingEntity one : Blows.before(this, 2.7, 100)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.5);
            return;
        }
        if (act == STRUCK || act == PULL) return;
        if (there) look(target.position());
        if (act == PLANT) {
            if (plan == null) {
                acts().stop();
                return;
            }
            if (gone == THROWS) plant(level, plan);
            else if (gone == THROWS + SwitchLever.FLIGHT) {
                track = IceTrack.lay(level, this, plan.trunk.getFirst());
                heading = plan.way;
            } else if (track != null) {
                int trunk = track.trunk(), back = track.blocks(IceTrack.BACK).size();
                if (trunk < plan.trunk.size() - 1) track.add(IceTrack.TRUNK, plan.way, plan.trunk.get(trunk + 1).getY() - plan.trunk.get(trunk).getY());
                else if (back < plan.home.size()) track.add(IceTrack.BACK, plan.side.getOpposite(), plan.home.get(back).getY() - (back == 0 ? plan.trunk.getLast() : plan.home.get(back - 1)).getY());
                if (gone % 3 == 0) playSound(TrainLife.RAILS.get(), 0.6F, 0.8F + gone * 0.01F);
            }
        } else if (track == null || lever == null || track.isRemoved() || lever.isRemoved()) stopIt();
        else if (act == SIGNAL) {
            if (gone % 3 == 0 && there) creep(level, target.position(), false);
            if (gone % 16 == 4) playSound(TrainLife.LANTERN.get(), 0.7F, 1);
        } else if (act == WHISTLE) {
            if (gone == 5) {
                playSound(TrainLife.WHISTLE.get(), 1.8F, 1);
                Vec3 toward = there ? target.position() : position();
                for (int k = 0; k < 3 && there && !out.isEmpty() && !out.getLast().closerToCenterThan(toward, 0.95); k++) creep(level, toward, false);
                for (int k = 0; k < BEYOND; k++) creep(level, toward, true);
            }
            if (gone > 5 && gone % 3 == 0) mark(level);
        } else if (act == WAIT) {
            if (gone == 0) for (double behind : new double[] {0, 2.5, 4.6}) train.add(PaleTrain.send(level, this, track, behind, train.isEmpty() ? null : train.getFirst()));
            if (gone == 1) level.playSound(null, track.first(), TrainLife.HORN.get(), getSoundSource(), 2, 1);
            if (gone < 20 && gone % 3 == 0) mark(level);
            if (gone > 5 && train.stream().allMatch(PaleTrain::isRemoved)) {
                boolean stands = lever != null && !lever.isRemoved();
                if (stands) lever.comeBack();
                clear();
                if (stands) acts().start(PULL);
                else acts().stop();
            }
        }
    }

    /** Whoever digs away the ground under a rail, or builds something on it, has stopped the train. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act == STRUCK || (track == null || track.whole(level)) && (lever == null || lever.stands(level)));
    }

    @Override protected void letItBe() { clear(); }

    /** Along every block of it, so that everybody sees where it will go. */
    private void mark(ServerLevel level) {
        if (track == null) return;
        for (BlockPos p : track.blocks(track.set() ? IceTrack.BACK : IceTrack.OUT)) level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
    }

    private void plant(ServerLevel level, Plan where) {
        lever = SwitchLever.plant(level, this, hand(), Vec3.atBottomCenterOf(where.lever));
        playSound(TrainLife.SWING.get(), 0.8F, 0.8F);
    }

    /** Where the foot of the staff is when he holds it out. */
    Vec3 hand() { return position().add(new Vec3(-0.4, 0.3, 0.5).yRot(-yBodyRot * Mth.DEG_TO_RAD)); }

    private void stopIt() {
        clear();
        acts().stop();
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PLANT) acts().start(SIGNAL);
        else if (act == SIGNAL) {
            if (out.isEmpty()) stopIt();
            else acts().start(WHISTLE);
        } else if (act == WHISTLE) acts().start(WAIT);
        else if (act == WAIT) clear();
    }

    /** It was for him, then. */
    void struck(ServerLevel level, PaleTrain by) {
        if (acts().is(STRUCK) || !isAlive()) return;
        LivingEntity who = puller;
        by.playSound(TrainLife.HIT.get(), 1.4F, 0.8F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 40, 0.4, 0.6, 0.4, 0.15);
        lever = null;
        acts().start(STRUCK);
        setInvulnerableTime(0);
        hurtServer(level, who instanceof ServerPlayer p ? damageSources().playerAttack(p) : who != null ? damageSources().mobAttack(who) : damageSources().generic(), 8);
        if (who instanceof ServerPlayer p) Advances.grant(List.of(p), "wrong_track");
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean lies = acts().is(STRUCK), hurt = super.hurtServer(level, source, lies ? amount * 1.5F : amount);
        if (!hurt || lies) return hurt;
        pain += amount;
        if (pain >= ENOUGH && isAlive() && (acts().is(PLANT) || acts().is(SIGNAL) || acts().is(WHISTLE))) {
            stopIt();
            playSound(TrainLife.GONE.get(), 1, 0.7F);
        }
        return hurt;
    }

    /** Is the lever in his hand? */
    boolean armed() { return !(acts().is(PLANT) && acts().gone() >= THROWS || acts().is(SIGNAL) || acts().is(WHISTLE) || acts().is(WAIT) || acts().is(STRUCK)); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if ((track != null || lever != null) && !acts().busy()) clear();
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(TrainLife.STEP.get(), 0.3F, 0.9F + random.nextFloat() * 0.2F); }
}

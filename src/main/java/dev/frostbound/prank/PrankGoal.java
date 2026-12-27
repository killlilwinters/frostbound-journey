package dev.frostbound.prank;

import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.mob.SnowballGoblin.Act;
import dev.frostbound.entity.projectile.PackedSnowball;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One prank from beginning to end. The goblin walks to its hiding place first, however long the way round is, and nothing begins before it is there; before it winds up and again before it lets go it looks
 * whether the way to the head is free. If there is no way it gives up without a sound. The times fit the animations in {@code tools/mobs/legion.py}; five ticks go by before one of them starts.
 */
public final class PrankGoal extends Goal {
    enum Step { HIDE, PEEK, SCOOP, OUT, THROW, WATCH, LAUGH, STARTLED, RUN }

    private static final int PATIENCE = 700, PEEK = 34, SCOOP = 25, IN_THE_SNOW = 12, LET_GO = 20, THROW = 29, IN_THE_AIR = 25, LAUGH = 52, STARTLED = 38, FRIGHT = 12;
    private static final int LOOK_AGAIN = 15, IN_VAIN = 6, TRIES = 4, SEEN = 30, RUN_LEAST = 60, RUN_MOST = 320, GIGGLES = 5;
    private static final double TIPTOE = 0.8, SCURRY = 1.12, FLIGHT = 1.15, BERTH = 4.2;                                                    // a sprinter can just catch it
    /** One in seven goes past the ear. */
    private static final int SLIPS = 7;

    private final SnowballGoblin goblin;
    private @Nullable ServerPlayer mark;
    private Step step = Step.HIDE;
    private PrankSpots.@Nullable Spot spot;
    private @Nullable Boolean hit;
    private int since, sneaking, wait, barren, tries, seen, zig = 1;
    /** Brought for this one prank, and gone after it. */
    private boolean brought;
    /** Asked for by an operator or a test: never a slip, and whatever else goes on does not matter. */
    private boolean asked;
    private boolean paid, quiet, fright;

    public PrankGoal(SnowballGoblin goblin) {
        this.goblin = goblin;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean begin(ServerPlayer mark, boolean brought, boolean asked) {
        if (this.mark != null || !goblin.isAlive()) return false;
        goblin.setTarget(null);
        goblin.getNavigation().stop();
        this.mark = mark;
        this.brought = brought;
        this.asked = asked;
        spot = null;
        sneaking = wait = barren = tries = seen = 0;
        paid = quiet = fright = false;
        goblin.getNavigation().setRequiredPathLength(48.0F);
        enter(Step.HIDE);
        return true;
    }

    @Nullable ServerPlayer mark() { return mark; }

    Step step() { return step; }

    boolean busy() { return mark != null; }

    @Override public boolean canUse() { return mark != null; }

    @Override public void start() { goblin.getNavigation().stop(); }

    @Override public boolean isInterruptable() { return false; }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    private void enter(Step next) {
        step = next;
        since = 0;
        if (next != Step.HIDE && next != Step.OUT && next != Step.RUN) goblin.getNavigation().stop();
        if (next == Step.THROW) hit = null;
        goblin.act(switch (next) {
            case HIDE, OUT -> Act.SNEAK;
            case PEEK -> Act.PEEK;
            case SCOOP -> Act.SCOOP;
            case THROW, WATCH -> Act.THROW;
            case LAUGH -> Act.LAUGH;
            case STARTLED -> Act.STARTLED;
            case RUN -> quiet ? Act.SNEAK : Act.RUN;
        });
    }

    @Override
    public void tick() {
        ServerPlayer mark = this.mark;
        if (mark == null || !(goblin.level() instanceof ServerLevel level)) return;
        since++;
        if ((mark.isRemoved() || mark.level() != level) && step != Step.RUN) {                                            // the joke has lost its point
            quiet = true;
            enter(Step.RUN);
        }
        if (step.ordinal() < Step.THROW.ordinal() && (++sneaking > PATIENCE || sneaking % 20 == 0 && !Pranks.stillOn(goblin, mark, asked))) {
            giveUp();
            return;
        }
        switch (step) {
            case HIDE -> hide(level, mark);
            case PEEK -> {
                face(mark, 25);
                if (noticed(mark)) startle(true);
                else if (since % 10 == 0 && !PrankSpots.good(level, mark, spot)) again();
                else if (since >= PEEK) enter(Step.SCOOP);
            }
            case SCOOP -> {
                face(mark, 25);
                if (since == IN_THE_SNOW) scoop(level);
                if (since >= SCOOP) enter(spot.stand().equals(spot.hide()) ? Step.THROW : Step.OUT);
            }
            case OUT -> {
                if (since > 50) again();
                else if (walk(level, spot.stand(), 1.0)) {
                    if (aim(level, mark) == null) again();
                    else enter(Step.THROW);
                }
            }
            case THROW -> {
                face(mark, 60);
                if (since == LET_GO && !letGo(level, mark)) again();
                else if (since >= THROW) enter(Step.WATCH);
            }
            case WATCH -> {
                face(mark, 25);
                if (hit == null && since < IN_THE_AIR) return;
                if (Boolean.TRUE.equals(hit)) {
                    enter(Step.LAUGH);
                    say(MobSounds.GOBLIN_LAUGH.get(), 1.2F, 1.0F);
                } else startle(false);
            }
            case LAUGH -> {
                face(mark, 25);
                if (since >= LAUGH || since > 15 && goblin.distanceToSqr(mark) < 3.5 * 3.5) enter(Step.RUN);
            }
            case STARTLED -> {
                if (since >= (fright || goblin.distanceToSqr(mark) < 9 ? FRIGHT : STARTLED)) enter(Step.RUN);
            }
            case RUN -> run(level, mark);
        }
    }

    // ---------------------------------------------------------------------------------------------------- getting there
    private void hide(ServerLevel level, ServerPlayer mark) {
        if (noticed(mark)) {
            startle(true);
            return;
        }
        if (spot != null && since % 10 == 0 && !PrankSpots.good(level, mark, spot)) spot = null;
        if (spot == null) {
            goblin.getNavigation().stop();                                                                                // it thinks first, and does not wander on to where it was going
            if (--wait > 0 || !goblin.onGround()) return;
            wait = LOOK_AGAIN;
            spot = choose(level, mark);
            if (spot == null && ++barren >= IN_VAIN) giveUp();
            return;
        }
        barren = 0;
        if (walk(level, spot.hide(), goblin.distanceToSqr(mark) > 13 * 13 ? SCURRY : TIPTOE)) enter(Step.PEEK);
    }

    /** The best place it can really get to. */
    private PrankSpots.@Nullable Spot choose(ServerLevel level, ServerPlayer mark) {
        for (PrankSpots.Spot s : PrankSpots.around(level, mark)) {
            if (there(level, s.hide())) return s;
            Path way = goblin.getNavigation().createPath(s.hide(), 0);
            if (way != null && way.canReach() && keepsAway(way, mark)) return s;
        }
        return null;
    }

    /** Nobody sneaks up on somebody by way of their boots: the way round has to be a wide one, but whoever is close already may still leave. */
    private boolean keepsAway(Path way, ServerPlayer mark) {
        double least = Math.min(BERTH, goblin.distanceTo(mark) - 0.5);
        for (int k = 0; k < way.getNodeCount(); k++) if (Vec3.atBottomCenterOf(way.getNodePos(k)).distanceTo(mark.position()) < least) return false;
        return true;
    }

    private boolean there(ServerLevel level, BlockPos p) {
        Vec3 to = PrankSpots.feet(level, p).subtract(goblin.position());
        return to.horizontalDistanceSqr() < 0.25 * 0.25 && Math.abs(to.y) < 0.6 && goblin.onGround();
    }

    /** One step on the way; true once it stands there. The last few inches the feet find without a path. */
    private boolean walk(ServerLevel level, BlockPos p, double speed) {
        if (there(level, p)) return true;
        Vec3 to = PrankSpots.feet(level, p);
        var navigation = goblin.getNavigation();
        if (!navigation.isDone() && p.equals(navigation.getTargetPos())) {
            navigation.setSpeedModifier(speed);
        } else if (goblin.position().subtract(to).horizontalDistanceSqr() < 1.3 && Math.abs(to.y - goblin.getY()) < 0.6) {
            navigation.stop();                                                                                             // whatever way it was on before
            goblin.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        } else if (goblin.onGround()) {
            Path way = navigation.createPath(p, 0);
            if (way == null || !way.canReach() || !navigation.moveTo(way, speed)) {
                spot = null;
                again();
            }
        }
        return false;
    }

    /** They look its way, for longer than a glance, or have come too near. */
    private boolean noticed(ServerPlayer mark) {
        double far = goblin.distanceToSqr(mark);
        boolean looks = far < 16 * 16 && PrankSpots.facing(mark, goblin.position()) > 0.8 && mark.hasLineOfSight(goblin);
        seen = looks ? seen + 1 : Math.max(0, seen - 1);
        return seen > SEEN || far < 3 * 3 && mark.hasLineOfSight(goblin);
    }

    private void face(ServerPlayer mark, float turn) {
        Vec3 to = mark.position().subtract(goblin.position());
        float yaw = Mth.approachDegrees(goblin.getYRot(), (float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90, turn);
        goblin.setYRot(yaw);
        goblin.setYBodyRot(yaw);
        goblin.getLookControl().setLookAt(mark, 60, 40);
    }

    /** The place was no good after all. A few times it looks for another one. */
    private void again() {
        spot = null;
        wait = 0;
        if (++tries > TRIES) giveUp();
        else if (step != Step.HIDE) enter(Step.HIDE);
    }

    /** Nothing has happened, and nobody shall know. */
    private void giveUp() {
        if (mark != null) Pranks.nextTime(mark);
        if (!brought) {
            end();
            return;
        }
        quiet = true;
        enter(Step.RUN);
    }

    // ------------------------------------------------------------------------------------------------------- the throw
    private void scoop(ServerLevel level) {
        Vec3 at = goblin.position().add(goblin.getViewVector(1).multiply(0.5, 0, 0.5));
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), at.x, at.y + 0.1, at.z, 8, 0.12, 0.04, 0.12, 0.04);
        say(MobSounds.GOBLIN_SCOOP.get(), 0.5F, 1.0F);
    }

    /** Where the head will be when the snowball gets there, or null when something is in between. */
    private @Nullable Vec3 aim(ServerLevel level, ServerPlayer mark) {
        Vec3 head = mark.getEyePosition(), hand = PrankSpots.hand(goblin.position(), head);
        Vec3 lead = mark.getKnownMovement().multiply(1, 0, 1);
        if (lead.lengthSqr() < 1.0) head = head.add(lead.scale(PrankSpots.ticks(hand, head)));                       // not for somebody who was just teleported
        return PrankSpots.blocked(level, hand, head, goblin, mark) ? null : PrankSpots.flight(level, hand, head, goblin);
    }

    private boolean letGo(ServerLevel level, ServerPlayer mark) {
        Vec3 way = aim(level, mark);
        if (way == null) return false;
        boolean slip = !asked && goblin.getRandom().nextInt(SLIPS) == 0;
        if (slip) way = way.yRot((goblin.getRandom().nextBoolean() ? 1 : -1) * 0.13F).add(0, 0.04, 0);
        Vec3 hand = PrankSpots.hand(goblin.position(), mark.getEyePosition());
        PackedSnowball ball = new PackedSnowball(level, goblin, new ItemStack(Items.SNOWBALL)).prank(this::landed);
        ball.setPos(hand);
        Projectile.spawnProjectileUsingShoot(ball, level, ItemStack.EMPTY, way.x, way.y, way.z, (float) way.length(), asked ? 0.0F : 1.0F);
        goblin.playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.5F, 1.5F);
        Pranks.thrown(mark);
        return true;
    }

    private void landed(PackedSnowball ball, HitResult where) {
        if (mark == null || !(ball.level() instanceof ServerLevel level)) return;
        boolean head = where instanceof EntityHitResult who && who.getEntity() instanceof ServerPlayer victim && Pranks.struck(level, goblin, victim, ball, where.getLocation());
        hit = head;
    }

    // ----------------------------------------------------------------------------------------------------- and the flight
    private void startle(boolean fright) {
        this.fright = fright;
        enter(Step.STARTLED);
        say(MobSounds.GOBLIN_GASP.get(), 0.9F, 1.0F);
        if (fright && mark != null && !Boolean.TRUE.equals(hit)) Pranks.nextTime(mark);
    }

    /** Somebody has struck it, or got hold of its collar. */
    public void disturb(@Nullable Entity by) {
        if (mark == null) return;
        boolean pays = !paid && by instanceof ServerPlayer;
        if (pays) {
            paid = true;
            Pranks.caught(goblin, (ServerPlayer) by);
        }
        if (goblin.isAlive() && (pays || step != Step.RUN && step != Step.STARTLED)) {
            quiet = false;
            startle(true);
        }
    }

    private void run(ServerLevel level, ServerPlayer mark) {
        boolean cheerful = Boolean.TRUE.equals(hit) && !paid;
        if (since == 1 || since % 16 == 0 || goblin.getNavigation().isDone()) dash(level, mark);
        int giggle = since / 26;
        if (cheerful && since % 26 == 4 && giggle < GIGGLES) say(MobSounds.GOBLIN_GIGGLE.get(), 1.1F - 0.2F * giggle, 1.0F + 0.03F * giggle);
        if (since < RUN_LEAST) return;
        boolean watched = Pranks.watched(level, goblin);
        if (!watched || goblin.distanceToSqr(mark) > 40 * 40 || since > RUN_MOST) gone(level, watched);
    }

    /** A few steps this way, a few that way, and always further off. */
    private void dash(ServerLevel level, ServerPlayer mark) {
        double speed = quiet ? 1.0 : FLIGHT;
        Vec3 away = goblin.position().subtract(mark.position()).multiply(1, 0, 1).normalize();
        zig = -zig;
        for (int far : new int[]{8, 4}) for (int turn : new int[]{34, -20, 62, -62, 95, -95}) {                               // with its back to a wall it goes along the wall
            Vec3 to = goblin.position().add(away.yRot((float) Math.toRadians(zig * turn)).scale(far));
            BlockPos p = PrankSpots.ground(level, BlockPos.containing(to.x, goblin.getY() + 0.5, to.z), 5);
            Path way = p == null ? null : goblin.getNavigation().createPath(p, 1);
            if (way != null && way.canReach() && goblin.getNavigation().moveTo(way, speed)) return;
        }
        Vec3 to = DefaultRandomPos.getPosAway(goblin, 14, 7, mark.position());
        if (to != null) goblin.getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    /** Over the next hill. Whoever was brought is not there any more; if somebody still looks, it dives into the snow. */
    private void gone(ServerLevel level, boolean watched) {
        boolean leaves = brought;
        end();
        if (!leaves) return;
        if (watched) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), goblin.getX(), goblin.getY(0.3), goblin.getZ(), 24, 0.25, 0.2, 0.25, 0.08);
            level.sendParticles(ParticleTypes.POOF, goblin.getX(), goblin.getY(0.4), goblin.getZ(), 10, 0.2, 0.2, 0.2, 0.02);
            say(MobSounds.GOBLIN_SCOOP.get(), 0.8F, 0.8F);
        }
        goblin.discard();
    }

    private void end() {
        ServerPlayer mark = this.mark;
        this.mark = null;
        spot = null;
        hit = null;
        goblin.getNavigation().stop();
        goblin.getNavigation().setRequiredPathLength(16.0F);
        goblin.act(Act.NONE);
        goblin.setLastHurtByMob(null);                                                                                // it was all in fun
        goblin.rest(mark);
    }

    private void say(SoundEvent sound, float loud, float pitch) { goblin.playSound(sound, loud, pitch * (0.95F + goblin.getRandom().nextFloat() * 0.1F)); }
}

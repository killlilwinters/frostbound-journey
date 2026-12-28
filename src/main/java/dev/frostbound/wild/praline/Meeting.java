package dev.frostbound.wild.praline;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.tinsel.Footing;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Two {@link Jackalope}s settle it. There is one clock for both of them, so that neither can be ahead of the other. It takes a level, free line of eight blocks; if somebody builds something on it, or one of the two is gone or hurt,
 * it is over for both, and nobody is left lying about.
 */
final class Meeting {
    enum Stage { GATHER, BOW, BACK, HOPS, WHIRL, STARE, STAMP, AT_YOU, SORRY, HURRY, FAN, FOLLOW, RISE, THANKS }

    static final int HOPS = 10;
    /** From the middle to each of them when they bow and when they stand back to back, and the length of a hop. */
    static final double APART = 1.12, BACKS = 0.62, STEP = 0.3, HALF = BACKS + HOPS * STEP + 0.35;
    /** A hop: how fast it leaves the ground, and in how many ticks it gets on. */
    private static final double UP = 0.26;
    private static final int GLIDE = 7;
    /** When the foot comes down; when the other one has fallen over; how long somebody has to duck. */
    private static final int BANG = 10, FALLEN = 52, DUCK = 60, PATIENCE = 220;
    /** Whoever is this near may be meant. */
    private static final double NEAR = 11;
    /** From the one that lies there to the one that fans it: near enough for the air, too far for the antlers when it gets up. */
    private static final double BESIDE = 1.6;

    final Jackalope a, b;
    private final Vec3 middle, way;
    private Stage stage = Stage.GATHER;
    private int t = -1, hop;
    private long now = -1;
    private boolean thereA, thereB, over;
    /** The one that stamps, and the one that faints. */
    private Jackalope bold, faint;
    private @Nullable ServerPlayer you;
    private Vec3 help = Vec3.ZERO;
    /** Whether it lies down as well, instead of helping. Left to chance unless somebody has said so. */
    @Nullable Boolean follows;

    private Meeting(Jackalope a, Jackalope b, Vec3 middle, Vec3 way) {
        this.a = a;
        this.b = b;
        this.middle = middle;
        this.way = way;
        bold = a;
        faint = b;
    }

    Stage stage() { return stage; }
    Jackalope faint() { return faint; }
    int hop() { return hop; }

    // ------------------------------------------------------------------------- where
    /** Looks for a line both can get to. False, and nothing has happened, if there is none. */
    static boolean arrange(ServerLevel level, Jackalope a, Jackalope b) {
        Vec3 between = a.position().add(b.position()).scale(0.5);
        int first = a.getRandom().nextInt(8), tries = 0;
        for (int[] off : new int[][] {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {4, 4}, {-4, -4}, {4, -4}, {-4, 4}}) {
            BlockPos p = Footing.near(level, BlockPos.containing(between.x + off[0], Math.max(a.getY(), b.getY()) + 0.5, between.z + off[1]), 2, 4, 1);
            if (p == null) continue;
            Vec3 middle = Vec3.atBottomCenterOf(p);
            for (int k = 0; k < 4; k++) {
                Vec3 way = Vec3.directionFromRotation(0, (first + k) % 8 * 45);
                if (!clear(level, a, middle, way)) continue;
                if (a.position().subtract(b.position()).dot(way) < 0) way = way.scale(-1);                       // each to its own side: they need not walk through each other
                if (new Meeting(a, b, middle, way).gather()) return true;
                if (++tries == 2) return false;
            }
        }
        return false;
    }

    private static boolean clear(ServerLevel level, Jackalope one, Vec3 middle, Vec3 way) {
        for (double d = 0; d <= HALF; d += 0.5) if (!one.canStand(level, middle.add(way.scale(d))) || !one.canStand(level, middle.add(way.scale(-d)))) return false;
        return true;
    }

    private Vec3 spot(Jackalope one, double far) { return middle.add(way.scale(one == a ? far : -far)); }

    private boolean gather() {
        if (!a.errand().begin(spot(a, APART), middle, 0.6, 1.15, PATIENCE, () -> arrived(a), this::end)) return false;
        if (!b.errand().begin(spot(b, APART), middle, 0.6, 1.15, PATIENCE, () -> arrived(b), this::end)) {
            over = true;
            a.errand().forget();
            a.getNavigation().stop();
            return false;
        }
        a.meets(this);
        b.meets(this);
        return true;
    }

    private void arrived(Jackalope one) {
        if (over) return;
        if (one == a) thereA = true;
        else thereB = true;
        if (stage == Stage.GATHER) one.acts().start(Jackalope.UP);
    }

    // ------------------------------------------------------------------------- one clock for both
    private Jackalope other(Jackalope one) { return one == a ? b : a; }

    private static boolean well(Jackalope one, ServerLevel level) { return one.isAlive() && !one.isRemoved() && one.level() == level && !one.isPassenger() && !one.isLeashed() && !one.isInWater(); }

    void tick(ServerLevel level) {
        if (over || now == level.getGameTime()) return;
        now = level.getGameTime();
        if (!well(a, level) || !well(b, level) || a.meeting() != this || b.meeting() != this || a.distanceToSqr(b) > 26 * 26) {
            end();
            return;
        }
        t++;
        switch (stage) {
            case GATHER -> {
                if (thereA && thereB && a.acts().is(Jackalope.READY) && b.acts().is(Jackalope.READY)) go(Stage.BOW, Jackalope.BOW, Jackalope.BOW);
                else if (t > PATIENCE + 40) end();
            }
            case BOW -> { if (t >= Jackalope.BOW.ticks()) go(Stage.BACK, Jackalope.BACK, Jackalope.BACK); }
            case BACK -> { if (t >= Jackalope.BACK.ticks()) hops(level); }
            case HOPS -> {
                if (t < Jackalope.HOP.ticks() || !a.onGround() || !b.onGround()) {
                    if (t > 40) end();
                } else hops(level);
            }
            case WHIRL -> { if (t >= Jackalope.WHIRL.ticks()) go(Stage.STARE, Jackalope.STARE, Jackalope.STARE); }
            case STARE -> { if (t >= Jackalope.STARE.ticks()) fire(level); }
            case STAMP -> stamp();
            case AT_YOU -> atYou(level);
            case SORRY -> sorry(level);
            case HURRY -> { if (t > PATIENCE + 40) alone(); }
            case FAN -> fan(level);
            case FOLLOW -> follow();
            case RISE -> { if (t >= Jackalope.RISE.ticks()) thanks(); }
            case THANKS -> { if (t >= Jackalope.BOW.ticks()) done(level); }
        }
    }

    private void go(Stage next, @Nullable Act first, @Nullable Act second) {
        stage = next;
        t = 0;
        if (first != null) a.acts().start(first);
        if (second != null) b.acts().start(second);
    }

    /** The line is looked at anew before every hop. */
    private void hops(ServerLevel level) {
        if (hop == HOPS) {
            go(Stage.WHIRL, Jackalope.WHIRL, Jackalope.WHIRL);
            return;
        }
        if (!a.canStand(level, a.position().add(way.scale(STEP))) || !b.canStand(level, b.position().add(way.scale(-STEP)))) {
            end();
            return;
        }
        hop++;
        go(Stage.HOPS, Jackalope.HOP, Jackalope.HOP);
    }

    // ------------------------------------------------------------------------- what each of them does meanwhile
    void acts(ServerLevel level, Jackalope one, Act act, int gone) {
        if (over) return;
        float out = yaw(one == a ? way : way.scale(-1));
        if (act == Jackalope.BOW) {
            if (stage == Stage.BOW && gone < 10) glide(level, one, spot(one, APART));
            if (stage == Stage.THANKS && gone < 11) apart(level, one);
            one.face(other(one).position());
            if (gone == 16) one.playSound(PralineLife.BOW.get(), 0.6F, one == a ? 1 : 1.12F);
        } else if (act == Jackalope.BACK) {
            one.face(Mth.approachDegrees(one.getYRot(), out, 26));
            if (gone > 4) glide(level, one, spot(one, BACKS));
            if (gone == 3) dust(level, one, 4);
        } else if (act == Jackalope.HOP) {
            one.face(out);
            Vec3 on = gone < GLIDE ? spot(one, BACKS + hop * STEP).subtract(one.position()).scale(1.0 / (GLIDE - gone)) : Vec3.ZERO;
            one.setDeltaMovement(on.x, gone == 0 ? UP : one.getDeltaMovement().y, on.z);
            if (gone == 0) one.playSound(PralineLife.HOP.get(), 0.8F, 0.8F + hop * 0.045F);                         // one can hear them count
            if (gone == 7) dust(level, one, 3);
        } else if (act == Jackalope.WHIRL) {
            if (gone == 2) one.playSound(PralineLife.WHIRL.get(), 0.7F, 1);
            if (gone >= 3 && gone < 11) one.face(out + (gone - 2) * 22.5F);
            if (gone == 11) {
                one.face(other(one).position());
                dust(level, one, 10);
            }
        } else if (act == Jackalope.STAMP) {
            if (you != null) one.face(you.position());
            if (gone == BANG) {
                one.playSound(PralineLife.STAMP.get(), 1.4F, 1);
                dust(level, one, 12);
            }
        } else if (act == Jackalope.FAINT) {
            if (gone == 1) one.playSound(PralineLife.GASP.get(), 1, 1);
            if (gone == 38) one.playSound(PralineLife.GASP.get(), 0.8F, 0.75F);
            if (gone == FALLEN) {
                one.playSound(PralineLife.THUD.get(), 1.2F, 1);
                dust(level, one, 14);
            }
            if (gone == 60) one.playSound(PralineLife.SIGH.get(), 0.8F, 1);
        } else if (act == Jackalope.FOLLOW) {
            if (gone < 10) step(level, one);
            if (gone == 20) one.playSound(PralineLife.GASP.get(), 1, 0.9F);
            if (gone == 33) {
                one.playSound(PralineLife.THUD.get(), 1.2F, 0.95F);
                dust(level, one, 14);
            }
        } else if (act == Jackalope.AGHAST) {
            if (gone == 2 || gone == 18) one.playSound(PralineLife.AGHAST.get(), 0.8F, gone == 2 ? 1 : 1.2F);
        } else if (act == Jackalope.FAN) {
            if (you == null && gone < 10) step(level, one);
            if (gone > 5 && gone < 58 && gone % 7 == 0) one.playSound(PralineLife.FAN.get(), 0.6F, 0.9F + one.getRandom().nextFloat() * 0.2F);
            if (gone > 5 && gone < 58 && gone % 7 == 3) {
                Vec3 air = one.position().add(Vec3.directionFromRotation(0, one.getYRot()).scale(0.7));
                level.sendParticles(ParticleTypes.POOF, air.x, air.y + 0.35, air.z, 1, 0.12, 0.05, 0.12, 0.005);
            }
        } else if (act == Jackalope.RISE && gone == 28) one.playSound(PralineLife.WELL.get(), 0.9F, 1);
    }

    private static float yaw(Vec3 to) { return (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90; }

    /** The last bit is shuffled: where a path ends is not exact enough for two who want to stand on one line. */
    private static void glide(ServerLevel level, Jackalope one, Vec3 to) {
        Vec3 on = to.subtract(one.position()).multiply(0.35, 0, 0.35);
        if (on.lengthSqr() > 0.04) on = on.normalize().scale(0.2);
        if (level.noCollision(one, one.getBoundingBox().move(on).deflate(0.02))) one.setDeltaMovement(on.x, one.getDeltaMovement().y, on.z);
    }

    /** The last step to the one that lies there. */
    private void step(ServerLevel level, Jackalope one) {
        glide(level, one, help);
        one.face(faint.position());
    }

    /** So close as one stands beside a sick bed, two pairs of antlers have no room for a bow: each of them takes half a step back. */
    private void apart(ServerLevel level, Jackalope one) {
        Vec3 from = one.position().subtract(other(one).position()).multiply(1, 0, 1);
        double missing = APART * 2 - from.length();
        if (missing > 0.02) glide(level, one, one.position().add(from.normalize().scale(missing / 2)));
    }

    private static void dust(ServerLevel level, Jackalope one, int count) {
        BlockState ground = level.getBlockState(one.getBlockPosBelowThatAffectsMyMovement());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), one.getX(), one.getY() + 0.1, one.getZ(), count, 0.25, 0.04, 0.25, 0.04);
    }

    // ------------------------------------------------------------------------- and what comes of it
    /** One of them stamps. If there is somebody with a carrot, and in sight, it is meant for them. */
    private void fire(ServerLevel level) {
        boolean first = a.getRandom().nextBoolean();
        bold = first ? a : b;
        faint = first ? b : a;
        you = null;
        for (ServerPlayer one : level.players()) {
            if (one.isSpectator() || !one.isAlive() || !(a.isFood(one.getMainHandItem()) || a.isFood(one.getOffhandItem()))) continue;
            Jackalope near = a.distanceToSqr(one) < b.distanceToSqr(one) ? a : b;
            if (near.distanceToSqr(one) > NEAR * NEAR || !near.hasLineOfSight(one)) continue;
            you = one;
            bold = near;
            faint = other(near);
            break;
        }
        stage = you == null ? Stage.STAMP : Stage.AT_YOU;
        t = 0;
        bold.acts().start(Jackalope.STAMP);
        faint.acts().start(you == null ? Jackalope.STARE : Jackalope.UP);
    }

    private void stamp() {
        if (t == BANG) faint.acts().start(Jackalope.FAINT);
        if (t == Jackalope.STAMP.ticks()) bold.acts().start(Jackalope.READY);                                    // that will have taught it
        if (t == BANG + Jackalope.FAINT.ticks()) faint.acts().start(Jackalope.GONE);
        if (t == BANG + FALLEN + 8) bold.acts().start(Jackalope.AGHAST);
        if (t == BANG + FALLEN + 8 + Jackalope.AGHAST.ticks()) hurry();
    }

    /** They have a moment to go down. If they do, both are beside themselves. If they do not, it is the one that has stamped that cannot bear it. */
    private void atYou(ServerLevel level) {
        if (you == null || !you.isAlive() || you.isRemoved() || you.level() != level) {
            end();
            return;
        }
        if (t == Jackalope.STAMP.ticks()) bold.acts().start(Jackalope.READY);
        if (t > BANG && (you.isShiftKeyDown() || you.isCrouching())) {
            go(Stage.SORRY, Jackalope.AGHAST, Jackalope.AGHAST);
            return;
        }
        if (t < DUCK) return;
        you = null;
        Jackalope poor = bold;
        bold = faint;
        faint = poor;
        stage = Stage.STAMP;                                                                                       // from the bang on, with the parts changed
        t = BANG;
        faint.acts().start(Jackalope.FAINT);
        bold.acts().start(Jackalope.READY);
    }

    /** One to the left of them, one to the right, and air from both sides. */
    private void sorry(ServerLevel level) {
        if (you == null || !you.isAlive() || you.isRemoved() || you.level() != level) {
            end();
            return;
        }
        if (t < Jackalope.AGHAST.ticks()) return;
        if (t == Jackalope.AGHAST.ticks()) {
            thereA = thereB = false;
            a.acts().stop();
            b.acts().stop();
            Vec3 at = you.position(), side = way.scale(1.1);
            boolean gotA = a.errand().begin(at.add(side), at, 0.8, 1.5, 120, () -> arrived(a), this::end), gotB = !over && b.errand().begin(at.subtract(side), at, 0.8, 1.5, 120, () -> arrived(b), this::end);
            if (!gotA || !gotB) end();
            return;
        }
        if (!thereA || !thereB) return;
        if (you.distanceToSqr(a) > 9 || you.distanceToSqr(b) > 9) {
            end();                                                                                              // they are quite well, it seems
            return;
        }
        a.face(you.position());
        b.face(you.position());
        go(Stage.FAN, Jackalope.FAN, Jackalope.FAN);
        you.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        Advances.grant(List.of(you), "ten_hops");
    }

    private void hurry() {
        stage = Stage.HURRY;
        t = 0;
        if (bold.acts().busy()) bold.acts().stop();
        Vec3 at = faint.position(), from = bold.position().subtract(at).multiply(1, 0, 1).normalize();
        help = at.add(from.scale(BESIDE));
        if (!bold.errand().begin(help, at, 0.7, 1.4, PATIENCE, this::help, this::alone)) alone();
    }

    private void help() {
        if (over) return;
        boolean lies = follows != null ? follows : bold.getRandom().nextInt(4) == 0;
        stage = lies ? Stage.FOLLOW : Stage.FAN;
        t = 0;
        bold.face(faint.position());
        bold.acts().start(lies ? Jackalope.FOLLOW : Jackalope.FAN);
    }

    /** It looks up exactly when the other one looks away. */
    private void fan(ServerLevel level) {
        if (you == null) {
            if (t == 24) faint.acts().start(Jackalope.PEEK);
            if (t == 24 + Jackalope.PEEK.ticks()) {
                rise(faint);
                bold.acts().start(Jackalope.UP);
            }
        } else if (t >= Jackalope.FAN.ticks()) done(level);
    }

    /** Now both of them lie there, and each of them waits for the other one to help it. */
    private void follow() {
        int lying = t - Jackalope.FOLLOW.ticks();
        if (lying == 0) bold.acts().start(Jackalope.GONE);
        if (lying == 40) faint.acts().start(Jackalope.PEEK);
        if (lying == 60) bold.acts().start(Jackalope.PEEK);
        if (lying == 40 + Jackalope.PEEK.ticks()) faint.acts().start(Jackalope.RISE);
        if (lying == 60 + Jackalope.PEEK.ticks()) bold.acts().start(Jackalope.GONE);                            // it has seen that nobody is coming
        if (lying == 40 + Jackalope.PEEK.ticks() + Jackalope.RISE.ticks()) {
            rise(bold);
            faint.acts().start(Jackalope.READY);
        }
    }

    private void rise(Jackalope one) {
        stage = Stage.RISE;
        t = 0;
        one.acts().start(Jackalope.RISE);
    }

    /** Nobody has come. After a while one is well again all the same. */
    private void alone() {
        if (over) return;
        if (bold.errand().busy()) bold.errand().forget();
        rise(faint);
        bold.acts().start(Jackalope.UP);
    }

    private void thanks() { go(Stage.THANKS, Jackalope.BOW, Jackalope.BOW); }

    private void done(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (!one.isSpectator() && Math.min(one.distanceToSqr(a), one.distanceToSqr(b)) < 20 * 20) Advances.grant(List.of(one), "ten_hops");
        end();
    }

    boolean isOver() { return over; }

    /** Whatever they were doing, they are two hares again. */
    void end() {
        if (over) return;
        over = true;
        for (Jackalope one : new Jackalope[] {a, b}) {
            if (one.meeting() != this) continue;
            one.meets(null);
            one.errand().forget();
            one.getNavigation().stop();
            if (one.acts().busy()) one.acts().stop();
        }
    }
}

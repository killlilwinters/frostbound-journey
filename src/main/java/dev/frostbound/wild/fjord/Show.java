package dev.frostbound.wild.fjord;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.glacier.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One seal and its audience. It walks to a level place, one with snow before its nose if there is any, and pipes until everybody sits in front of it, in a half circle; before that nothing begins. Then it noses the float
 * out of the snow, balances it, throws it and catches it. They clap. When they are done one of them claps as well, and all look at that one.
 *
 * <p>The second time it either goes well, and it bows, or the float falls. Then nobody claps for a long time. And then one does.
 */
final class Show {
    static final int SEATS = 5;
    private static final double AWAY = 3.5, SPREAD = Math.toRadians(37);
    private static final int TRIES = 34, REACH = 8;
    /** How far before it the float comes out of the snow, falls down, and comes to rest when it is given back. */
    private static final double DIGS = 1.1, BREAKS = 0.69, ASIDE = 0.44, ROLLS = 1.88;

    enum Part { GATHER, FETCH, BALANCE, TOSS, APPLAUSE, TOSS_AGAIN, BOW, OVATION, FUMBLE, SILENCE, SHAME, LAST }

    final BosunSeal bosun;
    /** The last of them is the one who sat farthest away and comes last. It is always the same with it. */
    final List<BosunSeal> crowd;
    final BosunSeal late;
    final Vec3 stage, front;
    private final List<Vec3> seats;
    private final boolean[] sits;
    private final RandomSource random;
    private Part part = Part.GATHER;
    private int clock;
    private boolean ready, piped;
    /** Does it fall this time? Made up in advance, like everything on a stage. */
    boolean falls;
    /** Does somebody get the float? */
    private boolean gives;

    private Show(BosunSeal bosun, List<BosunSeal> crowd, Vec3 stage, Vec3 front, List<Vec3> seats) {
        this.bosun = bosun;
        this.stage = stage;
        this.front = front;
        this.random = bosun.getRandom();
        List<BosunSeal> order = seated(crowd, seats);
        this.crowd = order;
        this.seats = seats;
        this.sits = new boolean[seats.size()];
        late = order.stream().max(Comparator.comparingDouble(s -> s.distanceToSqr(seats.get(order.indexOf(s))))).orElseThrow();
        falls = random.nextFloat() < 0.4F;
    }

    Part part() { return part; }
    Vec3 seat(int k) { return seats.get(k); }

    /** Who sits where: so that all of them together have the shortest way. Then nobody has to cross anybody else's, or climb over somebody who sits already. */
    static List<BosunSeal> seated(List<BosunSeal> crowd, List<Vec3> seats) {
        List<BosunSeal> best = new ArrayList<>();
        seat(crowd, seats, new ArrayList<>(), 0, new double[] {Double.MAX_VALUE}, best);
        return best;
    }

    private static void seat(List<BosunSeal> crowd, List<Vec3> seats, List<BosunSeal> sitting, double way, double[] least, List<BosunSeal> best) {
        if (way >= least[0]) return;
        if (sitting.size() == seats.size()) {
            least[0] = way;
            best.clear();
            best.addAll(sitting);
            return;
        }
        Vec3 seat = seats.get(sitting.size());
        for (BosunSeal one : crowd) {
            if (sitting.contains(one)) continue;
            sitting.add(one);
            seat(crowd, seats, sitting, way + one.position().distanceTo(seat), least, best);
            sitting.removeLast();
        }
    }

    static boolean begin(ServerLevel level, BosunSeal bosun, List<BosunSeal> crowd) {
        RandomSource random = bosun.getRandom();
        Vec3 middle = crowd.stream().map(BosunSeal::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / crowd.size());
        Show bare = null;                                                                                        // a place where there is only ice to dig in
        for (int k = 0; k < TRIES; k++) {
            double x = bosun.getBlockX() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH), z = bosun.getBlockZ() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH);
            double y = Footing.ground(level, x, bosun.getY(), z, 3, 3);
            if (Double.isNaN(y) || !level(level, x, y, z) || !level.noBlockCollision(null, new AABB(x - 0.4, y + 0.1, z - 0.4, x + 0.4, y + 4, z + 0.4))) continue;
            Vec3 stage = new Vec3(x, y, z);
            float there = (float) (Mth.atan2(middle.z - z, middle.x - x) * Mth.RAD_TO_DEG) - 90;                 // it plays to where they are already
            for (int d = 0; d < 8; d++) {
                Vec3 front = Vec3.directionFromRotation(0, Math.round(there / 45) * 45 + (d % 2 == 0 ? d / 2 : -(d + 1) / 2) * 45);
                boolean snow = snow(level, stage.add(front.scale(DIGS)));
                if (!snow && bare != null) continue;
                List<Vec3> seats = seats(level, stage, front, crowd.size());
                if (seats == null) continue;
                Show show = new Show(bosun, crowd, stage, front, seats);
                if (snow) return show.open() || bare != null && bare.open();
                bare = show;
            }
        }
        return bare != null && bare.open();
    }

    private static boolean snow(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y + 0.02, at.z);
        return level.getBlockState(p).is(BlockTags.SNOW) || level.getBlockState(p.below()).is(BlockTags.SNOW);
    }

    /** Three by three, all of it as high as the middle. */
    private static boolean level(ServerLevel level, double x, double y, double z) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!(Math.abs(Footing.ground(level, x + a, y, z + b, 1, 1) - y) < 0.3)) return false;
        return true;
    }

    /** Is there still ground where this one sits, and for the bosun also where it digs? */
    boolean holds(ServerLevel level, BosunSeal one) {
        if (one == bosun) return ground(level, stage) && ground(level, stage.add(front.scale(DIGS)));
        int k = crowd.indexOf(one);
        return k < 0 || ground(level, seats.get(k));
    }

    private static boolean ground(ServerLevel level, Vec3 at) { return Math.abs(Footing.ground(level, at.x, at.y, at.z, 1, 1) - at.y) < 0.3; }

    private static @Nullable List<Vec3> seats(ServerLevel level, Vec3 stage, Vec3 front, int many) {
        List<Vec3> all = new ArrayList<>();
        for (int k = 0; k < many; k++) {
            Vec3 at = stage.add(front.yRot((float) (SPREAD * (k - (many - 1) / 2.0))).scale(AWAY));
            double y = Footing.ground(level, at.x, stage.y, at.z, 1, 1);
            if (Double.isNaN(y)) return null;
            all.add(new Vec3(at.x, y, at.z));
        }
        return all;
    }

    /** All set out at the same time, and only if there is a way for every one of them. */
    private boolean open() {
        bosun.show = this;
        boolean all = bosun.errand().begin(stage, stage.add(front), 0.6, 1.25, 500, () -> ready = true, bosun::letItBe);
        for (int k = 0; all && k < crowd.size(); k++) {
            BosunSeal one = crowd.get(k);
            int seat = k;
            one.show = this;
            all = one.errand().begin(seats.get(k), stage, 0.7, one == late ? 1.05 : 1.25, 500, () -> {
                sits[seat] = true;
                one.acts().start(BosunSeal.WATCH);
            }, one::letItBe);
        }
        if (!all) end();
        return all;
    }

    // ------------------------------------------------------------------------- every tick
    void tick(ServerLevel level, BosunSeal asks) {
        if (!there(bosun) || crowd.stream().anyMatch(s -> !there(s))) {
            end();
            return;
        }
        if (asks != bosun) return;
        clock++;
        if (part == Part.GATHER) {
            gather();
            return;
        }
        bosun.turn((float) (Mth.atan2(front.z, front.x) * Mth.RAD_TO_DEG) - 90, 10);
        for (int k = 0; k < crowd.size(); k++) face(crowd.get(k), stage, 10);
        play(level);
        if (bosun.show != this) return;                                                                          // that was the end of it
        for (BosunSeal one : crowd) {
            if (!one.acts().busy()) one.acts().start(BosunSeal.WATCH);
            Vec3 at = one == late || !stares() ? floats() : late.getEyePosition();
            one.getLookControl().setLookAt(at.x, at.y, at.z, 30, 60);
        }
        if (bosun.acts().is(BosunSeal.WATCH)) bosun.getLookControl().setLookAt(late.getX(), late.getEyeY(), late.getZ(), 20, 40);
    }

    private boolean there(BosunSeal one) { return one.isAlive() && !one.isRemoved() && one.show == this && !one.isPassenger() && !one.isLeashed(); }

    private static void face(BosunSeal one, Vec3 at, float most) { one.turn((float) (Mth.atan2(at.z - one.getZ(), at.x - one.getX()) * Mth.RAD_TO_DEG) - 90, most); }

    private void gather() {
        boolean all = ready;
        for (boolean one : sits) all &= one;
        if (ready && !bosun.acts().busy()) {
            if (all && piped) {
                next(Part.FETCH);
                return;
            }
            bosun.acts().start(BosunSeal.PIPE);
            piped = true;
        }
        if (bosun.acts().is(BosunSeal.PIPE) && bosun.acts().gone() == 10) bosun.playSound(FjordLife.PIPE.get(), 1.3F, 1);
        if (bosun.acts().is(BosunSeal.PIPE) && bosun.acts().gone() == 22) bosun.playSound(FjordLife.PIPE.get(), 1.3F, 1.33F);
        if (clock > 600) end();
    }

    private void next(Part to) {
        part = to;
        clock = 0;
        if (to == Part.BOW) gives = bosun.owes() || random.nextInt(5) == 0;
        switch (to) {
            case FETCH -> bosun.acts().start(BosunSeal.FETCH);
            case BALANCE, APPLAUSE -> bosun.acts().start(BosunSeal.BALANCE);
            case TOSS, TOSS_AGAIN -> bosun.acts().start(BosunSeal.TOSS);
            case FUMBLE -> bosun.acts().start(BosunSeal.FUMBLE);
            case SILENCE -> bosun.acts().start(BosunSeal.SILENCE);
            case SHAME -> bosun.acts().start(BosunSeal.SHAME);
            case BOW -> bosun.acts().start(gives ? BosunSeal.GIVE : BosunSeal.BOW);
            case OVATION, LAST -> bosun.acts().start(BosunSeal.WATCH);
            case GATHER -> {}
        }
    }

    private void then(Act over, Part to) { if (clock >= over.ticks()) next(to); }

    private void play(ServerLevel level) {
        switch (part) {
            case FETCH -> {
                if (clock >= 27 && clock <= 41) {
                    dug(level, 5);
                    if (clock % 4 == 3) bosun.playSound(FjordLife.DIG.get(), 0.8F, 1);
                }
                if (clock == 43) bosun.playSound(FjordLife.TOSS.get(), 0.7F, 1.1F);
                if (clock == 52) bosun.playSound(FjordLife.CATCH.get(), 0.8F, 1);
                then(BosunSeal.FETCH, Part.BALANCE);
            }
            case BALANCE -> then(BosunSeal.BALANCE, Part.TOSS);
            case TOSS -> {
                toss();
                then(BosunSeal.TOSS, Part.APPLAUSE);
            }
            case APPLAUSE -> {
                clap(level);
                if (clock >= 2 * BosunSeal.BALANCE.ticks()) next(falls ? Part.FUMBLE : Part.TOSS_AGAIN);          // it waits until the last one has finished
                else if (!bosun.acts().busy()) bosun.acts().start(BosunSeal.BALANCE);
            }
            case TOSS_AGAIN -> {
                toss();
                then(BosunSeal.TOSS, Part.BOW);
            }
            case BOW -> {
                if (gives && clock == 28) bosun.giveBack(level, rolled(level));
                if (!gives && clock >= 24 && clock <= 34) {
                    dug(level, 3);
                    if (clock % 4 == 0) bosun.playSound(FjordLife.DIG.get(), 0.7F, 0.9F);
                }
                then(BosunSeal.BOW, Part.OVATION);
            }
            case OVATION -> {
                clap(level);
                if (clock == 60) seen(level);
                if (clock >= 90) end();
            }
            case FUMBLE -> {
                if (clock == 43) {
                    Vec3 at = stage.add(front.scale(BREAKS)).add(new Vec3(front.z, 0, -front.x).scale(ASIDE));
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STAINED_GLASS.green().defaultBlockState()), at.x, at.y + 0.12, at.z, 30, 0.12, 0.05, 0.12, 0.12);
                    bosun.playSound(FjordLife.SMASH.get(), 1.2F, 1);
                    bosun.broken();
                }
                then(BosunSeal.FUMBLE, Part.SILENCE);
            }
            case SILENCE -> then(BosunSeal.SILENCE, Part.SHAME);
            case SHAME -> {
                if (clock == 18) bosun.playSound(FjordLife.WHIMPER.get(), 0.7F, 1);
                then(BosunSeal.SHAME, Part.LAST);
            }
            case LAST -> {
                if (clock == 14) late.acts().start(BosunSeal.CLAP_ONCE);
                if (clock == 23) clapped(late);
                if (clock == 40) seen(level);
                if (clock >= 60) end();
            }
            case GATHER -> {}
        }
    }

    /** Snow flies. */
    private void dug(ServerLevel level, int much) {
        Vec3 at = stage.add(front.scale(DIGS));
        BlockPos p = BlockPos.containing(at.x, at.y + 0.02, at.z);
        BlockState what = level.getBlockState(p).is(BlockTags.SNOW) || level.getBlockState(p.below()).isAir() ? Blocks.SNOW_BLOCK.defaultBlockState() : level.getBlockState(p.below());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, what), at.x, at.y + 0.1, at.z, much, 0.2, 0.08, 0.2, 0.1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.15, at.z, 1, 0.2, 0.08, 0.2, 0.04);
    }

    /** Where the float comes to rest: before it, or at its nose if something is in the way. */
    private Vec3 rolled(ServerLevel level) {
        Vec3 at = stage.add(front.scale(ROLLS)).add(0, 0.05, 0);
        boolean free = level.noBlockCollision(null, new AABB(at.x - 0.13, at.y, at.z - 0.13, at.x + 0.13, at.y + 0.26, at.z + 0.13));
        return free ? at : stage.add(front.scale(0.9)).add(0, 0.05, 0);
    }

    private void toss() {
        if (clock == 10) bosun.playSound(FjordLife.TOSS.get(), 0.8F, 1);
        if (clock == 32) bosun.playSound(FjordLife.CATCH.get(), 0.8F, 1);
    }

    /** All of them, and when they have finished, one more. */
    private void clap(ServerLevel level) {
        for (int k = 0; k < crowd.size(); k++) {
            BosunSeal one = crowd.get(k);
            int own = clock - 4 - 3 * k;
            if (one == late && crowd.size() > 1) continue;
            if (own == 0) one.acts().start(BosunSeal.CLAP);
            for (int n = 0; n < 5; n++) if (own == 8 + Math.round(n * 5.6)) clapped(one);
        }
        if (clock == 54) late.acts().start(BosunSeal.CLAP_ONCE);
        if (clock == 63) clapped(late);
    }

    private void clapped(BosunSeal one) { one.playSound(FjordLife.CLAP.get(), one == late ? 1 : 0.7F, one.voice()); }

    /** Do they look at the late one? */
    private boolean stares() { return (part == Part.APPLAUSE || part == Part.OVATION) && clock > 65 || part == Part.LAST && clock > 25; }

    /** Where the float is: they do not take their eyes off it. When there is none any more they look at whoever has dropped it. */
    Vec3 floats() {
        double up = 1.3;
        if ((part == Part.TOSS || part == Part.TOSS_AGAIN) && clock > 10 && clock < 32) up += 2.25 * (1 - Mth.square((clock - 21) / 11.0));
        else if (part == Part.FUMBLE && clock > 34) up = clock < 43 ? 1.1 * (43 - clock) / 9 : clock < 48 ? 0 : 0.7;
        else if (part == Part.FETCH && clock < 44 || part == Part.BOW && clock > 12 || part == Part.SILENCE || part == Part.SHAME || part == Part.LAST || part == Part.OVATION) up = 0.7;
        return stage.add(0, up, 0);
    }

    private static final double EARSHOT = 24;

    private void seen(ServerLevel level) {
        for (ServerPlayer who : level.players()) if (who.distanceToSqr(stage) < EARSHOT * EARSHOT && !who.isSpectator()) Advances.grant(List.of(who), "slow_clap");
    }

    void end() {
        List<BosunSeal> all = new ArrayList<>(crowd);
        all.add(bosun);
        for (BosunSeal one : all) {
            if (one.show != this) continue;
            one.show = null;
            if (one.errand().busy()) {
                one.errand().forget();
                one.getNavigation().stop();
            }
            if (one.acts().busy()) one.acts().stop();
        }
    }
}

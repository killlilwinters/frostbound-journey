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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One seal and its audience. It walks to a level place and pipes until everybody sits in front of it, in a half circle; before that nothing begins. Then it noses the float out of the snow, balances it, throws it and
 * catches it. They clap. When they are done one of them claps as well, and all look at that one.
 *
 * <p>The second time it either goes well, and it bows, or the float falls. Then nobody claps for a long time. And then one does.
 */
final class Show {
    static final int SEATS = 5;
    private static final double AWAY = 3.5, SPREAD = Math.toRadians(37);
    private static final int TRIES = 34, REACH = 8;

    enum Part { GATHER, FETCH, BALANCE, TOSS, APPLAUSE, AGAIN, TOSS_AGAIN, BOW, OVATION, FUMBLE, SILENCE, SHAME, LAST }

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

    private Show(BosunSeal bosun, List<BosunSeal> crowd, Vec3 stage, Vec3 front, List<Vec3> seats) {
        this.bosun = bosun;
        this.stage = stage;
        this.front = front;
        this.random = bosun.getRandom();
        List<BosunSeal> left = new ArrayList<>(crowd), order = new ArrayList<>();
        for (Vec3 seat : seats) {
            BosunSeal next = left.stream().min(Comparator.comparingDouble(s -> s.distanceToSqr(seat))).orElseThrow();
            left.remove(next);
            order.add(next);
        }
        this.crowd = order;
        this.seats = seats;
        this.sits = new boolean[seats.size()];
        late = order.stream().max(Comparator.comparingDouble(s -> s.distanceToSqr(seats.get(order.indexOf(s))))).orElseThrow();
        falls = random.nextFloat() < 0.4F;
    }

    Part part() { return part; }

    static boolean begin(ServerLevel level, BosunSeal bosun, List<BosunSeal> crowd) {
        RandomSource random = bosun.getRandom();
        for (int k = 0; k < TRIES; k++) {
            double x = bosun.getBlockX() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH), z = bosun.getBlockZ() + 0.5 + (k == 0 ? 0 : random.nextInt(2 * REACH + 1) - REACH);
            double y = Footing.ground(level, x, bosun.getY(), z, 3, 3);
            if (Double.isNaN(y) || !level(level, x, y, z) || !level.noBlockCollision(null, new AABB(x - 0.4, y + 0.1, z - 0.4, x + 0.4, y + 4, z + 0.4))) continue;
            Vec3 stage = new Vec3(x, y, z);
            int first = random.nextInt(8);
            for (int d = 0; d < 8; d++) {
                Vec3 front = Vec3.directionFromRotation(0, (first + d) * 45);
                List<Vec3> seats = seats(level, stage, front, crowd.size());
                if (seats != null) return new Show(bosun, crowd, stage, front, seats).open();
            }
        }
        return false;
    }

    /** Three by three, all of it as high as the middle. */
    private static boolean level(ServerLevel level, double x, double y, double z) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!(Math.abs(Footing.ground(level, x + a, y, z + b, 1, 1) - y) < 0.3)) return false;
        return true;
    }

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
        switch (to) {
            case FETCH -> bosun.acts().start(BosunSeal.FETCH);
            case BALANCE, AGAIN, APPLAUSE -> bosun.acts().start(BosunSeal.BALANCE);
            case TOSS, TOSS_AGAIN -> bosun.acts().start(BosunSeal.TOSS);
            case FUMBLE -> bosun.acts().start(BosunSeal.FUMBLE);
            case SILENCE -> bosun.acts().start(BosunSeal.SILENCE);
            case SHAME -> bosun.acts().start(BosunSeal.SHAME);
            case BOW -> bosun.acts().start(BosunSeal.BOW);
            case OVATION, LAST -> bosun.acts().start(BosunSeal.WATCH);
            case GATHER -> {}
        }
    }

    private void then(Act over, Part to) { if (clock >= over.ticks()) next(to); }

    private void play(ServerLevel level) {
        switch (part) {
            case FETCH -> {
                if (clock >= 12 && clock <= 26 && clock % 4 == 0) {
                    Vec3 at = stage.add(front.scale(0.95));
                    BlockPos under = BlockPos.containing(at.x, at.y - 0.1, at.z);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under).isAir() ? Blocks.SNOW_BLOCK.defaultBlockState() : level.getBlockState(under)), at.x, at.y + 0.1, at.z, 8, 0.25, 0.1, 0.25, 0.08);
                    bosun.playSound(FjordLife.DIG.get(), 0.8F, 1);
                }
                then(BosunSeal.FETCH, Part.BALANCE);
            }
            case BALANCE -> then(BosunSeal.BALANCE, Part.TOSS);
            case TOSS -> {
                toss();
                then(BosunSeal.TOSS, Part.APPLAUSE);
            }
            case APPLAUSE -> {
                clap(level);
                if (!bosun.acts().busy()) bosun.acts().start(BosunSeal.BALANCE);                                  // it waits until the last one has finished
                if (clock >= 100) next(Part.AGAIN);
            }
            case AGAIN -> then(BosunSeal.BALANCE, falls ? Part.FUMBLE : Part.TOSS_AGAIN);
            case TOSS_AGAIN -> {
                toss();
                then(BosunSeal.TOSS, Part.BOW);
            }
            case BOW -> {
                if (clock == 15 && (bosun.owes() || random.nextInt(5) == 0)) bosun.giveBack(level);
                then(BosunSeal.BOW, Part.OVATION);
            }
            case OVATION -> {
                clap(level);
                if (clock == 60) seen(level);
                if (clock >= 100) end();
            }
            case FUMBLE -> {
                if (clock == 43) {
                    Vec3 at = stage.add(front.scale(0.68)).add(new Vec3(front.z, 0, -front.x).scale(0.43));
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STAINED_GLASS.green().defaultBlockState()), at.x, at.y + 0.12, at.z, 30, 0.12, 0.05, 0.12, 0.12);
                    bosun.playSound(FjordLife.SMASH.get(), 1.2F, 1);
                    bosun.broken();
                }
                then(BosunSeal.FUMBLE, Part.SILENCE);
            }
            case SILENCE -> then(BosunSeal.SILENCE, Part.SHAME);
            case SHAME -> {
                if (clock == 22) bosun.playSound(FjordLife.WHIMPER.get(), 0.7F, 1);
                then(BosunSeal.SHAME, Part.LAST);
            }
            case LAST -> {
                if (clock == 14) late.acts().start(BosunSeal.CLAP_ONCE);
                if (clock == 23) clapped(late);
                if (clock == 40) seen(level);
                if (clock >= 70) end();
            }
            case GATHER -> {}
        }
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
        if (clock == 66) late.acts().start(BosunSeal.CLAP_ONCE);
        if (clock == 75) clapped(late);
    }

    private void clapped(BosunSeal one) { one.playSound(FjordLife.CLAP.get(), one == late ? 1 : 0.7F, one.voice()); }

    /** Do they look at the late one? */
    private boolean stares() { return (part == Part.APPLAUSE || part == Part.OVATION) && clock > 77 || part == Part.LAST && clock > 25; }

    /** Where the float is: they do not take their eyes off it. When there is none any more they look at whoever has dropped it. */
    Vec3 floats() {
        double up = 1.3;
        if ((part == Part.TOSS || part == Part.TOSS_AGAIN) && clock > 10 && clock < 32) up += 2.25 * (1 - Mth.square((clock - 21) / 11.0));
        else if (part == Part.FUMBLE && clock > 34) up = clock < 43 ? 1.1 * (43 - clock) / 9 : clock < 48 ? 0 : 0.7;
        else if (part == Part.FETCH && clock < 30 || part == Part.SILENCE || part == Part.SHAME || part == Part.LAST || part == Part.OVATION) up = 0.7;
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

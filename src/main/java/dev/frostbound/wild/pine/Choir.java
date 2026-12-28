package dev.frostbound.wild.pine;

import dev.frostbound.entity.MobSounds;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One song of the {@link HollowCaroler}s, from finding their places to the chord. It belongs to all of them, and as long as two of them are still there they keep it going.
 *
 * <p>One voice after another comes in. Each sends a thread of its own color to everybody who hears it, and lights a third of a ring round their feet. When the ring is closed the chord comes, and it is as
 * strong as the number of voices that reach somebody. So one steps behind something, or strikes one of them dumb, or rings a bell.
 */
final class Choir {
    /** Sage, mauve and straw. The high voice is not blue: beside the snow and a red scarf that would be a flag. */
    static final DustParticleOptions[] COLORS = {new DustParticleOptions(0x7F9A7C, 1.1F), new DustParticleOptions(0x9A7F98, 1.1F), new DustParticleOptions(0xC4AE79, 1.1F)};
    /** Ticks: looking at the sheet, one voice after another, and when the chord comes after the last one has begun. They draw breath, throw it out, and then it strikes. */
    static final int PAGE = 24, NEXT = 24, LAST = 28, LEAVES = 6, STRUCK = 10;
    static final double HEARD = 16;
    /** So hard is the chord with one voice, two, three; as parts of an ordinary blow. */
    private static final double[] STRENGTH = {0, 0, 1.0, 2.4};
    /** A bell somebody has only brushed against is too soft. */
    private static final float LOUD = 0.6F;

    final List<HollowCaroler> singers;
    private final LivingEntity target;
    private final Set<HollowCaroler> there = new HashSet<>();
    private long now = -1;
    private int gone = -1;
    private boolean over;
    /** Who began it, and in which order they come in: that does not change when one of them is silenced. */
    private final List<HollowCaroler> order;

    Choir(List<HollowCaroler> singers, LivingEntity target) {
        this.singers = new ArrayList<>(singers);
        this.order = List.copyOf(singers);
        this.target = target;
    }

    boolean isOver() { return over; }

    boolean singing() { return !over && gone >= PAGE; }

    /** Ticks since all of them have looked at the sheet, or -1. */
    int gone() { return gone; }

    /** It stays where it is until the others are there too. */
    void arrived(HollowCaroler one) {
        there.add(one);
        one.acts().start(HollowCaroler.WAIT);
    }

    /** When the chord begins. */
    int chord() { return PAGE + (order.size() - 1) * NEXT + LAST; }

    /** Each of them calls this, once a tick is enough. */
    void tick(ServerLevel level) {
        if (over || now == level.getGameTime()) return;
        now = level.getGameTime();
        boolean all = singers.removeIf(one -> !one.isAlive() || one.isRemoved());
        if (singers.size() < 2 || !target.isAlive() || target.isRemoved() || target.level() != level || target.distanceToSqr(singers.getFirst()) > 26 * 26 || gone < 0 && all) {
            end();
            return;
        }
        if (gone < 0) {
            if (there.size() < singers.size()) {
                for (HollowCaroler one : there) if (!one.acts().busy()) one.acts().start(HollowCaroler.WAIT);
                return;
            }
            for (HollowCaroler one : singers) one.acts().start(HollowCaroler.PAGE);
            gone = 0;
            return;
        }
        gone++;
        if (gone < PAGE) return;
        int chord = chord();
        for (int k = 0; k < singers.size(); k++) {
            HollowCaroler one = singers.get(k);
            int from = entry(one);
            if (gone == from && gone < chord) {
                one.acts().start(HollowCaroler.SING);
                one.playSound(one.sound(), 1.4F, 1);
            } else if (gone < from && !one.acts().busy()) one.acts().start(HollowCaroler.WAIT);
            if (gone == chord) {
                one.acts().start(HollowCaroler.CHORD);
                one.playSound(PineLife.CHORD.get(), 1.0F, 0.8F + one.voice() * 0.2F);
            }
        }
        if (gone < chord + STRUCK) {
            if (gone % 4 == 0) threads(level, gone >= chord);
            if (gone >= chord + LEAVES) wave(level, (gone - chord - LEAVES + 1) / (double) (STRUCK - LEAVES));
            return;
        }
        strike(level);
        over = true;                                                                                              // the act of the chord runs out by itself
        singers.forEach(HollowCaroler::sung);
    }

    private int entry(HollowCaroler one) { return PAGE + order.indexOf(one) * NEXT; }

    private boolean sounds(HollowCaroler one) { return gone >= entry(one); }

    private List<LivingEntity> audience() { return Blows.around(singers.getFirst(), singers.getFirst().position(), HEARD, 6); }

    /** What everybody sees who has to decide what to do now. */
    private void threads(ServerLevel level, boolean closed) {
        for (LivingEntity one : audience()) {
            for (HollowCaroler singer : singers) {
                if (!sounds(singer) || !singer.hasLineOfSight(one)) continue;
                DustParticleOptions color = COLORS[singer.voice()];
                Vec3 mouth = singer.getEyePosition().add(Vec3.directionFromRotation(0, singer.yBodyRot).scale(0.35)), breast = one.position().add(0, one.getBbHeight() * 0.6, 0);
                Blows.line(level, mouth, breast, color, closed ? 0.6 : 1.1);
                for (int k = 0; k < 6; k++) {
                    double a = (singer.voice() + k / 6.0) * Math.PI * 2 / 3;
                    level.sendParticles(color, one.getX() + Math.cos(a) * 0.9, one.getY() + 0.12, one.getZ() + Math.sin(a) * 0.9, 1, 0.02, 0.02, 0.02, 0);
                }
            }
        }
    }

    /** The chord on its way: a gust of snow out of every mouth, along the thread. When it arrives it strikes. */
    private void wave(ServerLevel level, double far) {
        for (LivingEntity one : audience()) for (HollowCaroler singer : singers) {
            if (!sounds(singer) || !singer.hasLineOfSight(one)) continue;
            Vec3 at = singer.getEyePosition().lerp(one.position().add(0, one.getBbHeight() * 0.6, 0), far);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 3, 0.12, 0.12, 0.12, 0.01);
            level.sendParticles(COLORS[singer.voice()], at.x, at.y, at.z, 4, 0.15, 0.15, 0.15, 0);
        }
    }

    private void strike(ServerLevel level) {
        for (LivingEntity one : audience()) {
            HollowCaroler nearest = null;
            int reach = 0;
            for (HollowCaroler singer : singers) {
                if (!sounds(singer) || !singer.hasLineOfSight(one)) continue;
                reach++;
                if (nearest == null || singer.distanceToSqr(one) < nearest.distanceToSqr(one)) nearest = singer;
            }
            if (nearest == null || STRENGTH[reach] == 0 || !Blows.strike(level, nearest, one, STRENGTH[reach], nearest.position(), reach * 0.3)) continue;
            level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY() + 1, one.getZ(), 10 * reach, 0.4, 0.6, 0.4, 0.05);
            Blows.chill(one, reach * 2, nearest);
            if (reach == 3) one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), nearest);
        }
    }

    /** One voice fewer. */
    void silence(HollowCaroler one) {
        if (over || !singers.remove(one)) return;
        one.silenced();
        if (singers.isEmpty()) over = true;
    }

    /** It is not going to happen. Whoever has begun stops. */
    void end() {
        if (over) return;
        over = true;
        for (HollowCaroler one : singers) {
            one.sung();
            one.errand().forget();
            if (one.acts().still()) one.acts().stop();
        }
    }

    // ------------------------------------------------------------------------- bells
    static void bell(Level level, Holder<SoundEvent> sound, float volume, Vec3 at) {
        if (level.isClientSide() || volume <= LOUD || !bell(sound.value())) return;
        for (HollowCaroler one : level.getEntitiesOfClass(HollowCaroler.class, new AABB(at, at).inflate(HEARD), one -> one.choir() != null && one.choir().singing())) one.choir().silence(one);
    }

    private static boolean bell(SoundEvent sound) { return sound == SoundEvents.BELL_BLOCK || sound == SoundEvents.BELL_RESONATE || sound == ModSounds.SLEIGH_BELL.get() || sound == MobSounds.SLEIGH_BELLS.get(); }
}

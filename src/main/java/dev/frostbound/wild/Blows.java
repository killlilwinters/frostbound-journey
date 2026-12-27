package dev.frostbound.wild;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobTags;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What special attacks have in common: who is hit, how a place is marked before something happens there, and the blow itself. */
public final class Blows {
    private Blows() {}

    /** Those of the frost spare each other. */
    public static boolean ownSide(LivingEntity one) { return one instanceof WildMonster || one.is(MobTags.FROST_LEGION); }

    /** Everybody {@code by} would hurt within a flat circle around {@code at}. */
    public static List<LivingEntity> around(Mob by, Vec3 at, double radius, double height) {
        return by.level().getEntitiesOfClass(LivingEntity.class, new AABB(at.x - radius, at.y - 0.5, at.z - radius, at.x + radius, at.y + height, at.z + radius),
            e -> victim(by, e) && Mth.square(e.getX() - at.x) + Mth.square(e.getZ() - at.z) < Mth.square(radius + e.getBbWidth() / 2));
    }

    /** Everybody in front of {@code by}, in a wedge of so many degrees altogether. */
    public static List<LivingEntity> before(Mob by, double reach, double degrees) {
        Vec3 way = Vec3.directionFromRotation(0, by.yBodyRot);
        double least = Math.cos(Math.toRadians(degrees / 2));
        return around(by, by.position(), reach, 3).stream().filter(e -> {
            Vec3 to = e.position().subtract(by.position()).multiply(1, 0, 1);
            return to.lengthSqr() < 0.5 || to.normalize().dot(way) > least;
        }).toList();
    }

    public static boolean victim(Mob by, LivingEntity e) {
        return e != by && e.isAlive() && !ownSide(e) && !e.isAlliedTo(by) && (e == by.getTarget() || e instanceof Player p && !p.isCreative() && !p.isSpectator() || e instanceof Mob m && m.getTarget() == by);
    }

    /** A blow of {@code times} the creature's own strength that throws the victim away from {@code from}. */
    public static boolean strike(ServerLevel level, Mob by, LivingEntity victim, double times, Vec3 from, double push) {
        float strength = (float) (by.getAttributeValue(Attributes.ATTACK_DAMAGE) * times);
        DamageSource source = by.damageSources().mobAttack(by);
        if (!victim.hurtServer(level, source, strength)) return false;
        if (push > 0) {
            victim.knockback(push, from.x - victim.getX(), from.z - victim.getZ(), source, strength);
            victim.needsSync = true;
        }
        return true;
    }

    /** The mod's own cold: slower, and sometimes a hand that does not obey. */
    public static void chill(LivingEntity victim, int seconds, Mob by) { ChilledEffect.apply(victim, seconds, 0, by); }

    /** Every attack is announced where it will land, early enough to step aside. */
    public static void ring(ServerLevel level, Vec3 at, double radius, ParticleOptions what, int how) {
        for (int k = 0; k < how; k++) {
            double a = Math.PI * 2 * k / how;
            level.sendParticles(what, at.x + Math.cos(a) * radius, at.y + 0.1, at.z + Math.sin(a) * radius, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    public static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions what, double step) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        for (double d = 0; d <= far; d += step) {
            Vec3 p = from.add(way.scale(far == 0 ? 0 : d / far));
            level.sendParticles(what, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }
}

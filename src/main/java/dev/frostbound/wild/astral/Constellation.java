package dev.frostbound.wild.astral;

import dev.frostbound.nether.NetherSounds;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Five stars round somebody, and one line after the other between them. What is drawn holds: whoever walks into it is thrown back and it burns with cold. What is still dotted is open. When the last one is drawn the picture
 * is complete, and whoever is in it stays in it for a moment.
 *
 * <p>Out: through the gap. Strike out one of the stars. Put a block where a line is to go. Or hit the one who draws.
 */
final class Constellation {
    static final int COUNT = 5, STROKE = 13, EACH = 13;
    static final double RADIUS = 3.4;
    /** How high the lines hang; nobody jumps over that without trying hard. */
    private static final double HEIGHT = 1.15;
    /** Nobody loses more than this in one picture, whatever they do. The frost afterwards is extra: two, at most. */
    private static final double MOST = 5, TOUCH = 1, CLOSED = 4;
    private static final int FLIGHT = 10;

    private final TheStarless by;
    private final Vec3 middle;
    private final Vec3[] spots;
    private final ChartStar[] stars = new ChartStar[COUNT];
    private final Map<UUID, Vec3> last = new HashMap<>();
    private final Map<UUID, Integer> thrown = new HashMap<>();
    private final Map<UUID, Double> lost = new HashMap<>();
    private Vec3 hand = Vec3.ZERO;
    private int age;
    private boolean over;

    private Constellation(TheStarless by, Vec3 middle, Vec3[] spots) {
        this.by = by;
        this.middle = middle;
        this.spots = spots;
    }

    boolean isOver() { return over; }

    Vec3 middle() { return middle; }

    ChartStar star(int k) { return stars[Math.floorMod(k, COUNT)]; }

    // ------------------------------------------------------------------------- where they hang
    /** Five places from which each can see the next one. The first line is drawn on the side to which {@code flees} points. */
    static @Nullable Constellation find(ServerLevel level, TheStarless by, Vec3 middle, Vec3 flees) {
        double first = Math.atan2(flees.z, flees.x) - Math.PI / COUNT;
        int way = by.getRandom().nextBoolean() ? 1 : -1;
        if (way < 0) first += Math.PI * 2 / COUNT;
        for (int go = 0; go < 6; go++) {
            Vec3[] spots = new Vec3[COUNT];
            double far = RADIUS - go / 2 * 0.35;
            for (int k = 0; k < COUNT; k++) spots[k] = spot(level, by, middle, first + (go % 2) * 0.35 + way * Math.PI * 2 * k / COUNT, far + (by.getRandom().nextDouble() - 0.5) * 0.4);
            boolean good = true;
            for (int k = 0; k < COUNT && good; k++) good = spots[k] != null && spots[(k + 1) % COUNT] != null && open(level, by, spots[k], spots[(k + 1) % COUNT]);
            if (good) return new Constellation(by, middle, spots);
        }
        return null;
    }

    private static @Nullable Vec3 spot(ServerLevel level, TheStarless by, Vec3 middle, double angle, double far) {
        double x = middle.x + Math.cos(angle) * far, z = middle.z + Math.sin(angle) * far;
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos p = BlockPos.containing(x, middle.y + dy - 0.5, z);
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            Vec3 at = new Vec3(x, p.getY() + shape.max(Direction.Axis.Y) + HEIGHT, z);
            return level.noCollision(new AABB(at, at).inflate(0.4)) && clear(level, by, middle.add(0, 1.3, 0), at) ? at : null;
        }
        return null;
    }

    /** Is there nothing between the two, neither where the line goes nor under it? */
    private static boolean open(ServerLevel level, TheStarless by, Vec3 one, Vec3 other) { return clear(level, by, one, other) && clear(level, by, one.add(0, -0.6, 0), other.add(0, -0.6, 0)); }

    private static boolean clear(ServerLevel level, TheStarless by, Vec3 one, Vec3 other) {
        return level.clip(new ClipContext(one, other, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType() == HitResult.Type.MISS;
    }

    /** Is anybody there for whom it is drawn? */
    boolean wanted(ServerLevel level) { return !near(level).isEmpty(); }

    /** Has every star still ground under it? */
    boolean stands(ServerLevel level) {
        for (Vec3 spot : spots) {
            BlockPos p = BlockPos.containing(spot.x, spot.y - HEIGHT - 0.01, spot.z), below = p.below();
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(below).getCollisionShape(level, below).max(Direction.Axis.Y) <= 1) return false;      // a fence is higher than its block
        }
        return true;
    }

    // ------------------------------------------------------------------------- what happens
    /** All five leave the hand at once. */
    boolean take(ServerLevel level, Vec3 hand) {
        this.hand = hand;
        for (int k = 0; k < COUNT; k++) {
            ChartStar one = AstralLife.CHART_STAR.get().create(level, EntitySpawnReason.TRIGGERED);
            if (one == null) return false;
            one.belongs(this);
            one.setPos(hand.add(0, -0.375, 0));
            one.next(spots[(k + 1) % COUNT].subtract(spots[k]));
            level.addFreshEntity(one);
            stars[k] = one;
        }
        return true;
    }

    /** Once a tick, from the moment they are thrown. */
    void tick(ServerLevel level) {
        if (over || stars[0] == null) return;
        if (++age <= FLIGHT) {
            double t = 1 - Math.pow(1 - age / (double) FLIGHT, 2);
            for (int k = 0; k < COUNT; k++) stars[k].setPos(hand.lerp(spots[k], t).add(0, -0.375 + Math.sin(t * Math.PI) * 1.2, 0));
            if (age == FLIGHT) for (LivingEntity one : inside(level)) Blows.chill(one, 2, by);                       // the ground under them is colder already
            return;
        }
        hold(level);
    }

    /** One tick of {@link TheStarless#JOIN}. False if a line cannot be drawn: then it is over. */
    boolean draw(ServerLevel level, int gone) {
        int k = (gone - 2) / EACH, at = (gone - 2) % EACH;
        if (gone < 2 || k >= COUNT) return true;
        Vec3 from = spots[k], to = spots[(k + 1) % COUNT];
        if ((at == 0 || at == STROKE - 1) && !open(level, by, from, to)) {
            broken(level);
            return false;
        }
        if (at == 0) {
            stars[k].line(ChartStar.Line.DRAWN);
            stars[k].playSound(AstralLife.JOIN.get(), 1.4F, 0.7F + 0.12F * k);
        } else if (at == STROKE - 1) stars[k].line(ChartStar.Line.WHOLE);
        if (at < STROKE && at % 2 == 0) {
            Vec3 p = from.lerp(to, (at + 1.0) / STROKE);
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, 0.03, 0.03, 0.03, 0.01);
        }
        if (k == COUNT - 1 && at % 3 == 0) Blows.line(level, from.add(0, 0.1 - HEIGHT, 0), to.add(0, 0.1 - HEIGHT, 0), ParticleTypes.SNOWFLAKE, 0.5);          // that is the way out, and it will not be for long
        return true;
    }

    /** How much of the line that begins at star {@code k} is there. */
    private double drawn(int k) {
        return switch (stars[k].line()) {
            case OPEN -> 0;
            case DRAWN -> Math.clamp((by.acts().gone() - 2 - k * EACH) / (double) STROKE, 0, 1);
            case WHOLE, SHUT -> 1;
        };
    }

    private List<LivingEntity> near(ServerLevel level) {
        List<LivingEntity> all = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(middle) < 64 && Blows.victim(by, p)) all.add(p);
        LivingEntity target = by.getTarget();
        if (target != null && target.level() == level && !all.contains(target) && target.distanceToSqr(middle) < 64 && Blows.victim(by, target)) all.add(target);
        return all;
    }

    /** Whoever has gone through a line since the last tick gets back to where they have come from, and has felt it. */
    private void hold(ServerLevel level) {
        for (LivingEntity one : near(level)) {
            Vec3 now = one.position(), before = last.put(one.getUUID(), now);
            if (before == null || one.isPassenger() || before.distanceToSqr(now) > 9 || age - thrown.getOrDefault(one.getUUID(), -20) < 8) continue;
            for (int k = 0; k < COUNT; k++) {
                double there = drawn(k);
                if (there <= 0) continue;
                Vec3 from = spots[k], to = from.lerp(spots[(k + 1) % COUNT], there), step = now.subtract(before);
                Vec3 ahead = now.add(step.multiply(1, 0, 1).normalize().scale(one.getBbWidth() / 2));                // it is the body that touches it and not its middle
                double t = crosses(before, ahead, from, to);
                if (Double.isNaN(t)) continue;
                double high = from.y + (to.y - from.y) * t;
                if (one.getY() > high || one.getY() + one.getBbHeight() < high) continue;                            // over it, or under it on their belly
                Vec3 back = before.subtract(ahead).multiply(1, 0, 1).normalize();
                one.setDeltaMovement(back.x * 0.42, 0.12, back.z * 0.42);
                one.needsSync = true;
                thrown.put(one.getUUID(), age);
                wound(level, one, TOUCH);
                Blows.chill(one, 2, by);
                stars[k].playSound(AstralLife.TOUCH.get(), 1.0F, 1);
                level.sendParticles(ParticleTypes.SNOWFLAKE, ahead.x, high, ahead.z, 8, 0.1, 0.1, 0.1, 0.04);
                break;
            }
        }
    }

    /** Where on the way from c to d somebody crosses it who goes from a to b, seen from above; NaN if they do not. */
    private static double crosses(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        double rx = b.x - a.x, rz = b.z - a.z, sx = d.x - c.x, sz = d.z - c.z, by = rx * sz - rz * sx;
        if (Math.abs(by) < 1.0E-9) return Double.NaN;
        double t = ((c.x - a.x) * sz - (c.z - a.z) * sx) / by, u = ((c.x - a.x) * rz - (c.z - a.z) * rx) / by;
        return t >= 0 && t <= 1 && u >= 0 && u <= 1 ? u : Double.NaN;
    }

    private boolean within(Vec3 at) {
        if (Math.abs(at.y - middle.y) > 3) return false;
        boolean in = false;
        for (int k = 0, j = COUNT - 1; k < COUNT; j = k++) {
            Vec3 a = spots[k], b = spots[j];
            if (a.z > at.z != b.z > at.z && at.x < (b.x - a.x) * (at.z - a.z) / (b.z - a.z) + a.x) in = !in;
        }
        return in;
    }

    private List<LivingEntity> inside(ServerLevel level) { return near(level).stream().filter(e -> within(e.position())).toList(); }

    private void wound(ServerLevel level, LivingEntity who, double much) {
        double before = lost.getOrDefault(who.getUUID(), 0.0), now = Math.min(much, MOST - before), own = by.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (now > 0 && own > 0 && Blows.strike(level, by, who, now / own, middle, 0)) lost.put(who.getUUID(), before + now);
    }

    /** The picture is complete. */
    void close(ServerLevel level) {
        if (over) return;
        for (LivingEntity one : inside(level)) {
            wound(level, one, CLOSED);
            level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY(0.5), one.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
            if (one.hasEffect(ModEffects.FROST_RESISTANCE)) continue;
            one.addEffect(new MobEffectInstance(ModEffects.FLASH_FREEZE, 60), by);
            one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 5, false, false), by);                      // half a minute it would have liked. It is a second and a half
            level.playSound(null, one.getX(), one.getY(), one.getZ(), NetherSounds.FLASH_FREEZE.get(), one.getSoundSource(), 1.0F, 1.0F);
        }
        for (int k = 0; k < COUNT; k++) Blows.line(level, spots[k], spots[(k + 1) % COUNT], ParticleTypes.END_ROD, 0.8);
        level.playSound(null, middle.x, middle.y, middle.z, AstralLife.CLOSE.get(), by.getSoundSource(), 1.4F, 1.0F);
        for (ChartStar one : stars) one.shut();
        over = true;
    }

    /** One star is out, or a line has come to nothing. Without it all the others mean nothing either. */
    void broken(ServerLevel level) {
        if (over) return;
        end(level);
        by.mistake(level);
    }

    /** Out with them. */
    void end(ServerLevel level) {
        if (over) return;
        over = true;
        for (ChartStar one : stars) {
            if (one == null || one.isRemoved()) continue;
            one.chips(level, 10);
            one.playSound(AstralLife.OUT.get(), 0.6F, 1.2F);
            one.discard();
        }
    }
}

package dev.frostbound.wild.ornament;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Five of the Shattered in a ring, going round. Between two of them there is a mirror: whoever walks through it comes in on the opposite side. Where one has been broken there is none any more, and one can walk out. After
 * five seconds all of them lift their blades at once, and then it is the middle one must not stand in. Hit the real one, and the whole ring is gone.
 */
final class MirrorRing {
    static final double RADIUS = 3.4;
    /** Whoever stands closer to the middle than this is hit at the end. Near the glass one is safe. */
    private static final double REACH = 2.3;
    /** For so many ticks after it has burst there is only dust. */
    static final int HIDDEN = 5;
    private static final int COUNT = 5, STRIKE = 20, GONE = 27;
    /** How long they go round, how many ticks one step to the side takes, and how far they get with each tick: as far as their feet do. */
    private static final int ROUND = 100, STEP = 7;
    private static final double WAY = 0.016;
    /** More than this nobody loses in one ring, however many mirrors they break. */
    private static final double MOST = 8, CUT = 2;
    private static final BlockParticleOption GLASS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState());

    private final TheShattered real;
    private final Vec3 middle;
    private final TheShattered[] all = new TheShattered[COUNT];
    private final Set<UUID> inside = new HashSet<>();
    private final Map<UUID, Double> lost = new HashMap<>();
    private double turned, way, pace;
    private int time;
    private boolean over;

    MirrorRing(TheShattered real, Vec3 middle) {
        this.real = real;
        this.middle = middle;
        way = real.getRandom().nextBoolean() ? WAY : -WAY;
    }

    boolean isOver() { return over; }

    TheShattered real() { return real; }

    /** Is anybody in it? */
    boolean holds() { return !inside.isEmpty(); }

    // ------------------------------------------------------------------------- where they stand
    /** Those of the five places that are free: ground under it, room for it, and nothing between it and the middle. */
    static List<Vec3> places(ServerLevel level, TheShattered one, Vec3 middle, double turned) {
        List<Vec3> free = new ArrayList<>();
        for (int k = 0; k < COUNT; k++) {
            Vec3 at = place(level, one, middle, turned + Math.PI * 2 * k / COUNT);
            if (at != null) free.add(at);
        }
        return free;
    }

    private static @Nullable Vec3 place(ServerLevel level, TheShattered one, Vec3 middle, double angle) {
        double x = middle.x + Math.cos(angle) * RADIUS, z = middle.z + Math.sin(angle) * RADIUS;
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos p = BlockPos.containing(x, middle.y + dy - 0.5, z);
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            Vec3 at = new Vec3(x, p.getY() + shape.max(Direction.Axis.Y), z);
            if (!level.noCollision(one, one.getDimensions(one.getPose()).makeBoundingBox(at))) continue;
            var between = level.clip(new ClipContext(middle.add(0, 1.2, 0), at.add(0, 1.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, one));
            return between.getType() == HitResult.Type.MISS ? at : null;
        }
        return null;
    }

    // ------------------------------------------------------------------------- what happens
    /** It has burst, and for a moment there is only dust, here and in five places. Then five of it put themselves together. */
    boolean open(ServerLevel level) {
        List<Integer> free = new ArrayList<>();
        for (int k = 0; k < COUNT; k++) if (place(level, real, middle, Math.PI * 2 * k / COUNT) != null) free.add(k);
        if (free.size() < 3) return false;
        cloud(level, real.position(), 40);
        real.playSound(OrnamentLife.SHATTER.get(), 1.0F, 1.0F);
        int his = free.get(real.getRandom().nextInt(free.size()));
        all[his] = real;
        for (int k : free) if (k != his) all[k] = real.image(level, this);
        real.getNavigation().stop();
        for (int k : free) {
            TheShattered one = all[k];
            if (one == null) continue;
            stand(one, place(level, real, middle, Math.PI * 2 * k / COUNT));
            one.setInvisible(true);
            one.acts().start(TheShattered.RISE);                                                                  // first this, then into the world: whoever is near is told of it at once, and hidden is only what is rising
            if (one != real) level.addFreshEntity(one);
            cloud(level, one.position(), 18);
        }
        for (ServerPlayer p : level.players()) if (Blows.victim(real, p) && flat(p.position()) < RADIUS && Math.abs(p.getY() - middle.y) < 3) inside.add(p.getUUID());
        return true;
    }

    private double flat(Vec3 at) { return Math.sqrt(Mth.square(at.x - middle.x) + Mth.square(at.z - middle.z)); }

    /** Its face to the middle, as all the others. */
    private void stand(TheShattered one, Vec3 at) {
        float yaw = (float) (Mth.atan2(middle.z - at.z, middle.x - at.x) * Mth.RAD_TO_DEG) - 90;
        one.setPos(at);
        one.setDeltaMovement(Vec3.ZERO);
        one.fallDistance = 0;
        one.setYRot(yaw);
        one.yBodyRot = one.yHeadRot = yaw;
    }

    void tick(ServerLevel level, Act act, int gone) {
        if (over) return;
        if (gone % 4 == 0) firm(level);
        if (act == TheShattered.RISE) {
            if (gone == HIDDEN) for (TheShattered one : all) if (one != null) one.setInvisible(false);
        } else if (act != TheShattered.CLOSE) {
            if (++time >= ROUND) {
                close(level);
                return;
            }
            walk(level);
            if (time % STEP == 0) trace(level);
        } else {
            if (gone == GONE) {
                dissolve(level);
                return;
            }
            if (gone % 3 == 0 && gone < STRIKE) {
                Blows.ring(level, middle, REACH, ParticleTypes.SNOWFLAKE, 24);
                for (TheShattered one : all) if (one != null && gone % 6 == 0) Blows.line(level, one.position().add(0, 0.1, 0), middle.add(0, 0.1, 0), GLASS, 0.7);
            }
            if (gone == STRIKE) strike(level);
        }
        mirrors(level);
    }

    /** A picture hangs on nothing. Where its floor is gone, or something is put before it, it breaks, and there is a way out. */
    private void firm(ServerLevel level) {
        for (int k = 0; k < COUNT; k++) {
            TheShattered one = all[k];
            if (one == null || one == real || place(level, real, middle, turned + Math.PI * 2 * k / COUNT) != null) continue;
            shatter(level, one);
        }
    }

    /** Round they go. What stands in a mirror moves the other way in it, and so its feet do as well. */
    void go() {
        for (TheShattered one : all) if (one != null) one.acts().start(way > 0 != one.isImage() ? TheShattered.RING : TheShattered.RING_BACK);
    }

    /** All of them a step to the side, or none of them; slowly at first, and slowly at the end. If there is something in the way they turn round. */
    private void walk(ServerLevel level) {
        pace = Math.min(Math.min(1, pace + 0.15), (ROUND - time) / 8.0);
        double next = turned + way * pace;
        Vec3[] to = new Vec3[COUNT];
        for (int k = 0; k < COUNT; k++) {
            if (all[k] == null) continue;
            to[k] = place(level, real, middle, next + Math.PI * 2 * k / COUNT);
            if (to[k] == null) {
                way = -way;
                pace = 0;
                return;
            }
        }
        turned = next;
        if (real.acts().is(TheShattered.RING) != way > 0) go();
        for (int k = 0; k < COUNT; k++) if (all[k] != null) stand(all[k], to[k]);
    }

    /** What gives it away: it treads on the snow, and it breathes. A picture does neither. */
    private void trace(ServerLevel level) {
        BlockPos under = real.getOnPos();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under)), real.getX(), real.getY() + 0.08, real.getZ(), 7, 0.22, 0.02, 0.22, 0.04);
        real.playSound(OrnamentLife.STEP.get(), 0.45F, 0.9F);
        if (real.tickCount % 2 != 0) return;
        Vec3 mouth = real.getEyePosition().add(real.getForward().scale(0.45));
        level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y - 0.1, mouth.z, 2, 0.04, 0.03, 0.04, 0.01);
    }

    /** Whoever steps through is let in again on the other side, unless a mirror is broken there, or there is no room. */
    private void mirrors(ServerLevel level) {
        for (UUID id : List.copyOf(inside)) {
            if (!(level.getPlayerInAnyDimension(id) instanceof ServerPlayer p) || p.level() != level || !p.isAlive() || p.isPassenger() || p.isSleeping()) {
                inside.remove(id);
                continue;
            }
            double far = flat(p.position());
            if (Math.abs(p.getY() - middle.y) > 3) {
                inside.remove(id);                                                                                  // over it, or under it
                continue;
            }
            if (far < RADIUS + 0.35) continue;
            Vec3 out = p.position().subtract(middle).multiply(1, 0, 1).normalize();
            int near = Math.floorMod(Math.round((float) ((Math.atan2(out.z, out.x) - turned) / (Math.PI * 2) * COUNT)), COUNT);
            Vec3 in = middle.subtract(out.scale(RADIUS - 0.7));
            Vec3 to = new Vec3(in.x, p.getY(), in.z);
            AABB there = p.getBoundingBox().move(to.subtract(p.position()));
            if (far > RADIUS + 2.5 || all[near] == null || !level.noCollision(p, there)) {
                inside.remove(id);                                                                                  // out, or through where one was broken
                continue;
            }
            cloud(level, p.position().add(0, 0.4, 0), 8);
            p.teleportTo(to.x, to.y, to.z);
            cloud(level, to.add(0, 0.4, 0), 8);
            level.playSound(null, to.x, to.y, to.z, OrnamentLife.THROUGH.get(), real.getSoundSource(), 0.8F, 1.2F);
        }
    }

    /** One that was only glass. It cuts whoever has struck it with their own hand. */
    void burst(ServerLevel level, TheShattered image, Entity by) {
        shatter(level, image);
        if (by instanceof LivingEntity one && one.distanceToSqr(image) < 12 && Blows.victim(real, one)) wound(level, one, CUT);
    }

    private void shatter(ServerLevel level, TheShattered image) {
        for (int k = 0; k < COUNT; k++) if (all[k] == image) all[k] = null;
        cloud(level, image.position(), 34);
        image.playSound(OrnamentLife.SHATTER.get(), 1.0F, 1.3F);
        image.discard();
    }

    private void wound(ServerLevel level, LivingEntity who, double much) {
        double before = lost.getOrDefault(who.getUUID(), 0.0), now = Math.min(much, MOST - before);
        if (now <= 0) return;
        double own = real.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (own > 0 && Blows.strike(level, real, who, now / own, real.position(), 0)) lost.put(who.getUUID(), before + now);
    }

    void close(ServerLevel level) {
        if (over) return;
        for (TheShattered one : all) if (one != null) one.acts().start(TheShattered.CLOSE);
        real.playSound(OrnamentLife.CRACK.get(), 1.0F, 0.6F);
    }

    /** All blades at once, and the glass flies to where they point. */
    private void strike(ServerLevel level) {
        for (TheShattered one : all) if (one != null) Blows.line(level, one.position().add(0, 1.3, 0), middle.add(0, 0.6, 0), GLASS, 0.35);
        cloud(level, middle, 40);
        real.playSound(OrnamentLife.SHATTER.get(), 1.2F, 0.8F);
        for (LivingEntity one : Blows.around(real, middle, REACH - 0.3, 2.5)) {
            wound(level, one, 5);
            Blows.chill(one, 4, real);
        }
    }

    /** It is over, however it has ended. Nothing remains but the one it belongs to. */
    void dissolve(ServerLevel level) {
        if (over) return;
        over = true;
        inside.clear();
        for (TheShattered one : all) {
            if (one == null || one == real) continue;
            cloud(level, one.position(), 20);
            one.discard();
        }
        real.setInvisible(false);
        real.ring(null);
    }

    private static void cloud(ServerLevel level, Vec3 at, int count) { level.sendParticles(GLASS, at.x, at.y + 0.9, at.z, count, 0.25, 0.5, 0.25, 0.12); }
}

package dev.frostbound.wild.crystal;

import dev.frostbound.registry.ModBlocks;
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
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The way of the Prism's light: from its heart to one crystal of the cave, perhaps to a second one, to the three lenses that hang in the air near its victim, and from there on in three colors with gaps between them. It
 * is there as a hint first and burns later, and until then it can be changed. Break a crystal on the way, and the light goes straight on where the crystal was, and never gets to the lenses. Strike a lens, and its color
 * goes back to the Prism.
 */
final class Zigzag {
    /** Ticks a lens needs from its arm to its place, back to its arm, and into the ice of one that has been hit. */
    static final int FLY = 11, HOME = 13, FLEE = 8;
    /** Degrees between two colors, and how far one of them can go. */
    private static final float FAN = 17;
    private static final double FAR = 15, SEARCH = 11, THICK = 0.22;
    /** A color burns whoever stands in it, not more than twice, with this many ticks between. */
    private static final int AGAIN = 13, TIMES = 2;
    private static final int[] COLORS = {0xF0C86E, 0x84D6A2, 0xB596E0};
    private static final int WHITE = 0xE8F4F6;
    private static final TagKey<Block> CRYSTALS = TagKey.create(Registries.BLOCK, dev.frostbound.Frostbound.id("solstice_crystals"));

    private final Prism prism;
    private final List<BlockPos> crystals = new ArrayList<>();
    private final Vec3 lens;
    private final PrismFacet[] facets = new PrismFacet[3];
    private final Vec3[] starts = new Vec3[3], arms = new Vec3[3];
    private final List<PrismRay> white = new ArrayList<>();
    private final PrismRay[] fan = new PrismRay[3];
    private final Map<UUID, int[]> burned = new HashMap<>();
    private @Nullable Entity turner;
    private boolean over, broken;
    private int cut = -1;
    private long since;

    private Zigzag(Prism prism, Vec3 lens, List<BlockPos> crystals) {
        this.prism = prism;
        this.lens = lens;
        this.crystals.addAll(crystals);
    }

    boolean isOver() { return over; }

    /** Has it been going astray for long enough to be seen? */
    boolean isLost(ServerLevel level) { return broken && level.getGameTime() - since >= 3; }

    int crystals() { return crystals.size(); }

    List<BlockPos> way() { return List.copyOf(crystals); }

    Vec3 lens() { return lens; }

    static boolean crystal(BlockState s) {
        return s.is(CRYSTALS) || s.is(ModBlocks.RUBY_CRYSTAL_CLUSTER) || s.is(ModBlocks.EMERALD_CRYSTAL_CLUSTER) || s.is(ModBlocks.ICE_CRYSTAL_CLUSTER) || s.is(ModBlocks.GOLD_CRYSTAL_CLUSTER);
    }

    // ------------------------------------------------------------------------- finding a way
    /** Null if the lenses have no room near the target. */
    static @Nullable Zigzag find(ServerLevel level, Prism prism, LivingEntity target) {
        Vec3 heart = prism.heart(), eye = target.getEyePosition(), lens = null;
        List<BlockPos> chain = List.of(), near = near(level, prism, heart.lerp(eye, 0.5)), first = seen(level, prism, heart, near);
        int tried = 0;
        for (int go = 0; go < 16 && tried < 5 && chain.size() < 2; go++) {
            double side = Math.toRadians(45 + prism.getRandom().nextInt(80)) * (go % 2 == 0 ? 1 : -1), far = 3.6 + prism.getRandom().nextDouble() * 2.2;       // from the side, so that nobody has only one thing to look at
            Vec3 to = heart.subtract(eye).multiply(1, 0, 1);
            Vec3 at = eye.add((to.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : to.normalize()).yRot((float) side).scale(far)).add(0, 0.2 + prism.getRandom().nextDouble() * 1.3, 0);
            if (!level.noCollision(new AABB(at, at).inflate(1.0, 0.5, 1.0)) || !clear(level, at, eye, prism)) continue;
            tried++;
            List<BlockPos> found = chain(level, prism, heart, at, first, seen(level, prism, at, near));
            if (found == null || lens != null && found.size() <= chain.size()) continue;
            lens = at;
            chain = found;
        }
        return lens == null ? null : new Zigzag(prism, lens, chain);
    }

    /** Two crystals if there are two that see each other, one if there is one, none if the way is free without. Null: there is no way at all. */
    private static @Nullable List<BlockPos> chain(ServerLevel level, Prism prism, Vec3 heart, Vec3 lens, List<BlockPos> first, List<BlockPos> last) {
        int checks = 0;
        for (BlockPos a : first) for (BlockPos b : last) {
            if (a.closerThan(b, 2.5) || ++checks > 16) continue;
            Vec3 from = Vec3.atCenterOf(a);
            if (hits(level, from.add(Vec3.atCenterOf(b).subtract(from).normalize().scale(0.9)), b, prism)) return List.of(a, b);
        }
        for (BlockPos a : first) if (hits(level, lens, a, prism)) return List.of(a);
        for (BlockPos b : last) if (hits(level, heart, b, prism)) return List.of(b);
        return clear(level, heart, lens, prism) ? List.of() : null;
    }

    /** Some of the crystals round here that have a side open to the air. It looks at every second block only: a crystal that is worth it is bigger than that. */
    private static List<BlockPos> near(ServerLevel level, Prism prism, Vec3 middle) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos m = BlockPos.containing(middle);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -8; x <= 8; x += 2) for (int y = -4; y <= 6; y += 2) for (int z = -8; z <= 8; z += 2) {
            p.setWithOffset(m, x, y, z);
            if (!crystal(level.getBlockState(p))) continue;
            for (Direction d : Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) {
                all.add(p.immutable());
                break;
            }
        }
        Util.shuffle(all, prism.getRandom());
        return all.subList(0, Math.min(all.size(), 20));
    }

    /** The crystals one sees from here. If another one stands before the one that was meant, then it is that one. */
    private static List<BlockPos> seen(ServerLevel level, Prism prism, Vec3 from, List<BlockPos> of) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : of) {
            BlockHitResult hit = clip(level, from, Vec3.atCenterOf(p), prism);
            BlockPos first = hit.getType() == HitResult.Type.MISS ? p : hit.getBlockPos().immutable();
            double far = first.distToCenterSqr(from);
            if (far > 3 && far < SEARCH * SEARCH && !all.contains(first) && crystal(level.getBlockState(first))) all.add(first);
        }
        return all;
    }

    private static BlockHitResult clip(Level level, Vec3 from, Vec3 to, Entity by) { return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)); }

    private static boolean clear(Level level, Vec3 from, Vec3 to, Entity by) { return clip(level, from, to, by).getType() == HitResult.Type.MISS; }

    private static boolean hits(Level level, Vec3 from, BlockPos crystal, Entity by) {
        BlockHitResult hit = clip(level, from, Vec3.atCenterOf(crystal), by);
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(crystal);
    }

    // ------------------------------------------------------------------------- before it burns
    void announce(ServerLevel level, int gone, @Nullable LivingEntity target) {
        if (over) return;
        if (gone == 7) {                                                                                           // the lenses leave it, one after the other
            for (int k = 0; k < 3; k++) {
                PrismFacet f = facets[k] = CrystalLife.PRISM_FACET.get().create(level, EntitySpawnReason.TRIGGERED);
                if (f == null) continue;
                f.belongs(this, k);
                arms[k] = prism.arm(k);
                f.setPos(arms[k].subtract(0, PrismFacet.MIDDLE, 0));
                f.setYRot(prism.armYaw(k));
                level.addFreshEntity(f);
            }
        } else if (gone > 7 && gone <= 7 + FLY) {
            double t = Math.min(1, (gone - 7) / (double) FLY), ease = 1 - (1 - t) * (1 - t);
            for (int k = 0; k < 3; k++) {
                if (facets[k] == null) continue;
                facets[k].setPos(arms[k].lerp(place(k, target), ease).subtract(0, PrismFacet.MIDDLE, 0));
                facets[k].setYRot(Mth.rotLerp(0.35F, facets[k].getYRot(), yaw(color(k, target))));                    // each of them turns to where its color will go
            }
        }
        if (gone == 7 + FLY) aim(level, target);
        if (gone > 7 + FLY && gone % 2 == 0) check(level);
    }

    /** They hang beside each other, across the way to the target. */
    private Vec3 place(int k, @Nullable LivingEntity target) {
        Vec3 way = (target == null ? prism.position() : target.position()).subtract(lens).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
        return lens.add(new Vec3(-way.z, 0, way.x).scale((k - 1) * 0.72));
    }

    /** Which way a color goes. */
    private Vec3 color(int k, @Nullable LivingEntity target) {
        Vec3 chest = target == null ? lens.add(prism.getForward()) : target.position().add(0, target.getBbHeight() * 0.55, 0);
        return chest.subtract(lens).normalize().yRot((float) Math.toRadians(-(k - 1) * FAN));
    }

    private static float yaw(Vec3 way) { return (float) Math.toDegrees(Math.atan2(-way.x, way.z)); }

    /** From here on it stays as it is. Whoever moves now has moved in time. */
    private void aim(ServerLevel level, @Nullable LivingEntity target) {
        Vec3 from = prism.heart();
        for (BlockPos c : crystals) {
            Vec3 to = Vec3.atCenterOf(c);
            white.add(ray(level, from, to, WHITE));
            from = to;
        }
        white.add(ray(level, from, lens, WHITE));
        for (int k = 0; k < 3; k++) {
            starts[k] = place(k, target);
            Vec3 way = color(k, target);
            fan[k] = ray(level, starts[k], clip(level, starts[k], starts[k].add(way.scale(FAR)), prism).getLocation(), COLORS[k]);
            if (facets[k] != null) facets[k].setYRot(yaw(way));
            if (facets[k] != null && facets[k].isTurned()) back(level, k);
        }
    }

    private static @Nullable PrismRay ray(ServerLevel level, Vec3 from, Vec3 to, int tint) {
        PrismRay ray = CrystalLife.PRISM_RAY.get().create(level, EntitySpawnReason.TRIGGERED);
        if (ray == null) return null;
        ray.set(from, to, tint);
        level.addFreshEntity(ray);
        return ray;
    }

    /** Is every crystal still there? Where one is missing the light goes on as it was going, and everything behind that place gets none. */
    private void check(ServerLevel level) {
        if (broken) return;
        for (int k = 0; k < crystals.size(); k++) {
            if (crystal(level.getBlockState(crystals.get(k)))) continue;
            broken = true;
            since = level.getGameTime();
            cut = k;
            PrismRay last = white.get(k);
            if (last != null) last.end(clip(level, last.position(), last.position().add(last.to().normalize().scale(FAR * 1.5)), prism).getLocation());
            for (int n = k + 1; n < white.size(); n++) if (white.get(n) != null) white.get(n).discard();
            for (PrismRay ray : fan) if (ray != null) ray.discard();
            prism.playSound(CrystalLife.FAIL.get(), 1.0F, 0.8F);
            return;
        }
    }

    void turned(ServerLevel level, PrismFacet facet, Entity by) {
        turner = by;
        for (int k = 0; k < 3; k++) if (facets[k] == facet && fan[k] != null) back(level, k);
    }

    private void back(ServerLevel level, int k) {
        if (fan[k] != null) fan[k].end(clip(level, starts[k], prism.heart(), prism).getLocation());
    }

    // ------------------------------------------------------------------------- and then it burns
    /** True as soon as its own light has hit it. */
    boolean burn(ServerLevel level, int gone, int until) {
        if (over) return false;
        check(level);
        int reach = gone / 3;                                                                                      // it takes three ticks from one crystal to the next: one sees it run
        for (int k = 0; k < white.size(); k++) if (white.get(k) != null && !white.get(k).isRemoved()) heat(level, white.get(k), k <= reach && gone < until, gone);
        boolean lit = !broken && reach > white.size() - 1;
        for (int k = 0; k < 3; k++) {
            if (fan[k] == null || fan[k].isRemoved()) continue;
            if (facets[k] != null && facets[k].isTurned()) back(level, k);                                         // it follows the one it goes back to
            heat(level, fan[k], lit && gone < until, gone);
            if (lit && gone < until && facets[k] != null && facets[k].isTurned() && fan[k].position().add(fan[k].to()).distanceToSqr(prism.heart()) < 0.6) return true;
        }
        if (gone == until) for (int k = 0; k < 3; k++) if (facets[k] != null) facets[k].goHome(prism, HOME, false);
        return false;
    }

    @Nullable Entity turner() { return turner; }

    private void heat(ServerLevel level, PrismRay ray, boolean hot, int gone) {
        if (ray.isHot() != hot) {
            ray.hot(hot);
            if (hot) level.playSound(null, ray.getX(), ray.getY(), ray.getZ(), CrystalLife.BEAM.get(), prism.getSoundSource(), 0.7F, 1.3F);
        }
        if (!hot) return;
        Vec3 from = ray.position(), to = from.add(ray.to());
        if (gone % 3 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, to.x, to.y, to.z, 3, 0.1, 0.1, 0.1, 0.02);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(prism) < 40 * 40 && Blows.victim(prism, p)) touch(level, p, from, to, gone);
        if (prism.getTarget() != null && !(prism.getTarget() instanceof ServerPlayer)) touch(level, prism.getTarget(), from, to, gone);
    }

    private void touch(ServerLevel level, LivingEntity who, Vec3 from, Vec3 to, int gone) {
        AABB body = who.getBoundingBox().inflate(THICK);
        if (!body.contains(from) && body.clip(from, to).isEmpty()) return;
        int[] had = burned.computeIfAbsent(who.getUUID(), k -> new int[] {0, -AGAIN});
        if (had[0] >= TIMES || gone - had[1] < AGAIN) return;
        if (!Blows.strike(level, prism, who, 1, from, 0)) return;
        had[0]++;
        had[1] = gone;
        who.setTicksFrozen(Math.min(who.getTicksRequiredToFreeze() + 40, who.getTicksFrozen() + 70));
        Blows.chill(who, 4, prism);
    }

    /** The light is out. The lenses find their way home by themselves, if there is a home. */
    void end(ServerLevel level) {
        if (over) return;
        over = true;
        for (PrismRay ray : white) if (ray != null) ray.discard();
        for (PrismRay ray : fan) if (ray != null) ray.discard();
        for (PrismFacet f : facets) {
            if (f == null || f.isRemoved()) continue;
            if (prism.isAlive() && !prism.isRemoved()) f.goHome(prism, FLEE, true);
            else {
                level.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + PrismFacet.MIDDLE, f.getZ(), 4, 0.1, 0.2, 0.1, 0.03);
                f.discard();
            }
        }
    }

    // for the tests
    boolean isBroken() { return broken; }

    int cutAt() { return cut; }

    List<PrismRay> rays() {
        List<PrismRay> all = new ArrayList<>(white);
        for (PrismRay ray : fan) all.add(ray);
        all.removeIf(r -> r == null || r.isRemoved());
        return all;
    }

    PrismFacet[] facets() { return facets; }
}

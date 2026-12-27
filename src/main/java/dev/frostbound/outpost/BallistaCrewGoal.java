package dev.frostbound.outpost;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Somebody of the crew at one of the ship's great crossbows. As soon as it could hit anyone he runs to it, stands behind it and keeps it shooting; when somebody comes too close
 * he lets go and fights. He takes it back from whoever captured it and went away. Without him it is only a thing on a post.
 */
public final class BallistaCrewGoal extends Goal {
    private static final int FAR = 16, HIGH = 6;
    /** Nearer than this he fights with what he has in his hands, and does not take a crossbow away from anybody. */
    private static final double CLOSE = 5;
    private final Mob mob;
    private final Predicate<LivingEntity> foes;
    private final Runnable pull;
    private @Nullable BallistaEntity bow;
    private Vec3 post = Vec3.ZERO;
    private int wait, repath, stuck, lost, clock, phase;

    /** @param foes whom he would shoot at all
     *  @param pull what he does with his arms when it goes off */
    public BallistaCrewGoal(Mob mob, Predicate<LivingEntity> foes, Runnable pull) {
        this.mob = mob;
        this.foes = foes;
        this.pull = pull;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--wait > 0 || !(mob.level() instanceof ServerLevel level)) return false;
        wait = reducedTickDelay(20 + mob.getRandom().nextInt(10));
        if (pressed()) return false;
        BlockPos here = mob.blockPosition();
        List<BallistaEntity> found = new java.util.ArrayList<>();
        for (int cx = SectionPos.blockToSectionCoord(here.getX() - FAR); cx <= SectionPos.blockToSectionCoord(here.getX() + FAR); cx++)
            for (int cz = SectionPos.blockToSectionCoord(here.getZ() - FAR); cz <= SectionPos.blockToSectionCoord(here.getZ() + FAR); cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) for (BlockEntity e : chunk.getBlockEntities().values())
                    if (e instanceof BallistaEntity b && b.crewed() && b.getBlockPos().closerThan(here, FAR) && Math.abs(b.getBlockPos().getY() - here.getY()) <= HIGH && free(level, b)) found.add(b);
            }
        found.sort(Comparator.comparingDouble(b -> b.getBlockPos().distSqr(here)));
        for (BallistaEntity b : found) {
            ServerPlayer foe = BallistaBlock.target(level, b, foes);
            if (foe == null || !behind(level, b, foe)) continue;
            bow = b;
            return true;
        }
        return false;
    }

    /** Nobody else of the crew has it, and no player stands at the one he has captured. */
    private boolean free(ServerLevel level, BallistaEntity b) {
        Mob other = b.gunner();
        if (other != null && other != mob) return false;
        return b.getBlockState().getValue(FixtureBlock.PHASE) != 3 || !level.hasNearbyAlivePlayer(b.getBlockPos().getX() + 0.5, b.getBlockPos().getY(), b.getBlockPos().getZ() + 0.5, CLOSE + 1);
    }

    /** Somebody is near enough to fight by hand. Then he is the one to fight, whoever else is out there. */
    private boolean pressed() {
        LivingEntity foe = mob.getTarget();
        if (foe != null && foe.isAlive() && mob.distanceToSqr(foe) < CLOSE * CLOSE) return true;
        Player near = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), CLOSE, who -> who instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive() && foes.test(p)
                && (Math.abs(p.getY() - mob.getY()) < 1.5 || mob.hasLineOfSight(p)));                            // the crossbow itself hides whoever stands right before it
        if (near != null) mob.setTarget(near);
        return near != null;
    }

    /** Looks for the place to stand from which he has the crossbow between himself and the other. */
    private boolean behind(ServerLevel level, BallistaEntity b, ServerPlayer foe) {
        Vec3 pivot = b.pivot(), way = foe.position().subtract(pivot).multiply(1, 0, 1).normalize();
        record Place(Vec3 at, double front) {}
        var places = new java.util.ArrayList<Place>();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y <= 0; y++) {
            if (x == 0 && z == 0) continue;
            double front = new Vec3(x, 0, z).normalize().dot(way);
            BlockPos feet = b.getBlockPos().offset(x, y, z);
            Vec3 at = Vec3.atBottomCenterOf(feet);
            if (front > 0.4 || level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty() || !level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(at))) continue;
            places.add(new Place(at, front));
        }
        places.sort(Comparator.comparingDouble(Place::front));
        for (Place place : places.subList(0, Math.min(3, places.size()))) {
            var path = near(place.at) ? null : mob.getNavigation().createPath(BlockPos.containing(place.at), 0);
            if (path != null ? !path.canReach() : !near(place.at)) continue;
            post = place.at;
            return true;
        }
        return false;
    }

    private boolean near(Vec3 at) { return mob.position().subtract(at).horizontalDistanceSqr() < 0.3 && Math.abs(mob.getY() - at.y) < 0.8; }

    @Override
    public void start() {
        repath = stuck = lost = clock = 0;
        phase = -1;
        mob.setAggressive(true);
        if (bow != null) bow.man(mob, false, foes);
    }

    @Override
    public boolean canContinueToUse() {
        return bow != null && !bow.isRemoved() && mob.level() instanceof ServerLevel level && lost < 60 && stuck < 120 && !pressed() && free(level, bow);
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        if (bow == null || !(mob.level() instanceof ServerLevel level)) return;
        if (clock++ % 4 == 0) {
            ServerPlayer foe = BallistaBlock.target(level, bow, foes);
            lost = foe == null ? lost + 4 : 0;
            // the bow has come round to where he stands
            if (foe != null && clock % 20 == 1) {
                Vec3 way = foe.position().subtract(bow.pivot()).multiply(1, 0, 1).normalize();
                if (post.subtract(bow.pivot()).multiply(1, 0, 1).normalize().dot(way) > 0.4) behind(level, bow, foe);
            }
        }
        boolean there = near(post);
        bow.man(mob, there, foes);
        if (!there) {
            stuck++;
            mob.setAggressive(true);
            if (mob.position().subtract(post).horizontalDistanceSqr() < 1.4 && Math.abs(mob.getY() - post.y) < 0.8) {
                // a path ends anywhere on the last block; the rest of the way is a step to its middle
                mob.getNavigation().stop();
                mob.getMoveControl().setWantedPosition(post.x, post.y, post.z, 1);
                return;
            }
            if (--repath > 0) return;
            repath = 10;
            mob.getNavigation().moveTo(post.x, post.y, post.z, 1.25);
            return;
        }
        stuck = 0;
        mob.getNavigation().stop();
        mob.setAggressive(false);
        BlockState state = bow.getBlockState();
        int now = state.getValue(FixtureBlock.PHASE);
        if (now == 3) {
            ((BallistaBlock)state.getBlock()).change(level, bow.getBlockPos(), state, 0, 20);
            level.playSound(null, bow.getBlockPos(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.6F);
        } else if (now == 2 && phase == 1) pull.run();
        phase = now;
        Vec3 way = bow.direction(), along = bow.pivot().add(way.scale(12));
        mob.getLookControl().setLookAt(along.x, along.y, along.z, 30, 30);
        float yaw = (float)(Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, 15));
        mob.setYBodyRot(mob.getYRot());
    }

    @Override
    public void stop() {
        if (bow != null) bow.leave(mob);
        bow = null;
        mob.setAggressive(false);
        mob.getNavigation().stop();
        wait = reducedTickDelay(20);
    }
}

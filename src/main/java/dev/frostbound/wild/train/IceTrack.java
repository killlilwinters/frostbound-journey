package dev.frostbound.wild.train;

import dev.frostbound.Frostbound;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Rooted;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The rails of the {@link TheSwitchman}: ice on the ground, one block after the other. They are only drawn, no block is changed for them. A trunk, and at its end the points: on one side it goes to whoever he means, on the
 * other to himself. Whoever stands on them freezes to them a little and can hardly walk, but jump they can.
 *
 * <p>The way is sent as letters, one for each block: in which direction it lies from the one before, and whether it is higher or lower.
 */
public class IceTrack extends Entity {
    static final int TRUNK = 0, OUT = 1, BACK = 2;
    private static final EntityDataAccessor<String> FIRST = SynchedEntityData.defineId(IceTrack.class, EntityDataSerializers.STRING), AWAY = SynchedEntityData.defineId(IceTrack.class, EntityDataSerializers.STRING),
        HOME = SynchedEntityData.defineId(IceTrack.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SET = SynchedEntityData.defineId(IceTrack.class, EntityDataSerializers.BOOLEAN), MELTS = SynchedEntityData.defineId(IceTrack.class, EntityDataSerializers.BOOLEAN);
    private static final Identifier FROZEN = Frostbound.id("frozen_to_the_rails");
    private static final AttributeModifier STUCK = new AttributeModifier(FROZEN, -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private @Nullable TheSwitchman man;
    private final Set<LivingEntity> stuck = new HashSet<>();
    private int age, melting;

    public IceTrack(EntityType<? extends IceTrack> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static IceTrack lay(ServerLevel level, TheSwitchman man, BlockPos first) {
        IceTrack one = new IceTrack(TrainLife.ICE_TRACK.get(), level);
        one.man = man;
        one.setPos(Vec3.atBottomCenterOf(first));
        level.addFreshEntity(one);
        return one;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(FIRST, "");
        data.define(AWAY, "");
        data.define(HOME, "");
        data.define(SET, false);
        data.define(MELTS, false);
    }

    // ------------------------------------------------------------------------- where rails can lie
    /** The feet of somebody who stands there, one block up or down from here; null if there are no rails to be laid: no firm ground, water, no room for a train. */
    static @Nullable BlockPos ground(Level level, BlockPos near) {
        for (int k = 1; k >= -1; k--) if (firm(level, near.above(k))) return near.above(k);
        return null;
    }

    static boolean firm(Level level, BlockPos p) {
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
        for (int k = 0; k < 2; k++) {
            BlockState at = level.getBlockState(p.above(k));
            if (!at.getFluidState().isEmpty() || !at.getCollisionShape(level, p.above(k)).isEmpty() && (k > 0 || !at.is(Blocks.SNOW) || lies(level, p) > 0.4)) return false;
        }
        return true;
    }

    /** Is there still ground under all of it, and nothing built on it? */
    boolean whole(Level level) {
        for (int which = 0; which < 3; which++) for (BlockPos p : blocks(which)) if (!firm(level, p)) return false;
        return true;
    }

    /** How high the snow lies there. */
    private static double lies(Level level, BlockPos p) {
        BlockState at = level.getBlockState(p);
        return at.is(Blocks.SNOW) ? at.getShape(level, p).max(Direction.Axis.Y) : 0;
    }

    /** One block of rails: which way one comes in and which way one goes out. */
    record Cell(BlockPos pos, Direction in, Direction out, double from, double at, double to) {
        boolean bends() { return in != out; }

        /** Where a wheel is when it has gone so much of it, from 0 to 1. */
        Vec3 on(double t) {
            Vec3 middle = new Vec3(pos.getX() + 0.5, 0, pos.getZ() + 0.5), a = middle.subtract(in.getUnitVec3().scale(0.5)), b = middle.add(out.getUnitVec3().scale(0.5));
            Vec3 flat = in == out ? a.lerp(b, t) : a.scale((1 - t) * (1 - t)).add(middle.scale(2 * t * (1 - t))).add(b.scale(t * t));
            return new Vec3(flat.x, from + (to - from) * t, flat.z);
        }

        Vec3 way(double t) {
            Vec3 a = in.getUnitVec3(), b = out.getUnitVec3();
            return a.lerp(b, t).normalize().add(0, to - from, 0);
        }
    }

    static char letter(Direction d, int up) { return (char) ('A' + d.get2DDataValue() * 3 + up + 1); }

    private static List<BlockPos> walk(BlockPos from, String how, List<Direction> ways) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos p = from;
        for (int k = 0; k < how.length(); k++) {
            int c = how.charAt(k) - 'A';
            Direction d = Direction.from2DDataValue(c / 3);
            p = p.relative(d).above(c % 3 - 1);
            all.add(p);
            ways.add(d);
        }
        return all;
    }

    BlockPos first() { return blockPosition(); }

    private BlockPos fork(List<Direction> ways) {
        List<BlockPos> trunk = walk(first(), entityData.get(FIRST), ways);
        return trunk.isEmpty() ? first() : trunk.getLast();
    }

    /** The trunk with its first block, or one of the two branches without the points themselves. */
    List<BlockPos> blocks(int which) {
        List<Direction> ways = new ArrayList<>();
        List<BlockPos> all = new ArrayList<>();
        if (which == TRUNK) {
            all.add(first());
            all.addAll(walk(first(), entityData.get(FIRST), ways));
        } else all.addAll(walk(fork(ways), entityData.get(which == OUT ? AWAY : HOME), new ArrayList<>()));
        return all;
    }

    void add(int which, Direction d, int up) {
        var data = which == TRUNK ? FIRST : which == OUT ? AWAY : HOME;
        entityData.set(data, entityData.get(data) + letter(d, up));
    }

    /** The whole way of a train that takes this branch, from the first block to the last. */
    List<Cell> way(int branch) {
        List<Direction> ways = new ArrayList<>();
        List<BlockPos> all = new ArrayList<>();
        all.add(first());
        all.addAll(walk(first(), entityData.get(FIRST), ways));
        all.addAll(walk(all.getLast(), entityData.get(branch == BACK ? HOME : AWAY), ways));
        List<Cell> cells = new ArrayList<>();
        for (int k = 0; k < all.size(); k++) {
            Direction out = k < ways.size() ? ways.get(k) : k > 0 ? ways.get(k - 1) : Direction.NORTH, in = k > 0 ? ways.get(k - 1) : out;
            double at = high(all.get(k)), from = k > 0 ? Math.max(at, high(all.get(k - 1))) : at, to = k + 1 < all.size() ? Math.max(at, high(all.get(k + 1))) : at;
            cells.add(new Cell(all.get(k), in, out, from, at, to));
        }
        return cells;
    }

    private double high(BlockPos p) { return p.getY() + lies(level(), p); }

    int trunk() { return entityData.get(FIRST).length(); }

    boolean set() { return entityData.get(SET); }

    void set(boolean home) { entityData.set(SET, home); }

    boolean melts() { return entityData.get(MELTS); }

    int melting() { return melting; }

    void melt() {
        if (melts()) return;
        entityData.set(MELTS, true);
        free();
        if (level() instanceof ServerLevel level) {
            playSound(TrainLife.GONE.get(), 0.9F, 1);
            for (int which = 0; which < 3; which++) for (BlockPos p : blocks(which)) level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + 0.5, p.getY() + 0.15, p.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
        }
    }

    // ------------------------------------------------------------------------- whoever stands on it
    @Override
    public void tick() {
        super.tick();
        age++;
        if (melts()) melting++;
        if (!(level() instanceof ServerLevel level)) return;
        if (man == null || !man.isAlive() || man.isRemoved() || man.level() != level || !man.owns(this) || age > 500) melt();
        if (melts()) {
            if (melting > 14) discard();
            return;
        }
        if (age % 2 == 0) hold(level);
    }

    private void hold(ServerLevel level) {
        Set<BlockPos> all = new HashSet<>();
        for (int which = 0; which < 3; which++) all.addAll(blocks(which));
        Set<LivingEntity> now = new HashSet<>();
        net.minecraft.world.phys.AABB box = null;
        for (BlockPos p : all) box = box == null ? new net.minecraft.world.phys.AABB(p) : box.minmax(new net.minecraft.world.phys.AABB(p));
        if (box != null && man != null) for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, box, e -> Blows.victim(man, e) && e.onGround() && all.contains(e.blockPosition()))) now.add(one);
        for (LivingEntity one : now) if (stuck.add(one)) {
            AttributeInstance speed = one.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.addOrUpdateTransientModifier(STUCK);
            Rooted.by(one, FROZEN, this);
            one.playSound(TrainLife.STUCK.get(), 0.7F, 1);
            level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY() + 0.2, one.getZ(), 10, 0.3, 0.1, 0.3, 0.02);
        }
        for (Iterator<LivingEntity> it = stuck.iterator(); it.hasNext(); ) {
            LivingEntity one = it.next();
            if (now.contains(one)) continue;
            loose(one);
            it.remove();
        }
    }

    boolean holds(LivingEntity one) { return stuck.contains(one); }

    private static void loose(LivingEntity one) {
        AttributeInstance speed = one.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(FROZEN);
    }

    private void free() {
        stuck.forEach(IceTrack::loose);
        stuck.clear();
    }

    /** However it goes, unloaded too: nobody stays slow because of it. */
    @Override
    public void remove(RemovalReason reason) {
        free();
        super.remove(reason);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

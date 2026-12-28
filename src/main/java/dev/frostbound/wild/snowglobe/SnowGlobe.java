package dev.frostbound.wild.snowglobe;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Acts;
import dev.frostbound.wild.Blows;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * The globe of a {@link Globebearer}, over somebody. It is no block and leaves none: four thin panes and a roof that can be walked into and struck ({@link Pane}), and a picture of glass around them.
 *
 * <p>It only closes where there is firm ground under all of it and nothing in its way; everywhere else it breaks and nobody has come to harm. It is never saved, it never lasts longer than {@link #LONGEST} ticks, and it breaks as
 * soon as he who threw it is gone, the ground under it is, or nobody is in it. Whoever sits in it is not held by anything but the glass. So there is nothing that could be left over.
 */
public class SnowGlobe extends Entity implements GeoEntity {
    /** From the middle to the outside of the glass, and how high it is. */
    static final double HALF = 1.35, HIGH = 2.6;
    private static final double THIN = 0.2, ROOM = 0.8, WITHIN = 1.15, ABOVE = 2.3;
    static final int FLIGHT = 14, ACROSS = 10, LONGEST = 90, STRENGTH = 6;
    private static final int OUTSIDE = 3, INSIDE = 1, BETWEEN = 7, SHAKES = 14;
    private static final EntityDataAccessor<Boolean> CLOSED = SynchedEntityData.defineId(SnowGlobe.class, EntityDataSerializers.BOOLEAN), SHAKEN = SynchedEntityData.defineId(SnowGlobe.class, EntityDataSerializers.BOOLEAN),
        CRACKED = SynchedEntityData.defineId(SnowGlobe.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenPlayAndHold("globe.fly"), LAND = RawAnimation.begin().thenPlay("globe.land").thenLoop("misc.idle"), STORM = RawAnimation.begin().thenLoop("globe.shaken");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Pane[] panes;
    private final List<LivingEntity> prisoners = new ArrayList<>();
    private final Map<UUID, Integer> struck = new HashMap<>();
    private @Nullable Globebearer bearer;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private int flown, closed, shaking, strength = STRENGTH;

    public SnowGlobe(EntityType<? extends SnowGlobe> type, Level level) {
        super(type, level);
        panes = new Pane[] {new Pane(this, -1, 0), new Pane(this, 1, 0), new Pane(this, 0, -1), new Pane(this, 0, 1), new Pane(this, 0, 0)};
        if (!level.isClientSide()) setId(getId());                                                              // a player's side has no number yet, it comes with the packet
    }

    SnowGlobe(ServerLevel level, Globebearer bearer, Vec3 from, Vec3 to) {
        this(SnowglobeLife.SNOW_GLOBE.get(), level);
        this.bearer = bearer;
        this.from = from;
        Vec3 ground = ground(level, to);
        this.to = ground == null ? to : ground;
        setYRot(bearer.getYRot());
        setPos(from);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(CLOSED, false);
        data.define(SHAKEN, false);
        data.define(CRACKED, false);
    }

    public boolean isClosed() { return entityData.get(CLOSED); }
    public boolean isShaken() { return entityData.get(SHAKEN); }
    public boolean isCracked() { return entityData.get(CRACKED); }
    List<LivingEntity> prisoners() { return prisoners; }
    /** Is somebody's middle under the glass? */
    public boolean covers(Entity one) { return Math.abs(one.getX() - getX()) < WITHIN && Math.abs(one.getZ() - getZ()) < WITHIN && one.getY() > getY() - 0.6 && one.getY() < getY() + HIGH; }

    // ------------------------------------------------------------------------- where it fits
    /** The ground at or right below a place: a globe that is thrown at somebody who jumps still lands on the floor. */
    static @Nullable Vec3 ground(Level level, Vec3 at) {
        HitResult hit = level.clip(new ClipContext(at.add(0, 0.6, 0), at.add(0, -2.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    /** Nothing where the glass is to be, and something to stand on under every part of it: nobody is shut in at the edge of a terrace. */
    static boolean fits(Level level, Vec3 at) {
        AABB room = new AABB(at.x - HALF, at.y + 0.55, at.z - HALF, at.x + HALF, at.y + HIGH, at.z + HALF);
        return !level.getBlockCollisions(null, room).iterator().hasNext() && firm(level, at);
    }

    private static boolean firm(Level level, Vec3 at) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            AABB foot = new AABB(at.x + dx * 1.05 - 0.05, at.y - 0.6, at.z + dz * 1.05 - 0.05, at.x + dx * 1.05 + 0.05, at.y + 0.02, at.z + dz * 1.05 + 0.05);
            if (!level.getBlockCollisions(null, foot).iterator().hasNext()) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (isClosed()) snow();
            return;
        }
        if (bearer == null || !bearer.isAlive() || bearer.isRemoved() || bearer.level() != level) {
            shatter(level, false);
            return;
        }
        if (!isClosed()) fly(level);
        else stand(level);
    }

    /** High over there first, and then straight down over whoever stands there: it is put over them, and does not come through them. */
    static Vec3 way(Vec3 from, Vec3 to, int flown) {
        Vec3 over = to.add(0, ABOVE, 0);
        if (flown < ACROSS) {
            float t = flown / (float) ACROSS;
            return from.lerp(over, t).add(0, Mth.sin(t * Mth.PI) * 0.8, 0);
        }
        float falls = Math.min(1, (flown - ACROSS) / (float) (FLIGHT - ACROSS));
        return over.lerp(to, falls * falls);
    }

    private void fly(ServerLevel level) {
        flown++;
        Vec3 next = way(from, to, flown);
        if (flown < FLIGHT && level.clip(new ClipContext(position().add(0, 0.8, 0), next.add(0, 0.8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
            shatter(level, false);
            return;
        }
        setPos(next);
        if (flown < FLIGHT) return;
        if (!fits(level, to)) shatter(level, false);
        else close(level);
    }

    private void close(ServerLevel level) {
        setPos(to);
        for (LivingEntity one : Blows.around(bearer, to, 2, HIGH)) {
            if (one.isPassenger() || one.isVehicle()) continue;
            if (!covers(one)) {                                                                                // half under it: out with them
                Vec3 out = one.position().subtract(to).multiply(1, 0, 1).normalize().scale(0.45);
                one.push(out.x, 0.1, out.z);
                continue;
            }
            Vec3 in = new Vec3(Math.clamp(one.getX(), to.x - ROOM, to.x + ROOM), one.getY(), Math.clamp(one.getZ(), to.z - ROOM, to.z + ROOM));
            if (in.distanceToSqr(one.position()) > 1.0E-4 && level.noCollision(one, one.getBoundingBox().move(in.subtract(one.position())).deflate(0.01))) one.teleportTo(in.x, in.y, in.z);
            prisoners.add(one);
        }
        entityData.set(CLOSED, true);
        playSound(SnowglobeLife.GLOBE_LAND.get(), 1.4F, 1);
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + 0.1, to.z, 24, 0.9, 0.05, 0.9, 0.05);
        for (LivingEntity one : prisoners) Blows.strike(level, bearer, one, 0.25, to, 0);
    }

    private void stand(ServerLevel level) {
        closed++;
        prisoners.removeIf(one -> !one.isAlive() || one.isRemoved() || one.level() != level || !covers(one));
        if (shaking > 0 && --shaking == 0) entityData.set(SHAKEN, false);
        if (closed > LONGEST || closed % Acts.ASKED == 0 && !firm(level, to) || prisoners.isEmpty() && closed > 20) shatter(level, false);
    }

    /** One shove. It snows in there, and nobody stays on their feet. */
    void shake(ServerLevel level, Globebearer by) {
        shaking = SHAKES;
        entityData.set(SHAKEN, true);
        playSound(SnowglobeLife.GLOBE_SHAKE.get(), 1.4F, 0.9F + random.nextFloat() * 0.2F);
        for (LivingEntity one : List.copyOf(prisoners)) {
            Blows.strike(level, by, one, 0.4, position(), 0);
            Blows.chill(one, 3, by);
            Vec3 middle = position().subtract(one.position()).multiply(0.12, 0, 0.12);
            one.setDeltaMovement(middle.x + (random.nextDouble() - 0.5) * 0.16, 0.26, middle.z + (random.nextDouble() - 0.5) * 0.16);
            one.syncVelocity = true;
        }
    }

    /** On the clients: what goes round in it. */
    private void snow() {
        int how = isShaken() ? 9 : 2;
        for (int k = 0; k < how; k++) {
            double a = random.nextDouble() * Math.PI * 2, r = 0.2 + random.nextDouble() * 0.8, speed = isShaken() ? 0.16 : 0.02;
            level().addParticle(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.3 + random.nextDouble() * 1.9, getZ() + Math.sin(a) * r, -Math.sin(a) * speed, isShaken() ? 0.05 : -0.01, Math.cos(a) * speed);
        }
    }

    // ------------------------------------------------------------------------- glass breaks
    /** Three times as easily from outside: he has only put it down, and all its strength is against what is in it. */
    boolean strike(ServerLevel level, DamageSource source, float amount) {
        Entity by = source.getEntity() == null ? source.getDirectEntity() : source.getEntity();
        if (isRemoved() || !isClosed() || by == null || by instanceof LivingEntity one && Blows.ownSide(one)) return false;
        Integer last = struck.get(by.getUUID());
        if (last != null && tickCount - last < BETWEEN) return false;
        struck.put(by.getUUID(), tickCount);
        boolean outside = !covers(source.getDirectEntity() instanceof Projectile ? by : source.getDirectEntity() == null ? by : source.getDirectEntity());
        strength -= outside && amount > 0 ? OUTSIDE : INSIDE;
        entityData.set(CRACKED, strength <= STRENGTH / 2);
        playSound(SnowglobeLife.GLOBE_CRACK.get(), 1, 0.8F + 0.1F * (STRENGTH - strength));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), getX(), getY() + 1.4, getZ(), 12, 1.1, 0.6, 1.1, 0.05);
        if (strength <= 0) shatter(level, outside);
        return true;
    }

    /** @param outside a friend has done it: then he who stands with his face at the glass has it in his face */
    void shatter(ServerLevel level, boolean outside) {
        if (isRemoved()) return;
        playSound(SnowglobeLife.GLOBE_SHATTER.get(), 1.4F, 0.9F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), getX(), getY() + 1.2, getZ(), 90, 0.9, 0.8, 0.9, 0.12);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.2, getZ(), 50, 0.8, 0.7, 0.8, 0.1);
        Globebearer by = bearer;
        bearer = null;
        discard();
        if (by != null) by.broken(outside && by.distanceToSqr(this) < 3.6 * 3.6);
    }

    // ------------------------------------------------------------------------- the panes
    /** One side of it, or the lid. They stand in the way of everything that walks and flies, and it is them that are struck. */
    static final class Pane extends PartEntity<SnowGlobe> {
        private final int dx, dz;

        Pane(SnowGlobe globe, int dx, int dz) {
            super(globe);
            this.dx = dx;
            this.dz = dz;
        }

        private AABB box(Vec3 at) {
            double middle = HALF - THIN / 2, half = THIN / 2;
            if (dx == 0 && dz == 0) return new AABB(at.x - HALF, at.y + HIGH - THIN, at.z - HALF, at.x + HALF, at.y + HIGH, at.z + HALF);
            return new AABB(at.x + dx * middle - (dx == 0 ? HALF : half), at.y, at.z + dz * middle - (dz == 0 ? HALF : half), at.x + dx * middle + (dx == 0 ? HALF : half), at.y + HIGH, at.z + dz * middle + (dz == 0 ? HALF : half));
        }

        @Override protected AABB makeBoundingBox(Vec3 position) { return box(position); }
        @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
        @Override protected void readAdditionalSaveData(ValueInput input) {}
        @Override protected void addAdditionalSaveData(ValueOutput output) {}
        @Override public boolean shouldBeSaved() { return false; }
        @Override public boolean isPickable() { return getParent().isClosed() && !getParent().isRemoved(); }
        @Override public boolean canBeCollidedWith(@Nullable Entity other) { return isPickable() && !(other instanceof Globebearer); }
        @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return getParent().strike(level, source, amount); }
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return panes; }

    /** The panes are known to both sides by the numbers after its own, as those of the dragon are. */
    @Override
    public void setId(int id) {
        super.setId(id);
        if (panes != null) for (int k = 0; k < panes.length; k++) panes[k].setId(id + k + 1);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setId(packet.getId());
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        if (panes != null) for (Pane pane : panes) {
            pane.setPos(x, y, z);
            pane.setOldPosAndRot();
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SnowGlobe>("globe", 2, test -> test.setAndContinue(isShaken() ? STORM : isClosed() ? LAND : FLY)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

package dev.frostbound.wild.crystal;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** One straight piece of the Prism's light, from here to there. At first it is only a hint of itself. */
public class PrismRay extends Entity {
    private static final EntityDataAccessor<Vector3fc> TO = SynchedEntityData.defineId(PrismRay.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> TINT = SynchedEntityData.defineId(PrismRay.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HOT = SynchedEntityData.defineId(PrismRay.class, EntityDataSerializers.BOOLEAN);
    /** The light belongs to an attack of a few seconds. If nobody puts it out it goes out. */
    private static final int LONGEST = 120;

    public PrismRay(EntityType<? extends PrismRay> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(TO, new Vector3f());
        data.define(TINT, 0xFFFFFF);
        data.define(HOT, false);
    }

    void set(Vec3 from, Vec3 to, int tint) {
        setPos(from);
        entityData.set(TO, to.subtract(from).toVector3f());
        entityData.set(TINT, tint);
    }

    void end(Vec3 to) { entityData.set(TO, to.subtract(position()).toVector3f()); }

    void hot(boolean on) { entityData.set(HOT, on); }

    /** From its position. */
    public Vec3 to() { return new Vec3(entityData.get(TO)); }

    public int tint() { return entityData.get(TINT); }

    public boolean isHot() { return entityData.get(HOT); }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && tickCount > LONGEST) discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

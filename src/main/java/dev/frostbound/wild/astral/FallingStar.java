package dev.frostbound.wild.astral;

import net.minecraft.core.particles.ParticleTypes;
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

/** A very small one. It is where it will land from the beginning on; what one sees of it on its way down is drawn by the client. It breaks nothing, and nobody is hurt. */
public class FallingStar extends Entity {
    /** How long it is on its way, in ticks: as long as the fox looks up. */
    static final int FALL = 54;
    private static final EntityDataAccessor<Vector3fc> FROM = SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> SINCE = SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.BOOLEAN);
    private static final int LONGEST = 700, FADE = 30;

    private int age, faded;

    public FallingStar(EntityType<? extends FallingStar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(FROM, new Vector3f(0, 40, 0));
        data.define(SINCE, 0L);
        data.define(FADING, false);
    }

    /** @param from where in the sky it appears */
    void begin(Vec3 to, Vec3 from) {
        setPos(to);
        entityData.set(FROM, from.subtract(to).toVector3f());
        entityData.set(SINCE, level().getGameTime());
    }

    /** Seen from where it lands. */
    public Vec3 from() { return new Vec3(entityData.get(FROM)); }

    public int age() { return age; }

    boolean down() { return age >= FALL; }

    /** 0 as long as it shines, 1 when it is out. */
    public float faded(float partial) { return entityData.get(FADING) ? Math.min(1, (faded + partial) / FADE) : 0; }

    /** Nobody has come for it. */
    void fade() { entityData.set(FADING, true); }

    @Override
    public void tick() {
        super.tick();
        age = tickCount == 1 ? (int) Math.clamp(level().getGameTime() - entityData.get(SINCE), 0, LONGEST) : age + 1;
        if (entityData.get(FADING)) faded++;
        if (level() instanceof ServerLevel level) {
            if (age == FALL) {
                playSound(AstralLife.LAND_SOFT.get(), 1.2F, 1);
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 12, 0.12, 0.05, 0.12, 0.05);
            }
            if (age > LONGEST || faded > FADE) discard();
        } else if (down() && !entityData.get(FADING) && random.nextInt(14) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX() + random.nextGaussian() * 0.12, getY() + 0.15, getZ() + random.nextGaussian() * 0.12, 0, 0.012, 0);
        }
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 160 * 160; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

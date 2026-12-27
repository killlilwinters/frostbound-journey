package dev.frostbound.wild.observatory;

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

/** The one they are watching. It stands among the marmots, where nobody sees anything; the client draws it far out in the sky, in the direction in which all their heads are turned. */
public class WatchedStar extends Entity {
    /** What misc.gaze does with the heads (tools/mobs/wild/astral_observatory_peaks.py): found after so many ticks, gone after so many more; from where to where, and how high. */
    static final int FIRST = 10, WAY = 150, SET = FIRST + WAY;
    private static final float FROM = -48, TO = 48, LOW = 28, HIGH = 48;
    private static final int GOES_OUT = 16, LONGEST = 260;
    private static final EntityDataAccessor<Long> SINCE = SynchedEntityData.defineId(WatchedStar.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> OUT = SynchedEntityData.defineId(WatchedStar.class, EntityDataSerializers.BOOLEAN);

    private int age, out;

    public WatchedStar(EntityType<? extends WatchedStar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(SINCE, 0L);
        data.define(OUT, false);
    }

    void begin(Vec3 at, float yaw) {
        snapTo(at.x, at.y, at.z, yaw, 0);
        entityData.set(SINCE, level().getGameTime());
    }

    void goOut() { entityData.set(OUT, true); }

    boolean isOut() { return entityData.get(OUT); }

    /** Where it stands in the sky, seen from anywhere: it is far enough away. */
    public Vec3 direction(float partial) {
        float u = Math.clamp((age + partial - FIRST) / WAY, 0, 1);
        return Vec3.directionFromRotation(-LOW - (HIGH - LOW) * (float) Math.sin(Math.PI * u), getYRot() + FROM + (TO - FROM) * u);
    }

    /** It comes out slowly, and it goes out like a lamp: a little brighter once more, and then nothing. */
    public float shine(float partial) {
        if (!isOut()) return Math.min(1, (age + partial) / 14);
        float t = (out + partial) / GOES_OUT;
        return t < 0.35F ? 1 + t * 1.4F : Math.max(0, 1.5F * (1 - (t - 0.35F) / 0.4F));
    }

    @Override
    public void tick() {
        super.tick();
        age = tickCount == 1 ? (int) Math.clamp(level().getGameTime() - entityData.get(SINCE), 0, LONGEST) : age + 1;
        if (isOut()) out++;
        if (!level().isClientSide() && (out > GOES_OUT || age > LONGEST)) discard();
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96 * 96; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

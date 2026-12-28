package dev.frostbound.wild.praline;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The clock that a {@link TheStranger} carries in his mind. It is there for as long as his duel lasts, so that one can see the bell coming as well as hear it. Nobody can touch it, and it is never saved. */
public class StrangerNoon extends Entity implements GeoEntity {
    static final int COME = 0, BEAT = 10, STUCK = 20, NOON = 30, GO = 40;
    /** For so long it comes out of the ground, twelve rings out, and it sinks again. */
    private static final int COMES = 30, RINGS = 30, SINKS = 24;
    private static final EntityDataAccessor<Integer> SHOWN = SynchedEntityData.defineId(StrangerNoon.class, EntityDataSerializers.INT);
    private static final RawAnimation[] MOVES = new RawAnimation[GO + TheStranger.BEATS + 1];

    static {
        MOVES[COME] = RawAnimation.begin().thenPlayAndHold("misc.come");
        MOVES[NOON] = RawAnimation.begin().thenPlayAndHold("misc.noon");
        for (int k = 0; k <= TheStranger.BEATS; k++) {
            MOVES[BEAT + k] = RawAnimation.begin().thenPlayAndHold("misc.beat_" + k);
            MOVES[STUCK + k] = RawAnimation.begin().thenLoop("misc.stuck_" + k);
            MOVES[GO + k] = RawAnimation.begin().thenPlayAndHold("misc.go_" + k);
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TheStranger whose;
    private boolean goes;
    private int struck, sinks;

    public StrangerNoon(EntityType<? extends StrangerNoon> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param to whom it has to be legible for */
    StrangerNoon(ServerLevel level, TheStranger whose, Vec3 at, Vec3 to) {
        this(PralineLife.NOON.get(), level);
        this.whose = whose;
        setPos(at);
        setYRot((float) (Mth.atan2(to.z - at.z, to.x - at.x) * Mth.RAD_TO_DEG) - 90);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(SHOWN, COME); }

    void show(int what) {
        if (what == NOON) struck = tickCount;
        entityData.set(SHOWN, what);
    }

    int shown() { return entityData.get(SHOWN); }

    /** Whatever it is doing it finishes first, and then it sinks into the ground with its hands where they are. */
    void goes() { goes = true; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        if (tickCount == 1) playSound(PralineLife.RISE.get(), 1.2F, 1);
        if (!goes) {
            if (whose == null || !whose.isAlive() || whose.noon() != this) goes();
            return;
        }
        int shows = shown();
        if (shows >= GO) {
            if (++sinks > SINKS) discard();
        } else if (tickCount >= COMES && (shows != NOON || tickCount - struck >= RINGS)) show(GO + (shows == NOON ? TheStranger.BEATS : shows % 10));
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<StrangerNoon>("noon", 0, test -> {
            int k = shown();
            return test.setAndContinue(k < 0 || k >= MOVES.length || MOVES[k] == null ? MOVES[COME] : MOVES[k]);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

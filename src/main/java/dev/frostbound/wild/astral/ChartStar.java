package dev.frostbound.wild.astral;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** One of the five that the Starless has hung round somebody ({@link Constellation}), and the line from it to the next one. It is only ice: strike it hard enough and it is out. */
public class ChartStar extends Entity implements GeoEntity {
    enum Line { OPEN, DRAWN, WHOLE, SHUT }

    private static final EntityDataAccessor<Vector3fc> NEXT = SynchedEntityData.defineId(ChartStar.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> LINE = SynchedEntityData.defineId(ChartStar.class, EntityDataSerializers.INT);
    private static final RawAnimation OPEN = RawAnimation.begin().thenLoop("misc.idle"), DRAWN = RawAnimation.begin().thenPlayAndHold("misc.join"), WHOLE = RawAnimation.begin().thenLoop("misc.joined"), SHUT = RawAnimation.begin().thenPlayAndHold("misc.shut");
    private static final float TOUGH = 8;
    private static final int LONGEST = 260;
    /** How long one still sees the finished picture, in ticks: as long as misc.shut. */
    static final int SHUTS = 14;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Constellation of;
    private float left = TOUGH;
    private int shut;

    public ChartStar(EntityType<? extends ChartStar> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(NEXT, new Vector3f(0, 0, 4));
        data.define(LINE, 0);
    }

    void belongs(Constellation of) { this.of = of; }

    /** The middle of the star; the entity stands a little below it. */
    Vec3 heart() { return position().add(0, 0.375, 0); }

    void next(Vec3 next) {
        entityData.set(NEXT, next.toVector3f());
        setYRot((float) Math.toDegrees(Math.atan2(next.z, next.x)) - 90);
    }

    /** From here to the next one. */
    public Vec3 next() { return new Vec3(entityData.get(NEXT)); }

    void line(Line line) { entityData.set(LINE, line.ordinal()); }

    Line line() { return Line.values()[Math.clamp(entityData.get(LINE), 0, 3)]; }

    /** The picture is finished. It flares up once, and then there is nothing left of it. */
    void shut() { line(Line.SHUT); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        if (line() == Line.SHUT) {
            if (++shut >= SHUTS) discard();
        } else if (of == null || of.isOver() || tickCount > LONGEST) discard();
    }

    @Override public boolean isPickable() { return !isRemoved() && line() != Line.SHUT; }

    /** A good sword needs two blows, an arrow at full draw one or two, and a snowball does something as well. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || of == null || of.isOver() || source.getEntity() == null || source.getEntity() instanceof TheStarless) return false;
        left -= Math.max(2, amount);
        chips(level, left > 0 ? 6 : 22);
        playSound(left > 0 ? AstralLife.CRACK.get() : AstralLife.OUT.get(), 1.0F, 1);
        if (left <= 0) of.broken(level);
        return true;
    }

    void chips(ServerLevel level, int count) { level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + 0.35, getZ(), count, 0.15, 0.15, 0.15, 0.08); }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ChartStar>("line", 0, test -> test.setAndContinue(switch (line()) {
            case OPEN -> OPEN;
            case DRAWN -> DRAWN;
            case WHOLE -> WHOLE;
            case SHUT -> SHUT;
        })));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

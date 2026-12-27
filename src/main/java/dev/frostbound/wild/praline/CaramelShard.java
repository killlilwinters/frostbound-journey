package dev.frostbound.wild.praline;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.wild.Blows;
import java.util.Comparator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the {@link TheStranger} has at his belt instead of anything else: a splinter of caramel ice. It flies straight on until it meets somebody or something, and is gone after a second. */
public class CaramelShard extends Entity implements GeoEntity {
    private static final double FLIGHT = 1.3;
    private static final int LONGEST = 20;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TheStranger from;
    private Vec3 way = Vec3.ZERO;
    private double times;
    private boolean cold;

    public CaramelShard(EntityType<? extends CaramelShard> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    CaramelShard(ServerLevel level, TheStranger from, Vec3 at, Vec3 way, double times, boolean cold) {
        this(PralineLife.SHARD.get(), level);
        this.from = from;
        this.way = way;
        this.times = times;
        this.cold = cold;
        setPos(at);
        setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        setXRot((float) (-Math.asin(way.y) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (from == null || from.isRemoved() || tickCount > LONGEST) {
            discard();
            return;
        }
        Vec3 at = position(), to = at.add(way.scale(FLIGHT));
        BlockHitResult wall = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        LivingEntity first = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, end).inflate(0.5), e -> Blows.victim(from, e) && e.getBoundingBox().inflate(0.12).clip(at, end).isPresent()).stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
        setPos(first == null ? end : first.getBoundingBox().inflate(0.12).clip(at, end).orElse(end));
        if (first != null && Blows.strike(level, from, first, times, at, 0.6) && cold) {
            Blows.chill(first, 4, from);
            first.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), from);
        }
        if (first == null && wall.getType() == HitResult.Type.MISS) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STAINED_GLASS.brown().defaultBlockState()), getX(), getY(), getZ(), 14, 0.12, 0.12, 0.12, 0.08);
        playSound(PralineLife.HIT.get(), 1, 1);
        discard();
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

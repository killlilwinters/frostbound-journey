package dev.frostbound.citadel;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One step of a Permafrost Rupture: a glowing crack in the floor that, 1.2 seconds later, throws up a cluster of ice. */
public class IceFissure extends Entity implements GeoEntity {
    static final int WARNING = 24, STAY = 22;
    private static final float DAMAGE = 10.0F;
    private static final EntityDataAccessor<Boolean> RISEN = SynchedEntityData.defineId(IceFissure.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CRACK = RawAnimation.begin().thenPlayAndHold("misc.crack"), RISE = RawAnimation.begin().thenPlayAndHold("misc.rise");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable LivingEntity owner;
    private float damage = DAMAGE;
    private int age;

    public IceFissure(EntityType<? extends IceFissure> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Sends a crack racing over the floor from the king's scepter to {@code to} and a few blocks past it. */
    static void run(ServerLevel level, LivingEntity king, Vec3 from, Vec3 to) {
        run(level, king, from, to, DAMAGE);
    }

    public static void run(ServerLevel level, LivingEntity king, Vec3 from, Vec3 to, float damage) {
        Vec3 way = to.subtract(from).multiply(1.0, 0.0, 1.0);
        double length = Math.min(34.0, way.length() + 3.0);
        way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, king.getYRot()) : way.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        for (double d = 1.0; d <= length; d += 1.7) {
            double x = from.x + way.x * d + (king.getRandom().nextDouble() - 0.5) * 0.7, z = from.z + way.z * d + (king.getRandom().nextDouble() - 0.5) * 0.7;
            double y = floor(level, x, from.y + (to.y - from.y) * Math.min(1.0, d / Math.max(1.0, length - 3.0)), z);
            if (Double.isNaN(y)) continue;
            ServerTasks.schedule(1 + (int) (d * 0.5), () -> {
                if (!king.isAlive()) return;
                IceFissure crack = new IceFissure(CitadelModule.ICE_FISSURE.get(), level);
                crack.owner = king;
                crack.damage = damage;
                crack.snapTo(x, y, z, yaw + (king.getRandom().nextFloat() - 0.5F) * 40.0F, 0.0F);
                level.addFreshEntity(crack);
            });
        }
    }

    /** A single one that belongs to nobody. */
    public static void crack(ServerLevel level, Vec3 at, float yaw, float damage) {
        IceFissure crack = new IceFissure(CitadelModule.ICE_FISSURE.get(), level);
        crack.damage = damage;
        crack.snapTo(at.x, at.y, at.z, yaw, 0.0F);
        level.addFreshEntity(crack);
    }

    /** The top of the floor near this height, or NaN over a drop. */
    private static double floor(ServerLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 2; dy >= -9; dy--) {
            pos.set(x, y + dy, z);
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty() || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
            return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(RISEN, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (!entityData.get(RISEN) && getRandom().nextInt(4) == 0) {
                level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getY() + 0.1, getRandomZ(0.6), 0.0, 0.06, 0.0);
            }
            return;
        }
        age++;
        if (age == WARNING) erupt(level);
        if (age >= WARNING + STAY) discard();
    }

    private void erupt(ServerLevel level) {
        entityData.set(RISEN, true);
        playSound(MobSounds.ICE_SHATTER.get(), 0.7F, 0.8F + getRandom().nextFloat() * 0.4F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY() + 0.3, getZ(), 14, 0.4, 0.3, 0.4, 0.2);
        DamageSource source = owner == null ? damageSources().freeze() : damageSources().indirectMagic(this, owner);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0.4, 0.35))) {
            if (victim == owner || owner != null && (owner.isAlliedTo(victim) || !owner.canAttack(victim))) continue;
            if (victim.hurtServer(level, source, damage)) {
                victim.addDeltaMovement(new Vec3(0.0, 0.42, 0.0));
                victim.needsSync = true;
                ChilledEffect.apply(victim, 6, 1, owner);
            }
        }
    }

    // Fissures live for two seconds; a saved one simply goes.
    @Override protected void readAdditionalSaveData(ValueInput input) { age = WARNING + STAY; }
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<IceFissure>("loop", 0, test -> test.setAndContinue(entityData.get(RISEN) ? RISE : CRACK)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

package dev.frostbound.entity.mob;

import dev.frostbound.isle.IsleModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One of the crew of the ship that went down and did not stay there. They turn to fog and back, and the sea always gives them up again. */
public abstract class Spectre extends LegionMob {
    private static final EntityDataAccessor<Boolean> FOG = SynchedEntityData.defineId(Spectre.class, EntityDataSerializers.BOOLEAN);
    private int wet;

    protected Spectre(EntityType<? extends Spectre> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FOG, false);
    }

    /** Fog cannot be hit, and hits nobody. */
    public boolean isFog() { return entityData.get(FOG); }

    protected void fog(boolean now) { entityData.set(FOG, now); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isFog() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.6), getZ(), 5, 0.3, 0.5, 0.3, 0.02);
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 14 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.1), getZ(), 1, 0.3, 0.1, 0.3, 0.005);
        wet = isInWater() ? wet + 1 : 0;
        if (wet < 50) return;
        wet = 0;
        Vec3 back = hasHome() ? footing(level, Vec3.atBottomCenterOf(getHomePosition()), 0, 4) : null;
        if (back != null) drift(level, back);
    }

    /** Away as fog, and there again at the other place. */
    protected void drift(ServerLevel level, Vec3 to) {
        puff(level);
        teleportTo(to.x, to.y, to.z);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        puff(level);
        playSound(IsleModule.DASH.get(), 1.2F, 0.9F + getRandom().nextFloat() * 0.2F);
    }

    protected void puff(ServerLevel level) {
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.45), getZ(), 22, 0.35, 0.6, 0.35, 0.02);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 26, 0.45, 0.8, 0.45, 0.04);
    }

    /** A dry place to stand, as near as may be to {@code reach} blocks from a point, beginning in the direction {@code yaw} and then further and further to both sides. */
    protected @Nullable Vec3 footing(ServerLevel level, Vec3 round, float yaw, double reach) {
        for (int i = 0; i < 15; i++) {
            float turned = yaw + (i % 2 == 0 ? 1 : -1) * 24.0F * ((i + 1) / 2);
            double far = reach == 0 ? 0 : hasHome() && i > 8 ? reach * 0.6 : reach;
            double x = round.x - Mth.sin(turned * Mth.DEG_TO_RAD) * far, z = round.z + Mth.cos(turned * Mth.DEG_TO_RAD) * far;
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                BlockPos at = BlockPos.containing(x, round.y + dy, z);
                BlockState under = level.getBlockState(at.below());
                if (under.getCollisionShape(level, at.below()).isEmpty()) continue;
                double floor = at.getY() - 1 + under.getCollisionShape(level, at.below()).max(net.minecraft.core.Direction.Axis.Y);
                AABB room = getDimensions(getPose()).makeBoundingBox(x, floor + 0.01, z);
                if (level.noCollision(this, room) && !level.getFluidState(at).is(FluidTags.WATER)) return new Vec3(x, floor + 0.01, z);
            }
        }
        return null;
    }
}

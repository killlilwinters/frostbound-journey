package dev.frostbound.keeper;

import dev.frostbound.citadel.CitadelSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Eye of the Solstice in flight. It climbs, leans toward the one cathedral, and then falls back or bursts. Over the church itself it stands still and sinks. */
public class SolsticeEye extends Entity implements ItemSupplier {
    private static final int FLIGHT = 90;
    private static final double REACH = 14, CLIMB = 9;

    private @Nullable Vec3 target;
    private int life;
    private boolean whole;

    public SolsticeEye(EntityType<? extends SolsticeEye> type, Level level) {
        super(type, level);
    }

    /** Sends it off. It never flies all the way: it only shows the direction. */
    public void toward(Vec3 goal) {
        Vec3 way = goal.subtract(position());
        double far = way.horizontalDistance();
        target = far > REACH ? position().add(way.x / far * REACH, CLIMB, way.z / far * REACH) : new Vec3(goal.x, getY() + CLIMB * 0.4, goal.z);
        life = 0;
        whole = random.nextInt(5) > 0;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 next = position().add(getDeltaMovement());
        if (level() instanceof ServerLevel level) {
            if (target == null || ++life > FLIGHT) {
                end(level);
                return;
            }
            setDeltaMovement(steer(getDeltaMovement(), next, target));
        } else trail(next);
        setPos(next);
    }

    private static Vec3 steer(Vec3 old, Vec3 at, Vec3 target) {
        Vec3 flat = new Vec3(target.x - at.x, 0, target.z - at.z);
        double far = Math.max(flat.length(), 1e-4), speed = Mth.lerp(0.0028, old.horizontalDistance(), far), up = old.y;
        if (far < 1) {
            speed *= 0.8;
            up *= 0.8;
        }
        return flat.scale(speed / far).add(0, up + ((at.y - old.y < target.y ? 1 : -1) - up) * 0.015, 0);
    }

    /** A tail of light like that of a comet: cold blue at its end, gold where it is young. */
    private void trail(Vec3 at) {
        Vec3 way = getDeltaMovement();
        for (int i = 0; i < 4; i++) {
            double back = random.nextDouble() * 1.4, x = at.x - way.x * back, y = at.y + 0.2 - way.y * back, z = at.z - way.z * back, w = 0.10 + back * 0.12;
            level().addAlwaysVisibleParticle(i == 0 ? ParticleTypes.WAX_ON : i == 1 ? ParticleTypes.END_ROD : ParticleTypes.GLOW, true,
                x + random.nextGaussian() * w, y + random.nextGaussian() * w, z + random.nextGaussian() * w, -way.x * 0.05, 0.004, -way.z * 0.05);
        }
    }

    private void end(ServerLevel level) {
        if (whole) level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), getItem()));
        else {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 30, 0.1, 0.1, 0.1, 0.12);
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 24, 0.2, 0.2, 0.2, 0.08);
        }
        level.playSound(null, blockPosition(), whole ? SoundEvents.AMETHYST_BLOCK_CHIME : CitadelSounds.vanilla("block.glass.break"), getSoundSource(), 1.2F, whole ? 0.8F : 1.5F);
        discard();
    }

    @Override public ItemStack getItem() { return new ItemStack(KeeperModule.EYE.get()); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override public float getLightLevelDependentMagicValue() { return 1; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256 && (tickCount >= 2 || distance > 12);
    }
}

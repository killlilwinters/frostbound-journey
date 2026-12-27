package dev.frostbound.entity.vehicle;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.skill.TrailSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * A two-seat sled. It steers like a boat, but its element is snow: it races over snow and ice, crawls over bare ground
 * and will not float. Hitch it to a reindeer (or a friend) with a lead for a proper sleigh ride.
 */
public class Sled extends AbstractBoat implements GeoEntity {
    private static final float SNOW_GLIDE = 0.932F;
    private static final float ICE_GLIDE = 0.955F;
    private static final float BARE_GROUND = 0.55F;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public Sled(EntityType<? extends Sled> type, Level level) {
        super(type, level, () -> MobItems.SLED.get());
    }

    private boolean onSnow() {
        BlockPos at = blockPosition();
        return level().getBlockState(at).is(WinterGear.SNOWSHOE_SURFACES) || level().getBlockState(at.below()).is(WinterGear.SNOWSHOE_SURFACES);
    }

    @Override
    public float getGroundFriction() {
        float ground = super.getGroundFriction();
        if (ground > 0.9F) return TrailSkills.glide(this, ICE_GLIDE);
        if (onSnow() && (ground > 0.0F || onGround())) return TrailSkills.glide(this, SNOW_GLIDE);
        return ground > 0.0F ? BARE_GROUND : 0.0F;
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    public boolean canBoatInFluid(Holder<Fluid> fluid) {
        return false;
    }

    @Override
    protected double rideHeight(EntityDimensions dimensions) {
        return dimensions.height() * 0.52;
    }

    @Override
    protected @Nullable SoundEvent getPaddleSound() {
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        double dx = getX() - xo;
        double dz = getZ() - zo;
        double speed = Math.sqrt(dx * dx + dz * dz);
        if (speed < 0.12 || !onSnow()) return;
        if (level().isClientSide()) {
            for (int i = 0; i < Math.min(4, (int) (speed * 7)); i++) {
                level().addParticle(ParticleTypes.SNOWFLAKE, getX() - dx * 2 + (getRandom().nextDouble() - 0.5) * 1.1, getY() + 0.1,
                    getZ() - dz * 2 + (getRandom().nextDouble() - 0.5) * 1.1, -dx * 0.2, 0.08 + getRandom().nextDouble() * 0.08, -dz * 0.2);
            }
        } else if (tickCount % 9 == 0) {
            playSound(MobSounds.SLED_GLIDE.get(), (float) Math.min(0.5, speed * 0.6), 0.85F + (float) Math.min(0.4, speed * 0.4));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Sled>("loop", 0, test -> test.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}

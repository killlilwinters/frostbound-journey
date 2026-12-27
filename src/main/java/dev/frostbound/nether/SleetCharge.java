package dev.frostbound.nether;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.projectile.Bursts;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A Frost Ghast's concussive charge. It hits as hard as a ghast's fireball and throws people further, but it breaks no blocks: it coats
 * everything around it in snow. It can be batted back like a fireball (it is one, which is what a ghast checks).
 */
public class SleetCharge extends LargeFireball {
    private static final int SNOW_RADIUS = 3;
    private static final ExplosionDamageCalculator CONCUSSION = new SimpleExplosionDamageCalculator(false, true, Optional.of(1.8F), Optional.empty());

    public SleetCharge(EntityType<? extends SleetCharge> type, Level level) {
        super(type, level);
        setItem(NetherModule.FROST_CHARGE.toStack());
    }

    /** Leaves {@code from} in the direction of {@code aim}. */
    static SleetCharge launch(LivingEntity shooter, Vec3 from, Vec3 aim, double speed) {
        SleetCharge charge = new SleetCharge(NetherMobs.SLEET_CHARGE.get(), shooter.level());
        charge.setOwner(shooter);
        charge.snapTo(from.x, from.y, from.z, shooter.getYRot(), shooter.getXRot());
        charge.setDeltaMovement(aim.normalize().scale(speed));
        shooter.level().addFreshEntity(charge);
        return charge;
    }

    @Override
    protected void onHit(HitResult hit) {                                        // not LargeFireball's: that one explodes and burns
        if (!(level() instanceof ServerLevel level)) return;
        if (hit instanceof EntityHitResult entity) onHitEntity(entity);
        else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) onHitBlock(block);
        level.gameEvent(GameEvent.PROJECTILE_LAND, hit.getLocation(), GameEvent.Context.of(this));
        burst(level);
        discard();
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (getItem().is(Items.FIRE_CHARGE)) setItem(NetherModule.FROST_CHARGE.toStack());   // vanilla's default when nothing was saved
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel level) {
            DamageSource source = damageSources().mobProjectile(this, getOwner() instanceof LivingEntity shooter ? shooter : null);
            hit.getEntity().hurtServer(level, source, 6.0F);
        }
    }

    @Override
    public void killFromHeight() {
        discard();
    }

    private void burst(ServerLevel level) {
        Entity owner = getOwner();
        level.explode(this, damageSources().explosion(this, owner), CONCUSSION, getX(), getY(), getZ(), 1.0F, false, Level.ExplosionInteraction.NONE,
            ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_SMALL, WeightedList.of(), MobSounds.ICE_SHATTER);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY(), getZ(), 40, 1.1, 0.7, 1.1, 0.1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 60, 1.4, 1.0, 1.4, 0.12);
        level.playSound(null, blockPosition(), MobSounds.GROUND_SLAM.get(), SoundSource.HOSTILE, 1.0F, 1.4F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SNOW_RADIUS))) {
            if (near != owner && Bursts.reaches(this, near)) ChilledEffect.apply(near, 4, 0, owner);
        }
        if (EventHooks.canEntityGrief(level, owner)) coat(level, blockPosition());
    }

    /** One to three layers of snow on every ledge within reach, deepest in the middle. */
    private static void coat(ServerLevel level, BlockPos centre) {
        BlockState snow = Blocks.SNOW.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-SNOW_RADIUS, -SNOW_RADIUS, -SNOW_RADIUS), centre.offset(SNOW_RADIUS, 2, SNOW_RADIUS))) {
            double distance = Math.sqrt(pos.distSqr(centre));
            if (distance > SNOW_RADIUS + 0.4 || distance > 2 && level.getRandom().nextInt(4) == 0) continue;
            BlockState there = level.getBlockState(pos);
            int layers = distance < 1.6 ? 2 + level.getRandom().nextInt(2) : 1;
            if (there.isAir() && snow.canSurvive(level, pos)) level.setBlockAndUpdate(pos, snow.setValue(SnowLayerBlock.LAYERS, layers));
            else if (there.is(Blocks.SNOW) && there.getValue(SnowLayerBlock.LAYERS) < 5) {
                level.setBlockAndUpdate(pos, there.setValue(SnowLayerBlock.LAYERS, there.getValue(SnowLayerBlock.LAYERS) + 1));
            } else if (there.is(Blocks.FIRE)) level.removeBlock(pos, false);
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SNOWFLAKE;
    }
}

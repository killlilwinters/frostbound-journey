package dev.frostbound.entity.projectile;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

/** Snowball Grenade, a fair prize: a burst of snow that shoves everyone away, chills them and dusts the ground. */
public class SnowballGrenade extends ThrowableItemProjectile {
    private static final double RADIUS = 4.0;

    public SnowballGrenade(EntityType<? extends SnowballGrenade> type, Level level) {
        super(type, level);
    }

    public SnowballGrenade(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.SNOWBALL_GRENADE.get(), owner, level, stack);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 0.0, 0.0, 0.0);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        DamageSource source = damageSources().thrown(this, getOwner());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS))) {
            double dist = victim.distanceTo(this);
            if (dist > RADIUS || !Bursts.reaches(this, victim)) continue;
            float falloff = 1.0F - 0.6F * (float) (dist / RADIUS);
            victim.knockback(1.6 * falloff, getX() - victim.getX(), getZ() - victim.getZ(), source, 0.0F);
            if (victim == getOwner()) continue; // a snowball jump costs nothing
            victim.hurtServer(level, source, 3.0F * falloff);
            ChilledEffect.apply(victim, 4, 1, getOwner());
        }
        dustWithSnow(level, BlockPos.containing(getX(), getY() + 0.2, getZ()));
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), getX(), getY(), getZ(), 60, 0.6, 0.6, 0.6, 0.3);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 80, 1.2, 0.8, 1.2, 0.15);
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 20, 0.8, 0.5, 0.8, 0.05);
        playSound(SoundEvents.SNOW.breakSound().orElseThrow().value(), 2.0F, 0.6F);
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F, 0.7F);
        discard();
    }

    /** Drop a layer of snow on the ground around the burst, even when it went off at head height. */
    private static void dustWithSnow(ServerLevel level, BlockPos centre) {
        BlockState snow = Blocks.SNOW.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) continue;
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos pos = centre.offset(dx, dy, dz);
                    if (!level.getBlockState(pos).isAir() || !snow.canSurvive(level, pos)) continue;
                    level.setBlockAndUpdate(pos, snow);
                    break;
                }
            }
        }
    }

    @Override
    protected Item getDefaultItem() {
        return MobItems.SNOWBALL_GRENADE.get();
    }
}

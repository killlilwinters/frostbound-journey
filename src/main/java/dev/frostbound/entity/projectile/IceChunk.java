package dev.frostbound.entity.projectile;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;

/** A boulder-sized block of ice hurled by a Frost Brute. It bursts on impact and hurts everyone around it. */
public class IceChunk extends ThrowableItemProjectile {
    private static final float DAMAGE = 10.0F;
    private static final double RADIUS = 2.8;

    public IceChunk(EntityType<? extends IceChunk> type, Level level) {
        super(type, level);
    }

    public IceChunk(Level level, LivingEntity owner) {
        super(ModEntities.ICE_CHUNK.get(), owner, level, new ItemStack(Items.PACKED_ICE));
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(getOwner() != null && getOwner().isAlliedTo(target));
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        DamageSource source = damageSources().thrown(this, getOwner());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), this::canHitEntity)) {
            double dist = Math.max(0.0, victim.distanceTo(this) - victim.getBbWidth() / 2.0);
            if (dist > RADIUS || !Bursts.reaches(this, victim)) continue;
            float falloff = 1.0F - 0.6F * (float) (dist / RADIUS);
            if (victim.hurtServer(level, source, DAMAGE * falloff)) {
                victim.knockback(0.8 * falloff, getX() - victim.getX(), getZ() - victim.getZ(), source, DAMAGE);
                ChilledEffect.apply(victim, 5, 1, getOwner());
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
            getX(), getY(0.5), getZ(), 60, 0.6, 0.5, 0.6, 0.2);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 25, 0.8, 0.5, 0.8, 0.08);
        playSound(MobSounds.ICE_SHATTER.get(), 1.8F, 0.75F + getRandom().nextFloat() * 0.2F);
        FrostArrow.scatterShards(level, net.minecraft.core.BlockPos.containing(getX(), getY() + 0.2, getZ()));
        discard();
    }

    @Override
    protected Item getDefaultItem() {
        return Items.PACKED_ICE;
    }
}

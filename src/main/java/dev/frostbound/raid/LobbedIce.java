package dev.frostbound.raid;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.MobSounds;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.EventHooks;

/** What a {@link Lobber} throws. It hurts whoever it hits and takes one block out of a wooden wall, never more than that one. */
public class LobbedIce extends ThrowableItemProjectile {
    private static final float DAMAGE = 6.0F;

    public LobbedIce(EntityType<? extends LobbedIce> type, Level level) { super(type, level); }

    public LobbedIce(Level level, LivingEntity owner) { super(ModEntities.LOBBED_ICE.get(), owner, level, new ItemStack(Items.PACKED_ICE)); }

    @Override
    protected double getDefaultGravity() { return Lobber.GRAVITY; }

    @Override
    protected Item getDefaultItem() { return Items.PACKED_ICE; }

    @Override
    protected boolean canHitEntity(Entity target) { return super.canHitEntity(target) && !(getOwner() != null && getOwner().isAlliedTo(target)); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        var way = getDeltaMovement();                                                                             // it leaves a trail, and so one can see where it comes from
        for (int k = 0; k < 3; k++) level().addParticle(ParticleTypes.SNOWFLAKE, getX() - way.x * k / 3, getY() + 0.25 - way.y * k / 3, getZ() - way.z * k / 3,
            (random.nextDouble() - 0.5) * 0.04, 0.01, (random.nextDouble() - 0.5) * 0.04);
        if (tickCount % 2 == 0) level().addParticle(ParticleTypes.CLOUD, getX() - way.x, getY() + 0.2 - way.y, getZ() - way.z, 0, 0, 0);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof LivingEntity victim)) return;
        DamageSource source = damageSources().thrown(this, getOwner());
        if (!victim.hurtServer(level, source, DAMAGE)) return;
        victim.knockback(0.7, -getDeltaMovement().x, -getDeltaMovement().z, source, DAMAGE);
        ChilledEffect.apply(victim, 5, 0, getOwner());
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        BlockPos at = hit.getBlockPos();
        if (level() instanceof ServerLevel level && level.getBlockState(at).is(RaidModule.FRAGILE) && EventHooks.canEntityGrief(level, getOwner() == null ? this : getOwner())) level.destroyBlock(at, true, getOwner());
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY(0.5), getZ(), 24, 0.25, 0.25, 0.25, 0.12);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 10, 0.3, 0.3, 0.3, 0.05);
        playSound(MobSounds.ICE_SHATTER.get(), 1.2F, 1.1F + random.nextFloat() * 0.2F);
        discard();
    }
}

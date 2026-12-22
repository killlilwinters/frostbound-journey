package dev.frostbound.nether;

import dev.frostbound.effect.FlashFreezeEffect;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An Ice Blaze's shot: a fast ball of frost. A shield stops it; anything else it hits is flash-frozen. */
public class FlashBolt extends Fireball {
    private static final float DAMAGE = 4.0F;

    public FlashBolt(EntityType<? extends FlashBolt> type, Level level) {
        super(type, level);
        setItem(NetherModule.FROST_CHARGE.toStack());
    }

    public FlashBolt(IceBlaze blaze, Vec3 aim) {
        super(NetherMobs.FLASH_BOLT.get(), blaze, aim.normalize(), blaze.level());
        setItem(NetherModule.FROST_CHARGE.toStack());
        setPos(getX(), blaze.getY(0.5) + 0.5, getZ());
        setDeltaMovement(aim.normalize().scale(0.9));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (getItem().is(Items.FIRE_CHARGE)) setItem(NetherModule.FROST_CHARGE.toStack());   // vanilla's default when nothing was saved
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Entity victim = hit.getEntity();
        DamageSource source = damageSources().mobProjectile(this, getOwner() instanceof LivingEntity shooter ? shooter : null);
        if (victim.hurtServer(level, source, DAMAGE)) {
            if (victim instanceof LivingEntity living) FlashFreezeEffect.apply(living, getOwner());
            EnchantmentHelper.doPostAttackEffects(level, victim, source);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 12, 0.15, 0.15, 0.15, 0.08);
            discard();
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

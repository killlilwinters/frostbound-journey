package dev.frostbound.entity.projectile;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** The glowing quarrel of a Frost Repeater. Fast, flat, and it shatters on whatever it hits. */
public class FrostBolt extends AbstractArrow {
    public FrostBolt(EntityType<? extends FrostBolt> type, Level level) {
        super(type, level);
        setBaseDamage(1.7);
    }

    public FrostBolt(Level level, LivingEntity owner, ItemStack weapon) {
        super(ModEntities.FROST_BOLT.get(), owner, level, new ItemStack(Items.ARROW), weapon.isEmpty() ? null : weapon);
        setBaseDamage(1.7);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && !isInGround()) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.03;
    }

    @Override
    protected void doPostHurtEffects(LivingEntity victim) {
        super.doPostHurtEffects(victim);
        ChilledEffect.apply(victim, 4, 0, getOwner());
        victim.setInvulnerableTime(Math.min(victim.getInvulnerableTime(), 4)); // the whole burst can land
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 8, 0.1, 0.1, 0.1, 0.06);
            discard();
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}

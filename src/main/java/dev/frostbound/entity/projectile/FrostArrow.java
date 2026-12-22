package dev.frostbound.entity.projectile;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A freezing arrow: heavy slowness on a hit, and a patch of slippery frost shards wherever it lands. */
public class FrostArrow extends AbstractArrow {
    public FrostArrow(EntityType<? extends FrostArrow> type, Level level) {
        super(type, level);
    }

    public FrostArrow(Level level, LivingEntity owner, ItemStack weapon) {
        super(ModEntities.FROST_ARROW.get(), owner, level, new ItemStack(Items.ARROW), weapon.isEmpty() ? null : weapon);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && !isInGround() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 0.0, -0.02, 0.0);
        }
    }

    @Override
    protected void doPostHurtEffects(LivingEntity victim) {
        super.doPostHurtEffects(victim);
        ChilledEffect.apply(victim, 5, 2, getOwner());
        if (level() instanceof ServerLevel level) scatterShards(level, victim.blockPosition());
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) {
            BlockPos at = hit.getBlockPos().relative(hit.getDirection());
            scatterShards(level, hit.getDirection() == Direction.UP ? at : at.below());
            if (pickup != Pickup.ALLOWED) discard();
        }
    }

    /** Leave a short-lived patch of shards on open floor around the impact. */
    public static void scatterShards(ServerLevel level, BlockPos centre) {
        BlockState shards = MobItems.FROST_SHARDS.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, 0, -1), centre.offset(1, 0, 1))) {
            boolean corner = pos.getX() != centre.getX() && pos.getZ() != centre.getZ();
            if (corner && level.getRandom().nextInt(3) != 0) continue;
            if (level.getBlockState(pos).isAir() && shards.canSurvive(level, pos)) level.setBlockAndUpdate(pos, shards);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, centre.getX() + 0.5, centre.getY() + 0.2, centre.getZ() + 0.5, 12, 0.7, 0.1, 0.7, 0.03);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}

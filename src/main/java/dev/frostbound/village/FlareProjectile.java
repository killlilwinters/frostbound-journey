package dev.frostbound.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class FlareProjectile extends ThrowableItemProjectile {
    FlareProjectile(EntityType<? extends FlareProjectile> type, Level level) {
        super(type, level);
    }

    FlareProjectile(Level level, LivingEntity shooter, ItemStack ammo) {
        super(WinterVillagers.FLARE_ENTITY.get(), shooter, level, ammo);
        setGlowingTag(true);
    }

    @Override
    protected Item getDefaultItem() {
        return WinterVillagers.FLARE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && isAlive()) {
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 2, 0.04, 0.04, 0.04, 0.01);
            if (tickCount > 400) discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            BlockPos landing = hit instanceof BlockHitResult block
                    ? block.getBlockPos().relative(block.getDirection()) : blockPosition();
            FlareBurns.ignite(server, landing);
            discard();
        }
    }
}

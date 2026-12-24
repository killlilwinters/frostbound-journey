package dev.frostbound.sweet;

import dev.frostbound.registry.ModParticles;
import java.util.Optional;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A chest minecart with a heap of presents in it. Carts that stand coupled in a row leave each other alone, and one that rolls trails sparks. */
public class GiftMinecart extends MinecartChest {
    private static final double STILL = 1.0E-4;

    public GiftMinecart(EntityType<? extends GiftMinecart> type, Level level) {
        super(type, level);
    }

    @Override protected Item getDropItem() { return SweetItems.GIFT_MINECART.get(); }

    @Override public ItemStack getPickResult() { return new ItemStack(SweetItems.GIFT_MINECART.get()); }

    /** No two carts of a train are loaded alike. */
    @Override
    public BlockState getDefaultDisplayBlockState() {
        return SweetBlocks.PARCEL_PILE.get().defaultBlockState().setValue(ParcelPileBlock.PILE, Math.floorMod(getUUID().hashCode(), ParcelPileBlock.LOADS));
    }

    /** Whoever empties it sees that it is empty. */
    @Override
    public void stopOpen(ContainerUser user) {
        super.stopOpen(user);
        if (!level().isClientSide()) setCustomDisplayBlockState(isEmpty() ? Optional.of(SweetBlocks.PARCEL_PILE.get().defaultBlockState().setValue(ParcelPileBlock.PILE, ParcelPileBlock.LOADS)) : Optional.empty());
    }

    @Override
    public void push(Entity entity) {
        if (entity instanceof GiftMinecart other && getDeltaMovement().horizontalDistanceSqr() < STILL && other.getDeltaMovement().horizontalDistanceSqr() < STILL) return;
        super.push(entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() || random.nextInt(3) != 0) return;
        double dx = getX() - xo, dz = getZ() - zo;
        if (dx * dx + dz * dz > 0.0025) level().addParticle(ModParticles.GOLDEN_SPARK.get(), getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 0.9 + random.nextDouble() * 0.5, getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.01, 0);
    }
}

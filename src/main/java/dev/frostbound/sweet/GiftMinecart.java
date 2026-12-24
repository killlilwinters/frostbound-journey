package dev.frostbound.sweet;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModParticles;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A chest minecart with one big present in it. Carts that stand coupled in a row leave each other alone, and one that rolls trails sparks. */
public class GiftMinecart extends MinecartChest {
    private static final double STILL = 1.0E-4;

    public GiftMinecart(EntityType<? extends GiftMinecart> type, Level level) {
        super(type, level);
    }

    @Override protected Item getDropItem() { return SweetItems.GIFT_MINECART.get(); }

    @Override public ItemStack getPickResult() { return new ItemStack(SweetItems.GIFT_MINECART.get()); }

    /** The box that carries this number: red, green, blue, gold and so on. */
    static BlockState box(int number) {
        return List.of(ModBlocks.RED_GIFT_BLOCK, ModBlocks.GREEN_GIFT_BLOCK, ModBlocks.BLUE_GIFT_BLOCK, ModBlocks.GOLD_GIFT_BLOCK).get(Math.floorMod(number, 4)).get().defaultBlockState();
    }

    /** In a train the colours follow each other. */
    public GiftMinecart carry(int number) {
        setCustomDisplayBlockState(Optional.of(box(number)));
        return this;
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return box(getUUID().hashCode());
    }

    /** As deep in the cart as a furnace; a chest is less high than a whole block and stands on more. */
    @Override public int getDefaultDisplayOffset() { return 6; }

    /** Whoever empties it sees that it is empty. */
    @Override
    public void stopOpen(ContainerUser user) {
        super.stopOpen(user);
        if (level().isClientSide()) return;
        if (isEmpty()) setCustomDisplayBlockState(Optional.of(Blocks.AIR.defaultBlockState()));
        else if (getDisplayBlockState().isAir()) setCustomDisplayBlockState(Optional.empty());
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

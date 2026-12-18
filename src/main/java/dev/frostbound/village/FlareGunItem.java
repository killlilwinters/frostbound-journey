package dev.frostbound.village;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class FlareGunItem extends Item {
    FlareGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack ammo = findFlare(player);
        if (ammo.isEmpty()) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation(FlareProjectile::new, server, ammo, player, -5, 2.2F, 0.5F);
            server.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1, 0.75F);
            ammo.consume(1, player);
            ItemStack gun = player.getItemInHand(hand);
            player.getCooldowns().addCooldown(gun, 15);
            gun.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private static ItemStack findFlare(Player player) {
        if (player.hasInfiniteMaterials()) return new ItemStack(WinterVillagers.FLARE.get());
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(WinterVillagers.FLARE.get())) return stack;
        }
        return ItemStack.EMPTY;
    }
}

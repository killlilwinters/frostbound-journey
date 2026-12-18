package dev.frostbound.village;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class SparklerItem extends Item {
    // Damage zero is unlit. Ignition reserves the first point, leaving exactly 1,200 burning ticks.
    static final int DURABILITY = 60 * 20 + 1;

    SparklerItem(Properties properties) {
        super(properties.durability(DURABILITY));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isDamaged()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            stack.setDamageValue(1);
            server.playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.4F, 1.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!stack.isDamaged()) return;
        if (owner instanceof Player player && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)) {
            boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (slot == EquipmentSlot.MAINHAND);
            Vec3 side = Entity.calculateViewVector(0, player.getYRot() + (right ? 90 : -90));
            Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(0.75)).add(side.scale(0.34)).add(0, -0.15, 0);
            level.sendParticles(ParticleTypes.FIREWORK, tip.x, tip.y, tip.z, 2, 0.025, 0.025, 0.025, 0.045);
            if (stack.getDamageValue() % 12 == 1) {
                level.playSound(null, tip.x, tip.y, tip.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.18F, 1.8F);
            }
        }
        int damage = stack.getDamageValue() + 1;
        if (damage >= stack.getMaxDamage()) stack.shrink(1);
        else stack.setDamageValue(damage);
    }
}

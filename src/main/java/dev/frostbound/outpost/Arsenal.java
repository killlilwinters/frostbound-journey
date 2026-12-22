package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModItems;
import dev.frostbound.survival.WarmthManager;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Arsenal {
    private static final TagKey<EntityType<?>> ICE = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("ice_mobs"));
    private static DeferredItem<Item> blade;
    private static DeferredItem<ShieldItem> shield;
    private static DeferredItem<Piercer> crossbow;

    static void init(DeferredRegister.Items items) {
        blade = items.registerSimpleItem("hearthfire_blade", p -> p.sword(ToolMaterial.DIAMOND, 3, -2.4F).rarity(Rarity.EPIC));
        shield = items.registerItem("glacial_aegis", ShieldItem::new, p -> p.durability(780).rarity(Rarity.EPIC)
                .repairable(Items.DIAMOND).equippableUnswappable(EquipmentSlot.OFFHAND)
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.25F, 1,
                        List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)),
                        new BlocksAttacks.ItemDamageFunction(3, 1, 1), Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                        Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)))
                .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK));
        crossbow = items.registerItem("frost_piercing_crossbow", Piercer::new, p -> p.durability(680).rarity(Rarity.EPIC)
                .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).enchantable(1));
        ModItems.CREATIVE_ORDER.add(blade);
        ModItems.CREATIVE_ORDER.add(shield);
        ModItems.CREATIVE_ORDER.add(crossbow);
        for (String name : List.of("hearth", "pylons", "embers", "nova")) {
            ModItems.CREATIVE_ORDER.add(items.registerItem("tablet_" + name, p -> new Tablet(p, name), p -> p.rarity(Rarity.RARE)));
        }
        NeoForge.EVENT_BUS.addListener(Arsenal::damage);
        NeoForge.EVENT_BUS.addListener(Arsenal::insulate);
    }

    private static void damage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().typeHolder().is(ICE)) return;
        var source = event.getSource();
        boolean melee = source.getDirectEntity() instanceof LivingEntity attacker
                && source.getWeaponItem() != null && source.getWeaponItem().is(blade.get());
        boolean ranged = source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getWeaponItem() != null && arrow.getWeaponItem().is(crossbow.get());
        if (melee || ranged) event.setAmount(event.getAmount() + FrostboundConfig.SERVER.iceWeaponBonus.get().floatValue());
        if (melee) event.getEntity().igniteForSeconds(5);
    }

    private static void insulate(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getUseItem().is(shield.get())) {
            p.setTicksFrozen(Math.max(0, p.getTicksFrozen() - 3));
            if (p.tickCount % 20 == 0) WarmthManager.add(p, 0.8F);
        }
    }

    private static final class Piercer extends CrossbowItem {
        Piercer(Properties p) { super(p); }

        @Override protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
            ItemStack shot = weapon.copy();
            var piercing = level.registryAccess().getOrThrow(Enchantments.PIERCING);
            if (shot.getEnchantments().getLevel(piercing) < 2) shot.enchant(piercing, 2);
            return super.createProjectile(level, shooter, shot, ammo, crit);
        }
    }

    private static final class Tablet extends Item {
        private final String story;
        Tablet(Properties p, String title) {
            super(p);
            story = "lore.frostbound." + title;
        }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer reader) reader.sendSystemMessage(Component.translatable(story));
            return InteractionResult.SUCCESS;
        }
    }
}

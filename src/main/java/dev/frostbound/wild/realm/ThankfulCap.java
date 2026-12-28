package dev.frostbound.wild.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.MobItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** What a nutcracker who can move his hands again gives to whoever has freed them. Under it one cracks nuts oneself. */
final class ThankfulCap extends MobItems.HintItem {
    ThankfulCap(Properties properties) {
        super(properties.stacksTo(1).equippable(EquipmentSlot.HEAD)
            .attributes(ItemAttributeModifiers.builder().add(Attributes.ARMOR, new AttributeModifier(Frostbound.id("thankful_cap"), 2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD).build()), ChatFormatting.GRAY);
    }

    static boolean wornBy(LivingEntity one) { return one.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ThankfulCap; }
}

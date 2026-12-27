package dev.frostbound.tale;

import dev.frostbound.Frostbound;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** The great solstice crystals belong to a pickaxe with silk touch. Any other tool wears at them for a long time, and all it gets is splinters. */
final class CrystalCutting {
    static final TagKey<Block> CRYSTALS = TagKey.create(Registries.BLOCK, Frostbound.id("solstice_crystals"));

    private CrystalCutting() {}

    static void install(IEventBus bus) {
        bus.addListener(CrystalCutting::onDig);
        bus.addListener(CrystalCutting::onBreak);
    }

    static boolean cuts(Player player) {
        ItemStack tool = player.getMainHandItem();
        if (!tool.is(ItemTags.PICKAXES)) return false;
        if (Skills.has(player, WinterSkill.STEADY_HAND)) return true;
        var silk = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.SILK_TOUCH);
        return silk.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(silk.get(), tool) > 0;
    }

    private static void onDig(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(CRYSTALS) && !cuts(event.getEntity())) event.setNewSpeed(event.getNewSpeed() * 0.06F);
    }

    private static void onBreak(BreakBlockEvent event) {
        if (event.getState().is(CRYSTALS) && !event.getPlayer().isCreative() && !cuts(event.getPlayer())) {
            event.getPlayer().sendOverlayMessage(Component.translatable("block.frostbound.solstice_crystal.splintered"));
        }
    }
}

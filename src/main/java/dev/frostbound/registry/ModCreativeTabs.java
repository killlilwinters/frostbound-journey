package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Frostbound.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.frostbound"))
            .icon(() -> ModBlocks.RED_GIFT_BLOCK.get().asItem().getDefaultInstance())
            .displayItems((params, out) -> ModItems.CREATIVE_ORDER.forEach(i -> out.accept(i.get())))
            .build());

    private ModCreativeTabs() {}
}

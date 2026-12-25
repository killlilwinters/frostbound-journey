package dev.frostbound.village.client;

import dev.frostbound.Frostbound;
import dev.frostbound.village.WinterVillagers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class WinterVillagersClient {
    public WinterVillagersClient(IEventBus modBus) {
        var renderers = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(WinterVillagers.FLARE_ENTITY, ctx -> new ThrownItemRenderer<>(ctx, 1.0F, true));
        renderers.register(modBus);
        DusterCoat.init(modBus);
        LollipopLayer.init(modBus);
    }
}

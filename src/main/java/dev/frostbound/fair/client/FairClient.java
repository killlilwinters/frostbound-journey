package dev.frostbound.fair.client;

import dev.frostbound.Frostbound;
import dev.frostbound.fair.HolidayFair;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class FairClient {
    public FairClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(HolidayFair.SLOT_ENTITY, AuroraSlotRenderer::new);
        renderers.register(bus);
    }
}

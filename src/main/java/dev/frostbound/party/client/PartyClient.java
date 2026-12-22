package dev.frostbound.party.client;

import dev.frostbound.Frostbound;
import dev.frostbound.party.CountdownClockBlock;
import dev.frostbound.party.PartyModule;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class PartyClient {
    public PartyClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(PartyModule.CLOCK_ENTITY, CountdownClockRenderer::new);
        renderers.register(bus);
        CountdownClockBlock.screen = clock -> Minecraft.getInstance().gui.setScreen(new CountdownClockScreen(clock));
        SparklerGlow.init();
        PartyParticles.init(bus);
    }
}

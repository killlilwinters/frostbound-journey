package dev.frostbound.keeper.client;

import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import dev.frostbound.Frostbound;
import dev.frostbound.keeper.KeeperBlocks;
import net.neoforged.bus.api.IEventBus;

/** Client side of the cathedral: the light on its altar, and the creatures that have frozen round it. */
public final class KeeperClient {
    public static void init(IEventBus modBus, IEventBus gameBus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(KeeperBlocks.SHRINE, SparkRenderer::new);
        renderers.register(modBus);
        IceSkins.init(modBus, gameBus);
    }

    private KeeperClient() {}
}

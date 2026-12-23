package dev.frostbound.tale.client;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.tale.StarBlocks;
import dev.frostbound.tale.TaleItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** Client side of the fairy-tale biomes. */
public final class TaleClient {
    /** How far eyes with Frost-Sight see through any storm. */
    private static final float SIGHT = 160.0F;

    private TaleClient() {}

    public static void init(IEventBus modBus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(HarborBlocks.LIGHTHOUSE_LENS, LighthouseRenderer::new);
        renderers.registerRenderer(StarBlocks.TELESCOPE, ConstellationRenderer::new);
        renderers.register(modBus);
    }

    public static void install(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, TaleClient::onRenderFog);
    }

    /** After everybody else has thickened the fog. */
    private static void onRenderFog(ViewportEvent.RenderFog event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        if (event.getType() == FogType.WATER && TaleItems.carries(player, TaleItems.ABYSSAL_FROST_CHARM)) {
            var water = event.getFogData();
            water.environmentalEnd = Math.max(water.environmentalEnd, SIGHT * 0.75F);
            water.environmentalStart = Math.max(water.environmentalStart, 0.0F);
            return;
        }
        if (!player.hasEffect(ModEffects.FROST_SIGHT)) return;
        if (event.getType() != FogType.ATMOSPHERIC && event.getType() != FogType.NONE) return;
        var fog = event.getFogData();
        fog.environmentalEnd = Math.max(fog.environmentalEnd, SIGHT);
        fog.environmentalStart = Math.max(fog.environmentalStart, SIGHT * 0.5F);
    }
}

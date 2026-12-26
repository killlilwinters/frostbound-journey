package dev.frostbound.client;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeFogRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBlockStateWrapperCreatedEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import dev.frostbound.Frostbound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * The land beyond the drawn chunks, for players who have Distant Horizons. Shader packs do not darken far blocks that can be seen through when there is only sky behind them,
 * so by night our frozen woods would glow along the whole horizon. From that far away nobody looks through a tree of ice, so there it is as solid as any other.
 * And the far land has a fog of its own, which knows nothing of our blizzards: without a word from us the hills would shine right through the storm.
 * The mod does not need Distant Horizons, and without it nothing here is ever loaded.
 */
public final class FarLand {
    private FarLand() {}

    public static void install() {
        if (!ModList.get().isLoaded("distanthorizons")) return;
        try {
            Solid.bind();
        } catch (LinkageError | RuntimeException e) {
            Frostbound.LOGGER.warn("This Distant Horizons is not the one we know, so our ice may glow from far away", e);
        }
        try {
            Storm.bind();
        } catch (LinkageError | RuntimeException e) {
            Frostbound.LOGGER.warn("This Distant Horizons is not the one we know, so far hills may shine through a blizzard", e);
        }
    }

    private static final class Storm extends DhApiBeforeFogRenderEvent {
        private static void bind() { DhApi.events.bind(DhApiBeforeFogRenderEvent.class, new Storm()); }

        @Override
        public void beforeRender(DhApiCancelableEventParam<EventParam> event) {
            float storm = BlizzardClient.beyond();
            if (storm <= 0.0F) return;
            var fog = event.value.getFogRenderParam();
            fog.setFarFogMinThickness(Math.max(fog.getFarFogMinThickness(), storm));
            fog.setFarFogMaxThickness(Math.max(fog.getFarFogMaxThickness(), storm));
        }
    }

    private static final class Solid extends DhApiBlockStateWrapperCreatedEvent {
        private static void bind() { DhApi.events.bind(DhApiBlockStateWrapperCreatedEvent.class, new Solid()); }

        @Override
        public void blockStateWrapperCreated(DhApiEventParam<EventParam> event) {
            if (event.value.getBlockStateWrapper().getWrappedMcObject() instanceof BlockState state && solid(state)) event.value.setRenderPass(EDhApiTerrainRenderPass.OPAQUE);
        }

        private static boolean solid(BlockState state) {
            if (state.canOcclude() || !state.getFluidState().isEmpty() || state.getBlock().getFriction() < 0.9F) return false;      // ice is slippery; glass is not, and stays clear
            if (state.is(Blocks.ICE)) return ModList.get().isLoaded("iris");             // without shaders the frozen sea is fine as it is
            return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(Frostbound.MODID);
        }
    }
}

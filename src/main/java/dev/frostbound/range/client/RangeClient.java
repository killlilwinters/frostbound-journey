package dev.frostbound.range.client;

import dev.frostbound.Frostbound;
import dev.frostbound.range.CandyCaneArrow;
import dev.frostbound.range.RangeModule;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class RangeClient {
    public RangeClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(RangeModule.CANDY_CANE_ARROW_ENTITY, Arrow::new);
        renderers.register(bus);
    }

    private static final class Arrow extends ArrowRenderer<CandyCaneArrow, ArrowRenderState> {
        private static final Identifier TEXTURE = Frostbound.id("textures/entity/projectiles/candy_cane_arrow.png");

        Arrow(EntityRendererProvider.Context context) { super(context); }

        @Override protected Identifier getTextureLocation(ArrowRenderState state) { return TEXTURE; }

        @Override public ArrowRenderState createRenderState() { return new ArrowRenderState(); }
    }
}

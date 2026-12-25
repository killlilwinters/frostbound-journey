package dev.frostbound.entity.client;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers.Walker;
import dev.frostbound.gift.GiftModule;
import dev.frostbound.gift.GiftTier;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** The two presents that are alive, each in the paper it was wrapped in. */
final class PresentRenderers {
    private static final DataTicket<GiftTier> WRAP = DataTicket.create("frostbound_wrap", GiftTier.class);

    static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(GiftModule.GIFT_MIMIC, c -> new Present<>(c, GiftModule.GIFT_MIMIC.get(), 0.5F, 1.0F, true, m -> m.wrap()));
        renderers.registerRenderer(GiftModule.RUNAWAY_PARCEL, c -> new Present<>(c, GiftModule.RUNAWAY_PARCEL.get(), 0.35F, 0.8F, false, p -> p.wrap()));
        renderers.registerRenderer(GiftModule.TIN_SENTRY, net.minecraft.client.renderer.entity.ZombieRenderer::new);
    }

    private PresentRenderers() {}

    private static final class Present<T extends LivingEntity & GeoEntity, R extends LivingEntityRenderState & GeoRenderState> extends Walker<T, R> {
        private final Map<GiftTier, Identifier> papers = new EnumMap<>(GiftTier.class);
        private final Function<T, GiftTier> wrap;
        private final float size;

        Present(EntityRendererProvider.Context context, EntityType<? extends T> type, float shadow, float size, boolean glows, Function<T, GiftTier> wrap) {
            super(context, type, Gait.NONE, shadow, glows, false);
            this.wrap = wrap;
            this.size = size;
            String name = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            for (GiftTier tier : GiftTier.values()) papers.put(tier, Frostbound.id("textures/entity/" + name + "_" + tier.id + ".png"));
        }

        @Override
        public void addRenderData(T present, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(present, related, state, partialTick);
            state.addGeckolibData(WRAP, wrap.apply(present));
        }

        @Override
        public Identifier getTextureLocation(R state) {
            GiftTier tier = state.getGeckolibData(WRAP);
            return papers.get(tier == null ? GiftTier.RED : tier);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<R> pass, float width, float height) { super.scaleModelForRender(pass, width * size, height * size); }
    }
}

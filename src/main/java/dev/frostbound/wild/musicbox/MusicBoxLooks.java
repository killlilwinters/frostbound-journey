package dev.frostbound.wild.musicbox;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class MusicBoxLooks {
    private static final DataTicket<Boolean> CRICKET_BUSY = DataTicket.create("frostbound_fiddle_cricket_busy", Boolean.class), PRIMA_BUSY = DataTicket.create("frostbound_frozen_prima_busy", Boolean.class);

    private MusicBoxLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(MusicBoxLife.FIDDLE_CRICKET, CricketRenderer::new);
        renderers.registerRenderer(MusicBoxLife.FROZEN_PRIMA, PrimaRenderer::new);
    }

    /** It hops from place to place, off its long hind legs, with the fiddle on its back. */
    private static final class CricketRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<FiddleCricket, R> {
        CricketRenderer(EntityRendererProvider.Context context) { super(context, MusicBoxLife.FIDDLE_CRICKET.get(), Gait.NONE, 0.25F, false, false); }

        @Override
        public void addRenderData(FiddleCricket cricket, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(cricket, related, state, partialTick);
            state.addGeckolibData(CRICKET_BUSY, cricket.acts().busy() && !cricket.waits());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(CRICKET_BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float goes = Math.min(1, state.walkAnimationSpeed * 2), hop = Mth.abs(Mth.sin(state.walkAnimationPos * 0.8F)), up = hop * goes;
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + 3.2F * up));
            GeoRenderers.turn(bones, "body", 0.2F * goes, 0, 0);
            GeoRenderers.turn(bones, "head", -0.16F * goes, 0, 0);
            for (String side : new String[] {"r", "l"}) {
                GeoRenderers.turn(bones, "thigh_" + side, -0.5F * up, 0, 0);                                         // stretched in the air, folded on the ground
                GeoRenderers.turn(bones, "shin_" + side, 1.0F * up, 0, 0);
                GeoRenderers.turn(bones, "leg_" + side, 0.5F * up, 0, 0);
                GeoRenderers.turn(bones, "feeler_" + side, 0.35F * goes - 0.5F * up, 0, 0);
            }
        }
    }

    /** She has no legs to walk with: she slides on what she stands on, and trembles a little on it. */
    private static final class PrimaRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<FrozenPrima, R> {
        PrimaRenderer(EntityRendererProvider.Context context) { super(context, MusicBoxLife.FROZEN_PRIMA.get(), Gait.NONE, 0.5F, false, false); }

        @Override
        public void addRenderData(FrozenPrima prima, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(prima, related, state, partialTick);
            state.addGeckolibData(PRIMA_BUSY, prima.acts().busy() || !prima.isWound());
        }

        /** The ice at her foot is clear, and the tulle is thin. */
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(PRIMA_BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float goes = Math.min(1, state.walkAnimationSpeed * 2.5F), age = state.ageInTicks;
            GeoRenderers.turn(bones, "figure", -0.05F * goes, 0, Mth.sin(age * 1.9F) * 0.02F * goes);
            GeoRenderers.turn(bones, "key", 0, 0, Mth.sin(age * 1.3F) * 0.06F * goes);
        }
    }
}

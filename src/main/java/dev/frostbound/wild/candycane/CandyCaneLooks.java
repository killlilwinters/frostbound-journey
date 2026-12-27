package dev.frostbound.wild.candycane;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** How they are drawn. Only ever loaded on a client. */
public final class CandyCaneLooks {
    private CandyCaneLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CandyCaneLife.CANE_CRANE, CraneRenderer::new);
    }

    /** It lifts its feet out of the snow when it walks, and nods with every step. */
    private static final class CraneRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<CaneCrane, R> {
        CraneRenderer(EntityRendererProvider.Context context) { super(context, CandyCaneLife.CANE_CRANE.get(), Gait.NONE, 0.35F, false, false); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.8F, speed = Math.min(1, state.walkAnimationSpeed);
            for (int side = 0; side < 2; side++) {
                float phase = pos + side * Mth.PI;
                GeoRenderers.turn(bones, side == 0 ? "leg_r" : "leg_l", Mth.cos(phase) * 0.7F * speed, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "shin_r" : "shin_l", Math.max(0, Mth.sin(phase)) * 0.9F * speed, 0, 0);
            }
            GeoRenderers.turn(bones, "neck", Mth.sin(pos * 2) * 0.12F * speed, 0, 0);
        }
    }
}

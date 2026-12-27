package dev.frostbound.wild.coral;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.ItemInHandGeoLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class CoralLooks {
    private CoralLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CoralLife.CHANDELIER_JELLY, JellyRenderer::new);
        renderers.registerRenderer(CoralLife.THE_LURE, LureRenderer::new);
    }

    /** One can see through its bell, and it gives when somebody has jumped on it: down, up again too far, and down a little. */
    private static final class JellyRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<ChandelierJelly, R> {
        private static final DataTicket<Float> SQUASH = DataTicket.create("frostbound_jelly_squash", Float.class);

        JellyRenderer(EntityRendererProvider.Context context) { super(context, CoralLife.CHANDELIER_JELLY.get(), Gait.NONE, 0.3F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(ChandelierJelly jelly, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(jelly, related, state, partialTick);
            float t = jelly.sinceBounce + partialTick;
            state.addGeckolibData(SQUASH, t > 16 ? 0F : Mth.cos(t * 0.75F) * (float) Math.exp(-t * 0.22));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            Float squash = pass.renderState().getGeckolibData(SQUASH);
            if (squash != null && squash != 0) bones.ifPresent("root", b -> b.setScale(1 + 0.22F * squash, 1 - 0.36F * squash, 1 + 0.22F * squash));
        }
    }

    private static final class LureRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheLure, R> {
        LureRenderer(EntityRendererProvider.Context context) {
            super(context, CoralLife.THE_LURE.get(), Gait.NONE, 0, true, false);
            withRenderLayer(new Bait<>(context, this));
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** It does not turn its head: it is nearly all head. */
        @Override public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {}
    }

    /** The real thing, as it looks when somebody has dropped it, on the end of the thread. */
    private static final class Bait<R extends LivingEntityRenderState & GeoRenderState> extends ItemInHandGeoLayer<TheLure, Void, R> {
        Bait(EntityRendererProvider.Context context, GeoRenderer<TheLure, Void, R> renderer) { super(context, renderer, "bait", null); }

        @Override
        protected RenderData renderDataForHand(String bone, HumanoidArm arm, TheLure lure, R state) {
            return RenderData.item(bone, ItemDisplayContext.GROUND, RenderUtil.createRenderStateForItem(lure.bait(), itemModelResolver, ItemDisplayContext.GROUND, lure));
        }

        @Override
        protected void submitItemStackRender(PoseStack pose, GeoBone bone, ItemStackRenderState stack, ItemDisplayContext context, R state, SubmitNodeCollector tasks, int light) {
            pose.pushPose();
            pose.translate(0, -0.28F, 0);
            super.submitItemStackRender(pose, bone, stack, context, state, tasks, light);
            pose.popPose();
        }
    }
}

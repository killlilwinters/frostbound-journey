package dev.frostbound.wild.praline;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class PralineLooks {
    private PralineLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(PralineLife.JACKALOPE, HareRenderer::new);
        renderers.registerRenderer(PralineLife.THE_STRANGER, StrangerRenderer::new);
        renderers.registerRenderer(PralineLife.NOON, NoonRenderer::new);
        renderers.registerRenderer(PralineLife.SHARD, ShardRenderer::new);
    }

    /** It hops when it walks: both hind legs push at the same time, the body dips and rises, and the ears come after. */
    private static final class HareRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Jackalope, R> {
        HareRenderer(EntityRendererProvider.Context context) { super(context, PralineLife.JACKALOPE.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float speed = Math.min(1, state.walkAnimationSpeed * 1.4F), hop = state.walkAnimationPos * 0.75F, push = Mth.sin(hop), up = Math.max(0, push);
            for (String side : new String[] {"r", "l"}) {
                float late = side.equals("r") ? 0 : 0.35F;
                GeoRenderers.turn(bones, "leg_h" + side, Mth.cos(hop) * 0.8F * speed, 0, 0);
                GeoRenderers.turn(bones, "leg_f" + side, -Mth.cos(hop + late) * 0.7F * speed, 0, 0);
                GeoRenderers.turn(bones, "ear_" + side, up * 0.35F * speed, 0, 0);
            }
            GeoRenderers.turn(bones, "body", Mth.cos(hop) * 0.12F * speed, 0, 0);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + up * 2.4F * speed));
        }
    }

    /** One can see through what is under the coat. The coat swings against the step, and he hardly moves his arms. */
    private static final class StrangerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheStranger, R> {
        StrangerRenderer(EntityRendererProvider.Context context) { super(context, PralineLife.THE_STRANGER.get(), Gait.NONE, 0.5F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float speed = Math.min(1, state.walkAnimationSpeed), pos = state.walkAnimationPos * 0.6F, step = Mth.cos(pos);
            GeoRenderers.turn(bones, "leg_r", step * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "shin_r", Math.max(0, Mth.sin(pos)) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "shin_l", Math.max(0, -Mth.sin(pos)) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "coat_r", step * 0.3F * speed, 0, 0);
            GeoRenderers.turn(bones, "coat_l", -step * 0.3F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -step * 0.25F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", step * 0.25F * speed, 0, 0);
        }
    }

    private static final class NoonRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<StrangerNoon, R> {
        NoonRenderer(EntityRendererProvider.Context context) {
            super(context, PralineLife.NOON.get());
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
    }

    private static final class ShardRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<CaramelShard, R> {
        ShardRenderer(EntityRendererProvider.Context context) { super(context, PralineLife.SHARD.get()); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
    }
}

package dev.frostbound.wild.geyser;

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
public final class GeyserLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_springs_busy", Boolean.class);

    private GeyserLooks() {}

    /** A whole creature goes up or down a little, in pixels: whoever takes a long step is lower than somebody who stands. */
    private static void lift(BoneSnapshots bones, float pixels) { bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + pixels)); }

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(GeyserLife.GEYSER_OTTER, OtterRenderer::new);
        renderers.registerRenderer(GeyserLife.ENCRUSTER, EncrusterRenderer::new);
    }

    private static final class OtterRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<GeyserOtter, R> {
        OtterRenderer(EntityRendererProvider.Context context) { super(context, GeyserLife.GEYSER_OTTER.get(), Gait.NONE, 0.35F, false, false); }

        @Override
        public void addRenderData(GeyserOtter one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
        }

        /** It gallops, as they do on land: front feet, back feet, and the long back goes up in the middle and down again. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.5F, speed = Math.min(1, state.walkAnimationSpeed * 1.3F), arch = Mth.sin(pos) * speed;
            GeoRenderers.turn(bones, "leg_fr", Mth.cos(pos) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_fl", Mth.cos(pos - 0.5F) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_hr", -Mth.cos(pos - 0.2F) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_hl", -Mth.cos(pos - 0.7F) * 0.9F * speed, 0, 0);
            lift(bones, Math.max(0, arch) * 1.1F);
            GeoRenderers.turn(bones, "body", -0.12F * arch, 0, 0);
            GeoRenderers.turn(bones, "chest", 0.24F * arch, 0, 0);
            GeoRenderers.turn(bones, "head", -0.12F * arch, 0, 0);
            GeoRenderers.turn(bones, "tail", 0.2F * Mth.sin(pos - 0.9F) * speed, 0, 0);
            GeoRenderers.turn(bones, "tip", 0.24F * Mth.sin(pos - 1.5F) * speed, 0, 0);
        }
    }

    private static final class EncrusterRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Encruster, R> {
        EncrusterRenderer(EntityRendererProvider.Context context) { super(context, GeyserLife.ENCRUSTER.get(), Gait.NONE, 0.55F, true, false); }

        @Override
        public void addRenderData(Encruster one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** One leg does the walking and the other comes after; the whole load goes over to that side with every step. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.05F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), step = Mth.cos(pos);
            lift(bones, -Math.abs(step) * 0.8F * speed);
            GeoRenderers.turn(bones, "leg_r", step * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step * 0.55F * speed, 0, -0.06F * speed);
            GeoRenderers.turn(bones, "torso", 0.05F * speed, 0, -Mth.sin(pos) * 0.1F * speed);
            GeoRenderers.turn(bones, "arm_l", step * 0.25F * speed, 0, 0);
            GeoRenderers.turn(bones, "string", Mth.sin(pos - 0.8F) * 0.35F * speed, 0, Mth.cos(pos) * 0.15F * speed);
        }
    }
}

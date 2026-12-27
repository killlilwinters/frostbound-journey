package dev.frostbound.wild.observatory;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ObservatoryLooks {
    private static final DataTicket<Boolean> STILL = DataTicket.create("frostbound_observatory_still", Boolean.class), UNDER = DataTicket.create("frostbound_marmot_under", Boolean.class);
    private static final DataTicket<Float> ROLL = DataTicket.create("frostbound_orrery_roll", Float.class);

    private ObservatoryLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ObservatoryLife.STARGAZING_MARMOT, MarmotRenderer::new);
        renderers.registerRenderer(ObservatoryLife.THE_ORRERY, OrreryRenderer::new);
        renderers.registerRenderer(ObservatoryLife.WATCHED_STAR, StarRenderer::new);
    }

    /** Short legs and a good deal of marmot above them: it bounds along, and its behind comes after it. */
    private static final class MarmotRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<StargazingMarmot, R> {
        MarmotRenderer(EntityRendererProvider.Context context) { super(context, ObservatoryLife.STARGAZING_MARMOT.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void addRenderData(StargazingMarmot marmot, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(marmot, related, state, partialTick);
            state.addGeckolibData(STILL, marmot.acts().still());
            state.addGeckolibData(UNDER, marmot.acts().is(StargazingMarmot.UNDER) || marmot.acts().is(StargazingMarmot.DIVE) && marmot.acts().gone() > 11);
        }

        @Override protected float getShadowRadius(R state) { return Boolean.TRUE.equals(state.getGeckolibData(UNDER)) ? 0 : super.getShadowRadius(state); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(STILL))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.1F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), front = Mth.cos(pos) * speed, back = Mth.cos(pos - 1.6F) * speed;
            GeoRenderers.turn(bones, "arm_r", front * 0.8F, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos + 0.5F) * speed * 0.8F, 0, 0);
            GeoRenderers.turn(bones, "leg_hr", back * 0.5F, 0, 0);
            GeoRenderers.turn(bones, "leg_hl", Mth.cos(pos - 1.1F) * speed * 0.5F, 0, 0);
            GeoRenderers.turn(bones, "body", Mth.sin(pos) * 0.1F * speed, 0, 0);
            GeoRenderers.turn(bones, "tail", Mth.sin(pos - 0.8F) * 0.22F * speed, 0, 0);
        }
    }

    /** The big wheel rolls as far as it goes, and the hand points at whoever it has in mind. */
    private static final class OrreryRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheOrrery, R> {
        OrreryRenderer(EntityRendererProvider.Context context) { super(context, ObservatoryLife.THE_ORRERY.get(), Gait.NONE, 0.8F, false, false); }

        /** It has icicles. */
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TheOrrery orrery, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(orrery, related, state, partialTick);
            state.addGeckolibData(ROLL, Mth.lerp(partialTick, orrery.rollBefore, orrery.roll));
            state.addGeckolibData(STILL, orrery.acts().still());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float roll = state.getGeckolibData(ROLL);
            if (roll != null) GeoRenderers.turn(bones, "wheel", roll % Mth.TWO_PI, 0, 0);
            if (!Boolean.TRUE.equals(state.getGeckolibData(STILL))) GeoRenderers.turn(bones, "pointer", 0, state.yRot * Mth.DEG_TO_RAD, 0);
        }
    }

    private static final class StarState extends EntityRenderState {
        Vec3 direction = Vec3.ZERO;
        float shine;
    }

    /** One star more in the sky, where all the noses are pointing. A little brighter than the others; and then there is one less. */
    private static final class StarRenderer extends EntityRenderer<WatchedStar, StarState> {
        private static final Identifier PICTURE = Frostbound.id("textures/entity/falling_star.png");
        private static final float FAR = 90, SIZE = 1.5F;

        StarRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public StarState createRenderState() { return new StarState(); }
        @Override protected boolean affectedByCulling(WatchedStar star) { return false; }

        @Override
        public void extractRenderState(WatchedStar star, StarState state, float partialTick) {
            super.extractRenderState(star, state, partialTick);
            state.direction = star.direction(partialTick);
            state.shine = star.shine(partialTick);
        }

        @Override
        public void submit(StarState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            if (state.shine <= 0) return;
            Vec3 at = camera.pos.subtract(state.x, state.y, state.z).add(state.direction.scale(FAR));
            float size = SIZE * (0.7F + 0.3F * state.shine) * (1 + 0.06F * Mth.sin(state.ageInTicks * 0.4F));
            int light = ARGB.color((int) (255 * Math.min(1, state.shine)), 0xFFFFFF);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.rotate(camera.orientation);
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(PICTURE), (p, out) -> {
                corner(p, out, light, -size, -size, 0, 1);
                corner(p, out, light, size, -size, 1, 1);
                corner(p, out, light, size, size, 1, 0);
                corner(p, out, light, -size, size, 0, 0);
            });
            pose.popPose();
        }

        private static void corner(PoseStack.Pose at, VertexConsumer out, int color, float x, float y, float u, float v) {
            out.addVertex(at, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }
}

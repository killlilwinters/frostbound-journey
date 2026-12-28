package dev.frostbound.wild.crystal;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
public final class CrystalLooks {
    private static final DataTicket<Integer> KIND = DataTicket.create("frostbound_tortoise_kind", Integer.class), LETTER = DataTicket.create("frostbound_prism_letter", Integer.class);

    private CrystalLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CrystalLife.GEODE_TORTOISE, TortoiseRenderer::new);
        renderers.registerRenderer(CrystalLife.PRISM, PrismRenderer::new);
        renderers.registerRenderer(CrystalLife.PRISM_FACET, FacetRenderer::new);
        renderers.registerRenderer(CrystalLife.PRISM_RAY, RayRenderer::new);
    }

    /** One leg after the other, and the whole stone rocks with it. */
    private static final class TortoiseRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<GeodeTortoise, R> {
        TortoiseRenderer(EntityRendererProvider.Context context) { super(context, CrystalLife.GEODE_TORTOISE.get(), Gait.NONE, 0.55F, true, false); }

        @Override
        public void addRenderData(GeodeTortoise tortoise, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(tortoise, related, state, partialTick);
            state.addGeckolibData(KIND, tortoise.kind().ordinal());
        }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer kind = state.getGeckolibData(KIND);
            return Frostbound.id("textures/entity/geode_tortoise_" + Kind.of(kind == null ? 0 : kind).file() + ".png");
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 2, speed = Math.min(1, state.walkAnimationSpeed * 3.5F);
            String[] legs = {"leg_hr", "leg_fr", "leg_hl", "leg_fl"};
            for (int k = 0; k < 4; k++) {
                float step = pos - k * Mth.HALF_PI, up = Math.max(0, Mth.sin(step)) * 0.9F * speed;
                GeoRenderers.turn(bones, legs[k], Mth.cos(step) * 0.62F * speed, 0, 0);
                bones.ifPresent(legs[k], b -> b.setTranslateY(b.getTranslateY() + up));
            }
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.05F * speed);
            GeoRenderers.turn(bones, "neck", Mth.sin(pos * 2) * 0.08F * speed, 0, 0);
        }
    }

    private static final class PrismRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Prism, R> {
        PrismRenderer(EntityRendererProvider.Context context) { super(context, CrystalLife.PRISM.get(), Gait.NONE, 0.35F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0; }

        /** What hangs from it stays behind when it flies. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            float drift = Math.min(1, pass.renderState().walkAnimationSpeed);
            GeoRenderers.turn(bones, "body", 0.22F * drift, 0, 0);
            for (int k = 0; k < 3; k++) GeoRenderers.turn(bones, "tail_" + k, 0.16F * drift, 0, 0);
        }
    }

    private static final class FacetRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<PrismFacet, R> {
        FacetRenderer(EntityRendererProvider.Context context) { super(context, CrystalLife.PRISM_FACET.get()); }

        @Override public void addRenderData(PrismFacet facet, @Nullable Void related, R state, float partialTick) { state.addGeckolibData(LETTER, facet.letter()); }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer letter = state.getGeckolibData(LETTER);
            return Frostbound.id("textures/entity/prism_facet_" + "abc".charAt(letter == null ? 0 : Math.floorMod(letter, 3)) + ".png");
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }

        @Override protected float calculateYRot(PrismFacet facet, float yHeadRot, float partialTick) { return facet.getYRot(partialTick); }
    }

    private static final class RayState extends EntityRenderState {
        Vec3 to = Vec3.ZERO;
        int tint;
        boolean hot;
    }

    /** As a hint a thread of light that trembles; when it burns, a hard white core in a coat of its color. The picture is the beam of the game's own beacon. */
    private static final class RayRenderer extends EntityRenderer<PrismRay, RayState> {
        private static final Identifier LIGHT = Identifier.withDefaultNamespace("textures/entity/beacon/beacon_beam.png");

        RayRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public RayState createRenderState() { return new RayState(); }

        /** One end of it may be in sight when the other is not. */
        @Override protected boolean affectedByCulling(PrismRay ray) { return false; }

        @Override
        public void extractRenderState(PrismRay ray, RayState state, float partialTick) {
            super.extractRenderState(ray, state, partialTick);
            state.to = ray.to();
            state.tint = ray.tint();
            state.hot = ray.isHot();
        }

        @Override
        public void submit(RayState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            float length = (float) state.to.length();
            if (length < 0.05F) return;
            float beat = 0.5F + 0.5F * Mth.sin(state.ageInTicks * 0.9F), flow = -state.ageInTicks * (state.hot ? 0.16F : 0.03F);
            pose.pushPose();
            pose.rotate(Axis.YP, (float) Math.atan2(state.to.x, state.to.z));
            pose.rotate(Axis.XP, (float) Math.acos(Math.clamp(state.to.y / length, -1.0, 1.0)));
            if (state.hot) {
                nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(LIGHT, false), (at, out) -> shaft(at, out, ARGB.opaque(ARGB.srgbLerp(0.6F, state.tint, 0xFFFFFF)), 0.045F, length, flow));
                nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(LIGHT, true), (at, out) -> shaft(at, out, ARGB.color(96 + (int) (36 * beat), state.tint), 0.12F + 0.02F * beat, length, flow * 0.5F));
            } else nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(LIGHT, true), (at, out) -> shaft(at, out, ARGB.color(60 + (int) (60 * beat), state.tint), 0.022F, length, flow));
            pose.popPose();
        }

        private static void shaft(PoseStack.Pose at, VertexConsumer out, int color, float r, float length, float flow) {
            float[][] corners = {{-r, -r}, {-r, r}, {r, r}, {r, -r}};
            for (int i = 0; i < 4; i++) {
                float[] a = corners[i], b = corners[(i + 1) % 4];
                vertex(at, out, color, a[0], length, a[1], 1, length * 0.5F + flow);
                vertex(at, out, color, a[0], 0, a[1], 1, flow);
                vertex(at, out, color, b[0], 0, b[1], 0, flow);
                vertex(at, out, color, b[0], length, b[1], 0, length * 0.5F + flow);
            }
        }

        private static void vertex(PoseStack.Pose at, VertexConsumer out, int color, float x, float y, float z, float u, float v) {
            out.addVertex(at, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }
}

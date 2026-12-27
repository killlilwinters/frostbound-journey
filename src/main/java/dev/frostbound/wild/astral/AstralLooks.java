package dev.frostbound.wild.astral;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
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
public final class AstralLooks {
    private static final DataTicket<Boolean> STILL = DataTicket.create("frostbound_astral_still", Boolean.class);
    private static final DataTicket<Float> LONG = DataTicket.create("frostbound_chart_line", Float.class), SLOPE = DataTicket.create("frostbound_chart_slope", Float.class);

    private AstralLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(AstralLife.COMET_FOX, FoxRenderer::new);
        renderers.registerRenderer(AstralLife.THE_STARLESS, StarlessRenderer::new);
        renderers.registerRenderer(AstralLife.CHART_STAR, ChartRenderer::new);
        renderers.registerRenderer(AstralLife.FALLING_STAR, StarRenderer::new);
    }

    /** It trots, and the tail comes after it, a little later at every joint. */
    private static final class FoxRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<CometFox, R> {
        FoxRenderer(EntityRendererProvider.Context context) { super(context, AstralLife.COMET_FOX.get(), Gait.NONE, 0.35F, true, false); }

        @Override
        public void addRenderData(CometFox fox, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(fox, related, state, partialTick);
            state.addGeckolibData(STILL, fox.acts().still());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(STILL))) return;                                          // what it does then it does with everything it has
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 0.9F, speed = Math.min(1, state.walkAnimationSpeed * 1.3F), swing = Mth.cos(pos) * 0.75F * speed;
            GeoRenderers.turn(bones, "leg_fr", swing, 0, 0);
            GeoRenderers.turn(bones, "leg_hl", swing, 0, 0);
            GeoRenderers.turn(bones, "leg_fl", -swing, 0, 0);
            GeoRenderers.turn(bones, "leg_hr", -swing, 0, 0);
            GeoRenderers.turn(bones, "body", Mth.sin(pos * 2) * 0.03F * speed, 0, 0);
            String[] tail = {"tail", "tail_1", "tail_2"};
            for (int k = 0; k < 3; k++) GeoRenderers.turn(bones, tail[k], (0.08F + Mth.sin(pos * 2 - 0.9F * (k + 1)) * 0.1F) * speed, Mth.sin(pos - 0.8F * (k + 1)) * 0.14F * speed, 0);
        }
    }

    private static final class StarlessRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheStarless, R> {
        StarlessRenderer(EntityRendererProvider.Context context) { super(context, AstralLife.THE_STARLESS.get(), Gait.NONE, 0.45F, false, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** Small steps, stiff in the knees, as over ice. The sheet on its back follows late. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.62F, speed = Math.min(1, state.walkAnimationSpeed);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.25F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.35F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", 0.05F * speed, 0, Mth.sin(pos) * 0.04F * speed);
            GeoRenderers.turn(bones, "hem", Mth.sin(pos * 2) * 0.05F * speed, 0, 0);
            GeoRenderers.turn(bones, "page", (0.16F + Mth.sin(pos * 2 - 0.8F) * 0.09F) * speed, 0, Mth.sin(pos - 0.8F) * 0.07F * speed);
        }
    }

    /** The line in the model is four blocks long and level. Here it gets as long and as steep as it has to be. */
    private static final class ChartRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ChartStar, R> {
        ChartRenderer(EntityRendererProvider.Context context) {
            super(context, AstralLife.CHART_STAR.get());
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** The star may be behind one's back and its line not. */
        @Override protected boolean affectedByCulling(ChartStar star) { return false; }

        @Override
        public void addRenderData(ChartStar star, @Nullable Void related, R state, float partialTick) {
            Vec3 next = star.next();
            state.addGeckolibData(LONG, (float) next.length());
            state.addGeckolibData(SLOPE, (float) Math.atan2(next.y, next.horizontalDistance()));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            Float far = pass.renderState().getGeckolibData(LONG), slope = pass.renderState().getGeckolibData(SLOPE);
            if (far == null || slope == null) return;
            GeoRenderers.turn(bones, "aim", -slope, 0, 0);
            bones.ifPresent("aim", b -> b.setScale(1, 1, far / 4));
        }

        @Override protected float calculateYRot(ChartStar star, float yHeadRot, float partialTick) { return star.getYRot(partialTick); }
    }

    private static final class StarState extends EntityRenderState {
        Vec3 from = Vec3.ZERO;
        float age, faded;
    }

    /** A point of light with a long thin tail across the sky. It is small, it is pale, and when it is down it lies there and glimmers. */
    private static final class StarRenderer extends EntityRenderer<FallingStar, StarState> {
        private static final Identifier PICTURE = Frostbound.id("textures/entity/falling_star.png");
        private static final int PIECES = 14;
        private static final float TAIL = 0.34F;
        private static final int PALE = 0xF3E9C6;

        StarRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public StarState createRenderState() { return new StarState(); }

        /** It is where it will land, but one sees it long before that. */
        @Override protected boolean affectedByCulling(FallingStar star) { return false; }

        @Override
        public void extractRenderState(FallingStar star, StarState state, float partialTick) {
            super.extractRenderState(star, state, partialTick);
            state.from = star.from();
            state.age = star.age() + partialTick;
            state.faded = star.faded(partialTick);
        }

        @Override
        public void submit(StarState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            float t = Math.min(1, state.age / FallingStar.FALL), shine = 1 - state.faded;
            Vec3 eye = camera.pos.subtract(state.x, state.y, state.z), head = state.from.scale(1 - t).add(0, 0.12, 0);
            float after = Math.max(0, 1 - (state.age - FallingStar.FALL) / 12), first = Math.max(0, t - TAIL * Math.min(1, state.age / 10));      // the tail burns out after the star is down
            if (after > 0) nodes.submitCustomGeometry(pose, RenderTypes.lightning(), (at, out) -> {
                Vec3 along = state.from.normalize();
                for (int k = 0; k < PIECES; k++) {
                    float a = (float) k / PIECES, b = (k + 1F) / PIECES;
                    Vec3 p = state.from.scale(1 - Mth.lerp(a, t, first)).add(0, 0.12, 0), q = state.from.scale(1 - Mth.lerp(b, t, first)).add(0, 0.12, 0);
                    ribbon(at, out, p, q, eye, along, 1 - a, 1 - b, after);
                }
            });
            float far = (float) head.distanceTo(eye), size = t < 1 ? 0.22F + far * 0.011F : 0.2F + 0.03F * Mth.sin(state.ageInTicks * 0.25F);     // not smaller than one can see
            pose.pushPose();
            pose.translate(head.x, head.y, head.z);
            pose.rotate(camera.orientation);
            int light = ARGB.color((int) (255 * shine), 0xFFFFFF);
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(PICTURE), (at, out) -> {
                corner(at, out, light, -size, -size, 0, 1);
                corner(at, out, light, size, -size, 1, 1);
                corner(at, out, light, size, size, 1, 0);
                corner(at, out, light, -size, size, 0, 0);
            });
            pose.popPose();
        }

        /** Turned toward whoever looks, thinner and fainter toward the end. */
        private static void ribbon(PoseStack.Pose at, VertexConsumer out, Vec3 p, Vec3 q, Vec3 eye, Vec3 along, float a, float b, float shine) {
            Vec3 wide = along.cross(eye.subtract(p)).normalize();
            double wp = (0.05 + p.distanceTo(eye) * 0.0028) * a, wq = (0.05 + q.distanceTo(eye) * 0.0028) * b;
            int cp = ARGB.color((int) (120 * a * a * shine), PALE), cq = ARGB.color((int) (120 * b * b * shine), PALE);
            spot(at, out, p.add(wide.scale(wp)), cp);
            spot(at, out, q.add(wide.scale(wq)), cq);
            spot(at, out, q.subtract(wide.scale(wq)), cq);
            spot(at, out, p.subtract(wide.scale(wp)), cp);
            spot(at, out, p.subtract(wide.scale(wp)), cp);                                                          // and the other side of it
            spot(at, out, q.subtract(wide.scale(wq)), cq);
            spot(at, out, q.add(wide.scale(wq)), cq);
            spot(at, out, p.add(wide.scale(wp)), cp);
        }

        private static void spot(PoseStack.Pose at, VertexConsumer out, Vec3 p, int color) { out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(color); }

        private static void corner(PoseStack.Pose at, VertexConsumer out, int color, float x, float y, float u, float v) {
            out.addVertex(at, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }
}

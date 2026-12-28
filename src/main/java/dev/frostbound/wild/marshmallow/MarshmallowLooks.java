package dev.frostbound.wild.marshmallow;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.List;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class MarshmallowLooks {
    private MarshmallowLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(MarshmallowLife.MALLOW_BEAR, BearRenderer::new);
        renderers.registerRenderer(MarshmallowLife.TALL_TALE, TaleRenderer::new);
        renderers.registerRenderer(MarshmallowLife.LONG_ARMS, ArmsRenderer::new);
    }

    /** Its stick is there only while it needs it. */
    private static final class BearRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<MallowBear, R> {
        private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_mallow_bear_busy", Boolean.class);

        private static final String[] FEET = {"leg_hr", "leg_fr", "leg_hl", "leg_fl"};

        BearRenderer(EntityRendererProvider.Context context) { super(context, MarshmallowLife.MALLOW_BEAR.get(), Gait.NONE, 0.8F, true, false); }

        @Override
        public void addRenderData(MallowBear bear, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(bear, related, state, partialTick);
            state.addGeckolibData(BUSY, bear.acts().busy());
        }

        @Override
        public void extractRenderState(MallowBear bear, R state, float partialTick) {
            super.extractRenderState(bear, state, partialTick);
            if (bear.acts().busy()) state.xRot = state.yRot = state.walkAnimationSpeed = 0;
            else state.walkAnimationSpeed *= 0.6F;                                                                 // it does not lift its feet more than it has to
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            boolean busy = Boolean.TRUE.equals(pass.renderState().getGeckolibData(BUSY));
            GeoRenderers.show(bones, "stick", busy);
            if (busy) return;
            // as bears walk: hind foot, forefoot, the other hind foot, the other forefoot, and all that weight goes over from side to side
            float pos = pass.renderState().walkAnimationPos * 0.95F, speed = Math.min(1, pass.renderState().walkAnimationSpeed);
            for (int k = 0; k < FEET.length; k++) GeoRenderers.turn(bones, FEET[k], Mth.cos(pos - k * Mth.HALF_PI) * 2.4F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.07F * speed);
            GeoRenderers.turn(bones, "head", 0, 0, -Mth.sin(pos) * 0.05F * speed);
        }
    }

    /** Its pieces come out of one another, as far as its size says. */
    private static final class TaleRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TallTale, R> {
        private static final DataTicket<Float> SIZE = DataTicket.create("frostbound_tall_tale_size", Float.class);
        private static final DataTicket<Boolean> DRAGS = DataTicket.create("frostbound_tall_tale_drags", Boolean.class);
        /** As in the model: TELLINGS, STEP and DRAG in tools/mobs/wild/marshmallow_snowdrifts.py. */
        private static final int TELLINGS = 7;
        private static final float STEP = 7.5F, DRAG = 52 * Mth.DEG_TO_RAD;

        TaleRenderer(EntityRendererProvider.Context context) { super(context, MarshmallowLife.TALL_TALE.get(), Gait.NONE, 0.4F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TallTale tale, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(tale, related, state, partialTick);
            state.addGeckolibData(SIZE, Mth.lerp(partialTick, tale.shownBefore, tale.shown));
            state.addGeckolibData(DRAGS, !tale.acts().busy());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float size = state.getGeckolibData(SIZE);
            float s = size == null ? 0 : size, pos = state.walkAnimationPos * 0.5F, speed = Math.min(1, state.walkAnimationSpeed * 1.6F);
            for (int k = 1; k < TELLINGS; k++) {
                bones.ifPresent("told_" + k, b -> b.setTranslateY(b.getTranslateY() + STEP * s));
                GeoRenderers.turn(bones, "told_" + k, 0.05F * speed * (1 - 0.5F * s), 0, Mth.sin(pos - 0.6F * k) * 0.07F * speed);
                for (String side : SIDES) bones.ifPresent("arm_" + side + k, b -> b.setTranslateY(b.getTranslateY() - STEP * s));
            }
            float up = -DRAG * (Boolean.TRUE.equals(state.getGeckolibData(DRAGS)) ? Math.min(1, s * 2) : 1);
            for (String side : SIDES) GeoRenderers.turn(bones, "arm_" + side, up + (up > -DRAG * 0.99F ? 0.1F * Mth.sin(pos + (side.equals("r") ? 0 : 2)) * speed : 0.12F * speed), 0, 0);
        }
    }

    private static final String[] SIDES = {"r", "l"};

    private static final class ArmsState extends EntityRenderState {
        /** Both arms: where each point of them lies, seen from the beginning; null where there is nothing to lie on. */
        final Vec3[][] arms = new Vec3[2][0];
        float length, burnt;
        int color;
    }

    /** A shadow on the ground with hands to it. It bends over every edge. */
    private static final class ArmsRenderer extends EntityRenderer<LongArms, ArmsState> {
        private static final Identifier TEXTURE = Frostbound.id("textures/entity/long_arms.png");
        private static final double APART = 0.42, OVER = 0.02;
        private static final float HAND = 0.85F, HALF_ARM = 0.2F, HALF_HAND = 0.42F;

        ArmsRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public ArmsState createRenderState() { return new ArmsState(); }

        @Override protected boolean affectedByCulling(LongArms arms) { return false; }                               // it is twelve blocks long and has the size of its first one

        @Override
        public void extractRenderState(LongArms arms, ArmsState state, float partialTick) {
            super.extractRenderState(arms, state, partialTick);
            List<Vec3> points = arms.points();
            int n = points.size();
            state.length = Math.min((float) arms.length(), Mth.lerp(partialTick, arms.before, (float) arms.length()));
            float gone = arms.state() == LongArms.BURNS ? Math.min(1, (arms.burnt() + partialTick) / 14) : 0;
            state.color = ARGB.color((int) (235 * (1 - gone)), 255, (int) (255 - 90 * Math.min(1, gone * 3)), (int) (255 - 170 * Math.min(1, gone * 3)));
            Vec3 from = arms.position();
            for (int side = 0; side < 2; side++) {
                Vec3[] line = new Vec3[n];
                for (int k = 0; k < n; k++) {
                    Vec3 p = points.get(k), along = points.get(Math.min(n - 1, k + 1)).subtract(points.get(Math.max(0, k - 1))).multiply(1, 0, 1).normalize();
                    double off = (side == 0 ? -APART : APART) + 0.05 * Math.sin(k * 0.23 + side * 2), x = p.x - along.z * off, z = p.z + along.x * off, y = LongArms.ground(arms.level(), x, p.y, z);
                    line[k] = Double.isNaN(y) ? null : new Vec3(x - from.x, y - from.y + OVER, z - from.z);
                }
                state.arms[side] = line;
            }
        }

        @Override
        public void submit(ArmsState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            if (state.length < 0.15F) return;
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (at, out) -> {
                for (int side = 0; side < 2; side++) {
                    float wrist = Math.max(0, state.length - HAND);
                    strip(at, out, state, state.arms[side], 0, wrist, HALF_ARM, false, side == 1);
                    strip(at, out, state, state.arms[side], wrist, state.length, HALF_HAND, true, side == 1);
                }
            });
        }

        private static void strip(PoseStack.Pose at, VertexConsumer out, ArmsState state, Vec3[] line, float from, float to, float half, boolean hand, boolean mirror) {
            float step = (float) LongArms.STEP;
            for (float d = from; d < to - 1.0E-3F; ) {
                int k = (int) (d / step + 1.0E-3F);
                float end = Math.min(to, (k + 1) * step);
                if (k + 1 >= line.length) return;
                Vec3 a = line[k], b = line[k + 1];
                if (a != null && b != null) {
                    float t0 = d / step - k, t1 = end / step - k, edge = a.y == b.y ? 2 : edge(state, a, b);
                    Vec3 along = new Vec3(b.x - a.x, 0, b.z - a.z).normalize(), across = new Vec3(-along.z, 0, along.x).scale(half);
                    float v = hand ? 0.5F + 0.5F * (d - from) / HAND : (k % 10) * 0.05F, w = hand ? 0.5F + 0.5F * (end - from) / HAND : v + 0.05F * (t1 - t0), m = Mth.lerp(Math.clamp((edge - t0) / (t1 - t0), 0, 1), v, w);
                    if (t0 < edge) quad(at, out, state, on(a, b, t0, a.y), on(a, b, Math.min(t1, edge), a.y), across, v, m, mirror);
                    if (t0 <= edge && edge <= t1) quad(at, out, state, on(a, b, edge, a.y), on(a, b, edge, b.y), across, Math.max(0, m - 0.03F), m, mirror);
                    if (t1 > edge) quad(at, out, state, on(a, b, Math.max(t0, edge), b.y), on(a, b, t1, b.y), across, m, w, mirror);
                }
                d = end;
            }
        }

        private static Vec3 on(Vec3 a, Vec3 b, float t, double y) { return new Vec3(Mth.lerp(t, a.x, b.x), y, Mth.lerp(t, a.z, b.z)); }

        /** Where between two points the ground goes up or down: at the side of a block, and a hair before it on the lower side, or else the shadow would be inside. */
        private static float edge(ArmsState state, Vec3 a, Vec3 b) {
            double x = crosses(state.x + a.x, state.x + b.x), z = crosses(state.z + a.z, state.z + b.z), t = Math.min(x, z);
            return (float) Math.clamp((t > 1 ? 0.5 : t) + (b.y > a.y ? -0.2 : 0.2), 0, 1);
        }

        private static double crosses(double from, double to) {
            int a = Mth.floor(from), b = Mth.floor(to);
            return a == b ? 2 : (Math.max(a, b) - from) / (to - from);
        }

        private static void quad(PoseStack.Pose at, VertexConsumer out, ArmsState state, Vec3 p, Vec3 q, Vec3 across, float v, float w, boolean mirror) {
            float left = mirror ? 1 : 0, right = 1 - left;
            vertex(at, out, state, p.subtract(across), left, v);
            vertex(at, out, state, p.add(across), right, v);
            vertex(at, out, state, q.add(across), right, w);
            vertex(at, out, state, q.subtract(across), left, w);
        }

        private static void vertex(PoseStack.Pose at, VertexConsumer out, ArmsState state, Vec3 p, float u, float v) {
            out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(state.color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(at, 0, 1, 0);
        }
    }
}

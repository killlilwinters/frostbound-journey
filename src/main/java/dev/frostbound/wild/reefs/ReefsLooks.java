package dev.frostbound.wild.reefs;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ReefsLooks {
    private static final RenderType SHADE = RenderTypes.entityTranslucent(Frostbound.id("textures/misc/thunderray_shadow.png"));

    private ReefsLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ReefsLife.CLOUD_SHEEP, SheepRenderer::new);
        renderers.registerRenderer(ReefsLife.THUNDERRAY, RayRenderer::new);
    }

    private static final class SheepRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<CloudSheep, R> {
        private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_cloud_sheep_busy", Boolean.class);

        SheepRenderer(EntityRendererProvider.Context context) { super(context, ReefsLife.CLOUD_SHEEP.get(), Gait.QUADRUPED, 0.5F, false, false); }

        @Override
        public void addRenderData(CloudSheep sheep, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(sheep, related, state, partialTick);
            state.addGeckolibData(BUSY, sheep.acts().busy());
        }

        /** Its legs only walk when they are on something. */
        @Override public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) { if (!Boolean.TRUE.equals(pass.renderState().getGeckolibData(BUSY))) super.adjustModelBonesForRender(pass, bones); }
    }

    /** One corner of a piece of shadow. */
    private record Spot(float x, float y, float z, float u, float v) {}

    private static final class RayRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Thunderray, R> {
        private static final DataTicket<Float> PITCH = DataTicket.create("frostbound_thunderray_pitch", Float.class), DARK = DataTicket.create("frostbound_thunderray_dark", Float.class);
        private static final DataTicket<Integer> LIGHT = DataTicket.create("frostbound_thunderray_light", Integer.class);
        @SuppressWarnings("unchecked")
        private static final DataTicket<List<Spot>> SHADOW = (DataTicket<List<Spot>>) (DataTicket<?>) DataTicket.create("frostbound_thunderray_shadow", List.class);
        /** The picture is 80 pixels wide, and it is where its fourth of them, counted from its nose, is. */
        private static final float SIZE = 80 / 16F, AHEAD = 34 / 80F;

        RayRenderer(EntityRendererProvider.Context context) { super(context, ReefsLife.THUNDERRAY.get(), Gait.NONE, 0, true, false); }

        @Override protected boolean affectedByCulling(Thunderray ray) { return false; }                             // its shadow may be in sight when it is not

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void extractRenderState(Thunderray ray, R state, float partialTick) {
            super.extractRenderState(ray, state, partialTick);
            state.addGeckolibData(PITCH, ray.acts().is(Thunderray.BREACH) || ray.acts().is(Thunderray.LASH) ? 0 : ray.getXRot(partialTick));
            Vec3 at = ray.getPosition(partialTick);
            List<Spot> spots = shadow(ray, at, Mth.rotLerp(partialTick, ray.yBodyRotO, ray.yBodyRot));
            state.addGeckolibData(SHADOW, spots);
            float dark = ray.acts().is(Thunderray.SHADOW) ? Math.min(1, 0.55F + ray.acts().gone() / 60F) : ray.acts().is(Thunderray.RAIN) ? 1 : 0.55F;
            state.addGeckolibData(DARK, dark);
            BlockPos above = spots.isEmpty() ? ray.blockPosition() : BlockPos.containing(at.x + spots.getFirst().x, at.y + spots.getFirst().y + 0.5, at.z + spots.getFirst().z);
            int light = LightCoordsUtil.getLightCoords(ray.level(), above);
            state.addGeckolibData(LIGHT, light);
            if (ray.level().getBlockState(ray.blockPosition()).isSolidRender()) state.lightCoords = light;                    // it is dark in a block, but not in a cloud
        }

        private static List<Spot> shadow(Thunderray ray, Vec3 at, float yaw) {
            int size = 2 * ReefsShade.WIDE + 1;
            if (ray.ground.length != size * size) return List.of();
            List<Spot> out = new ArrayList<>();
            float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
            for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) {
                float top = ray.ground[x * size + z];
                if (Float.isNaN(top)) continue;
                double x0 = ray.groundX + x - at.x, z0 = ray.groundZ + z - at.z;
                Spot[] four = new Spot[4];
                float low = 9, high = -9, left = 9, right = -9;
                for (int k = 0; k < 4; k++) {
                    float px = (float) (x0 + (k == 1 || k == 2 ? 1 : 0)), pz = (float) (z0 + (k >= 2 ? 1 : 0));
                    float forward = -sin * px + cos * pz, side = cos * px + sin * pz;                                  // its nose is at the top of the picture
                    float u = 0.5F - side / SIZE, v = AHEAD - forward / SIZE;
                    four[k] = new Spot(px, (float) (top - at.y) + 0.02F, pz, u, v);
                    left = Math.min(left, u);
                    right = Math.max(right, u);
                    low = Math.min(low, v);
                    high = Math.max(high, v);
                }
                if (right <= 0 || left >= 1 || high <= 0 || low >= 1) continue;
                cut(out, four);
            }
            return out;
        }

        /** The picture ends at its edges, and must not begin again there: in quarters, and what lies outside is left out. */
        private static void cut(List<Spot> out, Spot[] four) {
            int n = 4;
            for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) {
                Spot[] part = {at(four, a / (float) n, b / (float) n), at(four, (a + 1) / (float) n, b / (float) n), at(four, (a + 1) / (float) n, (b + 1) / (float) n), at(four, a / (float) n, (b + 1) / (float) n)};
                boolean in = true;
                for (Spot s : part) in &= s.u >= 0 && s.u <= 1 && s.v >= 0 && s.v <= 1;
                if (in) out.addAll(List.of(part));
            }
        }

        private static Spot at(Spot[] four, float x, float z) {
            Spot o = four[0], a = four[1], b = four[3];
            return new Spot(Mth.lerp(x, o.x, a.x), o.y, Mth.lerp(z, o.z, b.z), o.u + (a.u - o.u) * x + (b.u - o.u) * z, o.v + (a.v - o.v) * x + (b.v - o.v) * z);
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            List<Spot> spots = state.getGeckolibData(SHADOW);
            if (spots == null || spots.isEmpty()) return;
            int alpha = Math.round(255 * (state.getGeckolibData(DARK) instanceof Float f ? f : 0.55F)), light = state.getGeckolibData(LIGHT) instanceof Integer n ? n : LightCoordsUtil.FULL_BRIGHT;
            nodes.submitCustomGeometry(pose, SHADE, (at, out) -> { for (int k = spots.size() - 1; k >= 0; k--) vertex(at, out, spots.get(k), alpha << 24 | 0xFFFFFF, light); });
        }

        private static void vertex(PoseStack.Pose at, VertexConsumer out, Spot s, int color, int light) {
            out.addVertex(at, s.x, s.y, s.z).setColor(color).setUv(s.u, s.v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 1, 0);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            if (pass.renderState().getGeckolibData(PITCH) instanceof Float pitch) GeoRenderers.turn(bones, "root", pitch * Mth.DEG_TO_RAD, 0, 0);
        }
    }
}

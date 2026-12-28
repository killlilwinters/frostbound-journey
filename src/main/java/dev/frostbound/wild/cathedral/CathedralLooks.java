package dev.frostbound.wild.cathedral;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.entity.client.GeoRenderers;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class CathedralLooks {
    private static final DataTicket<Boolean> HANGS = DataTicket.create("frostbound_moth_hangs", Boolean.class), FALLEN = DataTicket.create("frostbound_spout_fallen", Boolean.class), STILL = DataTicket.create("frostbound_spout_still", Boolean.class);
    /** Where the jet begins and ends, seen from the feet of the one who spits it, and how thick it is; none if there is none. */
    private static final DataTicket<Vec3> MOUTH = DataTicket.create("frostbound_spout_mouth", Vec3.class), END = DataTicket.create("frostbound_spout_end", Vec3.class);
    private static final DataTicket<Float> THICK = DataTicket.create("frostbound_spout_thick", Float.class);

    private CathedralLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CathedralLife.ROSE_WINDOW_MOTH, MothRenderer::new);
        renderers.registerRenderer(CathedralLife.DOWNSPOUT, SpoutRenderer::new);
    }

    /** Its wings are glass. While the light comes through them they shine a little by themselves. */
    private static final class MothRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<RoseWindowMoth, R> {
        private static final int LIGHT = 13;

        MothRenderer(EntityRendererProvider.Context context) { super(context, CathedralLife.ROSE_WINDOW_MOTH.get(), Gait.NONE, 0.3F, false, false); }

        @Override protected AABB getBoundingBoxForCulling(RoseWindowMoth moth, float partialTick) { return super.getBoundingBoxForCulling(moth, partialTick).inflate(1); }

        @Override
        public void addRenderData(RoseWindowMoth moth, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(moth, related, state, partialTick);
            state.addGeckolibData(HANGS, moth.hangs());
        }

        @Override
        public void extractRenderState(RoseWindowMoth moth, R state, float partialTick) {
            super.extractRenderState(moth, state, partialTick);
            for (var shine : RoseWindowMoth.SHINE) if (moth.acts().is(shine)) {
                float gone = moth.acts().gone() + partialTick, much = Math.clamp(Math.min(gone / 12, (138 - gone) / 14), 0, 1);
                state.lightCoords = LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, Math.round(LIGHT * much));
            }
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) { if (!Boolean.TRUE.equals(pass.renderState().getGeckolibData(HANGS))) super.adjustModelBonesForRender(pass, bones); }
    }

    private static final class SpoutRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Downspout, R> {
        private static final Identifier WATER = Identifier.withDefaultNamespace("textures/block/ice.png");
        private static final int PIECES = 14;

        SpoutRenderer(EntityRendererProvider.Context context) { super(context, CathedralLife.DOWNSPOUT.get(), Gait.QUADRUPED, 0.6F, true, false); }

        @Override protected AABB getBoundingBoxForCulling(Downspout one, float partialTick) { return super.getBoundingBoxForCulling(one, partialTick).inflate(one.aim() == null ? 1 : 14); }
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(Downspout one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(FALLEN, one.sits() && one.fallen());
            state.addGeckolibData(STILL, one.sits());
            BlockPos aim = one.aim();
            float gone = one.acts().gone() + partialTick;
            boolean thin = one.acts().is(Downspout.GUTTER) && gone > 1 && gone < 26, thick = one.acts().is(Downspout.FLUSH) && gone > 1 && gone < 21;
            if (aim == null || !thin && !thick) {
                state.addGeckolibData(THICK, 0F);
                return;
            }
            Vec3 at = one.getPosition(partialTick), mouth = one.mouth().subtract(one.position()), middle = Vec3.atBottomCenterOf(aim).subtract(at);
            if (thin) {                                                                                           // from behind them round both sides, now here, now there
                double front = Math.atan2(-middle.z, -middle.x), off = Math.PI - gone / 26 * (Math.PI - Math.toRadians(50)), side = ((int) gone / 2) % 2 == 0 ? 1 : -1;
                middle = middle.add(Math.cos(front + off * side) * 2.1, 0.6 + (gone % 2) * 0.5, Math.sin(front + off * side) * 2.1);
            }
            state.addGeckolibData(MOUTH, mouth);
            state.addGeckolibData(END, middle);
            state.addGeckolibData(THICK, thin ? 0.07F : 0.2F * Math.clamp(Math.min(gone / 3, (21 - gone) / 4), 0.2F, 1));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            GeoRenderers.show(bones, "jet", false);                                                                            // it is in the model only for those who look at it without the game
            GeoRenderers.show(bones, "rubble", Boolean.TRUE.equals(state.getGeckolibData(FALLEN)));
            if (!Boolean.TRUE.equals(state.getGeckolibData(STILL))) super.adjustModelBonesForRender(pass, bones);
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            Float thick = state.getGeckolibData(THICK);
            Vec3 mouth = state.getGeckolibData(MOUTH), end = state.getGeckolibData(END);
            if (thick == null || thick <= 0 || mouth == null || end == null) return;
            float run = -state.ageInTicks * 0.35F;
            int light = LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, 4);
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(WATER), (at, out) -> jet(at, out, mouth, end, thick, run, light));
        }

        /** A bow of water with four sides that gets a little wider on its way. */
        private static void jet(PoseStack.Pose at, VertexConsumer out, Vec3 from, Vec3 to, float half, float run, int light) {
            double high = Math.min(1.2, 0.09 * from.distanceTo(to));
            Vec3 across = to.subtract(from).cross(new Vec3(0, 1, 0)).normalize(), up = across.cross(to.subtract(from).normalize()).normalize();
            Vec3[] last = null;
            float v = run;
            for (int k = 0; k <= PIECES; k++) {
                double t = (double) k / PIECES, wide = half * (0.75 + 0.6 * t);
                Vec3 p = from.lerp(to, t).add(0, high * 4 * t * (1 - t), 0);
                Vec3[] now = {p.add(across.scale(wide)).add(up.scale(wide)), p.add(across.scale(-wide)).add(up.scale(wide)), p.add(across.scale(-wide)).add(up.scale(-wide)), p.add(across.scale(wide)).add(up.scale(-wide))};
                float w = v + (float) (from.distanceTo(to) / PIECES);
                if (last != null) for (int s = 0; s < 4; s++) {
                    int n = (s + 1) % 4, color = s % 2 == 0 ? 0xE6E4F1F0 : 0xE6C4D9DA;
                    vertex(at, out, last[s], 0, v, color, light);
                    vertex(at, out, last[n], 0.5F, v, color, light);
                    vertex(at, out, now[n], 0.5F, w, color, light);
                    vertex(at, out, now[s], 0, w, color, light);
                }
                if (last != null) v = w;
                last = now;
            }
        }

        private static void vertex(PoseStack.Pose at, VertexConsumer out, Vec3 p, float u, float v, int color, int light) {
            out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 1, 0);
        }
    }
}

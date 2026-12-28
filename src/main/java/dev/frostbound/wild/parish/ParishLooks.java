package dev.frostbound.wild.parish;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ParishLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_parish_busy", Boolean.class);
    private static final DataTicket<Integer> FALLEN = DataTicket.create("frostbound_pall_fallen", Integer.class), DRAGS = DataTicket.create("frostbound_pall_drags", Integer.class);
    private static final DataTicket<float[]> LIFT = DataTicket.create("frostbound_pall_lift", float[].class);

    private ParishLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ParishLife.SEXTON_CROW, CrowRenderer::new);
        renderers.registerRenderer(ParishLife.PALLBEARERS, FourRenderer::new);
        renderers.registerRenderer(ParishLife.COLD_GRASP, GraspRenderer::new);
    }

    /** It walks as crows do, with its whole body, and nods at every step. */
    private static final class CrowRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<SextonCrow, R> {
        CrowRenderer(EntityRendererProvider.Context context) { super(context, ParishLife.SEXTON_CROW.get(), Gait.NONE, 0.25F, false, true); }

        @Override
        public void addRenderData(SextonCrow crow, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(crow, related, state, partialTick);
            state.addGeckolibData(BUSY, crow.acts().busy());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 2.4F, speed = Math.min(1, state.walkAnimationSpeed * 2.2F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.08F * speed);
            GeoRenderers.turn(bones, "neck", Mth.cos(pos * 2) * 0.11F * speed, 0, 0);
        }
    }

    /** They keep step. Who has fallen is not drawn, the corner they carried hangs down, and each of them stands on the ground that is under them. */
    private static final class FourRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Pallbearers, R> {
        FourRenderer(EntityRendererProvider.Context context) { super(context, ParishLife.PALLBEARERS.get(), Gait.NONE, 1.2F, false, false); }

        @Override protected AABB getBoundingBoxForCulling(Pallbearers four, float partialTick) { return super.getBoundingBoxForCulling(four, partialTick).inflate(2, 1.5, 2); }
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(Pallbearers four, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(four, related, state, partialTick);
            state.addGeckolibData(BUSY, four.acts().still() || four.isDown());
            state.addGeckolibData(FALLEN, four.fallen());
            state.addGeckolibData(DRAGS, four.isDown() ? -1 : four.drags());
            float[] lift = new float[4];
            for (int k = 0; k < 4; k++) lift[k] = Mth.lerp(partialTick, four.liftOld[k], four.lift[k]);
            state.addGeckolibData(LIFT, lift);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            int fallen = state.getGeckolibData(FALLEN) instanceof Integer n ? n : 0, drags = state.getGeckolibData(DRAGS) instanceof Integer n ? n : -1;
            float[] lift = state.getGeckolibData(LIFT);
            float pos = state.walkAnimationPos * 1.4F, speed = Boolean.TRUE.equals(state.getGeckolibData(BUSY)) ? 0 : Math.min(1, state.walkAnimationSpeed * 2.4F);
            for (int k = 0; k < 4; k++) {
                GeoRenderers.show(bones, "bearer_" + k, (fallen & 1 << k) == 0);
                float up = lift == null ? 0 : lift[k] * 16;
                bones.ifPresent("bearer_" + k, b -> b.setTranslateY(b.getTranslateY() + up));
                GeoRenderers.turn(bones, "foot_" + k + "r", Mth.cos(pos) * 0.72F * speed, 0, 0);
                GeoRenderers.turn(bones, "foot_" + k + "l", -Mth.cos(pos) * 0.72F * speed, 0, 0);
                GeoRenderers.turn(bones, "gown_" + k, 0.06F * speed, 0, Mth.sin(pos) * 0.05F * speed);
                GeoRenderers.turn(bones, "chest_" + k, 0, 0, Mth.sin(pos) * 0.04F * speed);
            }
            GeoRenderers.turn(bones, "coffin", 0, 0, -Mth.sin(pos - 0.5F) * 0.025F * speed);
            if (drags < 0) return;
            float left = Room.SLOTS[drags][0] > 0 ? 1 : -1, front = Room.SLOTS[drags][1] > 0 ? 1 : -1;
            GeoRenderers.turn(bones, "coffin", 0.17F * front, 0, 0.14F * left);
            bones.ifPresent("coffin", b -> b.setTranslateY(b.getTranslateY() - 1.6F));
        }
    }

    private static final class GraspRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ColdGrasp, R> {
        GraspRenderer(EntityRendererProvider.Context context) { super(context, ParishLife.COLD_GRASP.get()); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
    }
}

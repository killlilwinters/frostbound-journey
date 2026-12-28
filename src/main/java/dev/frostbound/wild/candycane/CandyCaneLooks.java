package dev.frostbound.wild.candycane;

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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class CandyCaneLooks {
    private CandyCaneLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CandyCaneLife.CANE_CRANE, CraneRenderer::new);
        renderers.registerRenderer(CandyCaneLife.CROOKBACK, ShepherdRenderer::new);
        renderers.registerRenderer(CandyCaneLife.FLUNG_CROOK, CrookRenderer::new);
    }

    /** One can see through the ice under his coat. He does not swing his arms: in the one he has the crook, and the other one hangs. */
    private static final class ShepherdRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Crookback, R> {
        ShepherdRenderer(EntityRendererProvider.Context context) { super(context, CandyCaneLife.CROOKBACK.get(), Gait.NONE, 0.6F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float speed = Math.min(1, state.walkAnimationSpeed), step = Mth.cos(state.walkAnimationPos * 0.6F);
            GeoRenderers.turn(bones, "leg_r", step * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, step * 0.05F * speed);
            GeoRenderers.turn(bones, "arm_l", step * 0.35F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -step * 0.18F * speed, 0, 0);                                      // he sets it down with every other step
            GeoRenderers.turn(bones, "crook", step * 0.18F * speed, 0, 0);
        }
    }

    /** The rope is as long as the way to his hand, and goes up to it. When there is no rope left he has the shaft in his hands, and the end of it is raised to them while the hook still drags. */
    private static final class CrookRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<FlungCrook, R> {
        private static final DataTicket<Float> ROPE = DataTicket.create("frostbound_crook_rope", Float.class), RISE = DataTicket.create("frostbound_crook_rise", Float.class),
            SHAKE = DataTicket.create("frostbound_crook_shake", Float.class), TILT = DataTicket.create("frostbound_crook_tilt", Float.class);
        /** Where the crook ends and the rope begins, in blocks behind the middle, and how high that is. */
        private static final float END = 31 / 16F, HIGH = 2 / 16F, TIP = 12 / 16F, LONG = END + TIP;

        CrookRenderer(EntityRendererProvider.Context context) { super(context, CandyCaneLife.FLUNG_CROOK.get()); }

        @Override protected boolean affectedByCulling(FlungCrook crook) { return false; }                        // the rope may be in sight when the crook is not

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(FlungCrook crook, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(crook, related, state, partialTick);
            Crookback shepherd = crook.shepherd();
            Vec3 to = shepherd == null ? Vec3.ZERO : shepherd.hand(partialTick).subtract(crook.getPosition(partialTick));
            double far = to.horizontalDistance(), up = to.y - HIGH, tilt = Math.clamp(1 - (far - END) / 1.2, 0, 1) * Mth.atan2(up, far + TIP);
            double flat = far - END + LONG * (1 - Math.cos(tilt));
            up -= LONG * Math.sin(tilt);
            state.addGeckolibData(TILT, shepherd == null ? 0F : (float) tilt);
            state.addGeckolibData(ROPE, flat <= 0.1 ? 0F : (float) Math.sqrt(flat * flat + up * up));
            state.addGeckolibData(RISE, (float) Mth.atan2(up, Math.max(0.1, flat)));
            state.addGeckolibData(SHAKE, crook.tugs() == 0 ? 0F : Mth.sin((crook.tickCount + partialTick) * 2.4F) * 0.04F);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Float rope = pass.renderState().getGeckolibData(ROPE), rise = pass.renderState().getGeckolibData(RISE), shake = pass.renderState().getGeckolibData(SHAKE);
            GeoRenderers.show(bones, "rope", rope != null && rope > 0);
            if (rope != null && rope > 0) bones.ifPresent("rope", b -> b.setScale(1, 1, rope));
            if (rise != null) GeoRenderers.turn(bones, "rope", rise, 0, 0);
            Float tilt = pass.renderState().getGeckolibData(TILT);
            if (tilt == null || shake == null) return;
            GeoRenderers.turn(bones, "crook", tilt, shake, 0);
            bones.ifPresent("rope", b -> b.setTranslateY(LONG * 16 * Mth.sin(tilt)).setTranslateZ(LONG * -16 * (1 - Mth.cos(tilt))));
        }
    }

    /** It lifts its feet out of the snow when it walks, bends its legs backward as birds do, sets every foot down flat, and nods with every step. */
    private static final class CraneRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<CaneCrane, R> {
        CraneRenderer(EntityRendererProvider.Context context) { super(context, CandyCaneLife.CANE_CRANE.get(), Gait.NONE, 0.35F, false, false); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.8F, speed = Math.min(1, state.walkAnimationSpeed);
            for (int side = 0; side < 2; side++) {
                float phase = pos + side * Mth.PI;
                float swing = Mth.cos(phase) * 0.62F * speed, lift = Math.max(0, Mth.sin(phase)) * speed;
                GeoRenderers.turn(bones, side == 0 ? "leg_r" : "leg_l", swing + lift * 0.5F, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "shin_r" : "shin_l", lift * -1.15F, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "foot_r" : "foot_l", lift * 0.95F - swing, 0, 0);
            }
            GeoRenderers.turn(bones, "neck", Mth.sin(pos * 2) * 0.12F * speed, 0, 0);
            GeoRenderers.turn(bones, "head", Mth.sin(pos * 2) * -0.12F * speed, 0, 0);                             // the body goes on, the eyes stay level
        }
    }
}

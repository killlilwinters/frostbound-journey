package dev.frostbound.wild.caramel;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.Frostbound;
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
public final class CaramelLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_gorge_busy", Boolean.class), INSIDE = DataTicket.create("frostbound_ferret_inside", Boolean.class), GLASS = DataTicket.create("frostbound_ferret_glass", Boolean.class), SHUFFLES = DataTicket.create("frostbound_ferret_shuffles", Boolean.class);
    private static final DataTicket<Integer> STUFF = DataTicket.create("frostbound_ferret_stuff", Integer.class), COAT = DataTicket.create("frostbound_ferret_coat", Integer.class);
    private static final DataTicket<Float> PRESSURE = DataTicket.create("frostbound_fitter_pressure", Float.class);

    private CaramelLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CaramelLife.PIPE_FERRET, FerretRenderer::new);
        renderers.registerRenderer(CaramelLife.THE_FITTER, FitterRenderer::new);
    }

    private static final class FerretRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<PipeFerret, R> {
        private static final Identifier PLAIN = Frostbound.id("textures/entity/pipe_ferret.png");
        private static final Identifier[][] COVERED = new Identifier[PipeFerret.STUFF.length][2];

        static {
            for (int k = 0; k < COVERED.length; k++) for (int s = 0; s < 2; s++) COVERED[k][s] = Frostbound.id("textures/entity/pipe_ferret_" + PipeFerret.STUFF[k] + "_" + (s + 1) + ".png");
        }

        FerretRenderer(EntityRendererProvider.Context context) { super(context, CaramelLife.PIPE_FERRET.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void addRenderData(PipeFerret one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
            state.addGeckolibData(INSIDE, one.inPipe());
            state.addGeckolibData(SHUFFLES, one.shuffles());
            state.addGeckolibData(GLASS, one.byGlass());
            state.addGeckolibData(STUFF, one.stuff());
            state.addGeckolibData(COAT, one.coat());
        }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer stuff = state.getGeckolibData(STUFF), coat = state.getGeckolibData(COAT);
            return stuff == null || coat == null || stuff < 0 || coat <= 0 ? PLAIN : COVERED[Math.min(stuff, COVERED.length - 1)][Math.min(coat, 2) - 1];
        }

        /** The hole behind a hatch is only painted on copper; into glass one can look. In a pipe it runs up and down as well. Otherwise its back goes up and down with every leap, as with all of its kin. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            boolean glass = Boolean.TRUE.equals(state.getGeckolibData(GLASS));
            GeoRenderers.show(bones, "hatch_dark", !glass);
            GeoRenderers.show(bones, "hatch_back_dark", !glass);
            if (Boolean.TRUE.equals(state.getGeckolibData(INSIDE))) GeoRenderers.turn(bones, "ferret", state.xRot * Mth.DEG_TO_RAD, 0, 0);
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) {
                if (Boolean.TRUE.equals(state.getGeckolibData(SHUFFLES))) legs(bones, state.walkAnimationPos * 1.3F, Math.min(1, state.walkAnimationSpeed * 1.5F));
                return;
            }
            GeoRenderers.turn(bones, "head", state.xRot * Mth.DEG_TO_RAD * 0.7F, Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD, 0);
            if (state.isBaby) bones.ifPresent("head", b -> b.setScale(1.3F, 1.3F, 1.3F));
            float pos = state.walkAnimationPos * 1.3F, speed = Math.min(1, state.walkAnimationSpeed * 1.5F), wave = Mth.sin(pos) * speed;
            GeoRenderers.turn(bones, "front", wave * 0.2F, 0, 0);
            GeoRenderers.turn(bones, "rear", -wave * 0.2F, 0, 0);
            GeoRenderers.turn(bones, "head", -wave * 0.16F, 0, 0);
            legs(bones, pos, speed);
            GeoRenderers.turn(bones, "tail", wave * 0.25F, 0, 0);
            GeoRenderers.turn(bones, "tail_2", Mth.sin(pos - 0.8F) * speed * 0.2F, 0, 0);
            bones.ifPresent("ferret", b -> b.setTranslateY(b.getTranslateY() + Math.max(0, wave) * 1.6F));
        }

        private static void legs(BoneSnapshots bones, float pos, float speed) {
            GeoRenderers.turn(bones, "leg_fr", Mth.cos(pos) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_fl", Mth.cos(pos - 0.7F) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_hr", -Mth.cos(pos) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_hl", -Mth.cos(pos - 0.7F) * 0.9F * speed, 0, 0);
        }
    }

    private static final class FitterRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheFitter, R> {
        /** Degrees for one stroke of the gauge. */
        private static final float STROKE = 2.46F;

        FitterRenderer(EntityRendererProvider.Context context) { super(context, CaramelLife.THE_FITTER.get(), Gait.NONE, 0.55F, false, false); }

        @Override
        public void addRenderData(TheFitter one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
            state.addGeckolibData(PRESSURE, one.needle(partialTick));
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** Boots of lead: it puts each of them down for good before it lifts the other. The more pressure there is, the rounder it gets. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Float now = state.getGeckolibData(PRESSURE);
            float full = now == null ? 0 : now, round = 1 + full * 0.0011F;
            GeoRenderers.turn(bones, "needle", 0, 0, full * STROKE * Mth.DEG_TO_RAD);                                           // whatever it does, the gauge tells the truth
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            bones.ifPresent("torso", b -> b.setScale(round, 1, 1 + (round - 1) * 1.5F));
            GeoRenderers.turn(bones, "head", state.xRot * Mth.DEG_TO_RAD * 0.6F, Math.clamp(state.yRot, -55, 55) * Mth.DEG_TO_RAD, 0);
            float pos = state.walkAnimationPos * 0.75F, speed = Math.min(1, state.walkAnimationSpeed * 1.5F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.45F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.25F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", 0.05F * speed, 0, Mth.sin(pos) * 0.09F * speed);
        }
    }
}

package dev.frostbound.wild.pine;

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
public final class PineLooks {
    private static final DataTicket<Integer> VOICE = DataTicket.create("frostbound_caroler_voice", Integer.class);
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_hedgehog_busy", Boolean.class);
    private static final DataTicket<Float> TURNED = DataTicket.create("frostbound_hedgehog_turned", Float.class);

    private PineLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(PineLife.FIR_HEDGEHOG, HedgehogRenderer::new);
        renderers.registerRenderer(PineLife.HOLLOW_CAROLER, CarolerRenderer::new);
    }

    /** Short legs, many steps, and the top of the tree comes after. */
    private static final class HedgehogRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<FirHedgehog, R> {
        HedgehogRenderer(EntityRendererProvider.Context context) { super(context, PineLife.FIR_HEDGEHOG.get(), Gait.NONE, 0.4F, true, false); }

        @Override
        public void addRenderData(FirHedgehog one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
            state.addGeckolibData(TURNED, one.turned(partialTick));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) {                                                  // a snowball has no legs
                if (state.getGeckolibData(TURNED) instanceof Float round) GeoRenderers.turn(bones, "ball", round * Mth.DEG_TO_RAD, 0, 0);
                return;
            }
            super.adjustModelBonesForRender(pass, bones);
            GeoRenderers.show(bones, "ball", false);
            float pos = state.walkAnimationPos * 1.5F, speed = Math.min(1, state.walkAnimationSpeed * 1.6F), legs = Mth.cos(pos) * 0.8F * speed;
            GeoRenderers.turn(bones, "leg_hr", legs, 0, 0);
            GeoRenderers.turn(bones, "leg_hl", -legs, 0, 0);
            GeoRenderers.turn(bones, "leg_fr", -legs, 0, 0);
            GeoRenderers.turn(bones, "leg_fl", legs, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.05F * speed);
            GeoRenderers.turn(bones, "top", 0, 0, -Mth.sin(pos - 0.7F) * 0.09F * speed);
        }
    }

    /** They have no feet. They come over the snow without a step, leaning forward; but the coats rise and sink and swing from side to side as if somebody were walking in them, and the scarves trail. */
    private static final class CarolerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<HollowCaroler, R> {
        CarolerRenderer(EntityRendererProvider.Context context) { super(context, PineLife.HOLLOW_CAROLER.get(), Gait.NONE, 0.4F, false, false); }

        @Override
        public void addRenderData(HollowCaroler one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(VOICE, one.voice());
        }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer voice = state.getGeckolibData(VOICE);
            return Frostbound.id("textures/entity/hollow_caroler_" + HollowCaroler.VOICES.get(voice == null ? 0 : voice) + ".png");
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.5F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), rise = (1 - Mth.cos(pos * 2)) * 0.6F * speed;
            GeoRenderers.turn(bones, "root", 0.12F * speed, 0, 0);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + rise));
            GeoRenderers.turn(bones, "body", 0, Mth.sin(pos) * 0.12F * speed, Mth.sin(pos) * 0.09F * speed);
            GeoRenderers.turn(bones, "chest", 0.05F * speed, -Mth.sin(pos) * 0.1F * speed, -Mth.sin(pos - 0.6F) * 0.08F * speed);
            GeoRenderers.turn(bones, "head", -0.14F * speed, 0, -Mth.sin(pos - 1.0F) * 0.07F * speed);
            GeoRenderers.turn(bones, "tail_0", (-0.5F + Mth.sin(pos * 2) * 0.15F) * speed, 0, Mth.sin(pos - 1.2F) * 0.2F * speed);
            GeoRenderers.turn(bones, "tail_1", (-0.6F + Mth.sin(pos * 2 - 0.7F) * 0.15F) * speed, 0, Mth.sin(pos - 1.6F) * 0.2F * speed);
        }
    }
}

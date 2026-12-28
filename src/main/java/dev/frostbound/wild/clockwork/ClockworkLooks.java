package dev.frostbound.wild.clockwork;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ClockworkLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_hare_busy", Boolean.class);
    private static final DataTicket<Float> CLOCK = DataTicket.create("frostbound_jack_clock", Float.class);
    private static final DataTicket<Float> STRIDE = DataTicket.create("frostbound_jack_stride", Float.class);

    private ClockworkLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ClockworkLife.WIND_UP_HARE, HareRenderer::new);
        renderers.registerRenderer(ClockworkLife.FROZEN_JACK, JackRenderer::new);
        NeoForge.EVENT_BUS.addListener(ClockworkLooks::steadyEye);
    }

    /** The game narrows the view of whoever is slow. Whoever rings is slow twice a second, and that would make them seasick. */
    private static void steadyEye(ComputeFovModifierEvent event) {
        var speed = event.getPlayer().getAttribute(Attributes.MOVEMENT_SPEED);
        float usual = event.getPlayer().getAbilities().getWalkingSpeed();
        if (speed == null || usual == 0 || !speed.hasModifier(Ringing.BETWEEN_BEATS)) return;
        float now = (float) speed.getValue() / usual, without = now / (float) (1 + Ringing.HOLD);
        event.setNewFovModifier(event.getNewFovModifier() * (without + 1) / (now + 1));
    }

    /** It hops, and its key turns with every hop. */
    private static final class HareRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<WindUpHare, R> {
        HareRenderer(EntityRendererProvider.Context context) { super(context, ClockworkLife.WIND_UP_HARE.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void addRenderData(WindUpHare hare, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(hare, related, state, partialTick);
            state.addGeckolibData(BUSY, hare.acts().still());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            float pos = state.walkAnimationPos;
            GeoRenderers.turn(bones, "key", 0, 0, pos * 0.9F);
            GeoRenderers.turn(bones, "cog_r", pos * 0.6F, 0, 0);
            GeoRenderers.turn(bones, "cog_l", pos * 0.6F, 0, 0);
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float speed = Math.min(1, state.walkAnimationSpeed * 1.4F), phase = pos * 0.9F, up = Math.max(0, Mth.sin(phase)), reach = Mth.cos(phase);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + up * 4F * speed));
            GeoRenderers.turn(bones, "body", -reach * 0.24F * speed, 0, 0);
            GeoRenderers.turn(bones, "head", reach * 0.16F * speed, 0, 0);
            for (int side = 0; side < 2; side++) {
                float late = side * 0.25F;
                GeoRenderers.turn(bones, side == 0 ? "leg_hr" : "leg_hl", Mth.cos(phase - late) * 0.8F * speed, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "foot_r" : "foot_l", Math.max(0, Mth.cos(phase - late)) * 0.5F * speed, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "leg_fr" : "leg_fl", -Mth.cos(phase - late) * 0.75F * speed, 0, 0);
                GeoRenderers.turn(bones, side == 0 ? "ear_r" : "ear_l", (Mth.sin(phase - 0.9F) * 0.22F - 0.12F) * speed, 0, 0);
            }
        }
    }

    /** Everything about him goes by the great clock: the pendulum is at its turning point on the beat, and on the beat he puts one foot before the other. */
    private static final class JackRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<FrozenJack, R> {
        private static final float SWING = 16 * Mth.DEG_TO_RAD, STEP = 0.7F;

        JackRenderer(EntityRendererProvider.Context context) { super(context, ClockworkLife.FROZEN_JACK.get(), Gait.NONE, 0.5F, true, false); }

        @Override
        public void addRenderData(FrozenJack jack, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(jack, related, state, partialTick);
            state.addGeckolibData(CLOCK, Math.floorMod(jack.level().getGameTime(), 2 * FrozenJack.BEAT) + partialTick);
            state.addGeckolibData(STRIDE, jack.acts().still() ? 0 : jack.stride());
        }

        @Override
        public @Nullable RenderType getRenderType(R state, Identifier texture) {
            return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Float clock = pass.renderState().getGeckolibData(CLOCK), stride = pass.renderState().getGeckolibData(STRIDE);
            if (clock == null || stride == null) return;
            bones.ifPresent("pendulum", b -> b.setRotZ(Mth.cos(clock / FrozenJack.BEAT * Mth.PI) * SWING));
            float beat = clock % FrozenJack.BEAT, how = Math.min(1, beat / 5), side = clock < FrozenJack.BEAT ? 1 : -1;
            float leg = Mth.lerp(how * how * (3 - 2 * how), -side, side) * STEP * stride;
            GeoRenderers.turn(bones, "leg_r", leg, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -leg, 0, 0);
            GeoRenderers.turn(bones, "foot_r", -leg, 0, 0);                                                                   // the soles stay flat, and with his legs apart he is less tall
            GeoRenderers.turn(bones, "foot_l", leg, 0, 0);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() - leg * leg * 5.3F));
            GeoRenderers.turn(bones, "chest", 0, leg * 0.16F, leg * 0.1F);
            GeoRenderers.turn(bones, "arms", 0, -leg * 0.1F, 0);
        }
    }
}

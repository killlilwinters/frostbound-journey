package dev.frostbound.wild.tinsel;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Whoever hangs from a garland hangs head down, for everybody who sees them and for themselves. The feet are pulled away first and the body swings after them; and whoever is let go comes the right way up while they fall.
 */
@EventBusSubscriber(modid = Frostbound.MODID, value = Dist.CLIENT)
final class HeadDown {
    /** In how many ticks somebody who has been let go is upright again. */
    private static final float UPRIGHT = 7;
    private static final ContextKey<Tilt> TILT = new ContextKey<>(Frostbound.id("head_down"));
    private static final Map<LivingEntity, Last> LAST = new WeakHashMap<>();
    /** How far one's own view is turned over, from 0 to 1, now and a tick ago. */
    private static float over, before;

    /** @param angle in degrees, about the way they look
     *  @param lift  how far the point about which they turn is above where they are
     *  @param pivot how high in their body that point is */
    private record Tilt(float angle, float lift, float pivot) {}

    /** How somebody hung when they were last seen hanging, and when that was. */
    private record Last(float over, float age) {}

    private HeadDown() {}

    @SubscribeEvent
    static void looks(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, (one, state) -> {
            if (state.isUpsideDown) return;
            float turned, high = state.boundingBoxHeight + 0.1F;
            if (one.getVehicle() instanceof Garland garland) {
                turned = garland.over(state.partialTick);
                LAST.put(one, new Last(turned, state.ageInTicks));
                state.setRenderData(TILT, new Tilt(180 * turned + sway(garland, state) * turned, high * turned, 0));                      // by the feet
            } else {
                Last last = LAST.get(one);
                if (last == null) return;
                float t = (state.ageInTicks - last.age) / UPRIGHT;
                if (t >= 1 || t < 0) {
                    LAST.remove(one);
                    return;
                }
                turned = last.over * (1 - t * t * (3 - 2 * t));
                state.setRenderData(TILT, new Tilt(180 * turned, high / 2, high / 2));                                                    // about the middle, as cats do
            }
            state.xRot *= 1 - 2 * turned;
            state.yRot *= 1 - 2 * turned;
        });
    }

    /** They swing a little, and more after it has shaken them. */
    private static float sway(Garland garland, LivingEntityRenderState state) {
        float gone = garland.acts().gone() + state.partialTick, much = 4 * Mth.sin(state.ageInTicks * 0.2F);
        for (int at : new int[] {Garland.TURN, Garland.SHAKES, Garland.AGAIN}) if (gone > at) much += 16 * (float) Math.exp((at - gone) / 9) * Mth.sin((gone - at) * 0.55F);
        return much;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void begin(RenderLivingEvent.Pre<?, ?, ?> event) {
        Tilt tilt = event.getRenderState().getRenderData(TILT);
        if (tilt == null) return;
        float yaw = event.getRenderState().bodyRot;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, tilt.lift, 0);
        pose.rotateDegrees(Axis.YP, -yaw);
        pose.rotateDegrees(Axis.ZP, tilt.angle);
        pose.rotateDegrees(Axis.YP, yaw);
        pose.translate(0, -tilt.pivot, 0);
    }

    @SubscribeEvent
    static void end(RenderLivingEvent.Post<?, ?, ?> event) {
        if (event.getRenderState().getRenderData(TILT) != null) event.getPoseStack().popPose();
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        before = over;
        over = Math.clamp(over + (player != null && player.getVehicle() instanceof Garland ? 1F / Garland.TURN : -1 / UPRIGHT), 0, 1);
    }

    /** Not for those who have turned off the game's distortion effects. */
    @SubscribeEvent
    static void view(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        float now = Mth.lerp((float) event.getPartialTick(), before, over);
        if (now <= 0 || event.getCamera().isDetached() || event.getCamera().entity() != game.player || game.options.screenEffectScale().get() <= 0) return;
        event.setRoll(event.getRoll() + 180 * now * now * (3 - 2 * now));
    }
}

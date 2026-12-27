package dev.frostbound.wild.tinsel;

import com.google.common.reflect.TypeToken;
import dev.frostbound.Frostbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Whoever hangs from a garland hangs head down, for everybody who sees them and for themselves. */
@EventBusSubscriber(modid = Frostbound.MODID, value = Dist.CLIENT)
final class HeadDown {
    /** How far one's own view is turned over, from 0 to 1, now and a tick ago. */
    private static float over, before;

    private HeadDown() {}

    @SubscribeEvent
    static void looks(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, (one, state) -> {
            if (!(one.getVehicle() instanceof Garland) || state.isUpsideDown) return;
            state.isUpsideDown = true;
            state.xRot *= -1;
            state.yRot *= -1;
        });
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        before = over;
        over = Math.clamp(over + (player != null && player.getVehicle() instanceof Garland ? 0.14F : -0.2F), 0, 1);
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

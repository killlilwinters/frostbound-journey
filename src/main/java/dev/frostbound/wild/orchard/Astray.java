package dev.frostbound.wild.orchard;

import com.google.common.reflect.TypeToken;
import dev.frostbound.Frostbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Whoever hangs on a {@link CardedThread} turns, and does not get where they want to. Every key still works and one is as fast as before; only the direction is another one. The view stays where one has put it: it sways a little,
 * and not even that for those who have turned off the game's distortion effects.
 */
@EventBusSubscriber(modid = Frostbound.MODID, value = Dist.CLIENT)
final class Astray {
    /** What the keys say, turned by as much as one has been wound up. */
    private static final class Turned extends ClientInput {
        private final ClientInput keys;

        Turned(ClientInput keys) {
            this.keys = keys;
            keyPresses = keys.keyPresses;
        }

        @Override
        public void tick() {
            keys.tick();
            keyPresses = keys.keyPresses;
            Vec2 to = keys.getMoveVector();
            CardedThread thread = thread();
            float a = thread == null ? 0 : thread.astray() * Mth.DEG_TO_RAD, sin = Mth.sin(a), cos = Mth.cos(a);
            moveVector = new Vec2(to.x * cos + to.y * sin, to.y * cos - to.x * sin);
        }
    }

    private Astray() {}

    private static CardedThread thread() {
        CardedThread one = CardedThread.mine;
        LocalPlayer me = Minecraft.getInstance().player;
        return one != null && !one.isRemoved() && me != null && one.level() == me.level() && one.victim() == me ? one : null;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Pre event) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) {
            CardedThread.mine = null;
            return;
        }
        if (thread() != null) {
            if (!(me.input instanceof Turned)) me.input = new Turned(me.input);
        } else if (me.input instanceof Turned turned) me.input = turned.keys;
    }

    @SubscribeEvent
    static void looks(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, (one, state) -> {
            float turned = OrchardLooks.turned(one, state.partialTick);
            if (turned != 0) state.bodyRot += turned;
        });
    }

    @SubscribeEvent
    static void view(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        CardedThread thread = thread();
        float much = game.options.screenEffectScale().get().floatValue();
        if (thread == null || much <= 0 || event.getCamera().isDetached()) return;
        float partial = (float) event.getPartialTick(), wound = thread.wound(partial), time = (thread.tickCount + partial) * (0.12F + 0.1F * wound);
        event.setRoll(event.getRoll() + Mth.sin(time) * 5 * wound * much);
        event.setPitch(event.getPitch() + Mth.cos(time * 0.8F) * 1.5F * wound * much);
    }
}

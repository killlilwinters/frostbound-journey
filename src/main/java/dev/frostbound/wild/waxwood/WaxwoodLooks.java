package dev.frostbound.wild.waxwood;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn, and what is left of the world for whoever is under the bell. Only ever loaded on a client. */
public final class WaxwoodLooks {
    private static final DataTicket<Boolean> LIT = DataTicket.create("frostbound_wick_lit", Boolean.class), BUSY = DataTicket.create("frostbound_waxwood_busy", Boolean.class), HOOK = DataTicket.create("frostbound_snuffer_hook", Boolean.class),
        INSIDE = DataTicket.create("frostbound_bell_inside", Boolean.class);
    private static final DataTicket<Integer> LIGHTS = DataTicket.create("frostbound_snuffer_lights", Integer.class);
    private static final DataTicket<Float> SIZE = DataTicket.create("frostbound_bell_size", Float.class);

    private WaxwoodLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(WaxwoodLife.WICK_MOUSE, MouseRenderer::new);
        renderers.registerRenderer(WaxwoodLife.THE_SNUFFER, SnufferRenderer::new);
        renderers.registerRenderer(WaxwoodLife.SNUFFER_BELL, BellRenderer::new);
        ModLoadingContext.get().getActiveContainer().getEventBus().addListener((RegisterHudLayersEvent e) -> e.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, Frostbound.id("under_the_bell"), WaxwoodLooks::dark));
        NeoForge.EVENT_BUS.addListener(WaxwoodLooks::muffle);
    }

    // ------------------------------------------------------------------------- the mouse
    private static final class MouseRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<WickMouse, R> {
        MouseRenderer(EntityRendererProvider.Context context) { super(context, WaxwoodLife.WICK_MOUSE.get(), Gait.NONE, 0.2F, true, false); }

        @Override
        public void addRenderData(WickMouse mouse, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(mouse, related, state, partialTick);
            state.addGeckolibData(LIT, mouse.isLit());
            state.addGeckolibData(BUSY, mouse.acts().busy());
        }

        /** Small quick steps, two and two, and its tail stays where it is, for good reasons. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            GeoRenderers.show(bones, "fire", !Boolean.FALSE.equals(state.getGeckolibData(LIT)));
            boolean busy = Boolean.TRUE.equals(state.getGeckolibData(BUSY));
            if (!busy) super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.6F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), step = Mth.cos(pos) * 0.8F * speed;
            GeoRenderers.turn(bones, "leg_r", step, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step, 0, 0);
            if (busy) return;                                                                                      // the last hand's breadth to the candle belongs to the scene, and it is walked as well
            GeoRenderers.turn(bones, "arm_r", -step, 0, 0);
            GeoRenderers.turn(bones, "arm_l", step, 0, 0);
            GeoRenderers.turn(bones, "body", 0, Mth.sin(pos) * 0.06F * speed, 0);
            GeoRenderers.turn(bones, "tail", 0.22F * speed, 0, Mth.sin(pos * 0.5F) * 0.1F * speed);
            GeoRenderers.turn(bones, "tail_2", -0.2F * speed, 0, 0);
        }
    }

    // ------------------------------------------------------------------------- the snuffer
    /** Slowly, and always the same step. He sets the pole down with every other one. */
    private static final class SnufferRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheSnuffer, R> {
        SnufferRenderer(EntityRendererProvider.Context context) { super(context, WaxwoodLife.THE_SNUFFER.get(), Gait.NONE, 0.5F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TheSnuffer one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(LIGHTS, one.lights());
            state.addGeckolibData(HOOK, one.hookIsEmpty());
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Integer lights = state.getGeckolibData(LIGHTS);
            for (int k = 0; k < TheSnuffer.MOST; k++) GeoRenderers.show(bones, "flame_" + k, lights != null && k < lights);
            GeoRenderers.show(bones, "bell", !Boolean.TRUE.equals(state.getGeckolibData(HOOK)));
            boolean busy = Boolean.TRUE.equals(state.getGeckolibData(BUSY));
            if (!busy) super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 0.6F, speed = Math.min(1, state.walkAnimationSpeed * 1.3F), step = Mth.cos(pos), swing = Mth.sin(state.ageInTicks * 0.05F);
            GeoRenderers.turn(bones, "leg_r", step * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "skirt", 0.05F * speed, 0, step * 0.03F * speed);
            if (busy) return;                                                                                      // a step nearer to the light, a step back from whoever stands too near: with his feet, too
            GeoRenderers.turn(bones, "body", 0.05F * speed, 0, step * 0.035F * speed);
            GeoRenderers.turn(bones, "arm_r", -step * 0.16F * speed, 0, 0);
            GeoRenderers.turn(bones, "pole", step * 0.16F * speed, 0, 0);
            GeoRenderers.turn(bones, "bell", -step * 0.2F * speed + swing * 0.03F, 0, 0);
            GeoRenderers.turn(bones, "arm_l", step * 0.1F * speed, 0, 0);
            GeoRenderers.turn(bones, "lamp", step * 0.22F * speed, 0, 0);
        }
    }

    /** Small on its hook and large over somebody's head. Whoever is inside does not see it: they have enough to do with the dark. */
    private static final class BellRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SnufferBell, R> {
        /** It has grown a good deal already when it leaves the hook, and so his animations have it. */
        private static final float LEAVES = 0.6F, ARRIVES = 0.45F;

        BellRenderer(EntityRendererProvider.Context context) {
            super(context, WaxwoodLife.SNUFFER_BELL.get());
            shadowRadius = 0.8F;
        }

        @Override
        public void addRenderData(SnufferBell bell, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(bell, related, state, partialTick);
            float t = Math.clamp((bell.gone() + partialTick) / (bell.state() == SnufferBell.BACK ? SnufferBell.RETURN : SnufferBell.FLIGHT), 0F, 1F);
            state.addGeckolibData(SIZE, bell.state() == SnufferBell.FLY ? Mth.lerp(t * t, LEAVES, 1) : bell.state() == SnufferBell.BACK ? Mth.lerp(SnufferBell.eased(t), 1, ARRIVES) : 1);
            Minecraft mc = Minecraft.getInstance();
            state.addGeckolibData(INSIDE, mc.player != null && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson() && SnufferBell.over(mc.player) == bell);
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return Boolean.TRUE.equals(state.getGeckolibData(INSIDE)) ? null : super.getRenderType(state, texture); }

        @Override
        public void scaleModelForRender(RenderPassInfo<R> pass, float width, float height) {
            Float size = pass.renderState().getGeckolibData(SIZE);
            float s = size == null ? 1 : size;
            super.scaleModelForRender(pass, width * s, height * s);
        }
    }

    // ------------------------------------------------------------------------- under the bell
    private static float darkness, before;
    private static long last;

    /**
     * Almost nothing, and a little light along the ground. How little is up to each player: it follows the game's own setting for the pulsing of darkness, and with that turned down one always sees what is going on. Nothing here pulses or moves.
     */
    private static void dark(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        SnufferBell bell = SnufferBell.over(player);
        long now = player.level().getGameTime();
        if (now != last) {                                                                                         // it comes at once and goes within half a second
            before = darkness;
            darkness = bell == null ? Math.max(0, darkness - 0.1F) : bell.state() == SnufferBell.LIFTED ? Math.max(0.75F, darkness - 0.05F) : Math.min(1, darkness + 0.5F);
            last = now;
        }
        float is = Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), before, darkness);
        if (is <= 0.01F) return;
        float most = is * Mth.lerp(mc.options.darknessEffectScale().get().floatValue(), 0.5F, 0.95F);
        int w = g.guiWidth(), h = g.guiHeight(), edge = h * 5 / 8;
        int black = ARGB.color((int) (255 * most), 10, 9, 8), rim = ARGB.color((int) (255 * most * 0.62F), 24, 19, 13);
        g.fill(0, 0, w, edge, black);
        g.fillGradient(0, edge, w, h, black, rim);
    }

    /** Everything out there sounds as if it were far away. Only the bell itself does not. */
    private static void muffle(PlaySoundEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        SoundInstance sound = event.getSound();
        if (player == null || sound == null || sound instanceof TickableSoundInstance || sound.getSource() == SoundSource.UI || sound.getSource() == SoundSource.MASTER || SnufferBell.over(player) == null) return;
        Identifier id = sound.getIdentifier();
        if (id.getNamespace().equals(Frostbound.MODID) && id.getPath().startsWith("entity.the_snuffer.")) return;
        event.setSound(new Muffled(sound));
    }

    private record Muffled(SoundInstance of) implements SoundInstance {
        @Override public Identifier getIdentifier() { return of.getIdentifier(); }
        @Override public boolean resolveAndSelectSound(SoundManager sounds) { return of.resolveAndSelectSound(sounds); }
        @Override public Sound getSound() { return of.getSound(); }
        @Override public WeighedSoundEvents getSoundEvent() { return of.getSoundEvent(); }
        @Override public SoundSource getSource() { return of.getSource(); }
        @Override public boolean isLooping() { return of.isLooping(); }
        @Override public boolean isRelative() { return of.isRelative(); }
        @Override public int getDelay() { return of.getDelay(); }
        @Override public float getVolume() { return of.getVolume() * 0.35F; }
        @Override public float getPitch() { return of.getPitch() * 0.8F; }
        @Override public double getX() { return of.getX(); }
        @Override public double getY() { return of.getY(); }
        @Override public double getZ() { return of.getZ(); }
        @Override public Attenuation getAttenuation() { return of.getAttenuation(); }
        @Override public boolean canStartSilent() { return of.canStartSilent(); }
        @Override public boolean canPlaySound() { return of.canPlaySound(); }
    }
}

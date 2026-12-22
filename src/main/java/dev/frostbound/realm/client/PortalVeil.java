package dev.frostbound.realm.client;

import dev.frostbound.realm.RealmModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Someone who stands in the North Star Portal sees the aurora close round them, not the purple of the Nether. */
public final class PortalVeil {
    private static boolean aurora;
    private static float now, before;
    private static boolean hidden;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PortalVeil::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PortalVeil::before);
        NeoForge.EVENT_BUS.addListener(PortalVeil::after);
    }

    private static void tick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) { aurora = false; return; }
        if (player.level().getBlockState(player.blockPosition()).is(RealmModule.PORTAL.get())) aurora = true;
        else if (player.portalEffectIntensity <= 0.0F) aurora = false;
    }

    /** The game picks its own portal's picture, so its veil is put out for the length of this one layer. */
    private static void before(RenderHudLayerEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!aurora || player == null || !event.getName().equals(VanillaHudLayers.CAMERA_OVERLAYS)) return;
        now = player.portalEffectIntensity;
        before = player.oPortalEffectIntensity;
        player.portalEffectIntensity = player.oPortalEffectIntensity = 0.0F;
        hidden = true;
    }

    private static void after(RenderHudLayerEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!hidden || player == null || !event.getName().equals(VanillaHudLayers.CAMERA_OVERLAYS)) return;
        hidden = false;
        player.portalEffectIntensity = now;
        player.oPortalEffectIntensity = before;
        var graphics = event.getGuiGraphics();
        float strength = Mth.lerp(graphics.deltaTracker().getGameTimeDeltaPartialTick(false), before, now);
        if (strength <= 0.0F) return;
        if (strength < 1.0F) strength = strength * strength * strength * strength * 0.8F + 0.2F;
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getBlockStateModelSet()
            .getParticleMaterial(RealmModule.PORTAL.get().defaultBlockState()).sprite();
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, 0, 0, graphics.guiWidth(), graphics.guiHeight(), ARGB.white(strength));
    }

    private PortalVeil() {}
}

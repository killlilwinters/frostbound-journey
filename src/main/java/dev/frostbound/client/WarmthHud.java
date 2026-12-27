package dev.frostbound.client;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModAttachments;
import net.minecraft.world.effect.MobEffectInstance;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.PlayerHeartTypeEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

/**
 * Warmth HUD (spec section 7): frost crystals that creep across the heart bar as you chill, hearts that turn icy
 * blue when you are freezing (vanilla's powder-snow hearts), a small thermometer beside the hearts, and frost
 * gathering at the screen edges in a blizzard or when you are cold.
 */
public final class WarmthHud {
    private static final Identifier HEART_FROST = Frostbound.id("hud/heart_frost");
    private static final Identifier THERMOMETER = Frostbound.id("hud/thermometer");
    private static final Identifier VIGNETTE = Frostbound.id("textures/misc/frost_vignette.png");
    /** Ice ferns growing in from every edge while an Ice Blaze has you flash-frozen (concept 3). */
    private static final Identifier FLASH_FREEZE = Frostbound.id("textures/misc/flash_freeze.png");
    private static float ice;

    private WarmthHud() {}

    public static void install(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(WarmthHud::registerLayers);
        gameBus.addListener(WarmthHud::onHeartType);
    }

    private static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, Frostbound.id("frost_vignette"), WarmthHud::vignette);
        event.registerAbove(VanillaHudLayers.PLAYER_HEALTH, Frostbound.id("heart_frost"), WarmthHud::heartFrost);
    }

    /** Whose cold is shown, or null while there is nobody or the interface is hidden (F1). The game asks its own layers the same, but not those of mods. */
    private static LocalPlayer survivalPlayer() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gui.hud.isHidden() || player.isCreative() || player.isSpectator()) return null;
        return player;
    }

    private static float warmth(Player player) {
        return player.getData(ModAttachments.WARMTH);
    }

    private static void onHeartType(PlayerHeartTypeEvent event) {
        boolean frozen = event.getEntity().hasEffect(ModEffects.FLASH_FREEZE) || warmth(event.getEntity()) < WarmthManager.FREEZING;
        if (event.getType() == Hud.HeartType.NORMAL && frozen) {
            event.setType(Hud.HeartType.FROZEN);
        }
    }

    private static void vignette(GuiGraphicsExtractor g) {
        LocalPlayer player = survivalPlayer();
        if (player == null || !FrostboundConfig.CLIENT.frostVignette.get()) return;
        MobEffectInstance freeze = player.getEffect(ModEffects.FLASH_FREEZE);
        float thaw = freeze == null ? 0.0F : Math.min(1.0F, freeze.getDuration() / 30.0F); // it snaps shut and melts away
        ice = thaw > ice ? Math.min(thaw, ice + 0.12F) : Math.max(thaw, ice - 0.03F);
        if (ice > 0.01F) {
            g.blit(GuiPipeline.TEXTURED, FLASH_FREEZE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), ARGB.white(ice));
        }
        float cold = Math.clamp((WarmthManager.CHILLY - warmth(player)) / WarmthManager.CHILLY, 0.0F, 1.0F);
        float alpha = Math.max(BlizzardClient.intensity() * BlizzardClient.exposure() * 0.3F, cold * cold * 0.85F);
        if (alpha <= 0.01F) return;
        g.blit(GuiPipeline.TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(),
            ARGB.white(alpha));
    }

    /** Drawn right after the vanilla health layer, so the bar-stack height already includes the hearts. */
    private static void heartFrost(GuiGraphicsExtractor g) {
        LocalPlayer player = survivalPlayer();
        if (player == null) return;
        Minecraft mc = Minecraft.getInstance();
        Hud hud = mc.gui.hud;

        float maxHealth = (float) player.getAttributeValue(Attributes.MAX_HEALTH);
        int absorption = Mth.ceil(player.getAbsorptionAmount());
        int rows = Mth.ceil((maxHealth + absorption) / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (rows - 2), 3);
        int xLeft = g.guiWidth() / 2 - 91;
        int yBase = g.guiHeight() - (hud.leftHeight - (rows - 1) * rowHeight - 10);
        float warmth = warmth(player);

        if (FrostboundConfig.CLIENT.showWarmthMeter.get()) {
            drawThermometer(g, xLeft - 10, yBase - 3, warmth);
        }

        if (warmth >= WarmthManager.CHILLY) return;
        int hearts = Mth.ceil(maxHealth / 2.0F);
        float progress = Math.clamp((WarmthManager.CHILLY - warmth) / (WarmthManager.CHILLY - WarmthManager.FREEZING), 0.0F, 1.0F);
        float frosted = progress * hearts;
        for (int i = 0; i < hearts && i < frosted; i++) {
            float alpha = Math.min(1.0F, frosted - i);
            int x = xLeft + (i % 10) * 8;
            int y = yBase - (i / 10) * rowHeight;
            g.blitSprite(GuiPipeline.TEXTURED, HEART_FROST, x, y, 9, 9, alpha);
        }
    }

    /** A 7x13 glass thermometer; the column runs from icy blue to ember red. */
    private static void drawThermometer(GuiGraphicsExtractor g, int x, int y, float warmth) {
        float t = warmth / WarmthManager.MAX;
        int fillHeight = Math.round(t * 8);
        int color = warmth < WarmthManager.FREEZING ? 0xFF7FD8FF
            : warmth < WarmthManager.COLD ? 0xFF4FA6E8
            : ARGB.srgbLerp(Math.clamp((t - 0.3F) / 0.7F, 0.0F, 1.0F), 0xFFE8B04F, 0xFFE0303A);
        // column inside the tube: x+3, from y+9 upward; the bulb is always filled
        if (fillHeight > 0) g.fill(x + 3, y + 9 - fillHeight, x + 4, y + 9, color);
        g.fill(x + 2, y + 9, x + 5, y + 12, color);
        g.blitSprite(GuiPipeline.TEXTURED, THERMOMETER, x, y, 7, 13);
    }
}

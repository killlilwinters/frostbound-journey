package dev.frostbound.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Vanilla's little "now playing" slip, which can only name what vanilla itself is playing. It follows the same option. */
final class MusicToast implements Toast {
    private static final Identifier SLIP = Identifier.withDefaultNamespace("toast/now_playing");
    private static final Identifier NOTES = Identifier.withDefaultNamespace("icon/music_notes");
    private static final int HEIGHT = 30, INK = 0xFFD3D3D3, GOLD = 0xFFE8D08A;
    private final String title;
    private Visibility wanted = Visibility.SHOW;

    MusicToast(String title) { this.title = title; }

    static void draw(GuiGraphicsExtractor graphics, Font font, String title) {
        graphics.blitSprite(GuiPipeline.TEXTURED, SLIP, 0, 0, width(font, title), HEIGHT);
        graphics.blitSprite(GuiPipeline.TEXTURED, NOTES, 7, 7, 16, 16, GOLD);
        graphics.text(font, Component.translatable(title), 30, 11, INK);
    }

    private static int width(Font font, String title) { return 37 + font.width(Component.translatable(title)); }

    @Override
    public void update(ToastManager manager, long shown) {
        wanted = shown < 5000.0 * manager.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long shown) { draw(graphics, font, title); }

    @Override
    public Visibility getWantedVisibility() { return wanted; }

    @Override
    public int width() { return width(Minecraft.getInstance().font, title); }

    @Override
    public int height() { return HEIGHT; }

    @Override
    public float xPos(int screenWidth, float visible) { return width() * (visible - 1.0F); }
}

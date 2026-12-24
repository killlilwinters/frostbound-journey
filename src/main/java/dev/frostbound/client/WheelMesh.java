package dev.frostbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;

/** Boxes set round an axle and dressed in block textures at their usual scale, for wheels that turn. The wheel lies in the XY plane and its axle along Z. */
public record WheelMesh(PoseStack.Pose pose, VertexConsumer out, int light) {
    /** Cosine and sine of a turn round the axle. */
    public static float[] turn(float degrees) {
        float a = degrees * Mth.DEG_TO_RAD;
        return new float[] {Mth.cos(a), Mth.sin(a)};
    }

    /** A rim of {@code parts} straight pieces. */
    public void ring(float inner, float deep, float z0, float z1, int parts, TextureAtlasSprite skin) {
        float half = (float) Math.tan(Math.PI / parts) * (inner + deep);
        for (int i = 0; i < parts; i++) box(turn((i + 0.5F) * 360 / parts), -half, inner, z0, half, inner + deep, z1, skin);
    }

    public void box(float[] turn, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite skin) {
        for (float z = z0; z < z1 - 0.001F; z++) {
            float e = Math.min(z + 1, z1);
            for (float y = y0; y < y1 - 0.001F; y++) {
                float t = Math.min(y + 1, y1);
                quad(turn, skin, 1, 0, 0, e - z, t - y, x1, y, e, x1, y, z, x1, t, z, x1, t, e);
                quad(turn, skin, -1, 0, 0, e - z, t - y, x0, y, z, x0, y, e, x0, t, e, x0, t, z);
            }
            for (float x = x0; x < x1 - 0.001F; x++) {
                float s = Math.min(x + 1, x1);
                quad(turn, skin, 0, 1, 0, s - x, e - z, x, y1, e, s, y1, e, s, y1, z, x, y1, z);
                quad(turn, skin, 0, -1, 0, s - x, e - z, x, y0, z, s, y0, z, s, y0, e, x, y0, e);
            }
        }
        for (float y = y0; y < y1 - 0.001F; y++) {
            float t = Math.min(y + 1, y1);
            for (float x = x0; x < x1 - 0.001F; x++) {
                float s = Math.min(x + 1, x1);
                quad(turn, skin, 0, 0, 1, s - x, t - y, x, y, z1, s, y, z1, s, t, z1, x, t, z1);
                quad(turn, skin, 0, 0, -1, s - x, t - y, s, y, z0, x, y, z0, x, t, z0, s, t, z0);
            }
        }
    }

    private void quad(float[] turn, TextureAtlasSprite skin, float nx, float ny, float nz, float w, float h, float... p) {
        float[] u = {0, w, w, 0}, v = {h, h, 0, 0};
        float rx = nx * turn[0] - ny * turn[1], ry = nx * turn[1] + ny * turn[0];
        for (int i = 0; i < 4; i++) {
            float x = p[i * 3], y = p[i * 3 + 1];
            out.addVertex(pose, x * turn[0] - y * turn[1], x * turn[1] + y * turn[0], p[i * 3 + 2]).setColor(-1).setUv(skin.getU(u[i]), skin.getV(v[i]))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, rx, ry, nz);
        }
    }
}

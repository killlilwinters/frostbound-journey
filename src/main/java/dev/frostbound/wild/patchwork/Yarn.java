package dev.frostbound.wild.patchwork;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** A thread along any number of points, with four sides. Only ever loaded on a client. */
public final class Yarn {
    private static final RenderType WOOL = RenderTypes.entitySolid(Identifier.withDefaultNamespace("textures/block/white_wool.png"));
    private static final float PIXEL = 1 / 16F;

    private Yarn() {}

    /**
     * @param p the points, seen from where the pose is
     * @param half half its thickness, in blocks
     * @param color the color of its k-th piece
     */
    public static void draw(PoseStack pose, SubmitNodeCollector nodes, List<Vec3> p, float half, IntUnaryOperator color, int light) {
        if (p.size() < 2) return;
        List<Vec3> points = List.copyOf(p);
        nodes.submitCustomGeometry(pose, WOOL, (at, out) -> {
            Vec3[] a = corners(points, 0, half);
            for (int k = 0; k < points.size() - 1; k++) {
                Vec3[] b = corners(points, k + 1, half);
                float v = k % 8 * 2 * PIXEL, w = v + 2 * PIXEL;
                int light_ = color.applyAsInt(k), dark = shade(light_);
                for (int side = 0; side < 4; side++) {
                    int next = (side + 1) % 4, tone = side % 2 == 0 ? light_ : dark;
                    vertex(at, out, a[side], 0, v, tone, light);
                    vertex(at, out, a[next], PIXEL, v, tone, light);
                    vertex(at, out, b[next], PIXEL, w, tone, light);
                    vertex(at, out, b[side], 0, w, tone, light);
                }
                a = b;
            }
        });
    }

    private static int shade(int color) { return 0xFF000000 | (color >> 16 & 255) * 4 / 5 << 16 | (color >> 8 & 255) * 4 / 5 << 8 | (color & 255) * 4 / 5; }

    private static Vec3[] corners(List<Vec3> p, int k, float half) {
        Vec3 along = p.get(Math.min(k + 1, p.size() - 1)).subtract(p.get(Math.max(k - 1, 0)));
        along = along.lengthSqr() < 1.0E-8 ? new Vec3(1, 0, 0) : along.normalize();
        Vec3 one = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(half), two = along.cross(one).normalize().scale(half);
        Vec3 m = p.get(k);
        return new Vec3[] {m.add(one).add(two), m.subtract(one).add(two), m.subtract(one).subtract(two), m.add(one).subtract(two)};
    }

    private static void vertex(PoseStack.Pose at, VertexConsumer out, Vec3 p, float u, float v, int color, int light) {
        out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 1, 0);
    }
}

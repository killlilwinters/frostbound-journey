package dev.frostbound.wild.tinsel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Something long and limp between two ends: it joins both of them and hangs by its weight. Only ever loaded on a client. */
public final class Cord {
    private Cord() {}

    /**
     * How far the middle of a cord hangs down, if it is so long and its ends are so far apart. For a flat arc its length is the distance and eight thirds of the square of the sag over the distance.
     */
    public static double sag(double length, double apart) { return length <= apart ? 0.02 : Math.min(length / 2, Math.sqrt(0.375 * Math.max(apart, 0.2) * (length - apart))); }

    /**
     * @param from one end, seen from where the pose is
     * @param sag how far its middle hangs below the straight line
     * @param sway how far its middle is blown aside
     * @param share how much of it is drawn, beginning with {@code from}: two who hold the same rope each draw a half
     * @param half half its width, in blocks
     * @param ribbons two crossed ribbons like the vines of the forest, or else a rope with four sides
     */
    public static void draw(PoseStack pose, SubmitNodeCollector nodes, Identifier texture, Vec3 from, Vec3 to, double sag, Vec3 sway, float share, float half, boolean ribbons, int light) {
        double length = to.subtract(from).length();
        if (length < 0.02) return;
        int pieces = Math.clamp((int) Math.ceil((length + sag) * 2.5 * share), 2, 48);
        Vec3[] p = new Vec3[pieces + 1];
        for (int k = 0; k <= pieces; k++) {
            double t = share * k / pieces, bow = 4 * t * (1 - t);
            p[k] = from.lerp(to, t).add(sway.scale(bow)).subtract(0, sag * bow, 0);
        }
        nodes.submitCustomGeometry(pose, ribbons ? RenderTypes.entityCutout(texture) : RenderTypes.entitySolid(texture), (at, out) -> {
            Vec3[] a = across(p, 0, half);
            float v = 0;
            for (int k = 0; k < pieces; k++) {
                Vec3[] b = across(p, k + 1, half);
                float w = v + (float) p[k + 1].distanceTo(p[k]);
                if (ribbons) for (int side = 0; side < 2; side++) strip(at, out, p[k].subtract(a[side]), p[k].add(a[side]), p[k + 1].subtract(b[side]), p[k + 1].add(b[side]), 0, 1, v, w, -1, light);
                else for (int side = 0; side < 4; side++) {
                    Vec3 a0 = corner(p[k], a, side), a1 = corner(p[k], a, side + 1), b0 = corner(p[k + 1], b, side), b1 = corner(p[k + 1], b, side + 1);
                    strip(at, out, a0, a1, b0, b1, 0, 0.25F, v, w, side % 2 == 0 ? -1 : 0xFFC8C8C8, light);
                }
                a = b;
                v = w;
            }
        });
    }

    /** Two directions across the cord at one of its points, as long as it is wide. */
    private static Vec3[] across(Vec3[] p, int k, float half) {
        Vec3 along = p[Math.min(k + 1, p.length - 1)].subtract(p[Math.max(k - 1, 0)]).normalize();
        Vec3 one = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 1).normalize() : new Vec3(0, 1, 0)).normalize(), two = along.cross(one).normalize();
        return new Vec3[] {one.scale(half), two.scale(half)};
    }

    private static Vec3 corner(Vec3 p, Vec3[] across, int side) {
        int k = side % 4;
        return p.add(across[0].scale(k == 0 || k == 3 ? 1 : -1)).add(across[1].scale(k < 2 ? 1 : -1));
    }

    private static void strip(PoseStack.Pose at, VertexConsumer out, Vec3 a0, Vec3 a1, Vec3 b0, Vec3 b1, float u0, float u1, float v, float w, int color, int light) {
        vertex(at, out, a0, u0, v, color, light);
        vertex(at, out, a1, u1, v, color, light);
        vertex(at, out, b1, u1, w, color, light);
        vertex(at, out, b0, u0, w, color, light);
    }

    private static void vertex(PoseStack.Pose at, VertexConsumer out, Vec3 p, float u, float v, int color, int light) {
        out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 1, 0);
    }
}

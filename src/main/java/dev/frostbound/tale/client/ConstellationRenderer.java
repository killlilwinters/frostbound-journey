package dev.frostbound.tale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.tale.TelescopeBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The golden constellation a telescope calls up: stars one after the other along an arch across the sky, joined by thin lines, with a soft band of light behind them. */
final class ConstellationRenderer implements BlockEntityRenderer<TelescopeBlock.Sky, ConstellationRenderer.State> {
    private static final int GOLD = 0xFFD27A, PALE = 0xFFF2C8, STARS = 11, STEPS = 44;
    private static final float REACH = 190.0F, HEIGHT = 92.0F;

    static final class State extends BlockEntityRenderState {
        float shown, time, dx, dz;
        Vec3 eye = Vec3.ZERO;
    }

    ConstellationRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 256; }
    @Override public AABB getRenderBoundingBox(TelescopeBlock.Sky sky) { return new AABB(sky.getBlockPos()).inflate(REACH, HEIGHT * 2, REACH); }

    @Override
    public void extractRenderState(TelescopeBlock.Sky sky, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(sky, state, partialTick, camera, breaking);
        long now = sky.getLevel() == null ? 0 : sky.getLevel().getGameTime();
        float left = sky.until() - now - partialTick, gone = TelescopeBlock.MINUTE - left;
        state.shown = left <= 0 || gone < 0 ? 0 : Math.min(1, gone / 60) * Math.min(1, left / 80);
        state.time = gone;
        state.dx = sky.dx();
        state.dz = sky.dz();
        state.eye = camera.subtract(Vec3.atLowerCornerOf(sky.getBlockPos()));
    }

    /** A point of the arch, t from 0 at the eyepiece to 1 where it points to. */
    private static Vec3 arch(State s, double t) {
        if (s.dx == 0 && s.dz == 0) return new Vec3(0.5 + 6 * Math.sin(t * 7), 1 + 230 * t, 0.5 + 6 * Math.cos(t * 7) - 6);
        double out = REACH * t, up = 1.2 + HEIGHT * Math.sin(Math.PI * Math.min(1, 0.06 + 0.86 * t)) * Math.min(1, t * 3.2);
        return new Vec3(0.5 + s.dx * out, up, 0.5 + s.dz * out);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.shown <= 0) return;
        nodes.submitCustomGeometry(pose, RenderTypes.lightning(), (at, out) -> {
            double grown = Math.clamp(state.time / 70.0, 0.0, 1.0);
            Vec3 before = arch(state, 0);
            for (int k = 1; k <= STEPS && (double) k / STEPS <= grown; k++) {
                Vec3 next = arch(state, (double) k / STEPS);
                float pulse = 0.7F + 0.3F * Mth.sin((state.time - k * 5) * 0.09F);
                band(at, out, state, before, next, 2.6F, ARGB.color((int) (26 * state.shown * pulse), GOLD));
                band(at, out, state, before, next, 0.9F, ARGB.color((int) (52 * state.shown * pulse), GOLD));
                before = next;
            }
            Vec3 last = null;
            for (int k = 0; k < STARS; k++) {
                double t = (k + 0.6) / STARS;
                if (t > grown) break;
                double off = k == STARS - 1 ? 0 : 5.5 * Math.sin(k * 2.4), lift = k == STARS - 1 ? 0 : 4.5 * Math.cos(k * 1.7);
                Vec3 p = arch(state, t).add(-state.dz * off, lift, state.dx * off);
                if (last != null) band(at, out, state, last, p, 0.22F, ARGB.color((int) (190 * state.shown), PALE));
                float twinkle = 0.8F + 0.2F * Mth.sin(state.time * 0.13F + k * 1.9F), size = (k == STARS - 1 ? 5.0F : 1.8F + k % 3 * 0.6F) * twinkle;
                star(at, out, state, p, size, ARGB.color((int) (235 * state.shown), PALE));
                last = p;
            }
        });
    }

    /** A strip from a to b that always shows its face to whoever looks, transparent toward both edges. */
    private static void band(PoseStack.Pose at, VertexConsumer out, State s, Vec3 a, Vec3 b, float half, int color) {
        Vec3 along = b.subtract(a), side = along.cross(s.eye.subtract(a)).normalize().scale(half);
        int clear = ARGB.color(0, color & 0xFFFFFF);
        for (int way = -1; way <= 1; way += 2) {
            Vec3 e = side.scale(way);
            quad(at, out, a, b, b.add(e), a.add(e), color, clear);
        }
    }

    /** Four long points and a bright middle, like the stars on a chart. */
    private static void star(PoseStack.Pose at, VertexConsumer out, State s, Vec3 p, float size, int color) {
        Vec3 look = s.eye.subtract(p).normalize(), right = look.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(look).normalize();
        for (int k = 0; k < 4; k++) {
            Vec3 tip = (k % 2 == 0 ? right : up).scale(k < 2 ? size : -size), side = (k % 2 == 0 ? up : right).scale(size * 0.16);
            quad(at, out, p.add(side), p.subtract(side), p.add(tip), p.add(tip), color, color);
        }
    }

    private static void quad(PoseStack.Pose at, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int near, int far) {
        out.addVertex(at, (float) a.x, (float) a.y, (float) a.z).setColor(near);
        out.addVertex(at, (float) b.x, (float) b.y, (float) b.z).setColor(near);
        out.addVertex(at, (float) c.x, (float) c.y, (float) c.z).setColor(far);
        out.addVertex(at, (float) d.x, (float) d.y, (float) d.z).setColor(far);
    }
}

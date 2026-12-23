package dev.frostbound.tale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.frostbound.tale.LighthouseBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two shafts of warm light that go round once in sixteen seconds and fade out in the falling snow. */
final class LighthouseRenderer implements BlockEntityRenderer<LighthouseBlock.Lens, LighthouseRenderer.State> {
    private static final int ROUND = 320, WARM = 0xFFD98A;
    private static final float LENGTH = 40.0F;

    static final class State extends BlockEntityRenderState {
        float turn;
    }

    LighthouseRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 256; }
    @Override public AABB getRenderBoundingBox(LighthouseBlock.Lens lens) { return new AABB(lens.getBlockPos()).inflate(LENGTH, 6.0, LENGTH); }

    @Override
    public void extractRenderState(LighthouseBlock.Lens lens, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(lens, state, partialTick, camera, breaking);
        long time = lens.getLevel() == null ? 0 : lens.getLevel().getGameTime();
        state.turn = (Math.floorMod(time, ROUND) + partialTick) * 360.0F / ROUND;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotateDegrees(Axis.YP, state.turn);
        nodes.submitCustomGeometry(pose, RenderTypes.lightning(), (at, out) -> {
            for (int way = -1; way <= 1; way += 2) {
                // shafts inside shafts: dense in the middle, no edge to be seen
                for (int k = 0; k < 4; k++) shaft(at, out, way, 0.14F + 0.10F * k, 0.8F + 0.75F * k, LENGTH - 5.0F * k, 40 - 7 * k);
            }
        });
        pose.popPose();
    }

    private static void shaft(PoseStack.Pose at, VertexConsumer out, int way, float near, float far, float length, int alpha) {
        int lit = ARGB.color(alpha, WARM), dark = ARGB.color(0, WARM);
        float a = 0.5F * way, b = length * way;
        float[][] corner = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            float[] p = corner[i], q = corner[(i + 1) % 4];
            out.addVertex(at, a, p[0] * near, p[1] * near).setColor(lit);
            out.addVertex(at, a, q[0] * near, q[1] * near).setColor(lit);
            out.addVertex(at, b, q[0] * far, q[1] * far).setColor(dark);
            out.addVertex(at, b, p[0] * far, p[1] * far).setColor(dark);
        }
    }
}

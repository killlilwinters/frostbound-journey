package dev.frostbound.sweet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.client.ClientFrostState;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.sweet.SweetModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.joml.Vector3f;

/** Shafts of golden light, and a few green ones, that fan out from one place high up in the sky. Each has a soft edge, fades out before it reaches the snow and has a rhythm of its own. */
final class CelestialBeamRenderer implements BlockEntityRenderer<SweetModule.BeamEntity, CelestialBeamRenderer.State> {
    /** The game's own beam of light, stretched. */
    private static final Identifier LIGHT = Identifier.withDefaultNamespace("textures/entity/beacon/beacon_beam.png");
    private static final int SHAFTS = 13, GOLD = 0xFFD070, GREEN = 0x8FE6A8;
    private static final float HIGH = 118;

    static final class State extends BlockEntityRenderState {
        double time;                                              // not wrapped: as exact after years as on the first day
        float strength;
        boolean free;
        Vec3 eye = Vec3.ZERO;
    }

    CelestialBeamRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 384; }
    @Override public AABB getRenderBoundingBox(SweetModule.BeamEntity beam) { return new AABB(beam.getBlockPos()).inflate(16, 0, 16).expandTowards(0, HIGH, 0); }

    @Override
    public void extractRenderState(SweetModule.BeamEntity beam, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(beam, state, partialTick, camera, breaking);
        Level level = beam.getLevel();
        state.time = level == null ? 0 : level.getGameTime() + (double) partialTick;
        state.free = ClientFrostState.state().liberated();
        // by day the sky is brighter than any beam, so only a breath of it is left
        float sun = level == null ? 180 : level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, Vec3.atCenterOf(beam.getBlockPos()));
        float night = 0.45F + 0.55F * Math.clamp(0.5F - 2.2F * Mth.cos(sun * Mth.DEG_TO_RAD), 0F, 1F);
        state.strength = (state.free ? 2.4F : 1.6F) * night;
        state.eye = camera.subtract(Vec3.atBottomCenterOf(beam.getBlockPos()));
    }

    private static float hash(int i, int k) {
        return Mth.frac(Mth.sin(i * 12.9898F + k * 78.233F) * 43758.547F);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0, 0.5F);
        nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(LIGHT, true), (at, out) -> {
            for (int i = 0; i < SHAFTS; i++) shaft(at, out, state, i);
        });
        pose.popPose();
    }

    private static void shaft(PoseStack.Pose at, VertexConsumer out, State state, int i) {
        boolean middle = i < 2;
        float angle = i * 2.399963F + (float) Math.sin(state.time * 0.0021 + i) * 0.12F, spread = middle ? 0.6F : 4.5F + 11.0F * hash(i, 1);
        Vector3f foot = new Vector3f(Mth.cos(angle) * spread, -0.6F, Mth.sin(angle) * spread), head = new Vector3f(Mth.cos(angle) * spread * 0.14F, HIGH, Mth.sin(angle) * spread * 0.14F);
        // turned to the eye round its own axis, like the beam of a beacon seen from anywhere
        Vector3f axis = new Vector3f(head).sub(foot), toEye = new Vector3f((float) state.eye.x, (float) state.eye.y, (float) state.eye.z).sub(foot);
        Vector3f side = axis.cross(toEye, new Vector3f());
        if (side.lengthSquared() < 1e-4F) return;
        side.normalize();
        float wide = middle ? 3.2F + i * 2.2F : 1.2F + 2.1F * hash(i, 2), slow = (float) (0.72 + 0.28 * Math.sin(state.time * (0.011 + 0.013 * hash(i, 3)) + i * 1.7));
        if (!state.free) {                                                                   // now and then one of them goes out for a moment
            double beat = Math.sin(state.time * 0.043 + i * 2.9) * Math.sin(state.time * 0.017 + i);
            if (beat > 0.72) slow *= (float) Math.max(0.15, 1 - (beat - 0.72) * 5);
        }
        float full = (middle ? 58 - 16 * i : 40 + 26 * hash(i, 4)) * slow * state.strength;
        int colour = i % 4 == 3 ? GREEN : GOLD;
        float[] up = {0, 0.045F, 0.16F, 0.45F, 0.8F, 1}, much = {0, 0.62F, 1, 0.85F, 0.4F, 0};
        for (int k = 0; k + 1 < up.length; k++) for (int half = -1; half <= 1; half += 2) {
            Vector3f a = new Vector3f(foot).lerp(head, up[k]), b = new Vector3f(foot).lerp(head, up[k + 1]);
            float wa = wide * (1 - 0.72F * up[k]) * half, wb = wide * (1 - 0.72F * up[k + 1]) * half;
            int la = ARGB.color(Math.clamp((int) (full * much[k]), 0, 255), colour), lb = ARGB.color(Math.clamp((int) (full * much[k + 1]), 0, 255), colour), none = ARGB.color(0, colour);
            Vector3f ea = new Vector3f(side).mul(wa).add(a), eb = new Vector3f(side).mul(wb).add(b);
            if (half > 0) {
                vertex(at, out, a, la, 0.5F); vertex(at, out, ea, none, 1); vertex(at, out, eb, none, 1); vertex(at, out, b, lb, 0.5F);
            } else {
                vertex(at, out, ea, none, 0); vertex(at, out, a, la, 0.5F); vertex(at, out, b, lb, 0.5F); vertex(at, out, eb, none, 0);
            }
        }
    }

    private static void vertex(PoseStack.Pose at, VertexConsumer out, Vector3f p, int colour, float u) {
        out.addVertex(at, p.x, p.y, p.z).setColor(colour).setUv(u, p.y / 24).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0, 1, 0);
    }

    /** Golden dust that rises in the light. It climbs slowly now, and fast once the sky is open. */
    static void sparkle(BlockEntity beam) {
        Level level = beam.getLevel();
        if (level == null) return;
        var random = level.getRandom();
        boolean free = ClientFrostState.state().liberated();
        for (int i = 0; i < (free ? 8 : 4); i++) {
            double r = 11 * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Mth.TWO_PI, y = random.nextDouble() * random.nextDouble() * 34;
            level.addAlwaysVisibleParticle(ModParticles.HEAVEN_DUST.get(), beam.getBlockPos().getX() + 0.5 + Math.cos(a) * r * (1 - y / 60), beam.getBlockPos().getY() + 0.2 + y, beam.getBlockPos().getZ() + 0.5 + Math.sin(a) * r * (1 - y / 60),
                    (random.nextDouble() - 0.5) * 0.01, (free ? 0.09 : 0.03) + random.nextDouble() * 0.03, (random.nextDouble() - 0.5) * 0.01);
        }
    }
}

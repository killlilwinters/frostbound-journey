package dev.frostbound.isle.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.frostbound.Frostbound;
import dev.frostbound.client.ClientFrostState;
import dev.frostbound.client.ShaderPacks;
import dev.frostbound.network.AuroraLightsPayload;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The light of the aurora lamps. Two sheaves of coloured shafts go round from each of them, and whoever stands in their way sees the lamp flash. A lamp can be seen from far beyond the
 * land that is drawn: the haze there does not reach it (aurora_light.vsh), but a hill or a church in front of it hides it.
 */
public final class AuroraBeams {
    /** Once round, in ticks. */
    private static final int ROUND = 480;
    private static final float LENGTH = 176;
    /** The colours of the aurora from one side of a sheaf to the other. */
    private static final int[] COLOURS = {0x4FE0C8, 0x7CF0A0, 0xC8F6D0, 0xE6A6E8, 0xB07CF0};
    private static @Nullable AuroraLightsPayload lights;
    private static final Map<Optional<OitStage>, RenderPipeline> PIPELINES = new ConcurrentHashMap<>();
    /** Like the light of a lightning bolt, but it hides nothing: neither the star it comes from nor the shafts behind it. */
    private static final RenderType LIGHT = RenderType.create("aurora_light", RenderSetup.builder(AuroraBeams::pipeline).sortOnUpload().createRenderSetup());

    /** The same light, for the curtains in the sky and the ghost ship. */
    public static final RenderType CURTAIN = RenderType.create("aurora_curtain", RenderSetup.builder(AuroraBeams::pipeline).createRenderSetup());

    private AuroraBeams() {}

    public static void accept(AuroraLightsPayload payload) { lights = payload; }

    public static void install(IEventBus bus) { bus.addListener(AuroraBeams::draw); }

    public static void pipelines(RegisterRenderPipelinesEvent event) { event.registerDynamicPipelines((registrar, context) -> registrar.registerOit(AuroraBeams::pipeline)); }

    private static RenderPipeline pipeline(@Nullable OitStage stage) {
        return PIPELINES.computeIfAbsent(Optional.ofNullable(stage), s -> ShaderPacks.light(RenderPipelines.finishDynamicPipeline(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader(Frostbound.id("core/aurora_light")).withFragmentShader("core/rendertype_lightning").withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS).withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            Frostbound.id("aurora_light"), true, stage, plain -> plain.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)), layered -> layered.withShaderDefine("OIT_ADDITIVE"), null, (String) null)));
    }

    /** By day the sky is brighter than any lamp, and a blizzard takes some of their light. */
    static float night(ClientLevel level, Vec3 eye) {
        float sun = level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, eye), night = 0.42F + 0.58F * Math.clamp(0.5F - 2.2F * Mth.cos(sun * Mth.DEG_TO_RAD), 0F, 1F);
        return ClientFrostState.blizzard() ? night * 0.6F : night;
    }

    private static void draw(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || lights == null || lights.stars().isEmpty() || !lights.dimension().equals(level.dimension())) return;
        Vec3 eye = event.getLevelRenderState().cameraRenderState.pos;
        double time = level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float night = night(level, eye);
        for (BlockPos star : lights.stars()) {
            Vec3 way = Vec3.atCenterOf(star).subtract(eye);
            float strength = night;
            var pose = event.getPoseStack();
            pose.pushPose();
            // A shader pack cuts off what stands too far away. There it comes nearer and is smaller by as much, but stays behind all the land that is drawn.
            float near = ShaderPacks.on() ? (float) Math.min(1, mc.options.getEffectiveRenderDistance() * 48 / way.length()) : 1;
            pose.translate(way.x * near, way.y * near, way.z * near);
            pose.scale(near, near, near);
            Vector3f toEye = new Vector3f((float) -way.x, (float) -way.y, (float) -way.z);
            float turn = (float) ((time + Math.floorMod(star.getX() * 31L + star.getZ() * 17L, ROUND)) % ROUND) / ROUND * Mth.TWO_PI;
            event.getSubmitNodeCollector().submitCustomGeometry(pose, LIGHT, (at, out) -> lamp(at, out, toEye, turn, (float) time, strength));
            pose.popPose();
        }
    }

    private static void lamp(PoseStack.Pose at, VertexConsumer out, Vector3f eye, float turn, float time, float strength) {
        float far = eye.length();
        // seen from the ground close by, the shafts pass overhead; from out at sea they sweep across
        for (int way = 0; way < 2; way++) for (int i = 0; i < COLOURS.length; i++) {
            float aside = (i - 2) * 0.052F + 0.012F * Mth.sin(time * 0.011F + i * 1.9F), angle = turn + way * Mth.PI + aside, dip = -0.015F + 0.02F * Mth.sin(time * 0.007F + i * 2.6F + way);
            float beat = 0.8F + 0.2F * Mth.sin(time * (0.031F + 0.006F * i) + i * 2.1F + way * 1.3F);
            shaft(at, out, eye, new Vector3f(Mth.cos(angle), dip, Mth.sin(angle)).normalize(), COLOURS[i], (i == 2 ? 78 : 62) * beat * strength, i == 2 ? 1.2F : 1);
        }
        // how nearly one of the sheaves points at the eye
        float bearing = (float) Math.atan2(eye.z, eye.x) - turn, off = Math.abs(Mth.sin(bearing)), flash = Mth.square(Math.clamp(1 - off / 0.2F, 0F, 1F));
        float size = Math.max(3.2F, far * 0.0085F) * Math.clamp(far / 16F, 0.45F, 1F);                       // in the lamp room it is the star that one looks at
        glow(at, out, eye, size * (1.7F + 2.2F * flash), 0x57D8C6, (70 + 90 * flash) * strength);
        glow(at, out, eye, size * (0.7F + 0.8F * flash), 0xD8FFF0, (120 + 110 * flash) * strength);
    }

    /** One shaft, turned to the eye round its own axis. Soft at the sides, and gone at its end. */
    private static void shaft(PoseStack.Pose at, VertexConsumer out, Vector3f eye, Vector3f axis, int colour, float full, float wide) {
        Vector3f side = axis.cross(eye, new Vector3f());
        if (side.lengthSquared() < 1e-3F) return;
        side.normalize();
        float[] along = {0.004F, 0.03F, 0.1F, 0.22F, 0.4F, 0.62F, 0.82F, 1}, much = {0.4F, 1, 0.86F, 0.66F, 0.44F, 0.24F, 0.09F, 0};
        for (int k = 0; k + 1 < along.length; k++) for (int half = -1; half <= 1; half += 2) {
            float ra = along[k] * LENGTH, rb = along[k + 1] * LENGTH, wa = wide * (0.5F + 0.062F * ra) * half, wb = wide * (0.5F + 0.062F * rb) * half;
            int la = ARGB.color(Math.clamp((int) (full * much[k]), 0, 255), colour), lb = ARGB.color(Math.clamp((int) (full * much[k + 1]), 0, 255), colour), none = ARGB.color(0, colour);
            Vector3f a = new Vector3f(axis).mul(ra), b = new Vector3f(axis).mul(rb), ea = new Vector3f(side).mul(wa).add(a), eb = new Vector3f(side).mul(wb).add(b);
            if (half > 0) { put(at, out, a, la); put(at, out, ea, none); put(at, out, eb, none); put(at, out, b, lb); }
            else { put(at, out, ea, none); put(at, out, a, la); put(at, out, b, lb); put(at, out, eb, none); }
        }
    }

    static void glow(PoseStack.Pose at, VertexConsumer out, Vector3f eye, float size, int colour, float full) {
        Vector3f way = new Vector3f(eye).normalize(), right = new Vector3f(0, 1, 0).cross(way);
        if (right.lengthSquared() < 1e-4F) right.set(1, 0, 0);
        right.normalize();
        Vector3f up = new Vector3f(way).cross(right), middle = new Vector3f(way).mul(1.2F);
        int none = ARGB.color(0, colour), lit = ARGB.color(Math.clamp((int) full, 0, 255), colour), half = ARGB.color(Math.clamp((int) (full * 0.3F), 0, 255), colour);
        int n = 20;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n;
            Vector3f p = new Vector3f(right).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a))), q = new Vector3f(right).mul(Mth.cos(b)).add(new Vector3f(up).mul(Mth.sin(b)));
            Vector3f pi = new Vector3f(p).mul(size * 0.45F).add(middle), qi = new Vector3f(q).mul(size * 0.45F).add(middle), po = p.mul(size).add(middle), qo = q.mul(size).add(middle);
            put(at, out, middle, lit); put(at, out, pi, half); put(at, out, qi, half); put(at, out, middle, lit);
            put(at, out, pi, half); put(at, out, po, none); put(at, out, qo, none); put(at, out, qi, half);
        }
    }

    private static void put(PoseStack.Pose at, VertexConsumer out, Vector3f p, int colour) { out.addVertex(at, p.x, p.y, p.z).setColor(colour); }
}

package dev.frostbound.realm.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.frostbound.Frostbound;
import dev.frostbound.client.ClientFrostState;
import dev.frostbound.client.ShaderPacks;
import dev.frostbound.isle.client.AuroraBeams;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Draw over the vanilla star field in the color-only sky pass, independent of terrain transparency mode. Santa's realm always has its
 * aurora. The Overworld has one on clear nights while the winter is cursed, and all year round over the coldest biomes.
 */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class AuroraSky implements CustomSkyboxRenderer {
    private static final int SEGMENTS = 360;
    private static final int LAYERS = 4, BANDS = 4;
    private static final int VERTICES = (SEGMENTS + 1) * 2;
    private static final RenderPipeline CURTAIN = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Frostbound.id("pipeline/aurora"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_STRIP).withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();
    private final Matrix4f transform = new Matrix4f();
    private final Vector4f tint = new Vector4f();
    private GpuBuffer curtains;
    private Line[][] lines;
    private boolean disabled;
    private float strength;
    private long lastFrame;
    /** The deep blue the Overworld's night takes on under an aurora, and how much of it is up there right now. */
    private static final Vector3fc NIGHT_BLUE = new Vector3f(.055F, .085F, .20F);
    private float blue;

    public AuroraSky(IEventBus modBus) {
        DeferredRegister<CustomSkyboxRenderer> skies = DeferredRegister.create(
                NeoForgeClientRegistries.Keys.CUSTOM_SKYBOX_RENDERER, Frostbound.MODID);
        skies.register("aurora", () -> this);
        skies.register(modBus);
        modBus.addListener((RegisterRenderPipelinesEvent e) -> e.registerStaticPipeline(CURTAIN, RenderPassLayouts.COLOR_ONLY));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (blue < .02F || e.getCamera().getFogType() == FogType.WATER || e.getCamera().getFogType() == FogType.LAVA) return;
            e.setRed(e.getRed() + NIGHT_BLUE.x() * blue * .8F);
            e.setGreen(e.getGreen() + NIGHT_BLUE.y() * blue * .8F);
            e.setBlue(e.getBlue() + NIGHT_BLUE.z() * blue * .8F);
        });
        NeoForge.EVENT_BUS.addListener(this::overPack);
        NeoForge.EVENT_BUS.addListener((ClientStoppingEvent e) -> {
            if (curtains != null) curtains.close();
        });
    }

    /** Smooth ups and downs around the horizon, -1 to 1, that meet again after a full circle. */
    private static double wave(double a, int layer) {
        return .5 * Math.sin(a * 2 + layer * 2.3) + .32 * Math.sin(a * 5 - layer * 1.1) + .18 * Math.sin(a * 9 + layer * 4.7);
    }

    /** One upright line of a curtain: where it stands, and how high and in which color it goes from below its hem up to the tips of its rays. */
    private record Line(float x, float z, float[] high, int[] color) {}

    // Each curtain is a green hem that fades below, runs through teal into violet and ends in rays of uneven height. The highest is all violet.
    // It is torn into a few long ribbons, with dark sky between them.
    private static Line line(int layer, int i) {
        double a = Math.TAU * i / SEGMENTS;
        double fold = Math.sin(a * 5 + layer) + .5 * Math.sin(a * 11 - layer);
        double radius = 78 - 13 * layer + fold * 6;
        float hem = (float) (15 + 11 * layer + 7 * Math.sin(a * 3 + layer) + 3 * fold);
        double ribbon = Math.clamp(wave(a, layer) * 1.9 + .5, 0, 1);
        ribbon *= ribbon * (3 - 2 * ribbon);
        int j = i % SEGMENTS;       // rays, the same at both ends of the circle
        double ray = .62 + .38 * Math.sin(j * 2.399 + layer) * Math.sin(j * .73);
        float tall = (float) (15 + 13 * ray + 5 * wave(a, layer + 3));
        int bright = (int) ((layer == 3 ? 120 : 205) * ribbon * (.45 + .55 * ray)), middle = (int) (bright * .55), upper = (int) (bright * .42);
        int low = layer == 3 ? 0x6d62c9 : 0x52dc9c, mid = layer == 3 ? 0x8a5ccb : 0x3f9fb4;
        return new Line((float) (radius * Math.cos(a)), (float) (radius * Math.sin(a)), new float[] {hem - 4, hem, hem + tall * .4F, hem + tall * .85F, hem + tall * 1.7F},
            new int[] {low, bright << 24 | low, middle << 24 | mid, upper << 24 | 0x8a5ccb, 0x7a4fb8});
    }

    private static GpuBuffer build() {
        var format = DefaultVertexFormat.POSITION_COLOR;
        try (var bytes = ByteBufferBuilder.exactlySized(format.getVertexSize() * VERTICES * LAYERS * BANDS)) {
            var builder = new BufferBuilder(bytes, PrimitiveTopology.TRIANGLE_STRIP, format);
            for (int layer = 0; layer < LAYERS; layer++) for (int band = 0; band < BANDS; band++) for (int i = 0; i <= SEGMENTS; i++) {
                Line l = line(layer, i);
                builder.addVertex(l.x, l.high[band], l.z).setColor(l.color[band]);
                builder.addVertex(l.x, l.high[band + 1], l.z).setColor(l.color[band + 1]);
            }
            try (var mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "Frostbound aurora", 32, mesh.vertexBuffer());
            }
        }
    }

    /** A shader pack paints a sky of its own over ours. So there the curtains hang in the world, behind all the land that is drawn. */
    private void overPack(SubmitCustomGeometryEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !ShaderPacks.on()) return;
        boolean overworld = level.dimension() == Level.OVERWORLD;
        if (!overworld && level.dimension() != RealmModule.REALM || overworld && underground(level)) return;
        float power = overworld ? overBiome(level) * Math.clamp(event.getLevelRenderState().skyRenderState.starBrightness * 2.2F - .1F, 0, 1) : 1;
        float seen = (1 - dev.frostbound.client.BlizzardClient.whiteout()) * power, high = overworld ? 1.25F : 1;
        if (seen < .02F) return;
        if (lines == null) {
            lines = new Line[LAYERS][SEGMENTS + 1];
            for (int layer = 0; layer < LAYERS; layer++) for (int i = 0; i <= SEGMENTS; i++) lines[layer][i] = line(layer, i);
        }
        double time = (level.getGameTime() + (double) event.getLevelRenderState().worldPartialTicks) / 20;
        float far = Minecraft.getInstance().options.getEffectiveRenderDistance() * .5F;
        var pose = event.getPoseStack();
        for (int layer = 0; layer < LAYERS; layer++) {
            Line[] curtain = lines[layer];
            float wave = (float) Math.sin(time * .13 + layer * 2.1), alpha = Math.min(1, (.79F + .16F * wave) * seen);
            pose.pushPose();
            pose.rotate(com.mojang.math.Axis.YP, (float) (time * (layer == 1 ? -.009 : .006 + .002 * layer)));
            pose.scale(far, far * high * (1 + .10F * wave), far);
            event.getSubmitNodeCollector().submitCustomGeometry(pose, AuroraBeams.CURTAIN, (at, out) -> {
                for (int i = 0; i < SEGMENTS; i++) {
                    Line a = curtain[i], b = curtain[i + 1];
                    if ((a.color[1] | b.color[1]) >>> 24 == 0) continue;                 // the dark sky between two ribbons
                    for (int band = 0; band < BANDS; band++) {
                        put(at, out, a, band, alpha);                                    // the side that is seen from below
                        put(at, out, b, band, alpha);
                        put(at, out, b, band + 1, alpha);
                        put(at, out, a, band + 1, alpha);
                    }
                }
            });
            pose.popPose();
        }
    }

    private static void put(PoseStack.Pose at, VertexConsumer out, Line l, int k, float alpha) {
        out.addVertex(at, l.x, l.high[k], l.z).setColor((int) ((l.color[k] >>> 24) * alpha) << 24 | l.color[k] & 0xFFFFFF);
    }

    /** How strong the Overworld's aurora is here; it swells and fades over a few seconds when the traveller crosses into another biome. */
    private float overBiome(ClientLevel level) {
        var biome = level.getBiome(Minecraft.getInstance().gameRenderer.mainCamera().blockPosition());
        float target = biome.is(FrostboundBiomes.MIDNIGHT_ASTRAL_SNOWFIELD) || biome.is(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE) || biome.is(FrostboundBiomes.ASTRAL_OBSERVATORY_PEAKS) ? 1.15F
            : biome.is(FrostboundBiomes.AURORA_GLACIER) || biome.is(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS) || biome.is(FrostboundBiomes.SHATTERED_ORNAMENT_PEAKS) ? 1
            : ClientFrostState.state().liberated() ? 0 : .7F;
        long now = System.nanoTime();
        float step = Math.min((now - lastFrame) / 4e9F, 1);
        lastFrame = now;
        strength += Math.clamp(target - strength, -step, step);
        return strength;
    }

    private static boolean underground(ClientLevel level) {
        var eye = Minecraft.getInstance().gameRenderer.mainCamera().blockPosition();
        return eye.getY() < 46 && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eye) == 0;
    }

    @Override
    public boolean renderSky(RenderPass pass, LevelRenderState level, SkyRenderState sky, Matrix4fc view) {
        var vanilla = Minecraft.getInstance().levelRenderer.skyRenderer();
        if (disabled || vanilla == null) return false;
        boolean overworld = Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == Level.OVERWORLD;
        if (overworld && underground(Minecraft.getInstance().level)) {
            blue = 0;
            return true;                                             // at the far end of a great cavern there is darkness, not the sky
        }
        float power = overworld ? overBiome(Minecraft.getInstance().level) * Math.clamp(sky.starBrightness * 2.2F - .1F, 0, 1) : 1;
        blue = overworld ? power : 0;
        if (power < .02F) return false;
        if (overworld) sky.skyColor = new Vector3f(NIGHT_BLUE).mul(power).add(sky.skyColor);
        vanilla.render(sky, pass, level.cameraRenderState.fogData.color);
        if (ShaderPacks.on()) return true;                           // see overPack
        try {
            if (curtains == null) curtains = build();
            pass.setPipeline(RenderSystem.getCompiledPipeline(CURTAIN, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setVertexBuffer(0, curtains.slice());
            float seen = (1 - dev.frostbound.client.BlizzardClient.whiteout()) * power, high = overworld ? 1.25F : 1;
            double time = (level.gameTime + (double) level.worldPartialTicks) / 20;
            for (int i = 0; i < LAYERS; i++) {
                float wave = (float) Math.sin(time * .13 + i * 2.1);
                transform.set(view).rotateY((float) (time * (i == 1 ? -.009 : .006 + .002 * i))).scale(1, high * (1 + .10F * wave), 1);
                tint.set(1, 1, 1, (.79F + .16F * wave) * seen);
                pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(transform, tint));
                for (int band = 0; band < BANDS; band++) pass.draw(VERTICES, 1, (BANDS * i + band) * VERTICES, 0);
            }
        } catch (RuntimeException ex) {
            disabled = true;
            Frostbound.LOGGER.warn("Aurora pass unavailable, keeping vanilla starlight", ex);
        }
        return true;
    }
}

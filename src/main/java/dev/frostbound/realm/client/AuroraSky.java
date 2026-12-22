package dev.frostbound.realm.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.frostbound.Frostbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

/** Draw over the vanilla star field in the color-only sky pass, independent of terrain transparency mode. */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class AuroraSky implements CustomSkyboxRenderer {
    private static final int SEGMENTS = 192;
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
    private boolean disabled;

    public AuroraSky(IEventBus modBus) {
        DeferredRegister<CustomSkyboxRenderer> skies = DeferredRegister.create(
                NeoForgeClientRegistries.Keys.CUSTOM_SKYBOX_RENDERER, Frostbound.MODID);
        skies.register("aurora", () -> this);
        skies.register(modBus);
        modBus.addListener((RegisterRenderPipelinesEvent e) -> e.registerStaticPipeline(CURTAIN, RenderPassLayouts.COLOR_ONLY));
        NeoForge.EVENT_BUS.addListener((ClientStoppingEvent e) -> {
            if (curtains != null) curtains.close();
        });
    }

    // Two strips per curtain share the bright folded hem. Fade to nothing both above and below it.
    private static GpuBuffer build() {
        var format = DefaultVertexFormat.POSITION_COLOR;
        try (var bytes = ByteBufferBuilder.exactlySized(format.getVertexSize() * VERTICES * 6)) {
            var builder = new BufferBuilder(bytes, PrimitiveTopology.TRIANGLE_STRIP, format);
            for (int layer = 0; layer < 3; layer++) {
                for (int half = 0; half < 2; half++) {
                    for (int i = 0; i <= SEGMENTS; i++) {
                        double a = Math.TAU * i / SEGMENTS;
                        double fold = Math.sin(a * 5 + layer) + .5 * Math.sin(a * 11 - layer);
                        double radius = 76 - 13 * layer + fold * 6;
                        float x = (float) (radius * Math.cos(a)), z = (float) (radius * Math.sin(a));
                        float hem = (float) (18 + 9 * layer + 6 * Math.sin(a * 3 + layer) + 3 * fold);
                        int alpha = (int) (95 + 35 * Math.sin(4 * a) + 22 * Math.sin(a * 37) + 16 * Math.cos(a * 73));
                        int rgb = switch (layer) {
                            case 0 -> 0x4dfcab;
                            case 1 -> 0x38eada;
                            default -> 0xb78bff;
                        };
                        builder.addVertex(x, hem, z).setColor(alpha << 24 | rgb);
                        builder.addVertex(x, half == 0 ? hem - 5 : hem + 32 + (float) fold * 5, z).setColor(rgb);
                    }
                }
            }
            try (var mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "Frostbound aurora", 32, mesh.vertexBuffer());
            }
        }
    }

    @Override
    public boolean renderSky(RenderPass pass, LevelRenderState level, SkyRenderState sky, Matrix4fc view) {
        var vanilla = Minecraft.getInstance().levelRenderer.skyRenderer();
        if (disabled || vanilla == null) return false;
        vanilla.render(sky, pass, level.cameraRenderState.fogData.color);
        try {
            if (curtains == null) curtains = build();
            pass.setPipeline(RenderSystem.getCompiledPipeline(CURTAIN, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setVertexBuffer(0, curtains.slice());
            double time = (level.gameTime + (double) level.worldPartialTicks) / 20;
            for (int i = 0; i < 3; i++) {
                float wave = (float) Math.sin(time * .13 + i * 2.1);
                transform.set(view).rotateY((float) (time * (i == 1 ? -.009 : .006 + .002 * i))).scale(1, 1 + .10F * wave, 1);
                tint.set(1, 1, 1, .79F + .16F * wave);
                pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(transform, tint));
                pass.draw(VERTICES, 1, 2 * i * VERTICES, 0);
                pass.draw(VERTICES, 1, (2 * i + 1) * VERTICES, 0);
            }
        } catch (RuntimeException ex) {
            disabled = true;
            Frostbound.LOGGER.warn("Aurora pass unavailable, keeping vanilla starlight", ex);
        }
        return true;
    }
}

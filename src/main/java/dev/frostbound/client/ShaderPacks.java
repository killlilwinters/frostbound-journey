package dev.frostbound.client;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.frostbound.Frostbound;
import java.lang.reflect.Method;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

/**
 * Shader packs, for players who have Iris. A pack leaves out whatever is drawn in a way it has never heard of, so Iris is told what our lights are like. The mod does not need Iris:
 * it is only ever asked for by name, and without it nothing here does anything.
 */
public final class ShaderPacks {
    private static final String API = "net.irisshaders.iris.api.v0.";
    private static final @Nullable Object IRIS;
    private static final @Nullable Method IN_USE, ASSIGN;
    private static final @Nullable Class<?> PROGRAM;

    static {
        Object iris = null;
        Method inUse = null, assign = null;
        Class<?> program = null;
        if (ModList.get().isLoaded("iris")) try {
            Class<?> api = Class.forName(API + "IrisApi");
            program = Class.forName(API + "IrisProgram");
            inUse = api.getMethod("isShaderPackInUse");
            assign = api.getMethod("assignPipeline", RenderPipeline.class, program);
            iris = api.getMethod("getInstance").invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            Frostbound.LOGGER.warn("This Iris is not the one we know, so shader packs may leave out our lights", e);
            iris = null;
        }
        IRIS = iris;
        IN_USE = inUse;
        ASSIGN = assign;
        PROGRAM = program;
    }

    private ShaderPacks() {}

    /** Whether a shader pack draws the world right now. */
    public static boolean on() {
        if (IRIS == null || IN_USE == null) return false;
        try {
            return (boolean) IN_USE.invoke(IRIS);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** For light made of nothing but colored corners. */
    public static RenderPipeline light(RenderPipeline pipeline) {
        assign(pipeline, "BASIC");
        return pipeline;
    }

    /** The glowing eyes and lamps of our creatures. */
    public static void creatures() {
        if (IRIS == null) return;
        assign(glow(null), "EMISSIVE_ENTITIES");
        for (OitStage stage : OitStage.values()) assign(glow(stage), "EMISSIVE_ENTITIES");
    }

    private static RenderPipeline glow(@Nullable OitStage stage) {
        return RenderPipelines.entity(new RenderPipelines.EntityParameters(AutoGlowingGeoLayer.EmissiveRenderType.PIPELINE_VARIANT, stage));
    }

    private static void assign(RenderPipeline pipeline, String program) {
        if (IRIS == null || ASSIGN == null || PROGRAM == null) return;
        try {
            for (Object p : PROGRAM.getEnumConstants()) if (((Enum<?>) p).name().equals(program)) ASSIGN.invoke(IRIS, pipeline, p);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Frostbound.LOGGER.warn("Iris does not take {}", pipeline.getLocation(), e);
        }
    }
}

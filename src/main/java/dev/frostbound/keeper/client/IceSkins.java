package dev.frostbound.keeper.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.keeper.IceBound;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * How a creature looks that has frozen in the middle of a step ({@link IceBound}). It keeps its own model and all its layers; only every texture on it is swapped for the same
 * one in ice, which is painted from the original when it is first needed. So it works for any creature, wool, clothes and saddles included, and no copied picture ships.
 */
public final class IceSkins {
    private static final ContextKey<Boolean> HELD = new ContextKey<>(Frostbound.id("ice_bound"));

    private IceSkins() {}

    public static void init(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, IceSkins::hold));
        gameBus.addListener(RenderLivingEvent.Pre.class, IceSkins::renderAny);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderAny(RenderLivingEvent.Pre event) {
        render(event);
    }

    /** Stops the clock of its pose. */
    public static void hold(LivingEntity mob, LivingEntityRenderState state) {
        if (!mob.hasData(IceBound.HELD)) return;
        IceBound ice = mob.getData(IceBound.HELD);
        state.setRenderData(HELD, true);
        state.walkAnimationPos = ice.stride();
        state.walkAnimationSpeed = ice.pace();
        state.ageInTicks = ice.stride() * 40;
        state.hasRedOverlay = false;
        state.isFullyFrozen = false;
    }

    private static <T extends LivingEntity, S extends LivingEntityRenderState, M extends net.minecraft.client.model.EntityModel<? super S>> void render(RenderLivingEvent.Pre<T, S, M> event) {
        if (event.getSubmitNodeCollector() instanceof Icy || event.getRenderState().getRenderData(HELD) == null) return;
        event.setCanceled(true);
        CameraRenderState camera = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        event.getRenderer().submit(event.getRenderState(), event.getPoseStack(), new Icy(event.getSubmitNodeCollector()), camera);
    }

    /** For renderers that are not vanilla's: the collector to draw this one with. */
    public static SubmitNodeCollector over(EntityRenderState state, SubmitNodeCollector nodes) {
        return state.getRenderData(HELD) == null || nodes instanceof Icy ? nodes : new Icy(nodes);
    }

    // ------------------------------------------------------------------------- the textures
    /** A render type does not tell which texture it draws, but it names it in its description. */
    private static final Pattern TEXTURE = Pattern.compile("Sampler0=[^\\[]*\\[location=([a-z0-9_.-]+):([a-z0-9_./-]+)");
    private static final Map<RenderType, RenderType> KNOWN = new HashMap<>();

    private static RenderType iced(RenderType type) {
        RenderType ice = KNOWN.get(type);
        if (ice != null) return ice;
        if (KNOWN.size() > 2000) KNOWN.clear();
        Matcher found = TEXTURE.matcher(type.toString());
        ice = type;
        if (found.find() && found.group(2).startsWith("textures/entity/")) {
            Identifier from = Identifier.fromNamespaceAndPath(found.group(1), found.group(2));
            Identifier to = Frostbound.id("ice_bound/" + from.getNamespace() + "/" + from.getPath());
            Minecraft.getInstance().getTextureManager().registerProvider(to, new Painter(from));
            ice = type.hasBlending() ? RenderTypes.entityTranslucent(to) : RenderTypes.entityCutout(to);
        }
        KNOWN.put(type, ice);
        return ice;
    }

    private static final class Painter extends TextureProvider2d {
        private final Identifier from;

        Painter(Identifier from) {
            this.from = from;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier texture) throws IOException {
            TextureContents contents = TextureContents.load(resources, from);
            freeze(contents.image(), from.hashCode());
            return contents;
        }
    }

    private static final int[] RAMP = {0x1E3A63, 0x36628F, 0x5C93BD, 0x8DC0DE, 0xBFE2F2, 0xE9F8FD};

    /** Light and shade of the original on a ramp of ice blue, a breath of its own colour, and rime that has settled in patches. */
    private static void freeze(NativeImage image, int seed) {
        int w = image.getWidth(), h = image.getHeight();
        float dark = 1, bright = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = image.getPixel(x, y);
            if (ARGB.alpha(c) < 26) continue;
            float l = light(c);
            dark = Math.min(dark, l);
            bright = Math.max(bright, l);
        }
        float range = Math.max(0.25F, bright - dark), grain = Math.max(1, w / 64F);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = image.getPixel(x, y);
            if (ARGB.alpha(c) == 0) continue;
            float l = 0.16F + 0.62F * (light(c) - dark) / range;
            float rime = noise(x / grain / 4.2F, y / grain / 3.1F, seed) * 0.65F + noise(x / grain / 1.6F, y / grain / 1.6F, seed + 7) * 0.35F;
            if (rime > 0.60F) l += (rime - 0.60F) * 1.5F;
            float at = Math.clamp(l, 0, 0.999F) * (RAMP.length - 1);
            int i = (int) at;
            float t = at - i, own = 0.17F;
            image.setPixel(x, y, ARGB.color(ARGB.alpha(c), mix(RAMP[i] >> 16 & 255, RAMP[i + 1] >> 16 & 255, t, ARGB.red(c), own), mix(RAMP[i] >> 8 & 255, RAMP[i + 1] >> 8 & 255, t, ARGB.green(c), own),
                mix(RAMP[i] & 255, RAMP[i + 1] & 255, t, ARGB.blue(c), own)));
        }
    }

    private static int mix(int a, int b, float t, int old, float keep) {
        return Math.round((a + (b - a) * t) * (1 - keep) + old * keep);
    }

    private static float light(int c) {
        return (0.299F * ARGB.red(c) + 0.587F * ARGB.green(c) + 0.114F * ARGB.blue(c)) / 255F;
    }

    private static float noise(float x, float y, int seed) {
        int x0 = Mth.floor(x), y0 = Mth.floor(y);
        float fx = x - x0, fy = y - y0;
        return Mth.lerp(fy, Mth.lerp(fx, spot(x0, y0, seed), spot(x0 + 1, y0, seed)), Mth.lerp(fx, spot(x0, y0 + 1, seed), spot(x0 + 1, y0 + 1, seed)));
    }

    private static float spot(int x, int y, int seed) {
        int h = seed ^ x * 374761393 ^ y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }

    // ------------------------------------------------------------------------- the collector
    /** Hands everything on, with other textures. */
    private static class Icing implements OrderedSubmitNodeCollector {
        final OrderedSubmitNodeCollector to;

        Icing(OrderedSubmitNodeCollector to) {
            this.to = to;
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int tint, @Nullable UvMapping uv, int outline) {
            to.submitModel(model, state, pose, uv == null ? iced(type) : type, light, overlay, uv == null ? pale(tint) : tint, uv, outline);
        }

        /** Dyed wool and collars keep only a hint of their dye. */
        private static int pale(int tint) {
            return ARGB.color(ARGB.alpha(tint), 255 - (255 - ARGB.red(tint)) / 4, 255 - (255 - ARGB.green(tint)) / 4, 255 - (255 - ARGB.blue(tint)) / 4);
        }

        @Override
        public void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {
            to.submitCustomGeometry(pose, iced(type), geometry);
        }

        @Override public void submitShadow(PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) { to.submitShadow(pose, radius, pieces); }
        @Override public void submitNameTag(PoseStack pose, @Nullable Vec3 at, int offset, Component name, boolean through, int light, CameraRenderState camera) { to.submitNameTag(pose, at, offset, name, through, light, camera); }
        @Override public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int colour, int back, int outline) { to.submitText(pose, x, y, text, shadow, mode, light, colour, back, outline); }
        @Override public void submitTextBackground(PoseStack pose, float x0, float y0, float x1, float y1, int colour, Font.DisplayMode mode, int light) { to.submitTextBackground(pose, x0, y0, x1, y1, colour, mode, light); }
        @Override public void submitFlame(PoseStack pose, EntityRenderState state, Quaternionf rotation) {}
        @Override public void submitLeash(PoseStack pose, EntityRenderState.LeashState leash) { to.submitLeash(pose, leash); }
        @Override public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int tint, ModelFeatureRenderer.CrumblingOverlay crumbling) { to.submitCrumblingOverlay(model, state, pose, type, light, overlay, tint, crumbling); }
        @Override public void submitMovingBlock(PoseStack pose, MovingBlockRenderState block, int outline) { to.submitMovingBlock(pose, block, outline); }
        @Override public void submitBlockModel(PoseStack pose, RenderType type, List<BlockStateModelPart> parts, int[] tints, int light, int overlay, int outline) { to.submitBlockModel(pose, type, parts, tints, light, overlay, outline); }
        @Override public void submitBreakingBlockModel(PoseStack pose, List<BlockStateModelPart> parts, int progress, boolean translucent) { to.submitBreakingBlockModel(pose, parts, progress, translucent); }
        @Override public void submitShapeOutline(PoseStack pose, VoxelShape shape, RenderType type, int colour, float width, boolean after) { to.submitShapeOutline(pose, shape, type, colour, width, after); }
        @Override public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, ItemQuads quads, ItemStackRenderState.FoilType foil) { to.submitItem(pose, context, light, overlay, outline, tints, quads, foil); }
        @Override public void submitQuadParticleGroup(QuadParticleRenderState particles) { to.submitQuadParticleGroup(particles); }
        @Override public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) { to.submitGizmoPrimitives(group, camera, onTop); }
        @Override public void submitMultiLayerBlockModel(PoseStack pose, List<BlockStateModelPart> parts, boolean translucent, int[] tints, int light, int overlay, int outline) { to.submitMultiLayerBlockModel(pose, parts, translucent, tints, light, overlay, outline); }
    }

    private static final class Icy extends Icing implements SubmitNodeCollector {
        Icy(SubmitNodeCollector to) {
            super(to);
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return new Icing(((SubmitNodeCollector) to).order(order));
        }
    }
}

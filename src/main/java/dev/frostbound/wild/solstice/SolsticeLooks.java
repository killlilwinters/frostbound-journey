package dev.frostbound.wild.solstice;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class SolsticeLooks {
    private SolsticeLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(SolsticeLife.WISH_HART, HartRenderer::new);
        renderers.registerRenderer(SolsticeLife.THE_UNANSWERED, SwirlRenderer::new);
        renderers.registerRenderer(SolsticeLife.LIGHT_TREAD, TreadRenderer::new);
        renderers.registerRenderer(SolsticeLife.RISEN_LETTER, LetterRenderer::new);
    }

    /** It walks on the ground as it does in the air: one hoof after the other. In the air its animation does that, so that each hoof meets its light. */
    private static final class HartRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<WishHart, R> {
        private static final DataTicket<Boolean> CLIMBS = DataTicket.create("frostbound_hart_climbs", Boolean.class), DIM = DataTicket.create("frostbound_hart_dim", Boolean.class);
        private static final String[] LEGS = {"hl", "fl", "hr", "fr"};

        HartRenderer(EntityRendererProvider.Context context) {
            super(context, SolsticeLife.WISH_HART.get(), Gait.NONE, 0.6F, false, false);
            withRenderLayer(new AutoGlowingGeoLayer<>(this) {
                @Override protected @Nullable RenderType getRenderType(R state) { return Boolean.TRUE.equals(state.getGeckolibData(DIM)) ? null : super.getRenderType(state); }
            });
        }

        @Override
        public void addRenderData(WishHart hart, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(hart, related, state, partialTick);
            state.addGeckolibData(CLIMBS, hart.acts().busy());
            state.addGeckolibData(DIM, hart.isDim());
        }

        /** Its coat loses its shine as well. */
        @Override
        public int getRenderColor(WishHart hart, @Nullable Void related, float partialTick) {
            int color = super.getRenderColor(hart, related, partialTick);
            return hart.isDim() ? ARGB.multiply(color, 0xFFB9B9BE) : color;
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(CLIMBS))) return;
            float speed = Math.min(1, state.walkAnimationSpeed * 1.3F), pos = state.walkAnimationPos * 0.55F;
            for (int k = 0; k < 4; k++) {
                float phase = pos - k * Mth.HALF_PI;
                GeoRenderers.turn(bones, "leg_" + LEGS[k], -Mth.cos(phase) * 0.55F * speed, 0, 0);
                GeoRenderers.turn(bones, "shin_" + LEGS[k], Math.max(0, -Mth.sin(phase)) * 0.85F * speed, 0, 0);
            }
            GeoRenderers.turn(bones, "neck", Mth.sin(pos * 2) * 0.05F * speed, 0, 0);
        }
    }

    /** The rings turn, each at its own pace and all the same way round, and never stop. In the middle hangs what it has taken. */
    private static final class SwirlRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheUnanswered, R> {
        private static final DataTicket<Float> SPIN = DataTicket.create("frostbound_swirl_spin", Float.class), WIDE = DataTicket.create("frostbound_swirl_open", Float.class), COMES = DataTicket.create("frostbound_swirl_comes", Float.class);
        /** So many ticks a thing takes from the hand it was in to the middle. */
        private static final float FLIES = 9;
        private static final DataTicket<ItemStackRenderState> THING = DataTicket.create("frostbound_swirl_thing", ItemStackRenderState.class);
        private final ItemModelResolver items;

        SwirlRenderer(EntityRendererProvider.Context context) {
            super(context, SolsticeLife.THE_UNANSWERED.get(), Gait.NONE, 0.45F, false, false);
            items = context.getItemModelResolver();
        }

        @Override
        public void extractRenderState(TheUnanswered swirl, R state, float partialTick) {
            super.extractRenderState(swirl, state, partialTick);
            state.addGeckolibData(SPIN, swirl.spin(partialTick));
            float open = swirl.acts().is(TheUnanswered.OPEN) ? Math.clamp(Math.min(swirl.acts().gone() + partialTick, 31 - swirl.acts().gone() - partialTick) / 6, 0.0F, 1.0F) : 0;
            state.addGeckolibData(WIDE, open);
            state.addGeckolibData(COMES, swirl.acts().is(TheUnanswered.SNATCH) ? Mth.smoothstep(Math.clamp((swirl.acts().gone() + partialTick) / FLIES, 0.0F, 1.0F)) : 1);
            ItemStackRenderState thing = new ItemStackRenderState();
            items.updateForTopItem(thing, swirl.shown(), ItemDisplayContext.FIXED, swirl.level(), null, swirl.getId());
            state.addGeckolibData(THING, thing);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Float spin = pass.renderState().getGeckolibData(SPIN);
            if (spin == null) return;
            float a = spin * Mth.DEG_TO_RAD;
            GeoRenderers.turn(bones, "ring_0", 0, a * 1.2F, 0);
            GeoRenderers.turn(bones, "ring_1", 0, a * 0.8F, 0);
            GeoRenderers.turn(bones, "ring_2", 0, a * 0.5F, 0);
            GeoRenderers.turn(bones, "coil", 0, a, 0);
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            ItemStackRenderState thing = state.getGeckolibData(THING);
            Float spin = state.getGeckolibData(SPIN), wide = state.getGeckolibData(WIDE), comes = state.getGeckolibData(COMES);
            if (thing == null || thing.isEmpty() || spin == null || wide == null || comes == null) return;
            float left = 1 - comes, yaw = state.bodyRot * Mth.DEG_TO_RAD;
            pose.pushPose();
            pose.translate(-Mth.sin(yaw) * left * 1.1F, 1.0 + 0.12 * wide + Mth.sin(comes * Mth.PI) * 0.5F, Mth.cos(yaw) * left * 1.1F);
            pose.rotateDegrees(Axis.YP, -spin * 0.3F);
            pose.rotateDegrees(Axis.ZP, left * 220);
            float size = 0.62F + 0.2F * wide;
            pose.scale(size, size, size);
            thing.submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    /** Bright all the way through, and fading behind the hoof. */
    private static final class TreadRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<LightTread, R> {
        TreadRenderer(EntityRendererProvider.Context context) { super(context, SolsticeLife.LIGHT_TREAD.get()); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucentEmissive(texture); }

        @Override public int getRenderColor(LightTread tread, @Nullable Void related, float partialTick) { return faded(super.getRenderColor(tread, related, partialTick), tread.life() - tread.tickCount - partialTick, LightTread.FADES); }
    }

    private static final class LetterRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<RisenLetter, R> {
        LetterRenderer(EntityRendererProvider.Context context) { super(context, SolsticeLife.RISEN_LETTER.get()); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucentEmissive(texture); }

        @Override public int getRenderColor(RisenLetter letter, @Nullable Void related, float partialTick) {
            float left = letter.life() - letter.tickCount - partialTick;
            return faded(super.getRenderColor(letter, related, partialTick), letter.life() == RisenLetter.UP ? left : Math.min(letter.tickCount + partialTick, 99), RisenLetter.FADES);
        }
    }

    private static int faded(int color, float left, float over) { return ARGB.color((int) (255 * Math.clamp(left / over, 0.0F, 1.0F)), color); }
}

package dev.frostbound.wild.archives;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ArchivesLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_archives_busy", Boolean.class);

    private ArchivesLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ArchivesLife.BOOKWORM, WormRenderer::new);
        renderers.registerRenderer(ArchivesLife.THE_OVERDUE, ClerkRenderer::new);
        renderers.registerRenderer(ArchivesLife.WRITTEN_WORD, WordRenderer::new);
    }

    /** A row of books that moves up one after the other. */
    private static final class WormRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Bookworm, R> {
        private static final String[] ROW = {"seg_1", "seg_2", "seg_3", "seg_4", "seg_5"};

        WormRenderer(EntityRendererProvider.Context context) { super(context, ArchivesLife.BOOKWORM.get(), Gait.NONE, 0.35F, false, false); }

        /** How high a book of the row is, how far forward (less than 0) or back, and how much it leans: off the ground while it goes forward, on the ground while the others do. */
        private static float up(float pos, int k) { return Math.max(0, Mth.sin(pos + k * 1.25F)) * 2.3F; }
        private static float along(float pos, int k) { return Mth.cos(pos + k * 1.25F) * 1.1F; }
        private static float tilt(float pos, int k) { return Mth.cos(pos + k * 1.25F) * -0.13F; }

        @Override
        public void addRenderData(Bookworm worm, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(worm, related, state, partialTick);
            state.addGeckolibData(BUSY, worm.acts().busy());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 2, speed = Math.min(1, state.walkAnimationSpeed * 2);
            // A wave runs through it from the back to the front. Each book hangs from its neighbor nearer to the middle, so it gets only what it does otherwise than that one
            for (int k = 0; k < ROW.length; k++) {
                int by = k < 2 ? k + 1 : k > 2 ? k - 1 : -1;
                float lift = (up(pos, k) - (by < 0 ? 0 : up(pos, by))) * speed, step = (along(pos, k) - (by < 0 ? 0 : along(pos, by))) * speed;
                bones.ifPresent(ROW[k], b -> {
                    b.setTranslateY(b.getTranslateY() + lift);
                    b.setTranslateZ(b.getTranslateZ() + step);
                });
                GeoRenderers.turn(bones, ROW[k], (tilt(pos, k) - (by < 0 ? 0 : tilt(pos, by))) * speed, 0, 0);
            }
            GeoRenderers.turn(bones, "head", -0.8F * tilt(pos, 0) * speed, 0, 0);
            GeoRenderers.turn(bones, "ribbon", 0.25F * Mth.sin(pos + 5.6F) * speed, 0.2F * Mth.sin(pos * 0.5F) * speed, 0);
            GeoRenderers.turn(bones, "arm_r", Mth.sin(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", -Mth.sin(pos) * 0.6F * speed, 0, 0);
        }
    }

    /** He heaves his block of ice on, a jerk at a time, and everything on his back comes after him. */
    private static final class ClerkRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheOverdue, R> {
        ClerkRenderer(EntityRendererProvider.Context context) { super(context, ArchivesLife.THE_OVERDUE.get(), Gait.NONE, 0.6F, false, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TheOverdue one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float speed = Math.min(1, state.walkAnimationSpeed * 1.6F), pos = state.walkAnimationPos * 0.5F, heave = Mth.sin(pos), late = Mth.sin(pos - 0.7F);
            GeoRenderers.turn(bones, "body", 0.04F * heave * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", (0.06F + 0.09F * heave) * speed, 0, 0);
            GeoRenderers.turn(bones, "head", -0.08F * heave * speed, 0, 0);
            GeoRenderers.turn(bones, "pile", -0.05F * late * speed, 0, 0.03F * Mth.sin(pos * 0.5F) * speed);
            for (int k = 1; k < 7; k++) GeoRenderers.turn(bones, "tome_" + k, 0, 0, 0.014F * Mth.sin(pos - 0.35F * k) * speed);
        }
    }

    private static final class WordState extends EntityRenderState {
        String text = "";
        int state, color, struck, left;
        float tall, low, gone;
        float[] since = {};
    }

    /** Real letters in the air. Everybody sees them from the front, wherever they stand. */
    private static final class WordRenderer extends EntityRenderer<WrittenWord, WordState> {
        private static final float LINE = 9;
        private final Font font;

        WordRenderer(EntityRendererProvider.Context context) {
            super(context);
            font = context.getFont();
        }

        @Override public WordState createRenderState() { return new WordState(); }

        /** Letters are longer than the box one can strike. */
        @Override protected boolean affectedByCulling(WrittenWord word) { return false; }

        @Override
        public void extractRenderState(WrittenWord word, WordState state, float partialTick) {
            super.extractRenderState(word, state, partialTick);
            state.text = word.text();
            state.state = word.state();
            state.color = word.color();
            state.struck = word.struck();
            state.left = word.left();
            state.tall = word.tall();
            state.low = word.low();
            state.gone = word.gone() + partialTick;
            if (state.since.length != state.text.length()) state.since = new float[state.text.length()];
            for (int k = 0; k < state.since.length; k++) {
                int since = word.since(k);
                state.since[k] = since < 0 ? -1 : since + partialTick;
            }
        }

        @Override
        public void submit(WordState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            int n = state.text.length();
            if (n == 0) return;
            float size = state.tall / LINE, width = font.width(state.text), x = -width / 2;
            int struck = state.struck < 0 ? -1 : state.struck * n / 100, bright = LightCoordsUtil.FULL_BRIGHT;
            pose.pushPose();
            pose.translate(0, state.tall / 2, 0);
            pose.rotateDegrees(Axis.YP, -camera.yRot + 180);
            for (int k = 0; k < n; k++) {
                String letter = state.text.substring(k, k + 1);
                float wide = font.width(letter), since = state.since[k];
                if (since >= 0 && k != struck) letter(state, pose, nodes, letter, k, (x + wide / 2) * size, wide, since, size, bright);
                x += wide;
            }
            if (state.state == WrittenWord.STANDS && state.left > 0) {                                                // how much time there is
                pose.scale(size, -size, size);
                float half = width / 2 * state.left / 100F;
                nodes.submitTextBackground(pose, -half, LINE / 2 + 1, half, LINE / 2 + 2, ARGB.color(230, state.color), Font.DisplayMode.NORMAL, bright);
            }
            pose.popPose();
        }

        private static void letter(WordState state, PoseStack pose, SubmitNodeCollector nodes, String letter, int k, float at, float wide, float since, float size, int bright) {
            float comes = Math.min(1, since / (state.low > 0 ? 22 : 5)), soft = comes * comes * (3 - 2 * comes), x = at, y = 0, turn = 0, big = 1, seen = 1;
            if (state.low > 0) {                                                                                  // out of a mouth, and up, not quite straight
                x = at * soft + 0.12F * Mth.sin(since * 0.18F + k) * (1 - soft);
                y = -state.low * (1 - soft) + 0.03F * Mth.sin(since * 0.12F + k * 1.7F);
                turn = 0.5F * (1 - soft) * Mth.sin(since * 0.3F) + 0.06F * Mth.sin(since * 0.09F + k * 2);
                big = 0.4F + 0.6F * soft;
            } else big = 1.35F - 0.35F * soft;                                                                    // as if somebody pressed hard
            switch (state.state) {
                case WrittenWord.FADES -> seen = 1 - Math.min(1, state.gone / WrittenWord.FADING);
                case WrittenWord.RUNS -> {
                    float t = Math.max(0, state.gone - k * 1.5F);
                    y -= 0.008F * t * t;
                    turn = 0.03F * t * (k % 2 == 0 ? 1 : -1);
                    seen = 1 - Math.min(1, state.gone / WrittenWord.RUNNING);
                }
                case WrittenWord.FLOATS -> {
                    float t = state.gone;
                    y += 0.018F * t + 0.004F * t * (k % 3);
                    x += 0.007F * t * (k % 2 == 0 ? 1 : -1) + 0.08F * Mth.sin(t * 0.08F + k * 2) * Math.min(1, t / 20);
                    turn = 0.3F * Mth.sin(t * 0.06F + k) * Math.min(1, t / 20);
                    seen = 1 - Math.max(0, t / WrittenWord.FLOATING - 0.4F) / 0.6F;
                }
                default -> {}
            }
            int alpha = (int) (255 * Math.clamp(seen, 0F, 1F));
            if (alpha < 8) return;
            pose.pushPose();
            pose.translate(x, y, k * 0.002F);
            pose.rotate(Axis.ZP, turn);
            pose.scale(size * big, -size * big, size * big);
            FormattedCharSequence what = Component.literal(letter).getVisualOrderText();
            nodes.submitText(pose, -wide / 2, -LINE / 2, what, false, Font.DisplayMode.NORMAL, bright, ARGB.color(alpha, state.color), 0, alpha > 200 ? ARGB.color(alpha, ARGB.scaleRGB(state.color, 0.28F)) : 0);
            pose.popPose();
        }
    }
}

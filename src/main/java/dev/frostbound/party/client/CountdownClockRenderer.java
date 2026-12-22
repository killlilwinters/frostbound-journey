package dev.frostbound.party.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.party.CountdownClockBlock;
import dev.frostbound.party.CountdownClockEntity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Lit numbers on the face. Through the last ten seconds, and for the year that follows, they also stand in the air above it. */
final class CountdownClockRenderer implements BlockEntityRenderer<CountdownClockEntity, CountdownClockRenderer.State> {
    private static final Identifier LAMP = Frostbound.id("textures/entity/clock_lamp.png");
    private static final int AMBER = 0xFFFFC66B, DIM = 0xFF7D5A2E, RED = 0xFFF0644A, GOLD = 0xFFFFDF8E;
    private static final float PIXEL = 1.0F / 16.0F;

    static final class State extends BlockEntityRenderState {
        float yaw, big, bigAlpha, rise;
        int top, bottom, colour, floating, floatingColour;
    }

    CountdownClockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 128; }
    @Override public AABB getRenderBoundingBox(CountdownClockEntity clock) { return new AABB(clock.getBlockPos()).inflate(4.0, 6.0, 4.0); }

    @Override
    public void extractRenderState(CountdownClockEntity clock, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(clock, state, partialTick, camera, breaking);
        state.yaw = -clock.getBlockState().getValue(CountdownClockBlock.FACING).toYRot();
        long millis = clock.left(partialTick);
        int left = clock.secondsLeft(partialTick);
        float glow = clock.afterglow(partialTick);
        boolean idle = clock.mode() == CountdownClockEntity.Mode.IDLE;
        // Hours and minutes while there is time, minutes and seconds in the last hour.
        boolean hours = left >= 3600;
        state.top = hours ? left / 3600 : left / 60;
        state.bottom = hours ? left / 60 % 60 : left % 60;
        state.colour = idle ? DIM : left <= 10 ? RED : AMBER;
        state.floating = -1;
        if (glow >= 0.0F) {
            state.top = clock.year() > 0 ? clock.year() / 100 : 0;
            state.bottom = clock.year() > 0 ? clock.year() % 100 : 0;
            state.colour = GOLD;
            if (clock.year() > 0) {
                state.floating = clock.year();
                state.floatingColour = GOLD;
                float in = Math.min(1.0F, glow / 14.0F);
                state.big = 0.13F + 0.05F * Mth.sin(in * Mth.PI) + 0.004F * Mth.sin(glow * 0.12F);
                state.bigAlpha = Math.min(in, (CountdownClockEntity.AFTERGLOW - glow) / 30.0F);
                state.rise = 1.9F + 0.7F * (1.0F - (1.0F - in) * (1.0F - in));
            }
        } else if (!idle && left <= 10 && left > 0) {
            // Every second lands with a thump and fades into the next.
            float age = 1.0F - (float) Math.floorMod(millis - 1, 1000L) / 1000.0F;
            state.floating = left;
            state.floatingColour = left <= 3 ? RED : AMBER;
            state.big = 0.16F + 0.12F * (float) Math.pow(1.0F - Math.min(1.0F, age * 4.0F), 2);
            state.bigAlpha = Math.clamp((1.0F - age) * 3.0F, 0.0F, 1.0F) * Math.min(1.0F, age * 12.0F);
            state.rise = 1.9F;
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, state.yaw);
        // The face lies in a frame two pixels wide; the numbers glow a hair in front of it.
        pose.translate(-5.5F * PIXEL, 13.5F * PIXEL, 6.06F * PIXEL);
        nodes.submitCustomGeometry(pose, RenderTypes.eyes(LAMP), (at, out) -> {
            for (int i = 0; i < 2; i++) {
                digit(at, out, state.top / (i == 0 ? 10 : 1) % 10, i * 6, 0, PIXEL, state.colour);
                digit(at, out, state.bottom / (i == 0 ? 10 : 1) % 10, i * 6, -6, PIXEL, state.colour);
            }
        });
        pose.popPose();
        if (state.floating >= 0 && state.bigAlpha > 0.02F) {
            String number = Integer.toString(state.floating);
            float width = number.length() * 6 - 1, size = state.big;
            pose.translate(0.0F, state.rise + 2.5F * size, 0.0F);
            pose.rotateDegrees(Axis.YP, -camera.yRot + 180.0F);
            int colour = ARGB.color(state.bigAlpha, state.floatingColour);
            nodes.submitCustomGeometry(pose, RenderTypes.eyes(LAMP), (at, out) -> {
                for (int i = 0; i < number.length(); i++) {
                    digitAt(at, out, number.charAt(i) - '0', (i * 6 - width / 2.0F) * size, 2.5F * size, size, colour);
                }
            });
        }
        pose.popPose();
    }

    private static void digit(PoseStack.Pose at, VertexConsumer out, int digit, int x, int y, float size, int colour) {
        digitAt(at, out, digit, x * size, y * size, size, colour);
    }

    private static void digitAt(PoseStack.Pose at, VertexConsumer out, int digit, float left, float top, float size, int colour) {
        for (int y = 0; y < DigitFont.SIZE; y++) for (int x = 0; x < DigitFont.SIZE; x++)
            if (DigitFont.on(digit, x, y)) lamp(at, out, left + x * size, top - y * size, size, colour);
    }

    /** One pixel of light with its upper left corner at (x, y). */
    private static void lamp(PoseStack.Pose at, VertexConsumer out, float x, float y, float size, int colour) {
        corner(at, out, x, y, 0, 0, colour);
        corner(at, out, x, y - size, 0, 1, colour);
        corner(at, out, x + size, y - size, 1, 1, colour);
        corner(at, out, x + size, y, 1, 0, colour);
    }

    private static void corner(PoseStack.Pose at, VertexConsumer out, float x, float y, float u, float v, int colour) {
        out.addVertex(at, x, y, 0.0F).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0.0F, 0.0F, 1.0F);
    }
}

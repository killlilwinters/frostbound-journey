package dev.frostbound.keeper.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.keeper.SparkShrineBlock;
import dev.frostbound.realm.RealmModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Solstice Spark over the altar, and the two chains of light that go from it through the vault and into the towers. */
final class SparkRenderer implements BlockEntityRenderer<SparkShrineBlock.Hold, SparkRenderer.State> {
    private static final Identifier SHAFT = Frostbound.id("textures/entity/spark_shaft.png");
    private static final Identifier CHAIN = Frostbound.id("textures/entity/seal_chain.png");
    private static final float HEIGHT = 1.35F, LINK = 1.0F, WIDE = 0.34F;
    private static final int GOLD = 0xFFE3A0, COLD = 0xA8E4FF;

    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState spark = new ItemStackRenderState();
        final Vec3[] ends = new Vec3[2];
        float time;
        boolean open, first;
    }

    private final ItemModelResolver items;

    SparkRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 192; }

    @Override
    public AABB getRenderBoundingBox(SparkShrineBlock.Hold hold) {
        AABB box = new AABB(hold.getBlockPos()).inflate(4.0);
        for (int i = 0; i < 2; i++) if (hold.chain(i == 0) && hold.end(i == 0) != Vec3.ZERO) box = box.minmax(AABB.ofSize(hold.end(i == 0), 2, 2, 2));
        return box;
    }

    /** The time starts again after so many ticks. Everything here makes whole waves and whole turns in it, or it would jump then. */
    private static final int ROUND = 14_400;
    private static final float WAVE = Mth.TWO_PI / ROUND;

    @Override
    public void extractRenderState(SparkShrineBlock.Hold hold, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(hold, state, partialTick, camera, breaking);
        var level = hold.getLevel();
        state.time = level == null ? 0 : Math.floorMod(level.getGameTime(), ROUND) + partialTick;
        state.open = hold.open();
        state.first = hold.first();
        items.updateForTopItem(state.spark, new ItemStack(RealmModule.SPARK.get()), ItemDisplayContext.FIXED, level, null, 0);
        Vec3 from = Vec3.atLowerCornerOf(hold.getBlockPos());
        for (int i = 0; i < 2; i++) state.ends[i] = hold.chain(i == 0) && !hold.end(i == 0).equals(Vec3.ZERO) ? hold.end(i == 0).subtract(from) : null;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        float bob = HEIGHT + 0.09F * Mth.sin(state.time * 115 * WAVE), size = state.first ? 1.0F : 0.55F;
        pose.pushPose();
        pose.translate(0.5F, bob, 0.5F);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, state.time * 1.5F);
        pose.scale(1.15F * size, 1.15F * size, 1.15F * size);
        state.spark.submit(pose, nodes, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        rays(pose, nodes, state.time, state.open ? GOLD : COLD, (state.open ? 1.7F : 1.1F) * size);
        pose.popPose();
        for (int i = 0; i < 2; i++) if (state.ends[i] != null) chain(pose, nodes, new Vec3(0.5, HEIGHT, 0.5), state.ends[i], state.time + i * 7);
    }

    /** Soft shafts of light on all sides, each turning in its own time. */
    private static void rays(PoseStack pose, SubmitNodeCollector nodes, float time, int colour, float reach) {
        for (int i = 0; i < 9; i++) {
            float own = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F), length = reach * (0.7F + 0.6F * own);
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, i * 137.5F + time * Math.round((0.25F + 0.3F * own) * 40) / 40.0F);
            pose.rotateDegrees(Axis.XP, i * 73.0F + time * 0.2F);
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(SHAFT), (at, out) -> {
                int lit = ARGB.color(150, colour);
                float w = 0.06F, far = 0.2F + 0.14F * own;
                for (int k = 0; k < 2; k++) {
                    float x = k == 0 ? 1 : 0, z = 1 - x;
                    vertex(at, out, lit, -w * x, 0.1F, -w * z, 0, 1);
                    vertex(at, out, lit, w * x, 0.1F, w * z, 1, 1);
                    vertex(at, out, lit, far * x, length, far * z, 1, 0);
                    vertex(at, out, lit, -far * x, length, -far * z, 0, 0);
                }
            });
            pose.popPose();
        }
    }

    /** Link after link, as vanilla draws a chain, with a pulse of light that runs up it. */
    private static void chain(PoseStack pose, SubmitNodeCollector nodes, Vec3 from, Vec3 end, float time) {
        Vec3 to = end.subtract(from);
        float length = (float) to.length();
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.rotate(Axis.YP, (float) Math.atan2(to.x, to.z));
        pose.rotate(Axis.XP, (float) Math.acos(Math.clamp(to.y / length, -1.0, 1.0)));
        pose.rotateDegrees(Axis.YP, 45.0F);
        nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(CHAIN), (at, out) -> {
            for (float y = 0.7F; y < length; y += LINK) {
                float glow = 0.72F + 0.28F * Mth.sin(y * 0.16F - time * 206 * WAVE);
                int colour = ARGB.colorFromFloat(1.0F, 0.75F + 0.25F * glow, 0.85F + 0.15F * glow, 1.0F);
                for (int k = 0; k < 2; k++) link(at, out, colour, k == 0, y, Math.min(y + LINK, length));
            }
        });
        pose.popPose();
    }

    private static void link(PoseStack.Pose at, VertexConsumer out, int colour, boolean x, float y, float top) {
        float w = WIDE / 2, u = x ? 0 : 0.5F;
        float dx = x ? w : 0, dz = x ? 0 : w;
        vertex(at, out, colour, -dx, y, -dz, u, 1);
        vertex(at, out, colour, dx, y, dz, u + 0.5F, 1);
        vertex(at, out, colour, dx, top, dz, u + 0.5F, 1 - (top - y) / LINK);
        vertex(at, out, colour, -dx, top, -dz, u, 1 - (top - y) / LINK);
    }

    private static void vertex(PoseStack.Pose at, VertexConsumer out, int colour, float x, float y, float z, float u, float v) {
        out.addVertex(at, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(at, 0.0F, 1.0F, 0.0F);
    }
}

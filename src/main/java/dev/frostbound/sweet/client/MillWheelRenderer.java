package dev.frostbound.sweet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.client.WheelMesh;
import dev.frostbound.sweet.MillWheelBlock;
import dev.frostbound.sweet.SweetModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two rims, eight spokes to each and sixteen paddles between them. */
final class MillWheelRenderer implements BlockEntityRenderer<SweetModule.WheelEntity, MillWheelRenderer.State> {
    static final class State extends BlockEntityRenderState {
        float angle;
        boolean alongX;
    }

    private final SpriteGetter sprites;

    MillWheelRenderer(BlockEntityRendererProvider.Context context) { sprites = context.sprites(); }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 128; }
    @Override public AABB getRenderBoundingBox(SweetModule.WheelEntity wheel) { return new AABB(wheel.getBlockPos()).inflate(MillWheelBlock.RADIUS); }

    @Override
    public void extractRenderState(SweetModule.WheelEntity wheel, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(wheel, state, partialTick, camera, breaking);
        state.alongX = wheel.getBlockState().getValue(MillWheelBlock.AXIS) == Direction.Axis.X;
        boolean driven = wheel.getLevel() != null && MillWheelBlock.driven(wheel.getLevel(), wheel.getBlockPos());
        state.angle = driven ? (wheel.getLevel().getGameTime() % MillWheelBlock.PERIOD + partialTick) * 360 / MillWheelBlock.PERIOD : 7;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        TextureAtlasSprite wood = sprite("dark_chocolate_planks"), beam = sprite("dark_chocolate_log");
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.alongX) pose.rotateDegrees(Axis.YP, 90);
        pose.rotateDegrees(Axis.ZP, state.angle);
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (at, out) -> {
            WheelMesh mesh = new WheelMesh(at, out, state.lightCoords);
            for (int side = -1; side <= 1; side += 2) {
                float z0 = side < 0 ? -0.80F : 0.62F, z1 = z0 + 0.18F;
                mesh.ring(2.85F, 0.35F, z0, z1, 16, wood);
                mesh.ring(1.25F, 0.22F, z0 + 0.02F, z1 - 0.02F, 8, wood);
                for (int k = 0; k < 8; k++) mesh.box(WheelMesh.turn(k * 45), -0.11F, 0.2F, z0 + 0.03F, 0.11F, 2.9F, z1 - 0.03F, beam);
            }
            for (int k = 0; k < 16; k++) {
                float[] turn = WheelMesh.turn((k + 0.25F) * 22.5F);
                mesh.box(turn, -0.05F, 2.6F, -0.86F, 0.05F, 3.65F, 0.86F, wood);                 // a paddle, and the board behind it that makes a bucket of it
                mesh.box(turn, 0.05F, 2.62F, -0.62F, 0.62F, 2.72F, 0.62F, wood);
            }
            mesh.box(WheelMesh.turn(0), -0.32F, -0.32F, -0.95F, 0.32F, 0.32F, 0.95F, beam);
            mesh.box(WheelMesh.turn(45), -0.32F, -0.32F, -0.93F, 0.32F, 0.32F, 0.93F, beam);
        });
        pose.popPose();
    }

    private TextureAtlasSprite sprite(String name) {
        return sprites.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, Frostbound.id("block/" + name)));
    }
}

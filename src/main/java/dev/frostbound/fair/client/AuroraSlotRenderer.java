package dev.frostbound.fair.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.fair.AuroraSlotMachineBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class AuroraSlotRenderer implements BlockEntityRenderer<AuroraSlotMachineBlockEntity, AuroraSlotRenderer.State> {
    private final ItemModelResolver resolver;

    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState[] icons = new ItemStackRenderState[6];
        final float[] scroll = new float[6];
        float yaw;
    }

    AuroraSlotRenderer(BlockEntityRendererProvider.Context context) {
        resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AuroraSlotMachineBlockEntity machine, State state, float partialTicks,
                                   Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, camera, breaking);
        state.yaw = -machine.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();
        float elapsed = machine.elapsed(partialTicks);
        for (int reel = 0; reel < 3; reel++) {
            float remaining = Math.max(0, AuroraSlotMachineBlockEntity.lockTick(reel) - elapsed);
            // Constant speed, then ease through the last two symbols over twelve ticks.
            float position = remaining < 12 ? remaining * remaining / 72 : (remaining - 6) / 3;
            for (int row = 0; row < 2; row++) {
                int index = reel * 2 + row;
                int offset = (int) position + row;
                state.scroll[index] = offset - position;
                state.icons[index] = null;
                if (Math.abs(state.scroll[index]) >= 0.99F) continue;
                ItemStack icon = new ItemStack(machine.line().symbol(reel, offset).item());
                var itemState = new ItemStackRenderState();
                resolver.updateForTopItem(itemState, icon, ItemDisplayContext.FIXED, machine.getLevel(), null, reel);
                state.icons[index] = itemState;
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 8.5F / 16, 0.5F);
        pose.rotateDegrees(Axis.YP, state.yaw);
        for (int i = 0; i < state.icons.length; i++) {
            if (state.icons[i] == null) continue;
            float distance = Math.abs(state.scroll[i]);
            pose.pushPose();
            // The curved strip recedes into the cabinet as each icon leaves the window.
            pose.translate((i / 2 - 1) * 0.25F, state.scroll[i] * 0.19F, 0.425F - distance * distance * 0.075F);
            pose.scale(0.225F, 0.225F * (1 - distance), 0.225F);
            state.icons[i].submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}

package dev.frostbound.citadel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.sweet.SweetItems;
import dev.frostbound.works.WorksModule;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class CitadelClient {
    public CitadelClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(CitadelModule.MACHINE, MachineRenderer::new);
        renderers.register(bus);
    }

    private static final class MachineState extends BlockEntityRenderState {
        final BlockModelRenderState parcel = new BlockModelRenderState();
        final ItemStackRenderState sweet = new ItemStackRenderState();
        boolean sweets;
        boolean loaded;
        float along, turn;
        Direction way;
    }

    private static final class MachineRenderer implements BlockEntityRenderer<MachineEntity, MachineState> {
        private static final double PARCEL_GAP = 5, SWEET_GAP = 1.5;
        private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
        private final BlockModelResolver models;
        private final ItemModelResolver items;

        MachineRenderer(BlockEntityRendererProvider.Context context) {
            models = context.blockModelResolver();
            items = context.itemModelResolver();
        }

        @Override public MachineState createRenderState() { return new MachineState(); }

        @Override public int getViewDistance() { return 48; }

        @Override public AABB getRenderBoundingBox(MachineEntity machine) {
            return new AABB(machine.getBlockPos()).inflate(0.5);
        }

        @Override public void extractRenderState(MachineEntity machine, MachineState out, float partialTicks, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(machine, out, partialTicks, camera, breaking);
            BlockState state = machine.getBlockState();
            long time = machine.getLevel().getGameTime();
            out.way = state.getValue(ToyConveyorBlock.FACING);
            var pos = machine.getBlockPos();
            // The belts of the toymakers carry parcels, those of the Confectionery Works carry sweets.
            out.sweets = state.is(WorksModule.CONVEYOR);
            double gap = out.sweets ? SWEET_GAP : PARCEL_GAP;
            // They sit that far apart on one endless line. This belt draws the one that is passing over it, if there is one.
            double start = switch (out.way) { case EAST -> pos.getX(); case WEST -> -pos.getX() - 1; case SOUTH -> pos.getZ(); default -> -pos.getZ() - 1; };
            double moved = (time + (double)partialTicks) * ToyConveyorBlock.SPEED;
            double along = Mth.positiveModulo(moved - start, gap);
            out.loaded = along < 1;
            if (!out.loaded) return;
            out.along = (float)along;
            int which = HashCommon.mix((int)Math.round((start + along - moved) / gap) * 31 + (out.way.getAxis() == Direction.Axis.X ? pos.getZ() : pos.getX()) + pos.getY() * 7);
            out.turn = (which >> 8 & 15) * 2 - 15;
            if (out.sweets) {
                items.updateForTopItem(out.sweet, new ItemStack(SWEETS[Math.floorMod(which, SWEETS.length)].get()), ItemDisplayContext.NONE, machine.getLevel(), null, 0);
                return;
            }
            var parcels = PARCELS;
            models.update(out.parcel, parcels[Math.floorMod(which, parcels.length)].get().defaultBlockState(), DISPLAY);
        }

        @SuppressWarnings("unchecked")
        private static final java.util.function.Supplier<? extends net.minecraft.world.level.block.Block>[] PARCELS = new java.util.function.Supplier[]{
                ModBlocks.RED_GIFT_BLOCK, ModBlocks.GREEN_GIFT_BLOCK, ModBlocks.GOLD_GIFT_BLOCK, ModBlocks.BLUE_GIFT_BLOCK, ModBlocks.TOY_BLOCK_A, ModBlocks.TOY_BLOCK_C};

        @SuppressWarnings("unchecked")
        private static final java.util.function.Supplier<? extends net.minecraft.world.item.Item>[] SWEETS = new java.util.function.Supplier[]{
                SweetItems.COCOA_INGOT, SweetItems.COCOA_INGOT, ModItems.GINGERBREAD_COOKIE, SweetItems.COCOA_INGOT, ModItems.PEPPERMINT_BARK, SweetItems.COCOA_INGOT, SweetItems.GOLDEN_TRUFFLE, SweetItems.MARSHMALLOW};

        @Override public void submit(MachineState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (state.loaded) {
                pose.pushPose();
                float d = state.along - 0.5F;
                pose.translate(0.5F + state.way.getStepX() * d, 7 / 16F, 0.5F + state.way.getStepZ() * d);
                if (state.sweets) {                                                                   // flat on the belt, as they come out of the molds
                    pose.translate(0, 0.02F, 0);
                    pose.rotateDegrees(Axis.YP, 90 - state.way.toYRot() + state.turn * 0.4F);
                    pose.rotateDegrees(Axis.XP, 90);
                    pose.scale(0.6F, 0.6F, 0.6F);
                    state.sweet.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                    pose.popPose();
                    return;
                }
                pose.rotateDegrees(Axis.YP, state.turn);
                pose.scale(0.62F, 0.62F, 0.62F);
                pose.translate(-0.5F, 0, -0.5F);
                state.parcel.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
            }
        }
    }
}

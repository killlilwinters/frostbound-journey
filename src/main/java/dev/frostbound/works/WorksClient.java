package dev.frostbound.works;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.client.RigMesh;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** The one thing in the Confectionery Works that moves in a way no block can: the lid of the treasury chest. */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class WorksClient {
    public WorksClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(WorksModule.TREASURY_ENTITY, context -> new ChestRenderer());
        renderers.register(bus);
    }

    private static final class ChestState extends BlockEntityRenderState {
        int stage;
        boolean whole;
    }

    private static final class ChestRenderer implements BlockEntityRenderer<TreasuryEntity, ChestState> {
        private static final Identifier TEXTURE = Frostbound.id("textures/entity/confectioner_treasury_chest.png");
        private final ChestModel chest = new ChestModel();

        @Override public AABB getRenderBoundingBox(TreasuryEntity entity) { return new AABB(entity.getBlockPos()).inflate(1, 1, 1); }

        @Override public ChestState createRenderState() { return new ChestState(); }

        @Override public void extractRenderState(TreasuryEntity chest, ChestState state, float partialTicks, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, camera, breaking);
            state.stage = chest.getBlockState().getValue(TreasuryChestBlock.STAGE);
            state.whole = chest.getBlockState().getValue(TreasuryChestBlock.SIDE) == TreasuryChestBlock.Side.MIDDLE;
        }

        @Override public void submit(ChestState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (!state.whole) return;
            pose.pushPose();
            pose.translate(0.5F, 1.5F, 0.5F);
            pose.scale(1, -1, -1);                                                                           // its front looks south, down the vault
            collector.submitModel(chest, state.stage, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    private static final class ChestModel extends Model<Integer> {
        ChestModel() { super(RigMesh.load("confectioner_treasury_chest").bakeRoot(), RenderTypes::entityCutout); }

        @Override public void setupAnim(Integer stage) {
            super.setupAnim(stage);
            float t = stage / (float) TreasuryChestBlock.OPEN;
            root.getChild("lid").xRot = -1.35F * t * t * (3 - 2 * t);
            root.getChild("lock").visible = stage == 0;
        }
    }
}

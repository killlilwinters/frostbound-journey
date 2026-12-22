package dev.frostbound.outpost;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class OutpostClient {
    public OutpostClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(OutpostModule.VAULT_ENTITY, context -> new WarChestRenderer());
        renderers.register(bus);
    }

    private static final class ChestState extends BlockEntityRenderState {
        int stage;
    }

    private static final class WarChestRenderer implements BlockEntityRenderer<VaultEntity, ChestState> {
        private final ChestModel chest = new ChestModel(false);
        private final ChestModel rivets = new ChestModel(true);

        @Override public AABB getRenderBoundingBox(VaultEntity entity) {
            var pos = entity.getBlockPos();
            return AABB.encapsulatingFullBlocks(pos, pos.east().above()).inflate(0.5);
        }

        @Override public ChestState createRenderState() { return new ChestState(); }

        @Override public void extractRenderState(VaultEntity chest, ChestState state, float partialTicks,
                                                 Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, camera, breaking);
            state.stage = chest.getBlockState().getValue(VaultBlock.STAGE);
        }

        @Override public void submit(ChestState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            collector.submitModel(chest, state.stage, pose, Frostbound.id("textures/entity/glacial_war_chest.png"),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            collector.submitModel(rivets, state.stage, pose, Frostbound.id("textures/entity/glacial_war_chest.png"),
                    0xF000F0, OverlayTexture.NO_OVERLAY, 0);
        }
    }

    private static final class ChestModel extends Model<Integer> {
        ChestModel(boolean glow) { super(mesh(glow).bakeRoot(), RenderTypes::entitySolid); }

        private static LayerDefinition mesh(boolean glow) {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            if (glow) {
                var studs = CubeListBuilder.create();
                var gems = CubeListBuilder.create();
                for (int x : new int[]{0,8,21,29}) {
                    studs.texOffs(0,49).addBox(x+0.5F,7,-0.25F,2,2,1);
                    gems.texOffs(0,49).addBox(x+0.5F,1,-15.25F,2,2,1);
                }
                root.addOrReplaceChild("base", studs, PartPose.ZERO);
                root.addOrReplaceChild("lid", gems, PartPose.offset(0,10,15));
                return LayerDefinition.create(mesh,128,64);
            }
            var base = CubeListBuilder.create().texOffs(0,0).addBox(1,0,1,30,10,14);
            var lid = CubeListBuilder.create().texOffs(0,25).addBox(1,0,-14,30,6,14);
            for (int x : new int[]{0,8,21,29}) {
                base.texOffs(90,0).addBox(x,0,0,3,10,16);
                lid.texOffs(90,28).addBox(x,0,-15,3,7,16);
                base.texOffs(0,49).addBox(x,0,-0.5F,3,3,3);
            }
            root.addOrReplaceChild("base", base, PartPose.ZERO);
            root.addOrReplaceChild("lid", lid, PartPose.offset(0,10,15));
            root.addOrReplaceChild("lock", CubeListBuilder.create().texOffs(16,48).addBox(13,4,-1,6,6,3)
                    .texOffs(40,48).addBox(14,10,0,4,3,2), PartPose.ZERO);
            return LayerDefinition.create(mesh, 128, 64);
        }

        @Override public void setupAnim(Integer stage) {
            super.setupAnim(stage);
            float t = Math.max(0, stage - 1) / (float)(VaultBlock.OPEN - 1);
            root.getChild("lid").xRot = 1.64F * t * t * (3 - 2*t);
            if (root.hasChild("lock")) root.getChild("lock").visible = stage == 0;
        }
    }
}

package dev.frostbound.outpost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.client.RigMesh;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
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
        renderers.registerRenderer(OutpostModule.RACK_ENTITY, RackRenderer::new);
        renderers.registerRenderer(OutpostModule.BALLISTA_ENTITY, BallistaRenderer::new);
        renderers.register(bus);
    }

    private static final class ChestState extends BlockEntityRenderState {
        int stage;
        boolean whole;
    }

    private static final class WarChestRenderer implements BlockEntityRenderer<VaultEntity, ChestState> {
        private static final Identifier TEXTURE = Frostbound.id("textures/entity/glacial_war_chest.png");
        private final ChestModel chest = new ChestModel();

        @Override public AABB getRenderBoundingBox(VaultEntity entity) {
            return new AABB(entity.getBlockPos()).inflate(1, 1, 1);
        }

        @Override public ChestState createRenderState() { return new ChestState(); }

        @Override public void extractRenderState(VaultEntity chest, ChestState state, float partialTicks,
                                                 Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, camera, breaking);
            state.stage = chest.getBlockState().getValue(VaultBlock.STAGE);
            state.whole = chest.getBlockState().getValue(VaultBlock.SIDE) == VaultBlock.Side.MIDDLE;
        }

        @Override public void submit(ChestState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (!state.whole) return;
            pose.pushPose();
            pose.translate(0.5F, 1.5F, 0.5F);
            pose.scale(-1, -1, 1);
            collector.submitModel(chest, state.stage, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    private static final class ChestModel extends Model<Integer> {
        ChestModel() { super(RigMesh.load("glacial_war_chest").bakeRoot(), RenderTypes::entityCutout); }

        @Override public void setupAnim(Integer stage) {
            super.setupAnim(stage);
            float t = Math.max(0, stage - 1) / (float)(VaultBlock.OPEN - 1);
            root.getChild("lid").xRot = -1.35F * t * t * (3 - 2*t);
            root.getChild("lock").visible = stage == 0;
        }
    }

    private static final class BallistaState extends BlockEntityRenderState {
        final ItemStackRenderState mount = new ItemStackRenderState(), bow = new ItemStackRenderState();
        float yaw, pitch;
    }

    /** The foot is an ordinary block model. The fork on it turns, and the bow in the fork tilts. */
    private static final class BallistaRenderer implements BlockEntityRenderer<BallistaEntity, BallistaState> {
        private final ItemModelResolver resolver;
        /** Made when the first ballista is drawn: this renderer is built while resources load, and items have no components yet then. */
        private ItemStack mount, bow;

        BallistaRenderer(BlockEntityRendererProvider.Context context) { resolver = context.itemModelResolver(); }

        private static ItemStack part(String name) {
            var stack = new ItemStack(OutpostModule.BALLISTA.get());
            stack.set(DataComponents.ITEM_MODEL, Frostbound.id("ice_ballista_" + name));
            return stack;
        }

        @Override public AABB getRenderBoundingBox(BallistaEntity entity) { return new AABB(entity.getBlockPos()).inflate(1.5); }

        /** As far as the towers it stands on are looked at. */
        @Override public int getViewDistance() { return 192; }

        @Override public BallistaState createRenderState() { return new BallistaState(); }

        @Override public void extractRenderState(BallistaEntity ballista, BallistaState state, float partialTicks,
                                                 Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(ballista, state, partialTicks, camera, breaking);
            if (mount == null) {
                mount = part("mount");
                bow = part("bow");
            }
            state.yaw = ballista.shownYaw(partialTicks);
            state.pitch = ballista.shownPitch(partialTicks);
            resolver.updateForTopItem(state.mount, mount, ItemDisplayContext.NONE, ballista.getLevel(), null, 0);
            resolver.updateForTopItem(state.bow, bow, ItemDisplayContext.NONE, ballista.getLevel(), null, 0);
        }

        @Override public void submit(BallistaState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            float down = 0.5F - (float)BallistaEntity.PIVOT;
            pose.pushPose();
            pose.translate(0.5F, (float)BallistaEntity.PIVOT, 0.5F);
            pose.rotateDegrees(Axis.YP, 180 - state.yaw);                    // the models look north
            pose.pushPose();
            pose.translate(0, down, 0);
            state.mount.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
            pose.rotateDegrees(Axis.XP, -state.pitch);
            pose.translate(0, down, 0);
            state.bow.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    private static final class RackState extends BlockEntityRenderState {
        final ItemStackRenderState[] items = {new ItemStackRenderState(), new ItemStackRenderState()};
        final float[] turn = new float[2];
        float yaw;
    }

    /** The weapons lean against the rail: blades with the point down in the trough, everything else standing on its haft. */
    private static final class RackRenderer implements BlockEntityRenderer<RackEntity, RackState> {
        private final ItemModelResolver resolver;

        RackRenderer(BlockEntityRendererProvider.Context context) { resolver = context.itemModelResolver(); }

        @Override public AABB getRenderBoundingBox(RackEntity entity) { return new AABB(entity.getBlockPos()).inflate(0.5); }

        @Override public RackState createRenderState() { return new RackState(); }

        @Override public void extractRenderState(RackEntity rack, RackState state, float partialTicks,
                                                 Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(rack, state, partialTicks, camera, breaking);
            state.yaw = -rack.getBlockState().getValue(RackBlock.FACING).toYRot();
            int seed = HashCommon.long2int(rack.getBlockPos().asLong());
            for (int i = 0; i < 2; i++) {
                var stack = rack.items.get(i);
                resolver.updateForTopItem(state.items[i], stack, ItemDisplayContext.NONE, rack.getLevel(), null, seed + i);
                int lean = Math.floorMod(HashCommon.mix(seed + i * 31), 13) - 6;
                state.turn[i] = (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.SPEARS) ? -135 : 45) + lean;
            }
        }

        @Override public void submit(RackState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            for (int i = 0; i < 2; i++) {
                if (state.items[i].isEmpty()) continue;
                pose.pushPose();
                pose.translate(0.5F, 0.72F, 0.5F);
                pose.rotateDegrees(Axis.YP, state.yaw);
                pose.translate(i * 0.5F - 0.25F, 0, -0.13F + i * 0.03F);
                pose.rotateDegrees(Axis.XP, -13);
                pose.rotateDegrees(Axis.ZP, state.turn[i]);
                pose.scale(0.88F, 0.88F, 0.88F);
                state.items[i].submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
            }
        }
    }
}

package dev.frostbound.citadel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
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
        boolean gear, brass;
        // gear
        int size;
        float angle;
        Direction.Axis axis;
        // conveyor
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
        private final SpriteGetter sprites;
        private final ItemModelResolver items;

        MachineRenderer(BlockEntityRendererProvider.Context context) {
            models = context.blockModelResolver();
            sprites = context.sprites();
            items = context.itemModelResolver();
        }

        @Override public MachineState createRenderState() { return new MachineState(); }

        @Override public int getViewDistance() { return 192; }

        @Override public boolean shouldRender(MachineEntity machine, Vec3 camera) {
            BlockState state = machine.getBlockState();
            int reach = state.hasProperty(ClockworkGearBlock.SIZE) ? 24 + 17 * state.getValue(ClockworkGearBlock.SIZE) : 48;
            return Vec3.atCenterOf(machine.getBlockPos()).closerThan(camera, reach);
        }

        @Override public AABB getRenderBoundingBox(MachineEntity machine) {
            BlockState state = machine.getBlockState();
            return new AABB(machine.getBlockPos()).inflate(state.hasProperty(ClockworkGearBlock.SIZE) ? state.getValue(ClockworkGearBlock.SIZE) + 1 : 0.5);
        }

        @Override public void extractRenderState(MachineEntity machine, MachineState out, float partialTicks, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(machine, out, partialTicks, camera, breaking);
            BlockState state = machine.getBlockState();
            long time = machine.getLevel().getGameTime();
            out.gear = state.hasProperty(ClockworkGearBlock.SIZE);
            if (out.gear) {
                out.size = state.getValue(ClockworkGearBlock.SIZE);
                out.axis = state.getValue(ClockworkGearBlock.AXIS);
                out.brass = state.getValue(ClockworkGearBlock.BRASS);
                double period = ClockworkGearBlock.period(out.size);
                float turned = (float)(((time % (long)period) + partialTicks) / period * 360);
                out.angle = state.getValue(ClockworkGearBlock.REVERSED) ? -turned : turned;
                return;
            }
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
            if (state.gear) {
                pose.pushPose();
                pose.translate(0.5F, 0.5F, 0.5F);
                if (state.axis == Direction.Axis.X) pose.rotateDegrees(Axis.YP, 90);
                if (state.axis == Direction.Axis.Y) pose.rotateDegrees(Axis.XP, 90);
                pose.rotateDegrees(Axis.ZP, state.angle);
                var wheel = new Wheel(state.size, state.lightCoords, sprite("minecraft", state.brass ? "stripped_dark_oak_log" : "stripped_spruce_log"),
                        state.brass ? sprite(Frostbound.MODID, "weathered_brass_block") : sprite("minecraft", "exposed_cut_copper"), sprite(Frostbound.MODID, "brass_block"));
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), wheel::draw);
                pose.popPose();
            } else if (state.loaded) {
                pose.pushPose();
                float d = state.along - 0.5F;
                pose.translate(0.5F + state.way.getStepX() * d, 7 / 16F, 0.5F + state.way.getStepZ() * d);
                if (state.sweets) {                                                                   // flat on the belt, as they come out of the moulds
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

        private TextureAtlasSprite sprite(String space, String name) {
            return sprites.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.fromNamespaceAndPath(space, "block/" + name)));
        }
    }

    /** A spoked wheel built from boxes and dressed in block textures at their usual scale. It lies in the XY plane. */
    private record Wheel(int size, int light, TextureAtlasSprite wood, TextureAtlasSprite copper, TextureAtlasSprite brass) {
        void draw(PoseStack.Pose pose, VertexConsumer out) {
            float r = size - 0.35F, thick = 0.22F + size * 0.03F, deep = 0.35F + size * 0.07F;
            int teeth = ClockworkGearBlock.teeth(size);
            ring(pose, out, r - deep, deep, thick, teeth, copper);
            if (size > 6) ring(pose, out, r * 0.5F, 0.5F, thick * 0.8F, 12, wood);
            float tooth = (float)(Math.PI * r / teeth) * 0.95F, height = 0.35F + size * 0.05F;
            for (int i = 0; i < teeth; i++) box(pose, out, turn(i * 360F / teeth), -tooth / 2, r - 0.05F, -thick * 0.85F, tooth / 2, r + height, thick * 0.85F, brass);
            int spokes = size > 6 ? 8 : size > 2 ? 6 : 4;
            float arm = 0.14F + size * 0.03F;
            for (int i = 0; i < spokes; i++) box(pose, out, turn(i * 360F / spokes), -arm, 0, -thick * 0.6F, arm, r - deep + 0.05F, thick * 0.6F, wood);
            float hub = 0.3F + size * 0.08F;
            for (int i = 0; i < 2; i++) box(pose, out, turn(i * 45), -hub, -hub, -thick - 0.12F - i * 0.03F, hub, hub, thick + 0.12F + i * 0.03F, brass);
            box(pose, out, turn(0), -0.18F, -0.18F, -0.5F - thick, 0.18F, 0.18F, 0.5F + thick, copper);
        }

        private static float[] turn(float degrees) {
            float a = degrees * Mth.DEG_TO_RAD;
            return new float[]{Mth.cos(a), Mth.sin(a)};
        }

        private void ring(PoseStack.Pose pose, VertexConsumer out, float inner, float deep, float thick, int parts, TextureAtlasSprite skin) {
            float half = (float)Math.tan(Math.PI / parts) * (inner + deep);
            for (int i = 0; i < parts; i++) box(pose, out, turn((i + 0.5F) * 360 / parts), -half, inner, -thick, half, inner + deep, thick, skin);
        }

        private void box(PoseStack.Pose pose, VertexConsumer out, float[] turn, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite skin) {
            for (float y = y0; y < y1 - 0.001F; y++) {
                float t = Math.min(y + 1, y1);
                for (float x = x0; x < x1 - 0.001F; x++) {
                    float s = Math.min(x + 1, x1);
                    quad(pose, out, turn, skin, 0, 0, 1, s - x, t - y, x, y, z1, s, y, z1, s, t, z1, x, t, z1);
                    quad(pose, out, turn, skin, 0, 0, -1, s - x, t - y, s, y, z0, x, y, z0, x, t, z0, s, t, z0);
                }
                quad(pose, out, turn, skin, 1, 0, 0, Math.min(1, z1 - z0), t - y, x1, y, z1, x1, y, z0, x1, t, z0, x1, t, z1);
                quad(pose, out, turn, skin, -1, 0, 0, Math.min(1, z1 - z0), t - y, x0, y, z0, x0, y, z1, x0, t, z1, x0, t, z0);
            }
            for (float x = x0; x < x1 - 0.001F; x++) {
                float s = Math.min(x + 1, x1);
                quad(pose, out, turn, skin, 0, 1, 0, s - x, Math.min(1, z1 - z0), x, y1, z1, s, y1, z1, s, y1, z0, x, y1, z0);
                quad(pose, out, turn, skin, 0, -1, 0, s - x, Math.min(1, z1 - z0), x, y0, z0, s, y0, z0, s, y0, z1, x, y0, z1);
            }
        }

        private void quad(PoseStack.Pose pose, VertexConsumer out, float[] turn, TextureAtlasSprite skin, float nx, float ny, float nz, float w, float h, float... p) {
            float[] u = {0, w, w, 0}, v = {h, h, 0, 0};
            float rx = nx * turn[0] - ny * turn[1], ry = nx * turn[1] + ny * turn[0];
            for (int i = 0; i < 4; i++) {
                float x = p[i * 3], y = p[i * 3 + 1];
                out.addVertex(pose, x * turn[0] - y * turn[1], x * turn[1] + y * turn[0], p[i * 3 + 2]).setColor(-1).setUv(skin.getU(u[i]), skin.getV(v[i]))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, rx, ry, nz);
            }
        }
    }
}

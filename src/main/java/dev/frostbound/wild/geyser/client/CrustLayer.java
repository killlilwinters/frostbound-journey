package dev.frostbound.wild.geyser.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.wild.geyser.Crust;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Rock candy on somebody's back ({@link Crust}): everybody sees how much of it there is, and whoever wears it sees its points at the edge of the screen. */
@EventBusSubscriber(modid = Frostbound.MODID, value = Dist.CLIENT)
public final class CrustLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private record Seen(int stage, float shiver, boolean overCoat) {}

    /** One crystal: from which step on, where on the back (from the neck down, the back at 2), how thick and long, which way, and where the shaft and the box that makes its edge are on the texture. The table is CRUST in peppermint_geyser_springs.py. */
    private record Crystal(int stage, double x, double y, double z, int thick, int length, int back, int side, int u, int v, int tipU, int tipV) {}

    private static final Crystal[] ALL = {
        new Crystal(1, 2, 4, 2, 1, 3, -60, -10, 18, 24, 0, 0), new Crystal(1, -1, 5.6, 2, 2, 3, -74, 12, 10, 24, 22, 24),
        new Crystal(2, -2.8, 2.6, 1.8, 2, 5, -46, 18, 30, 16, 26, 24), new Crystal(2, 1.4, 8, 2, 2, 4, -80, -16, 46, 16, 22, 24),
        new Crystal(3, 3, 1.2, 0.8, 2, 6, -24, -26, 0, 16, 22, 24), new Crystal(3, -2, 9.2, 2, 3, 5, -72, 14, 52, 0, 54, 16),
        new Crystal(4, 0.2, 2.4, 1.8, 3, 9, -42, -6, 28, 0, 54, 16), new Crystal(4, 3.2, 6, 1.8, 3, 5, -66, -34, 52, 0, 54, 16), new Crystal(4, -3.6, 1, 1, 2, 5, -20, 34, 38, 16, 22, 24),
        new Crystal(5, -1.6, 1.4, 1.4, 4, 12, -26, 10, 0, 0, 16, 16), new Crystal(5, 2.2, 1.2, 1.6, 3, 10, -34, -16, 16, 0, 0, 24), new Crystal(5, -3.4, 7, 1.8, 3, 7, -70, 34, 40, 0, 0, 24), new Crystal(5, 0.6, 10.6, 1.8, 2, 6, -86, -4, 8, 16, 26, 24),
    };
    private static final ContextKey<Seen> SEEN = new ContextKey<>(Frostbound.id("rock_candy_crust"));
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(Frostbound.id("rock_candy_crust"), "main");
    private static final Identifier SKIN = Frostbound.id("textures/entity/player/crust.png"), LEFT = Frostbound.id("textures/gui/crust/left.png"), RIGHT = Frostbound.id("textures/gui/crust/right.png");
    /** The size of these two, and how far they come in with every step. */
    private static final int EDGE = 64, IN = 10;
    private static float in;

    private final ModelPart[] steps = new ModelPart[Crust.MOST];

    private CrustLayer(RenderLayerParent<AvatarRenderState, PlayerModel> player, ModelPart root) {
        super(player);
        for (int k = 0; k < steps.length; k++) steps[k] = root.getChild("step_" + (k + 1));
    }

    private static LayerDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        for (int step = 1; step <= Crust.MOST; step++) {
            PartDefinition of = mesh.getRoot().addOrReplaceChild("step_" + step, CubeListBuilder.create(), PartPose.ZERO);
            for (int k = 0; k < ALL.length; k++) {
                Crystal c = ALL[k];
                if (c.stage != step) continue;
                float half = c.thick / 2F;
                PartDefinition shaft = of.addOrReplaceChild("crystal_" + k, CubeListBuilder.create().texOffs(c.u, c.v).addBox(-half, 1 - c.length, -half, c.thick, c.length, c.thick),
                    PartPose.offsetAndRotation((float) c.x, (float) c.y, (float) c.z, c.back * Mth.DEG_TO_RAD, 0, c.side * Mth.DEG_TO_RAD));
                if (c.thick == 1) continue;
                int wide = c.thick - 1, deep = c.thick == 2 ? 1 : c.thick;
                shaft.addOrReplaceChild("edge", CubeListBuilder.create().texOffs(c.tipU, c.tipV).addBox(-wide / 2F, -wide / 2F, -deep / 2F, wide, wide, deep, new CubeDeformation(c.thick == 2 ? 0.2F : c.thick == 3 ? -0.02F : -0.11F)),
                    PartPose.offsetAndRotation(0, 1.05F - c.length, 0, 0, 0, Mth.PI / 4));
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions event) { event.registerLayerDefinition(LAYER, CrustLayer::shape); }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) renderer.addLayer(new CrustLayer(renderer, event.getEntityModels().bakeLayer(LAYER)));
        }
    }

    @SubscribeEvent
    static void states(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Crust crust = Crust.of((LivingEntity) avatar);
                if (crust.stage() > 0) state.setRenderData(SEEN, new Seen(crust.stage(), crust.bursting() ? Mth.sin(state.ageInTicks * 2.6F) * 0.035F : 0, !state.chestEquipment.isEmpty()));
            }
        });
    }

    @SubscribeEvent static void hud(RegisterHudLayersEvent event) { event.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, Frostbound.id("rock_candy_crust"), CrustLayer::edges); }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector to, int light, AvatarRenderState state, float yRot, float xRot) {
        Seen seen = state.getRenderData(SEEN);
        if (seen == null || state.isInvisible) return;
        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        pose.translate(seen.shiver(), 0, seen.overCoat() ? 0.05F : 0);
        for (int k = 0; k < seen.stage(); k++) to.submitModelPart(steps[k], pose, RenderTypes.entityTranslucent(SKIN), light, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }

    private static void edges(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        Crust crust = Crust.of(player);
        in += (crust.stage() - in) * Math.min(1, 0.2F * mc.getDeltaTracker().getGameTimeDeltaTicks());
        if (in < 0.05F || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() || !FrostboundConfig.CLIENT.frostVignette.get()) return;
        int out = EDGE - Math.round(in * IN) - 4 + (crust.bursting() ? (int) (player.tickCount & 1) : 0), y = g.guiHeight() - EDGE + out * 2 / 3;
        g.blit(GuiPipeline.TEXTURED, LEFT, -out, y, 0, 0, EDGE, EDGE, EDGE, EDGE, ARGB.white(0.9F));
        g.blit(GuiPipeline.TEXTURED, RIGHT, g.guiWidth() - EDGE + out, y, 0, 0, EDGE, EDGE, EDGE, EDGE, ARGB.white(0.9F));
    }
}

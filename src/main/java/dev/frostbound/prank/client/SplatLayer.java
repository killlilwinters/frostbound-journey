package dev.frostbound.prank.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.prank.Pranks;
import dev.frostbound.prank.Splat;
import java.util.stream.IntStream;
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
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** What is left of a snowball on the head it hit: others see it stick there and melt, and whoever wears it has snow in their eyes for a moment. */
public final class SplatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private record Seen(int stage, int side, boolean overHelmet) {}

    private static final ContextKey<Seen> SEEN = new ContextKey<>(Frostbound.id("snow_splat"));
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(Frostbound.id("snow_splat"), "main");
    private static final Identifier[] MELTING = IntStream.range(0, Splat.STAGES).mapToObj(k -> Frostbound.id("textures/entity/player/snow_splat_" + k + ".png")).toArray(Identifier[]::new);
    /** The game's own picture for somebody who stands in powder snow. */
    private static final Identifier IN_THE_EYES = Identifier.withDefaultNamespace("textures/misc/powder_snow_outline.png");
    private static final float BLINKS = 35;
    private final ModelPart snow;

    private SplatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> player, ModelPart root) {
        super(player);
        snow = root.getChild("snow");
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> e.registerLayerDefinition(LAYER, SplatLayer::shape));
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (PlayerModelType skin : e.getSkins()) {
                AvatarRenderer<AbstractClientPlayer> renderer = e.getPlayerRenderer(skin);
                if (renderer != null) renderer.addLayer(new SplatLayer(renderer, e.getEntityModels().bakeLayer(LAYER)));
            }
        });
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Splat splat = avatar.getExistingData(Pranks.SPLAT).orElse(Splat.NONE);
                int stage = splat.stage(avatar.level().getGameTime());
                if (stage < Splat.STAGES) state.setRenderData(SEEN, new Seen(stage, splat.side(), !state.headEquipment.isEmpty()));
            }
        }));
        modBus.addListener((RegisterHudLayersEvent e) -> e.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, Frostbound.id("snow_splat"), SplatLayer::inTheEyes));
    }

    /** A skin of snow around the head, painted only where it was hit, and two lumps that stick out of it. */
    private static LayerDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("snow", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.62F))
            .texOffs(32, 0).addBox(-2.6F, -6.6F, -5.6F, 5, 4, 1)
            .texOffs(32, 5).addBox(-1.2F, -7.4F, -5.4F, 3, 1, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector to, int light, AvatarRenderState state, float yRot, float xRot) {
        Seen seen = state.getRenderData(SEEN);
        if (seen == null || state.isInvisible) return;
        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().translateToHead(pose);
        pose.rotate(Axis.YP, (float) Math.PI / 2 * seen.side());
        if (seen.overHelmet()) {
            pose.translate(0, -0.25F, 0);
            pose.scale(1.13F, 1.13F, 1.13F);
            pose.translate(0, 0.25F, 0);
        }
        to.submitModelPart(snow, pose, RenderTypes.entityCutout(MELTING[seen.stage()]), light, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }

    private static void inTheEyes(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() || !FrostboundConfig.CLIENT.frostVignette.get()) return;
        float age = player.level().getGameTime() - player.getExistingData(Pranks.SPLAT).orElse(Splat.NONE).since() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (age < 0 || age >= BLINKS) return;
        float left = 1 - age / BLINKS;
        g.blit(GuiPipeline.TEXTURED, IN_THE_EYES, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), ARGB.white(Math.min(1, left * 1.6F) * 0.9F));
    }
}

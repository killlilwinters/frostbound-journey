package dev.frostbound.entity.client;

import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers.Walker;
import dev.frostbound.keeper.FallenArchDeacon;
import dev.frostbound.keeper.KeeperModule;
import dev.frostbound.keeper.WeepingFrostStatue;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The keeper of the seal in both his shapes, the statues, and the eye that shows the way to them. */
final class KeeperRenderers {
    private static final DataTicket<Boolean> TORN = DataTicket.create("frostbound_torn", Boolean.class);
    private static final DataTicket<Vec3> GAZE = DataTicket.create("frostbound_gaze", Vec3.class), SECOND_GAZE = DataTicket.create("frostbound_second_gaze", Vec3.class);

    static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(KeeperModule.KEEPER, KeeperRenderer::new);
        renderers.registerRenderer(KeeperModule.STATUE, c -> new StatueRenderer<>(c, KeeperModule.STATUE.get()));
        renderers.registerRenderer(KeeperModule.EYE_IN_FLIGHT, c -> new ThrownItemRenderer<>(c, 1.0F, true));
    }

    private KeeperRenderers() {}

    /** One creature, two bodies. */
    private static final class KeeperModel extends DefaultedEntityGeoModel<FallenArchDeacon> {
        private static final Identifier MAN = Frostbound.id("fallen_arch_deacon"), SERAPH = Frostbound.id("glacial_seraph");

        KeeperModel() { super(MAN); }

        private static Identifier who(GeoRenderState state) { return Boolean.TRUE.equals(state.getGeckolibData(TORN)) ? SERAPH : MAN; }

        @Override public Identifier getModelResource(GeoRenderState state) { return buildFormattedModelPath(who(state)); }
        @Override public Identifier getTextureResource(GeoRenderState state) { return buildFormattedTexturePath(who(state)); }
        @Override public Identifier getAnimationResource(FallenArchDeacon keeper) { return buildFormattedAnimationPath(keeper.isSeraph() ? SERAPH : MAN); }
    }

    private static final class KeeperRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<FallenArchDeacon, R> {
        private static final float HEART = 2.5F;

        KeeperRenderer(EntityRendererProvider.Context context) {
            super(context, new KeeperModel(), Gait.HEAVY, 0.9F, true, false);
        }

        @Override
        public void addRenderData(FallenArchDeacon keeper, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(keeper, related, state, partialTick);
            state.addGeckolibData(TORN, keeper.isSeraph());
            state.addGeckolibData(GAZE, keeper.beam(0, partialTick));
            state.addGeckolibData(SECOND_GAZE, keeper.beam(1, partialTick));
        }

        /** The beam is still there when what sends it is behind you. */
        @Override protected boolean affectedByCulling(FallenArchDeacon keeper) { return !keeper.isSeraph(); }
        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0.0F; }
        @Override protected float getShadowRadius(R state) { return Boolean.TRUE.equals(state.getGeckolibData(TORN)) ? 1.8F : 0.9F; }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            ray(state, state.getGeckolibData(GAZE), pose, nodes);
            ray(state, state.getGeckolibData(SECOND_GAZE), pose, nodes);
        }

        private void ray(R state, @Nullable Vec3 end, PoseStack pose, SubmitNodeCollector nodes) {
            if (end == null) return;
            Vec3 to = end.subtract(0.0, HEART, 0.0);
            pose.pushPose();
            pose.translate(0.0F, HEART, 0.0F);
            CitadelRenderers.beam(pose, nodes, to, state.ageInTicks, 0.2F, 0.46F);
            pose.popPose();
        }
    }

    /** It stands as it stands: nothing about it turns with the player. */
    private static final class StatueRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<WeepingFrostStatue, R> {
        StatueRenderer(EntityRendererProvider.Context context, EntityType<? extends WeepingFrostStatue> type) {
            super(context, type, Gait.NONE, 0.45F, true, false);
        }

        @Override public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {}
        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0.0F; }
    }
}

package dev.frostbound.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.client.GeoRenderers.Walker;
import dev.frostbound.entity.client.GeoRenderers.Walker.Gait;
import dev.frostbound.entity.vehicle.Sled;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class MobClient {
    public MobClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(ModEntities.REINDEER, c -> new GeoRenderers.ReindeerRenderer<>(c, ModEntities.REINDEER.get()));
        renderers.registerRenderer(ModEntities.FESTIVE_LLAMA, c -> new GeoRenderers.LlamaRenderer<>(c, ModEntities.FESTIVE_LLAMA.get()));
        renderers.registerRenderer(ModEntities.FESTIVE_SNOW_GOLEM, c -> new Walker<>(c, ModEntities.FESTIVE_SNOW_GOLEM.get(), Gait.NONE, 0.5F, false, false));
        renderers.registerRenderer(ModEntities.NUTCRACKER_GOLEM, c -> new Walker<>(c, ModEntities.NUTCRACKER_GOLEM.get(), Gait.HEAVY, 0.8F, false, false));
        renderers.registerRenderer(ModEntities.ICE_WALKER, c -> new Walker<>(c, ModEntities.ICE_WALKER.get(), Gait.BIPED, 0.5F, true, true));
        renderers.registerRenderer(ModEntities.ICE_ARCHER, c -> new Walker<>(c, ModEntities.ICE_ARCHER.get(), Gait.BIPED, 0.5F, true, true));
        renderers.registerRenderer(ModEntities.FROST_WRAITH, c -> new GeoRenderers.WraithRenderer<>(c, ModEntities.FROST_WRAITH.get()));
        renderers.registerRenderer(ModEntities.SNOWBALL_GOBLIN, c -> new GeoRenderers.GoblinRenderer<>(c, ModEntities.SNOWBALL_GOBLIN.get()));
        renderers.registerRenderer(ModEntities.FROST_PILLAGER, c -> new Walker<>(c, ModEntities.FROST_PILLAGER.get(), Gait.BIPED, 0.5F, true, true));
        renderers.registerRenderer(ModEntities.FROST_BRUTE, c -> new Walker<>(c, ModEntities.FROST_BRUTE.get(), Gait.HEAVY, 0.9F, true, false));
        renderers.registerRenderer(ModEntities.GOBLIN_FOREMAN, c -> new GeoRenderers.GoblinRenderer<>(c, ModEntities.GOBLIN_FOREMAN.get()));
        renderers.registerRenderer(ModEntities.GLACIAL_FOREMAN, c -> new GeoRenderers.ForemanRenderer<>(c, ModEntities.GLACIAL_FOREMAN.get()));
        renderers.registerRenderer(ModEntities.RIMEHORN, c -> new Walker<>(c, ModEntities.RIMEHORN.get(), Gait.QUADRUPED, 1.1F, true, false));
        renderers.registerRenderer(ModEntities.LOBBER, c -> new Walker<>(c, ModEntities.LOBBER.get(), Gait.BIPED, 0.6F, true, false));
        renderers.registerRenderer(ModEntities.FROST_CORSAIR, c -> new GeoRenderers.SpectreRenderer<>(c, ModEntities.FROST_CORSAIR.get()));
        renderers.registerRenderer(ModEntities.FROST_PIRATE_CAPTAIN, c -> new GeoRenderers.SpectreRenderer<>(c, ModEntities.FROST_PIRATE_CAPTAIN.get()));
        renderers.registerRenderer(ModEntities.BURIED_ONE, c -> new GeoRenderers.BuriedRenderer<>(c, ModEntities.BURIED_ONE.get()));
        renderers.registerRenderer(ModEntities.UNDEAD_ICEMAN, c -> new Walker<>(c, ModEntities.UNDEAD_ICEMAN.get(), Gait.BIPED, 0.5F, true, true));
        renderers.registerRenderer(ModEntities.UNDEAD_ICE_ARCHER, c -> new Walker<>(c, ModEntities.UNDEAD_ICE_ARCHER.get(), Gait.BIPED, 0.5F, true, true));
        renderers.registerRenderer(ModEntities.LABYRINTH_WARDEN, c -> new Walker<>(c, ModEntities.LABYRINTH_WARDEN.get(), Gait.HEAVY, 0.7F, true, false));
        renderers.registerRenderer(ModEntities.GILDED_WARDEN, c -> new Walker<>(c, ModEntities.GILDED_WARDEN.get(), Gait.HEAVY, 0.7F, true, false));
        renderers.registerRenderer(ModEntities.TALLOW_MIMIC, c -> new Walker<>(c, ModEntities.TALLOW_MIMIC.get(), Gait.NONE, 0.6F, true, false));

        renderers.registerRenderer(ModEntities.FROST_ARROW, c -> new FrostArrowRenderer(c, "frost_arrow", false));
        renderers.registerRenderer(ModEntities.FROST_BOLT, c -> new FrostArrowRenderer(c, "frost_bolt", true));
        renderers.registerRenderer(ModEntities.PACKED_SNOWBALL, ThrownItemRenderer::new);
        renderers.registerRenderer(ModEntities.SNOWBALL_GRENADE, c -> new ThrownItemRenderer<>(c, 1.2F, false));
        renderers.registerRenderer(ModEntities.ICE_CHUNK, c -> new IceChunkRenderer<>(c, 1.0F));
        renderers.registerRenderer(ModEntities.LOBBED_ICE, c -> new IceChunkRenderer<>(c, 0.55F));
        renderers.registerRenderer(ModEntities.SLED, c -> new SledRenderer<>(c));
        PresentRenderers.register(renderers);
        OrchardRenderers.register(renderers);
        CitadelRenderers.register(renderers);
        KeeperRenderers.register(renderers);
        renderers.register(bus);
    }

    private static final class FrostArrowRenderer extends ArrowRenderer<AbstractArrow, ArrowRenderState> {
        private final Identifier texture;
        private final boolean glows;

        FrostArrowRenderer(EntityRendererProvider.Context context, String name, boolean glows) {
            super(context);
            this.texture = Frostbound.id("textures/entity/projectiles/" + name + ".png");
            this.glows = glows;
        }

        @Override
        protected Identifier getTextureLocation(ArrowRenderState state) {
            return texture;
        }

        @Override
        protected int getBlockLightLevel(AbstractArrow arrow, BlockPos pos) {
            return glows ? 15 : super.getBlockLightLevel(arrow, pos);
        }

        @Override
        public ArrowRenderState createRenderState() {
            return new ArrowRenderState();
        }
    }

    /** A tumbling block of ice instead of a camera-facing sprite. */
    private static final class IceChunkRenderer<T extends Entity & ItemSupplier> extends ThrownItemRenderer<T> {
        private final float size;

        IceChunkRenderer(EntityRendererProvider.Context context, float size) {
            super(context);
            this.size = size;
            shadowRadius = 0.5F * size;
        }

        @Override
        public void submit(ThrownItemRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            pose.pushPose();
            pose.translate(0.0F, 0.45F * size, 0.0F);
            pose.rotateDegrees(Axis.YP, state.ageInTicks * 9.0F);
            pose.rotateDegrees(Axis.XP, state.ageInTicks * 17.0F);
            pose.scale(3.6F * size, 3.6F * size, 3.6F * size);
            pose.translate(0.0F, -0.1875F, 0.0F); // dropped-block items float above their origin
            state.item.submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }

    private static final class SledRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Sled, R> {
        SledRenderer(EntityRendererProvider.Context context) {
            super(context, ModEntities.SLED.get());
            shadowRadius = 0.8F;
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }
}

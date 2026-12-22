package dev.frostbound.nether;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.GhastRenderer;
import net.minecraft.client.renderer.entity.MagmaCubeRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.ZombifiedPiglinRenderer;
import net.minecraft.client.renderer.entity.state.GhastRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.entity.state.ZombifiedPiglinRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;

/** Vanilla's Nether models in repainted skins (see {@code client.Repaints}), steam over the lava, and no sprinting while flash-frozen. */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class NetherClient {
    /** Columns searched each tick. Over a lava sea every one steams, which keeps about a thousand puffs in the air. */
    private static final int STEAM_COLUMNS = 8;
    private static final ModelLayerLocation ICE_BLAZE = new ModelLayerLocation(Frostbound.id("ice_blaze"), "main");

    public NetherClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(NetherMobs.ICE_BLAZE, IceBlazeRenderer::new);
        renderers.registerRenderer(NetherMobs.ICE_PIGLIN, c -> new PiglinSkin(c, false));
        renderers.registerRenderer(NetherMobs.ICE_PIGLIN_BRUTE, c -> new PiglinSkin(c, true));
        renderers.registerRenderer(NetherMobs.ZOMBIFIED_ICE_PIGLIN, ZombifiedSkin::new);
        renderers.registerRenderer(NetherMobs.FROST_GHAST, GhastSkin::new);
        renderers.registerRenderer(NetherMobs.CRYO_SLIME, SlimeSkin::new);
        renderers.registerRenderer(NetherMobs.FLASH_BOLT, c -> new ThrownItemRenderer<>(c, 1.1F, true));
        renderers.registerRenderer(NetherMobs.SLEET_CHARGE, c -> new ThrownItemRenderer<>(c, 3.0F, true));
        renderers.register(bus);
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> event.registerLayerDefinition(ICE_BLAZE, NetherClient::iceBlaze));
        NeoForge.EVENT_BUS.addListener(NetherClient::steam);
        NeoForge.EVENT_BUS.addListener(NetherClient::holdSprint);
    }

    private static Identifier skin(String name) {
        return Frostbound.id("textures/entity/nether/" + name + ".png");
    }

    /** Vanilla's blaze with a dozen thicker, icicle-like rods (3x9x3). */
    private static LayerDefinition iceBlaze() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        CubeListBuilder rod = CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F);
        for (int i = 0; i < 12; i++) root.addOrReplaceChild("part" + i, rod, PartPose.ZERO);   // BlazeModel places them every frame
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static final class IceBlazeRenderer extends MobRenderer<IceBlaze, LivingEntityRenderState, BlazeModel> {
        private static final Identifier SKIN = skin("ice_blaze");

        IceBlazeRenderer(EntityRendererProvider.Context context) {
            super(context, new BlazeModel(context.bakeLayer(ICE_BLAZE)), 0.5F);
        }

        @Override
        protected int getBlockLightLevel(IceBlaze blaze, BlockPos pos) {
            return 15;
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return SKIN;
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }
    }

    private static final class PiglinSkin extends PiglinRenderer {
        private static final Identifier ADULT = skin("ice_piglin"), BABY = skin("ice_piglin_baby"), BRUTE = skin("ice_piglin_brute");

        PiglinSkin(EntityRendererProvider.Context context, boolean brute) {
            super(context, brute ? ModelLayers.PIGLIN_BRUTE : ModelLayers.PIGLIN, brute ? ModelLayers.PIGLIN_BRUTE : ModelLayers.PIGLIN_BABY,
                brute ? ModelLayers.PIGLIN_BRUTE_ARMOR : ModelLayers.PIGLIN_ARMOR, brute ? ModelLayers.PIGLIN_BRUTE_ARMOR : ModelLayers.PIGLIN_BABY_ARMOR);
        }

        @Override
        public Identifier getTextureLocation(PiglinRenderState state) {
            return state.isBrute ? BRUTE : state.isBaby ? BABY : ADULT;
        }
    }

    private static final class ZombifiedSkin extends ZombifiedPiglinRenderer {
        private static final Identifier ADULT = skin("zombified_ice_piglin"), BABY = skin("zombified_ice_piglin_baby");

        ZombifiedSkin(EntityRendererProvider.Context context) {
            super(context, ModelLayers.ZOMBIFIED_PIGLIN, ModelLayers.ZOMBIFIED_PIGLIN_BABY, ModelLayers.ZOMBIFIED_PIGLIN_ARMOR, ModelLayers.ZOMBIFIED_PIGLIN_BABY_ARMOR);
        }

        @Override
        public Identifier getTextureLocation(ZombifiedPiglinRenderState state) {
            return state.isBaby ? BABY : ADULT;
        }
    }

    private static final class GhastSkin extends GhastRenderer {
        private static final Identifier CALM = skin("frost_ghast"), SPITTING = skin("frost_ghast_shooting");

        GhastSkin(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public Identifier getTextureLocation(GhastRenderState state) {
            return state.isCharging ? SPITTING : CALM;
        }
    }

    private static final class SlimeSkin extends MagmaCubeRenderer {
        private static final Identifier SKIN = skin("cryo_slime");

        SlimeSkin(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public Identifier getTextureLocation(SlimeRenderState state) {
            return SKIN;
        }
    }

    /** White steam rises where the cold air meets open lava. */
    private static void steam(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Level.NETHER) return;
        RandomSource random = level.getRandom();
        BlockPos eye = mc.gameRenderer.mainCamera().blockPosition();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < STEAM_COLUMNS; i++) {
            at.set(eye.getX() + Mth.floor(random.triangle(0.0, 44.0)), eye.getY() + 8, eye.getZ() + Mth.floor(random.triangle(0.0, 44.0)));
            boolean open = false;
            for (int down = 0; down < 64; down++) {
                if (open && level.getFluidState(at).is(FluidTags.LAVA)) {
                    level.addParticle(ModParticles.STEAM.get(), true, false, at.getX() + random.nextDouble(), at.getY() + 1.2, at.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
                    break;
                }
                open = level.getBlockState(at).isAir();
                at.move(0, -1, 0);
            }
        }
    }

    /** The server stops a frozen runner too; doing it here as well keeps the view from stuttering. */
    private static void holdSprint(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !player.hasEffect(ModEffects.FLASH_FREEZE)) return;
        Input keys = event.getInput().keyPresses;
        event.getInput().keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), keys.shift(), false);
        player.setSprinting(false);
    }
}

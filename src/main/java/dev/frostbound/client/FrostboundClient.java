package dev.frostbound.client;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.client.particle.BlizzardParticles;
import dev.frostbound.dev.AutoShot;
import dev.frostbound.client.sound.BiomeMusicController;
import dev.frostbound.network.MusicCuePayload;
import dev.frostbound.network.WorldStatePayload;
import dev.frostbound.registry.ModFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Client-only entry point; never loaded on a dedicated server. */
@Mod(value = Frostbound.MODID, dist = Dist.CLIENT)
public final class FrostboundClient {
    public FrostboundClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, FrostboundConfig.CLIENT_SPEC);
        modBus.addListener(FrostboundClient::registerPayloadHandlers);
        modBus.addListener(FrostboundClient::registerFluidModels);
        modBus.addListener(FrostboundClient::registerClientExtensions);
        BlizzardParticles.init(modBus);
        dev.frostbound.tale.client.TaleClient.init(modBus);
        dev.frostbound.keeper.client.KeeperClient.init(modBus, NeoForge.EVENT_BUS);
        dev.frostbound.sweet.client.SweetClient.init(modBus, NeoForge.EVENT_BUS);
        Repaints.init(modBus);
        dev.frostbound.realm.client.PortalVeil.init();
        BlizzardClient.install(NeoForge.EVENT_BUS);
        dev.frostbound.isle.client.AuroraBeams.install(NeoForge.EVENT_BUS);
        dev.frostbound.isle.client.GhostLight.install(NeoForge.EVENT_BUS);
        modBus.addListener(dev.frostbound.isle.client.AuroraBeams::pipelines);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ShaderPacks.creatures();
            FarLand.install();
        }));
        BiomeMusicController.install(NeoForge.EVENT_BUS);
        dev.frostbound.tale.client.TaleClient.install(NeoForge.EVENT_BUS);
        WarmthHud.install(modBus, NeoForge.EVENT_BUS);
        dev.frostbound.prank.client.SplatLayer.init(modBus);
        dev.frostbound.skill.client.InventoryTabs.install(NeoForge.EVENT_BUS);
        AutoShot.installIfRequested(NeoForge.EVENT_BUS);
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(WorldStatePayload.TYPE, (payload, ctx) -> ClientFrostState.accept(payload));
        event.register(MusicCuePayload.TYPE, (payload, ctx) -> BiomeMusicController.accept(payload.cue()));
        event.register(dev.frostbound.network.AuroraLightsPayload.TYPE, (payload, ctx) -> dev.frostbound.isle.client.AuroraBeams.accept(payload));
    }

    private static void registerFluidModels(RegisterFluidModelsEvent event) {
        event.register(ModFluids.HOT_COCOA, new FluidModel.Unbaked(
                new Material(Frostbound.id("block/hot_cocoa_still")),
                new Material(Frostbound.id("block/hot_cocoa_flow")),
                null,
                (net.neoforged.neoforge.client.fluid.FluidTintSource) null));
        event.register(ModFluids.THERMAL_SPRING_WATER, new FluidModel.Unbaked(
                new Material(Frostbound.id("block/thermal_spring_still")),
                new Material(Frostbound.id("block/thermal_spring_flow")),
                null,
                (net.neoforged.neoforge.client.fluid.FluidTintSource) null));
        event.register(ModFluids.CAULDRON_SPRING_WATER, new FluidModel.Unbaked(
                new Material(Frostbound.id("block/cauldron_spring_still")),
                new Material(Frostbound.id("block/cauldron_spring_flow")),
                null,
                (net.neoforged.neoforge.client.fluid.FluidTintSource) null));
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                       float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.36f, 0.19f, 0.09f, 1.0f);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance,
                                        float partialTick, FogData fogData) {
                fogData.environmentalStart = 0.0f;
                fogData.environmentalEnd = 2.5f;
            }
        }, ModFluids.HOT_COCOA.get());
        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                       float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.36f, 0.72f, 0.72f, 1.0f);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance,
                                        float partialTick, FogData fogData) {
                fogData.environmentalStart = 0.0f;
                fogData.environmentalEnd = 12.0f;
            }
        }, ModFluids.THERMAL_SPRING_WATER.get());
        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                       float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(0.24f, 0.46f, 0.18f, 1.0f);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance,
                                        float partialTick, FogData fogData) {
                fogData.environmentalStart = 0.0f;
                fogData.environmentalEnd = 6.0f;
            }
        }, ModFluids.CAULDRON_SPRING_WATER.get());
    }
}

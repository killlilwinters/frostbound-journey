package dev.frostbound.sweet.client;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.client.ClientFrostState;
import dev.frostbound.client.JoinedGlassModel;
import dev.frostbound.sweet.CelestialBeamBlock;
import dev.frostbound.sweet.SweetFluids;
import dev.frostbound.sweet.SweetModule;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Client side of the sweet lands. */
public final class SweetClient {
    private static final DeferredRegister<MapCodec<? extends CustomUnbakedBlockStateModel>> MODELS =
        DeferredRegister.create(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE, Frostbound.MODID);
    private static boolean newYear;

    private SweetClient() {}

    public static void init(IEventBus modBus, IEventBus gameBus) {
        MODELS.register("by_year", () -> ByYearModel.Unbaked.CODEC);
        MODELS.register("joined_glass", () -> JoinedGlassModel.Unbaked.CODEC);
        MODELS.register(modBus);
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Frostbound.MODID);
        renderers.registerRenderer(SweetModule.WHEEL_TYPE, MillWheelRenderer::new);
        renderers.registerRenderer(SweetModule.BEAM, CelestialBeamRenderer::new);
        CelestialBeamBlock.sparkle = CelestialBeamRenderer::sparkle;
        renderers.register(modBus);
        var entities = DependentDeferredRegister.createEntityRenderers(Frostbound.MODID);
        entities.registerRenderer(SweetModule.GIFT_MINECART_TYPE, context -> new MinecartRenderer(context, ModelLayers.CHEST_MINECART));
        entities.registerRenderer(SweetModule.FESTIVE_LOCOMOTIVE_TYPE, LocomotiveRenderer::new);
        entities.register(modBus);
        modBus.addListener(SweetClient::fluids);
        modBus.addListener(SweetClient::fogs);
        gameBus.addListener(SweetClient::tick);
        gameBus.addListener(SweetAmbience::tick);
    }

    private static void fluids(RegisterFluidModelsEvent event) {
        for (var fluid : SweetFluids.ALL) {
            String name = fluid.getId().getPath();
            event.register(fluid, new FluidModel.Unbaked(new Material(Frostbound.id("block/" + name + "_still")), new Material(Frostbound.id("block/" + name + "_flow")), null, (FluidTintSource) null));
        }
    }

    private static void fogs(RegisterClientExtensionsEvent event) {
        fog(event, SweetFluids.CHOCOLATE, 0x4A2A19, 2.5F);
        fog(event, SweetFluids.CARAMEL, 0xC87A1E, 2.0F);
        fog(event, SweetFluids.SYRUP, 0xC94680, 6.0F);
        fog(event, SweetFluids.PEPPERMINT, 0x5CC2AE, 11.0F);
        fog(event, SweetFluids.LEMONADE, 0xE9B4B8, 13.0F);
    }

    private static void fog(RegisterClientExtensionsEvent event, Supplier<? extends Fluid> fluid, int colour, float sight) {
        event.registerFluid(new IClientFluidExtensions() {
            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fog) {
                fog.set((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F, 1.0F);
            }

            @Override
            public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fog) {
                fog.environmentalStart = 0.0F;
                fog.environmentalEnd = sight;
            }
        }, fluid.get());
    }

    /** The year has turned (or another world has been entered): everything that looks different now is drawn anew. */
    private static void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || newYear == ClientFrostState.state().liberated()) return;
        newYear = !newYear;
        game.levelExtractor.allChanged();
    }
}

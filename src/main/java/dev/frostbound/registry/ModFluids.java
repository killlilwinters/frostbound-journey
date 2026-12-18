package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Frostbound.MODID);

    /** Hot Cocoa: water-like, renews itself in springs, and glows faintly with warmth. */
    public static final DeferredHolder<Fluid, BaseFlowingFluid> HOT_COCOA = FLUIDS.register("hot_cocoa", () ->
        new BaseFlowingFluid(Fluid.Properties.of()
            .bucketItem(ResourceKey.create(Registries.ITEM, Frostbound.id("hot_cocoa_bucket")))
            .soundEvent(SoundEvents.BUCKET_FILL)
            .explosionResistance(100.0F)
            .drag(0.7F)
            .fogType(FogType.WATER)
            .useCameraPositionForFogDetection()
            .fallDistanceMultiplier(0.0F)
            .pathfindable()
            .descriptionId("block.frostbound.hot_cocoa")
            .canExtinguish(true)
            .canHydrate(false)
            .supportsBoating(true),
            ModBlocks.HOT_COCOA) {
            @Override
            protected boolean canConvertToSource(ServerLevel level) {
                return true;
            }
        });

    private ModFluids() {}
}

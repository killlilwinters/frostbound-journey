package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.tale.BogBlocks;
import dev.frostbound.tale.TaleBlocks;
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

    /** Milky turquoise water that comes hot out of the limestone of the Snowglobe Terraces. */
    public static final DeferredHolder<Fluid, BaseFlowingFluid> THERMAL_SPRING_WATER = FLUIDS.register("thermal_spring_water", () ->
        new BaseFlowingFluid(Fluid.Properties.of()
            .bucketItem(ResourceKey.create(Registries.ITEM, Frostbound.id("thermal_spring_bucket")))
            .soundEvent(SoundEvents.BUCKET_FILL)
            .explosionResistance(100.0F)
            .drag(0.8F)
            .fogType(FogType.WATER)
            .useCameraPositionForFogDetection()
            .fallDistanceMultiplier(0.0F)
            .pathfindable()
            .descriptionId("block.frostbound.thermal_spring_water")
            .canExtinguish(true)
            .canHydrate(false)
            .supportsBoating(true),
            TaleBlocks.THERMAL_SPRING_WATER) {
            @Override
            protected boolean canConvertToSource(ServerLevel level) {
                return true;
            }
        });

    /** Green and bitter: what the roots of the greenhouse bog have steeped in. */
    public static final DeferredHolder<Fluid, BaseFlowingFluid> CAULDRON_SPRING_WATER = FLUIDS.register("cauldron_spring_water", () ->
        new BaseFlowingFluid(Fluid.Properties.of()
            .bucketItem(ResourceKey.create(Registries.ITEM, Frostbound.id("cauldron_spring_bucket")))
            .soundEvent(SoundEvents.BUCKET_FILL)
            .explosionResistance(100.0F)
            .drag(0.75F)
            .fogType(FogType.WATER)
            .useCameraPositionForFogDetection()
            .fallDistanceMultiplier(0.0F)
            .pathfindable()
            .descriptionId("block.frostbound.cauldron_spring_water")
            .canExtinguish(true)
            .canHydrate(false)
            .supportsBoating(true),
            BogBlocks.CAULDRON_SPRING_WATER) {
            @Override
            protected boolean canConvertToSource(ServerLevel level) {
                return true;
            }
        });

    private ModFluids() {}
}

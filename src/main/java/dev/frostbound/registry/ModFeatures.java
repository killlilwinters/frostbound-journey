package dev.frostbound.registry;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.world.TaleFeatures;
import dev.frostbound.worldgen.feature.CandyCaneArchFeature;
import dev.frostbound.worldgen.feature.ChocolateRuinFeature;
import dev.frostbound.worldgen.feature.ClearOfStructuresFilter;
import dev.frostbound.worldgen.feature.ClockworkPipesFeature;
import dev.frostbound.worldgen.feature.CocoaSpringFeature;
import dev.frostbound.worldgen.feature.CrystalSpireFeature;
import dev.frostbound.worldgen.feature.FloatingLanternsFeature;
import dev.frostbound.worldgen.feature.GiantGearFeature;
import dev.frostbound.worldgen.feature.GiantToyBlockFeature;
import dev.frostbound.worldgen.feature.HangingDecorFeature;
import dev.frostbound.worldgen.feature.FrozenCaveRiverFeature;
import dev.frostbound.worldgen.feature.IceBridgeFeature;
import dev.frostbound.worldgen.feature.IceWaymarkerFeature;
import dev.frostbound.worldgen.feature.LanternArchFeature;
import dev.frostbound.worldgen.feature.LeafDecoratorFeature;
import dev.frostbound.worldgen.feature.LevelGroundFilter;
import dev.frostbound.worldgen.feature.LollipopFeature;
import dev.frostbound.worldgen.feature.MeteorCraterFeature;
import dev.frostbound.worldgen.feature.NutcrackerStatueFeature;
import dev.frostbound.worldgen.feature.OrnamentBaubleFeature;
import dev.frostbound.worldgen.feature.CanyonSpanFeature;
import dev.frostbound.worldgen.feature.CliffTrimFeature;
import dev.frostbound.worldgen.feature.GumdropFeature;
import dev.frostbound.worldgen.feature.PendulumFeature;
import dev.frostbound.worldgen.feature.PeppermintTreeFeature;
import dev.frostbound.worldgen.feature.WallGemsFeature;
import dev.frostbound.worldgen.feature.RunicObeliskFeature;
import dev.frostbound.worldgen.feature.ToyRailwayFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Codec types for Frostbound's parametric landmark features (configured in data/frostbound/worldgen/feature). */
public final class ModFeatures {
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES =
        DeferredRegister.create(Registries.FEATURE_TYPE, Frostbound.MODID);

    public static final DeferredRegister<MapCodec<? extends PlacementModifier>> PLACEMENTS =
        DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, Frostbound.MODID);

    static {
        PLACEMENTS.register("level_ground", () -> LevelGroundFilter.CODEC);
        PLACEMENTS.register("clear_of_structures", () -> ClearOfStructuresFilter.CODEC);
        FEATURE_TYPES.register("candy_cane_arch", () -> CandyCaneArchFeature.CODEC);
        FEATURE_TYPES.register("lollipop", () -> LollipopFeature.CODEC);
        FEATURE_TYPES.register("crystal_spire", () -> CrystalSpireFeature.CODEC);
        FEATURE_TYPES.register("ornament_bauble", () -> OrnamentBaubleFeature.CODEC);
        FEATURE_TYPES.register("hanging_decor", () -> HangingDecorFeature.CODEC);
        FEATURE_TYPES.register("leaf_decorator", () -> LeafDecoratorFeature.CODEC);
        FEATURE_TYPES.register("giant_gear", () -> GiantGearFeature.CODEC);
        FEATURE_TYPES.register("clockwork_pipes", () -> ClockworkPipesFeature.CODEC);
        FEATURE_TYPES.register("cocoa_spring", () -> CocoaSpringFeature.CODEC);
        FEATURE_TYPES.register("chocolate_ruin", () -> ChocolateRuinFeature.CODEC);
        FEATURE_TYPES.register("meteor_crater", () -> MeteorCraterFeature.CODEC);
        FEATURE_TYPES.register("floating_lanterns", () -> FloatingLanternsFeature.CODEC);
        FEATURE_TYPES.register("runic_obelisk", () -> RunicObeliskFeature.CODEC);
        FEATURE_TYPES.register("giant_toy_block", () -> GiantToyBlockFeature.CODEC);
        FEATURE_TYPES.register("nutcracker_statue", () -> NutcrackerStatueFeature.CODEC);
        FEATURE_TYPES.register("toy_railway", () -> ToyRailwayFeature.CODEC);
        FEATURE_TYPES.register("lantern_arch", () -> LanternArchFeature.CODEC);
        FEATURE_TYPES.register("ice_waymarker", () -> IceWaymarkerFeature.CODEC);
        FEATURE_TYPES.register("ice_bridge", () -> IceBridgeFeature.CODEC);
        FEATURE_TYPES.register("frozen_cave_river", () -> FrozenCaveRiverFeature.CODEC);
        FEATURE_TYPES.register("canyon_span", () -> CanyonSpanFeature.CODEC);
        FEATURE_TYPES.register("cliff_trim", () -> CliffTrimFeature.CODEC);
        FEATURE_TYPES.register("wall_gems", () -> WallGemsFeature.CODEC);
        FEATURE_TYPES.register("pendulum", () -> PendulumFeature.CODEC);
        FEATURE_TYPES.register("peppermint_tree", () -> PeppermintTreeFeature.CODEC);
        FEATURE_TYPES.register("gumdrop", () -> GumdropFeature.CODEC);
        TaleFeatures.register();
    }

    private ModFeatures() {}
}

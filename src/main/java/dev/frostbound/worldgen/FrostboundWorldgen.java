package dev.frostbound.worldgen;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.MaterialRuleManager;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;
import terrablender.worldgen.DefaultOverworldRegion;

/** TerraBlender hookup: our winter region replaces vanilla's, and our material rules shape the biome surfaces. */
public final class FrostboundWorldgen {
    public static final ResourceKey<MaterialRule> OVERWORLD_SURFACE =
        ResourceKey.create(Registries.MATERIAL_RULE, Frostbound.id("overworld_surface"));

    private FrostboundWorldgen() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FrostboundWorldgen::setup);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Regions.register(new FrostboundRegion(10));
            // TerraBlender always builds slot 0 from the vanilla climate list and sizes its tree array by the
            // region count, so slot 0 must stay occupied. Swap vanilla's region for an empty placeholder: regions
            // that add no biomes are filtered out of the picker, leaving Frostbound as the only selectable region.
            Regions.remove(RegionType.OVERWORLD, DefaultOverworldRegion.LOCATION);
            Regions.register(Frostbound.id("vanilla_slot"), 0, new EmptyRegion(Frostbound.id("vanilla_slot")));
            MaterialRuleManager.addRules(MaterialRuleManager.RuleCategory.OVERWORLD, Frostbound.MODID, OVERWORLD_SURFACE);
            Frostbound.LOGGER.info("Frostbound winter region installed; vanilla overworld region removed.");
        });
    }

    /** Occupies TerraBlender's slot 0 without contributing biomes (so it is never picked). */
    private static final class EmptyRegion extends Region {
        EmptyRegion(net.minecraft.resources.Identifier name) {
            super(name, RegionType.OVERWORLD, 1);
        }

        @Override
        public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {}
    }
}

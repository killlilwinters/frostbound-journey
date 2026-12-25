package dev.frostbound.sweet;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModFluids;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** What runs in the rivers of the sweet lands and in the pipes of the Confectionery Works. */
public final class SweetFluids {
    /** Velvety and slow. It renews itself like water, or no home would ever have a chocolate fountain. */
    public static final DeferredHolder<Fluid, SweetFluid> CHOCOLATE = liquid("liquid_chocolate", "chocolate_bucket", () -> SweetBlocks.LIQUID_CHOCOLATE.get(), 0.62F, 5, 14, true, p -> p);
    /** Hot, golden and stickier than honey. Every bucket of it has to be fetched. */
    public static final DeferredHolder<Fluid, SweetFluid> CARAMEL = liquid("liquid_caramel", "caramel_bucket", () -> SweetBlocks.LIQUID_CARAMEL.get(), 0.42F, 4, 24, false, p -> p);
    public static final DeferredHolder<Fluid, SweetFluid> SYRUP = liquid("berry_syrup", "syrup_bucket", () -> SweetBlocks.BERRY_SYRUP.get(), 0.7F, 6, 8, false, p -> p);
    /** Mint water out of the hot springs. */
    public static final DeferredHolder<Fluid, SweetFluid> PEPPERMINT = liquid("peppermint_spring_water", "peppermint_spring_bucket", () -> SweetBlocks.PEPPERMINT_SPRING_WATER.get(), 0.8F, 7, 5, true, p -> p);
    /** Nearly as thin as water. There is so much sugar in it that it does not freeze. */
    public static final DeferredHolder<Fluid, SweetFluid> LEMONADE = liquid("pink_lemonade", "pink_lemonade_bucket", () -> SweetBlocks.PINK_LEMONADE.get(), 0.8F, 7, 5, true, p -> p);

    public static final List<DeferredHolder<Fluid, SweetFluid>> ALL = List.of(CHOCOLATE, CARAMEL, SYRUP, PEPPERMINT, LEMONADE);

    private static DeferredHolder<Fluid, SweetFluid> liquid(String name, String bucket, Supplier<? extends LiquidBlock> block, float drag, int reach, int delay, boolean renews,
                                                            UnaryOperator<Fluid.Properties> more) {
        return ModFluids.FLUIDS.register(name, () -> new SweetFluid(more.apply(Fluid.Properties.of()
            .bucketItem(ResourceKey.create(Registries.ITEM, Frostbound.id(bucket)))
            .soundEvent(SoundEvents.BUCKET_FILL)
            .explosionResistance(100.0F)
            .drag(drag)
            .fogType(FogType.WATER)
            .useCameraPositionForFogDetection()
            .fallDistanceMultiplier(0.0F)
            .pathfindable()
            .descriptionId("block.frostbound." + name)
            .canExtinguish(true)
            .canHydrate(false)
            .supportsBoating(true)), block, reach, delay, renews));
    }

    static void load() {}

    private SweetFluids() {}
}

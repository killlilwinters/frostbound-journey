package dev.frostbound.sweet;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The heavens spill over: sweet lands below, cloud reefs and the Confectionery Works above. */
public final class SweetModule {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VentEntity>> VENT = ENTITIES.register("geyser_vent", () -> new BlockEntityType<>(VentEntity::new, SweetBlocks.GEYSER_VENT_BLOCK.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WheelEntity>> WHEEL_TYPE = ENTITIES.register("mill_wheel", () -> new BlockEntityType<>(WheelEntity::new, SweetBlocks.MILL_WHEEL.get()));

    public static final DeferredHolder<EntityType<?>, EntityType<GiftMinecart>> GIFT_MINECART_TYPE = ModEntities.ENTITIES.registerEntityType("gift_minecart", GiftMinecart::new, MobCategory.MISC,
            b -> b.noLootTable().sized(0.98F, 0.7F).passengerAttachments(0.1875F).clientTrackingRange(8));

    /** Holds nothing. It is only there to be drawn. */
    public static final class WheelEntity extends BlockEntity {
        WheelEntity(BlockPos pos, BlockState state) { super(WHEEL_TYPE.get(), pos, state); }
    }

    /** Holds nothing. It is only there to be ticked. */
    static final class VentEntity extends BlockEntity {
        VentEntity(BlockPos pos, BlockState state) { super(VENT.get(), pos, state); }
    }

    /** Fluids and blocks come before the first item of the mod: that is when the list of blocks with items is read. */
    public static void load() {
        SweetFluids.load();
        SweetBlocks.load();
    }

    public static void init(IEventBus modBus) {
        SweetItems.load();
        ENTITIES.register(modBus);
        SweetCauldronBlock.install(modBus);
        SweetEvents.install(NeoForge.EVENT_BUS);
        SweetTests.init(modBus);
    }

    private SweetModule() {}
}

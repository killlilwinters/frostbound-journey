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

    public static final DeferredHolder<EntityType<?>, EntityType<FestiveLocomotive>> FESTIVE_LOCOMOTIVE_TYPE = ModEntities.ENTITIES.registerEntityType("festive_locomotive", FestiveLocomotive::new, MobCategory.MISC,
            b -> b.noLootTable().sized(1.2F, 1.5F).clientTrackingRange(10));

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortalEntity>> PORTAL = ENTITIES.register("rail_portal", () -> new BlockEntityType<>(PortalEntity::new, SweetBlocks.RAIL_PORTAL.get()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SignalEntity>> SIGNAL = ENTITIES.register("striped_rail_signal", () -> new BlockEntityType<>(SignalEntity::new, SweetBlocks.STRIPED_RAIL_SIGNAL.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BeamEntity>> BEAM = ENTITIES.register("celestial_light_beam", () -> new BlockEntityType<>(BeamEntity::new, SweetBlocks.CELESTIAL_LIGHT_BEAM.get()));

    /** Holds nothing: how bright it is follows from the state of the world. */
    public static final class BeamEntity extends BlockEntity {
        BeamEntity(BlockPos pos, BlockState state) { super(BEAM.get(), pos, state); }
    }

    /** Holds nothing. It is only there to be drawn. */
    public static final class WheelEntity extends BlockEntity {
        WheelEntity(BlockPos pos, BlockState state) { super(WHEEL_TYPE.get(), pos, state); }
    }

    /** Holds nothing. It is only there to be ticked. */
    static final class VentEntity extends BlockEntity {
        VentEntity(BlockPos pos, BlockState state) { super(VENT.get(), pos, state); }
    }

    /** Holds nothing: the clock keeps the timetable. */
    static final class PortalEntity extends BlockEntity {
        PortalEntity(BlockPos pos, BlockState state) { super(PORTAL.get(), pos, state); }
    }

    /** Holds nothing: whether a train is coming is looked up afresh each time. */
    static final class SignalEntity extends BlockEntity {
        SignalEntity(BlockPos pos, BlockState state) { super(SIGNAL.get(), pos, state); }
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

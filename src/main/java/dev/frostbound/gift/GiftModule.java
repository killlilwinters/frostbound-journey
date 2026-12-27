package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything about presents that is not a block: the two of them that are alive, and the giant ones out in the country with whoever keeps watch in them. */
public final class GiftModule {
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);
    private static final DeferredRegister.Items EGGS = DeferredRegister.createItems(Frostbound.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GiftMimic>> GIFT_MIMIC = MOBS.registerEntityType("gift_mimic",
        GiftMimic::new, MobCategory.MONSTER, b -> b.sized(1.0F, 1.0F).eyeHeight(0.8F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<RunawayParcel>> RUNAWAY_PARCEL = MOBS.registerEntityType("runaway_parcel",
        RunawayParcel::new, MobCategory.MISC, b -> b.sized(0.8F, 1.1F).eyeHeight(0.7F).clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<TinSentry>> TIN_SENTRY = MOBS.registerEntityType("tin_sentry",
        TinSentry::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).notInPeaceful().clientTrackingRange(8));

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Frostbound.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Frostbound.MODID);
    static final DeferredHolder<StructureType<?>, StructureType<GiantGiftStructure>> GIANT_GIFT = STRUCTURES.register("giant_gift", () -> () -> GiantGiftStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> GIANT_GIFT_BOX = PIECES.register("giant_gift_box", () -> GiantGiftPiece::new);

    private GiftModule() {}

    public static void init(IEventBus modBus) {
        for (var mob : List.of(GIFT_MIMIC, RUNAWAY_PARCEL, TIN_SENTRY)) ModItems.CREATIVE_ORDER.add(EGGS.registerItem(mob.getId().getPath() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(mob.get())));
        MOBS.register(modBus);
        EGGS.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getLevel() instanceof ServerLevel level && !event.getEntity().isSpectator()) TinSentry.rouse(level, event.getPos(), event.getEntity());
        });
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level) TinSentry.rouse(level, event.getPos(), event.getPlayer());
        });
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GIFT_MIMIC.get(), GiftMimic.createAttributes().build());
            event.put(RUNAWAY_PARCEL.get(), RunawayParcel.createAttributes().build());
            event.put(TIN_SENTRY.get(), TinSentry.createAttributes().build());
        });
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(GIFT_MIMIC.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            GiftMimic::maySettle, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Fleeting::tick);
        NeoForge.EVENT_BUS.addListener(NastyGifts::wake);
        GiftTests.init(modBus);
    }
}

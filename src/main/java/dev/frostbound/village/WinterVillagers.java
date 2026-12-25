package dev.frostbound.village;

import com.google.common.collect.ImmutableSet;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WinterVillagers {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Frostbound.MODID);
    private static final DeferredRegister<PoiType> SITES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Frostbound.MODID);
    private static final DeferredRegister<VillagerProfession> JOBS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, Frostbound.MODID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Frostbound.MODID);
    static final Supplier<StructureType<StiltVillageStructure>> STILT_VILLAGE = STRUCTURES.register("stilt_village", () -> () -> StiltVillageStructure.CODEC);

    static final DeferredItem<Item> FLARE = ITEMS.registerSimpleItem("flare");
    public static final DeferredHolder<EntityType<?>, EntityType<FlareProjectile>> FLARE_ENTITY =
            ENTITIES.registerEntityType("flare", FlareProjectile::new, MobCategory.MISC,
                    b -> b.sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(2));
    private static final ResourceKey<VillagerProfession> CROUPIER =
            ResourceKey.create(Registries.VILLAGER_PROFESSION, Frostbound.id("fair_croupier"));
    private static final String NEXT_RUMOUR = "frostbound:next_croupier_rumour";

    public static void init(IEventBus modBus) {
        job("winter_merchant", "winter_market_stall", WorkstationBlock.STALL, SoundEvents.VILLAGER_WORK_LEATHERWORKER);
        job("pyrotechnician", "firework_workbench", WorkstationBlock.BENCH, SoundEvents.VILLAGER_WORK_FLETCHER);
        job(CROUPIER.identifier().getPath(), "croupier_podium", WorkstationBlock.PODIUM, SoundEvents.VILLAGER_WORK_CARTOGRAPHER);

        ModItems.CREATIVE_ORDER.add(ITEMS.registerItem("sparkler", SparklerItem::new));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerItem("party_popper", PartyPopperItem::new, p -> p.stacksTo(16)));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerItem("flare_gun", FlareGunItem::new, p -> p.durability(128)));
        ModItems.CREATIVE_ORDER.add(FLARE);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        SITES.register(modBus);
        JOBS.register(modBus);
        STRUCTURES.register(modBus);
        ENTITIES.register(modBus);
        FlareBurns.init(modBus);
        VillageGuards.init(modBus);
        WinterVillagerTests.init(modBus);
        NeoForge.EVENT_BUS.addListener(WinterVillagers::onInteract);
        WorldStart.install(NeoForge.EVENT_BUS);
    }

    private static void job(String name, String workstation, VoxelShape shape, SoundEvent sound) {
        var block = BLOCKS.registerBlock(workstation, p -> new WorkstationBlock(p, shape),
                p -> p.mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(2.5F).noOcclusion().ignitedByLava());
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        // NeoForge indexes the complete state set in PoiTypeCallbacks as the POI registers.
        var site = SITES.register(name, () -> new PoiType(
                ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 1, 1));
        JOBS.register(name, () -> {
            var levels = new Int2ObjectOpenHashMap<ResourceKey<TradeSet>>();
            for (int level = 1; level <= 5; level++) {
                levels.put(level, ResourceKey.create(Registries.TRADE_SET, Frostbound.id(name + "/level_" + level)));
            }
            return new VillagerProfession(Component.translatable("entity.frostbound.villager." + name),
                    poi -> poi.is(site.key()), poi -> poi.is(site.key()), ImmutableSet.of(), ImmutableSet.of(), sound, levels);
        });
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof Villager villager)
                || !villager.getVillagerData().profession().is(CROUPIER)) return;

        long now = player.level().getGameTime();
        if (now < player.getPersistentData().getLongOr(NEXT_RUMOUR, 0)) return;
        player.getPersistentData().putLong(NEXT_RUMOUR, now + 30 * 20);
        player.sendSystemMessage(Component.translatable("chat.frostbound.croupier." + player.getRandom().nextInt(12)));
    }

    private WinterVillagers() {}
}

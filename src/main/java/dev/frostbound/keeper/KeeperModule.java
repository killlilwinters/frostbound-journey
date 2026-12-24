package dev.frostbound.keeper;

import dev.frostbound.Frostbound;
import dev.frostbound.keeper.gear.BellStaffItem;
import dev.frostbound.keeper.gear.SolsticeEyeItem;
import dev.frostbound.registry.ModItems;
import dev.frostbound.tale.world.Minster;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The one cathedral of a world: what guards the Solstice Spark in it, and what its guests carry home. */
public final class KeeperModule {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FallenArchDeacon>> KEEPER = MOBS.registerEntityType("fallen_arch_deacon", FallenArchDeacon::new,
            MobCategory.MONSTER, b -> b.sized(1.3F, 3.4F).eyeHeight(2.7F).fireImmune().notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<WeepingFrostStatue>> STATUE = MOBS.registerEntityType("weeping_frost_statue", WeepingFrostStatue::new,
            MobCategory.MONSTER, b -> b.sized(0.75F, 2.15F).eyeHeight(1.8F).notInPeaceful().clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<SolsticeEye>> EYE_IN_FLIGHT = MOBS.registerEntityType("eye_of_the_solstice", SolsticeEye::new,
            MobCategory.MISC, b -> b.noLootTable().sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(4));

    public static final DeferredItem<Item> ICE_BLAZE_POWDER = ITEMS.registerSimpleItem("ice_blaze_powder");
    public static final DeferredItem<SolsticeEyeItem> EYE = ITEMS.registerItem("eye_of_the_solstice", SolsticeEyeItem::new, p -> p.rarity(Rarity.UNCOMMON));
    /** Strikes like a mace of bronze, and rings: the ring of frost now runs for whoever holds it. */
    public static final DeferredItem<BellStaffItem> STAFF = ITEMS.registerItem("arch_deacons_bell_staff", BellStaffItem::new,
            p -> p.sword(ToolMaterial.NETHERITE, 5.0F, -3.0F).repairable(dev.frostbound.gear.WinterGear.REPAIRS_AURORA).fireResistant().rarity(Rarity.EPIC));
    /** The Legion takes whoever wears it for one of its own, as long as they keep their distance ({@code LegionMob.notices}). */
    public static final DeferredItem<Item> MITRE = ITEMS.registerItem("cursed_mitre", dev.frostbound.tale.TaleItems.Charm::new, p -> p
            .humanoidArmor(new ArmorMaterial(37, defense(), 22, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F, dev.frostbound.gear.WinterGear.REPAIRS_AURORA,
                    ResourceKey.create(EquipmentAssets.ROOT_ID, Frostbound.id("cursed_mitre"))), ArmorType.HELMET)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE).build())            // drawn as it is, not as a helmet
            .fireResistant().rarity(Rarity.EPIC));

    private static Map<ArmorType, Integer> defense() {
        Map<ArmorType, Integer> out = new EnumMap<>(ArmorType.class);
        for (ArmorType t : ArmorType.values()) out.put(t, 3);
        return out;
    }

    public static void init(IEventBus modBus) {
        ModItems.CREATIVE_ORDER.addAll(List.of(ICE_BLAZE_POWDER, EYE, STAFF, MITRE));
        for (var mob : List.of(STATUE, KEEPER)) {
            ModItems.CREATIVE_ORDER.add(ITEMS.registerItem(mob.getId().getPath() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(mob.get())));
        }
        ITEMS.register(modBus);
        MOBS.register(modBus);
        KeeperBlocks.ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(KEEPER.get(), FallenArchDeacon.createAttributes().build());
            event.put(STATUE.get(), WeepingFrostStatue.createAttributes().build());
        });
        IceBound.init(modBus, NeoForge.EVENT_BUS);
        Hush.init(NeoForge.EVENT_BUS);
        Spark.init(NeoForge.EVENT_BUS);
        Minster.install(NeoForge.EVENT_BUS);
        KeeperTests.init(modBus);
    }

    private KeeperModule() {}
}

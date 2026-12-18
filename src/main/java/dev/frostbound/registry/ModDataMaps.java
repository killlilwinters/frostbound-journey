package dev.frostbound.registry;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Data-driven tuning for the warmth system, so packs can rebalance without code:
 * <ul>
 *   <li>{@code data/<ns>/data_maps/item/insulation.json}: cold insulation points of a worn item (a full winter outfit is about 20)</li>
 *   <li>{@code data/<ns>/data_maps/item/warming_food.json}: warmth restored when the item is eaten or drunk</li>
 * </ul>
 */
public final class ModDataMaps {
    public static final DataMapType<Item, Float> INSULATION = DataMapType.builder(
            Frostbound.id("insulation"), Registries.ITEM, Codec.FLOAT).synced(Codec.FLOAT, false).build();
    public static final DataMapType<Item, Float> WARMING_FOOD = DataMapType.builder(
            Frostbound.id("warming_food"), Registries.ITEM, Codec.FLOAT).synced(Codec.FLOAT, false).build();

    private ModDataMaps() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterDataMapTypesEvent e) -> {
            e.register(INSULATION);
            e.register(WARMING_FOOD);
        });
    }
}

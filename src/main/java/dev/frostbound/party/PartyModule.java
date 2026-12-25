package dev.frostbound.party;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything for the last hour of the year: the countdown clock, firework racks and three records. */
public final class PartyModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);

    public static final DeferredBlock<CountdownClockBlock> CLOCK = block("countdown_clock", CountdownClockBlock::new, p -> p.mapColor(MapColor.PODZOL).strength(2.5F)
        .sound(BlockSoundSets.WOOD).lightLevel(s -> s.getValue(CountdownClockBlock.POWERED) ? 15 : s.getValue(CountdownClockBlock.LIT) ? 9 : 4));
    public static final DeferredBlock<FireworkRackBlock> RACK = block("firework_rack", FireworkRackBlock::new, p -> p.mapColor(MapColor.PODZOL).strength(2.0F).sound(BlockSoundSets.WOOD));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CountdownClockEntity>> CLOCK_ENTITY =
        ENTITIES.register("countdown_clock", () -> new BlockEntityType<>(CountdownClockEntity::new, CLOCK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FireworkRackEntity>> RACK_ENTITY =
        ENTITIES.register("firework_rack", () -> new BlockEntityType<>(FireworkRackEntity::new, RACK.get()));

    /** One deep stroke of a tower bell. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TOLL = sound("block.countdown_clock.toll");
    /** All the bells at once. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PEAL = sound("block.countdown_clock.peal");
    public static final DeferredHolder<SoundEvent, SoundEvent> TICK = sound("block.countdown_clock.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> POP = sound("item.party_popper.pop");

    public static final List<String> SONGS = List.of("midnight_aurora", "peppermint_waltz", "clockwork_toybox", "dies_irae_in_frost", "the_infinite_cold",
        "waltz_of_the_clockwork_pines", "the_keeper_of_the_seal", "eight_bells_under_ice", "symphony_of_cocoa_and_brass");

    static { SONGS.forEach(PartyModule::disc); }

    private static void disc(String song) {
        sound("music_disc." + song);
        DeferredItem<Item> disc = ITEMS.registerSimpleItem("music_disc_" + song, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)
            .jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, Frostbound.id(song))));
        ModItems.CREATIVE_ORDER.add(disc);
    }

    /** The record with this song on it. */
    public static Item record(String song) {
        return BuiltInRegistries.ITEM.getValue(Frostbound.id("music_disc_" + song));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }

    private static <B extends Block> DeferredBlock<B> block(String id, Function<Properties, B> factory, UnaryOperator<Properties> properties) {
        var block = BLOCKS.registerBlock(id, factory, p -> properties.apply(p.noOcclusion()));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        PartyTests.init(modBus);
    }

    private PartyModule() {}
}

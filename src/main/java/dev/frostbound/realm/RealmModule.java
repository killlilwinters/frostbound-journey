package dev.frostbound.realm;

import com.mojang.serialization.MapCodec;
import dev.frostbound.block.WallDecorBlock;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;

public final class RealmModule {
    public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, Frostbound.id("santas_realm"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, Frostbound.MODID);

    public static final DeferredBlock<AuroraPortalBlock> PORTAL = BLOCKS.registerBlock("aurora_portal",
            AuroraPortalBlock::new, p -> p.noCollision().noOcclusion().strength(-1).lightLevel(s -> 13)
                    .noLootTable().pushReaction(PushReaction.IMMOVEABLE));
    static final DeferredBlock<Block> CRATE = BLOCKS.registerSimpleBlock("elf_gift_crate",
            p -> p.strength(1).sound(BlockSoundSets.WOOD));
    static final DeferredBlock<WallDecorBlock> GARLAND = BLOCKS.registerBlock("festive_garland",
            p -> new WallDecorBlock(p, 0, 2, 16, 16, 2), p -> p.noCollision().noOcclusion().instabreak().lightLevel(s -> 6)
                    .sound(BlockSoundSets.GRASS).pushReaction(PushReaction.POPPED));
    static final DeferredBlock<FrostTuft> TUFT = BLOCKS.registerBlock("frost_tuft", FrostTuft::new,
            p -> p.noCollision().noOcclusion().instabreak().replaceable().randomTicks().sound(BlockSoundSets.GRASS));

    /** The light the way home is lit with. There is no other, it does not wear out, and it cannot be lost for good (keeper/Spark). */
    public static final DeferredItem<Igniter> SPARK = ITEMS.registerItem("solstice_spark", Igniter::new, p -> p.stacksTo(1).fireResistant().rarity(Rarity.EPIC));

    public static void init(IEventBus modBus) {
        GENERATORS.register("cloud_realm", () -> CloudRealmChunkGenerator.CODEC);
        ModItems.CREATIVE_ORDER.add(SPARK);
        ITEMS.addAlias(Frostbound.id("north_star_igniter"), SPARK.getId());                                       // what lit the way in older worlds
        ModItems.CREATIVE_ORDER.add(ITEMS.registerItem("north_star_compass", NorthStarTargets.Compass::new, p -> p.stacksTo(1)));
        for (String id : new String[]{"cloud_wool", "peppermint_crystals", "clockwork_brass", "aurora_dust"}) {
            ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleItem(id));
        }
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(CRATE));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(GARLAND));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(TUFT));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        GENERATORS.register(modBus);
        RealmResidents.init(modBus);
        PortalTravel.init(modBus);
        CloudUpdraftHandler.init(NeoForge.EVENT_BUS);
        RealmTests.init(modBus);
    }

    private RealmModule() {}
}

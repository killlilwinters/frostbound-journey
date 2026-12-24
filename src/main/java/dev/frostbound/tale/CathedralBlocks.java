package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.plant;
import static dev.frostbound.registry.ModBlocks.register;
import static dev.frostbound.registry.ModBlocks.simple;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Stained-Glass Cathedral Glade: mossy stone, glass that shines by itself, the light it lets fall, roses and candle shrines. */
public final class CathedralBlocks {
    public enum Glass {
        RUBY(MapColor.COLOR_RED), SAPPHIRE(MapColor.COLOR_BLUE), EMERALD(MapColor.EMERALD), GOLD(MapColor.GOLD), AMETHYST(MapColor.COLOR_PURPLE), ROSE_MOSAIC(MapColor.COLOR_PINK);

        final MapColor color;

        Glass(MapColor color) {
            this.color = color;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final UnaryOperator<BlockBehaviour.Properties> STONE = p -> p.mapColor(MapColor.STONE).strength(1.5f, 6.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops();
    public static final DeferredBlock<Block> CATHEDRAL_MOSSY_ASHLAR = simple("cathedral_mossy_ashlar", STONE);
    public static final DeferredBlock<StairBlock> CATHEDRAL_MOSSY_ASHLAR_STAIRS = register("cathedral_mossy_ashlar_stairs", p -> new StairBlock(CATHEDRAL_MOSSY_ASHLAR.get().defaultBlockState(), p), STONE);
    public static final DeferredBlock<SlabBlock> CATHEDRAL_MOSSY_ASHLAR_SLAB = register("cathedral_mossy_ashlar_slab", SlabBlock::new, STONE);
    public static final DeferredBlock<WallBlock> CATHEDRAL_MOSSY_ASHLAR_WALL = register("cathedral_mossy_ashlar_wall", WallBlock::new, p -> STONE.apply(p).forceSolidOn());
    /** The same stone where eight hundred winters of candle smoke have blackened it. */
    private static final UnaryOperator<BlockBehaviour.Properties> BLACK = p -> STONE.apply(p).mapColor(MapColor.COLOR_BLACK).sound(BlockSoundSets.DEEPSLATE_BRICKS);
    public static final DeferredBlock<Block> SOOT_BLACKENED_ASHLAR = simple("soot_blackened_ashlar", BLACK);
    public static final DeferredBlock<StairBlock> SOOT_BLACKENED_ASHLAR_STAIRS = register("soot_blackened_ashlar_stairs", p -> new StairBlock(SOOT_BLACKENED_ASHLAR.get().defaultBlockState(), p), BLACK);
    public static final DeferredBlock<SlabBlock> SOOT_BLACKENED_ASHLAR_SLAB = register("soot_blackened_ashlar_slab", SlabBlock::new, BLACK);
    public static final DeferredBlock<WallBlock> SOOT_BLACKENED_ASHLAR_WALL = register("soot_blackened_ashlar_wall", WallBlock::new, p -> BLACK.apply(p).forceSolidOn());
    public static final DeferredBlock<RotatedPillarBlock> SOOT_BLACKENED_PILLAR = register("soot_blackened_pillar", RotatedPillarBlock::new, BLACK);
    /** A robed figure of stone. There is nothing under its hood. */
    public static final DeferredBlock<MournerBlock> HOODED_MOURNER = register("hooded_mourner", MournerBlock::new, p -> BLACK.apply(p).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<RotatedPillarBlock> CARVED_GOTHIC_PILLAR = register("carved_gothic_pillar", RotatedPillarBlock::new, STONE);

    public static final Map<Glass, DeferredBlock<TransparentBlock>> STAINED = stained();
    /** Coloured light that lies on the floor below a window. */
    public static final DeferredBlock<StainedLightBlock> STAINED_LIGHT_SNOW = register("stained_light_snow", StainedLightBlock::new, p -> p
            .mapColor(MapColor.SNOW).replaceable().noCollision().noOcclusion().strength(0.1f).sound(BlockSoundSets.SNOW).lightLevel(s -> 4).pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<dev.frostbound.block.FrostPlantBlock> CRIMSON_FROST_ROSE = plant("crimson_frost_rose", MapColor.COLOR_RED, 0, 13, 14);
    public static final DeferredBlock<TallFrostPlantBlock> TALL_CRIMSON_FROST_ROSE = register("tall_crimson_frost_rose", TallFrostPlantBlock::new, p -> p
            .mapColor(MapColor.COLOR_RED).noCollision().instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<CandleShrineBlock> SANCTUARY_CANDLE_SHRINE = register("sanctuary_candle_shrine", CandleShrineBlock::new, p -> STONE.apply(p)
            .noOcclusion().lightLevel(s -> s.getValue(CandleShrineBlock.LIT) ? 14 : 0));

    private static Map<Glass, DeferredBlock<TransparentBlock>> stained() {
        Map<Glass, DeferredBlock<TransparentBlock>> out = new EnumMap<>(Glass.class);
        for (Glass g : Glass.values()) {
            out.put(g, register("illuminated_stained_glass_" + g.id(), TransparentBlock::new, p -> p.mapColor(g.color).strength(0.4f).sound(BlockSoundSets.GLASS).noOcclusion()
                    .lightLevel(s -> 11).isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false)));
        }
        return out;
    }

    static void load() {}

    private CathedralBlocks() {}
}

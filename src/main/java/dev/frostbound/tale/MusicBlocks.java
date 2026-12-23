package dev.frostbound.tale;

import static dev.frostbound.registry.ModBlocks.register;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The Enchanted Music-Box Glade: organ pipes and drums of brass that grew out of the ground, crystals that ring, and the stone that plays them all. */
public final class MusicBlocks {
    private static final UnaryOperator<BlockBehaviour.Properties> BRASS = p -> p.mapColor(MapColor.GOLD).strength(2.5f, 6.0f).sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops();
    public static final DeferredBlock<OrganPipeBlock> BRASS_ORGAN_PIPE = register("brass_organ_pipe", OrganPipeBlock::new, BRASS);
    public static final DeferredBlock<RotatedPillarBlock> MUSIC_BOX_CYLINDER = register("music_box_cylinder", RotatedPillarBlock::new, BRASS);
    public static final DeferredBlock<StairBlock> MUSIC_BOX_STAIRS = register("music_box_stairs", p -> new StairBlock(MUSIC_BOX_CYLINDER.get().defaultBlockState(), p), BRASS);
    public static final DeferredBlock<TuningPinBlock> TUNING_PIN = register("tuning_pin", TuningPinBlock::new, p -> p
            .mapColor(MapColor.GOLD).strength(0.5f).sound(BlockSoundSets.COPPER).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final List<DeferredBlock<NoteChimeBlock>> NOTE_CHIMES = List.of(chime("ruby", MapColor.COLOR_RED, 0), chime("emerald", MapColor.EMERALD, 1),
            chime("sapphire", MapColor.COLOR_LIGHT_BLUE, 2), chime("amber", MapColor.COLOR_ORANGE, 3), chime("amethyst", MapColor.COLOR_PURPLE, 4));
    public static final DeferredBlock<TuningStoneBlock> RESONANT_TUNING_STONE = register("resonant_tuning_stone", TuningStoneBlock::new, p -> p
            .mapColor(MapColor.STONE).strength(2.0f, 6.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(TuningStoneBlock.STEP) > 0 ? 7 : 0));

    private static DeferredBlock<NoteChimeBlock> chime(String gem, MapColor color, int tone) {
        return register(gem + "_note_chime", p -> new NoteChimeBlock(p, tone), p -> p.mapColor(color).strength(0.4f).sound(BlockSoundSets.AMETHYST_CLUSTER)
                .noOcclusion().noCollision().lightLevel(s -> 10).pushReaction(PushReaction.POPPED));
    }

    static void load() {}

    private MusicBlocks() {}
}

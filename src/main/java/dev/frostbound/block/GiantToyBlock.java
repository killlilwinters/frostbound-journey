package dev.frostbound.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One of the 27 pieces of a giant alphabet block. Its painted frame and letter run across all nine pieces of a side. */
public class GiantToyBlock extends Block {
    /** Blocks along each edge. */
    public static final int SIZE = 3;
    /** x + 3z + 9y, counted from the lowest north-western corner. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, SIZE * SIZE * SIZE - 1);
    /** Its paint and its letters: 0-1 red, 2-3 blue, 4-5 yellow. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 5);

    public GiantToyBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(KIND, 0));
    }

    public BlockState piece(int kind, int x, int y, int z) {
        return defaultBlockState().setValue(KIND, kind).setValue(PART, x + SIZE * z + SIZE * SIZE * y);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, KIND);
    }
}

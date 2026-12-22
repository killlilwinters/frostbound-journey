package dev.frostbound.outpost;

import dev.frostbound.entity.FrostSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

final class SentryBlock extends Block {
    static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 5);
    private static final String[] MOBS = {"frost_pillager", "ice_walker", "frost_brute", "labyrinth_warden",
            "undead_iceman", "undead_ice_archer"};

    SentryBlock(Properties p) { super(p); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        FrostSpawns.garrison(level, MOBS[state.getValue(KIND)], pos, 180);
    }
}

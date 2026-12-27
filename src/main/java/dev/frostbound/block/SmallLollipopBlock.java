package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** A lollipop that grows like a flower. Picked it is a snack (see {@link LollipopItem}). */
public class SmallLollipopBlock extends FrostPlantBlock {
    public SmallLollipopBlock(Properties properties) {
        super(properties, 8, 14);
        registerDefaultState(defaultBlockState().setValue(LollipopBlock.LIT, false));
    }

    /** Grows where a frost plant grows, and besides that its stick can be set down on anything flat: a table, a cloud. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LollipopBlock.LIT);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult lit = LollipopBlock.light(stack, state, level, pos, player);
        return lit != null ? lit : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}

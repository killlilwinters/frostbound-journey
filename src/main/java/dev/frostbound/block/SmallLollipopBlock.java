package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

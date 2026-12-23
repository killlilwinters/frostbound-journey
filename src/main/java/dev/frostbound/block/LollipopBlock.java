package dev.frostbound.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Boiled candy of a giant lollipop. Some of it glows in the dark; a pinch of glowstone dust teaches the rest. */
public class LollipopBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public LollipopBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult lit = light(stack, state, level, pos, player);
        return lit != null ? lit : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Glowstone dust on candy that does not glow yet, for the big and the small ones alike. Null when this is not what happened. */
    static @org.jspecify.annotations.Nullable InteractionResult light(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!stack.is(Items.GLOWSTONE_DUST) || state.getValue(LIT)) return null;
        if (level instanceof ServerLevel) {
            level.setBlock(pos, state.setValue(LIT, true), UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.3F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}

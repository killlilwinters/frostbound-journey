package dev.frostbound.wild.ornament;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Takes a pane out whole. Any glass, any color: what one would otherwise need a silken touch for. */
public class GlaziersCutter extends Item {
    private static final TagKey<Block> BLOCKS = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "glass_blocks")), PANES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "glass_panes"));

    public GlaziersCutter(Properties properties) { super(properties); }

    /** Everything that is called glass and is nothing but glass. */
    static boolean cuts(BlockState state) {
        if (state.is(BLOCKS) || state.is(PANES)) return true;
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return !state.hasBlockEntity() && (name.endsWith("glass") || name.endsWith("glass_pane"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        ItemStack tool = context.getItemInHand();
        if (!cuts(state) || state.getDestroySpeed(level, pos) < 0 || player == null || !player.mayUseItemAt(pos, context.getClickedFace(), tool) || !level.mayInteract(player, pos)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            ItemStack pane = new ItemStack(state.getBlock());
            server.playSound(null, pos, OrnamentLife.CUT.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
            level.removeBlock(pos, false);
            if (!player.hasInfiniteMaterials()) Block.popResource(level, pos, pane);
            tool.hurtAndBreak(1, player, context.getHand());
        }
        return InteractionResult.SUCCESS;
    }
}

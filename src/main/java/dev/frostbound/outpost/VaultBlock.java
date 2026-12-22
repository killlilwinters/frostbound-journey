package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;

final class VaultBlock extends BaseEntityBlock {
    static final int OPEN = 21;
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, OPEN);
    static final BooleanProperty RIGHT = BooleanProperty.create("right");
    static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/outpost_vault"));

    VaultBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(RIGHT, false).setValue(STAGE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RIGHT, STAGE);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(RIGHT) ? null : new VaultEntity(pos, state);
    }

    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(STAGE) == OPEN ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        BlockPos pair = state.getValue(RIGHT) ? pos.west() : pos.east();
        BlockState other = level.getBlockState(pair);
        if (other.is(this) && other.getValue(RIGHT) != state.getValue(RIGHT)) level.removeBlock(pair, false);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, level, pos, player, stack);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return use(state, level, pos, player, ItemStack.EMPTY);
    }

    private InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            BlockPos left = state.getValue(RIGHT) ? pos.west() : pos;
            if (level.getBlockEntity(left) instanceof VaultEntity chest) {
                int stage = chest.getBlockState().getValue(STAGE);
                if (stage == OPEN) player.openMenu(chest);
                else if (stage == 0 && !player.isSpectator()) {
                    if (unlock(server, left, stack)) chest.opener = player.getUUID();
                    else player.sendOverlayMessage(Component.translatable("message.frostbound.vault_locked"));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Re-read the authoritative left half on the server thread, including on a same-tick second interaction.
    boolean unlock(ServerLevel level, BlockPos left, ItemStack key) {
        BlockState state = level.getBlockState(left);
        BlockState right = level.getBlockState(left.east());
        if (!state.is(this) || state.getValue(RIGHT) || state.getValue(STAGE) != 0
                || !right.is(this) || !right.getValue(RIGHT) || !key.is(OutpostModule.KEY.get())) return false;
        level.setBlock(left, state.setValue(STAGE, 1), 2);
        key.shrink(1);
        level.scheduleTick(left, this, 2);
        level.playSound(null, left, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.4F, 0.53F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, left.getX()+1, left.getY()+0.65, left.getZ(), 72, 0.23, 0.18, 0.1, 0.18);
        OutpostTracker.conquer(level, left);
        return true;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage <= 0 || stage >= OPEN || state.getValue(RIGHT)) return;
        level.setBlock(pos, state.setValue(STAGE, stage + 1), 2);
        if (stage + 1 < OPEN) {
            if (stage % 5 == 0) level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.6F);
            level.scheduleTick(pos, this, 2);
        } else if (level.getBlockEntity(pos) instanceof VaultEntity chest) {
            var right = level.getBlockState(pos.east());
            if (right.is(this)) level.setBlock(pos.east(), right.setValue(STAGE, OPEN), 2);
            chest.setLootTable(LOOT, random.nextLong());
            chest.unpackLootTable(null);
            chest.setChanged();
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1, 0.55F);
            if (chest.opener != null && level.getPlayerByUUID(chest.opener) instanceof ServerPlayer player && chest.stillValid(player))
                player.openMenu(chest);
        }
    }
}

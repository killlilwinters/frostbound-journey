package dev.frostbound.outpost;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModSounds;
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
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A chest more than two blocks wide that stands exactly on the middle of one block, so it can sit on the axis of a room. The middle block
 * owns everything; its west and east neighbours only fill in what sticks out on either side, and their block entities stay empty.
 */
final class VaultBlock extends BaseEntityBlock {
    enum Side implements StringRepresentable {
        MIDDLE(0), WEST(-1), EAST(1);
        final int dx;
        Side(int dx) { this.dx = dx; }
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final int OPEN = 21;
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, OPEN);
    static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);
    static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/outpost_vault"));

    VaultBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(SIDE, Side.MIDDLE).setValue(STAGE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIDE, STAGE);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(SIDE)) {
            case MIDDLE -> box(0, 0, 0, 16, 25, 16);
            case WEST -> box(5, 0, 0, 16, 25, 16);
            case EAST -> box(0, 0, 0, 11, 25, 16);
        };
    }

    private static BlockPos middle(BlockState state, BlockPos pos) { return pos.offset(-state.getValue(SIDE).dx, 0, 0); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VaultEntity(pos, state);
    }

    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(STAGE) == OPEN ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        BlockPos middle = middle(state, pos);
        for (Side side : Side.values()) {
            BlockState other = level.getBlockState(middle.offset(side.dx, 0, 0));
            if (other.is(this) && other.getValue(SIDE) == side) level.removeBlock(middle.offset(side.dx, 0, 0), false);
        }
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
            BlockPos middle = middle(state, pos);
            if (level.getBlockEntity(middle) instanceof VaultEntity chest) {
                int stage = chest.getBlockState().getValue(STAGE);
                if (stage == OPEN) player.openMenu(chest);
                else if (stage == 0 && !player.isSpectator()) {
                    if (unlock(server, middle, stack.is(OutpostModule.KEY.get()) ? stack : player.getOffhandItem())) chest.opener = player.getUUID();
                    else player.sendOverlayMessage(Component.translatable("message.frostbound.vault_locked"));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Re-read the authoritative middle on the server thread, including on a same-tick second interaction.
    boolean unlock(ServerLevel level, BlockPos pos, ItemStack key) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this) || state.getValue(SIDE) != Side.MIDDLE || state.getValue(STAGE) != 0 || !key.is(OutpostModule.KEY.get())) return false;
        level.setBlock(pos, state.setValue(STAGE, 1), 2);
        key.shrink(1);
        level.scheduleTick(pos, this, 2);
        level.playSound(null, pos, ModSounds.VAULT_UNLOCK.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()-0.2, 72, 0.23, 0.18, 0.1, 0.18);
        OutpostTracker.conquer(level, pos);
        return true;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage <= 0 || stage >= OPEN || state.getValue(SIDE) != Side.MIDDLE) return;
        level.setBlock(pos, state.setValue(STAGE, stage + 1), 2);
        if (stage + 1 < OPEN) {
            if (stage == 10) level.playSound(null, pos, ModSounds.VAULT_GRIND.get(), SoundSource.BLOCKS, 1.2F, 1.0F);
            level.scheduleTick(pos, this, 2);
        } else if (level.getBlockEntity(pos) instanceof VaultEntity chest) {
            for (BlockPos side : new BlockPos[]{pos.west(), pos.east()})
                if (level.getBlockState(side).is(this)) level.setBlock(side, level.getBlockState(side).setValue(STAGE, OPEN), 2);
            chest.setLootTable(LOOT, random.nextLong());
            chest.unpackLootTable(null);
            chest.setChanged();
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1, 0.55F);
            if (chest.opener != null && level.getPlayerByUUID(chest.opener) instanceof ServerPlayer player && chest.stillValid(player))
                player.openMenu(chest);
        }
    }
}

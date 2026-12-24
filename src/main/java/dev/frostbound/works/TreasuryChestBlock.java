package dev.frostbound.works;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import dev.frostbound.registry.ModParticles;

import java.util.Locale;

/**
 * The chest in the treasury of the Works, more than two blocks wide and standing on the middle of one. The middle block owns everything, its neighbours only fill in what sticks out.
 * It has no lock of its own: whoever stands before it has come through the vault. The lid rises once and stays up.
 */
public final class TreasuryChestBlock extends BaseEntityBlock {
    public enum Side implements StringRepresentable {
        MIDDLE(0), WEST(-1), EAST(1);
        final int dx;
        Side(int dx) { this.dx = dx; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    static final int OPEN = 15;
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, OPEN);
    static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);

    public TreasuryChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SIDE, Side.MIDDLE).setValue(STAGE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SIDE, STAGE); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(SIDE)) {
            case MIDDLE -> box(0, 0, 0, 16, 25, 16);
            case WEST -> box(5, 0, 0, 16, 25, 16);
            case EAST -> box(0, 0, 0, 11, 25, 16);
        };
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TreasuryEntity(pos, state); }

    /** What is in it cannot be spilled before it has been opened. */
    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(STAGE) == OPEN ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        BlockPos middle = pos.offset(-state.getValue(SIDE).dx, 0, 0);
        for (Side side : Side.values()) {
            BlockPos at = middle.offset(side.dx, 0, 0);
            BlockState other = level.getBlockState(at);
            if (other.is(this) && other.getValue(SIDE) == side) level.removeBlock(at, false);
        }
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && !player.isSpectator()) {
            BlockPos middle = pos.offset(-state.getValue(SIDE).dx, 0, 0);
            if (level.getBlockEntity(middle) instanceof TreasuryEntity chest) {
                int stage = chest.getBlockState().getValue(STAGE);
                if (stage == OPEN) player.openMenu(chest);
                else if (stage == 0) open(server, middle, chest, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    void open(ServerLevel level, BlockPos middle, TreasuryEntity chest, Player player) {
        chest.opener = player.getUUID();
        chest.fill(level, player, WorksKeeper.crew(level, middle, player));
        level.setBlock(middle, chest.getBlockState().setValue(STAGE, 1), Block.UPDATE_CLIENTS);
        level.scheduleTick(middle, this, 2);
        level.playSound(null, middle, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.2F, 0.5F);
        level.playSound(null, middle, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.7F, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage <= 0 || stage >= OPEN || state.getValue(SIDE) != Side.MIDDLE) return;
        level.setBlock(pos, state.setValue(STAGE, stage + 1), Block.UPDATE_CLIENTS);
        level.sendParticles(ModParticles.GOLDEN_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.4, 3, 0.7, 0.2, 0.3, 0.03);
        if (stage + 1 < OPEN) {
            level.scheduleTick(pos, this, 2);
            return;
        }
        for (BlockPos side : new BlockPos[]{pos.west(), pos.east()})
            if (level.getBlockState(side).is(this)) level.setBlock(side, level.getBlockState(side).setValue(STAGE, OPEN), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(pos) instanceof TreasuryEntity chest && chest.opener != null && level.getPlayerByUUID(chest.opener) instanceof ServerPlayer player && chest.stillValid(player))
            player.openMenu(chest);
    }
}

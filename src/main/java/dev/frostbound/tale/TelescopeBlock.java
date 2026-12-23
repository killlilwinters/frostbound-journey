package dev.frostbound.tale;

import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.outpost.OutpostTracker;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The eyepiece of a telescope. By night it lines up the stars: a golden constellation stands in the sky for a minute and ends over the nearest outpost that still flies its banner. */
public class TelescopeBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final int MINUTE = 20 * 60;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(5, 0, 5, 11, 8, 11), Block.box(4, 7, 4, 12, 15, 12));

    public TelescopeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Sky(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) consult(server, pos, player);
        return InteractionResult.SUCCESS;
    }

    /** Asks the stars. Whoever looks is told when they cannot answer. */
    static boolean consult(ServerLevel level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof Sky sky)) return false;
        if (level.dimension() != Level.OVERWORLD || level.isBrightOutside()) {
            player.sendOverlayMessage(Component.translatable("block.frostbound.brass_telescope.day"));
            return false;
        }
        Optional<BlockPos> outpost = OutpostTracker.nearestUnconquered(level, pos);
        boolean up = FrostboundWorldData.get(level.getServer()).isSantaRescued() || outpost.isEmpty();
        sky.show(level.getGameTime() + MINUTE, up ? null : outpost.get());
        level.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.6F, 0.6F);
        if (up) {
            player.sendOverlayMessage(Component.translatable("block.frostbound.brass_telescope.sky"));
        } else {
            double away = Math.sqrt(outpost.get().atY(pos.getY()).distSqr(pos));
            player.sendOverlayMessage(Component.translatable("block.frostbound.brass_telescope.found", (int) (Math.round(away / 50) * 50)));
        }
        return true;
    }

    /** What the telescope shows, and until when. */
    public static class Sky extends BlockEntity {
        private long until;
        private float dx, dz;

        public Sky(BlockPos pos, BlockState state) {
            super(StarBlocks.TELESCOPE.get(), pos, state);
        }

        void show(long until, BlockPos target) {
            this.until = until;
            double x = target == null ? 0 : target.getX() - getBlockPos().getX(), z = target == null ? 0 : target.getZ() - getBlockPos().getZ(), far = Math.hypot(x, z);
            this.dx = far < 1 ? 0 : (float) (x / far);
            this.dz = far < 1 ? 0 : (float) (z / far);
            setChanged();
            if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }

        public long until() {
            return until;
        }

        /** Zero in both when the stars point straight up. */
        public float dx() {
            return dx;
        }

        public float dz() {
            return dz;
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            until = input.getLongOr("until", 0);
            dx = input.getFloatOr("dx", 0);
            dz = input.getFloatOr("dz", 0);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putLong("until", until);
            output.putFloat("dx", dx);
            output.putFloat("dz", dz);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
            return saveCustomOnly(registries);
        }
    }
}

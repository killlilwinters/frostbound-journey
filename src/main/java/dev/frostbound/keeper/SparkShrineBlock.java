package dev.frostbound.keeper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The golden stone on the altar over which the Solstice Spark hovers: behind the seal at first, for the taking afterwards. */
public class SparkShrineBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public SparkShrineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Hold(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, KeeperBlocks.SHRINE.get(), (l, pos, s, hold) -> hold.watch((ServerLevel) l));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer guest) Spark.take(server, pos, guest, held);
        return InteractionResult.SUCCESS;
    }

    /** What the client has to know to draw the Spark and its chains. */
    public static class Hold extends BlockEntity {
        private boolean south = true, north = true, fallen, first = true;
        private Vec3 southEnd = Vec3.ZERO, northEnd = Vec3.ZERO;

        public Hold(BlockPos pos, BlockState state) {
            super(KeeperBlocks.SHRINE.get(), pos, state);
        }

        public boolean chain(boolean southern) { return southern ? south : north; }
        public Vec3 end(boolean southern) { return southern ? southEnd : northEnd; }
        public boolean open() { return fallen; }
        /** Whether the first Spark still waits here. Later ones are only a shine on the stone. */
        public boolean first() { return first; }

        void watch(ServerLevel level) {
            if (level.getGameTime() % 10 != 0) return;
            CathedralData data = CathedralData.get(level.getServer());
            Church church = Church.of(level).filter(c -> c.shrine().equals(worldPosition)).orElse(null);
            Vec3 s = church == null ? Vec3.ZERO : Vec3.atCenterOf(church.anchor(true)), n = church == null ? Vec3.ZERO : Vec3.atCenterOf(church.anchor(false));
            boolean a = church != null && data.holds(true), b = church != null && data.holds(false), f = church == null || data.fallen(), w = data.sparks() == 0;
            if (a != south || b != north || f != fallen || w != first || !s.equals(southEnd)) {
                south = a;
                north = b;
                fallen = f;
                first = w;
                southEnd = s;
                northEnd = n;
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
            if (church != null) Seal.watch(level, church, data);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putBoolean("South", south);
            output.putBoolean("North", north);
            output.putBoolean("Fallen", fallen);
            output.putBoolean("First", first);
            output.store("SouthEnd", Vec3.CODEC, southEnd);
            output.store("NorthEnd", Vec3.CODEC, northEnd);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            south = input.getBooleanOr("South", true);
            north = input.getBooleanOr("North", true);
            fallen = input.getBooleanOr("Fallen", false);
            first = input.getBooleanOr("First", true);
            southEnd = input.read("SouthEnd", Vec3.CODEC).orElse(Vec3.ZERO);
            northEnd = input.read("NorthEnd", Vec3.CODEC).orElse(Vec3.ZERO);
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

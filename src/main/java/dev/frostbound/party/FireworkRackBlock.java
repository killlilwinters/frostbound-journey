package dev.frostbound.party;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wooden stand for rockets. Redstone, or a countdown clock nearby, sends up to three of them straight into the sky. */
public final class FireworkRackBlock extends DispenserBlock {
    /** How full it looks. */
    public static final IntegerProperty ROCKETS = IntegerProperty.create("rockets", 0, 3);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 10, 15);
    private static final int SALVO = 3;

    FireworkRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ROCKETS, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { super.createBlockStateDefinition(builder); builder.add(ROCKETS); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FireworkRackEntity(pos, state); }
    @Override protected BlockEntityType<? extends DispenserBlockEntity> getBlockEntityType() { return PartyModule.RACK_ENTITY.get(); }

    /** A click with rockets in hand puts them in the rack. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.FIREWORK_ROCKET) || !(level.getBlockEntity(pos) instanceof FireworkRackEntity rack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack rest = rack.insertItem(stack.copy());
        if (rest.getCount() == stack.getCount()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!player.hasInfiniteMaterials()) stack.setCount(rest.getCount());
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.9F);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof FireworkRackEntity rack)) return;
        int up = 0;
        for (int slot = 0; slot < rack.getContainerSize() && up < SALVO; slot++) {
            ItemStack stack = rack.getItem(slot);
            if (!stack.is(Items.FIREWORK_ROCKET)) continue;
            // The nine holes stand in a square; every rocket leaves from its own.
            double x = pos.getX() + 0.5 + (slot % 3 - 1) * 0.25, z = pos.getZ() + 0.5 + (slot / 3 - 1) * 0.25;
            level.addFreshEntity(new FireworkRocketEntity(level, x, pos.getY() + 1.0, z, rack.removeItem(slot, 1)));
            up++;
        }
        if (up == 0) level.playSound(null, pos, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 1.0F, 1.2F);
    }
}

package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A hooded mourner of blackened stone, two blocks tall. It never moves while anybody looks. When nobody does, it may turn to see who is there. */
public class MournerBlock extends Block {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /** Eighths of a circle, 0 looks south, 2 west, as the rotation of a sign does. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 7);
    private static final VoxelShape LOWER = Block.box(2, 0, 2, 14, 16, 14), UPPER = Block.box(3, 0, 3, 13, 15, 13);

    public MournerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(TURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, TURN);
    }

    public static int toward(double dx, double dz) {
        return Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-dx, dz)) / 45)), 8);
    }

    public static int facing(Direction d) {
        return toward(d.getStepX(), d.getStepZ());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        if (pos.getY() >= context.getLevel().getMaxY() || !context.getLevel().getBlockState(pos.above()).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(TURN, Math.floorMod(Math.round((context.getRotation() + 180) / 45), 8));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) : level.getBlockState(pos.below()).is(this);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        if (direction == (lower ? Direction.UP : Direction.DOWN)) {
            if (!neighbourState.is(this) || neighbourState.getValue(HALF) == state.getValue(HALF)) return Blocks.AIR.defaultBlockState();
            return state.setValue(TURN, neighbourState.getValue(TURN));
        }
        return lower && direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    // ------------------------------------------------------------------------- what it does when nobody looks
    /** One of the figures near this player, seen by nobody at the moment, turns toward them. */
    static void stir(ServerLevel level, ServerPlayer player) {
        BlockPos at = player.blockPosition(), chosen = null;
        int seen = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-11, -3, -11), at.offset(11, 5, 11))) {
            if (!TaleEvents.mayHold(level, p, s -> s.getBlock() instanceof MournerBlock)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof MournerBlock) || s.getValue(HALF) != DoubleBlockHalf.LOWER) continue;
            if (s.getValue(TURN) == toward(player.getX() - p.getX() - 0.5, player.getZ() - p.getZ() - 0.5) || watched(level, p)) continue;
            if (level.getRandom().nextInt(++seen) == 0) chosen = p.immutable();
        }
        if (chosen == null) return;
        BlockState s = level.getBlockState(chosen).setValue(TURN, toward(player.getX() - chosen.getX() - 0.5, player.getZ() - chosen.getZ() - 0.5));
        level.setBlock(chosen.above(), s.setValue(HALF, DoubleBlockHalf.UPPER), 2 | 16);
        level.setBlock(chosen, s, 2 | 16);
        level.playSound(null, chosen, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.16F, 0.42F + 0.06F * level.getRandom().nextFloat());
    }

    /** Whether it stands in anybody's field of view, with a good margin. */
    private static boolean watched(ServerLevel level, BlockPos p) {
        Vec3 middle = Vec3.atCenterOf(p.above());
        for (ServerPlayer other : level.players()) {
            Vec3 to = middle.subtract(other.getEyePosition());
            if (other.isSpectator() || to.lengthSqr() > 48 * 48) continue;
            if (to.normalize().dot(other.getLookAngle()) > Mth.cos(75 * Mth.DEG_TO_RAD)) return true;
        }
        return false;
    }
}

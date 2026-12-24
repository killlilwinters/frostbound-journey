package dev.frostbound.keeper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The rope of a church bell. It hangs from a ceiling or from more of itself, has a woollen grip where a hand reaches it, and rings whatever great bell is up there. */
public class BellRopeBlock extends Block {
    public enum Part implements StringRepresentable {
        ROPE("rope"), GRIP("grip"), TAIL("tail");

        private final String key;

        Part(String key) {
            this.key = key;
        }

        @Override
        public String getSerializedName() { return key; }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape THIN = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5), THICK = Block.box(5.5, 0, 5.5, 10.5, 16, 10.5), END = Block.box(6, 5, 6, 10, 16, 10);
    private static final int REST = 30;

    public BellRopeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.TAIL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case ROPE -> THIN;
            case GRIP -> THICK;
            case TAIL -> END;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    /** The last piece is the tail, the one above it the grip. */
    private BlockState hanging(LevelReader level, BlockPos pos) {
        boolean one = level.getBlockState(pos.below()).is(this), two = one && level.getBlockState(pos.below(2)).is(this);
        return defaultBlockState().setValue(PART, two ? Part.ROPE : one ? Part.GRIP : Part.TAIL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return hanging(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction toward, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
        if (toward == Direction.UP && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        // the pieces above learn of a longer rope one after the other
        if (toward == Direction.DOWN && neighbourState.is(this)) return defaultBlockState().setValue(PART, neighbourState.getValue(PART) == Part.TAIL ? Part.GRIP : Part.ROPE);
        return toward == Direction.DOWN ? hanging(level, pos) : state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(this)) top = top.above();
        if (level instanceof ServerLevel server && !server.getBlockTicks().hasScheduledTick(top, this)) {
            server.scheduleTick(top, this, REST);
            server.playSound(null, pos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.8F, 0.6F);
            server.playSound(null, top.above(8), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 9.0F, 0.5F + 0.09F * Math.floorMod(top.getX() * 3 + top.getZ() * 5, 5));             // every rope has a bell of its own
        }
        return InteractionResult.SUCCESS;
    }
}

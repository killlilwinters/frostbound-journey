package dev.frostbound.tale;

import com.mojang.serialization.Codec;
import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small glass vial with something shining in it, on a chain under a bough. A touch exchanges the vial for one of another colour. */
public class PotionChimeBlock extends Block {
    public enum Vial implements StringRepresentable {
        RED, AMBER, EMERALD, CYAN;

        public static final Codec<Vial> CODEC = StringRepresentable.fromEnum(Vial::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Vial> VIAL = EnumProperty.create("vial", Vial.class);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public PotionChimeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(VIAL, Vial.AMBER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VIAL);
    }

    /** Glass against glass; each vial has a tone of its own. */
    public static void clink(Level level, BlockPos pos, float volume) {
        if (!level.isClientSide()) level.playSound(null, pos, ModSounds.POTION_CHIME.get(), SoundSource.BLOCKS, volume, SleighBellBlock.pitch(pos));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(VIAL, Vial.values()[Math.floorMod(context.getClickedPos().hashCode(), 4)]);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(VIAL), 3);
            clink(level, pos, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState holder = level.getBlockState(above);
        return Block.canSupportCenter(level, above, Direction.DOWN) || holder.is(BlockTags.LEAVES) || holder.getBlock() instanceof DecorLeavesBlock || holder.is(this);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}

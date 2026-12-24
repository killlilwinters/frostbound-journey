package dev.frostbound.sweet;

import dev.frostbound.core.FrostboundWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The first skin of frost on a slow warm river, reaching out from the bank. It carries nobody: whatever wades in cracks it. While the winter lasts it stays; once Santa is free it goes, a
 * patch at a time. A side is held where the bank or more frost lies beyond it, and frays where the river is open.
 */
public class RiverFrostBlock extends Block {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 0.5, 16);

    public RiverFrostBlock(Properties properties) {
        super(properties);
        BlockState loose = this.stateDefinition.any();
        for (Direction d : Direction.Plane.HORIZONTAL) loose = loose.setValue(side(d), false);
        registerDefaultState(loose);
    }

    static BooleanProperty side(Direction d) { return PipeBlock.PROPERTY_BY_DIRECTION.get(d); }

    /** As it has to look here. */
    public BlockState at(BlockGetter level, BlockPos pos) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) state = state.setValue(side(d), holds(level, pos.relative(d)));
        return state;
    }

    private boolean holds(BlockGetter level, BlockPos beside) {
        return level.getBlockState(beside).is(this) || level.getFluidState(beside.below()).isEmpty();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { for (Direction d : Direction.Plane.HORIZONTAL) builder.add(side(d)); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getFluidState(pos.below()).isSource() && level.getFluidState(pos).isEmpty(); }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        if (side == Direction.DOWN) return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
        return side.getAxis().isVertical() ? state : state.setValue(side(side), holds(level, otherPos));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        if (!(level instanceof ServerLevel server) || !entity.isPickable() && !entity.isPushable()) return;
        BlockPos at = pos.immutable();
        if (!level.getBlockState(at).is(this)) return;
        level.removeBlock(at, false);
        level.playSound(null, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 0.22F, 1.5F + level.getRandom().nextFloat() * 0.4F);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, 7, 0.3, 0.02, 0.3, 0.02);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (FrostboundWorldData.get(level.getServer()).isSantaRescued()) level.removeBlock(pos, false);
    }
}

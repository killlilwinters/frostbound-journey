package dev.frostbound.tale;

import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A small brass bell under a branch or a beam. It swings and chimes when somebody walks near, when a snowball hits it, and loudest of all when
 * a monster passes beneath, which makes a string of them the alarm of a camp ({@link TaleEvents}). Every bell has a tone of its own.
 */
public class SleighBellBlock extends Block {
    /** 0 hangs still, 1 and 2 are the two ends of its swing. */
    public static final IntegerProperty SWING = IntegerProperty.create("swing", 0, 2);
    private static final VoxelShape SHAPE = Block.box(4, 4, 4, 12, 16, 12);
    /** A pentatonic scale over an octave and a half: whichever bells ring together, they agree. */
    private static final int[] TONES = {0, 2, 4, 7, 9, 12, 14, 16};
    private static final int BEAT = 4;

    public SleighBellBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SWING, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SWING);
    }

    public static float pitch(BlockPos pos) {
        int tone = TONES[Math.floorMod(pos.getX() * 7 + pos.getY() * 3 + pos.getZ() * 5, TONES.length)];
        return (float) Math.pow(2, (tone - 7) / 12.0);
    }

    /** Sets the bell swinging, unless it still swings from the last time. */
    public static boolean ring(Level level, BlockPos pos, BlockState state, float volume) {
        if (!(level instanceof ServerLevel server) || !(state.getBlock() instanceof SleighBellBlock) || state.getValue(SWING) != 0) return false;
        level.playSound(null, pos, ModSounds.SLEIGH_BELL.get(), SoundSource.BLOCKS, volume, pitch(pos));
        level.setBlock(pos, state.setValue(SWING, 1 + server.getRandom().nextInt(2)), 2);
        level.scheduleTick(pos, state.getBlock(), BEAT);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int swing = state.getValue(SWING);
        if (swing == 0) return;
        boolean rest = random.nextInt(4) == 0;
        level.setBlock(pos, state.setValue(SWING, rest ? 0 : 3 - swing), 2);
        if (!rest) level.scheduleTick(pos, this, BEAT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        ring(level, pos, state, 0.9F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        ring(level, hit.getBlockPos(), state, 1.4F);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState holder = level.getBlockState(above);
        return Block.canSupportCenter(level, above, Direction.DOWN) || holder.is(BlockTags.LEAVES) || holder.getBlock() instanceof DecorLeavesBlock;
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

package dev.frostbound.tale;

import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A crystal on a hook. Every colour has a note of the same five; several hung in a row make a tune. */
public class NoteChimeBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 1, 5, 11, 16, 11);
    private static final int[] TONES = {-5, -3, 0, 2, 4};
    private final int tone;

    public NoteChimeBlock(Properties properties, int tone) {
        super(properties);
        this.tone = tone;
    }

    public void ring(ServerLevel level, BlockPos pos, float volume) {
        // Hung higher, it sounds an octave higher: a small arbor then has ten notes instead of five.
        int note = TONES[tone] + (Math.floorMod(pos.getY(), 2) == 0 ? 7 : 0);
        level.playSound(null, pos, ModSounds.NOTE_CHIME.get(), SoundSource.RECORDS, volume, (float) Math.pow(2, note / 12.0));
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + .5, pos.getY() + .1, pos.getZ() + .5, 0, (note + 6) / 24.0, 0, 0, 1);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) ring(server, pos, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel server) ring(server, hit.getBlockPos(), 1.5F);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel server && level.hasNeighborSignal(pos)) ring(server, pos, 1.5F);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        return direction == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}

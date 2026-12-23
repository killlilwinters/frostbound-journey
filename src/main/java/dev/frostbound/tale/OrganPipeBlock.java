package dev.frostbound.tale;

import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** One length of an organ pipe. A stack of them is one pipe, and the taller it stands the deeper it sounds, when somebody touches it or redstone does. */
public class OrganPipeBlock extends Block {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** The opening the sound comes out of. Placed by sneaking, or cut into a standing pipe by the glade itself. */
    public static final BooleanProperty MOUTH = BooleanProperty.create("mouth");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** C major pentatonic from the longest pipe to the shortest, in semitones around the recorded tone. */
    private static final int[] SCALE = {12, 9, 7, 4, 2, 0, -3, -5, -8, -10, -12};

    public OrganPipeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MOUTH, false).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MOUTH, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(MOUTH, context.isSecondaryUseActive())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    /** Lets the whole pipe sound that this block belongs to. */
    public static void play(ServerLevel level, BlockPos pos, float volume) {
        BlockPos top = pos, bottom = pos;
        while (level.getBlockState(top.above()).getBlock() instanceof OrganPipeBlock && top.getY() - pos.getY() < 24) top = top.above();
        while (level.getBlockState(bottom.below()).getBlock() instanceof OrganPipeBlock && pos.getY() - bottom.getY() < 24) bottom = bottom.below();
        int length = top.getY() - bottom.getY() + 1, tone = SCALE[Math.min(SCALE.length - 1, length * 2 / 3)];
        level.playSound(null, top, ModSounds.ORGAN_PIPE.get(), SoundSource.RECORDS, volume, (float) Math.pow(2, tone / 12.0));
        level.sendParticles(ParticleTypes.CLOUD, top.getX() + .5, top.getY() + 1.1, top.getZ() + .5, 6, 0.12, 0.1, 0.12, 0.012);
        level.sendParticles(ParticleTypes.NOTE, top.getX() + .5, top.getY() + 1.4, top.getZ() + .5, 0, (tone + 12) / 24.0, 0, 0, 1);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) play(server, pos, 1.6F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        boolean power = level.hasNeighborSignal(pos);
        if (power == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, power), 2);
        if (power && level instanceof ServerLevel server) play(server, pos, 2.5F);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}

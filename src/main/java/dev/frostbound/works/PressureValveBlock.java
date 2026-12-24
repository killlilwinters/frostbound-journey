package dev.frostbound.works;

import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** A big wheel with a gauge above it. It takes three hearty turns, and each one shows on the dial. A comparator reads the dial too. */
public final class PressureValveBlock extends HorizontalDirectionalBlock {
    public static final int OPEN = 3;
    public static final IntegerProperty TURNS = IntegerProperty.create("turns", 0, OPEN);
    private static final int REST = 14;
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(2, 0, 11, 14, 16, 16), Block.box(2, 0, 6, 14, 12, 11)));

    public PressureValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURNS, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, TURNS); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPES.get(state.getValue(FACING)); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int turns = state.getValue(TURNS);
        if (turns == OPEN && !player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            if (server.getBlockTicks().hasScheduledTick(pos, this)) return InteractionResult.CONSUME;
            int now = player.isSecondaryUseActive() && !WorksKeeper.owns(server, pos) ? Math.max(0, turns - 1) : Math.min(OPEN, turns + 1);
            if (now != turns) turn(server, pos, state, now, player);
        }
        return InteractionResult.SUCCESS;
    }

    private void turn(ServerLevel level, BlockPos pos, BlockState state, int now, Player player) {
        level.setBlock(pos, state.setValue(TURNS, now), Block.UPDATE_ALL);
        level.updateNeighbourForOutputSignal(pos, this);
        level.scheduleTick(pos, this, REST);
        Vec3 at = Vec3.atCenterOf(pos).add(state.getValue(FACING).getUnitVec3().scale(0.3));
        level.playSound(null, pos, ModSounds.GEAR_CLACK.get(), SoundSource.BLOCKS, 1.1F, 0.55F + now * 0.08F);
        level.playSound(null, pos, SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.5F + now * 0.1F);
        if (now == 1) {                                                                                // the ice lets go
            level.playSound(null, pos, SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 0.7F, 1.3F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y - 0.2, at.z, 26, 0.3, 0.3, 0.3, 0.05);
        }
        level.sendParticles(ModParticles.STEAM.get(), at.x, at.y + 0.3, at.z, 4 + now * 5, 0.15, 0.1, 0.15, 0.02 + now * 0.01);
        if (now == OPEN) {
            level.playSound(null, pos, ModSounds.STEAM_HISS.get(), SoundSource.BLOCKS, 1.4F, 0.7F);
            WorksKeeper.valveOpened(level, pos, player);
        }
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) { return state.getValue(TURNS) * 5; }
}

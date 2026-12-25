package dev.frostbound.range;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A figure sawn out of boards, with rings painted on its chest and a hinge at its feet. Stands until somebody rings for a round, then it does as the bell says. */
public final class RangeTargetBlock extends HorizontalDirectionalBlock {
    /** Lying on its back. */
    static final BooleanProperty DOWN = BooleanProperty.create("down");
    /** Who is painted on it: a wolf, a raider, a snow golem gone bad. */
    static final IntegerProperty FIGURE = IntegerProperty.create("figure", 0, 2);
    private static final Map<Direction, VoxelShape> UP = Shapes.rotateHorizontal(box(2, 0, 0, 14, 16, 2)), FLAT = Shapes.rotateHorizontal(box(2, 0, 0, 14, 3, 16));

    RangeTargetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DOWN, false).setValue(FIGURE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, DOWN, FIGURE); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(FIGURE, context.getLevel().getRandom().nextInt(3));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(DOWN) ? FLAT : UP).get(state.getValue(FACING));
    }

    @Override protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!(level instanceof ServerLevel server) || state.getValue(DOWN) || !(projectile instanceof AbstractArrow)) return;
        BlockPos pos = hit.getBlockPos();
        server.playSound(null, pos, SoundEvents.ARROW_HIT, SoundSource.BLOCKS, 1.2F, 0.9F);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 6, 0.1, 0.1, 0.1, 0.02);
        if (hit.getDirection() != state.getValue(FACING).getOpposite()) RangeBellBlockEntity.struck(server, pos, projectile, ring(pos, hit.getLocation()));
    }

    /** Three for the middle, two for the rings, one for anything else on the board. */
    static int ring(BlockPos pos, Vec3 at) {
        double side = Math.abs(at.x - pos.getX() - 0.5) < Math.abs(at.z - pos.getZ() - 0.5) ? at.x - pos.getX() - 0.5 : at.z - pos.getZ() - 0.5;
        double off = Math.hypot(side, at.y - pos.getY() - 0.19);
        return off < 0.1 ? 3 : off < 0.24 ? 2 : 1;
    }

    /** One that was left lying because its bell went away gets up again by itself. */
    @Override protected boolean isRandomlyTicking(BlockState state) { return state.getValue(DOWN); }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!RangeBellBlockEntity.claimed(level, pos)) set(level, pos, false);
    }

    /** One that looks {@code way}, painted like the {@code figure}th. */
    public BlockState looking(Direction way, int figure) { return defaultBlockState().setValue(FACING, way).setValue(FIGURE, Math.floorMod(figure, 3)); }

    /** Stands it up or lets it fall. */
    static void set(ServerLevel level, BlockPos pos, boolean down) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RangeTargetBlock) || state.getValue(DOWN) == down) return;
        level.setBlock(pos, state.setValue(DOWN, down), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, down ? SoundEvents.WOODEN_TRAPDOOR_CLOSE : SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.6F, 0.8F + level.getRandom().nextFloat() * 0.3F);
    }
}

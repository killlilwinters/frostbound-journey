package dev.frostbound.citadel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An iron basket of coals. Anyone can stoke it; near the Frost King the flame lasts only a while and has to be tended. */
public class HearthBrazierBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How long a stoked fire holds out against the storm, in ticks. */
    public static final int BURN = 500;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 14, 14);

    public HearthBrazierBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LIT); }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(net.minecraft.world.item.Items.FLINT_AND_STEEL)) stack.hurtAndBreak(1, player, hand);
        else if (stack.is(net.minecraft.world.item.Items.FIRE_CHARGE)) stack.consume(1, player);
        else return InteractionResult.TRY_WITH_EMPTY_HAND;
        return stoke(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return stoke(state, level, pos);
    }

    private InteractionResult stoke(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            server.setBlockAndUpdate(pos, state.setValue(LIT, true));
            server.scheduleTick(pos, this, BURN);
            server.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 0.8F);
            server.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 2, 0.8F);
            server.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 14, 0.3, 0.2, 0.3, 0);
            server.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.06);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        if (level.getEntitiesOfClass(FrostKing.class, new AABB(pos).inflate(64)).isEmpty()) return;     // burns on for ever once he is gone
        level.setBlockAndUpdate(pos, state.setValue(LIT, false));
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.7F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.01);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.3 + random.nextDouble() * 0.4, z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
        if (!state.getValue(LIT)) {
            if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.95, z, 0, 0.01, 0);
            return;
        }
        if (random.nextInt(8) == 0) level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.8F + random.nextFloat() * 0.3F, false);
        level.addParticle(ParticleTypes.FLAME, x, pos.getY() + 1 + random.nextDouble() * 0.3, z, 0, 0.02, 0);
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 1, z, 0, 0, 0);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}

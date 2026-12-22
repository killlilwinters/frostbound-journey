package dev.frostbound.entity.block;

import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Splinters left by freezing arrows and boulders. They drag at anyone wading through and melt within seconds. */
public class FrostShardsBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 4, 15);
    private static final int LIFE = 110;

    public FrostShardsBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        level.scheduleTick(pos, this, LIFE + level.getRandom().nextInt(50));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        if (!(entity instanceof LivingEntity living) || living.is(MobTags.FROST_LEGION)) return;
        entity.makeStuckInBlock(state, new Vec3(0.62, 0.9, 0.62));
        if (!level.isClientSide() && level.getGameTime() % 20 == 0) ChilledEffect.apply(living, 2, 0, null);
    }
}

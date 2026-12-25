package dev.frostbound.cotton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import dev.frostbound.citadel.CitadelSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** What a rime weaver spins. It holds as fast as a cobweb, but it is only frost: the sun takes it away, and what was spat at somebody does not last long anyway. */
public class SpunIceBlock extends WebBlock {
    /** Whether it was thrown and not woven. */
    public static final BooleanProperty THROWN = BooleanProperty.create("thrown");

    public SpunIceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(THROWN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(THROWN); }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!(entity instanceof RimeWeaver)) super.entityInside(state, level, pos, entity, effects, precise);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (state.getValue(THROWN)) level.scheduleTick(pos, this, 160 + level.getRandom().nextInt(120));
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { if (state.getValue(THROWN)) melt(level, pos); }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isDarkOutside() && level.getBrightness(LightLayer.SKY, pos) > 12 && random.nextInt(3) == 0) melt(level, pos);
    }

    static void melt(ServerLevel level, BlockPos pos) {
        level.removeBlock(pos, false);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.01);
        level.playSound(null, pos, CitadelSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 0.2F, 1.8F);
    }
}

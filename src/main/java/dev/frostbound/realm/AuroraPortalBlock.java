package dev.frostbound.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;

/** Inherit Nether portal delay, collision, passenger checks and local transition. */
public final class AuroraPortalBlock extends NetherPortalBlock {
    AuroraPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos neighbor, BlockState other, RandomSource random) {
        Direction.Axis axis = state.getValue(AXIS);
        if (side.getAxis().isHorizontal() && side.getAxis() != axis) return state;
        return other.is(this) || PortalFrame.find(level, pos, axis, true) != null ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return PortalTravel.destination(level, entity, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(130) == 0)
            level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .55F, .6F + random.nextFloat(), false);
        level.addParticle(random.nextBoolean() ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD,
                pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                random.nextGaussian() * .03, -.025, random.nextGaussian() * .03);
    }
}

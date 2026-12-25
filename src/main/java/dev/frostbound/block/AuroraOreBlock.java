package dev.frostbound.block;

import dev.frostbound.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Aurora Star ore: now and then a glint of starlight leaves an open face, and a handful of them when it is mined. It gives a little more experience than coal. */
public class AuroraOreBlock extends DropExperienceBlock {
    public AuroraOreBlock(Properties properties) {
        super(UniformInt.of(1, 4), properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction face = Direction.getRandom(random);
        BlockPos front = pos.relative(face);
        if (random.nextBoolean() || level.getBlockState(front).isSolidRender()) return;
        double[] at = new double[3];
        for (Direction.Axis axis : Direction.Axis.values()) {
            at[axis.ordinal()] = pos.get(axis) + (axis == face.getAxis()
                ? 0.5 + face.getAxisDirection().getStep() * (0.58 + random.nextDouble() * 0.25) : random.nextDouble());
        }
        level.addParticle(ModParticles.AURORA_GLINT.get(), at[0], at[1], at[2], 0.0, 0.002, 0.0);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.AURORA_GLINT.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.03);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}

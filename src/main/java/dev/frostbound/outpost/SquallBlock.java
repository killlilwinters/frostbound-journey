package dev.frostbound.outpost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class SquallBlock extends Block {
    SquallBlock(Properties p) { super(p); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double phase = level.getGameTime() * 0.035;
        for (int i = 0; i < 48; i++) {
            double angle = phase + random.nextDouble() * 6.28;
            double r = 4 + 13 * random.nextDouble();
            level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + r * Math.cos(angle),
                    pos.getY() + random.nextInt(12) - 5, pos.getZ() + r * Math.sin(angle),
                    -0.55 * Math.sin(angle), -0.13, 0.55 * Math.cos(angle));
        }
    }
}

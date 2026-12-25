package dev.frostbound.cotton;

import dev.frostbound.sweet.CushionBlock;
import dev.frostbound.sweet.SweetLiquidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Spun sugar by the block: soft to fall on, light as nothing, and gone as soon as anything wet touches it. */
public class CottonCandyBlock extends CushionBlock {
    public final Flavor flavor;

    public CottonCandyBlock(Flavor flavor, Properties properties) {
        super(properties, 0.2F);
        this.flavor = flavor;
    }

    /** Water and everything that is mostly water. Caramel only sticks to it. */
    public static boolean wet(FluidState fluid) {
        return fluid.is(FluidTags.WATER) || fluid.createLegacyBlock().getBlock() instanceof SweetLiquidBlock sweet && sweet.washes();
    }

    private static boolean touched(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) if (d != Direction.DOWN && wet(level.getFluidState(pos.relative(d)))) return true;             // it may float on a brook for a while
        return false;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (touched(level, pos) || wet(level.getFluidState(pos.below()))) level.scheduleTick(pos, this, 12 + level.getRandom().nextInt(16));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        if (wet(other.getFluidState())) ticks.scheduleTick(pos, this, 12 + random.nextInt(16));
        return super.updateShape(state, level, ticks, pos, side, otherPos, other, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!touched(level, pos) && !wet(level.getFluidState(pos.below()))) return;
        level.removeBlock(pos, false);
        fizz(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 0.45, this.flavor, 26);
    }

    /** What splashes up. Out of anything but water it has the color of what is in there. */
    static ParticleOptions drops(FluidState from) {
        return from.is(FluidTags.WATER) || !(from.createLegacyBlock().getBlock() instanceof SweetLiquidBlock sweet) ? ParticleTypes.SPLASH : new BlockParticleOption(ParticleTypes.BLOCK, sweet.defaultBlockState());
    }

    /** That was that. For a moment the water knows what color it had. */
    public static void fizz(ServerLevel level, double x, double y, double z, double wide, Flavor flavor, int many) {
        level.sendParticles(new DustParticleOptions(flavor.rgb, 1.1F), x, y, z, many, wide * 0.7, 0.12, wide * 0.7, 0);
        level.sendParticles(drops(level.getFluidState(BlockPos.containing(x, y - 0.3, z))), x, y + 0.1, z, many / 2, wide * 0.6, 0.05, wide * 0.6, 0.05);
        level.playSound(null, x, y, z, SoundEvents.SPONGE_ABSORB, SoundSource.BLOCKS, 0.5F, 1.5F + level.getRandom().nextFloat() * 0.3F);
    }
}

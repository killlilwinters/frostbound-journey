package dev.frostbound.sweet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/** A liquid that is thicker than water: it creeps, and it stops after {@code reach} blocks. */
public final class SweetFluid extends BaseFlowingFluid {
    private final int reach, delay;
    private final boolean renews;

    SweetFluid(Fluid.Properties properties, Supplier<? extends LiquidBlock> block, int reach, int delay, boolean renews) {
        super(properties, block);
        this.reach = reach;
        this.delay = delay;
        this.renews = renews;
    }

    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!fluid.isSource() && !fluid.isFalling() && fluid.getAmount() <= 8 - this.reach) {
            BlockState below = level.getBlockState(pos.below());
            if (!below.canBeReplaced() || below.getFluidState().is(this)) return;       // at the end of its reach it only falls
        }
        super.spread(level, pos, state, fluid);
    }

    @Override public int getTickDelay(LevelReader level) { return this.delay; }
    @Override protected boolean canConvertToSource(ServerLevel level) { return this.renews; }
}

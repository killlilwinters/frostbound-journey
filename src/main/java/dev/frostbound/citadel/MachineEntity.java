package dev.frostbound.citadel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores nothing. It only gives gears and conveyors something for a renderer to hold on to. */
final class MachineEntity extends BlockEntity {
    MachineEntity(BlockPos pos, BlockState state) { super(CitadelModule.MACHINE.get(), pos, state); }
}

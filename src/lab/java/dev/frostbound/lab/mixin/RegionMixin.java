package dev.frostbound.lab.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.frostbound.lab.Witness;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every block that anything puts down while the land is decorated goes through here. */
@Mixin(WorldGenRegion.class)
abstract class RegionMixin {
    @WrapOperation(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState lab$placed(ChunkAccess chunk, BlockPos pos, BlockState state, int flags, Operation<BlockState> original) {
        BlockState before = original.call(chunk, pos, state, flags);
        Witness.placed(((WorldGenRegion) (Object) this).getLevel().dimension(), pos, before, state);
        return before;
    }

    @Inject(method = "setCurrentlyGenerating", at = @At("HEAD"))
    private void lab$begins(Supplier<String> what, CallbackInfo ci) {
        Witness.begins(what, ((WorldGenRegion) (Object) this).getCenter());
    }
}

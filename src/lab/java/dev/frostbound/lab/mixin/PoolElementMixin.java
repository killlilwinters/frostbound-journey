package dev.frostbound.lab.mixin;

import dev.frostbound.lab.Witness;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Which template of a village or a labyrinth is being put down. */
@Mixin(SinglePoolElement.class)
abstract class PoolElementMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void lab$starts(CallbackInfoReturnable<Boolean> cir) { Witness.label(toString()); }

    @Inject(method = "place", at = @At("RETURN"))
    private void lab$ends(CallbackInfoReturnable<Boolean> cir) { Witness.label(null); }
}

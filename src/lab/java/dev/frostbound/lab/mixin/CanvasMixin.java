package dev.frostbound.lab.mixin;

import dev.frostbound.castle.Canvas;
import dev.frostbound.lab.Sketch;
import dev.frostbound.lab.Witness;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The big buildings are drawn in memory first. This keeps what every step of the drawing did. */
@Mixin(value = Canvas.class, remap = false)
abstract class CanvasMixin implements Sketch.Holder {
    @Shadow @Final public List<String> palette;
    @Shadow @Final public int down;
    @Shadow @Final private int layers;
    @Shadow @Final private short[] cells;
    @Shadow protected int turn, oy;
    @Unique private Sketch lab$sketch;

    @Shadow private int turnedX(int x, int z) { throw new AssertionError(); }
    @Shadow private int turnedZ(int x, int z) { throw new AssertionError(); }
    @Shadow public abstract int column(int x, int z);
    @Shadow public abstract boolean inside(int x, int y, int z);
    @Shadow private static String turned(String spec, int turn) { throw new AssertionError(); }

    @Override public Sketch lab$sketch() {
        if (lab$sketch == null) lab$sketch = new Sketch(getClass().getSimpleName());
        return lab$sketch;
    }

    @Inject(method = "set", at = @At("HEAD"))
    private void lab$set(int x, int y, int z, String spec, CallbackInfo ci) {
        if (spec != null) lab$note(x, y, z, turned(spec, turn));
    }

    @Inject(method = "erase", at = @At("HEAD"))
    private void lab$erase(int x, int y, int z, CallbackInfo ci) { lab$note(x, y, z, palette.getFirst()); }

    @Unique private void lab$note(int x, int y, int z, String after) {
        int px = turnedX(x, z), py = y + oy, pz = turnedZ(x, z);
        if (!inside(px, py, pz)) return;
        String before = palette.get(cells[column(px, pz) * layers + py + down]);
        if (!before.equals(after)) lab$sketch().note(px, py, pz, before, after);
    }

    @Inject(method = "cell", at = @At("HEAD"))
    private void lab$read(int x, int y, int z, CallbackInfoReturnable<Integer> cir) { Witness.reads(this, x, y, z); }
}

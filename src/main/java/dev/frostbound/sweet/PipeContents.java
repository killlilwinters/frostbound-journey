package dev.frostbound.sweet;

import dev.frostbound.registry.ModFluids;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/** What runs through a glass pipe, and how brightly it shines through the glass. */
public enum PipeContents implements StringRepresentable {
    EMPTY("empty", 0), CHOCOLATE("chocolate", 3), CARAMEL("caramel", 11), BERRY_SYRUP("berry_syrup", 9), RAINBOW_NECTAR("rainbow_nectar", 13), STEAM("steam", 2);

    private final String name;
    private final int light;

    PipeContents(String name, int light) {
        this.name = name;
        this.light = light;
    }

    public int light() { return this.light; }

    /** The liquid it is when it runs free. Nectar only exists in the pipes of the heavens and in bottles, steam nowhere. */
    public @Nullable Fluid fluid() {
        return switch (this) {
            case CHOCOLATE -> SweetFluids.CHOCOLATE.get();
            case CARAMEL -> SweetFluids.CARAMEL.get();
            case BERRY_SYRUP -> SweetFluids.SYRUP.get();
            default -> null;
        };
    }

    public static PipeContents of(FluidState fluid) {
        if (!fluid.isSource()) return EMPTY;
        if (fluid.is(ModFluids.HOT_COCOA.get())) return CHOCOLATE;
        for (PipeContents contents : values()) if (contents.fluid() != null && fluid.is(contents.fluid())) return contents;
        return EMPTY;
    }

    @Override public String getSerializedName() { return this.name; }
}

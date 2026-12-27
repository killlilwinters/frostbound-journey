package dev.frostbound.wild.patchwork;

import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/patchwork_downs.py as well. */
public final class PatchworkTrials {
    private PatchworkTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {}
}

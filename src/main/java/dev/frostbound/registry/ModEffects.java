package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.CozyRegenerationEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Frostbound.MODID);

    public static final DeferredHolder<MobEffect, CozyRegenerationEffect> COZY_REGENERATION =
        EFFECTS.register("cozy_regeneration", CozyRegenerationEffect::new);

    private ModEffects() {}
}

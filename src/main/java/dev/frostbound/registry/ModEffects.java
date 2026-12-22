package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.effect.CozyRegenerationEffect;
import dev.frostbound.effect.FlashFreezeEffect;
import dev.frostbound.effect.FrostResistanceEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Frostbound.MODID);

    public static final DeferredHolder<MobEffect, CozyRegenerationEffect> COZY_REGENERATION =
        EFFECTS.register("cozy_regeneration", CozyRegenerationEffect::new);
    public static final DeferredHolder<MobEffect, FrostResistanceEffect> FROST_RESISTANCE =
        EFFECTS.register("frost_resistance", FrostResistanceEffect::new);
    public static final DeferredHolder<MobEffect, ChilledEffect> CHILLED = EFFECTS.register("chilled", ChilledEffect::new);
    public static final DeferredHolder<MobEffect, FlashFreezeEffect> FLASH_FREEZE = EFFECTS.register("flash_freeze", FlashFreezeEffect::new);

    // Brewing recipes are data (data/frostbound/recipe/brewing/*.json). Potion names share one translation key space.
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Frostbound.MODID);
    public static final DeferredHolder<Potion, Potion> FROST_RESISTANCE_POTION = POTIONS.register("frost_resistance",
        () -> new Potion("frost_resistance", new MobEffectInstance(FROST_RESISTANCE, 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_FROST_RESISTANCE_POTION = POTIONS.register("long_frost_resistance",
        () -> new Potion("frost_resistance", new MobEffectInstance(FROST_RESISTANCE, 9600)));

    private ModEffects() {}
}

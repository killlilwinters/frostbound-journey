package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.effect.CozyRegenerationEffect;
import dev.frostbound.effect.FlashFreezeEffect;
import dev.frostbound.effect.FrostResistanceEffect;
import dev.frostbound.effect.PlainEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    /** The heat of a stoked Hearth Brazier in the fighter's weapons: it melts ice shields and pylons. */
    public static final DeferredHolder<MobEffect, PlainEffect> HEARTHFIRE = EFFECTS.register("hearthfire",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0xD98A3D));
    /** Santa's thanks: a little luck for good, and the cold bites half as hard. */
    public static final DeferredHolder<MobEffect, MobEffect> SANTAS_BLESSING = EFFECTS.register("santas_blessing",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0xD9B45B).addAttributeModifier(Attributes.LUCK,
            Frostbound.id("effect.santas_blessing"), 1.0, AttributeModifier.Operation.ADD_VALUE));

    // Brewing recipes are data (data/frostbound/recipe/brewing/*.json). Potion names share one translation key space.
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Frostbound.MODID);
    public static final DeferredHolder<Potion, Potion> FROST_RESISTANCE_POTION = POTIONS.register("frost_resistance",
        () -> new Potion("frost_resistance", new MobEffectInstance(FROST_RESISTANCE, 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_FROST_RESISTANCE_POTION = POTIONS.register("long_frost_resistance",
        () -> new Potion("frost_resistance", new MobEffectInstance(FROST_RESISTANCE, 9600)));

    private ModEffects() {}
}

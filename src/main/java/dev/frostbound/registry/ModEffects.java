package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.effect.CozyRegenerationEffect;
import dev.frostbound.effect.FlashFreezeEffect;
import dev.frostbound.effect.FrostResistanceEffect;
import dev.frostbound.effect.PlainEffect;
import dev.frostbound.effect.ThawEffect;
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
        EFFECTS.register("cozy_regeneration", () -> new CozyRegenerationEffect());
    public static final DeferredHolder<MobEffect, FrostResistanceEffect> FROST_RESISTANCE =
        EFFECTS.register("frost_resistance", FrostResistanceEffect::new);
    public static final DeferredHolder<MobEffect, ChilledEffect> CHILLED = EFFECTS.register("chilled", ChilledEffect::new);
    public static final DeferredHolder<MobEffect, FlashFreezeEffect> FLASH_FREEZE = EFFECTS.register("flash_freeze", FlashFreezeEffect::new);

    /** Sees through a whiteout and through the fog of the Frozen Nether, and marks the creatures of ice (tale/TaleEvents, tale/client). */
    public static final DeferredHolder<MobEffect, PlainEffect> FROST_SIGHT = EFFECTS.register("frost_sight",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0x6FD0E8));
    /** Bellflower pollen on the boots: every step leaves a twinkle for the friends behind. */
    public static final DeferredHolder<MobEffect, PlainEffect> STARLIGHT_STEP = EFFECTS.register("starlight_step",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0xB0E2EA));
    /** Out of a thermal spring: no warmth is lost for a while, and wounds close slowly. */
    public static final DeferredHolder<MobEffect, MobEffect> STEAMING_VIGOR = EFFECTS.register("steaming_vigor",
        () -> new CozyRegenerationEffect(0x5CC8C0));

    /** After a night in a quilted bed: the cold takes hold only slowly. */
    public static final DeferredHolder<MobEffect, PlainEffect> WELL_RESTED_WARMTH = EFFECTS.register("well_rested_warmth",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0xC4624A));

    /** After reading by candlelight: a seventh more is learnt from everything (tale/TaleEvents). */
    public static final DeferredHolder<MobEffect, PlainEffect> FOCUSED_MIND = EFFECTS.register("focused_mind",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0xE3B95A));
    /** Drunk in one draught: whatever is frozen thaws. */
    public static final DeferredHolder<MobEffect, ThawEffect> THAW = EFFECTS.register("thaw", ThawEffect::new);
    /** Mint in the legs: quick, light, and sure-footed where others slide. */
    public static final DeferredHolder<MobEffect, MobEffect> CRISP_AIR = EFFECTS.register("crisp_air",
        () -> new PlainEffect(MobEffectCategory.BENEFICIAL, 0x8FD8D2)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, Frostbound.id("effect.crisp_air"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, Frostbound.id("effect.crisp_air"), 0.1, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.SAFE_FALL_DISTANCE, Frostbound.id("effect.crisp_air"), 1.0, AttributeModifier.Operation.ADD_VALUE));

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
    public static final DeferredHolder<Potion, Potion> FROST_SIGHT_POTION = POTIONS.register("frost_sight",
        () -> new Potion("frost_sight", new MobEffectInstance(FROST_SIGHT, 3600)));
    public static final DeferredHolder<Potion, Potion> LONG_FROST_SIGHT_POTION = POTIONS.register("long_frost_sight",
        () -> new Potion("frost_sight", new MobEffectInstance(FROST_SIGHT, 9600)));

    /** The elixirs of the greenhouse bog, one from each of its herbs. */
    public static final DeferredHolder<Potion, Potion> ELIXIR_OF_THAW = POTIONS.register("thaw",
        () -> new Potion("thaw", new MobEffectInstance(THAW, 1), new MobEffectInstance(FROST_RESISTANCE, 20 * 240)));
    public static final DeferredHolder<Potion, Potion> TONIC_OF_HEARTHFIRE = POTIONS.register("hearthfire",
        () -> new Potion("hearthfire", new MobEffectInstance(HEARTHFIRE, 20 * 180)));
    public static final DeferredHolder<Potion, Potion> LONG_TONIC_OF_HEARTHFIRE = POTIONS.register("long_hearthfire",
        () -> new Potion("hearthfire", new MobEffectInstance(HEARTHFIRE, 20 * 480)));
    public static final DeferredHolder<Potion, Potion> DRAUGHT_OF_CRISP_AIR = POTIONS.register("crisp_air",
        () -> new Potion("crisp_air", new MobEffectInstance(CRISP_AIR, 20 * 180)));
    public static final DeferredHolder<Potion, Potion> LONG_DRAUGHT_OF_CRISP_AIR = POTIONS.register("long_crisp_air",
        () -> new Potion("crisp_air", new MobEffectInstance(CRISP_AIR, 20 * 480)));

    private ModEffects() {}
}

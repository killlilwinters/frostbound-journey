package dev.frostbound.wild.apothecary;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.PlainEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Some of one's strength is in the glass of a {@link BogDistiller}: one is slower, and strikes less hard. It is an effect like any other: it runs out by itself after a few seconds, milk ends it, and so does the still, when its
 * glass is broken or it is no longer there.
 */
@EventBusSubscriber(modid = Frostbound.MODID)
public final class Distilled {
    public static final DeferredHolder<MobEffect, MobEffect> EFFECT = DeferredHolder.create(Registries.MOB_EFFECT, Frostbound.id("distilled"));
    /** The color of it, in the glass and on its way there. */
    static final int COLOR = 0xEEAB80;

    private Distilled() {}

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.MOB_EFFECT, EFFECT.getId(), () -> new PlainEffect(MobEffectCategory.HARMFUL, COLOR)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, Frostbound.id("effect.distilled.speed"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, Frostbound.id("effect.distilled.damage"), -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}

package dev.frostbound.wild.coral;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of frost_coral_caverns. */
public final class CoralLife {
    static final String LAND = "frost_coral_caverns";

    public static final DeferredHolder<EntityType<?>, EntityType<ChandelierJelly>> CHANDELIER_JELLY = Wild.animal(LAND, "chandelier_jelly", ChandelierJelly::new, ChandelierJelly::traits, 5, 6, Wild.anywhere(),
        b -> b.sized(0.75F, 0.95F).eyeHeight(0.6F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<TheLure>> THE_LURE = Wild.monster(LAND, "the_lure", TheLure::new, TheLure::traits, TheLure::canLurk,
        b -> b.sized(1.6F, 1.25F).eyeHeight(0.7F).clientTrackingRange(8));

    /** It shines through whoever has eaten it. In the dark that is worth something, and one's friends can see it. */
    public static final DeferredItem<Item> REEF_JELLY = Wild.item("reef_jelly", p -> new Item(p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).alwaysEdible().build(), Consumables.defaultFood()
        .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 40, 0))).onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 15, 0))).build())));

    static final DeferredHolder<SoundEvent, SoundEvent> SPREAD = jelly("spread"), LIGHT = jelly("light"), TRY = jelly("try"), NUDGE = jelly("nudge"), OUT = jelly("out"), BOUNCE = jelly("bounce"), TONE = jelly("tone");
    static final DeferredHolder<SoundEvent, SoundEvent> OPEN = lure("open"), INHALE = lure("inhale"), CHOMP = lure("chomp"), SPIT = lure("spit"), GASP = lure("gasp"), CHOKE = lure("choke"), FED = lure("fed"), CONTENT = lure("content"),
        SWIM = lure("swim"), SINK = lure("sink"), SNAP = lure("snap");

    private CoralLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> jelly(String what) { return Wild.sound("entity.chandelier_jelly." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> lure(String what) { return Wild.sound("entity.the_lure." + what); }

    /** Everything is registered when this class is loaded, in its static fields. Besides that, whoever has been thrown into the air down here comes down softly, and nobody stays as small as they were in a mouth. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener(Drift::catchFall);
        NeoForge.EVENT_BUS.addListener(TheLure::watch);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TheLure.left(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> TheLure.forgetAll());
    }
}

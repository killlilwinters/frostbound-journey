package dev.frostbound.citadel;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sounds of the battle in the Great Hall and of the people who live there. */
public final class CitadelSounds {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);

    /** Ice under strain: something heavy is about to come down. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_WARNS = sound("entity.frost_king.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_ROARS = sound("entity.frost_king.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLINK = sound("entity.frost_king.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOVA = sound("entity.frost_king.nova");
    public static final DeferredHolder<SoundEvent, SoundEvent> PYLON_SHATTERS = sound("entity.permafrost_pylon.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> FANFARE = sound("event.citadel.fanfare");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMES = sound("event.citadel.chimes");
    public static final DeferredHolder<SoundEvent, SoundEvent> SANTA_LAUGHS = sound("entity.santa_claus.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_BOLT = sound("item.solstice_scepter.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_BURST = sound("entity.solstice_star.burst");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }

    /** A vanilla sound that has no constant of its own. */
    public static SoundEvent vanilla(String id) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(id));
    }

    private CitadelSounds() {}
}

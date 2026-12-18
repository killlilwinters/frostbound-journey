package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_WIND = sound("ambient.blizzard.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_WIND_MUFFLED = sound("ambient.blizzard.wind_muffled");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_GUST = sound("ambient.blizzard.gust");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITE = sound("player.frostbite");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }

    private ModSounds() {}
}

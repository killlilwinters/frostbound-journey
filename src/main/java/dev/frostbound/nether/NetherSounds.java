package dev.frostbound.nether;

import dev.frostbound.Frostbound;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Cavern wind and the voices of the frozen Nether's mobs. The files behind them come from {@code tools/nether/gen_sounds.py}. */
public final class NetherSounds {
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> VOICES = new HashMap<>();

    static {
        for (String mob : List.of("ice_blaze", "frost_ghast", "cryo_slime", "ice_piglin", "ice_piglin_brute", "zombified_ice_piglin")) {
            for (String kind : new String[]{"ambient", "hurt", "death"}) VOICES.put(mob + "." + kind, sound("entity." + mob + "." + kind));
        }
    }

    /** The cavern wind that the five Nether biomes loop. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_WIND = sound("ambient.frozen_nether.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_BLAZE_SHOOT = sound("entity.ice_blaze.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_FREEZE = sound("entity.player.flash_freeze");

    private NetherSounds() {}

    /** {@code kind} is ambient, hurt or death. */
    static SoundEvent voice(String mob, String kind) {
        return VOICES.get(mob + "." + kind).get();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }
}

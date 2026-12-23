package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import dev.frostbound.worldgen.FrostboundBiomes;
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
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEP_SNOW_STEP = sound("block.deep_snow.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_HISS = sound("block.steam_vent.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_TICK = sound("block.clockwork_gear.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_CLACK = sound("block.clockwork_gear.clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_UNLOCK = sound("block.outpost_vault.unlock");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_GRIND = sound("block.outpost_vault.grind");

    public static final DeferredHolder<SoundEvent, SoundEvent> SLEIGH_BELL = sound("block.sleigh_bell.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORGAN_PIPE = sound("block.organ_pipe.tone");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_CHIME = sound("block.note_chime.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> POTION_CHIME = sound("block.potion_chime.clink");

    /** Every land has a piece named after it; the others belong to what happens. As in tools/music. */
    public static final List<String> PIECES = Stream.concat(FrostboundBiomes.NAMES.stream(), Stream.of("santas_realm", "frozen_sea",
            "boss_frost_king", "boss_beast", "raid", "labyrinth", "whiteout", "bazaar")).toList();
    public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> MUSIC =
            PIECES.stream().collect(Collectors.toUnmodifiableMap(Function.identity(), piece -> sound("music." + piece)));

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }

    private ModSounds() {}
}

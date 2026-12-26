package dev.frostbound.haunt;

import dev.frostbound.Frostbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What does not lie still. The creature itself is registered with all the others. */
public final class HauntModule {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);
    static final DeferredHolder<SoundEvent, SoundEvent> BELLS = sound("entity.buried_one.bells"), QUICK_BELLS = sound("entity.buried_one.quick_bells"),
        SCREAM = sound("entity.buried_one.scream"), STRUCK = sound("entity.buried_one.struck");

    /** What is heard from the first bell on. The scream is a sound of its own and comes with the face. */
    static SoundEvent sound(BuriedOne.Way way) { return (way == BuriedOne.Way.SCREAM ? QUICK_BELLS : BELLS).get(); }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) { return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(name))); }

    public static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Haunts::tick);
        NeoForge.EVENT_BUS.addListener(Haunts::leave);
        HauntTests.init(modBus);
    }

    private HauntModule() {}
}

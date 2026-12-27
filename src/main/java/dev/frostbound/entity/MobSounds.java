package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * Mob voices and set-piece sounds. The files behind them come from {@code tools/mobs/gen_mob_sounds.py}: the bells,
 * shriek, horn and cackle are synthesised, the everyday voices are vanilla sound events at another pitch.
 */
public final class MobSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);
    /** Mobs with their own ambient, hurt and death events. */
    public static final List<String> VOICED = List.of("reindeer", "nutcracker_golem", "ice_walker", "ice_archer", "frost_wraith",
        "snowball_goblin", "goblin_foreman", "frost_pillager", "frost_brute", "glacial_foreman", "rimehorn", "lobber", "frost_corsair", "frost_pirate_captain", "undead_iceman", "undead_ice_archer", "labyrinth_warden", "gilded_warden", "tallow_mimic", "gift_mimic",
        "frost_king", "santa_claus", "workshop_elf", "fallen_arch_deacon", "weeping_frost_statue", "raccoon", "rime_weaver");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> VOICES = new HashMap<>();

    static {
        for (String mob : VOICED) {
            for (String kind : new String[]{"ambient", "hurt", "death"}) {
                VOICES.put(mob + "." + kind, sound("entity." + mob + "." + kind));
            }
        }
    }

    /** It looks at its empty paws. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RACCOON_SAD = sound("entity.raccoon.sad");
    /** A prank of the goblins: a handful of snow, the thump of it on a head, and what they think of that. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_SCOOP = sound("entity.snowball_goblin.scoop");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LAUGH = sound("entity.snowball_goblin.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_GIGGLE = sound("entity.snowball_goblin.giggle");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_GASP = sound("entity.snowball_goblin.gasp");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_SPLAT = sound("entity.packed_snowball.splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLEIGH_BELLS = sound("entity.reindeer.bells");
    public static final DeferredHolder<SoundEvent, SoundEvent> WRAITH_SHRIEK = sound("entity.frost_wraith.shriek");
    public static final DeferredHolder<SoundEvent, SoundEvent> WAR_HORN = sound("entity.frost_pillager.horn");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROST_BOLT = sound("entity.frost_pillager.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_SLAM = sound("entity.frost_brute.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAVY_SWING = sound("entity.frost_brute.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOREMAN_WHISTLE = sound("entity.goblin_foreman.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOREMAN_ARMOUR = sound("entity.glacial_foreman.armour");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOREMAN_BARE = sound("entity.glacial_foreman.bare");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOREMAN_FREEZE = sound("entity.glacial_foreman.freeze");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_ROAR = sound("entity.labyrinth_warden.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_SHATTER = sound("entity.ice_chunk.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEHORN_BELLOW = sound("entity.rimehorn.bellow");
    /** Heard from far away: the call before a march on a village, and the drums of those who are on their way. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FAR_HORN = sound("event.raid.horn");
    public static final DeferredHolder<SoundEvent, SoundEvent> WAR_DRUMS = sound("event.raid.drums");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCKWORK_WIND = sound("entity.nutcracker_golem.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLED_GLIDE = sound("entity.sled.glide");

    private MobSounds() {}

    /** The {@code ambient}, {@code hurt} or {@code death} sound of a Frostbound mob, or null for unvoiced types. */
    public static @Nullable SoundEvent voice(Entity entity, String kind) {
        DeferredHolder<SoundEvent, SoundEvent> holder =
            VOICES.get(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath() + "." + kind);
        return holder == null ? null : holder.get();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }
}

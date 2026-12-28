package dev.frostbound.wild.parish;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of hushed_parish. */
public final class ParishLife {
    static final String LAND = "hushed_parish";

    public static final DeferredHolder<EntityType<?>, EntityType<SextonCrow>> SEXTON_CROW = Wild.animal(LAND, "sexton_crow", SextonCrow::new, SextonCrow::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.5F, 0.85F).eyeHeight(0.7F).clientTrackingRange(8));
    /** Four of them, and what they carry, are one. They come where there is room for that. */
    public static final DeferredHolder<EntityType<?>, EntityType<Pallbearers>> PALLBEARERS = Wild.monster(LAND, "pallbearers", Pallbearers::new, Pallbearers::traits,
        (type, level, reason, pos, random) -> Wild.<Pallbearers>atNight().test(type, level, reason, pos, random) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1
            && Room.free(level, pos), b -> b.sized(1.7F, 1.9F).eyeHeight(1.5F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<ColdGrasp>> COLD_GRASP = Wild.thing("cold_grasp", ColdGrasp::new, b -> b.sized(0.9F, 0.7F).clientTrackingRange(8).updateInterval(1).noSave().noSummon().fireImmune());

    static final DeferredHolder<SoundEvent, SoundEvent> PECK = crow("peck"), FIND = crow("find"), LAY = crow("lay"), PUSH = crow("push"), PLOP = crow("plop"), SHAKE = crow("shake"), BOW = crow("bow"), PAT = crow("pat"),
        KNELL = four("knell"), RUN = four("run"), CRASH = four("crash"), OPEN = four("open"), HANDS = four("hands"), HOLD = four("hold"), LET_GO = four("let_go"), CLOSE = four("close"), FALL = four("fall"), DRAG = four("drag"),
        DROP = four("drop"), STEP = four("step");

    private ParishLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> crow(String what) { return Wild.sound("entity.sexton_crow." + what); }
    private static DeferredHolder<SoundEvent, SoundEvent> four(String what) { return Wild.sound("entity.pallbearers." + what); }

    /** Everything is registered when this class is loaded, in its static fields; so there is nothing to do here. */
    public static void load() {}
}

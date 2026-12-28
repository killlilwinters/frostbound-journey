package dev.frostbound.wild;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * Who lives where: every land has creatures of its own, fairy-tale animals and monsters. Each land has a class of its own in {@link Lands} and says there, with {@link #animal} and {@link #monster}, whom it has. All
 * that they have in common is done here: registration, spawn egg, voice, attributes, where and when they come.
 */
public final class Wild {
    private static final DeferredRegister.Entities MOBS = DeferredRegister.createEntities(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);
    private static final List<Creature<?>> ALL = new ArrayList<>();
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> VOICES = new HashMap<>();

    /**
     * @param land the biome it belongs to, without the namespace
     * @param tale a fairy-tale animal, not a monster
     * @param least how many come together at least; two if its scene needs a second one
     * @param where what a place must be like for it. For animals: besides having firm ground and air above it
     */
    public record Creature<T extends Mob>(String land, DeferredHolder<EntityType<?>, EntityType<T>> type, boolean tale, int least, int most, Supplier<AttributeSupplier.Builder> traits, SpawnPlacements.SpawnPredicate<T> where) {
        public String id() { return type.getId().getPath(); }
    }

    private Wild() {}

    public static List<Creature<?>> all() { return Collections.unmodifiableList(ALL); }

    // ------------------------------------------------------------------------- for the lands
    /** A fairy-tale animal. {@link WildSpawns} brings it, no file is needed for that. */
    public static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> animal(String land, String id, EntityType.EntityFactory<T> how, Supplier<AttributeSupplier.Builder> traits, int least, int most,
                                                                                    SpawnPlacements.SpawnPredicate<T> where, UnaryOperator<EntityType.Builder<T>> build) {
        return add(land, id, how, MobCategory.CREATURE, true, traits, least, most, where, build);
    }

    /** A monster. How many come and how often is said in the generator of its land (biome modifier), where they may stand by {@code where}: {@link #atNight}, {@link #below}, {@link #anytime} or a rule of its own. */
    public static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> monster(String land, String id, EntityType.EntityFactory<T> how, Supplier<AttributeSupplier.Builder> traits,
                                                                                          SpawnPlacements.SpawnPredicate<T> where, UnaryOperator<EntityType.Builder<T>> build) {
        return add(land, id, how, MobCategory.MONSTER, false, traits, 1, 1, where, b -> build.apply(b).notInPeaceful());
    }

    /** Something that belongs to a creature and is no mob: what it throws, what it leaves behind. */
    public static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> thing(String id, EntityType.EntityFactory<T> how, UnaryOperator<EntityType.Builder<T>> build) {
        return MOBS.registerEntityType(id, how, MobCategory.MISC, b -> build.apply(b).noLootTable());
    }

    public static <T extends Item> DeferredItem<T> item(String id, Function<Item.Properties, T> how) {
        DeferredItem<T> item = ITEMS.registerItem(id, how);
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    /** One more sound: {@code entity.<creature>.<what>}. Its file or its loan from the game stands in the generator of the land. */
    public static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(path)));
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> add(String land, String id, EntityType.EntityFactory<T> how, MobCategory category, boolean tale, Supplier<AttributeSupplier.Builder> traits,
                                                                                  int least, int most, SpawnPlacements.SpawnPredicate<T> where, UnaryOperator<EntityType.Builder<T>> build) {
        var type = MOBS.registerEntityType(id, how, category, build);
        ALL.add(new Creature<>(land, type, tale, least, most, traits, where));
        for (String kind : List.of("ambient", "hurt", "death")) VOICES.put(id + "." + kind, sound("entity." + id + "." + kind));
        return type;
    }

    /** Its {@code ambient}, {@code hurt} or {@code death} sound. */
    public static @Nullable SoundEvent voice(Entity one, String kind) {
        var sound = VOICES.get(BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).getPath() + "." + kind);
        return sound == null ? null : sound.get();
    }

    // ------------------------------------------------------------------------- where monsters come
    /** In the open after dark, from the fourth day until Santa is free. */
    public static <T extends Mob> SpawnPlacements.SpawnPredicate<T> atNight() { return LegionSpawns::nightHunter; }

    /** In caves and wherever else it is dark, from the fourth day until Santa is free. */
    public static <T extends Monster> SpawnPlacements.SpawnPredicate<T> below() {
        return (type, level, reason, pos, random) -> marching(level.getLevel()) && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** By day as well, from the fourth day until Santa is free. For those who hide in plain sight: keep their weight low. */
    public static <T extends Mob> SpawnPlacements.SpawnPredicate<T> anytime() {
        return (type, level, reason, pos, random) -> marching(level.getLevel()) && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    private static boolean marching(ServerLevel level) { return LegionSpawns.marching(level.getServer()); }

    /** Animals that ask for nothing but firm ground. */
    public static <T extends Mob> SpawnPlacements.SpawnPredicate<T> anywhere() { return (type, level, reason, pos, random) -> true; }

    // ------------------------------------------------------------------------- once, at the start
    /** Called before the first item is registered, so that the eggs and the things of the creatures stand together in the creative tab. */
    public static void load() {
        Lands.load();
        for (Creature<?> c : ALL) ModItems.CREATIVE_ORDER.add(ITEMS.registerItem(c.id() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(c.type().get())));
    }

    public static void init(IEventBus modBus) {
        MOBS.register(modBus);
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> { for (Creature<?> c : ALL) event.put(c.type().get(), c.traits().get().build()); });
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> { for (Creature<?> c : ALL) place(event, c); });
        WildSpawns.install(NeoForge.EVENT_BUS);
        Grips.install(NeoForge.EVENT_BUS);
        Rooted.install(NeoForge.EVENT_BUS);
        WildTests.init(modBus);
        Lands.tests(modBus);
    }

    private static <T extends Mob> void place(RegisterSpawnPlacementsEvent event, Creature<T> c) {
        event.register(c.type().get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.where(), RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}

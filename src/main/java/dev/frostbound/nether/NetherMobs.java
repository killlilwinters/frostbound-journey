package dev.frostbound.nether;

import com.mojang.logging.LogUtils;
import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.effect.ChilledEffect;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The frozen Nether's mobs (spec section 11). Biome and fortress spawn lists already name them (tools/nether/gen_nether.py); whatever
 * still arrives as vanilla's version, such as bastion garrisons, spawners in old worlds and portal strays, is swapped here a tick later
 * and keeps its name, gear, memories and riders.
 */
public final class NetherMobs {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Frostbound.MODID);
    /** Mobs whose every hit leaves the victim Chilled for three seconds. */
    public static final TagKey<EntityType<?>> CHILLING_TOUCH = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("chilling_touch"));

    public static final DeferredHolder<EntityType<?>, EntityType<IceBlaze>> ICE_BLAZE = ENTITIES.registerEntityType("ice_blaze", IceBlaze::new,
        MobCategory.MONSTER, b -> b.fireImmune().sized(0.6F, 1.8F).clientTrackingRange(8).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<IcePiglin>> ICE_PIGLIN = ENTITIES.registerEntityType("ice_piglin", IcePiglin::new,
        MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.79F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<IcePiglinBrute>> ICE_PIGLIN_BRUTE = ENTITIES.registerEntityType("ice_piglin_brute",
        IcePiglinBrute::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.79F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(8).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<ZombifiedIcePiglin>> ZOMBIFIED_ICE_PIGLIN = ENTITIES.registerEntityType(
        "zombified_ice_piglin", ZombifiedIcePiglin::new, MobCategory.MONSTER, b -> b.fireImmune().sized(0.6F, 1.95F).eyeHeight(1.79F)
            .passengerAttachments(2.0F).ridingOffset(-0.7F).clientTrackingRange(8).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<FrostGhast>> FROST_GHAST = ENTITIES.registerEntityType("frost_ghast", FrostGhast::new,
        MobCategory.MONSTER, b -> b.fireImmune().sized(4.0F, 4.0F).eyeHeight(2.6F).passengerAttachments(4.0625F).ridingOffset(0.5F).clientTrackingRange(10).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<CryoSlime>> CRYO_SLIME = ENTITIES.registerEntityType("cryo_slime", CryoSlime::new,
        MobCategory.MONSTER, b -> b.fireImmune().sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4.0F).clientTrackingRange(10).notInPeaceful());

    public static final DeferredHolder<EntityType<?>, EntityType<FlashBolt>> FLASH_BOLT = ENTITIES.registerEntityType("flash_bolt", FlashBolt::new,
        MobCategory.MISC, b -> b.noLootTable().sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<SleetCharge>> SLEET_CHARGE = ENTITIES.registerEntityType("sleet_charge", SleetCharge::new,
        MobCategory.MISC, b -> b.noLootTable().sized(1.0F, 1.0F).clientTrackingRange(4).updateInterval(10));

    /** The six mobs in the order they are listed everywhere. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>>> ALL =
        List.of(ICE_BLAZE, ICE_PIGLIN, ICE_PIGLIN_BRUTE, ZOMBIFIED_ICE_PIGLIN, FROST_GHAST, CRYO_SLIME);
    private static final Map<EntityType<?>, Supplier<? extends EntityType<? extends Mob>>> COLD = Map.of(
        EntityTypes.BLAZE, ICE_BLAZE, EntityTypes.PIGLIN, ICE_PIGLIN, EntityTypes.PIGLIN_BRUTE, ICE_PIGLIN_BRUTE,
        EntityTypes.ZOMBIFIED_PIGLIN, ZOMBIFIED_ICE_PIGLIN, EntityTypes.GHAST, FROST_GHAST, EntityTypes.MAGMA_CUBE, CRYO_SLIME);

    private NetherMobs() {}

    static void init(IEventBus modBus, IEventBus gameBus) {
        ENTITIES.register(modBus);
        modBus.addListener(NetherMobs::attributes);
        modBus.addListener(NetherMobs::placements);
        gameBus.addListener(NetherMobs::onJoin);
        gameBus.addListener(NetherMobs::onSpawner);
        gameBus.addListener(NetherMobs::onDamage);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ICE_BLAZE.get(), IceBlaze.createAttributes().build());
        event.put(ICE_PIGLIN.get(), Piglin.createAttributes().build());
        event.put(ICE_PIGLIN_BRUTE.get(), PiglinBrute.createAttributes().build());
        event.put(ZOMBIFIED_ICE_PIGLIN.get(), ZombifiedPiglin.createAttributes().build());
        event.put(FROST_GHAST.get(), Ghast.createAttributes().build());
        event.put(CRYO_SLIME.get(), MagmaCube.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        var replace = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        var ground = SpawnPlacementTypes.ON_GROUND;
        var surface = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        event.register(ICE_BLAZE.get(), ground, surface, Monster::checkAnyLightMonsterSpawnRules, replace);
        event.register(ICE_PIGLIN.get(), ground, surface, Piglin::checkPiglinSpawnRules, replace);
        event.register(ICE_PIGLIN_BRUTE.get(), ground, surface, Monster::checkAnyLightMonsterSpawnRules, replace);
        event.register(ZOMBIFIED_ICE_PIGLIN.get(), ground, surface, ZombifiedPiglin::checkZombifiedPiglinSpawnRules, replace);
        event.register(FROST_GHAST.get(), ground, surface, Ghast::checkGhastSpawnRules, replace);
        event.register(CRYO_SLIME.get(), ground, surface, MagmaCube::checkMagmaCubeSpawnRules, replace);
    }

    // ------------------------------------------------------------------------------------------------- vanilla's strays
    private static boolean belongs(Level level, EntityType<?> type) {
        return type == EntityTypes.ZOMBIFIED_PIGLIN || level.dimension() == Level.NETHER;
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) return;
        if (COLD.containsKey(mob.getType()) && belongs(event.getLevel(), mob.getType())) ServerTasks.schedule(1, () -> freeze(mob));
    }

    /** Replaces a vanilla Nether mob with its frozen counterpart. Returns the newcomer, or null if there is nothing to replace. */
    static @Nullable Mob freeze(Mob old) {
        var type = COLD.get(old.getType());
        if (type == null || !old.isAlive() || old.isRemoved() || !(old.level() instanceof ServerLevel level)) return null;
        Mob cold = type.get().create(level, EntitySpawnReason.CONVERSION);
        if (cold == null) return null;
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(LOGGER)) {
            TagValueOutput saved = TagValueOutput.createWithContext(problems, level.registryAccess());
            old.saveWithoutId(saved);
            cold.load(TagValueInput.create(problems, level.registryAccess(), saved.buildResult()));
        }
        Entity mount = old.getVehicle();
        List<Entity> riders = List.copyOf(old.getPassengers());
        old.ejectPassengers();
        old.stopRiding();
        old.discard();
        if (!level.addFreshEntity(cold)) return null;
        if (mount != null) cold.startRiding(mount, true, false);
        riders.forEach(rider -> rider.startRiding(cold, true, false));
        return cold;
    }

    /** A spawner from an older world: let this mob through and turn the cage itself cold. */
    private static void onSpawner(FinalizeSpawnEvent event) {
        if (!COLD.containsKey(event.getEntity().getType()) || !belongs(event.getLevel().getLevel(), event.getEntity().getType()) || event.getSpawner() == null) return;
        event.getSpawner().left().ifPresent(block -> {
            if (block instanceof SpawnerBlockEntity spawner) ServerTasks.schedule(1, () -> {
                if (spawner.isRemoved() || spawner.getLevel() == null || !freezeSpawner(spawner, spawner.getLevel().registryAccess())) return;
                spawner.setChanged();
                spawner.getLevel().sendBlockUpdated(spawner.getBlockPos(), spawner.getBlockState(), spawner.getBlockState(), 3);
            });
        });
    }

    /** Swaps every vanilla mob a spawner knows for its frozen counterpart. */
    static boolean freezeSpawner(SpawnerBlockEntity spawner, HolderLookup.Provider registries) {
        CompoundTag data = spawner.saveCustomOnly(registries);
        if (!swapIds(data)) return false;
        spawner.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, data));
        return true;
    }

    private static boolean swapIds(Tag tag) {
        boolean changed = false;
        if (tag instanceof ListTag list) {
            for (Tag entry : list) changed |= swapIds(entry);
        } else if (tag instanceof CompoundTag compound) {
            for (String key : List.copyOf(compound.keySet())) {
                if (!key.equals("id")) {
                    changed |= swapIds(compound.get(key));
                } else if (compound.get(key) instanceof StringTag id) {
                    for (var pair : COLD.entrySet()) {
                        if (!BuiltInRegistries.ENTITY_TYPE.getKey(pair.getKey()).toString().equals(id.value())) continue;
                        compound.putString(key, BuiltInRegistries.ENTITY_TYPE.getKey(pair.getValue().get()).toString());
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    // --------------------------------------------------------------------------------------------------------- the cold
    private static void onDamage(LivingDamageEvent.Post event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && event.getInflictedDamage() > 0.0F && attacker.is(CHILLING_TOUCH) && attacker != event.getEntity()) {
            ChilledEffect.apply(event.getEntity(), 3, 0, attacker);
        }
    }

    /** A puff of white breath every few seconds. Call from the client side of {@code aiStep}. */
    static void breathe(LivingEntity mob) {
        if (!mob.level().isClientSide() || (mob.tickCount + mob.getId() * 17) % 70 > 5) return;
        Vec3 ahead = Vec3.directionFromRotation(0.0F, mob.getYHeadRot());
        double reach = mob.getBbWidth() * 0.75;
        mob.level().addParticle(ParticleTypes.WHITE_SMOKE, mob.getX() + ahead.x * reach, mob.getEyeY() - 0.18, mob.getZ() + ahead.z * reach,
            ahead.x * 0.04, 0.005, ahead.z * 0.04);
    }
}

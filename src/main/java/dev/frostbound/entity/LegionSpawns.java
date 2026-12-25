package dev.frostbound.entity;

import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModTags;
import dev.frostbound.survival.BlizzardManager;
import dev.frostbound.survival.Exposure;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * When and where the Frost Legion appears in the open world: never during the grace days, never after liberation.
 * Night brings natural spawns (biome modifiers), blizzards bring waves ({@link BlizzardManager}), and from day four on
 * overcast days bring patrols.
 */
public final class LegionSpawns {
    private static final int PATROL_CHECK = 200;
    private static final float PATROL_CHANCE = 0.09F;

    private LegionSpawns() {}

    static void init(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(LegionSpawns::placements);
        gameBus.addListener(LegionSpawns::onServerTick);
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        var replace = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        var ground = SpawnPlacementTypes.ON_GROUND;
        var surface = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        event.register(ModEntities.REINDEER.get(), ground, surface, LegionSpawns::grazing, replace);
        event.register(ModEntities.FESTIVE_LLAMA.get(), ground, surface, LegionSpawns::grazing, replace);
        event.register(ModEntities.ICE_WALKER.get(), ground, surface, LegionSpawns::nightHunter, replace);
        event.register(ModEntities.ICE_ARCHER.get(), ground, surface, LegionSpawns::nightHunter, replace);
        event.register(ModEntities.FROST_WRAITH.get(), SpawnPlacementTypes.NO_RESTRICTIONS, surface, LegionSpawns::nightHunter, replace);
        event.register(ModEntities.SNOWBALL_GOBLIN.get(), ground, surface, LegionSpawns::ambusher, replace);
        event.register(ModEntities.FROST_PILLAGER.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.FROST_BRUTE.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.RIMEHORN.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.LOBBER.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.FROST_CORSAIR.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.FROST_PIRATE_CAPTAIN.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.UNDEAD_ICEMAN.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.UNDEAD_ICE_ARCHER.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
        event.register(ModEntities.LABYRINTH_WARDEN.get(), ground, surface, Monster::checkMonsterSpawnRules, replace);
    }

    /** Is the Legion on the march? True from the end of the grace days until Santa is free. */
    public static boolean marching(MinecraftServer server) {
        return !FrostboundWorldData.get(server).isSantaRescued()
            && FrostboundServerEvents.currentDay(server) > FrostboundConfig.SERVER.graceDays.get();
    }

    // ------------------------------------------------------------------------------------------------ natural spawning
    private static boolean natural(EntitySpawnReason reason) {
        return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
    }

    /** Our winter biomes are covered in snow, which vanilla's "animals stand on grass" rule does not accept. */
    private static boolean grazing(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        boolean footing = below.is(ModTags.Blocks.SUPPORTS_FROST_PLANTS) || Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
        return footing && (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8);
    }

    private static boolean nightHunter(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (natural(reason) && !marching(level.getLevel().getServer())) return false;
        return Monster.checkSurfaceMonstersSpawnRules(type, level, reason, pos, random);
    }

    /** Goblins hide in the candy and spruce forests by day and night, but there are never many of them. */
    private static boolean ambusher(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (natural(reason)) {
            if (!marching(level.getLevel().getServer()) || random.nextInt(4) != 0) return false;
            if (!level.getLevel().getEntitiesOfClass(dev.frostbound.entity.mob.SnowballGoblin.class, new AABB(pos).inflate(48)).isEmpty()) return false;
        }
        return Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    // ----------------------------------------------------------------------------------------------------- day patrols
    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % PATROL_CHECK != 0 || !FrostboundConfig.SERVER.daytimePatrolsAfterGrace.get() || !marching(server)) return;
        ServerLevel level = server.overworld();
        long time = BlizzardManager.timeOfDay(server);
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.isRaining() || time >= BlizzardManager.DUSK && time < BlizzardManager.DAWN) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (level.getRandom().nextFloat() < PATROL_CHANCE && !player.isCreative() && !player.isSpectator() && Exposure.isOutdoors(level, player)) {
                patrol(level, player);
            }
        }
    }

    /** Send two to four walkers and sometimes an archer marching in from the edge of sight. Returns how many came. */
    public static int patrol(ServerLevel level, ServerPlayer player) {
        if (level.getBiome(player.blockPosition()).value().getBaseTemperature() >= 0.5F) return 0; // winter country only
        if (level.getEntitiesOfClass(LegionMob.class, player.getBoundingBox().inflate(64.0)).size() >= 6) return 0;
        RandomSource random = level.getRandom();
        boolean valley = level.getBiome(player.blockPosition()).is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY);
        BlockPos rally = valley ? ridgeNear(level, player.blockPosition()) : surfaceNear(level, player.blockPosition(), 26, 38, 16);
        if (rally == null || dev.frostbound.tale.WaxwoodShelter.at(level, rally) || dev.frostbound.tale.HallowedGround.at(level, rally)) return 0;
        int size = 2 + random.nextInt(3);
        int spawned = 0;
        for (int i = 0; i < size; i++) {
            BlockPos pos = surfaceNear(level, rally, 0, 4, 6);
            if (pos == null) continue;
            Entity mob = FrostSpawns.spawn(level, i == 2 ? "ice_archer" : "ice_walker", pos, random.nextFloat() * 360.0F, EntitySpawnReason.PATROL, false, e -> {});
            if (mob instanceof LegionMob soldier) {
                soldier.getNavigation().moveTo(player, 0.9);
                spawned++;
            }
        }
        return spawned;
    }

    /** Reinforcements for a pillager's horn: Ice Walkers climbing out of the snow a short run from the caller. */
    public static int reinforce(ServerLevel level, LegionMob caller, LivingEntity target, int count) {
        boolean crowded = level.getEntitiesOfClass(LegionMob.class, caller.getBoundingBox().inflate(40.0)).size() >= 14;
        return crowded ? 0 : muster(level, caller, target, count);
    }

    /** {@link #reinforce} without the crowd limit. */
    static int muster(ServerLevel level, LegionMob caller, LivingEntity target, int count) {
        int arrived = 0;
        for (int i = 0; i < count; i++) {
            BlockPos pos = reachableNear(level, caller.blockPosition(), 5, 12);
            if (pos == null) continue;
            Entity mob = FrostSpawns.spawn(level, "ice_walker", pos, caller.getYRot(), EntitySpawnReason.REINFORCEMENT, false, e -> {});
            if (mob instanceof LegionMob walker) {
                walker.setTarget(target);
                level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 15, 0.3, 0.5, 0.3, 0.05);
                level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 25, 0.4, 0.6, 0.4, 0.05);
                arrived++;
            }
        }
        return arrived;
    }

    // ------------------------------------------------------------------------------------------------------- positions
    /** The highest of a few places at the edge of sight: in the chocolate valley the Legion keeps to the snowy ridges and looks down on the river. */
    private static @Nullable BlockPos ridgeNear(ServerLevel level, BlockPos centre) {
        BlockPos best = null;
        for (int i = 0; i < 6; i++) {
            BlockPos pos = surfaceNear(level, centre, 28, 46, 40);
            if (pos != null && (best == null || pos.getY() > best.getY())) best = pos;
        }
        return best;
    }

    private static @Nullable BlockPos surfaceNear(ServerLevel level, BlockPos centre, int min, int max, int maxClimb) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            int x = (int) Math.floor(centre.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(centre.getZ() + Math.sin(angle) * dist);
            if (!level.hasChunkAt(new BlockPos(x, centre.getY(), z))) continue;
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(pos.getY() - centre.getY()) <= maxClimb && standable(level, pos)) return pos;
        }
        return null;
    }

    /** Like {@link #surfaceNear} but at the caller's own floor level, so it also works inside a fortress. */
    private static @Nullable BlockPos reachableNear(ServerLevel level, BlockPos centre, int min, int max) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            BlockPos at = BlockPos.containing(centre.getX() + Math.cos(angle) * dist, centre.getY(), centre.getZ() + Math.sin(angle) * dist);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos pos = at.above(dy);
                if (standable(level, pos)) return pos;
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
            && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
            && level.getFluidState(pos).isEmpty();
    }

    /** One of the blizzard's cold mobs: mostly walkers, some archers, and now and then a wraith. */
    public static @Nullable EntityType<?> pickForBlizzard(List<EntityType<?>> pool, RandomSource random) {
        if (pool.isEmpty()) return null;
        EntityType<?> pick = pool.get(random.nextInt(pool.size()));
        boolean rare = pick == ModEntities.FROST_WRAITH.get() && random.nextFloat() < 0.5F;
        return rare && pool.contains(ModEntities.ICE_WALKER.get()) ? ModEntities.ICE_WALKER.get() : pick;
    }

}

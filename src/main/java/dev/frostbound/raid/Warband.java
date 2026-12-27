package dev.frostbound.raid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.survival.BlizzardManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypeIds;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One march of the Legion on one village, from the horn far off to the last of them. It is what a raid is in the original game, told with our own people: they gather out in the storm, they come up the road
 * so that one can see and hear them, and nobody but the players and the golem stands in their way.
 */
final class Warband {
    enum End { NONE, HELD, LOST, GONE }

    /** How long it takes from the horn to the first of them, and from the last of one wave to the next. */
    private static final int MUSTER = 500, REST = 300;
    private static final int NEAR = 112, HERO = 48_000;
    /** On every one of them, so that whoever slept through the end in some far chunk does not wake up as a leftover. */
    static final String TAG = "frostbound_warband";
    static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> BAGGAGE = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/legion_baggage"));

    static final Codec<Warband> CODEC = RecordCodecBuilder.create(i -> i.group(
        BlockPos.CODEC.fieldOf("centre").forGetter(w -> w.centre),
        BlockPos.CODEC.listOf().fieldOf("way").forGetter(w -> w.way),
        Codec.BOOL.fieldOf("forced").forGetter(w -> w.forced),
        Codec.INT.fieldOf("waves").forGetter(w -> w.waves),
        Codec.INT.fieldOf("wave").forGetter(w -> w.wave),
        Codec.LONG.fieldOf("began").forGetter(w -> w.began),
        Codec.LONG.fieldOf("next").forGetter(w -> w.next),
        Codec.FLOAT.fieldOf("strength").forGetter(w -> w.strength),
        UUIDUtil.CODEC.listOf().fieldOf("soldiers").forGetter(w -> new ArrayList<>(w.soldiers)),
        UUIDUtil.CODEC.listOf().fieldOf("heroes").forGetter(w -> new ArrayList<>(w.heroes)),
        Codec.INT.fieldOf("end").forGetter(w -> w.end.ordinal()),
        Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC).optionalFieldOf("seen_at", Map.of()).forGetter(w -> w.seenAt)).apply(i, Warband::new));

    final BlockPos centre;
    private List<BlockPos> way;
    private final boolean forced;
    private final int waves;
    private final long began;
    private int wave;
    /** When the next of them come, or -1 while there are some left. */
    private long next;
    private float strength;
    private final Set<UUID> soldiers = new LinkedHashSet<>(), heroes = new HashSet<>();
    private End end = End.NONE;

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("raid.frostbound.muster"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Map<UUID, BlockPos> seenAt = new HashMap<>();
    private BlockPos fell;
    private int idle, deserted, after, failed;
    private long waveAt;
    private boolean rung;

    Warband(ServerLevel level, BlockPos centre, List<BlockPos> way, boolean forced) {
        this.centre = centre;
        this.way = way;
        this.forced = forced;
        this.waves = 3 + Math.min(2, (Math.max(1, near(level).size()) - 1) / 2);
        this.began = level.getGameTime();
        this.next = began + MUSTER;
    }

    private Warband(BlockPos centre, List<BlockPos> way, boolean forced, int waves, int wave, long began, long next, float strength, List<UUID> soldiers, List<UUID> heroes, int end, Map<UUID, BlockPos> seenAt) {
        this.centre = centre;
        this.way = way;
        this.forced = forced;
        this.waves = waves;
        this.wave = wave;
        this.began = began;
        this.next = next;
        this.strength = strength;
        this.soldiers.addAll(soldiers);
        this.heroes.addAll(heroes);
        for (UUID id : soldiers) this.seenAt.put(id, seenAt.getOrDefault(id, centre));                               // whoever fell in the very moment the server stopped is not waited for all night
        this.end = End.values()[Math.clamp(end, 0, End.values().length - 1)];
    }

    // ------------------------------------------------------------------------------------------------------ for others to ask
    End end() { return end; }
    int wave() { return wave; }
    int waves() { return waves; }
    int left() { return soldiers.size(); }
    BlockPos muster() { return way.getFirst(); }

    boolean musters(UUID id) { return soldiers.contains(id); }

    boolean concerns(BlockPos at) {
        double dx = at.getX() - centre.getX(), dz = at.getZ() - centre.getZ();
        return dx * dx + dz * dz < NEAR * NEAR;
    }

    private List<ServerPlayer> near(ServerLevel level) { return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && concerns(p.blockPosition())); }

    List<LegionMob> soldiers(ServerLevel level) {
        List<LegionMob> here = new ArrayList<>();
        for (UUID id : soldiers) if (level.getEntity(id) instanceof LegionMob m && m.isAlive()) here.add(m);
        return here;
    }

    /** No waiting: for the command and the tests. */
    void hurry(ServerLevel level) { if (next >= 0) next = level.getGameTime(); }

    // ------------------------------------------------------------------------------------------------------ once a second
    /** False when there is nothing left of it. */
    boolean tick(ServerLevel level) {
        long now = level.getGameTime();
        List<ServerPlayer> players = near(level);
        show(players);
        count(level);
        boolean dawn = over(level, now);
        if (end != End.NONE) {
            after += 20;
            if (after > 200) bar.setVisible(false);
            if (end == End.LOST && !dawn && !soldiers.isEmpty() && level.getDifficulty() != Difficulty.PEACEFUL) {        // they stay for the night
                for (LegionMob m : soldiers(level)) m.march(prey(level, m, List.of(), players));
                return true;
            }
            if (!soldiers.isEmpty()) melt(level);
            if (after <= 200) return true;
            bar.removeAllPlayers();
            return false;
        }
        if (dawn || level.getDifficulty() == Difficulty.PEACEFUL) return finish(level, End.GONE);
        if (players.isEmpty()) {
            if ((idle += 20) > 2400) return finish(level, End.GONE);
            return true;
        }
        idle = 0;
        if (wave > 0) for (ServerPlayer p : players) heroes.add(p.getUUID());

        List<LegionMob> here = soldiers(level);
        if (soldiers.isEmpty()) {
            if (wave >= waves) return finish(level, End.HELD);
            if (next < 0) next = now + REST;
            if (now >= next) muster(level, players);
            else {
                bar.setName(Component.translatable(wave == 0 ? "raid.frostbound.muster" : "raid.frostbound.bar", wave, waves));
                bar.setProgress(1 - Math.clamp((next - now) / (float) (wave == 0 ? MUSTER : REST), 0, 1));
            }
            return true;
        }

        float health = 0;
        for (LegionMob m : here) health += m.getHealth();
        bar.setProgress(Math.clamp(health / Math.max(1, strength), 0, 1));
        bar.setName(soldiers.size() <= 3 ? Component.translatable("raid.frostbound.left", wave, waves, soldiers.size()) : Component.translatable("raid.frostbound.bar", wave, waves));

        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(centre).inflate(72, 28, 72), LivingEntity::isAlive);
        if (level.isPositionEntityTicking(centre)) {
            deserted = villagers.isEmpty() ? deserted + 20 : 0;
            if (deserted > 100) return finish(level, End.LOST);
        }
        lead(level, here, villagers, players);
        warn(level, here, villagers, now);
        herald(level, here, players, now);
        return true;
    }

    /** A raid that somebody called with a command does not wait for the night and does not end with it. */
    private boolean over(ServerLevel level, long now) {
        if (forced) return now - began > 24_000;
        if (dev.frostbound.core.FrostboundWorldData.get(level.getServer()).isSantaRescued()) return true;
        long tod = BlizzardManager.timeOfDay(level.getServer());
        return tod >= BlizzardManager.DAWN || tod < BlizzardManager.DUSK;
    }

    /** Those who are gone, as opposed to those who are only asleep in some chunk. */
    private void count(ServerLevel level) {
        for (Iterator<UUID> it = soldiers.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive()) seenAt.put(id, e.blockPosition());
            else if (e != null || seenAt.containsKey(id) && level.isPositionEntityTicking(seenAt.get(id)) && level.areEntitiesLoaded(ChunkPos.pack(seenAt.get(id)))) {
                if (e != null) seenAt.put(id, e.blockPosition());
                fell = seenAt.remove(id);
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------ who comes
    private static final int[] WALKERS = {4, 3, 4, 4, 5}, ARCHERS = {1, 2, 2, 3, 3}, PILLAGERS = {0, 1, 1, 1, 2}, LOBBERS = {0, 1, 2, 2, 2}, BEASTS = {0, 1, 1, 1, 2};

    static List<String> ranks(int wave, int players, Difficulty difficulty) {
        int k = Math.clamp(wave - 1, 0, WALKERS.length - 1), more = Math.max(0, players - 1), hard = difficulty == Difficulty.HARD ? 1 : difficulty == Difficulty.EASY ? -1 : 0;
        List<String> all = new ArrayList<>();
        add(all, "rimehorn", BEASTS[k]);
        add(all, "ice_walker", WALKERS[k] + more + hard);
        add(all, "frost_pillager", PILLAGERS[k] + (PILLAGERS[k] > 0 ? more / 2 : 0));
        add(all, "ice_archer", ARCHERS[k] + more / 2 + Math.max(0, hard));
        add(all, "lobber", LOBBERS[k] + more / 3);
        return all;
    }

    private static void add(List<String> all, String who, int n) { for (int i = 0; i < n; i++) all.add(who); }

    private void muster(ServerLevel level, List<ServerPlayer> players) {
        RandomSource random = level.getRandom();
        if (wave > 0) {                                                                                               // the next ones may come from the other side
            List<BlockPos> other = WarRoute.find(level, centre, 60, random);
            if (other != null) way = other;
        }
        BlockPos from = way.getFirst();
        float yaw = (float) (Mth.atan2(centre.getZ() - from.getZ(), centre.getX() - from.getX()) * Mth.RAD_TO_DEG) - 90;
        strength = 0;
        seenAt.clear();
        for (String who : ranks(wave + 1, players.size(), level.getDifficulty())) {
            for (int t = 0; t < 12; t++) {
                int x = from.getX() + random.nextInt(11) - 5, z = from.getZ() + random.nextInt(11) - 5, y = WarRoute.ground(level, x, z, from.getY());
                if (Math.abs(y - (long) from.getY()) > 3) continue;
                if (!(FrostSpawns.spawn(level, who, new BlockPos(x, y, z), yaw, EntitySpawnReason.EVENT, true, e -> {}) instanceof LegionMob m)) continue;
                m.addTag(TAG);
                soldiers.add(m.getUUID());
                seenAt.put(m.getUUID(), m.blockPosition());
                strength += m.getMaxHealth();
                m.march(way.get(Math.min(2, way.size() - 1)));
                break;
            }
        }
        if (soldiers.isEmpty()) {                                                                                     // no ground to stand on: another time, perhaps
            next = level.getGameTime() + REST;
            if (++failed > 3) finish(level, End.GONE);
            return;
        }
        wave++;
        next = -1;
        waveAt = level.getGameTime();
        rung = false;
        bar.setName(Component.translatable("raid.frostbound.bar", wave, waves));
        bar.setProgress(1);
        for (ServerPlayer p : players) afar(p, MobSounds.FAR_HORN, from, 3.0F, 1.0F);
    }

    // ------------------------------------------------------------------------------------------------------ what they do
    private void lead(ServerLevel level, List<LegionMob> here, List<Villager> villagers, List<ServerPlayer> players) {
        for (LegionMob m : here) {
            if (m.getTarget() != null) continue;
            int at = 0;
            double least = 1e18;
            for (int k = 0; k < way.size(); k++) {
                double d = way.get(k).distSqr(m.blockPosition());
                if (d < least) {
                    least = d;
                    at = k;
                }
            }
            m.march(at < way.size() - 3 ? way.get(at + 2) : prey(level, m, villagers, players));
        }
    }

    /** Somebody in the village, whoever is nearest. */
    private BlockPos prey(ServerLevel level, LegionMob m, List<Villager> villagers, List<ServerPlayer> players) {
        LivingEntity best = null;
        double least = 1e18;
        List<LivingEntity> all = new ArrayList<>(villagers);
        for (ServerPlayer p : players) if (!p.isCreative() && p.blockPosition().closerThan(centre, 64)) all.add(p);
        for (LivingEntity e : all) {
            double d = e.distanceToSqr(m);
            if (d < least) {
                least = d;
                best = e;
            }
        }
        return best == null ? centre : best.blockPosition();
    }

    /** Somebody rings the bell, and everybody who does not carry a bow for it runs indoors. */
    private void warn(ServerLevel level, List<LegionMob> here, List<Villager> villagers, long now) {
        double nearest = 1e9;
        for (LegionMob m : here) nearest = Math.min(nearest, Math.sqrt(m.blockPosition().distSqr(centre)));
        if (nearest > 56) return;
        if (!rung) {
            rung = true;
            ring(level);
        }
        if (now % 100 >= 20) return;
        for (Villager v : villagers) {
            boolean close = here.stream().anyMatch(m -> m.distanceToSqr(v) < 200);
            if (!v.isSleeping() || close) v.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, now);
        }
    }

    private void ring(ServerLevel level) {
        level.getPoiManager().findClosest(t -> t.is(PoiTypeIds.MEETING), centre, 48, PoiManager.Occupancy.ANY).ifPresent(at -> {
            if (level.getBlockState(at).getBlock() instanceof BellBlock bell) bell.attemptToRing(level, at, null);
        });
    }

    /** Drums and cold lights as long as they are on their way, and a glimmer on the last ones, so that nobody has to look for them all night. */
    private void herald(ServerLevel level, List<LegionMob> here, List<ServerPlayer> players, long now) {
        int k = 0;
        Vec3 middle = Vec3.ZERO;
        for (LegionMob m : here) {
            middle = middle.add(m.position());
            if (k++ % 3 == 0 && m.getTarget() == null) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, true, true, m.getX(), m.getY() + m.getBbHeight() + 0.7, m.getZ(), 3, 0.12, 0.1, 0.12, 0.004);
            level.sendParticles(ParticleTypes.CLOUD, true, true, m.getX(), m.getY() + 0.15, m.getZ(), m.getBbWidth() > 1.5F ? 9 : 4, 0.5 + m.getBbWidth() * 0.6, 0.12, 0.5 + m.getBbWidth() * 0.6, 0.012);      // the cold goes with them
            if (here.size() <= 2 && now - waveAt > 1200) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
        }
        if (here.isEmpty()) return;
        BlockPos at = BlockPos.containing(middle.scale(1.0 / here.size()));
        if (now % 160 >= 20 || Math.sqrt(at.distSqr(centre)) < 34) return;
        for (ServerPlayer p : players) afar(p, MobSounds.WAR_DRUMS, at, 1.1F + 0.9F * (float) Math.clamp(1 - Math.sqrt(at.distSqr(p.blockPosition())) / 100, 0, 1), 1.0F);
    }

    /** Like the horn of the pillagers: from the right direction, however far away it is. */
    static void afar(ServerPlayer player, Holder<SoundEvent> what, BlockPos from, float loud, float pitch) {
        double dx = from.getX() + 0.5 - player.getX(), dz = from.getZ() + 0.5 - player.getZ(), d = Math.max(1, Math.sqrt(dx * dx + dz * dz)), near = Math.min(13, d);
        player.connection.send(new ClientboundSoundPacket(what, SoundSource.HOSTILE, player.getX() + dx / d * near, player.getY(), player.getZ() + dz / d * near, loud, pitch, player.getRandom().nextLong()));
    }

    // ------------------------------------------------------------------------------------------------------ how it ends
    private boolean finish(ServerLevel level, End how) {
        end = how;
        after = 0;
        next = -1;
        bar.setProgress(how == End.HELD ? 0 : 1);
        bar.setName(Component.translatable("raid.frostbound." + how.name().toLowerCase(java.util.Locale.ROOT)));
        if (how == End.HELD) {
            for (UUID id : heroes) {                                                                                      // wherever they are by now, and whoever is not there gets it later
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null || !p.isAlive()) LegionRaids.get(level.getServer()).owe(id, waves);
                else if (!p.isSpectator()) honor(p, waves);
            }
            ring(level);
            for (Villager v : level.getEntitiesOfClass(Villager.class, new AABB(centre).inflate(72, 28, 72))) level.broadcastEntityEvent(v, (byte) 14);
            baggage(level);
        } else if (how == End.LOST) {
            for (ServerPlayer p : near(level)) afar(p, MobSounds.FAR_HORN, centre, 3.0F, 0.8F);
        }
        return true;
    }

    /** The thanks of a village that has withstood so many waves. */
    static void honor(ServerPlayer p, int waves) {
        p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, HERO, Math.clamp(waves - 3, 0, 2), false, false, true));
        p.awardStat(Stats.RAID_WIN);
        CriteriaTriggers.RAID_WIN.trigger(p);
        Advances.grant(List.of(p), "village_held");
    }

    /** What they had with them, where the last of them fell. */
    private void baggage(ServerLevel level) {
        BlockPos from = fell == null ? centre : fell;
        for (int t = 0; t < 40; t++) {
            int r = t / 8;
            int x = from.getX() + level.getRandom().nextInt(2 * r + 1) - r, z = from.getZ() + level.getRandom().nextInt(2 * r + 1) - r;
            for (int y = from.getY() + 2; y >= from.getY() - 4; y--) {
                BlockPos at = new BlockPos(x, y, z);
                var there = level.getBlockState(at);
                if (!there.isAir() && !there.is(Blocks.SNOW) || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) continue;
                level.setBlock(at, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, net.minecraft.core.Direction.UP), 3);
                if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity box) box.setLootTable(BAGGAGE, level.getRandom().nextLong());
                level.sendParticles(ParticleTypes.SNOWFLAKE, true, true, x + 0.5, y + 1.1, z + 0.5, 40, 0.4, 0.4, 0.4, 0.04);
                level.playSound(null, at, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1.0F, 0.7F);
                stash = at;
                return;
            }
        }
    }

    /** Where it stands: for the tests. */
    BlockPos stash;

    /** The storm takes them back. */
    private void melt(ServerLevel level) {
        for (LegionMob m : soldiers(level)) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, m.getX(), m.getY(0.5), m.getZ(), 40, m.getBbWidth() * 0.5, m.getBbHeight() * 0.4, m.getBbWidth() * 0.5, 0.06);
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(0.5), m.getZ(), 14, m.getBbWidth() * 0.4, m.getBbHeight() * 0.3, m.getBbWidth() * 0.4, 0.02);
            m.discard();
        }
        soldiers.clear();
    }

    /** At once and without a word. */
    void stop(ServerLevel level) {
        melt(level);
        bar.removeAllPlayers();
    }

    private void show(Collection<ServerPlayer> players) {
        for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!players.contains(p)) bar.removePlayer(p);
        for (ServerPlayer p : players) if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
    }
}

package dev.frostbound.raid;

import dev.frostbound.core.FrostboundCommands;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.survival.BlizzardManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypeIds;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * When the Legion marches on a village. It has to be one where people live, somebody has to have lived with them for a day and a night, it has to be a night with a storm, and even then it happens only now
 * and then. Once Santa is free it never happens again.
 */
public final class LegionRaids extends SavedData {
    /** A village somebody spends time in: how many ticks so far, the day of its last raid, and the hour of the next one or -1. */
    private static final class Haunt {
        private static final Codec<Haunt> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("at").forGetter(h -> h.at), Codec.INT.fieldOf("stayed").forGetter(h -> h.stayed),
            Codec.LONG.fieldOf("last").forGetter(h -> h.last), Codec.LONG.fieldOf("start").forGetter(h -> h.start)).apply(i, Haunt::new));
        private final BlockPos at;
        private int stayed;
        private long last, start, noted;

        private Haunt(BlockPos at, int stayed, long last, long start) {
            this.at = at;
            this.stayed = stayed;
            this.last = last;
            this.start = start;
        }
    }

    private static final Codec<LegionRaids> CODEC = RecordCodecBuilder.create(i -> i.group(
        Haunt.CODEC.listOf().optionalFieldOf("villages", List.of()).forGetter(d -> d.haunts), Warband.CODEC.listOf().optionalFieldOf("warbands", List.of()).forGetter(d -> d.warbands),
        Codec.LONG.optionalFieldOf("rolled", -1L).forGetter(d -> d.rolled),
        Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("owed", Map.of()).forGetter(d -> d.owed)).apply(i, LegionRaids::new));
    private static final SavedDataType<LegionRaids> TYPE = new SavedDataType<>(Frostbound.id("legion_raids"), LegionRaids::new, CODEC);
    /** Between these hours of the night they set out, so that there is time left to fight. */
    private static final long FROM = 13_000, UNTIL = 14_500;
    private static final int NOTE = 200, SAME = 80, MOST = 256;

    private final List<Haunt> haunts = new ArrayList<>();
    private final List<Warband> warbands = new ArrayList<>();
    private long rolled = -1;
    /** Those who were not there when a village they had fought for was saved, and how many waves it was. */
    private final Map<UUID, Integer> owed = new HashMap<>();

    public LegionRaids() {}

    private LegionRaids(List<Haunt> haunts, List<Warband> warbands, long rolled, Map<UUID, Integer> owed) {
        this.haunts.addAll(haunts);
        this.warbands.addAll(warbands);
        this.rolled = rolled;
        this.owed.putAll(owed);
    }

    public static LegionRaids get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    // ------------------------------------------------------------------------------------------------------ the clock
    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.overworld();
        LegionRaids raids = get(server);
        if (server.getTickCount() % NOTE == 0) raids.note(level);
        raids.tonight(level);
        if (!raids.warbands.isEmpty()) {
            raids.warbands.removeIf(w -> !w.tick(level));
            raids.setDirty();
        }
        for (ServerPlayer p : level.players()) {
            boolean under = raids.at(p.blockPosition()) != null;
            if (p.getData(RaidModule.UNDER_RAID) != under) p.setData(RaidModule.UNDER_RAID, under);
        }
    }

    /** Who has been where. */
    private void note(ServerLevel level) {
        long now = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !level.isCloseToVillage(p.blockPosition(), 2)) continue;
            BlockPos centre = village(level, p.blockPosition());
            if (centre == null) continue;
            Haunt h = haunt(centre);
            if (h == null) {
                if (haunts.size() >= MOST) haunts.removeFirst();
                haunts.add(h = new Haunt(centre, 0, -1000, -1));
            }
            if (h.noted == now) continue;                                                                            // five friends in one house do not make five days
            h.noted = now;
            h.stayed = Math.min(h.stayed + NOTE, 1 << 24);
            setDirty();
        }
    }

    private @Nullable Haunt haunt(BlockPos centre) {
        for (Haunt h : haunts) if (Math.abs(h.at.getX() - centre.getX()) < SAME && Math.abs(h.at.getZ() - centre.getZ()) < SAME) return h;
        return null;
    }

    /** The middle of the village somebody is in: the bell with the most people round it, or else the middle of all beds and workshops in use. Null where nobody lives. */
    static @Nullable BlockPos village(ServerLevel level, BlockPos near) {
        PoiManager pois = level.getPoiManager();
        BlockPos centre = null;
        int most = -1;
        for (var r : pois.getInRange(t -> t.is(PoiTypeIds.MEETING), near, 96, PoiManager.Occupancy.ANY).toList()) {      // a lookout has a bell too, but nobody lives under it
            int people = level.getEntitiesOfClass(Villager.class, new AABB(r.getPos()).inflate(28, 14, 28), LivingEntity::isAlive).size();
            if (people < most || people == most && r.getPos().distSqr(near) >= centre.distSqr(near)) continue;
            most = people;
            centre = r.getPos();
        }
        if (centre == null) {
            long x = 0, y = 0, z = 0, n = 0;
            for (var r : pois.getInRange(t -> t.is(PoiTypeTags.VILLAGE), near, 48, PoiManager.Occupancy.IS_OCCUPIED).toList()) {
                x += r.getPos().getX();
                y += r.getPos().getY();
                z += r.getPos().getZ();
                n++;
            }
            if (n < 3) return null;
            centre = new BlockPos((int) (x / n), (int) (y / n), (int) (z / n));
        }
        return level.getEntitiesOfClass(Villager.class, new AABB(centre).inflate(64, 24, 64), LivingEntity::isAlive).size() < 3 ? null : centre;
    }

    /** Once in every night with a storm the dice are cast for every village in which somebody is. */
    private void tonight(ServerLevel level) {
        MinecraftServer server = level.getServer();
        long tod = BlizzardManager.timeOfDay(server), day = FrostboundServerEvents.currentDay(server), now = level.getGameTime();
        var config = FrostboundConfig.SERVER;
        boolean may = config.villageRaids.get() && level.getDifficulty() != Difficulty.PEACEFUL && BlizzardManager.isFierce(server) && LegionSpawns.marching(server);
        if (may && rolled != day && tod >= FROM && tod < UNTIL) {
            rolled = day;
            setDirty();
            RandomSource random = level.getRandom();
            for (Haunt h : haunts) {
                if (h.stayed < config.villageRaidStayDays.get() * 24_000 || day - h.last < config.villageRaidGapDays.get() || random.nextDouble() >= config.villageRaidChance.get() || !visited(level, h.at)) continue;
                h.start = now + random.nextInt(2000);
            }
        }
        for (Haunt h : haunts) {
            if (h.start < 0 || now < h.start) continue;
            h.start = -1;
            setDirty();
            if (may && visited(level, h.at) && begin(level, h.at, false)) h.last = day;
        }
    }

    private static boolean visited(ServerLevel level, BlockPos at) { return !level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.blockPosition().closerThan(at, 72)).isEmpty(); }

    // ------------------------------------------------------------------------------------------------------ the raid
    /** They gather somewhere out there and blow the horn. False if they find no way to the village. */
    boolean begin(ServerLevel level, BlockPos centre, boolean forced) {
        if (at(centre) != null) return false;
        List<BlockPos> way = WarRoute.find(level, centre, 60, level.getRandom());
        if (way == null) way = WarRoute.find(level, centre, 34, level.getRandom());
        if (way == null) return false;
        begin(level, new Warband(level, centre, way, forced));
        return true;
    }

    void begin(ServerLevel level, Warband warband) {
        warbands.add(warband);
        setDirty();
        BlockPos from = warband.muster();
        for (ServerPlayer p : level.players()) {
            if (!warband.concerns(p.blockPosition())) continue;
            Warband.afar(p, MobSounds.FAR_HORN, from, 2.2F, 0.9F);
            int eighth = Math.floorMod(Math.round((float) (Math.atan2(from.getX() - p.getX(), p.getZ() - from.getZ()) / (Math.PI / 4))), 8);
            p.sendOverlayMessage(Component.translatable("raid.frostbound.horn", Component.translatable("raid.frostbound.way." + eighth)));
        }
    }

    /** The raid somebody at this place is in the middle of. */
    public @Nullable Warband at(BlockPos pos) {
        for (Warband w : warbands) if (w.end() == Warband.End.NONE && w.concerns(pos)) return w;
        return null;
    }

    void owe(UUID who, int waves) {
        owed.merge(who, waves, Math::max);
        setDirty();
    }

    /** Somebody comes back to life or to the game. */
    static void back(PlayerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        LegionRaids raids = get(player.level().getServer());
        Integer waves = raids.owed.remove(player.getUUID());
        if (waves == null) return;
        raids.setDirty();
        Warband.honor(player, waves);
    }

    /** Somebody wakes up in a chunk and belongs to a raid that has long been over. */
    static void wake(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !event.getEntity().entityTags().contains(Warband.TAG)) return;
        for (Warband w : get(level.getServer()).warbands) if (w.musters(event.getEntity().getUUID())) return;
        event.setCanceled(true);
    }

    /** Whether ordinary storm creatures should stay away: the stage belongs to the warband. */
    public static boolean near(ServerLevel level, BlockPos pos) { return get(level.getServer()).at(pos) != null; }

    // ------------------------------------------------------------------------------------------------------ for operators
    public static Component start(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos centre = village(level, player.blockPosition());
        if (centre == null) return FrostboundCommands.text("raid.no_village");
        LegionRaids raids = get(level.getServer());
        if (!raids.begin(level, centre, true)) return FrostboundCommands.text("raid.no_way", centre.toShortString());
        Warband w = raids.at(centre);
        return FrostboundCommands.text("raid.start", w == null ? "?" : w.muster().toShortString(), centre.toShortString());
    }

    public static Component hurry(ServerPlayer player) {
        ServerLevel level = player.level();
        Warband w = get(level.getServer()).at(player.blockPosition());
        if (w == null) return FrostboundCommands.text("raid.none");
        w.hurry(level);
        return FrostboundCommands.text("raid.hurry");
    }

    public static Component stop(ServerLevel level) {
        LegionRaids raids = get(level.getServer());
        int n = raids.warbands.size();
        for (Warband w : raids.warbands) w.stop(level);
        raids.warbands.clear();
        raids.setDirty();
        return FrostboundCommands.text("raid.stop", n);
    }

    public static Component info(ServerPlayer player) {
        ServerLevel level = player.level();
        LegionRaids raids = get(level.getServer());
        BlockPos centre = village(level, player.blockPosition());
        Haunt h = centre == null ? null : raids.haunt(centre);
        Warband w = raids.at(player.blockPosition());
        MutableComponent said = centre == null ? FrostboundCommands.text("raid.info.none") : FrostboundCommands.text("raid.info", centre.toShortString(), Double.toString((h == null ? 0 : h.stayed / 240) / 100.0),
            h == null || h.last < 0 ? FrostboundCommands.text("raid.never") : Component.literal(Long.toString(h.last)));
        return w == null ? said : said.append("\n").append(FrostboundCommands.text("raid.info.wave", w.wave(), w.waves(), w.left()));
    }
}

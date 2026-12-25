package dev.frostbound.isle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.network.AuroraLightsPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells every player which aurora lamps burn within a long walk of them, also those whose land is not loaded, and those of islands that nobody has been near yet: where an island will rise is known before it does.
 */
public final class AuroraLights {
    /** How far such a lamp carries, in blocks. */
    static final int CARRIES = 2200;
    private static final int EVERY = 60;
    private static final Map<UUID, AuroraLightsPayload> TOLD = new HashMap<>();
    /** One star for every square of the grid that has been asked about, or none. Good for as long as the world is open. */
    private static final Map<Long, Optional<BlockPos>> FORESEEN = new HashMap<>();
    private static long foreseenFor;
    private static boolean hurry;

    private AuroraLights() {}

    static void hurry() { hurry = true; }

    static void leave(PlayerEvent.PlayerLoggedOutEvent event) { TOLD.remove(event.getEntity().getUUID()); }

    static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!hurry && server.getTickCount() % EVERY != 0) return;
        hurry = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.connection.hasChannel(AuroraLightsPayload.TYPE)) continue;
            var seen = new AuroraLightsPayload(player.level().dimension(), around(player.level(), player.blockPosition()));
            if (!seen.equals(TOLD.put(player.getUUID(), seen))) PacketDistributor.sendToPlayer(player, seen);
        }
    }

    /** Every lamp that burns within reach of that place. */
    static List<BlockPos> around(ServerLevel level, BlockPos from) {
        Kept kept = Kept.get(level);
        Set<BlockPos> found = new HashSet<>();
        for (BlockPos lamp : kept.lit) if (near(lamp, from)) found.add(lamp.above());
        for (BlockPos star : foreseen(level, from)) if (near(star, from) && !kept.known.contains(star.below())) found.add(star);
        var list = new ArrayList<>(found);
        list.sort(null);
        return list;
    }

    private static boolean near(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z < (double) CARRIES * CARRIES;
    }

    private static List<BlockPos> foreseen(ServerLevel level, BlockPos from) {
        if (level != level.getServer().overworld() || !level.structureManager().shouldGenerateStructures()) return List.of();
        var isle = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(IsleModule.STRUCTURE).orElse(null);
        if (isle == null) return List.of();
        List<BlockPos> stars = new ArrayList<>();
        if (foreseenFor != level.getSeed()) {
            FORESEEN.clear();
            foreseenFor = level.getSeed();
        }
        int asked = 0;
        for (var placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(isle)) {
            if (!(placement instanceof RandomSpreadStructurePlacement grid)) continue;
            int cell = grid.spacing() * 16;
            for (int x = Math.floorDiv(from.getX() - CARRIES, cell); x <= Math.floorDiv(from.getX() + CARRIES, cell); x++) for (int z = Math.floorDiv(from.getZ() - CARRIES, cell); z <= Math.floorDiv(from.getZ() + CARRIES, cell); z++) {
                long key = ChunkPos.pack(x, z);
                var star = FORESEEN.get(key);
                if (star == null) {
                    if (asked++ >= 4) {                                                  // a few at a time, the rest in the next tick
                        hurry = true;
                        continue;
                    }
                    ChunkPos chunk = grid.getPotentialStructureChunk(level.getSeed(), x * grid.spacing(), z * grid.spacing());
                    boolean there = level.structureManager().checkStructurePresence(chunk, isle.value(), placement, false) != StructureCheckResult.START_NOT_PRESENT;
                    star = there ? Optional.of(IsleStructure.star(level.getSeed(), chunk, level.getSeaLevel())) : Optional.empty();
                    FORESEEN.put(key, star);
                }
                star.ifPresent(stars::add);
            }
        }
        return stars;
    }

    /** The cradles that hold a star, whoever set it in, and those of the lighthouses that somebody has been to. Saved with the dimension. */
    static final class Kept extends SavedData {
        private static final Codec<Set<BlockPos>> PLACES = BlockPos.CODEC.listOf().xmap(HashSet::new, ArrayList::new);
        private static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(PLACES.optionalFieldOf("lit", Set.of()).forGetter(k -> k.lit), PLACES.optionalFieldOf("known", Set.of()).forGetter(k -> k.known)).apply(i, Kept::new));
        private static final SavedDataType<Kept> TYPE = new SavedDataType<>(Frostbound.id("aurora_lamps"), Kept::new, CODEC);

        final Set<BlockPos> lit, known;

        private Kept() { this(Set.of(), Set.of()); }

        private Kept(Set<BlockPos> lit, Set<BlockPos> known) {
            this.lit = new HashSet<>(lit);
            this.known = new HashSet<>(known);
        }

        static Kept get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

        void note(BlockPos cradle, boolean burns, boolean natural) {
            BlockPos at = cradle.immutable();
            if (burns ? lit.add(at) : lit.remove(at)) setDirty();
            if (natural && known.add(at)) setDirty();
        }
    }
}

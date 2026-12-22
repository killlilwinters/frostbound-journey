package dev.frostbound.realm;

import dev.frostbound.Frostbound;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

public final class NorthStarTargets {
    private static final TagKey<Structure> OUTPOSTS = TagKey.create(Registries.STRUCTURE, Frostbound.id("on_frost_raider_maps"));
    private static final Map<Entity, Search> SEARCHES = new WeakHashMap<>();
    private static BiFunction<ServerLevel, BlockPos, Optional<BlockPos>> locator;

    /** Register a fast server-thread lookup of the tracker index. Do not generate chunks or call /locate here. */
    public static void setOverworldLocator(BiFunction<ServerLevel, BlockPos, Optional<BlockPos>> lookup) {
        locator = lookup;
        SEARCHES.clear();
    }

    static final class Compass extends Item {
        Compass(Properties properties) { super(properties); }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
            if (owner.tickCount % 10 != 0) return;
            Optional<BlockPos> target = Optional.empty();
            if (level.dimension() == RealmModule.REALM) target = Optional.of(CitadelAnchors.FROST_KING_SPAWN);
            if (level.dimension() == Level.OVERWORLD) {
                Search search = SEARCHES.computeIfAbsent(owner, k -> new Search());
                target = search.tick(level, owner.blockPosition());
            }
            var tracker = new LodestoneTracker(target.map(pos -> GlobalPos.of(level.dimension(), pos)), false);
            if (!tracker.equals(stack.get(DataComponents.LODESTONE_TRACKER))) stack.set(DataComponents.LODESTONE_TRACKER, tracker);
        }
    }

    // Bounded fallback for the random-spread map tag. Probe one candidate at a time in distance order.
    // getChunkFuture waits when called on the server thread, but queues nonblocking work from a worker.
    private static final class Search {
        private record Candidate(ChunkPos chunk, BlockPos pos, Structure structure) {}
        private final Deque<Candidate> candidates = new ArrayDeque<>();
        private CompletableFuture<ChunkResult<ChunkAccess>> pending;
        private Optional<BlockPos> result = Optional.empty();
        private long refresh = Long.MIN_VALUE;
        private long nextProbe;

        Optional<BlockPos> tick(ServerLevel level, BlockPos origin) {
            long time = level.getGameTime();
            if (pending != null) {
                if (!pending.isDone()) return result;
                Candidate c = candidates.removeFirst();
                var chunk = pending.isCompletedExceptionally() ? null : pending.getNow(null).orElse(null);
                pending = null;
                if (chunk != null && chunk.getStartForStructure(c.structure) != null) {
                    candidates.clear();
                    result = Optional.of(c.pos);
                    refresh = time + 600;
                } else if (candidates.isEmpty()) result = Optional.empty();
            }
            if (time >= refresh && candidates.isEmpty()) {
                refresh = time + (locator == null ? 600 : 100);
                if (locator != null) result = locator.apply(level, origin);
                else plan(level, origin);
            }
            if (!candidates.isEmpty() && time >= nextProbe) {
                ChunkPos cp = candidates.getFirst().chunk;
                nextProbe = time + 10;
                var source = level.getChunkSource();
                pending = CompletableFuture.completedFuture(cp).thenComposeAsync(p ->
                        source.getChunkFuture(p.x(), p.z(), ChunkStatus.STRUCTURE_STARTS, true));
            }
            return result;
        }

        private void plan(ServerLevel level, BlockPos origin) {
            var tag = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(OUTPOSTS);
            if (tag.isEmpty()) return;
            var state = level.getChunkSource().getGeneratorState();
            var center = ChunkPos.containing(origin);
            List<Candidate> list = new ArrayList<>();
            for (var structure : tag.get()) {
                for (var placement : state.getPlacementsForStructure(structure)) {
                    if (!(placement instanceof RandomSpreadStructurePlacement spread)) continue;
                    for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                            var cp = spread.getPotentialStructureChunk(level.getSeed(), center.x() + x * spread.spacing(),
                                    center.z() + z * spread.spacing());
                            list.add(new Candidate(cp, spread.getLocatePos(cp), structure.value()));
                        }
                    }
                }
            }
            list.sort(Comparator.comparingDouble(c -> c.pos.distSqr(origin)));
            candidates.addAll(list);
        }
    }

    private NorthStarTargets() {}
}

package dev.frostbound.wild.reefs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.realm.CloudRealmChunkGenerator;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.sweet.SweetBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

/**
 * What is missing from a cloud for a while, and what has grown on one for a while. <b>Every block comes back exactly as it was.</b>
 *
 * <p>What is owed to a chunk is written down in that very chunk, and is saved in the same file at the same moment as the hole itself. So there is no moment at which a hole is known to the world and the debt is not: a server
 * that crashes comes up either with both or with neither. No creature has to remember anything, and it does not matter what becomes of it.
 *
 * <p>What a player has placed is written down in the same way, and is never touched, though it be the same kind of cloud. In Santa's realm it is asked besides whether the island has been made with a cloud there at all.
 */
final class Cloud {
    /** Neither observers nor anything else that watches its neighbors is to notice. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** @param was what belongs here
     * @param now what is here instead, for as long as it lasts */
    record Owed(BlockPos at, BlockState was, BlockState now, long due) {
        static final Codec<Owed> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("at").forGetter(Owed::at), BlockState.CODEC.fieldOf("was").forGetter(Owed::was),
            BlockState.CODEC.fieldOf("now").forGetter(Owed::now), Codec.LONG.fieldOf("due").forGetter(Owed::due)).apply(i, Owed::new));

        Owed by(long when) { return new Owed(at, was, now, when); }
    }

    private static final DeferredRegister<AttachmentType<?>> DATA = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    static final Supplier<AttachmentType<List<Owed>>> OWED = DATA.register("cloud_owed", () -> AttachmentType.builder(() -> List.<Owed>of()).serialize(Owed.CODEC.listOf().fieldOf("blocks")).build());
    private static final Supplier<AttachmentType<LongOpenHashSet>> PLACED = DATA.register("cloud_placed", () -> AttachmentType.builder(() -> new LongOpenHashSet())
        .serialize(Codec.LONG.listOf().xmap(LongOpenHashSet::new, set -> List.copyOf(set)).fieldOf("blocks")).build());
    /** Loaded chunks to which something is owed. Only so that not all of them have to be asked. */
    private static final Map<ResourceKey<Level>, LongOpenHashSet> DEBTS = new HashMap<>();

    private Cloud() {}

    static void install(IEventBus modBus, IEventBus bus) {
        DATA.register(modBus);
        bus.addListener(Cloud::placed);
        bus.addListener((ChunkEvent.Load event) -> { if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk && chunk.hasData(OWED)) ServerTasks.schedule(1, () -> loaded(level, chunk)); });
        bus.addListener((ServerTickEvent.Post event) -> { if (event.getServer().getTickCount() % 2 == 0) sweep(event.getServer(), 0); });
        bus.addListener((ServerStoppedEvent event) -> DEBTS.clear());
    }

    // ------------------------------------------------------------------------- what is a cloud
    static boolean isCloud(BlockState state) { return state.is(ModBlocks.CLOUD_BLOCK.get()) || state.is(SweetBlocks.COTTON_CANDY_CLOUD_PINK.get()) || state.is(SweetBlocks.COTTON_CANDY_CLOUD_CYAN.get()); }

    private static void placed(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isCloud(event.getPlacedBlock())) return;
        note(level, event.getPos());
    }

    static void note(ServerLevel level, BlockPos p) {
        LevelChunk chunk = level.getChunkAt(p);
        if (chunk.getData(PLACED).add(p.asLong())) chunk.markUnsaved();
    }

    /** Looks at many blocks of one place without asking about a column twice. */
    static final class Eye {
        private final ServerLevel level;
        private final Long2ObjectOpenHashMap<NoiseColumn> columns = new Long2ObjectOpenHashMap<>();

        Eye(ServerLevel level) { this.level = level; }

        /** Cloud, and nobody has put it there. */
        boolean natural(BlockPos p) {
            if (!level.isLoaded(p) || !isCloud(level.getBlockState(p))) return false;
            LongOpenHashSet placed = level.getChunkAt(p).getExistingDataOrNull(PLACED);
            return (placed == null || !placed.contains(p.asLong())) && grown(p);
        }

        /** Was there anything here when the island was made? What stands higher than its top layer are the heaps on it: they count as long as they are cloud all the way down. */
        private boolean grown(BlockPos p) {
            if (!(level.getChunkSource().getGenerator() instanceof CloudRealmChunkGenerator realm)) return true;
            NoiseColumn column = columns.computeIfAbsent(ChunkPos.pack(p.getX(), p.getZ()), k -> realm.getBaseColumn(p.getX(), p.getZ(), level, level.getChunkSource().randomState()));
            for (int k = 0; k <= 3; k++) {
                if (p.getY() - k < level.getMinY() || !isCloud(level.getBlockState(p.below(k)))) return false;
                if (!column.getBlock(p.getY() - k).isAir()) return true;
            }
            return false;
        }

        /** Nothing stands on it, hangs from it or leans against it, and it is not somebody's work. {@code gone}: what will be missing by then. */
        boolean loose(BlockPos p, java.util.Set<BlockPos> gone) {
            if (!natural(p) || !gone.contains(p.above()) && !level.getBlockState(p.above()).isAir()) return false;
            for (Direction d : Direction.values()) {
                if (d == Direction.UP) continue;
                BlockState beside = level.getBlockState(p.relative(d));
                if (!beside.isAir() && !isCloud(beside) && !beside.is(SweetBlocks.MINT_SUGAR_GRASS.get())) return false;
            }
            return true;
        }
    }

    // ------------------------------------------------------------------------- it goes
    /** It rains away. False if by now something is there that must not be touched, or somebody stands on it whom this is none of their business.
     * @param whom under whose feet it may go, besides players */
    static boolean take(ServerLevel level, BlockPos p, long due, @Nullable Entity whom) {
        BlockState was = level.getBlockState(p);
        if (!isCloud(was) || !level.getBlockState(p.above()).isAir() || find(level, p) != null) return false;
        if (stoodOn(level, new AABB(p).move(0, 0.6, 0), whom)) return false;
        owe(level, new Owed(p.immutable(), was, Blocks.AIR.defaultBlockState(), due));
        level.setBlock(p, Blocks.AIR.defaultBlockState(), QUIETLY);
        return true;
    }

    /** An animal, an elf, an armor stand, a painting: whatever is neither a player nor the one it is about. Things that lie about may fall. */
    static boolean stoodOn(ServerLevel level, AABB above, @Nullable Entity whom) {
        return !level.getEntities((Entity) null, above, e -> e != whom && !(e instanceof Player) && !(e instanceof Thunderray) && !(e instanceof ItemEntity)).isEmpty();
    }

    /** Something grows on it that will be gone again. */
    static boolean grow(ServerLevel level, BlockPos p, BlockState what, long due) {
        if (!level.getBlockState(p).isAir() || !what.canSurvive(level, p) || find(level, p) != null) return false;
        owe(level, new Owed(p.immutable(), Blocks.AIR.defaultBlockState(), what, due));
        level.setBlock(p, what, QUIETLY);
        return true;
    }

    private static void owe(ServerLevel level, Owed one) {
        LevelChunk chunk = level.getChunkAt(one.at);
        List<Owed> all = new ArrayList<>(chunk.getData(OWED));
        all.add(one);
        chunk.setData(OWED, List.copyOf(all));
        DEBTS.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet()).add(chunk.getPos().pack());
    }

    static @Nullable Owed find(ServerLevel level, BlockPos p) {
        List<Owed> all = level.getChunkAt(p).getExistingDataOrNull(OWED);
        if (all != null) for (Owed one : all) if (one.at.equals(p)) return one;
        return null;
    }

    static boolean isHole(ServerLevel level, BlockPos p) {
        Owed one = find(level, p);
        return one != null && one.now.isAir();
    }

    // ------------------------------------------------------------------------- and comes back
    /** Nobody knows any more what it was good for. A moment later, so that whoever stood in the hole when they left is there again. */
    private static void loaded(ServerLevel level, LevelChunk chunk) {
        if (level.getChunkSource().getChunkNow(chunk.getPos().x(), chunk.getPos().z()) != chunk || !chunk.hasData(OWED)) return;
        hurry(level, chunk, level.getGameTime() + 40);
        DEBTS.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet()).add(chunk.getPos().pack());
    }

    private static void hurry(ServerLevel level, LevelChunk chunk, long by) { chunk.setData(OWED, chunk.getData(OWED).stream().map(o -> o.due > by ? o.by(by) : o).toList()); }

    /** The one who has done it is gone. Everything around here that is missing comes back now, one after the other. */
    static void release(ServerLevel level, BlockPos center) {
        long now = level.getGameTime();
        for (int cx = center.getX() - 5 >> 4; cx <= center.getX() + 5 >> 4; cx++) for (int cz = center.getZ() - 5 >> 4; cz <= center.getZ() + 5 >> 4; cz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            List<Owed> all = chunk == null ? null : chunk.getExistingDataOrNull(OWED);
            if (all == null) continue;
            List<Owed> out = new ArrayList<>();
            int k = 0;
            for (Owed one : all) out.add(one.now.isAir() && one.at.closerThan(center, 7) ? one.by(Math.min(one.due, now + 20 + k++)) : one);
            chunk.setData(OWED, List.copyOf(out));
        }
    }

    /** @param ahead how much later than now it is taken to be: for the tests */
    static void sweep(MinecraftServer server, int ahead) {
        for (var world : DEBTS.entrySet()) {
            ServerLevel level = server.getLevel(world.getKey());
            if (level == null) continue;
            for (long at : world.getValue().toLongArray()) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(at), ChunkPos.getZ(at));
                List<Owed> all = chunk == null ? null : chunk.getExistingDataOrNull(OWED);
                if (all == null || all.isEmpty()) {
                    world.getValue().remove(at);                                                                      // unloaded: it will say so when it comes back
                    if (all != null) chunk.removeData(OWED);
                    continue;
                }
                long now = level.getGameTime() + ahead;
                List<Owed> left = all.stream().filter(o -> now < o.due || !settle(level, o)).toList();
                if (left.size() == all.size()) continue;
                if (left.isEmpty()) chunk.removeData(OWED);
                else chunk.setData(OWED, left);
            }
        }
    }

    /** Is there still nothing of anybody's own in its place? Snow and running water come by themselves; a spring does not. */
    static boolean untouched(Owed one, BlockState is) {
        return one.now.isAir() ? is.isAir() || is.is(Blocks.SNOW) || is.getBlock() instanceof LiquidBlock && !is.getFluidState().isSource() : is.is(one.now.getBlock());
    }

    /** True if nothing is owed here any more. */
    private static boolean settle(ServerLevel level, Owed one) {
        if (!untouched(one, level.getBlockState(one.at))) return true;                                                                                  // somebody has put something of their own there: then it is theirs
        if (one.now.isAir() && (crowded(level, one.at) || !lifted(level, one.at))) return false;
        level.setBlock(one.at, one.was, QUIETLY);
        if (one.now.isAir()) {
            level.sendParticles(ParticleTypes.CLOUD, one.at.getX() + 0.5, one.at.getY() + 0.9, one.at.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0.01);
            if (level.getRandom().nextInt(6) == 0) level.playSound(null, one.at, ReefsLife.REGROW.get(), SoundSource.BLOCKS, 0.5F, 0.9F + level.getRandom().nextFloat() * 0.3F);
        }
        return true;
    }

    /** Nobody is walled in, not even in a hole of which only the last block would be left. As long as a player stands down there the steps stay. */
    private static boolean crowded(ServerLevel level, BlockPos p) {
        for (ServerPlayer one : level.players()) {
            if (one.isSpectator() || !one.isAlive() || Math.abs(one.getX() - p.getX() - 0.5) > 6.5 || Math.abs(one.getZ() - p.getZ() - 0.5) > 6.5 || Math.abs(one.getY() - p.getY()) > 5) continue;
            if (one.getBoundingBox().intersects(new AABB(p)) || isHole(level, one.blockPosition())) return true;
        }
        return false;
    }

    /** An animal might stand down there forever. As the cloud grows it takes it up with it. False if somebody is in the way who cannot be lifted. */
    private static boolean lifted(ServerLevel level, BlockPos p) {
        Map<LivingEntity, Double> up = new HashMap<>();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> !(e instanceof Thunderray) && e.isAlive() && !e.isSpectator())) {
            double high = -1;
            for (int k = 1; k <= 4 && high < 0; k++) if (level.noCollision(one, one.getBoundingBox().move(0, p.getY() + k + 0.01 - one.getY(), 0))) high = p.getY() + k;
            if (high < 0 || one instanceof Player || one.isPassenger()) return false;
            up.put(one, high);
        }
        up.forEach((one, high) -> one.teleportTo(one.getX(), high, one.getZ()));
        return true;
    }
}

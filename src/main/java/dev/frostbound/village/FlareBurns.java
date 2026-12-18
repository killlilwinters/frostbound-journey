package dev.frostbound.village;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Burn independently of entity ticking so signals still expire outside simulation distance. */
final class FlareBurns {
    private record Burn(LevelChunk chunk, BlockPos pos, long end, boolean placedLight) {}

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    private static final Supplier<AttachmentType<List<Burn>>> ACTIVE = TYPES.register("burning_flares",
            () -> AttachmentType.<List<Burn>>builder(() -> new ArrayList<>()).build());
    // ChunkEvent.Unload fires AFTER saving. Store just the positions we own alongside the blocks
    // so a server shutdown or unload always turns saved lights into cleanup work on the next load.
    private static final Supplier<AttachmentType<List<BlockPos>>> LIGHTS = TYPES.register("flare_lights",
            () -> AttachmentType.<List<BlockPos>>builder(() -> List.of())
                    .serialize(BlockPos.CODEC.listOf().fieldOf("positions")).build());
    private static final DustParticleOptions RED = new DustParticleOptions(0xFF3120, 3.5F);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(0xFF861D, 2.5F);

    static void init(IEventBus modBus) {
        TYPES.register(modBus);
        NeoForge.EVENT_BUS.addListener(FlareBurns::tick);
        NeoForge.EVENT_BUS.addListener(FlareBurns::onLoad);
        NeoForge.EVENT_BUS.addListener(FlareBurns::onUnload);
    }

    static void ignite(ServerLevel level, BlockPos landing) {
        long end = level.getGameTime() + 60 * 20;
        for (BlockPos candidate : BlockPos.withinManhattan(landing, 1)) {
            if (!level.isInWorldBounds(candidate) || !level.getWorldBorder().isWithinBounds(candidate)) continue;
            LevelChunk chunk = loadedChunk(level, ChunkPos.containing(candidate));
            if (chunk == null || !chunk.getBlockState(candidate).isAir()) continue;
            BlockPos pos = candidate.immutable();
            if (!level.setBlock(pos, Blocks.LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) continue;
            List<BlockPos> lights = new ArrayList<>(chunk.getData(LIGHTS));
            lights.add(pos);
            chunk.setData(LIGHTS, lights);
            level.getData(ACTIVE).add(new Burn(chunk, pos, end, true));
            return;
        }
        // A submerged or encased flare still signals, without replacing fluids or solid terrain.
        LevelChunk chunk = loadedChunk(level, ChunkPos.containing(landing));
        if (chunk != null) level.getData(ACTIVE).add(new Burn(chunk, landing, end, false));
    }

    private static LevelChunk loadedChunk(ServerLevel level, ChunkPos pos) {
        return level.getChunkSource().getChunkNow(pos.x(), pos.z());
    }

    private static void onLoad(ChunkEvent.Load event) {
        LevelChunk chunk = event.getChunk();
        if (event.getLevel() instanceof ServerLevel level && chunk.hasData(LIGHTS)) {
            // The chunk isn't FULL during the event. Defer block updates until it is accessible.
            for (BlockPos pos : chunk.getData(LIGHTS)) {
                level.getData(ACTIVE).add(new Burn(chunk, pos, 0, true));
            }
        }
    }

    private static void onUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        LevelChunk chunk = event.getChunk();
        if (level.hasData(ACTIVE)) level.getData(ACTIVE).removeIf(burn -> burn.chunk == chunk);
        // Work on the outgoing chunk directly. A Level lookup here could load it again.
        // The already-saved copy retains LIGHTS and is handled separately by onLoad.
        if (chunk.hasData(LIGHTS)) {
            for (BlockPos pos : chunk.getData(LIGHTS)) {
                var state = chunk.getBlockState(pos);
                if (state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == 15) {
                    chunk.setBlockState(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
                }
            }
            chunk.removeData(LIGHTS);
        }
    }

    private static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.hasData(ACTIVE)) return;
        long now = level.getGameTime();
        var burns = level.getData(ACTIVE).iterator();
        while (burns.hasNext()) {
            Burn burn = burns.next();
            if (loadedChunk(level, burn.chunk.getPos()) != burn.chunk) continue;
            if (now >= burn.end) {
                if (burn.placedLight) removeLight(level, burn.chunk, burn.pos);
                burns.remove();
            } else if ((burn.end - now) % 4 == 0) {
                signal(level, burn.pos, now);
            }
        }
    }

    private static void removeLight(ServerLevel level, LevelChunk chunk, BlockPos pos) {
        var state = chunk.getBlockState(pos);
        if (state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == 15) {
            level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        List<BlockPos> lights = new ArrayList<>(chunk.getData(LIGHTS));
        lights.remove(pos);
        if (lights.isEmpty()) chunk.removeData(LIGHTS);
        else chunk.setData(LIGHTS, lights);
    }

    private static void signal(ServerLevel level, BlockPos pos, long now) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.25, z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, false, x, y, z, 2, 0.1, 0.1, 0.1, 0.01);
        level.sendParticles(ParticleTypes.FIREWORK, true, false, x, y, z, 6, 0.12, 0.45, 0.12, 0.08);
        level.sendParticles((now / 4) % 2 == 0 ? RED : ORANGE, true, false,
                x, y + 6, z, 26, 0.24, 3.6, 0.24, 0.02);
    }

    private FlareBurns() {}
}

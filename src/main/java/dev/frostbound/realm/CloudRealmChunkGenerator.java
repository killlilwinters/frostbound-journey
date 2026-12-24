package dev.frostbound.realm;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.registry.ModBlocks;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class CloudRealmChunkGenerator extends ChunkGenerator {
    public static final MapCodec<CloudRealmChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome), Biome.CODEC.optionalFieldOf("reefs").forGetter(g -> g.reefs)
    ).apply(b, CloudRealmChunkGenerator::new));
    private final Holder<Biome> biome;
    private final Optional<Holder<Biome>> reefs;

    public CloudRealmChunkGenerator(Holder<Biome> biome, Optional<Holder<Biome>> reefs) {
        super(new RealmBiomes(biome, reefs));
        this.biome = biome;
        this.reefs = reefs;
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getGenDepth() { return 256; }
    @Override public int getSeaLevel() { return 0; }
    @Override public int getMinY() { return 0; }
    @Override public void spawnOriginalMobs(WorldGenRegion region) {}
    @Override public void addDebugScreenInfo(BiConsumer<String, String> sink, RandomState state, BlockPos pos, SamplerContext context) {}

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState state,
            StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
        ChunkPos cp = chunk.getPos();
        long seed = state.seed();
        SimplexNoise noise = new SimplexNoise(RandomSource.create(seed));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        var cloud = ModBlocks.CLOUD_BLOCK.get().defaultBlockState();
        for (var island : Archipelago.near(seed, cp.getMiddleBlockX(), cp.getMiddleBlockZ())) {
            if (island.kind() != null) continue;        // draws its own cloud
            int extent = island.central() ? SantaCitadel.SHORE + 28 : island.radius() + 3;
            for (int x = Math.max(cp.getMinBlockX(), island.x() - extent); x <= Math.min(cp.getMaxBlockX(), island.x() + extent); x++) {
                for (int z = Math.max(cp.getMinBlockZ(), island.z() - extent); z <= Math.min(cp.getMaxBlockZ(), island.z() + extent); z++) {
                    int bottom = island.bottom(x, z, noise);
                    if (bottom > island.top()) continue;
                    for (int y = bottom; y <= island.top(); y++) chunk.setBlockState(cursor.set(x, y, z), cloud);
                    if ((Archipelago.hash(seed, x, z) & 255) == 0) {
                        chunk.setBlockState(cursor.set(x, bottom - 1, z), Blocks.IRON_CHAIN.defaultBlockState());
                        chunk.setBlockState(cursor.set(x, bottom - 2, z), ModBlocks.STAR_LANTERN.get().defaultBlockState()
                                .setValue(LanternBlock.HANGING, true));
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState state) {
        NoiseColumn column = new NoiseColumn(getMinY(), getGenDepth());
        SimplexNoise noise = new SimplexNoise(RandomSource.create(state.seed()));
        for (var island : Archipelago.near(state.seed(), x, z)) {
            if (island.kind() == null) for (int y = island.bottom(x, z, noise); y <= island.top(); y++) column.setSolid(y);
            else if (Math.hypot(x - island.x(), z - island.z()) < island.radius()) {
                var at = new BlockPos.MutableBlockPos(x, 0, z);
                var drawing = Archipelago.draw(state.seed(), island);
                for (int y = island.top() - 30; y <= island.top(); y++) if (drawing.at(at.setY(y)) != null) column.setSolid(y);
            }
        }
        return column;
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkPos cp = chunk.getPos();
        BoundingBox clip = new BoundingBox(cp.getMinBlockX(), 0, cp.getMinBlockZ(), cp.getMaxBlockX(), 255, cp.getMaxBlockZ());
        long seed = level.getSeed();
        var random = RandomSource.create(Archipelago.hash(seed, cp.x(), cp.z()));
        for (var island : Archipelago.near(seed, cp.getMiddleBlockX(), cp.getMiddleBlockZ()))
            if (island.kind() != null) Archipelago.draw(seed, island).place(level, clip, random);
        int ix = Math.floorDiv(cp.getMiddleBlockX() + 32, Archipelago.STEP), iz = Math.floorDiv(cp.getMiddleBlockZ() + 32, Archipelago.STEP);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            for (var bridge : Archipelago.links(seed, ix + dx, iz + dz)) Archipelago.draw(seed, bridge).place(level, clip, random);
        if (CitadelSite.near(clip)) for (var part : CitadelSite.parts()) part.place(level, clip, random);
        for (var part : WorksSite.near(clip)) part.place(level, clip, random);
    }
}

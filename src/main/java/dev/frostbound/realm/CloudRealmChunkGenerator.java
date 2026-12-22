package dev.frostbound.realm;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class CloudRealmChunkGenerator extends ChunkGenerator {
    public static final MapCodec<CloudRealmChunkGenerator> CODEC = Biome.CODEC.fieldOf("biome")
            .xmap(CloudRealmChunkGenerator::new, g -> g.biome);
    private final Holder<Biome> biome;

    public CloudRealmChunkGenerator(Holder<Biome> biome) {
        super(new FixedBiomeSource(biome));
        this.biome = biome;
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
            int extent = island.central() ? 72 : island.radius() + 3;
            for (int x = Math.max(cp.getMinBlockX(), island.x() - extent); x <= Math.min(cp.getMaxBlockX(), island.x() + extent); x++) {
                for (int z = Math.max(cp.getMinBlockZ(), island.z() - extent); z <= Math.min(cp.getMaxBlockZ(), island.z() + extent); z++) {
                    int bottom = island.bottom(x, z, noise);
                    if (bottom > island.top()) continue;
                    for (int y = bottom; y <= island.top(); y++) chunk.setBlockState(cursor.set(x, y, z), cloud);
                    long hash = Archipelago.hash(seed, x, z);
                    if ((hash & 255) == 0) {
                        chunk.setBlockState(cursor.set(x, bottom - 1, z), Blocks.IRON_CHAIN.defaultBlockState());
                        chunk.setBlockState(cursor.set(x, bottom - 2, z), ModBlocks.STAR_LANTERN.get().defaultBlockState()
                                .setValue(LanternBlock.HANGING, true));
                    }
                    int dx = x - island.x(), dz = z - island.z();
                    if (island.central() || island.approach() || Math.abs(dx) <= 3 || Math.abs(dz) <= 3) continue;
                    if (dx == 8 && dz == 7 && !island.satellite()) {
                        chunk.setBlockState(cursor.set(x, island.top() + 1, z), RealmModule.CRATE.get().defaultBlockState());
                    } else if ((hash & 7) != 0) {
                        chunk.setBlockState(cursor.set(x, island.top() + 1, z), (hash & 31) == 3
                                ? RealmModule.TUFT.get().defaultBlockState() : Blocks.SNOW.defaultBlockState());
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
        for (var i : Archipelago.near(state.seed(), x, z))
            for (int y = i.bottom(x, z, noise); y <= i.top(); y++) column.setSolid(y);
        return column;
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkPos cp = chunk.getPos();
        BoundingBox clip = new BoundingBox(cp.getMinBlockX(), 0, cp.getMinBlockZ(), cp.getMaxBlockX(), 255, cp.getMaxBlockZ());
        long seed = level.getSeed();
        var manager = level.getLevel().getServer().getStructureTemplateManager();
        Archipelago.Placement place = (name, pos, rotation) -> {
            boolean citadel = name.startsWith("citadel_");
            if (!citadel && !clip.intersects(pos.getX() - 17, pos.getZ() - 17, pos.getX() + 17, pos.getZ() + 17)) return;
            var id = Frostbound.id((citadel ? "citadel/" : "cloud_realm/") + name);
            var piece = new RealmPiece(manager, id, pos, rotation);
            if (piece.getBoundingBox().intersects(clip)) {
                var random = RandomSource.create(Archipelago.hash(seed, pos.getX(), pos.getZ()) ^ cp.pack());
                piece.postProcess(level, structures, this, random, clip, cp, pos);
            }
        };
        for (var island : Archipelago.near(seed, cp.getMiddleBlockX(), cp.getMiddleBlockZ())) {
            Archipelago.landmarks(island, place);
            for (var bridge : Archipelago.links(seed, island)) bridge.pieces(place);
        }
        if (clip.intersects(-47, -56, 48, 55))
            CitadelAnchors.PIECES.forEach((name, pos) -> place.place(name, pos, Rotation.NONE));
    }
}

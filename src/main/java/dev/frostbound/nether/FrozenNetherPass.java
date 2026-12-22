package dev.frostbound.nether;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The last decoration step of every Nether chunk (spec section 11, "NetherStructureFrostPass"). It leaves the shape of
 * caverns, fortresses and bastions alone and only weathers what is exposed: packed ice bites into cavern walls, snow
 * drifts along ledges, icicles hang under arches, lava shores cool to basalt, and warm lights turn cold.
 */
public record FrozenNetherPass() implements Feature {
    public static final MapCodec<FrozenNetherPass> CODEC = MapCodec.unit(new FrozenNetherPass());
    /** Natural ground that frosts over in broad drifts and veins. */
    public static final TagKey<Block> CAVERN = TagKey.create(Registries.BLOCK, Frostbound.id("frosts_over"));
    /** Masonry of fortresses and bastions: a sparse dusting only. */
    public static final TagKey<Block> MASONRY = TagKey.create(Registries.BLOCK, Frostbound.id("frost_dusted_masonry"));

    private static final int TOP = 122;
    private static final int LAVA_SEA = 31;
    private static final int EAST_AIR = 1, WEST_AIR = 2, SOUTH_AIR = 4, NORTH_AIR = 8, AIR = 15, LAVA = 16;
    private static volatile Noise noise;

    private record Noise(long seed, SimplexNoise ice, SimplexNoise snow) {
        static Noise of(long seed) {
            Noise cached = noise;
            if (cached == null || cached.seed != seed) {
                RandomSource random = new LegacyRandomSource(seed ^ 0x1CEB1A2EL);
                noise = cached = new Noise(seed, new SimplexNoise(random), new SimplexNoise(random));
            }
            return cached;
        }
    }

    @Override
    public MapCodec<FrozenNetherPass> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Noise frost = Noise.of(level.getSeed());
        boolean crust = FrostboundConfig.SERVER.freezeSurfaceLavaSeas.get();
        int minX = origin.getX() & ~15, minZ = origin.getZ() & ~15;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(), next = new BlockPos.MutableBlockPos();
        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                BlockState above = level.getBlockState(at.set(x, TOP + 1, z));
                for (int y = TOP; y > level.getMinY() + 4; y--) {
                    BlockState state = level.getBlockState(at.set(x, y, z));
                    if (!state.isAir()) weather(level, random, frost, at, next, state, above, crust);
                    above = state;
                }
            }
        }
        return true;
    }

    private static void weather(WorldGenLevel level, RandomSource random, Noise frost, BlockPos.MutableBlockPos at, BlockPos.MutableBlockPos next,
                                BlockState state, BlockState above, boolean crust) {
        int x = at.getX(), y = at.getY(), z = at.getZ();
        if (state.getFluidState().is(FluidTags.LAVA)) {
            if (crust && y == LAVA_SEA && above.isAir() && state.getFluidState().isSource()) freezeOver(level, random, frost, at);
            return;
        }
        boolean cavern = state.is(CAVERN), masonry = !cavern && state.is(MASONRY);
        if (!cavern && !masonry) {
            chill(level, random, at, next, state);
            return;
        }
        boolean floor = above.isAir();
        boolean ceiling = level.getBlockState(next.set(x, y - 1, z)).isAir();
        int sides = sides(level, next, x, y, z);
        if (!floor && !ceiling && sides == 0) return;

        if (cavern && (sides & LAVA) != 0) {                                    // a chilled, dark shore
            if (random.nextInt(4) != 0) level.setBlock(at, (random.nextInt(3) == 0 ? Blocks.SMOOTH_BASALT : Blocks.BASALT).defaultBlockState(), 2);
            return;
        }
        double vein = frost.ice.get(x * 0.085, y * 0.12, z * 0.085);
        if (vein > (cavern ? floor ? 0.66 : 0.52 : floor ? 0.74 : 0.86)) {
            level.setBlock(at, (cavern && vein > 0.8 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState(), 2);
        } else if (masonry && !floor && (sides & AIR) != 0 && state.is(Blocks.NETHER_BRICKS) && random.nextInt(190) == 0) {
            level.setBlock(at, Blocks.GLOWSTONE.defaultBlockState(), 2);
        }

        if (ceiling) {
            double cluster = frost.snow.get(x * 0.13, z * 0.13);
            float chance = masonry ? 0.13F : cluster > 0.25 ? 0.15F : 0.012F;
            if (random.nextFloat() < chance) hang(level, random, next, x, y - 1, z, masonry ? 3 : 4);
        }
        if (floor) {
            double drift = cavern ? frost.snow.get(x * 0.07, y * 0.11, z * 0.07) : frost.snow.get(x * 0.24, y * 0.24, z * 0.24);
            if (drift < (masonry ? 0.3 : 0.05) || masonry && random.nextInt(5) == 0) return;
            BlockState snow = Blocks.SNOW.defaultBlockState();
            next.set(x, y + 1, z);
            if (!snow.canSurvive(level, next)) return;
            int layers = masonry ? 1 + random.nextInt(2) : drift > 0.6 ? 2 + random.nextInt(3) : drift > 0.3 ? 1 + random.nextInt(2) : 1;
            level.setBlock(next, snow.setValue(SnowLayerBlock.LAYERS, layers), 2);
        }
    }

    /** Which of the four neighbours are air, plus {@link #LAVA} if any of them is lava. */
    private static int sides(WorldGenLevel level, BlockPos.MutableBlockPos next, int x, int y, int z) {
        int open = 0;
        for (int i = 0; i < 4; i++) {
            BlockState side = level.getBlockState(next.set(x + (i == 0 ? 1 : i == 1 ? -1 : 0), y, z + (i == 2 ? 1 : i == 3 ? -1 : 0)));
            if (side.isAir()) open |= 1 << i;
            else if (side.getFluidState().is(FluidTags.LAVA)) open |= LAVA;
        }
        return open;
    }

    private static void hang(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos next, int x, int top, int z, int longest) {
        int length = 1;
        while (length < longest && random.nextFloat() < 0.5F) length++;
        for (int i = 0; i < length + 2; i++) {
            if (!level.getBlockState(next.set(x, top - i, z)).isAir()) return;   // leave headroom
        }
        BlockState icicle = NetherModule.EVERFROST_ICICLE.get().defaultBlockState();
        for (int i = 0; i < length; i++) {
            level.setBlock(next.set(x, top - i, z), EverfrostIcicleBlock.segment(icicle, Direction.DOWN, i, length), 2);
        }
    }

    /** Swaps warm fittings for cold ones and hands the fortress spawners to the Ice Blazes. */
    private static void chill(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos at, BlockPos.MutableBlockPos next, BlockState state) {
        if (state.is(Blocks.LANTERN)) level.setBlock(at, Blocks.SOUL_LANTERN.withPropertiesOf(state), 2);
        else if (state.is(Blocks.TORCH)) level.setBlock(at, Blocks.SOUL_TORCH.defaultBlockState(), 2);
        else if (state.is(Blocks.WALL_TORCH)) level.setBlock(at, Blocks.SOUL_WALL_TORCH.withPropertiesOf(state), 2);
        else if (state.is(Blocks.FIRE)) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            if (level.getBlockState(next.set(at).move(Direction.DOWN)).is(MASONRY)) level.setBlock(next, Blocks.GLOWSTONE.defaultBlockState(), 2);
        } else if (state.is(Blocks.SPAWNER) && level.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) {
            NetherMobs.freezeSpawner(spawner, level.registryAccess());
        }
    }

    /** The optional {@code freezeSurfaceLavaSeas} crust: plates of obsidian and ice with molten cracks between them. */
    private static void freezeOver(WorldGenLevel level, RandomSource random, Noise frost, BlockPos at) {
        double plate = frost.ice.get(at.getX() * 0.16, at.getZ() * 0.16);
        if (Math.abs(plate) < 0.09) return;                                      // a crack
        BlockState skin = plate > 0.35 ? Blocks.PACKED_ICE.defaultBlockState()
            : (random.nextInt(9) == 0 ? Blocks.CRYING_OBSIDIAN : random.nextInt(4) == 0 ? Blocks.BLACKSTONE : Blocks.OBSIDIAN).defaultBlockState();
        level.setBlock(at, skin, 2);
    }
}

package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A colossal weathered wooden alphabet block half-buried in the drifts. Every visible face carries a big pixel
 * letter (A-D) painted in a contrasting colour; some are hollow with a cache inside.
 */
public record GiantToyBlockFeature() implements Feature {
    public static final GiantToyBlockFeature INSTANCE = new GiantToyBlockFeature();
    public static final MapCodec<GiantToyBlockFeature> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/toybox"));

    private static final int S = 5;
    private static final String[][] FONT = {
        {".###.", "#...#", "#####", "#...#", "#...#"},
        {"####.", "#...#", "####.", "#...#", "####."},
        {".####", "#....", "#....", "#....", ".####"},
        {"####.", "#...#", "#...#", "#...#", "####."},
    };

    @Override
    public MapCodec<GiantToyBlockFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        List<BlockState> bodies = List.of(ModBlocks.RED_TOY_PLANKS.get().defaultBlockState(), ModBlocks.BLUE_TOY_PLANKS.get().defaultBlockState(),
            ModBlocks.YELLOW_TOY_PLANKS.get().defaultBlockState());
        BlockState body = bodies.get(random.nextInt(bodies.size()));
        BlockState paint = ModBlocks.CREAM_TOY_PLANKS.get().defaultBlockState();
        int sink = 1 + random.nextInt(2);
        BlockPos min = ground.offset(-2, 1 - sink, -2);
        int maxX = min.getX() + S - 1, maxY = min.getY() + S - 1, maxZ = min.getZ() + S - 1;
        boolean hollow = random.nextInt(3) == 0;
        int letterN = random.nextInt(4), letterS = random.nextInt(4), letterE = random.nextInt(4), letterW = random.nextInt(4), letterT = random.nextInt(4);
        for (int x = min.getX(); x <= maxX; x++) {
            for (int y = min.getY(); y <= maxY; y++) {
                for (int z = min.getZ(); z <= maxZ; z++) {
                    boolean shell = x == min.getX() || x == maxX || y == min.getY() || y == maxY || z == min.getZ() || z == maxZ;
                    BlockPos p = new BlockPos(x, y, z);
                    if (!shell) {
                        FeatureUtil.setForce(level, p, hollow ? Blocks.AIR.defaultBlockState() : body);
                        continue;
                    }
                    int row = maxY - y;
                    boolean lit = false;
                    if (z == min.getZ()) lit |= pixel(letterN, row, maxX - x);
                    if (z == maxZ) lit |= pixel(letterS, row, x - min.getX());
                    if (x == maxX) lit |= pixel(letterE, row, maxZ - z);
                    if (x == min.getX()) lit |= pixel(letterW, row, z - min.getZ());
                    if (y == maxY) lit |= pixel(letterT, z - min.getZ(), x - min.getX());
                    boolean edge = (x == min.getX() || x == maxX) && (z == min.getZ() || z == maxZ);
                    FeatureUtil.setForce(level, p, lit && !edge ? paint : body);
                }
            }
        }
        if (hollow) {
            BlockPos chest = new BlockPos(min.getX() + 2, min.getY() + 1, min.getZ() + 2);
            FeatureUtil.setForce(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.from2DDataValue(random.nextInt(4))));
            FeatureUtil.stockContainer(level, chest, LOOT, random);
        }
        // Snowdrift heaped against one side, dusting on top.
        Direction drift = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int a = -2; a <= 2; a++) {
            for (int k = 1; k <= 2; k++) {
                BlockPos side = ground.relative(drift, 2 + k).relative(drift.getClockWise(), a);
                int gy = FeatureUtil.groundY(level, side.getX(), side.getZ());
                if (gy == Integer.MIN_VALUE) continue;
                for (int y = gy + 1; y <= gy + (3 - k); y++) FeatureUtil.setIfOpen(level, side.atY(y), Blocks.SNOW_BLOCK.defaultBlockState());
            }
        }
        FeatureUtil.snowOver(level, min, new BlockPos(maxX, maxY + 1, maxZ), random, 0.7f);
        return true;
    }

    private static boolean pixel(int letter, int row, int col) {
        if (row < 0 || row >= S || col < 0 || col >= S) return false;
        return FONT[letter][row].charAt(col) == '#';
    }
}

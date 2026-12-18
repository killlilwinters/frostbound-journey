package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A giant hollow Christmas-tree ornament half-sunk into the snow: a stained-crystal sphere with a glittering
 * equatorial band, a metallic cap and hanging loop, and a crystal-lined hollow guarding a treasure chest.
 */
public record OrnamentBaubleFeature(IntProvider radius) implements Feature {
    public static final MapCodec<OrnamentBaubleFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.util.valueproviders.IntProviders.codec(3, 8).fieldOf("radius").forGetter(OrnamentBaubleFeature::radius)
    ).apply(i, OrnamentBaubleFeature::new));

    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/ornament_bauble"));

    @Override
    public MapCodec<OrnamentBaubleFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int r = radius.sample(random);
        List<Block> shells = List.of(ModBlocks.RED_ORNAMENT_GLASS.get(), ModBlocks.GREEN_ORNAMENT_GLASS.get(),
            ModBlocks.BLUE_ORNAMENT_GLASS.get(), ModBlocks.GOLD_ORNAMENT_GLASS.get());
        int colour = random.nextInt(shells.size());
        BlockState shell = shells.get(colour).defaultBlockState();
        BlockState band = (colour == 3 ? ModBlocks.WHITE_CANDY_BLOCK.get() : ModBlocks.GOLD_ORNAMENT_GLASS.get()).defaultBlockState();
        BlockState cap = ModBlocks.ORNAMENT_CAP.get().defaultBlockState();
        List<Block> clusters = List.of(ModBlocks.RUBY_CRYSTAL_CLUSTER.get(), ModBlocks.EMERALD_CRYSTAL_CLUSTER.get(),
            ModBlocks.ICE_CRYSTAL_CLUSTER.get(), ModBlocks.GOLD_CRYSTAL_CLUSTER.get());
        BlockPos c = ground.above(r - 2 - random.nextInt(2));
        boolean striped = random.nextInt(3) == 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d > r + 0.5) continue;
                    BlockPos p = c.offset(dx, dy, dz);
                    if (d > r - 0.5) {
                        boolean onBand = dy == 0 || (striped && Math.abs(dy) == r / 2);
                        FeatureUtil.setForce(level, p, onBand ? band : shell);
                    } else {
                        FeatureUtil.setForce(level, p, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Crystal clusters sprouting from the inner floor.
        for (int dx = -r + 1; dx <= r - 1; dx++) {
            for (int dz = -r + 1; dz <= r - 1; dz++) {
                for (int dy = -r + 1; dy <= 0; dy++) {
                    BlockPos p = c.offset(dx, dy, dz);
                    if (level.getBlockState(p).isAir() && !level.getBlockState(p.below()).isAir()) {
                        if (random.nextInt(4) == 0) {
                            FeatureUtil.set(level, p, clusters.get(random.nextInt(clusters.size())).defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, Direction.UP));
                        }
                        break;
                    }
                }
            }
        }
        // Treasure on the floor.
        BlockPos chest = c.offset(0, -r + 1, 0);
        FeatureUtil.setForce(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.from2DDataValue(random.nextInt(4))));
        FeatureUtil.stockContainer(level, chest, LOOT, random);
        // Metallic cap and hanging loop.
        int capR = r >= 5 ? 2 : 1;
        for (int dx = -capR; dx <= capR; dx++) {
            for (int dz = -capR; dz <= capR; dz++) {
                if (dx * dx + dz * dz > capR * capR + 1) continue;
                for (int dy = r - 1; dy <= r + 1; dy++) FeatureUtil.setForce(level, c.offset(dx, dy, dz), cap);
            }
        }
        boolean loopX = random.nextBoolean();
        int[][] loop = {{-1, 2}, {-1, 3}, {0, 4}, {1, 3}, {1, 2}};
        for (int[] l : loop) {
            BlockPos p = loopX ? c.offset(l[0], r + l[1], 0) : c.offset(0, r + l[1], l[0]);
            FeatureUtil.setIfOpen(level, p, cap);
        }
        return true;
    }
}

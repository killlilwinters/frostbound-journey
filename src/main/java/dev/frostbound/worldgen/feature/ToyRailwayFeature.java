package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Frozen miniature railway: weathered tracks across the valley floor running into a boarded, icicle-framed
 * hillside tunnel that hides an abandoned toy-delivery minecart.
 */
public record ToyRailwayFeature() implements Feature {
    public static final ToyRailwayFeature INSTANCE = new ToyRailwayFeature();
    public static final MapCodec<ToyRailwayFeature> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/toy_delivery"));

    @Override
    public MapCodec<ToyRailwayFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos start = FeatureUtil.ground(level, origin);
        if (start == null) return false;
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
            dir.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
        int y = start.getY();
        int laid = 0;
        BlockPos last = start;
        for (int i = 0; i < 14; i++) {
            BlockPos col = start.relative(dir, i - 7);
            int g = FeatureUtil.groundY(level, col.getX(), col.getZ());
            if (g == Integer.MIN_VALUE) break;
            if (g > y + 2 && laid >= 4) {
                tunnel(level, random, col.atY(y + 1), dir, rail);
                return true;
            }
            if (g != y) {
                if (laid >= 4) break;
                y = g;
            }
            BlockPos at = col.atY(y + 1);
            FeatureUtil.setForce(level, at, rail);
            FeatureUtil.setForce(level, at.above(), Blocks.AIR.defaultBlockState());
            if (random.nextInt(6) == 0) {
                BlockPos side = at.relative(dir.getClockWise(), random.nextBoolean() ? 1 : -1);
                FeatureUtil.setIfOpen(level, side, Blocks.SNOW.defaultBlockState());
            }
            last = at;
            laid++;
        }
        return laid > 0;
    }

    private void tunnel(WorldGenLevel level, RandomSource random, BlockPos mouth, Direction dir, BlockState rail) {
        Direction side = dir.getClockWise();
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        BlockState lintel = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis());
        for (int depth = 0; depth < 6; depth++) {
            BlockPos c = mouth.relative(dir, depth);
            for (int w = -1; w <= 1; w++) {
                for (int h = 0; h <= 2; h++) FeatureUtil.setForce(level, c.relative(side, w).above(h), Blocks.AIR.defaultBlockState());
                FeatureUtil.setForce(level, c.relative(side, w).below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            FeatureUtil.setForce(level, c, rail);
            if (depth % 3 == 0) {
                FeatureUtil.setForce(level, c.relative(side, -2), post);
                FeatureUtil.setForce(level, c.relative(side, -2).above(), post);
                FeatureUtil.setForce(level, c.relative(side, -2).above(2), post);
                FeatureUtil.setForce(level, c.relative(side, 2), post);
                FeatureUtil.setForce(level, c.relative(side, 2).above(), post);
                FeatureUtil.setForce(level, c.relative(side, 2).above(2), post);
                for (int w = -2; w <= 2; w++) FeatureUtil.setForce(level, c.relative(side, w).above(3), lintel);
            }
        }
        // Icicles fringing the entrance lintel and a couple of boards hammered across.
        for (int w = -1; w <= 1; w++) {
            if (random.nextBoolean()) FeatureUtil.hangIcicle(level, mouth.relative(side, w).above(2), 1);
        }
        FeatureUtil.setForce(level, mouth.relative(side, 1).above(1), Blocks.SPRUCE_PLANKS.defaultBlockState());
        BlockPos cartPos = mouth.relative(dir, 4);
        MinecartChest cart = EntityTypes.CHEST_MINECART.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (cart != null && level.ensureCanWrite(cartPos)) {
            cart.snapTo(cartPos.getX() + 0.5, cartPos.getY(), cartPos.getZ() + 0.5);
            cart.setLootTable(LOOT, random.nextLong());
            level.addFreshEntity(cart);
        }
    }
}

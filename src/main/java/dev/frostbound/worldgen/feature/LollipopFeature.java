package dev.frostbound.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.block.LollipopBlock;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * One giant lollipop. Every one is different: a flat spiral disc, a pinwheel hat like a mushroom, a ball or a tall twist, in two of the
 * seven flavours or one flavour and white, on a stick of its own height. {@code glow} is the share that shines at night.
 */
public record LollipopFeature(IntProvider stickHeight, IntProvider size, float glow) implements Feature {
    public static final MapCodec<LollipopFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        IntProviders.codec(1, 16).fieldOf("stick_height").forGetter(LollipopFeature::stickHeight),
        IntProviders.codec(1, 6).fieldOf("size").forGetter(LollipopFeature::size),
        Codec.floatRange(0, 1).fieldOf("glow").forGetter(LollipopFeature::glow)
    ).apply(i, LollipopFeature::new));

    @Override
    public MapCodec<LollipopFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        int h = stickHeight.sample(random), r = size.sample(random), shape = random.nextInt(20);
        for (int y = 1; y <= h + 1; y++) if (!FeatureUtil.isOpen(level.getBlockState(ground.above(y)))) return false;
        boolean lit = random.nextFloat() < glow;
        BlockState a = flavour(random, lit), b = random.nextInt(5) < 3 ? ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState() : flavour(random, lit);
        if (a == b) b = ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState();
        stick(level, random, ground, h, r >= 4);
        BlockPos top = ground.above(h);
        if (shape < 9) disc(level, random, top.above(r), r, a, b);
        else if (shape < 14 && r >= 2) hat(level, random, top, r, a, b);
        else if (shape < 18 || r == 1) ball(level, random, top.above(Math.min(r, 4)), Math.min(r, 4), a, b);
        else twist(level, random, top, 3 + r * 2, a, b);
        return true;
    }

    private static BlockState flavour(RandomSource random, boolean lit) {
        DeferredBlock<? extends Block> block = ModBlocks.LOLLIPOP_SWIRLS.get(random.nextInt(ModBlocks.LOLLIPOP_SWIRLS.size()));
        return block.get().defaultBlockState().setValue(LollipopBlock.LIT, lit);
    }

    private static void stick(WorldGenLevel level, RandomSource random, BlockPos ground, int h, boolean thick) {
        BlockState plain = ModBlocks.CANDY_STICK.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState red = ModBlocks.RED_CANDY_BLOCK.get().defaultBlockState(), white = ModBlocks.WHITE_CANDY_BLOCK.get().defaultBlockState();
        boolean cane = thick || random.nextInt(4) == 0;
        for (int y = thick ? -2 : 0; y <= h; y++) {
            if (!thick) {
                if (y > 0) FeatureUtil.setIfOpen(level, ground.above(y), cane ? y % 3 == 0 ? white : red : plain);
                continue;
            }
            for (int k = 0; k < 4; k++) {                                          // two by two, with a red stripe winding up
                BlockPos p = ground.offset(k == 1 || k == 2 ? 1 : 0, y, k >= 2 ? 1 : 0);
                if (CanyonWalls.reach(ground, p.getX(), p.getZ())) FeatureUtil.setIfOpen(level, p, Math.floorMod(y + k, 4) < 2 ? red : white);
            }
        }
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState state) {
        FeatureUtil.setIfOpen(level, p, state);
    }

    /** A flat head with one clean spiral, standing upright: three, five or seven blocks across. {@code quarter} turns the spiral. */
    public static void spiral(WorldGenLevel level, BlockPos centre, int r, boolean faceX, boolean mirrored, int quarter, BlockState a, BlockState b) {
        for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
            double rad = Math.hypot(u, v);
            if (rad > r + .45) continue;
            boolean main = Math.floorMod((long) Math.floor(rad / 1.25 + Math.atan2(v, mirrored ? -u : u) / Math.PI + quarter * .5), 2L) == 0;
            put(level, faceX ? centre.offset(0, v, u) : centre.offset(u, v, 0), main ? a : b);
        }
    }

    private static void disc(WorldGenLevel level, RandomSource random, BlockPos centre, int r, BlockState a, BlockState b) {
        boolean faceX = random.nextBoolean(), mirrored = random.nextBoolean();
        double width = 1.5 + random.nextDouble() * .7, spin = random.nextDouble() * Math.PI * 2;
        for (int u = -r; u <= r; u++) {
            for (int v = -r; v <= r; v++) {
                double rad = Math.sqrt(u * u + v * v);
                if (rad > r + .45) continue;
                double angle = Math.atan2(v, mirrored ? -u : u) + spin;
                boolean main = Math.floorMod((long) Math.floor((rad + angle / Math.PI * width) / width), 2L) == 0;
                for (int w = 0; w < (r >= 5 ? 2 : 1); w++) put(level, faceX ? centre.offset(w, v, u) : centre.offset(u, v, w), main ? a : b);
            }
        }
    }

    private static void hat(WorldGenLevel level, RandomSource random, BlockPos top, int r, BlockState a, BlockState b) {
        int arms = 3 + random.nextInt(3);
        double spin = random.nextDouble() * Math.PI * 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double rad = Math.hypot(dx, dz);
                if (rad > r + .45) continue;
                double phase = (Math.atan2(dz, dx) + spin) / (2 * Math.PI) * arms + rad * .16;
                BlockState state = phase - Math.floor(phase) < .5 ? a : b;
                if (rad > r - .7) put(level, top.offset(dx, 0, dz), state);
                put(level, top.offset(dx, 1, dz), state);
                if (rad <= r - 1 + .3) put(level, top.offset(dx, 2, dz), state);
                if (r >= 4 && rad <= r - 2.2) put(level, top.offset(dx, 3, dz), state);
            }
        }
    }

    private static void ball(WorldGenLevel level, RandomSource random, BlockPos centre, int r, BlockState a, BlockState b) {
        double spin = random.nextDouble();
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            int dx = p.getX() - centre.getX(), dy = p.getY() - centre.getY(), dz = p.getZ() - centre.getZ();
            if (dx * dx + dy * dy + dz * dz > (r + .4) * (r + .4)) continue;
            double phase = dy * .22 + Math.atan2(dz, dx) / (2 * Math.PI) * 2 + spin;
            put(level, p.immutable(), phase - Math.floor(phase) < .5 ? a : b);
        }
    }

    private static void twist(WorldGenLevel level, RandomSource random, BlockPos top, int length, BlockState a, BlockState b) {
        for (int y = 1; y <= length; y++) {
            for (int k = 0; k < 4; k++) {
                if (y == length && k != 0) continue;
                put(level, top.offset(k == 1 || k == 2 ? 1 : 0, y, k >= 2 ? 1 : 0), Math.floorMod(y + k, 4) < 2 ? a : b);
            }
        }
    }
}

package dev.frostbound.worldgen.feature;

import com.mojang.serialization.MapCodec;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A fallen ancient Nutcracker colossus: a 17-block voxel figure (boots, white trousers, red coat with gold
 * buttons and epaulettes, painted face with a white moustache, tall black shako with plume) that is
 * rotated to lean dramatically or lie toppled in the snow, then weathered with moss, snow and icicles.
 */
public record NutcrackerStatueFeature() implements Feature {
    public static final NutcrackerStatueFeature INSTANCE = new NutcrackerStatueFeature();
    public static final MapCodec<NutcrackerStatueFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final int HEIGHT = 18;

    @Override
    public MapCodec<NutcrackerStatueFeature> codec() {
        return CODEC;
    }

    /** The statue in local space: x across (-3..3), y up (0..17), z front(-) to back(+). */
    private static BlockState sample(int x, int y, int z) {
        BlockState black = Blocks.CONCRETE.black().defaultBlockState();
        BlockState white = Blocks.CONCRETE.white().defaultBlockState();
        BlockState red = ModBlocks.RED_TOY_PLANKS.get().defaultBlockState();
        BlockState gold = ModBlocks.BRASS_BLOCK.get().defaultBlockState();
        BlockState skin = ModBlocks.CREAM_TOY_PLANKS.get().defaultBlockState();
        BlockState beard = Blocks.WOOL.white().defaultBlockState();
        int ax = Math.abs(x);
        // Base plinth
        if (y == 0) return (ax <= 3 && Math.abs(z) <= 2) ? Blocks.SPRUCE_PLANKS.defaultBlockState() : null;
        // Boots and trousers
        if (y <= 2) return (ax >= 1 && ax <= 2 && z >= -2 && z <= 1) ? black : null;
        if (y <= 5) return (ax >= 1 && ax <= 2 && Math.abs(z) <= 1) ? white : null;
        // Coat with belt and buttons
        if (y <= 10) {
            if (ax <= 2 && Math.abs(z) <= 1) {
                if (y == 6) return gold;
                if (z == -1 && x == 0 && (y == 8 || y == 10)) return gold;
                return red;
            }
            if (ax == 3 && Math.abs(z) <= 1 && y >= 7) return y == 10 ? gold : (y == 7 ? skin : red);
            if (x == 3 && z == -2 && y >= 5 && y <= 9) return Blocks.SPRUCE_LOG.defaultBlockState(); // a wooden sabre/staff
            return null;
        }
        // Head with painted face
        if (y <= 13) {
            if (ax <= 2 && Math.abs(z) <= 2) {
                if (z == -2) {
                    if (y == 12 && ax == 1) return black;           // eyes
                    if (y == 11) return beard;                      // moustache
                    if (y == 13 && ax == 2) return beard;           // sideburns
                }
                if (z == 2 && y <= 12) return beard;                // long white hair
                return skin;
            }
            return null;
        }
        // Shako hat, gold band, plume
        if (y <= 17) {
            if (ax <= 2 && Math.abs(z) <= 2) return y == 14 ? gold : black;
            return null;
        }
        return null;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = FeatureUtil.ground(level, origin);
        if (ground == null) return false;
        boolean toppled = random.nextInt(3) == 0;
        double lean = Math.toRadians(toppled ? 82 + random.nextInt(8) : 14 + random.nextInt(18));
        double yaw = random.nextInt(4) * Math.PI / 2 + Math.toRadians(random.nextInt(31) - 15);
        double cl = Math.cos(lean), sl = Math.sin(lean), cy = Math.cos(yaw), sy = Math.sin(yaw);
        // the head lies far to one side: the whole figure moves until it fits into the chunks that may be written
        int hx = (int) Math.round(sy * sl * HEIGHT), hz = (int) Math.round(-cy * sl * HEIGHT);
        BlockPos fits = FeatureUtil.inside(FeatureUtil.inside(ground, Direction.Axis.X, Math.min(hx, 0) - 5, Math.max(hx, 0) + 5), Direction.Axis.Z, Math.min(hz, 0) - 5, Math.max(hz, 0) + 5);
        if (!fits.equals(ground) && (ground = FeatureUtil.ground(level, fits)) == null) return false;
        BlockPos base = ground.below(toppled ? 1 : 2);
        int ext = HEIGHT + 2;
        BlockState plume = Blocks.WOOL.red().defaultBlockState();
        for (int wx = -ext; wx <= ext; wx++) {
            for (int wz = -ext; wz <= ext; wz++) {
                for (int wy = -3; wy <= ext; wy++) {
                    // Inverse yaw (around Y), then inverse lean (around local X, tipping the statue backwards).
                    double px = wx + 0.5, py = wy + 0.5, pz = wz + 0.5;
                    double lx = px * cy + pz * sy;
                    double lz = -px * sy + pz * cy;
                    double ly = py * cl - lz * sl;
                    double lz2 = py * sl + lz * cl;
                    int sx = (int) Math.floor(lx), syy = (int) Math.floor(ly), sz = (int) Math.floor(lz2);
                    BlockState s = sample(sx, syy, sz);
                    if (s == null && syy == HEIGHT && sx == 0 && sz == 0) s = plume;
                    if (s == null) continue;
                    if (random.nextInt(18) == 0 && syy > 1) continue; // weathered gaps
                    FeatureUtil.setForce(level, base.offset(wx, wy, wz), s);
                }
            }
        }
        BlockPos min = base.offset(-ext, -3, -ext), max = base.offset(ext, ext, ext);
        // Moss, snow and icicles.
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                for (int y = max.getY(); y >= min.getY(); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) continue;
                    if (level.getBlockState(p.below()).isAir() && random.nextInt(7) == 0) FeatureUtil.hangIcicle(level, p.below(), 1 + random.nextInt(2));
                }
            }
        }
        FeatureUtil.snowOver(level, min, max, random, 0.55f);
        return true;
    }
}

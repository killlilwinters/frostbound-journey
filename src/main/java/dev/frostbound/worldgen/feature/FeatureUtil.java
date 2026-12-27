package dev.frostbound.worldgen.feature;

import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.cotton.CottonCandyBlock;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.block.HangingDecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IcicleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.storage.loot.LootTable;

/** Shared helpers for Frostbound landmark features. All writes are guarded against leaving the decoration region. */
public final class FeatureUtil {
    private FeatureUtil() {}

    public static boolean set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (pos.getY() <= level.getMinY() || pos.getY() >= level.getMaxY() || !level.ensureCanWrite(pos)) return false;
        level.setBlock(pos, state, 2);
        BlockPos over = pos.above();                                                   // snow that has lain here since an earlier chunk was finished must not stay in the air
        BlockState snow = level.getBlockState(over);
        if (snow.is(Blocks.SNOW) && !snow.canSurvive(level, over)) level.setBlock(over, Blocks.AIR.defaultBlockState(), 2);
        return true;
    }

    /** Place only where nothing solid stands (air, snow layers, grass, flowers...). */
    public static boolean setIfOpen(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) return false;
        BlockState here = level.getBlockState(pos);
        if (isOpen(here)) return set(level, pos, state);
        return false;
    }

    /** Overwrite anything except bedrock and block entities. */
    public static boolean setForce(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.ensureCanWrite(pos)) return false;
        BlockState here = level.getBlockState(pos);
        if (here.is(Blocks.BEDROCK) || here.hasBlockEntity()) return false;
        return set(level, pos, state);
    }

    /** Moves {@code at} so far along one axis that a shape reaching from {@code from} to {@code to} beside it stays in the chunks that may be written now. */
    public static BlockPos inside(BlockPos at, Direction.Axis axis, int from, int to) {
        int in = at.get(axis) & 15, moved = Math.max(-16 - from, Math.min(31 - to, in));
        return at.relative(axis, moved - in);
    }

    /** Whether a chest of a buried room stands right below. It would not open under a whole block. */
    static boolean overChest(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof net.minecraft.world.level.block.ChestBlock;
    }

    public static boolean isOpen(BlockState s) {
        return s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    public static boolean isFoliage(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.getBlock() instanceof DecorLeavesBlock || s.getBlock() instanceof CottonCandyBlock;
    }

    /** Natural ground: solid, not foliage, logs, plants or fluid. */
    public static boolean isGround(BlockState s) {
        return !s.isAir() && !s.canBeReplaced() && s.getFluidState().isEmpty() && !isFoliage(s)
            && !s.is(BlockTags.LOGS) && !(s.getBlock() instanceof HangingDecorBlock);
    }

    /** Earth that a builder may have heaped up. */
    private static boolean isSoil(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.MUD) || s.is(Blocks.MOSS_BLOCK) || s.is(KeeperBlocks.CURSED_PERMAFROST.get());
    }

    /**
     * Y of the topmost ground block in this column (ignores trees), or Integer.MIN_VALUE if none nearby. The map of heights knows only the land as it was before anything was built,
     * so from there it goes up through the earth of a hill that has been heaped up since.
     */
    public static int groundY(WorldGenLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, top, z);
        for (int y = top; y > Math.max(level.getMinY(), top - 48); y--) {
            m.setY(y);
            if (!isGround(level.getBlockState(m))) continue;
            while (isSoil(level.getBlockState(m.setY(y + 1)))) y++;
            return level.getBlockState(m.setY(y + 1)).is(Blocks.SNOW_BLOCK) && isOpen(level.getBlockState(m.setY(y + 2))) && isSoil(level.getBlockState(m.setY(y))) ? y + 1 : y;
        }
        return Integer.MIN_VALUE;
    }

    public static BlockPos ground(WorldGenLevel level, BlockPos at) {
        int y = groundY(level, at.getX(), at.getZ());
        return y == Integer.MIN_VALUE ? null : new BlockPos(at.getX(), y, at.getZ());
    }

    public static BlockState pick(Holder<BlockStateProvider> provider, WorldGenLevel level, RandomSource random, BlockPos pos) {
        return provider.value().getState(level, random, pos);
    }

    public static void stockContainer(WorldGenLevel level, BlockPos pos, ResourceKey<LootTable> table, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof RandomizableContainer container) {
            container.setLootTable(table, random.nextLong());
        }
    }

    public static void stockContainer(WorldGenLevel level, BlockPos pos, ResourceKey<LootTable> table, long seed) {
        if (level.getBlockEntity(pos) instanceof RandomizableContainer container) container.setLootTable(table, seed);
    }

    /** A dangling icicle of the given length under {@code below}'s position (which must be air). */
    public static void hangIcicle(WorldGenLevel level, BlockPos top, int length) {
        BlockState icicle = NetherModule.EVERFROST_ICICLE.get().defaultBlockState();   // vanilla's would drop beside a lamp or a rune
        int room = 0;
        while (room < length && level.getBlockState(top.below(room)).isAir()) room++;
        for (int i = 0; i < room; i++) set(level, top.below(i), EverfrostIcicleBlock.segment(icicle, Direction.DOWN, i, room));
    }

    /** Dust every exposed top face in a box with a snow layer. */
    public static void snowOver(WorldGenLevel level, BlockPos min, BlockPos max, RandomSource random, float chance) {
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                for (int y = max.getY(); y >= min.getY(); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) continue;
                    BlockPos up = p.above();
                    if (random.nextFloat() < chance && level.getBlockState(up).isAir()
                        && s.isFaceSturdy(level, p, Direction.UP)) {
                        set(level, up, Blocks.SNOW.defaultBlockState());
                    }
                    break;
                }
            }
        }
    }

    public static boolean isIcicle(BlockState s) {
        return s.getBlock() instanceof IcicleBlock;
    }
}

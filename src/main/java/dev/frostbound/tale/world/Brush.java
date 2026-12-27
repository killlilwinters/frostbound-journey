package dev.frostbound.tale.world;

import dev.frostbound.block.HangingDecorBlock;
import dev.frostbound.block.WallDecorBlock;
import dev.frostbound.cotton.FlossBlock;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.worldgen.feature.CanyonWalls;
import dev.frostbound.worldgen.feature.FeatureUtil;
import dev.frostbound.sweet.CocoaMugsBlock;
import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.tale.LooseYarnBlock;
import dev.frostbound.tale.PotionChimeBlock;
import dev.frostbound.tale.SleighBellBlock;
import dev.frostbound.tale.TomesBlock;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * What the builders of the fairy-tale landmarks work with. {@code at} is the ground block they stand on. Nothing is written or read out of reach. Whatever joins its
 * neighbours (fences, panes, walls, nets, corner stairs) is remembered in {@code joints} and joined by {@link #finish}, which every feature calls at its end. So is whatever only
 * hangs from or lies on something: if in the end there is nothing there to carry it, it goes again.
 */
record Brush(WorldGenLevel level, RandomSource random, BlockPos at, Set<BlockPos> joints) {
    Brush(WorldGenLevel level, RandomSource random, BlockPos at) {
        this(level, random, at, new LinkedHashSet<>());
    }

    /** The same brush, standing somewhere else. */
    Brush moved(BlockPos to) {
        return new Brush(level, random, to, joints);
    }

    private static final ResourceKey<LootTable> HOUSEHOLD = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/household"));
    static final BlockState AIR = Blocks.AIR.defaultBlockState(), SNOW = Blocks.SNOW.defaultBlockState(), CHAIN = Blocks.IRON_CHAIN.defaultBlockState();

    // ---- chance
    int in(int least, int most) {
        return least + random.nextInt(most - least + 1);
    }

    boolean chance(double p) {
        return random.nextDouble() < p;
    }

    double turn() {
        return random.nextDouble() * Mth.TWO_PI;
    }

    @SafeVarargs
    final <T> T any(T... of) {
        return of[random.nextInt(of.length)];
    }

    Direction side() {
        return Direction.Plane.HORIZONTAL.getRandomDirection(random);
    }

    // ---- reading
    boolean reach(BlockPos p) {
        return CanyonWalls.reach(at, p.getX(), p.getZ()) && level.isInsideBuildHeight(p.getY());
    }

    BlockState get(BlockPos p) {
        return reach(p) ? level.getBlockState(p) : AIR;
    }

    boolean isOpen(BlockPos p) {
        return reach(p) && FeatureUtil.isOpen(level.getBlockState(p));
    }

    /** Whether nothing at all is beside this place, not even along an edge. */
    boolean alone(BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
            int far = q.distManhattan(p);
            if ((far == 1 || far == 2) && !get(q).isAir()) return false;
        }
        return true;
    }

    boolean is(BlockPos p, Supplier<? extends Block> block) {
        return get(p).is(block.get());
    }

    /** Y of the ground in this column, or {@code none} where there is none or it is out of reach. */
    int ground(int x, int z, int none) {
        if (!CanyonWalls.reach(at, x, z)) return none;
        int y = FeatureUtil.groundY(level, x, z);
        return y == Integer.MIN_VALUE ? none : y;
    }

    /** How far the ground rises or falls within a square round {@code at}. */
    int unevenness(int radius) {
        int low = at.getY(), high = low;
        for (int dx = -radius; dx <= radius; dx += Math.max(1, radius / 2)) for (int dz = -radius; dz <= radius; dz += Math.max(1, radius / 2)) {
            int y = ground(at.getX() + dx, at.getZ() + dz, Integer.MIN_VALUE / 2);
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        return high - low;
    }

    boolean near(Supplier<? extends Block> block, int radius, int down, int up, int step) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-radius, down, -radius), at.offset(radius, up, radius))) {
            if (Math.floorMod(p.getX() - at.getX(), step) == 0 && Math.floorMod(p.getZ() - at.getZ(), step) == 0 && is(p, block)) return true;
        }
        return false;
    }

    // ---- writing
    /** Into the open: never replaces anything solid. */
    boolean open(BlockPos p, BlockState state) {
        return reach(p) && FeatureUtil.setIfOpen(level, p, state) && noted(p, state);
    }

    boolean open(BlockPos p, Supplier<? extends Block> block) {
        return open(p, block.get().defaultBlockState());
    }

    /** Through anything but bedrock and chests. */
    boolean force(BlockPos p, BlockState state) {
        return reach(p) && FeatureUtil.setForce(level, p, state) && noted(p, state);
    }

    private boolean noted(BlockPos p, BlockState s) {
        if (joins(s) || light(s) || loose(s) || s.getBlock() instanceof ChestBlock) joints.add(p.immutable());
        else for (Direction d : Direction.Plane.HORIZONTAL) {                      // a fence or a pane that was here first has to notice the new block, or the hole where one was
            BlockPos q = p.relative(d);
            if (get(q).getBlock() instanceof CrossCollisionBlock) joints.add(q);
        }
        // nobody opens a barrel for nothing: whatever is not filled by its builder holds the odds and ends of a household
        if (s.is(Blocks.BARREL) || s.is(CandleBlocks.WAX_SEALED_CRATE.get())) FeatureUtil.stockContainer(level, p, HOUSEHOLD, p.asLong());
        return true;
    }

    static boolean joins(BlockState s) {
        return s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock || s.getBlock() instanceof HangingNetBlock;
    }

    private static boolean light(BlockState s) {
        Block block = s.getBlock();
        return block instanceof LanternBlock || block instanceof CarpetBlock || block instanceof BasePressurePlateBlock || block instanceof VegetationBlock || block instanceof FlossBlock || block instanceof AbstractCandleBlock
            || block instanceof SignBlock || block instanceof ButtonBlock || block instanceof BaseTorchBlock || block instanceof CakeBlock;
    }

    /** Whatever else falls as soon as the thing it stands on, hangs from or leans against is gone. */
    private static boolean loose(BlockState s) {
        Block block = s.getBlock();
        return block instanceof TomesBlock || block instanceof CocoaMugsBlock || block instanceof LooseYarnBlock || block instanceof SleighBellBlock || block instanceof PotionChimeBlock
            || block instanceof HangingDecorBlock || block instanceof WallDecorBlock || block instanceof BellBlock || block instanceof LadderBlock || block instanceof CaveVines;
    }

    /** Whether it is fixed to a wall that is out of reach, and so not one of ours. */
    private boolean leansOut(BlockPos p, BlockState s) {
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && !reach(p.relative(s.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite()));
    }

    /** Joins what was placed to its neighbours, and the neighbours that an earlier chunk has placed to it. */
    void finish() {
        Set<BlockPos> all = new LinkedHashSet<>(joints);
        for (BlockPos p : joints) for (Direction d : Direction.Plane.HORIZONTAL) all.add(p.relative(d));
        // a lamp whose ceiling has fallen in since comes down with all of its chain, link by link from the top
        for (BlockPos p : joints) if (get(p).getBlock() instanceof ChainBlock && get(p.above()).isAir()) FeatureUtil.setForce(level, p, AIR);
        joints.stream().sorted(Comparator.comparingInt(p -> -p.getY())).forEach(p -> {
            BlockState s = get(p);
            if (loose(s) && !leansOut(p, s) && !s.canSurvive(level, p)) FeatureUtil.setForce(level, p, AIR);
        });
        joints.clear();
        for (BlockPos p : all) {
            BlockState s = get(p);
            if (light(s) && (leansOut(p, s) || !s.canSurvive(level, p))) FeatureUtil.setForce(level, p, AIR);
            else if (s.getBlock() instanceof ChestBlock) unblock(p, s);
        }
        for (BlockPos p : all) {
            BlockState s = get(p);
            if (!joins(s) || !CanyonWalls.reach(at, p.getX(), p.getZ(), 1)) continue;
            BlockState now = Block.updateFromNeighbourShapes(s, level, p);
            if (now != s && !now.isAir()) FeatureUtil.setForce(level, p, now);
        }
    }

    /** A chest does not open under a whole block. Whatever ended up like that becomes a barrel with the same things in it, unless it is buried on all sides and meant to be dug for. */
    private void unblock(BlockPos p, BlockState s) {
        if (!reach(p) || !get(p.above()).isRedstoneConductor(level, p.above()) || Direction.stream().allMatch(d -> get(p.relative(d)).canOcclude())) return;
        if (!(level.getBlockEntity(p) instanceof RandomizableContainer chest)) return;
        ResourceKey<LootTable> table = chest.getLootTable();
        long seed = chest.getLootTableSeed();
        FeatureUtil.set(level, p, AIR);
        FeatureUtil.set(level, p, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, s.getValue(ChestBlock.FACING)));
        if (table != null) FeatureUtil.stockContainer(level, p, table, seed);
    }

    boolean force(BlockPos p, Supplier<? extends Block> block) {
        return force(p, block.get().defaultBlockState());
    }

    void snow(BlockPos on) {
        BlockPos p = on.above();
        if (get(p).isAir() && reach(p) && SNOW.canSurvive(level, p)) FeatureUtil.set(level, p, SNOW);
    }

    /** Fills the gap between {@code from} and the ground below it, so that nothing hangs in the air on a slope. */
    void footing(BlockPos from, int most, Supplier<BlockState> of) {
        for (int k = 0; k < most && isOpen(from.below(k)); k++) open(from.below(k), of.get());
    }

    // ---- pieces
    static BlockState pillar(Supplier<? extends Block> block, Direction.Axis axis) {
        return block.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    static BlockState stairs(Supplier<? extends Block> block, Direction high, boolean upsideDown) {
        return block.get().defaultBlockState().setValue(StairBlock.FACING, high).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    /** Hangs a lamp or a bell on {@code links} links of chain under a holder. {@code top} is the first block in the air. */
    boolean hang(BlockPos top, int links, Supplier<? extends Block> what) {
        if (!reach(top) || !Block.canSupportCenter(level, top.above(), Direction.DOWN)) return false;
        for (int k = 0; k <= links + 1; k++) if (!get(top.below(k)).isAir() || !reach(top.below(k))) return false;
        for (int k = 0; k < links; k++) FeatureUtil.set(level, top.below(k), CHAIN);
        for (int k = 0; k <= links; k++) joints.add(top.below(k).immutable());
        BlockState state = what.get().defaultBlockState();
        return FeatureUtil.set(level, top.below(links), state.hasProperty(LanternBlock.HANGING) ? state.setValue(LanternBlock.HANGING, true) : state);
    }

    void icicle(BlockPos top, int length) {
        BlockState icicle = NetherModule.EVERFROST_ICICLE.get().defaultBlockState();
        if (!reach(top.above()) || !EverfrostIcicleBlock.holds(level, top.above(), Direction.DOWN)) return;
        int room = 0;
        while (room < length && reach(top) && get(top.below(room)).isAir()) room++;
        for (int i = 0; i < room; i++) FeatureUtil.set(level, top.below(i), EverfrostIcicleBlock.segment(icicle, Direction.DOWN, i, room));
    }

    void stock(BlockPos p, String table) {
        if (reach(p)) FeatureUtil.stockContainer(level, p, ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + table)), random);
    }
}

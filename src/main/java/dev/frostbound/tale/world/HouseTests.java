package dev.frostbound.tale.world;

import dev.frostbound.sweet.CocoaMugsBlock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Every house of every town, built once on level ground and walked through: each storey has to be reached on foot, each fire has to burn in a fireplace, each ladder to hang on a wall
 * and lead out into the open, and each chest to open. With FROSTBOUND_HOUSES set to a folder, what was built is written there for tools/dev/house_pictures.py.
 */
final class HouseTests {
    private static final int X = 9200, Z = 9600, GROUND = 100;

    private HouseTests() {}

    static void houses(GameTestHelper t) {
        ParishTests.held(t.getLevel(), X, Z, true);
        t.runAfterDelay(20, () -> build(t));
    }

    /** What stands in a place of its own, by name. */
    private static Map<String, Town.Part> parts(Map<String, Settlement.Site> sites, Direction front) {
        Map<String, Town.Part> all = new LinkedHashMap<>();
        BlockPos heart = new BlockPos(X, GROUND, Z);
        Settlement.Site plain = new Settlement.Site(heart, front, new int[0], 4711);
        town(all, sites, "post", Hamlets.POST, plain);
        town(all, sites, "feast", Hamlets.FEAST, plain);
        town(all, sites, "baths", Hamlets.BATH_HOUSES, plain);
        town(all, sites, "guild", Hamlets.GUILD, plain);
        town(all, sites, "music", Outposts.MUSIC_SCHOOL, plain);
        town(all, sites, "quilt", Outposts.QUILT_GREEN, plain);
        town(all, sites, "scribes", Outposts.SCRIBES, plain);
        town(all, sites, "cure", Outposts.CURE, plain);
        town(all, sites, "watch", Outposts.WATCH, plain);
        town(all, sites, "survey", Survey.TOWN, plain);
        town(all, sites, "glade", Glade.TOWN, plain);
        int[] lie = new int[2 * AlmondGulch.SPOTS];
        Arrays.fill(lie, 0, AlmondGulch.SPOTS, 24);
        Arrays.fill(lie, AlmondGulch.SPOTS, lie.length, -24);
        Settlement.Site gulch = new Settlement.Site(heart, front, lie, 4711);
        lots(all, sites, "gulch", AlmondGulch.town(gulch), gulch);
        lie = new int[14];
        Arrays.fill(lie, 16);
        lie[0] = 12;
        town(all, sites, "landing", Landing.TOWN, new Settlement.Site(heart, front, lie, 4711));
        town(all, sites, "toastwood", Toastwood.TOWN, new Settlement.Site(heart, front, new int[] {30}, 4711));
        town(all, sites, "hollow", SpindleHollow.TOWN, SpindleHollow.pattern(heart, front));
        town(all, sites, "valve", ValveNine.TOWN, new Settlement.Site(heart, front, ledges(13, -30, -12, 12, 30, 0), 4711));
        for (int station = 1; station >= 0; station--) town(all, sites, station == 1 ? "halfway" : "keeper", Trestle.TOWN, new Settlement.Site(heart, front, ledges(13, -40, -20, 20, 40, station), 4711));
        for (int k = 0; k < Harbor.buildings(); k++) {
            int n = k;
            all.put("harbor_" + k, (p, b, s) -> Harbor.building(n, p, b));
        }
        all.put("harbor_cove", (p, b, s) -> Harbor.den(p, b));
        Abbey.village().forEach((name, part) -> all.put("abbey_" + name, part));
        return all;
    }

    private static int[] ledges(int spots, int a, int b, int c, int d, int last) {
        int[] lie = new int[4 * spots + 1];
        for (int k = 0; k < spots; k++) {
            lie[k] = a;
            lie[spots + k] = b;
            lie[2 * spots + k] = c;
            lie[3 * spots + k] = d;
        }
        lie[4 * spots] = last;
        return lie;
    }

    private static void town(Map<String, Town.Part> all, Map<String, Settlement.Site> sites, String name, Town town, Settlement.Site site) {
        lots(all, sites, name, List.of(town.lots(site)), site);
    }

    private static void lots(Map<String, Town.Part> all, Map<String, Settlement.Site> sites, String name, List<Town.Lot> lots, Settlement.Site site) {
        int n = 0;
        for (Town.Lot lot : lots) {
            String key = name + "_" + n++;
            all.put(key, lot.part());
            // the part finds itself where it would stand in its town
            BlockPos off = site.at(lot.u(), lot.v(), 0).subtract(site.heart());
            sites.put(key, new Settlement.Site(site.heart().subtract(off), site.front(), site.lie(), site.seed()));
        }
    }

    private static void build(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        BlockPos heart = new BlockPos(X, GROUND, Z);
        String folder = System.getenv("FROSTBOUND_HOUSES");
        int houses = 0, fires = 0, ladders = 0, chests = 0, n = 0;
        // every lot once, and the next one looks another way: a mistake with the four sides of the world shows up in one of its neighbors
        List<Map<String, Town.Part>> turned = new ArrayList<>();
        List<Map<String, Settlement.Site>> turnedSites = new ArrayList<>();
        for (Direction front : Direction.Plane.HORIZONTAL) {
            Map<String, Settlement.Site> own = new HashMap<>();
            turned.add(parts(own, front));
            turnedSites.add(own);
        }
        List<Direction> fronts = Direction.Plane.HORIZONTAL.stream().toList();
        for (String key : turned.getFirst().keySet()) {
            int way = n % 4;
            Direction front = fronts.get(way);
            Map.Entry<String, Town.Part> part = Map.entry(key, turned.get(way).get(key));
            Map<String, Settlement.Site> sites = turnedSites.get(way);
            ParishTests.plate(level, X, Z);
            Brush b = new Brush(level, RandomSource.create(99 + n), heart);
            Plan p = new Plan(b, heart, front);
            List<House> built = new ArrayList<>();
            House.raised = built::add;
            try {
                part.getValue().build(p, b, sites.getOrDefault(part.getKey(), new Settlement.Site(heart, front, new int[0], 4711)));
                p.finish();
            } finally {
                House.raised = h -> {};
            }
            n++;
            if (folder != null) write(level, Path.of(folder, part.getKey() + ".txt"));
            Set<BlockPos> feet = built.isEmpty() ? Set.of() : walk(level);
            for (House h : built) {
                houses++;
                fires += h.hearths.size();
                h.faults(feet).forEach(f -> faults.add(part.getKey() + ": " + f));
            }
            for (BlockPos q : BlockPos.betweenClosed(X - 24, GROUND - 10, Z - 24, X + 24, GROUND + 40, Z + 24)) {
                BlockState s = level.getBlockState(q);
                if (s.getBlock() instanceof ChestBlock) {
                    chests++;
                    if (ChestBlock.isChestBlockedAt(level, q) && !Direction.stream().allMatch(d -> level.getBlockState(q.relative(d)).canOcclude())) faults.add(part.getKey() + ": a chest under " + name(level, q.above()) + " at " + at(q));
                } else if (s.getBlock() instanceof LadderBlock) {
                    ladders++;
                    if (!s.canSurvive(level, q)) faults.add(part.getKey() + ": a ladder on " + name(level, q.relative(s.getValue(LadderBlock.FACING).getOpposite())) + " at " + at(q));
                    if (level.getBlockState(q.above()).canOcclude()) faults.add(part.getKey() + ": a ladder under " + name(level, q.above()) + " at " + at(q));
                } else if (s.getBlock() instanceof CampfireBlock && Direction.Plane.HORIZONTAL.stream().allMatch(d -> level.getBlockState(q.relative(d)).isCollisionShapeFullBlock(level, q.relative(d)))) faults.add(part.getKey() + ": a fire behind walls at " + at(q));
                if (q.getY() <= GROUND || s.isAir()) continue;
                if (!s.canSurvive(level, q)) faults.add(part.getKey() + ": " + name(level, q) + " has nothing to hold on to at " + at(q));
                else if (s.getBlock() instanceof CrossCollisionBlock && Block.updateFromNeighbourShapes(s, level, q) != s) faults.add(part.getKey() + ": " + name(level, q) + " is not joined to its neighbors at " + at(q));
                else if (q.getY() == GROUND + 1 && s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == SlabType.TOP && level.getBlockState(q.below()).canOcclude()) faults.add(part.getKey() + ": air under " + name(level, q) + " at " + at(q));
                else if (lies(s) && level.getBlockState(q.below()).getBlock() instanceof SlabBlock && level.getBlockState(q.below()).getValue(SlabBlock.TYPE) == SlabType.BOTTOM) faults.add(part.getKey() + ": " + name(level, q) + " half a block over the slab at " + at(q));
                else if (b.alone(q)) faults.add(part.getKey() + ": " + name(level, q) + " touches nothing at " + at(q));
            }
            level.getEntitiesOfClass(Entity.class, new AABB(heart).inflate(30), e -> !(e instanceof Player)).forEach(Entity::discard);
        }
        ParishTests.plate(level, X, Z);
        ParishTests.held(level, X, Z, false);
        com.mojang.logging.LogUtils.getLogger().info("Houses on level ground: {} lots, {} houses, {} fires, {} ladders, {} chests; {} faults\n{}", n, houses, fires, ladders, chests, faults.size(), String.join("\n", faults));
        t.assertTrue(faults.isEmpty(), faults.size() + " faults: " + String.join("; ", faults));
        t.assertTrue(houses >= 50 && fires >= 38, houses + " houses, " + fires + " fires");
        t.succeed();
    }

    /** Things that lie on what is below them, and hover if that is only half a block high. */
    private static boolean lies(BlockState s) {
        Block block = s.getBlock();
        return block instanceof CarpetBlock || block instanceof AbstractCandleBlock || block instanceof CakeBlock || block instanceof FlowerPotBlock || block instanceof BasePressurePlateBlock
            || block instanceof CocoaMugsBlock || block instanceof LanternBlock && !s.getValue(LanternBlock.HANGING);
    }

    static String at(BlockPos q) {
        return q.offset(-X, -GROUND, -Z).toShortString();
    }

    private static String name(ServerLevel level, BlockPos q) {
        return level.getBlockState(q).getBlock().getName().getString();
    }

    // ------------------------------------------------------------------------- walking
    private static boolean passes(BlockState s) {
        return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapDoorBlock || s.getBlock() instanceof LadderBlock;
    }

    /** How high the top of this block is, 0 where one can walk through it. */
    private static double top(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (passes(s)) return 0;
        VoxelShape shape = s.getCollisionShape(level, p);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }

    private static double bottom(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (passes(s)) return 9;
        VoxelShape shape = s.getCollisionShape(level, p);
        return shape.isEmpty() ? 9 : shape.min(Direction.Axis.Y);
    }

    private static boolean climbs(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getBlock() instanceof LadderBlock;
    }

    /** Where the feet are of somebody who stands in this cell, or -1 if nobody can. */
    private static double feet(ServerLevel level, BlockPos p) {
        double h = top(level, p);
        if (h >= 0.99) return -1;
        boolean held = h > 0 || climbs(level, p) || climbs(level, p.below()) || level.getBlockState(p.below()).getBlock() instanceof TrapDoorBlock;
        if (!held) {
            double under = top(level, p.below());
            if (under < 0.99 || under > 1.01) return -1;
        }
        return room(level, p, h) ? h : -1;
    }

    private static boolean room(ServerLevel level, BlockPos p, double feet) {
        for (int k = 1; k <= 2; k++) if (bottom(level, p.above(k)) + k < feet + 1.8) return false;
        return true;
    }

    /** Every cell in which somebody can stand who comes from outside, may open doors, jump one block high and drop three. */
    private static Set<BlockPos> walk(ServerLevel level) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        for (int k = -24; k <= 24; k++) for (int side = -24; side <= 24; side += 48) for (BlockPos q : new BlockPos[] {new BlockPos(X + k, GROUND + 1, Z + side), new BlockPos(X + side, GROUND + 1, Z + k)}) if (feet(level, q) >= 0 && seen.add(q)) open.add(q);
        while (!open.isEmpty()) {
            BlockPos a = open.remove();
            double from = feet(level, a);
            boolean climbing = climbs(level, a);
            List<BlockPos> next = new ArrayList<>();
            if (climbing && top(level, a.above()) == 0) next.add(a.above());
            if (climbs(level, a.below())) next.add(a.below());
            for (Direction d : Direction.Plane.HORIZONTAL) for (int up = 1; up >= -3; up--) {
                BlockPos c = a.relative(d).above(up);
                double to = feet(level, c);
                if (to < 0) continue;
                if (up + to - from > (climbing ? 1.05 : 1.25)) continue;
                if (up == 1 && !climbing && !room(level, a, to + 1 < from ? from : Math.min(1, to + 1))) continue;
                boolean clear = true;
                for (int y = up; y <= 1; y++) if (y > up && y <= 0 || y == 1 && up < 1) clear &= bottom(level, a.relative(d).above(y)) >= (y == 1 ? 0.8 : 9);
                if (clear) next.add(c);
            }
            for (BlockPos c : next) if (Math.abs(c.getX() - X) <= 25 && Math.abs(c.getZ() - Z) <= 25 && c.getY() > GROUND - 12 && c.getY() < GROUND + 40 && seen.add(c)) open.add(c);
        }
        return seen;
    }

    // ------------------------------------------------------------------------- pictures
    private static void write(ServerLevel level, Path to) {
        Map<String, Integer> palette = new LinkedHashMap<>();
        StringBuilder rows = new StringBuilder();
        for (int y = GROUND - 12; y < GROUND + 36; y++) for (int z = Z - 32; z < Z + 32; z++) {
            for (int x = X - 32; x < X + 32; x++) rows.append(palette.computeIfAbsent(BlockStateParser.serialize(level.getBlockState(new BlockPos(x, y, z))), k -> palette.size())).append(' ');
            rows.append('\n');
        }
        try {
            Files.createDirectories(to.getParent());
            Files.writeString(to, String.join("\t", palette.keySet()) + "\n" + rows);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}

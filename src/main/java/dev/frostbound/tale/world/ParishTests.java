package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The way up to the cathedral: laid out alike by every chunk, thicker with every step, and every ruin built once on level ground and gone over stone by stone. */
public final class ParishTests {
    public static final int GROUND = 100;

    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("crown_felled", () -> CrownTests::felled);
        tests.register("crown_firs", () -> CrownTests::firs);
        tests.register("parish_plan", () -> ParishTests::plan);
        tests.register("parish_ruins", () -> ParishTests::ruins);
        tests.register("gulch_houses", () -> GulchTests::houses);
        tests.register("camp_parts", () -> CampTests::parts);
        tests.register("hollow_town", () -> HollowTests::town);
        tests.register("cathedral_towers", () -> ParishTests::towers);
        tests.register("town_houses", () -> HouseTests::houses);
        tests.register("town_helpers", () -> HelperTests::helpers);
        tests.register("templates_joined", () -> TemplateTests::joined);
        tests.register(bus);
    }

    private static Settlement.Site site(int x, int z, Direction front, long seed, boolean village) {
        return new Settlement.Site(new BlockPos(x, GROUND, z), front, village ? new int[] {(int) (seed >>> 20 & 127) - 64, 170 + (int) (seed >>> 28 & 63), GROUND} : new int[] {Settlement.NONE, 0, 0}, seed);
    }

    /** Both towers of the cathedral, from the west door up to the ringers' floor, the bells and the spire. */
    private static void towers(GameTestHelper t) {
        for (int n = 0; n < 4; n++) {
            Dom dom = new Dom(site(0, 0, Direction.from2DDataValue(n), 0x5DEECE66DL * (n + 11), false));
            var feet = new dev.frostbound.dev.Feet((x, y, z) -> y <= 0 ? Blocks.STONE.defaultBlockState() : dom.at(x, y, z), false, 110, 0, 90).from(0, 1, 3);
            for (int s = -1; s <= 1; s += 2) for (int[] floor : new int[][] {{8, 27, 14}, {16, 52, 9}, {20, 73, 8}})
                t.assertTrue(feet.near(s * floor[0], floor[1], floor[2], 1), "Nobody comes to " + s * floor[0] + ", " + floor[1] + ", " + floor[2] + " of the cathedral");
        }
        t.succeed();
    }

    private static void plan(GameTestHelper t) {
        for (int n = 0; n < 40; n++) {
            Settlement.Site s = site(0, 0, Direction.from2DDataValue(n & 3), 0x5DEECE66DL * (n + 11), n % 3 != 0);
            List<int[]> all = Parish.outline(s);
            Parish.outline(site(0, 0, Direction.NORTH, 5, false));                                    // somebody else asks in between
            List<int[]> again = Parish.outline(s);
            t.assertTrue(all.size() == again.size(), "Two chunks count differently");
            for (int i = 0; i < all.size(); i++) t.assertTrue(java.util.Arrays.equals(all.get(i), again.get(i)), "Two chunks disagree about ruin " + i);
            // how many there are on a hectare, ring by ring from the church outward
            double[] thick = new double[4];
            int[] edges = {90, 170, 250, 330, 440};
            for (int[] q : all) {
                double r = Math.hypot(q[0], q[1]);
                for (int k = 0; k < 4; k++) if (r >= edges[k] && r < edges[k + 1]) thick[k] += 1e4 / (Math.PI * (edges[k + 1] * edges[k + 1] - edges[k] * edges[k]));
            }
            t.assertTrue(thick[0] > 5 && thick[0] >= thick[1] * 0.9 && thick[1] > thick[2] && thick[2] > thick[3] && thick[3] > 0.2,
                "No way up to the church in plan " + n + ": " + java.util.Arrays.toString(thick) + " of " + all.size());
            for (int i = 0; i < all.size(); i++) for (int j = 0; j < i; j++) {
                int[] a = all.get(i), b = all.get(j);
                t.assertTrue(Math.max(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1])) >= a[2] + b[2], "Ruins " + i + " and " + j + " of plan " + n + " stand in each other");
            }
            for (String kind : new String[] {"church", "yard", "cistern", "house", "tower", "chapel", "arch", "well", "tombs", "corner"}) t.assertTrue(Parish.find(s, kind, 0) != null, "There is no " + kind + " in plan " + n);
            for (String kind : new String[] {"church", "yard", "cistern"}) t.assertTrue(Parish.find(s, kind, 1) == null, "There are two of " + kind + " in plan " + n);
            t.assertTrue(Parish.wall(0, 12) < -20 && Parish.wall(0, Abbey.GATE + 6) > 0 && Parish.wall(80, 12) > 0, "The wall does not go round the close");
            List<String> faults = Close.faults(s, Abbey.TENDED);
            t.assertTrue(faults.isEmpty(), "Plan " + n + ": " + String.join("; ", faults));
        }
        t.succeed();
    }

    private static void ruins(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        int row = 0;
        held(level, 9000, 9000, true);
        for (Parish.Kind kind : Parish.Kind.values()) {
            int stocked = 0, column = 0;
            for (double whole : new double[] {0.3, 0.9}) {
                int x = 9000, z = 9000;                                                                // always the same few chunks, cleared again each time
                column++;
                Settlement.Site s = site(x - 150, z + 40, Direction.SOUTH, 77 + row * 31L + column, false);
                plate(level, x, z);
                Brush brush = new Brush(level, RandomSource.create(1234 + row * 17L + column), new BlockPos(x, GROUND, z));
                kind.part.build(new Plan(brush, brush.at(), Direction.from2DDataValue(row + column & 3)), s, whole);
                brush.finish();
                stocked += look(level, x, z, kind + " " + whole, kind.half, faults);
                level.getEntitiesOfClass(Entity.class, new AABB(new BlockPos(x, GROUND, z)).inflate(24)).forEach(Entity::discard);
            }
            boolean chest = switch (kind) {
                case HOUSE, TOWER, CHAPEL, CHURCH, YARD, WELL -> true;
                default -> false;
            };
            if (chest && stocked == 0) faults.add(kind + ": nothing to find in it");
            row++;
        }
        held(level, 9000, 9000, false);
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    /** Level ground, twelve blocks of it, put straight into the chunks: a million blocks would take the light of the world a minute. */
    public static void plate(ServerLevel level, int x, int z) {
        for (int cx = x - 24 >> 4; cx <= x + 24 >> 4; cx++) for (int cz = z - 24 >> 4; cz <= z + 24 >> 4; cz++) {
            LevelChunk chunk = level.getChunk(cx, cz);
            for (BlockPos p : List.copyOf(chunk.getBlockEntities().keySet())) level.removeBlockEntity(p);
            for (int y = GROUND - 12; y <= GROUND + 40; y++) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                BlockState soil = (y > GROUND ? Blocks.AIR : y == GROUND ? Blocks.GRASS_BLOCK : y > GROUND - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
                for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) section.setBlockState(dx, y & 15, dz, soil);
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.allOf(Heightmap.Types.class));
        }
    }

    /** Waits for the ground of a test and for whoever lives there. A test server runs hundreds of ticks a second and the disk does not, so these ticks take as long as ordinary ones. */
    public static void awake(GameTestHelper t, int x, int z) {
        ServerLevel level = t.getLevel();
        boolean here = true;
        for (int cx = x - 24 >> 4; cx <= x + 24 >> 4; cx++) for (int cz = z - 24 >> 4; cz <= z + 24 >> 4; cz++) here &= level.hasChunk(cx, cz) && level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack(cx, cz));
        if (!here) java.util.concurrent.locks.LockSupport.parkNanos(50_000_000L);
        t.assertTrue(here, "The ground of the test has not been loaded");
    }

    public static void held(ServerLevel level, int x, int z, boolean awake) {
        for (int cx = x - 24 >> 4; cx <= x + 24 >> 4; cx++) for (int cz = z - 24 >> 4; cz <= z + 24 >> 4; cz++) level.setChunkForced(cx, cz, awake);
    }

    /** Nothing may hang in the air, stand where it could not, reach out of its place or be a chest without anything in it. Returns how many containers it holds. */
    static int look(ServerLevel level, int x, int z, String name, int half, List<String> faults) { return look(level, x, z, name, half, faults, false); }

    /** With {@code corners} it is enough if blocks touch at an edge, as the loops of a bow do. */
    public static int look(ServerLevel level, int x, int z, String name, int half, List<String> faults, boolean corners) {
        Set<BlockPos> left = new HashSet<>();
        TreeMap<String, Integer> wrong = new TreeMap<>();
        int stocked = 0, wide = 0;
        for (BlockPos p : BlockPos.betweenClosed(x - 24, GROUND + 1, z - 24, x + 24, GROUND + 40, z + 24)) {
            BlockState state = level.getBlockState(p);
            if (state.isAir()) continue;
            left.add(p.immutable());
            wide = Math.max(wide, Math.max(Math.abs(p.getX() - x), Math.abs(p.getZ() - z)));
            if (!state.canSurvive(level, p)) wrong.merge("cannot stay: " + state.getBlock().getName().getString() + " (at " + p.offset(-x, -GROUND, -z).toShortString() + " on " + level.getBlockState(p.below()).getBlock().getName().getString() + " under " + level.getBlockState(p.above()).getBlock().getName().getString() + ")", 1, Integer::sum);
            if (state.getBlock() instanceof WallSignBlock) {
                BlockPos wall = p.relative(state.getValue(WallSignBlock.FACING).getOpposite());
                if (!level.getBlockState(wall).isFaceSturdy(level, wall, state.getValue(WallSignBlock.FACING))) wrong.merge("a sign in front of nothing but " + level.getBlockState(wall).getBlock().getName().getString(), 1, Integer::sum);
            }
            if (state.getBlock() instanceof FenceBlock && level.getBlockState(p.below()).isAir() && Direction.Plane.HORIZONTAL.stream().allMatch(d -> level.getBlockState(p.relative(d)).isAir())) wrong.merge("a post on nothing", 1, Integer::sum);
        }
        for (BlockPos p : BlockPos.betweenClosed(x - 24, GROUND - 12, z - 24, x + 24, GROUND + 40, z + 24)) {
            var entity = level.getBlockEntity(p);
            if (entity instanceof RandomizableContainerBlockEntity box) {
                if (box.getLootTable() == null && box.isEmpty()) wrong.merge("an empty " + level.getBlockState(p).getBlock().getName().getString(), 1, Integer::sum);
                else stocked++;
            } else if (entity instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null) stocked++;
        }
        if (left.isEmpty()) wrong.merge("nothing was built", 1, Integer::sum);
        if (wide > half + 8) wrong.merge("it reaches " + wide + " blocks out", 1, Integer::sum);
        // whatever cannot be reached from the ground over blocks that touch hangs in the air
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        left.stream().filter(p -> p.getY() == GROUND + 1).toList().forEach(open::add);
        open.forEach(left::remove);
        while (!open.isEmpty()) {
            BlockPos at = open.remove();
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (left.remove(next)) open.add(next);
            }
            if (corners) for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos next = p.immutable();
                if (next.distManhattan(at) == 2 && left.remove(next)) open.add(next);
            }
            // a roof of stairs holds together at its edges
            if (level.getBlockState(at).getBlock() instanceof StairBlock) for (Direction d : Direction.Plane.HORIZONTAL) for (int up = -1; up <= 1; up += 2) {
                BlockPos next = at.relative(d).above(up);
                if (left.remove(next)) open.add(next);
            }
        }
        for (BlockPos p : left) wrong.merge("in the air: " + level.getBlockState(p).getBlock().getName().getString() + " (first at " + p.offset(-x, -GROUND, -z).toShortString() + ")", 1, Integer::sum);
        wrong.entrySet().stream().limit(4).forEach(e -> faults.add(name + ": " + e.getKey() + " x" + e.getValue()));
        return stocked;
    }

    private ParishTests() {}
}

package dev.frostbound.castle;

import dev.frostbound.Frostbound;
import dev.frostbound.dev.Feet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every building that is drawn on a {@link Canvas}, gone over block by block: what hangs hangs from something, what stands stands on something, and ladders lead somewhere. */
public final class CanvasTests {
    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("canvas_fixtures", () -> CanvasTests::fixtures);
        tests.register("canvas_ways", () -> CanvasTests::ways);
        tests.register("canvas_wheels", () -> CanvasTests::wheels);
        tests.register("canvas_fountain", () -> CanvasTests::fountain);
        tests.register(bus);
    }

    /** A drawing the way the game sees a world. */
    static final class View implements BlockGetter {
        final Canvas canvas;
        final BlockState[] states;

        View(Canvas canvas) {
            this.canvas = canvas;
            states = BlockSpecs.states(canvas);
        }

        BlockState at(int x, int y, int z) { return states[canvas.cell(x, y, z)]; }

        @Override public BlockState getBlockState(BlockPos p) {
            BlockState s = at(p.getX(), p.getY(), p.getZ());
            return s == null ? Blocks.AIR.defaultBlockState() : s;
        }

        @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
        @Override public BlockEntity getBlockEntity(BlockPos p) { return null; }
        @Override public int getHeight() { return EmptyBlockGetter.INSTANCE.getHeight(); }
        @Override public int getMinY() { return EmptyBlockGetter.INSTANCE.getMinY(); }

        /** Land that the drawing leaves alone may hold anything. */
        boolean sturdy(BlockPos p, Direction face, SupportType how) {
            BlockState s = at(p.getX(), p.getY(), p.getZ());
            return s == null ? canvas.inside(p.getX(), p.getY(), p.getZ()) && p.getY() <= 0 : s.isFaceSturdy(this, p, face, how);
        }
    }

    static Map<String, Canvas> all() {
        var all = new LinkedHashMap<String, Canvas>();
        int seed = 100;
        for (var keep : RaiderCastle.Keep.values()) for (var gate : RaiderCastle.Gate.values()) for (int i = 0; i < 2; i++, seed++) all.put("castle " + seed + " " + keep + " " + gate, new RaiderCastle(seed, keep, gate));
        for (long s : new long[] {1, 327965, -88112233L}) all.put("lighthouse " + s, new LighthouseIsle(s));
        all.put("citadel", new SantaCitadel(false));
        all.put("citadel annex", new SantaCitadel(true));
        all.put("works", new ConfectioneryWorks());
        for (var kind : CloudIsland.Kind.values()) for (int i = 0; i < 3; i++) {
            int radius = 17 + 5 * i;
            try {
                all.put("cloud island " + kind + " " + radius, new CloudIsland(kind, radius, 77 + i, List.of()));
            } catch (RuntimeException tooSmall) {
                Frostbound.LOGGER.info("No {} of {} blocks: {}", kind, radius, tooSmall.toString());
            }
        }
        return all;
    }

    private static boolean upsideDown(BlockState s) { return s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.TOP; }

    private static BlockState opened(BlockState s) { return s != null && s.getBlock() instanceof TrapDoorBlock ? s.setValue(TrapDoorBlock.OPEN, true) : s; }

    private static void fixtures(GameTestHelper t) {
        var faults = new TreeMap<String, List<String>>();
        int ladders = 0, lamps = 0;
        for (var entry : all().entrySet()) {
            var view = new View(entry.getValue());
            var c = view.canvas;
            var wrong = new ArrayList<String>();
            var p = new BlockPos.MutableBlockPos();
            for (int x = -c.reach; x <= c.reach; x++) for (int z = -c.reach; z <= c.reach; z++) for (int y = -c.down; y <= c.up; y++) {
                BlockState s = view.at(x, y, z);
                if (s == null || s.isAir()) continue;
                p.set(x, y, z);
                String what = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + " at " + x + ", " + y + ", " + z;
                if (s.getBlock() instanceof LadderBlock) {
                    ladders++;
                    Direction out = s.getValue(LadderBlock.FACING);
                    if (!view.sturdy(p.relative(out.getOpposite()), out, SupportType.FULL)) wrong.add(what + " facing " + out + " leans on " + view.at(x - out.getStepX(), y, z - out.getStepZ()));
                    BlockState above = view.at(x, y + 1, z);
                    if (above != null && !(above.getBlock() instanceof LadderBlock) && above.isCollisionShapeFullBlock(view, p.above()) && !above.is(BlockTags.ICE)) wrong.add(what + " ends under " + above.getBlock());
                    else if (!BuiltInRegistries.BLOCK.getKey(view.getBlockState(p.relative(out.getOpposite())).getBlock()).getPath().endsWith("bookshelf") && (above == null || !(above.getBlock() instanceof LadderBlock || above.is(BlockTags.ICE)))) {       // a ladder on shelves is for the books
                        int bx = x, by = y, bz = z;                                                          // and one can step off it there
                        var feet = new Feet((dx, dy, dz) -> opened(view.at(bx + dx, by - 2 + dy, bz + dz)), false, 1, 0, 5).from(0, 2, 0);
                        boolean off = false;
                        for (Direction d : Direction.Plane.HORIZONTAL) for (int h = 1; h <= 4; h++) off |= feet.been(d.getStepX(), h, d.getStepZ());
                        if (!off) wrong.add(what + " leads nowhere");
                    }
                } else if (s.getBlock() instanceof LanternBlock) {
                    lamps++;
                    boolean hangs = s.getValue(LanternBlock.HANGING);
                    BlockPos at = hangs ? p.above() : p.below();
                    if (!view.sturdy(at, hangs ? Direction.DOWN : Direction.UP, SupportType.CENTER) && !(view.getBlockState(at).getBlock() instanceof LeavesBlock) && !(hangs && upsideDown(view.getBlockState(at)))) wrong.add(what + (hangs ? " hangs from " : " stands on ") + view.at(at.getX(), at.getY(), at.getZ()));
                } else if (s.getBlock() instanceof ChainBlock && s.getValue(ChainBlock.AXIS) == Direction.Axis.Y) {
                    if (!(view.getBlockState(p.above()).getBlock() instanceof ChainBlock) && view.getBlockState(p.above()).isAir() && view.getBlockState(p.below()).isAir()) wrong.add(what + " is on its own");
                } else if (s.getBlock() instanceof ButtonBlock) {
                    Direction out = switch (s.getValue(ButtonBlock.FACE)) {
                        case FLOOR -> Direction.UP;
                        case CEILING -> Direction.DOWN;
                        case WALL -> s.getValue(ButtonBlock.FACING);
                    };
                    if (!view.sturdy(p.relative(out.getOpposite()), out, SupportType.FULL)) wrong.add(what + " is on nothing");
                }
            }
            if (!wrong.isEmpty()) faults.put(entry.getKey(), wrong);
        }
        StringBuilder text = new StringBuilder();
        faults.forEach((k, v) -> text.append("\n").append(k).append(" (").append(v.size()).append("): ").append(String.join("; ", v.subList(0, Math.min(40, v.size())))));
        Frostbound.LOGGER.info("Fixtures of all drawings, {} ladders and {} lanterns:{}", ladders, lamps, text);
        t.assertTrue(faults.isEmpty(), "Fixtures on nothing in " + faults.keySet() + ", see the log");
        t.succeed();
    }

    /** The fountain of the factory runs on when the game works out its chocolate anew, and runs nowhere else. */
    private static void fountain(GameTestHelper t) {
        var level = t.getLevel();
        var works = new View(new ConfectioneryWorks());
        BlockPos middle = t.absolutePos(new BlockPos(0, 40, 0));
        BlockPos low = new BlockPos(-8, 0, 12), high = new BlockPos(2, 6, 22);
        for (BlockPos p : BlockPos.betweenClosed(low, high)) level.setBlock(middle.offset(p.getX() + 3, p.getY(), p.getZ() - 17), works.getBlockState(p), 2 | 16);
        for (int round = 0; round < 24; round++) for (BlockPos p : BlockPos.betweenClosed(low.offset(3, 0, -17), high.offset(3, 0, -17))) {
            BlockPos at = middle.offset(p);
            BlockState s = level.getBlockState(at);
            if (!s.getFluidState().isEmpty()) s.getFluidState().tick(level, at, s);
        }
        List<String> faults = new ArrayList<>();
        int wet = 0;
        for (BlockPos p : BlockPos.betweenClosed(low, high)) {
            BlockPos at = middle.offset(p.getX() + 3, p.getY(), p.getZ() - 17);
            var drawn = works.getBlockState(p).getFluidState();
            var now = level.getBlockState(at).getFluidState();
            if (!drawn.isEmpty()) wet++;
            if (drawn.getAmount() != now.getAmount() || drawn.isSource() != now.isSource()) faults.add(p.toShortString() + ": drawn " + drawn.getAmount() + ", now " + now.getAmount());
        }
        for (BlockPos p : BlockPos.betweenClosed(low.offset(2, -1, -18), high.offset(4, 1, -16))) level.setBlock(middle.offset(p), Blocks.AIR.defaultBlockState(), 2 | 16);
        t.assertTrue(wet > 12, "Only " + wet + " blocks of chocolate");
        t.assertTrue(faults.isEmpty(), "The fountain changes: " + faults);
        t.succeed();
    }

    private static void ways(GameTestHelper t) {
        List<String> faults = new ArrayList<>();
        for (long seed : new long[] {1, 327965, -88112233L}) {
            var isle = new View(new LighthouseIsle(seed));
            var feet = new Feet(isle::at, false, 72, -20, 100).withoutJumping();
            int[] ship = {LighthouseIsle.SHIP_X, 0, LighthouseIsle.SHIP_Z};
            // from the open deck through the hatch into the hold, up to both high decks and up the mast
            int deck = 7;
            feet.from(ship[0] - 6, ship[1] + deck, ship[2] + 2);
            int[][] goals = {{-10, 2, 0}, {8, 2, 0}, {-10, -3, 0}, {-12, 7, 0}, {13, 7, 0}, {-12, 11, 0}, {14, 11, 1}};
            for (int[] g : goals) if (!feet.near(ship[0] + g[0], ship[1] + g[1], ship[2] + g[2], 2)) faults.add(seed + ": nobody comes to " + g[0] + ", " + g[1] + ", " + g[2] + " of the ship");
            // and from the cave under the lighthouse into its cellar
            var cave = new Feet(isle::at, false, 72, -20, 100).from(0, 2, 16);
            if (!cave.been(0, 14, LighthouseIsle.TZ + 2)) faults.add(seed + ": the ladder from the cave does not lead into the cellar");
        }
        // the Works: from the door of the post up to the clerks and to the forewoman, and up the tower to the loft and to the clock
        var works = new View(new ConfectioneryWorks());
        int[][][] climbs = {{{27, 1, -38}, {31, 6, -34}, {40, 12, -33}}, {{-17, 1, -32}, {-21, 21, -30}, {-19, 32, -32}}};
        for (int[][] c : climbs) {
            var feet = new Feet(works::at, false, 74, -10, 60).withoutJumping().from(c[0][0], c[0][1], c[0][2]);
            for (int i = 1; i < c.length; i++) if (!feet.near(c[i][0], c[i][1], c[i][2], 1)) faults.add("nobody comes from " + java.util.Arrays.toString(c[0]) + " to " + java.util.Arrays.toString(c[i]) + " of the Works");
        }
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    /** Every cogwheel has room to turn, an axle that something carries, and nothing that was built into it later. */
    private static void wheels(GameTestHelper t) {
        var drawings = all();
        drawings.put("sentries", new GiantGift(GiantGift.Kind.SENTRIES, 5));
        List<String> faults = new ArrayList<>();
        int[] seen = {0};
        drawings.forEach((name, canvas) -> {
            for (var w : canvas.wheels) {
                String which = name + ": the wheel at " + w.x() + ", " + w.y() + ", " + w.z();
                seen[0]++;
                if (w.size() == 0) { faults.add(which + " found no room"); continue; }
                if (!w.held()) faults.add(which + " floats");
                Cogwheel.draw(w.size(), (across, up, part) -> {
                    String block = canvas.palette.get(canvas.cell(w.alongX() ? w.x() : w.x() + across, w.y() + up, w.alongX() ? w.z() + across : w.z()));
                    if (block == null || !(block.contains("clockwork_block") || block.contains("stripped_") || block.contains("brass_block"))) faults.add(which + " has " + block + " at " + across + ", " + up);
                });
            }
        });
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.assertTrue(seen[0] >= 12, "Only " + seen[0] + " wheels in all drawings");
        t.succeed();
    }

    private CanvasTests() {}
}

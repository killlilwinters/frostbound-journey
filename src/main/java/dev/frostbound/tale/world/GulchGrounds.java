package dev.frostbound.tale.world;

import dev.frostbound.fair.HolidayFair;
import dev.frostbound.range.RangeModule;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.village.VillageGuards;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;

/** Almond Gulch since everybody has come home: the people, their horses, what they hang up for Christmas, the square, and the ranch and the lookout outside the gates. */
final class GulchGrounds {
    private static final Supplier<Block> POST = () -> Blocks.DARK_OAK_LOG, BEAM = () -> Blocks.STRIPPED_DARK_OAK_LOG, PLANKS = () -> Blocks.SPRUCE_PLANKS, FENCE = () -> Blocks.DARK_OAK_FENCE, LANTERN = () -> Blocks.LANTERN,
        SEAT = () -> Blocks.DARK_OAK_STAIRS, ROOF = () -> Blocks.SPRUCE_STAIRS, ROOF_SLAB = () -> Blocks.SPRUCE_SLAB;

    private GulchGrounds() {}

    // ------------------------------------------------------------------------- what hangs on walls
    /** Whatever hangs flat on a wall and looks {@code out}. Only where there is a wall. */
    static void hang(Brush b, BlockPos at, Direction out, Supplier<? extends Block> what) {
        if (b.isOpen(at) && b.get(at).isAir() && b.get(at.relative(out.getOpposite())).canOcclude()) b.force(at, what.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out));
    }

    static void wreath(Brush b, BlockPos at, Direction out) {
        hang(b, at, out, ModBlocks.EVERGREEN_WREATH);
    }

    static void garland(Brush b, BlockPos at, Direction out) {
        hang(b, at, out, () -> CocoaValley.garland(out).getBlock());
    }

    /** A lantern over {@code at}, right there if something holds it, or on a chain from whatever ceiling there is above. */
    static void lamp(Brush b, BlockPos at) {
        int up = 0;
        while (up < 6 && b.get(at.above(up + 1)).isAir()) up++;
        if (b.get(at).isAir()) b.hang(at.above(up), up, LANTERN);
    }

    /** Lamps on a wire under a beam or the edge of a roof, on the side {@code d} of their block. */
    static void lights(Brush b, BlockPos at, Direction d, boolean coloured) {
        if (!b.isOpen(at) || !b.get(at).isAir() || !b.get(at.above()).canOcclude() && !(b.get(at.above()).getBlock() instanceof net.minecraft.world.level.block.StairBlock)) return;
        b.force(at, (coloured ? ModBlocks.COLORED_STRING_LIGHTS : ModBlocks.STRING_LIGHTS).get().defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true));
    }

    /** A decorated spruce, {@code high} blocks from the floor to its lamp, and what lies under it. */
    static void tree(Plan p, int u, int v, int y, int high, double wide, int gifts) {
        Brush b = p.b;
        BlockState needles = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int bare = high > 6 ? 2 : 1;
        for (int k = 0; k < high; k++) {
            p.put(u, v, y + k, Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            if (k < bare) continue;
            // skirts: each a little narrower than the one below, and drawn in where the next one begins
            double t = (k - bare) / (double) (high - bare), r = wide * (1 - t) + 0.55 - ((k - bare) % 2 == 1 ? 0.8 : 0);
            int far = (int) Math.ceil(r);
            for (int du = -far; du <= far; du++) for (int dv = -far; dv <= far; dv++) {
                double d = Math.hypot(du, dv);
                if (d < 0.5 || d > r + 0.25) continue;
                boolean tip = d > r - 0.9;
                p.open(u + du, v + dv, y + k, tip && b.chance(0.24) ? ModBlocks.ORNAMENT_SPRUCE_LEAVES.get().defaultBlockState()
                    : b.chance(0.13) ? ModBlocks.FAIRY_LIGHT_SPRUCE_LEAVES.get().defaultBlockState() : needles);
            }
        }
        p.put(u, v, y + high, needles);
        p.put(u, v, y + high + 1, ModBlocks.STAR_LANTERN);
        int[][] round = {{1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 1}, {-1, 2}};
        int start = b.in(0, round.length - 1);
        for (int k = 0, left = gifts; k < round.length && left > 0; k++) {
            int[] at = round[(start + k * 3) % round.length];
            BlockPos q = p.at(u + at[0], v + at[1], y);
            if (!b.isOpen(q) || !b.get(q.below()).canOcclude()) continue;
            present(b, q);
            left--;
        }
    }

    /** What lies under a tree: a box, or now and then a porcelain angel, turned any way at all. */
    static void present(Brush b, BlockPos at) {
        if (b.chance(0.25)) b.force(at, ModBlocks.PORCELAIN_ANGEL.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ROTATION_16, b.in(0, 15)));
        else b.force(at, PipeWorks.gift(b.random()));
    }

    static void snowman(Brush b, BlockPos at, Direction look) {
        if (b.isOpen(at) && b.get(at.below()).canOcclude()) b.force(at, HolidayFair.FESTIVE_SNOWMAN.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, look));
    }

    static BlockState water(int level) {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, level);
    }

    /** A bed whose head is one step {@code d} from its foot. */
    static void bed(House h, int u, int v, int y, Direction d, DyeColor color) {
        BlockState bed = Blocks.BED.pick(color).defaultBlockState().setValue(BedBlock.FACING, d);
        Plan p = h.p;
        int du = d == p.right ? 1 : d == p.right.getOpposite() ? -1 : 0, dv = d == p.ahead ? 1 : d == p.ahead.getOpposite() ? -1 : 0;
        h.keep(u, v, y, bed.setValue(BedBlock.PART, BedPart.FOOT));
        h.keep(u + du, v + dv, y, bed.setValue(BedBlock.PART, BedPart.HEAD));
    }

    // ------------------------------------------------------------------------- who lives here
    /** Somebody with a trade of their own. They know it already, so that nobody becomes a fisherman because a barrel stands closer than their own desk. */
    static void resident(Brush b, BlockPos at, ResourceKey<VillagerProfession> trade) {
        Villager who = EntityTypes.VILLAGER.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (!settle(b, at, who)) return;
        who.setVillagerData(who.getVillagerData().withProfession(b.level().registryAccess(), trade));
        if (trade != VillagerProfession.NONE) who.setVillagerXp(1);
        b.level().addFreshEntityWithPassengers(who);
    }

    static void child(Brush b, BlockPos at) {
        Villager who = EntityTypes.VILLAGER.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (!settle(b, at, who)) return;
        who.setAge(-24000);
        b.level().addFreshEntityWithPassengers(who);
    }

    private static boolean settle(Brush b, BlockPos at, Mob who) {
        if (who == null || !b.isOpen(at) || !b.isOpen(at.above()) || !b.reach(at) || !b.get(at.below()).canOcclude()) return false;
        who.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, b.random().nextFloat() * 360, 0);
        who.finalizeSpawn(b.level(), b.level().getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        return true;
    }

    /** The guard in the hat and the duster coat. */
    private static void guard(Brush b, BlockPos at) {
        IronGolem golem = EntityTypes.IRON_GOLEM.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (!settle(b, at, golem)) return;
        VillageGuards.dress(golem, VillageGuards.CANYON);
        b.level().addFreshEntityWithPassengers(golem);
    }

    /** A horse, tied to the fence at {@code rail} unless that is null. */
    static void horse(Brush b, BlockPos at, BlockPos rail) {
        Horse horse = EntityTypes.HORSE.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (!settle(b, at, horse)) return;
        horse.setPersistenceRequired();
        if (rail != null) {
            horse.setAge(0);
            horse.setLeashedTo(new LeashFenceKnotEntity(b.level().getLevel(), rail), false);                 // the knot itself is tied when the chunk is loaded
        }
        b.level().addFreshEntityWithPassengers(horse);
    }

    // ------------------------------------------------------------------------- the lanes outside
    /** A stretch of the lane from the gate to whatever lies outside, with a lamp now and then. */
    static Town.Part lane(int number) {
        return (p, b, s) -> {
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
                double d = Math.hypot(u, v);
                if (d > 1.9 || d > 1.2 && b.chance(0.35)) continue;
                BlockPos q = p.at(u, v, 0);
                int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
                if (g == Settlement.NONE || Math.abs(g - p.o.getY()) > 2 || !Praline.rock(b.get(q.atY(g))) && !b.get(q.atY(g)).is(net.minecraft.tags.BlockTags.DIRT) && !b.get(q.atY(g)).is(Blocks.SNOW_BLOCK)) continue;
                b.force(q.atY(g), (b.chance(0.2) ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState());
                if (b.isOpen(q.atY(g + 1))) b.force(q.atY(g + 1), Brush.AIR);
            }
            if (number % 6 != 2) return;
            BlockPos q = p.at(b.chance(0.5) ? 2 : -2, 2, 0);
            int g = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (g == Settlement.NONE || Math.abs(g - p.o.getY()) > 2 || b.get(q.atY(g)).is(Blocks.DIRT_PATH)) return;
            for (int y = 1; y <= 2; y++) b.open(q.atY(g + y), FENCE);
            b.open(q.atY(g + 3), LANTERN);
        };
    }

    // ------------------------------------------------------------------------- the square
    /** A well under a roof, a spruce with presents, two stalls and the bell. It reaches from the street to the bank, or to where the sluices begin. */
    static void square(Plan p, Brush b, Settlement.Site s) {
        int deep = Math.min(AlmondGulch.bank(s, 0) - 2, 17) - 9;
        Town.terrace(p, -8, -5, 8, deep);
        for (int u = -8; u <= 8; u++) for (int v = -5; v <= deep; v++) {
            double d = Math.hypot(u * 0.8, v);
            if (b.chance(d < 3 ? 0.95 : 0.8 - d * 0.03)) p.put(u, v, 0, b.chance(d < 3.2 ? 0.45 : 0.15) ? Praline.MILK.get() : b.chance(0.75) ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT);
        }
        well(p, b);
        int side = (s.seed() & 2) == 0 ? 1 : -1;                                                          // on which hand the tree stands
        int back = Math.min(deep - 1, 1);
        tree(p, side * 5, back, 1, 8, 2.6, 5);
        stall(p, b, -side * 6, -3, side, true);
        if (deep >= 3) stall(p, b, -side * 6, 2, side, false);
        // the bell on its stone; everybody runs when it rings
        p.put(side * 3, -4, 1, Praline.MILK);
        p.put(side * 3, -4, 2, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, p.ahead).setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR));
        // where Big Dolores used to sit on Sundays
        p.put(-side * 2, deep, 1, Praline.WHITE);
        p.put(-side * 2, deep, 2, Blocks.CARPET.pick(DyeColor.RED));
        p.put(-side * 3, deep, 0, Praline.MILK);
        p.open(-side * 3, deep, 1, Plan.candles(3));
        Clutter.sign(b, p.at(-side * 2, deep - 1, 1), p.ahead.getOpposite(), "gulch.sunday");
        snowman(b, p.at(-side * 2, -4, 1), p.ahead.getOpposite());
        for (int u = -8; u <= 8; u += 16) for (int v : new int[] {-5, deep}) for (int y = 1; y <= 3; y++) p.open(u, v, y, y == 3 ? LANTERN : FENCE);
        p.open(side * 8, -1, 1, Brush.stairs(SEAT, side > 0 ? p.right : p.right.getOpposite(), false));
        p.open(side * 8, 0, 1, Brush.stairs(SEAT, side > 0 ? p.right : p.right.getOpposite(), false));
        guard(b, p.at(side * 2, -2, 1));
        resident(b, p.at(0, -3, 1), VillagerProfession.MASON);
        resident(b, p.at(-side * 2, 1, 1), VillagerProfession.NONE);
        child(b, p.at(side * 2, 2 < deep ? 2 : 0, 1));
        child(b, p.at(-side * 3, -1, 1));
    }

    private static void well(Plan p, Brush b) {
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
            boolean mid = u == 0 && v == 0;
            for (int y = -2; y <= 0; y++) p.put(u, v, y, mid && y > -2 ? Blocks.WATER : Blocks.COBBLESTONE);
            if (mid) p.put(u, v, 1, Brush.AIR);
            else p.put(u, v, 1, u != 0 && v != 0 ? Blocks.COBBLESTONE : b.chance(0.5) ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE);
        }
        for (int u = -1; u <= 1; u += 2) for (int y = 2; y <= 3; y++) p.put(u, 0, y, FENCE);
        for (int u = -2; u <= 2; u++) {
            p.put(u, 0, 5, Plan.slab(ROOF_SLAB, false));
            p.put(u, 0, 4, PLANKS);
            for (int v = -1; v <= 1; v += 2) p.put(u, v, 4, Brush.stairs(ROOF, v < 0 ? p.ahead : p.ahead.getOpposite(), false));
            b.snow(p.at(u, 0, 5));
        }
        p.put(0, 0, 3, Brush.CHAIN);
        p.put(0, 0, 2, Plan.hung(LANTERN));
        for (int k = -1; k <= 1; k++) {
            garland(b, p.at(k, 2, 1), p.ahead);
            garland(b, p.at(k, -2, 1), p.ahead.getOpposite());
            garland(b, p.at(2, k, 1), p.right);
            garland(b, p.at(-2, k, 1), p.right.getOpposite());
        }
    }

    /** Three posts wide, a striped awning, and on the counter what the canyon gives. {@code to}: the side it sells to, 1 to the right. */
    private static void stall(Plan p, Brush b, int u, int v, int to, boolean food) {
        Direction out = to > 0 ? p.right : p.right.getOpposite();
        for (int k = -1; k <= 1; k++) {
            p.put(u + to, v + k, 1, k == 0 ? Plan.slab(ROOF_SLAB, true) : Clutter.barrel(out));
            for (int w = -1; w <= 1; w++) p.put(u + w, v + k, 4, k == 0 ? Blocks.WOOL.pick(food ? DyeColor.RED : DyeColor.GREEN) : Blocks.WOOL.pick(DyeColor.WHITE));
            p.open(u - to, v + k, 1, k == 0 ? Clutter.crate() : b.chance(0.5) ? Blocks.HAY_BLOCK.defaultBlockState() : Clutter.barrel(Direction.UP));
        }
        for (int k = -1; k <= 1; k += 2) for (int w = -1; w <= 1; w += 2) for (int y = 2; y <= 3; y++) p.put(u + w, v + k, y, FENCE);
        for (int k = -1; k <= 1; k += 2) p.put(u - to, v + k, 1, FENCE);
        p.open(u + to, v, 2, food ? Blocks.CAKE.defaultBlockState() : CocoaValley.mugs(b, true));
        p.open(u, v + 1, 1, food ? Blocks.COMPOSTER : Blocks.STONECUTTER);
        lamp(b, p.at(u, v, 3));
        resident(b, p.at(u, v, 1), food ? VillagerProfession.FARMER : VillagerProfession.CARTOGRAPHER);
    }

    // ------------------------------------------------------------------------- the ranch
    /** Open stalls to both sides of a gabled barn, their backs to the cliff; in front a corral, and beside it the yard with the wagon. */
    static void ranch(Plan from, Brush here, GulchOutskirts.Place place, int size) {
        BlockPos o = from.o.above(place.floor());
        Direction look = from.ahead;
        for (int k = 0; k < place.look(); k++) look = look.getClockWise();
        Brush b = here.moved(o);
        Plan p = new Plan(b, o, look);
        int h = size, back = -h + 1, front = back + 4;
        Town.terrace(p, -h - 1, -h, h + 1, h + 1);
        for (int u = -h; u <= h; u++) for (int v = -h; v <= h; v++) if (b.get(p.at(u, v, 0)).canOcclude())
            if (b.chance(0.85)) p.put(u, v, 0, b.any(Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.PACKED_MUD, Blocks.GRAVEL));
        new House(p, AlmondGulch.style(PLANKS)).iced().lived().low().shed(-h + 1, back, h - 1, front).raise();
        new House(p, AlmondGulch.style(PLANKS)).iced().lived().wing(-3, back, 3, front + 2, 1, false, true).raise();
        // the ground inside is trodden earth and straw; the back and the ends are boarded up
        for (int u = -h + 1; u <= h - 1; u++) for (int v = back; v <= front + 2; v++) {
            boolean in = Math.abs(u) <= 3 || v <= front;
            if (!in) continue;
            p.put(u, v, 0, b.chance(0.3) ? Blocks.HAY_BLOCK : b.chance(0.5) ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT);
            boolean wall = v == back || Math.abs(u) == h - 1 && v < front || Math.abs(u) == 3 && v < front;
            if (wall) for (int y = 1; y <= 3; y++) if (b.get(p.at(u, v, y)).isAir()) p.put(u, v, y, y == 1 ? Praline.MILK.get() : Blocks.SPRUCE_PLANKS);
        }
        for (int side = -1; side <= 1; side += 2) {
            int in = 4, out = h - 2, split = h >= 10 ? 6 : 99;
            for (int u = in; u <= out; u++) {
                boolean gate = u == in || u == split + 2;
                p.open(side * u, front, 1, gate ? AlmondGulch.facing(Blocks.DARK_OAK_FENCE_GATE, p.ahead) : FENCE.get().defaultBlockState());
                lights(b, p.at(side * u, front, 3), p.ahead, false);
            }
            if (split < 99) for (int v = back + 1; v < front; v++) p.open(side * split, v, 1, FENCE);
            for (int stall = 0; stall < (split < 99 ? 2 : 1); stall++) {
                int u0 = stall == 0 ? in : split + 1;
                p.put(side * u0, back + 1, 1, Blocks.HAY_BLOCK);
                p.put(side * (u0 + 1), back + 1, 1, water(3));
                if (stall == 0 || side > 0) horse(b, p.at(side * u0, back + 2, 1), null);
            }
            wreath(b, p.at(side * 3, front + 3, 2), p.ahead);
            wreath(b, p.at(side * (h - 1), front + 1, 2), p.ahead);
            lamp(b, p.at(side * 2, front + 3, 3));
        }
        // the barn: what belongs to a horse, and somebody who shoes it
        for (int u = -2; u <= 2; u++) garland(b, p.at(u, front + 3, 4), p.ahead);
        p.put(-2, back + 1, 1, Clutter.barrel(Direction.UP));
        b.stock(p.at(-2, back + 1, 1), "gulch_ranch");
        p.put(-2, back + 2, 1, Blocks.HAY_BLOCK);
        p.put(-2, back + 1, 2, Blocks.HAY_BLOCK);
        p.put(-1, back + 1, 1, Blocks.HAY_BLOCK);
        p.put(2, back + 1, 1, AlmondGulch.facing(Blocks.ANVIL, p.ahead));
        p.put(2, back + 2, 1, Blocks.SMITHING_TABLE);
        p.put(1, back + 1, 1, water(2));
        p.put(2, back + 3, 1, Clutter.crate());
        Clutter.plaque(b, p.at(0, back + 1, 2), p.ahead, "gulch.ranch_barn");
        lamp(b, p.at(0, back + 3, 4));
        resident(b, p.at(0, back + 3, 1), VillagerProfession.LEATHERWORKER);
        // the corral
        int c0 = h >= 10 ? 0 : 1, v0 = front + 4;
        for (int u = c0; u <= h; u++) for (int v = v0; v <= h; v++) {
            boolean rim = u == c0 || u == h || v == v0 || v == h;
            if (rim) p.put(u, v, 1, u == c0 && v == v0 + 2 ? AlmondGulch.facing(Blocks.DARK_OAK_FENCE_GATE, p.right) : FENCE.get().defaultBlockState());
            else if (b.isOpen(p.at(u, v, 1)) && !b.get(p.at(u, v, 1)).isAir()) p.clear(u, v, 1);
        }
        for (int u : new int[] {c0, h}) for (int v : new int[] {v0, h}) {
            p.put(u, v, 2, FENCE);
            p.put(u, v, 3, LANTERN);
        }
        p.put(h - 1, h - 1, 1, Blocks.HAY_BLOCK);
        p.put(h - 1, h - 1, 2, Blocks.HAY_BLOCK);
        p.put(h - 2, h - 1, 1, Blocks.HAY_BLOCK);
        p.put(c0 + 1, h - 1, 1, water(3));
        p.put(c0 + 2, h - 1, 1, water(3));
        for (int k = 0; k < (h >= 10 ? 4 : 2); k++) horse(b, p.at(b.in(c0 + 2, h - 2), b.in(v0 + 2, h - 3), 1), null);
        // the yard
        Clutter.cart(p, -h + 3, h - 1, 1, true);
        int y0 = h - 6;
        for (int u = -h + 2; u <= -h + 3; u++) for (int v = y0 - 1; v <= y0; v++) p.put(u, v, 1, Brush.pillar(() -> Blocks.HAY_BLOCK, b.chance(0.5) ? Direction.Axis.Y : p.right.getAxis()));
        present(b, p.at(-h + 2, y0, 2));
        if (b.chance(0.6)) present(b, p.at(-h + 3, y0 - 1, 2));
        p.open(-h + 1, y0, 1, Blocks.COMPOSTER);
        snowman(b, p.at(-4, front + 4, 1), p.ahead);
        for (int u = -4; u <= -1; u += 3) for (int y = 1; y <= 4; y++) p.put(u, h, y, Brush.pillar(POST, Direction.Axis.Y));
        for (int u = -5; u <= 0; u++) {
            p.put(u, h, 5, Brush.pillar(BEAM, p.right.getAxis()));
            b.snow(p.at(u, h, 5));
        }
        for (int u = -3; u <= -2; u++) p.put(u, h, 4, PLANKS);
        Clutter.plaque(b, p.at(-3, h + 1, 4), p.ahead, "gulch.ranch");
        wreath(b, p.at(-4, h + 1, 3), p.ahead);
        wreath(b, p.at(-1, h + 1, 3), p.ahead);
        for (int u = -h; u <= -5; u++) p.open(u, h, 1, FENCE);
    }

    // ------------------------------------------------------------------------- the lookout
    /** Four posts on cobble, a ladder, a roof and a bell. Nobody stands up there. Whoever does has a good view of the canyon and nothing to hide behind but a rail. */
    static void lookout(Plan from, Brush here, GulchOutskirts.Place place) {
        BlockPos o = from.o.above(place.floor());
        Brush b = here.moved(o);
        Plan p = new Plan(b, o, from.ahead);
        Town.terrace(p, -4, -4, 4, 4);
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2;
            b.footing(p.at(u, v, 0), 6, () -> Blocks.COBBLESTONE.defaultBlockState());
            p.put(u, v, 0, Blocks.COBBLESTONE);
            p.put(u, v, 1, b.chance(0.25) ? Blocks.STONE : Blocks.COBBLESTONE);
            if (b.chance(0.4) && !corner && !(u == 0 && v == 1)) p.put(u, v, 2, Plan.slab(() -> Blocks.COBBLESTONE_SLAB, false));
            if (corner) for (int y = 2; y <= 9; y++) p.put(u, v, y, Brush.pillar(POST, Direction.Axis.Y));
        }
        for (int y = 1; y <= 9; y++) p.put(0, 1, y, Brush.pillar(BEAM, Direction.Axis.Y));                      // what the ladder leans against
        for (int y = 2; y <= 10; y++) p.put(0, 2, y, Plan.ladder(p.ahead));
        for (int side = -1; side <= 1; side += 2) for (int k = -1; k <= 1; k++) {                              // braces
            p.put(side * 2, k, 6, FENCE);
            p.put(k, -2, 6, FENCE);
        }
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            if (u == 0 && v == 2) continue;
            p.put(u, v, 10, Math.max(Math.abs(u), Math.abs(v)) == 3 ? Plan.slab(() -> Blocks.DARK_OAK_SLAB, true) : PLANKS.get().defaultBlockState());
            boolean rim = Math.max(Math.abs(u), Math.abs(v)) == 3;
            if (rim) p.put(u, v, 11, FENCE);
            if (Math.abs(u) == 3 && Math.abs(v) == 3) for (int y = 12; y <= 13; y++) p.put(u, v, y, FENCE);
        }
        p.put(0, 1, 10, PLANKS);
        for (int r = 4; r >= 0; r--) for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {                // the roof, a flat pyramid
            if (Math.max(Math.abs(u), Math.abs(v)) != r) continue;
            int y = 14 + (4 - r) / 2;
            boolean half = (4 - r) % 2 == 0;
            p.put(u, v, y, Plan.slab(ROOF_SLAB, !half));
            if (r == 4) b.snow(p.at(u, v, y));
        }
        p.put(0, 0, 15, PLANKS);
        for (int v = -2; v <= 2; v += 2) for (int u = -3; u <= 3; u++) p.put(u, v, 14, Brush.pillar(BEAM, p.right.getAxis()));
        p.put(0, 0, 13, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, p.ahead).setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
        for (int u = -3; u <= 3; u += 6) for (int v = -3; v <= 3; v += 6) lamp(b, p.at(u - Integer.signum(u), v - Integer.signum(v), 13));
        p.put(-2, -2, 11, Clutter.barrel(Direction.UP));
        b.stock(p.at(-2, -2, 11), "gulch_lookout");
        p.open(2, -2, 11, Blocks.HAY_BLOCK);
        Clutter.sign(b, p.at(-2, 0, 11), p.right, "gulch.lookout");
        wreath(b, p.at(-2, 3, 4), p.ahead);
        wreath(b, p.at(2, 3, 4), p.ahead);
        // whoever has had enough of the wind sits down here
        p.open(4, 1, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        for (int k = 0; k < 3; k++) p.open(4, -2 - k + 1, 1, Blocks.CARPET.pick(k % 2 == 0 ? DyeColor.RED : DyeColor.YELLOW));
        p.open(4, 3, 1, Brush.pillar(() -> Blocks.STRIPPED_SPRUCE_LOG, p.right.getAxis()));
        p.open(-4, 0, 1, Clutter.barrel(Direction.UP));
        p.open(-4, 1, 1, Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
        p.open(-4, 2, 1, Brush.pillar(() -> Blocks.SPRUCE_LOG, p.ahead.getAxis()));
    }

    // ------------------------------------------------------------------------- the range
    private static Plan at(Plan from, Brush here, GulchOutskirts.Place place) {
        BlockPos o = from.o.above(place.floor());
        Direction look = from.ahead;
        for (int k = 0; k < place.look(); k++) look = look.getClockWise();
        return new Plan(here.moved(o), o, look);
    }

    /** A long counter under an awning, looking out at the cliffs. The bell stands at one end of it, out of the way of the arrows. Behind it there is room for everybody who comes to watch. */
    static void range(Plan from, Brush here, GulchOutskirts.Place place) {
        Plan p = at(from, here, place);
        Brush b = p.b;
        Direction back = p.ahead.getOpposite();
        Town.terrace(p, -7, -5, 7, 3);
        for (int u = -7; u <= 7; u++) for (int v = -5; v <= 3; v++) {
            boolean boards = Math.abs(u) <= 6 && v >= -2 && v <= 2;
            if (boards) p.put(u, v, 0, PLANKS);
            else if (b.chance(0.7) && b.get(p.at(u, v, 0)).canOcclude()) p.put(u, v, 0, b.chance(0.6) ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT);
            for (int y = 1; y <= 5; y++) if (boards) p.clear(u, v, y);
        }
        // the counter: casks at its ends, boards between them, and a flap where one gets through
        for (int u = -5; u <= 5; u++) p.put(u, 2, 1, Math.abs(u) == 5 || u == 0 || Math.abs(u) == 2 ? Brush.pillar(POST, p.right.getAxis()) : Plan.slab(ROOF_SLAB, true));
        for (int u = -6; u <= 6; u += 4) for (int v = -2; v <= 2; v += 4) for (int y = 1; y <= 3; y++) if (v < 0 || Math.abs(u) == 6) p.put(u, v, y,     // nothing between the archer and the cliffs
            y == 1 || Math.abs(u) == 6 ? Brush.pillar(POST, Direction.Axis.Y) : FENCE.get().defaultBlockState());
        for (int u = -7; u <= 7; u++) for (int v = -3; v <= 3; v++) {                                          // a striped awning, higher at the back
            boolean rim = v == 3 || v == -3 || Math.abs(u) == 7;
            BlockState cloth = Blocks.WOOL.pick(Math.floorMod(u, 4) < 2 ? DyeColor.ORANGE : DyeColor.YELLOW).defaultBlockState();
            if (Math.abs(v) <= 2 && Math.abs(u) <= 6) p.put(u, v, 4, v == 2 || v == -2 ? Brush.pillar(BEAM, p.right.getAxis()) : cloth);
            else if (rim) p.put(u, v, 4, Plan.slab(ROOF_SLAB, true));
            if (Math.abs(v) <= 2) b.snow(p.at(u, v, 4));
        }
        for (int u = -5; u <= 5; u++) lights(b, p.at(u, 2, 3), p.ahead, true);
        for (int u = -4; u <= 4; u += 4) lamp(b, p.at(u, 0, 3));
        p.put(-4, 2, 2, RangeModule.BELL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, back));
        Clutter.sign(b, p.at(-3, 2, 2), back, "gulch.range_best");
        Clutter.sign(b, p.at(-5, 2, 2), back, "gulch.range_rounds");
        p.open(5, 2, 2, CocoaValley.mugs(b, true));
        p.open(4, 2, 2, Plan.candles(3));
        // a wall of boards at one end: what one ought to know
        for (int v = -1; v <= 1; v++) for (int y = 1; y <= 3; y++) p.put(-6, v, y, y == 3 ? Brush.pillar(BEAM, p.ahead.getAxis()) : PLANKS.get().defaultBlockState());
        Clutter.plaque(b, p.at(-5, 1, 2), p.right, "gulch.range_rules");
        Clutter.plaque(b, p.at(-5, -1, 2), p.right, "gulch.range_prize");
        wreath(b, p.at(-5, 0, 2), p.right);
        // the other end belongs to whoever keeps the arrows
        p.put(6, 1, 1, Blocks.FLETCHING_TABLE);
        p.put(6, 0, 1, Clutter.barrel(p.right.getOpposite()));
        p.put(6, -1, 1, Clutter.crate());
        p.put(6, -1, 2, Clutter.barrel(p.right.getOpposite()));
        b.stock(p.at(6, 0, 1), "gulch_range");
        for (int y = 1; y <= 3; y++) p.put(6, -2, y, Brush.pillar(POST, Direction.Axis.Y));
        resident(b, p.at(4, 0, 1), VillagerProfession.FLETCHER);
        // for those who watch
        for (int u : new int[] {-3, -2, 1, 2}) p.open(u, -4, 1, Brush.stairs(SEAT, p.ahead, false));
        p.open(-1, -4, 1, Clutter.barrel(Direction.UP));
        p.open(-1, -4, 2, CocoaValley.mugs(b, true));
        p.open(4, -4, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        resident(b, p.at(0, -3, 1), VillagerProfession.NONE);
        // to warm up with: a butt of straw, no bell, no prize
        for (int v = -4; v <= -3; v++) {
            p.put(-7, v, 1, Brush.pillar(() -> Blocks.HAY_BLOCK, p.right.getAxis()));
            p.put(-7, v, 2, v == -4 ? Blocks.TARGET.defaultBlockState() : Brush.pillar(() -> Blocks.HAY_BLOCK, p.ahead.getAxis()));
        }
        snowman(b, p.at(6, -4, 1), p.ahead);
        // a false front like those in the street, toward whoever comes from the town
        for (int u = -5; u <= 5; u++) for (int y = 5; y <= (Math.abs(u) <= 2 ? 7 : 6); y++) {
            boolean rim = Math.abs(u) == 5 || Math.abs(u) == 2 && y == 7;
            p.put(u, -3, y, rim ? Brush.pillar(POST, Direction.Axis.Y) : PLANKS.get().defaultBlockState());
        }
        for (int u = -6; u <= 6; u++) {
            int y = Math.abs(u) <= 3 ? 8 : 7;
            if (Math.abs(u) == 3) continue;
            if (Math.abs(u) != 6) p.put(u, -3, y, Plan.slab(ROOF_SLAB, false));
            if (Math.abs(u) != 6) b.snow(p.at(u, -3, y));
        }
        p.put(0, -3, 6, Blocks.TARGET);
        for (int side = -1; side <= 1; side += 2) {
            Clutter.plaque(b, p.at(side, -4, 6), back, "gulch.range");
            wreath(b, p.at(side * 3, -4, 6), back);
        }
    }

    /** A post at the edge of the line of fire with a lamp on it that says how far it is, and a piece of the fence that keeps the cattle out. */
    static void mark(Plan from, Brush b, GulchOutskirts.Place range, int paces) {
        Direction look = from.ahead;
        for (int k = 0; k < range.look(); k++) look = look.getClockWise();
        BlockPos o = from.o;
        int g = b.ground(o.getX(), o.getZ(), Settlement.NONE);
        if (g == Settlement.NONE || !b.level().getFluidState(o.atY(g + 1)).isEmpty() || !b.isOpen(o.atY(g + 1))) return;
        BlockPos foot = o.atY(g + 1);
        b.force(foot, Brush.pillar(POST, Direction.Axis.Y));
        b.force(foot.above(), Brush.pillar(POST, Direction.Axis.Y));
        Clutter.plaque(b, foot.above().relative(look.getOpposite()), look.getOpposite(), "gulch.paces_" + paces);
        b.force(foot.above(2), LANTERN.get().defaultBlockState());
        for (int k = -2; k <= 2; k++) {
            BlockPos at = o.relative(look, k);
            int h = b.ground(at.getX(), at.getZ(), Settlement.NONE);
            if (k == 0 || h == Settlement.NONE || Math.abs(h - g) > 1 || b.chance(0.25)) continue;
            if (b.isOpen(at.atY(h + 1)) && b.level().getFluidState(at.atY(h + 1)).isEmpty()) b.force(at.atY(h + 1), FENCE.get().defaultBlockState());
        }
    }

    /** Nine figures in a row on a beam between two posts. One of them stands at a time, and so it seems to run. */
    static void rail(Plan from, Brush here, GulchOutskirts.Place place) {
        Plan p = at(from, here, place);
        Brush b = p.b;
        for (int side = -5; side <= 5; side += 10) {
            for (int y = 5; y > -14; y--) {                                                                    // down to the ground, or to the bed of the river
                BlockPos q = p.at(side, 0, y);
                if (y < 4 && !b.isOpen(q) && b.level().getFluidState(q).isEmpty() && b.get(q).canOcclude()) break;
                b.force(q, Brush.pillar(POST, Direction.Axis.Y));
            }
            p.put(side, 0, 6, LANTERN);
        }
        for (int u = -4; u <= 4; u++) {
            p.put(u, 0, 3, Brush.pillar(BEAM, p.right.getAxis()));
            p.put(u, 0, 4, RangeModule.TARGET.get().looking(p.ahead.getOpposite(), u + 4));
            p.put(u, 1, 4, PLANKS);                                                                            // boards that catch what misses
            p.put(u, 1, 5, Plan.slab(ROOF_SLAB, false));
            b.snow(p.at(u, 1, 5));
        }
        for (int u = -4; u <= 4; u++) p.put(u, 1, 3, Plan.slab(ROOF_SLAB, true));
    }

    /** One figure somewhere on the cliffs or by the river, on whatever there is, turned to the counter as far as a block can be turned. */
    static void target(Plan from, Brush b, Settlement.Site s, GulchOutskirts.Place range, int[] own, int figure) {
        int du = range.u() - own[0], dv = range.v() - own[1];
        Direction look = Math.abs(du) > Math.abs(dv) ? du > 0 ? s.side() : s.side().getOpposite() : dv > 0 ? s.front() : s.front().getOpposite();
        BlockPos at = from.o;
        int g = b.ground(at.getX(), at.getZ(), Settlement.NONE);
        if (g == Settlement.NONE) return;
        BlockPos foot = at.atY(g + 1);
        while (!b.level().getFluidState(foot).isEmpty() && foot.getY() < g + 12) {                             // a pole that stands in the river
            b.force(foot, Brush.pillar(POST, Direction.Axis.Y));
            foot = foot.above();
        }
        if (!b.isOpen(foot) || !b.isOpen(foot.above())) return;
        boolean dry = foot.getY() == g + 1;
        int stand = dry ? figure % 6 : 0;
        BlockState hay = Brush.pillar(() -> Blocks.HAY_BLOCK, look.getAxis());
        switch (stand) {
            case 1 -> b.force(foot, Clutter.barrel(Direction.UP));
            case 2 -> b.force(foot, hay);
            case 4 -> b.force(foot, Brush.pillar(() -> Blocks.SPRUCE_LOG, Direction.Axis.Y));
            case 5 -> {                                                                                       // on a pole, where one does not look for it
                b.force(foot, FENCE.get().defaultBlockState());
                b.force(foot.above(), FENCE.get().defaultBlockState());
                b.force(foot.above(2), PLANKS.get().defaultBlockState());
            }
            default -> {}
        }
        if (stand != 0 && stand != 3) foot = foot.above(stand == 5 ? 3 : 1);
        b.force(foot, RangeModule.TARGET.get().looking(look, figure));
        for (Direction side : new Direction[] {look.getClockWise(), look.getCounterClockWise()}) {             // what it hides between, never in front of it
            BlockPos q = at.relative(side);
            int h = b.ground(q.getX(), q.getZ(), Settlement.NONE);
            if (!dry || h != g || !b.isOpen(q.atY(h + 1)) || !b.chance(0.7)) continue;
            BlockState thing = switch (stand) {
                case 0 -> FENCE.get().defaultBlockState();
                case 2 -> hay;
                case 3 -> b.chance(0.5) ? Clutter.crate() : Clutter.barrel(Direction.UP);
                case 4 -> Brush.pillar(() -> Blocks.SPRUCE_LOG, look.getAxis());
                default -> null;
            };
            if (thing != null) b.force(q.atY(h + 1), thing);
        }
        if (!b.get(foot.above()).isAir()) b.force(foot.above(), Brush.AIR);
    }
}

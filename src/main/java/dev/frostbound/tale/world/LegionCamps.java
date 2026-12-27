package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import dev.frostbound.camp.CampModule;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.tale.HangingNetBlock;
import dev.frostbound.worldgen.feature.FeatureUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The camps of the Frost Legion: a fire, a few tents, whatever the band was busy with, and a heap of what the land had to give. Every part stands on its own piece of ground, so a camp lies in the country as
 * it is. Nothing here belongs to one biome; the heap and its crates know where they are.
 */
public final class LegionCamps {
    public enum Kind { MARCH, DIG, CARAVAN, HUNTERS, WARLORD, LOOKOUT, HOLLOW, BELOW }

    /** One thing in a camp. {@code dx, dz} from the fire, {@code front} the way it looks. */
    public record Lot(String part, int dx, int dz, int half, Direction front, long seed) {}

    /** Wood and stone of one band. The hides are always the same. */
    private record Look(Block log, Block fence, Block stairs, Block slab, Block planks, Block stone, Block slate, Block wall, boolean below) {
        static Look of(Kind kind, long camp) {
            if (kind == Kind.BELOW) return new Look(Blocks.POLISHED_BASALT, Blocks.NETHER_BRICK_FENCE, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICKS,
                    Blocks.BLACKSTONE, Blocks.BASALT, Blocks.BLACKSTONE_WALL, true);
            return Math.floorMod(camp >> 7, 5) < 3
                    ? new Look(Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_PLANKS, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE_WALL, false)
                    : new Look(Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_PLANKS, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE_WALL, false);
        }

        BlockState log(Direction.Axis axis) { return Brush.pillar(() -> log, axis); }
    }

    /** What a band in this land has gathered, for the heap beside the tents. The crates have a loot table of the same name. */
    private static final Map<String, String[]> HAUL = Map.ofEntries(
            Map.entry("apothecary_greenhouse_bog", new String[] {"frostbound:red_frostcap_block", "frostbound:teal_frostcap_block", "frostbound:mossy_bog_planks"}),
            Map.entry("astral_observatory_peaks", new String[] {"frostbound:gilded_constellation_tile", "minecraft:cut_copper", "frostbound:observatory_lens_glass"}),
            Map.entry("aurora_glacier", new String[] {"frostbound:glacier_glass_ice", "minecraft:blue_ice"}),
            Map.entry("bellflower_ice_meadow", new String[] {"frostbound:bellflower_petal_block", "minecraft:hay_block"}),
            Map.entry("candlelit_waxwood", new String[] {"frostbound:beeswax_pillar_block", "frostbound:golden_wax_block", "frostbound:crimson_wax_block"}),
            Map.entry("candy_cane_canyon", new String[] {"frostbound:candy_cane_block", "frostbound:lime_gumdrop_block", "frostbound:red_gumdrop_block"}),
            Map.entry("chocolate_river_valley", new String[] {"frostbound:chocolate_bricks", "frostbound:lollipop_pink_swirl", "frostbound:lollipop_yellow_swirl"}),
            Map.entry("clockwork_frostwood_gorge", new String[] {"frostbound:brass_block", "frostbound:weathered_brass_block", "frostbound:music_box_cylinder"}),
            Map.entry("cotton_candy_orchard", new String[] {"frostbound:pink_cotton_candy", "frostbound:paper_stem", "frostbound:lemon_cotton_candy"}),
            Map.entry("frosted_pine_valley", new String[] {"minecraft:hay_block", "frostbound:carved_holiday_pumpkin", "frostbound:red_gift_block"}),
            Map.entry("frozen_lantern_fjord", new String[] {"frostbound:frost_rimed_sail", "minecraft:dried_kelp_block", "frostbound:wax_sealed_crate"}),
            Map.entry("frozen_toybox_valley", new String[] {"frostbound:toy_block_a", "frostbound:yellow_toy_planks", "frostbound:toy_block_c"}),
            Map.entry("gift_tundra", new String[] {"frostbound:red_gift_block", "frostbound:green_gift_block", "frostbound:gold_gift_block"}),
            Map.entry("gingerbread_canyon", new String[] {"frostbound:gingerbread_bricks", "frostbound:wafer_block", "frostbound:cocoa_crate"}),
            Map.entry("glass_pipe_caramel_gorge", new String[] {"frostbound:copper_pump_joint", "frostbound:copper_pipe_joint", "frostbound:cocoa_crate"}),
            Map.entry("marshmallow_snowdrifts", new String[] {"frostbound:marshmallow_crate", "frostbound:toasted_marshmallow_block", "frostbound:graham_wafer_stone"}),
            Map.entry("midnight_astral_snowfield", new String[] {"frostbound:indigo_snow_block", "minecraft:amethyst_block"}),
            Map.entry("music_box_glade", new String[] {"frostbound:music_box_cylinder", "frostbound:brass_block"}),
            Map.entry("patchwork_downs", new String[] {"frostbound:crimson_yarn_block", "frostbound:mustard_yarn_block", "frostbound:pine_green_yarn_block"}),
            Map.entry("peppermint_geyser_springs", new String[] {"frostbound:peppermint_stone", "frostbound:mint_rock_candy", "frostbound:pink_rock_candy"}),
            Map.entry("praline_caramel_badlands", new String[] {"frostbound:golden_truffle_crate", "frostbound:toasted_almond_rock"}),
            Map.entry("shattered_ornament_peaks", new String[] {"frostbound:gold_ornament_glass", "frostbound:green_ornament_glass", "frostbound:red_ornament_glass"}),
            Map.entry("sleigh_bell_woods", new String[] {"minecraft:hay_block", "frostbound:silver_birch_planks", "frostbound:green_gift_block"}),
            Map.entry("snowglobe_terraces", new String[] {"frostbound:carved_terrace_stone", "frostbound:gold_gift_block"}),
            Map.entry("starlight_tinsel_canopy", new String[] {"frostbound:gold_ornament_glass", "frostbound:purple_ornament_glass", "frostbound:gold_gift_block"}),
            Map.entry("stained_glass_cathedral_glade", new String[] {"frostbound:cathedral_mossy_ashlar", "minecraft:gold_block", "frostbound:golden_wax_block"}),
            Map.entry("sunken_frost_archives", new String[] {"frostbound:frosted_bookshelf", "frostbound:bound_pages", "frostbound:mossy_archive_bookshelf"}),
            Map.entry("toy_train_alpine_pass", new String[] {"minecraft:coal_block", "frostbound:green_gift_block", "frostbound:trestle_spruce_beam"}));
    private static final String[] HAUL_BELOW = {"minecraft:gilded_blackstone", "minecraft:raw_gold_block", "minecraft:quartz_block"}, HAUL_ELSEWHERE = {"minecraft:hay_block", "frostbound:wax_sealed_crate", "minecraft:packed_ice"};

    /** Every land that has a haul of its own. The generator of the loot tables is checked against it. */
    public static List<String> lands() { return List.copyOf(HAUL.keySet()); }

    private static final Map<String, String[]> ANIMALS = Map.ofEntries(
            Map.entry("candy_cane_canyon", new String[] {"minecraft:rabbit", "frostbound:festive_llama"}), Map.entry("gingerbread_canyon", new String[] {"frostbound:festive_llama", "minecraft:rabbit"}),
            Map.entry("praline_caramel_badlands", new String[] {"frostbound:festive_llama", "minecraft:horse"}), Map.entry("patchwork_downs", new String[] {"minecraft:sheep", "minecraft:sheep"}),
            Map.entry("bellflower_ice_meadow", new String[] {"minecraft:sheep", "minecraft:goat"}), Map.entry("aurora_glacier", new String[] {"minecraft:polar_bear", "frostbound:reindeer"}),
            Map.entry("shattered_ornament_peaks", new String[] {"minecraft:goat", "frostbound:reindeer"}), Map.entry("astral_observatory_peaks", new String[] {"minecraft:goat", "minecraft:fox"}));

    private LegionCamps() {}

    // ------------------------------------------------------------------------- what stands where
    /** What a camp of this kind consists of: name, how far it reaches, and how near and how far from the fire it stands. Whatever finds no room is left out. */
    public static List<Lot> plan(Kind kind, long camp) {
        RandomSource r = RandomSource.create(camp);
        List<Lot> lots = new ArrayList<>();
        lots.add(new Lot("fire", 0, 0, 3, Direction.from2DDataValue(r.nextInt(4)), r.nextLong()));
        switch (kind) {
            case MARCH -> {
                some(lots, r, "ridge", 4, 8, 11, 2 + r.nextInt(3));
                some(lots, r, "small", 3, 7, 12, r.nextInt(3));
                some(lots, r, "trophy", 1, 5, 9, 1);
                some(lots, r, "racks", 2, 6, 10, 1);
                some(lots, r, "haul", 2, 7, 11, 1);
                some(lots, r, r.nextBoolean() ? "sled" : "wood", 3, 8, 13, 1);
                some(lots, r, "stakes", 3, 13, 16, 2 + r.nextInt(3));
            }
            case DIG -> {
                some(lots, r, "pit", 6, 11, 13, 1);
                some(lots, r, "ridge", 4, 8, 11, 1 + r.nextInt(2));
                some(lots, r, "small", 3, 7, 11, 1);
                some(lots, r, "spoil", 3, 9, 17, 2 + r.nextInt(2));
                some(lots, r, "haul", 2, 6, 11, 1);
                some(lots, r, "tools", 2, 6, 12, 1);
                some(lots, r, "sled", 3, 9, 14, 1);
            }
            case CARAVAN -> {
                some(lots, r, "sled", 3, 7, 10, 4 + r.nextInt(2));
                some(lots, r, "small", 3, 7, 12, 2);
                some(lots, r, "haul", 2, 5, 10, 2);
                some(lots, r, "cage", 2, 8, 12, 1);
                some(lots, r, "trophy", 1, 5, 10, 1);
                some(lots, r, "bones", 2, 9, 14, 1);
            }
            case HUNTERS -> {
                some(lots, r, "lean", 3, 6, 9, 2 + r.nextInt(2));
                some(lots, r, "hides", 2, 6, 11, 3);
                some(lots, r, "cage", 2, 7, 12, 1 + r.nextInt(2));
                some(lots, r, "butt", 1, 12, 16, 2);
                some(lots, r, "haul", 2, 6, 11, 1);
                some(lots, r, "bones", 2, 9, 14, 1);
                some(lots, r, "wood", 2, 5, 10, 1);
            }
            case WARLORD -> {
                some(lots, r, "round", 6, 10, 11, 1);
                some(lots, r, "ridge", 4, 9, 12, 2);
                some(lots, r, "trophy", 1, 4, 9, 2 + r.nextInt(2));
                some(lots, r, "racks", 2, 6, 11, 2);
                some(lots, r, "haul", 2, 7, 12, 2);
                some(lots, r, "bones", 2, 9, 14, 1);
                some(lots, r, "stakes", 3, 15, 18, 5 + r.nextInt(3));
            }
            case LOOKOUT -> {
                some(lots, r, "tower", 4, 9, 11, 1);
                some(lots, r, "lean", 3, 6, 10, 1);
                some(lots, r, "small", 3, 6, 11, 1);
                some(lots, r, "racks", 2, 5, 9, 1);
                some(lots, r, "haul", 2, 6, 10, 1);
                some(lots, r, "wood", 2, 5, 10, 1);
                some(lots, r, "stakes", 3, 12, 15, 3);
            }
            case HOLLOW -> {
                some(lots, r, "dome", 5, 8, 11, 2 + r.nextInt(2));
                some(lots, r, "bones", 2, 5, 12, 3);
                some(lots, r, "haul", 2, 6, 11, 1);
                some(lots, r, "trophy", 1, 5, 11, 2);
                some(lots, r, "graves", 3, 10, 15, 1);
            }
            case BELOW -> {
                some(lots, r, "ridge", 4, 7, 10, 2);
                some(lots, r, "lean", 3, 6, 10, 1);
                some(lots, r, "haul", 2, 5, 9, 1);
                some(lots, r, "bones", 2, 6, 11, 1);
                some(lots, r, "trophy", 1, 5, 9, 1);
                some(lots, r, "racks", 2, 5, 9, 1);
            }
        }
        return lots;
    }

    private static void some(List<Lot> lots, RandomSource r, String part, int half, int least, int most, int n) {
        for (int k = 0; k < n; k++) for (int t = 0; t < 40; t++) {
            double a = r.nextDouble() * Math.PI * 2, far = least + r.nextDouble() * (most - least);
            int x = (int) Math.round(Math.cos(a) * far), z = (int) Math.round(Math.sin(a) * far);
            if (lots.stream().anyMatch(l -> Math.max(Math.abs(l.dx - x), Math.abs(l.dz - z)) <= l.half + half)) continue;
            Direction in = Math.abs(x) > Math.abs(z) || Math.abs(x) == Math.abs(z) && r.nextBoolean() ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
            lots.add(new Lot(part, x, z, half, in, r.nextLong()));
            break;
        }
    }

    // ------------------------------------------------------------------------- the ground
    /** The top of the ground in this column, no further than ten blocks from {@code near}, or {@link Settlement#NONE}. Works under a roof as well as under the sky. */
    static int floor(Brush b, int x, int z, int near) {
        for (int y = near + 9; y >= near - 10; y--) {
            BlockPos q = new BlockPos(x, y, z);
            if (FeatureUtil.isGround(b.get(q)) && !FeatureUtil.isGround(b.get(q.above()))) return y;
        }
        return Settlement.NONE;
    }

    /** Whether this grew here by itself: it goes when a camp is pitched. */
    private static boolean grown(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        if (s.is(BlockTags.LOGS)) return !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("stripped_");
        return FeatureUtil.isFoliage(s) || s.canBeReplaced() || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS);
    }

    /** Trodden ground, no trees, and most of the snow gone round the fire. Every chunk does its own share, whenever it grows. */
    public static void trample(WorldGenLevel level, BlockPos heart, Kind kind, long camp, BoundingBox clip) {
        Brush b = new Brush(level, RandomSource.create(camp ^ clip.minX() * 31L ^ clip.minZ()), new BlockPos((clip.minX() + clip.maxX()) / 2, heart.getY(), (clip.minZ() + clip.maxZ()) / 2));
        boolean below = kind == Kind.BELOW;
        int wide = radius(kind);
        for (int x = Math.max(clip.minX(), heart.getX() - wide); x <= Math.min(clip.maxX(), heart.getX() + wide); x++) for (int z = Math.max(clip.minZ(), heart.getZ() - wide); z <= Math.min(clip.maxZ(), heart.getZ() + wide); z++) {
            int dx = x - heart.getX(), dz = z - heart.getZ();
            double d = Math.hypot(dx, dz) + 2.4 * Math.sin(Math.atan2(dz, dx) * 3 + camp % 7) + 1.6 * Math.sin(Math.atan2(dz, dx) * 5 + camp % 11);
            if (d > wide - 1) continue;
            int y = floor(b, x, z, heart.getY());
            if (y == Settlement.NONE) continue;
            for (int k = 24; k > 0; k--) if (grown(b.get(new BlockPos(x, y + k, z))) && (k > 1 || d < wide * 0.75)) b.force(new BlockPos(x, y + k, z), Brush.AIR);
            BlockPos q = new BlockPos(x, y, z);
            BlockState was = b.get(q);
            if (was.hasBlockEntity() || BuiltInRegistries.BLOCK.getKey(was.getBlock()).getPath().contains("hide")) continue;
            double worn = 1.05 - d / (wide * 0.8) + 0.35 * Math.sin(x * 0.9 + z * 0.4) * Math.sin(z * 0.7 - x * 0.3);
            if (worn > 0.38 + 0.14 * b.random().nextDouble()) b.force(q, (below ? b.any(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.SOUL_SOIL) : b.isOpen(q.above()) && b.random().nextInt(8) > 0 ? Blocks.DIRT_PATH : b.random().nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState());
        }
        if (!below) Boughs.prune(b, Math.max(clip.minX(), heart.getX() - wide - 4), Math.max(clip.minZ(), heart.getZ() - wide - 4), Math.min(clip.maxX(), heart.getX() + wide + 4),
            Math.min(clip.maxZ(), heart.getZ() + wide + 4), heart.getY() - 8, heart.getY() + 34, false, LegionCamps::crown);
    }

    private static boolean crown(BlockState s) {
        return FeatureUtil.isFoliage(s) || s.is(BlockTags.LOGS) && grown(s);
    }

    /** The most that the ground under a lot may be cut down or filled up. */
    private static final int FAR_OFF = 7;

    public static int radius(Kind kind) {
        return switch (kind) {
            case WARLORD -> 21;
            case DIG, MARCH -> 20;
            case BELOW -> 14;
            default -> 18;
        };
    }

    /** Whether some of the ground under a lot lies so far off that {@link #level} would leave it as it is: nobody pitches a tent against a cliff. */
    private static boolean steep(Plan p, int half) {
        for (int u = -half; u <= half; u++) for (int v = -half; v <= half; v++) {
            BlockPos q = p.at(u, v, 0);
            int g = floor(p.b, q.getX(), q.getZ(), q.getY());
            if (g == Settlement.NONE ? !p.b.level().dimensionType().hasCeiling() : Math.abs(g - q.getY()) > FAR_OFF) return true;
        }
        return false;
    }

    /** Levels the ground under a lot, and keeps whatever it was covered with. */
    private static void level(Plan p, int half) {
        Brush b = p.b;
        for (int u = -half; u <= half; u++) for (int v = -half; v <= half; v++) {
            if (Math.abs(u) == half && Math.abs(v) == half && half > 1) continue;
            BlockPos q = p.at(u, v, 0);
            int g = floor(b, q.getX(), q.getZ(), q.getY());
            if (g == Settlement.NONE || Math.abs(g - q.getY()) > FAR_OFF) continue;
            BlockState cover = b.get(q.atY(g));
            for (int y = Math.max(g, q.getY()) + 9; y > q.getY(); y--) {
                BlockState s = b.get(q.atY(y));
                if (!s.isAir() && (y <= g || grown(s))) b.force(q.atY(y), Brush.AIR);
            }
            for (int y = g; y < q.getY(); y++) b.force(q.atY(y), cover.is(Blocks.SNOW_BLOCK) ? cover : (b.level().dimensionType().hasCeiling() ? Blocks.BLACKSTONE : Blocks.DIRT).defaultBlockState());
            if (g != q.getY()) b.force(q, cover);
        }
    }

    // ------------------------------------------------------------------------- building
    /** Builds one part, all of it, no matter how many chunks it reaches into. {@code near} is about how high the ground should be. */
    public static void build(WorldGenLevel level, Kind kind, long camp, Lot lot, BlockPos at, BlockPos heart) {
        Brush b = new Brush(level, RandomSource.create(lot.seed), at);
        int y = floor(b, at.getX(), at.getZ(), at.getY());
        if (y == Settlement.NONE || Math.abs(y - heart.getY()) > 8 || !level.getFluidState(at.atY(y + 1)).isEmpty()) return;
        b = b.moved(at.atY(y));
        Plan p = new Plan(b, b.at(), lot.front);
        Look k = Look.of(kind, camp);
        // a lot can lie two chunks from its fire, and a chunk that is being made may only ask its next neighbors: anything farther stops the whole game
        String land = (b.reach(heart) ? level.getBiome(heart) : level.getUncachedBiome(heart.getX(), heart.getY(), heart.getZ())).unwrapKey().map(key -> key.identifier().getPath()).orElse("");
        if (!lot.part.equals("stakes")) {
            if (steep(p, lot.half)) return;
            level(p, lot.half);
        }
        switch (lot.part) {
            case "fire" -> fire(p, b, k, kind, heart);
            case "ridge" -> ridge(p, b, k, b.chance(0.55) ? 3 : 2, kind, heart);
            case "small" -> ridge(p, b, k, 2, kind, heart);
            case "lean" -> lean(p, b, k, kind, heart);
            case "round" -> round(p, b, k, kind, heart);
            case "dome" -> dome(p, b, kind, heart);
            case "tower" -> tower(p, b, k, kind, heart);
            case "pit" -> pit(p, b, k, kind, heart);
            case "spoil" -> spoil(p, b);
            case "haul" -> haul(p, b, k, land, kind);
            case "sled" -> sled(p, b, k, land, kind);
            case "cage" -> cage(p, b, k, land);
            case "hides" -> hides(p, b, k);
            case "racks" -> racks(p, b, k);
            case "stakes" -> stakes(p, b, k);
            case "trophy" -> trophy(p, b, k, kind);
            case "bones" -> bones(p, b);
            case "graves" -> graves(p, b, k);
            case "wood" -> wood(p, b, k);
            case "tools" -> tools(p, b, k);
            case "butt" -> butt(p, b);
            default -> throw new IllegalArgumentException("No such part of a camp: " + lot.part);
        }
        p.finish();
    }

    /** Somebody who belongs here: he strolls about the camp and comes back to it. */
    private static void guard(Brush b, BlockPos at, String who, BlockPos heart, int range) {
        if (!b.reach(at) || !b.isOpen(at) || !b.isOpen(at.above())) return;
        EntityType<?> type = FrostSpawns.type(who);
        if (type == null || !(type.create(b.level().getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob)) return;
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, b.random().nextFloat() * 360, 0);
        mob.finalizeSpawn(b.level(), b.level().getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        mob.setPersistenceRequired();
        mob.setHomeTo(heart, range);
        b.level().addFreshEntityWithPassengers(mob);
    }

    private static String sleeper(Brush b, Kind kind) {
        return switch (kind) {
            case HOLLOW -> b.any("undead_iceman", "undead_iceman", "undead_ice_archer");
            case BELOW -> b.any("ice_piglin", "ice_piglin", "zombified_ice_piglin");
            case HUNTERS -> b.any("ice_archer", "ice_archer", "ice_walker");
            case CARAVAN -> b.any("ice_walker", "snowball_goblin", "ice_walker");
            default -> b.any("ice_walker", "ice_walker", "ice_archer");
        };
    }

    // ------------------------------------------------------------------------- small helpers
    private static BlockState hide() { return CampModule.HIDE.get().defaultBlockState(); }

    private static BlockState slope(Direction high) { return Brush.stairs(CampModule.HIDE_STAIRS, high, false); }

    private static BlockState pelt() { return Plan.slab(CampModule.HIDE_SLAB, false); }

    private static BlockState skull(Brush b) { return Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, b.in(0, 15)); }

    private static void store(Plan p, Brush b, int u, int v, int y, String table) {
        p.put(u, v, y, Clutter.barrel(b.chance(0.5) ? Direction.UP : p.ahead));
        b.stock(p.at(u, v, y), table);
    }

    private static void lamp(Plan p, Brush b, Look k, int u, int v, int y) {
        if (b.get(p.at(u, v, y)).isAir()) p.put(u, v, y, Plan.hung(() -> Blocks.SOUL_LANTERN));
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
    }

    /** A trophy, or the cloth of the Legion, on a post. */
    private static void banner(Plan p, int u, int v, int y, Direction look) {
        BlockState s = OutpostModule.warBanner(look);
        p.open(u, v, y, s);
    }

    // ------------------------------------------------------------------------- the fire
    /** Cold fire in a ring of stones, something to sit on, and what the last meal has left. The dead need no kettle. */
    private static void fire(Plan p, Brush b, Look k, Kind kind, BlockPos heart) {
        BlockState flame = Blocks.SOUL_CAMPFIRE.defaultBlockState();
        boolean great = kind == Kind.WARLORD || kind == Kind.MARCH && b.chance(0.4), dead = kind == Kind.HOLLOW;
        int r = great ? 1 : 0;
        for (int u = -r - 1; u <= r + 1; u++) for (int v = -r - 1; v <= r + 1; v++) {
            boolean in = Math.abs(u) <= r && Math.abs(v) <= r;
            p.put(u, v, 0, !in ? k.stone : u == 0 && v == 0 && !dead && !k.below ? Blocks.HAY_BLOCK : Blocks.SOUL_SOIL);      // straw under a fire sends the smoke up high: that is how one finds them
            if (in && (u == 0 || v == 0)) p.put(u, v, 1, dead ? Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false) : flame);
            else if (!in && b.chance(0.62) && Math.abs(u) + Math.abs(v) < 2 * r + 2) p.put(u, v, 1, b.chance(0.6) ? Plan.slab(k.below ? Blocks.BLACKSTONE_SLAB : Blocks.COBBLED_DEEPSLATE_SLAB, false) : k.wall.defaultBlockState());
        }
        if (!great && !dead) {                                                               // a kettle on a pole between two forks
            for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 3; y++) p.put(2 * side, 0, y, k.fence);
            for (int u = -1; u <= 1; u++) p.put(u, 0, 3, k.fence);
            p.put(0, 0, 2, b.chance(0.75) ? Blocks.CAULDRON : Blocks.IRON_CHAIN);
        } else if (great) {                                                                  // logs that lean together over the flames
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.at(0, 0, 1).relative(d, 2);
                p.set(q, Brush.stairs(() -> k.stairs, d.getOpposite(), false));
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) for (int s = -1; s <= 1; s++) {
            BlockPos q = p.at(0, 0, 1).relative(d, 3).relative(d.getClockWise(), s);
            if (Math.abs(s) == 1 && !b.chance(0.6)) continue;
            if (b.isOpen(q) && b.get(q.below()).canOcclude()) b.force(q, dead ? Blocks.BONE_BLOCK.defaultBlockState() : b.chance(0.3) ? pelt() : k.log(d.getClockWise().getAxis()));
        }
        for (int n = 0; n < 3; n++) guard(b, p.at(b.in(-2, 2), b.chance(0.5) ? 3 : -3, 1).above(1), sleeper(b, kind), heart, 11);
        switch (kind) {
            case MARCH -> guard(b, p.at(3, 3, 1), "frost_pillager", heart, 11);
            case BELOW -> guard(b, p.at(3, 3, 1), "ice_piglin", heart, 10);
            case CARAVAN -> guard(b, p.at(3, 3, 1), "snowball_goblin", heart, 12);
            default -> { }
        }
    }

    // ------------------------------------------------------------------------- tents
    /** A ridge tent of hides over a pole, its mouth to the fire. {@code wide} blocks to each side of the pole. */
    private static void ridge(Plan p, Brush b, Look k, int wide, Kind kind, BlockPos heart) {
        int back = -3, front = wide == 3 ? 2 : 1, torn = b.chance(0.4) ? (b.chance(0.5) ? 1 : -1) * b.in(1, wide) : 0, tear = b.in(back + 2, front - 2);
        for (int v = back; v <= front; v++) for (int w = -wide; w <= wide; w++) {
            int y = wide + 1 - Math.abs(w);
            if (w == 0) {
                p.put(0, v, wide + 1, k.log(p.ahead.getAxis()));
                if (b.chance(0.85)) p.put(0, v, wide + 2, pelt());
            } else if (w != torn || v != tear) {
                p.put(w, v, y, slope(w < 0 ? p.right : p.right.getOpposite()));
            }
            for (int h = 1; h < y; h++) if (w != 0 || h <= wide) {
                if (v == back) p.put(w, v, h, hide());
                else p.clear(w, v, h);
            }
        }
        p.put(0, front + 1, wide + 1, k.log(p.ahead.getAxis()));
        p.put(0, back - 1, wide + 1, k.log(p.ahead.getAxis()));
        for (int side = -1; side <= 1; side += 2) if (b.chance(0.6)) p.open(side, front, wide, hide());                // the flaps are tied back
        // inside
        int bed = b.chance(0.5) ? 1 : -1;
        for (int v = back + 1; v <= back + 2; v++) p.open(bed, v, 1, pelt());
        if (wide == 3) for (int v = back + 1; v <= back + 2; v++) p.open(2 * bed, v, 1, pelt());
        store(p, b, -bed * (wide - 1), back + 1, 1, "camp_legion");
        if (wide == 3) p.open(-bed * 2, back + 2, 1, b.chance(0.5) ? skull(b) : Clutter.crate());
        lamp(p, b, k, 0, back + 2, wide);
        if (b.chance(0.35)) banner(p, wide, front + 1, 1, p.ahead);
        if (wide == 3 && b.chance(0.5)) guard(b, p.at(0, front, 1), sleeper(b, kind), heart, 11);
    }

    /** Two forks, a pole, and hides down to the ground behind it. */
    private static void lean(Plan p, Brush b, Look k, Kind kind, BlockPos heart) {
        int wide = b.in(2, 3), torn = b.in(0, 5);
        for (int u = -wide; u <= wide; u++) {
            for (int s = 0; s < 3; s++) if (u != 0 || s != torn) p.put(u, -2 + s, 1 + s, slope(p.ahead));
            p.put(u, 1, 3, k.log(p.right.getAxis()));
            if (b.chance(0.8)) p.put(u, 1, 4, pelt());
            for (int v = -1; v <= 1; v++) for (int y = 1; y <= v + 1; y++) p.clear(u, v, y);
        }
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 2; y++) p.put(side * wide, 1, y, k.fence);
        for (int u = 1 - wide; u < wide; u++) if (b.chance(0.6)) p.open(u, -1, 1, pelt());
        store(p, b, b.chance(0.5) ? wide - 1 : 1 - wide, 0, 1, "camp_legion");
        lamp(p, b, k, 0, 1, 2);
        if (kind == Kind.LOOKOUT) guard(b, p.at(0, 2, 1), "ice_walker", heart, 11);
    }

    /** The tent of somebody who is obeyed: round, with a smoke hole, a seat, and the heads of the others. */
    private static void round(Plan p, Brush b, Look k, Kind kind, BlockPos heart) {
        double r = 4.3;
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            double d = Math.hypot(u, v);
            if (d <= r - 0.6) {
                for (int y = 1; y <= 8; y++) p.clear(u, v, y);
                p.put(u, v, 0, d < 1.2 ? k.stone.defaultBlockState() : d < 3 ? hide() : Blocks.COARSE_DIRT.defaultBlockState());
            }
            if (d > r - 0.6 && d <= r + 0.45) {
                boolean door = v > 0 && Math.abs(u) <= 1, post = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(v, u)) / 45), 2) == 1 && Math.abs(Math.abs(u) - Math.abs(v)) <= 1;
                for (int y = 1; y <= 3; y++) if (!door || y == 3) p.put(u, v, y, door ? k.log(p.right.getAxis()) : post ? k.log(Direction.Axis.Y) : hide());
                else p.clear(u, v, y);
            }
            Direction in = Math.abs(u) > Math.abs(v) ? u > 0 ? p.right.getOpposite() : p.right : v > 0 ? p.ahead.getOpposite() : p.ahead;
            for (int y = 4; y <= 8; y++) {
                double at = 5.2 - (y - 4) * 1.05;
                if (d <= at && d > at - 1.05 - (y == 8 ? 0 : 0.35)) p.put(u, v, y, y == 8 ? pelt() : slope(in));
            }
        }
        p.clear(0, 0, 8);
        p.clear(0, 0, 9);
        for (int side = -1; side <= 1; side += 2) {                                                                     // the poles cross above the hole
            for (int y = 8; y <= 10; y++) p.put(side, 0, y, k.fence);
            p.put(side * 2, 0, 10, k.fence);
        }
        p.put(0, 0, 1, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        // his seat, his table, his goods
        p.put(0, -3, 1, Blocks.BONE_BLOCK);
        p.put(0, -3, 2, Brush.stairs(CampModule.HIDE_STAIRS, p.ahead.getOpposite(), false));
        for (int side = -1; side <= 1; side += 2) {
            p.put(side, -3, 1, Blocks.BONE_BLOCK);
            p.open(side, -3, 2, skull(b));
            p.open(side * 2, 4, 1, k.fence.defaultBlockState());
            p.open(side * 2, 5, 1, k.fence.defaultBlockState());
            p.open(side * 2, 5, 2, k.fence.defaultBlockState());
            p.open(side * 2, 5, 3, skull(b));
        }
        p.put(3, -1, 1, k.stairs.defaultBlockState());
        store(p, b, 3, 0, 1, "camp_warlord");
        store(p, b, 3, 1, 1, "camp_legion");
        p.open(3, 0, 2, Clutter.crate());
        RackAt.place(p, -3, -1, p.right);
        RackAt.place(p, -3, 0, p.right);
        RackAt.place(p, -3, 1, p.right);
        for (int side = -1; side <= 1; side += 2) lamp(p, b, k, side * 2, 0, 5);
        guard(b, p.at(0, 2, 1), "frost_brute", heart, 12);
        guard(b, p.at(0, 5, 1), "frost_pillager", heart, 12);
    }

    /** A low dome of snow with a crawl way in. Nobody has lit anything here for a very long time. */
    private static void dome(Plan p, Brush b, Kind kind, BlockPos heart) {
        double r = 3.7 + 0.4 * b.random().nextDouble();
        for (int u = -5; u <= 5; u++) for (int v = -5; v <= 5; v++) for (int y = 1; y <= 5; y++) {
            double d = Math.sqrt(u * u + v * v + (y - 0.6) * (y - 0.6) * 1.25);
            if (d > r) continue;
            if (d > r - 1.15) p.put(u, v, y, u == 0 && v == 0 ? block("frostbound:glacier_glass_ice") : Blocks.SNOW_BLOCK.defaultBlockState());
            else p.clear(u, v, y);
        }
        for (int v = 2; v <= 5; v++) for (int u = -1; u <= 1; u++) for (int y = 1; y <= 3; y++) {
            if (u == 0 && y <= 2) p.clear(u, v, y);
            else if (v >= 3 && (y == 3) == (u == 0) && !(v == 5 && b.chance(0.4))) p.put(u, v, y, Blocks.SNOW_BLOCK);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int v = -2; v <= 0; v++) p.open(side * 2, v, 1, v == -2 ? skull(b) : pelt());
        }
        store(p, b, 0, -2, 1, "camp_hollow");
        if (b.chance(0.5)) p.open(b.in(-1, 1), -1, 1, Blocks.COBWEB);
        guard(b, p.at(0, 0, 1), sleeper(b, kind), heart, 11);
    }

    // ------------------------------------------------------------------------- the tower and the pit
    /** Four legs that lean together, a platform with a rail, a fire basket, and hides against the wind. */
    private static void tower(Plan p, Brush b, Look k, Kind kind, BlockPos heart) {
        int high = b.in(9, 12);
        for (int y = 1; y <= high; y++) {
            int out = y <= high / 3 ? 3 : 2;
            for (int a = -1; a <= 1; a += 2) for (int c = -1; c <= 1; c += 2) p.put(a * out, c * out, y, k.log(Direction.Axis.Y));
            if (y == high / 3 || y == 2 * high / 3) for (int s = -out + 1; s < out; s++) {                              // cross beams
                p.put(s, out, y, k.log(p.right.getAxis()));
                p.put(s, -out, y, k.log(p.right.getAxis()));
                p.put(out, s, y, k.log(p.ahead.getAxis()));
                p.put(-out, s, y, k.log(p.ahead.getAxis()));
            }
            p.put(0, 0, y, k.log(Direction.Axis.Y));
            p.put(0, 1, y, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, p.ahead));
        }
        for (int a = -1; a <= 1; a += 2) for (int c = -1; c <= 1; c += 2) if (b.chance(0.7)) p.open(a * 4, c * 3, 1, k.stone.defaultBlockState());   // stones wedged against the feet
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            boolean corner = Math.abs(u) == 3 && Math.abs(v) == 3, rim = Math.abs(u) == 3 || Math.abs(v) == 3;
            if (corner) continue;
            if (u == 0 && v == 1) p.put(u, v, high + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, p.ahead));
            else p.put(u, v, high + 1, k.planks);
            if (rim) p.put(u, v, high + 2, v == -3 || b.chance(0.25) ? hide() : k.fence.defaultBlockState());
        }
        for (int a = -1; a <= 1; a += 2) for (int c = -1; c <= 1; c += 2) for (int y = 2; y <= 5; y++) p.put(a * 2, c * 2, high + y, k.fence);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {                                                    // a hide roof that slopes to the back
            if (Math.abs(u) == 3) continue;
            p.put(u, v, high + 6, v == 3 ? pelt() : v == -3 ? Plan.slab(CampModule.HIDE_SLAB, false) : hide());
        }
        p.put(0, 0, high + 1, k.log(Direction.Axis.Y));
        p.put(0, 0, high + 2, Blocks.SOUL_CAMPFIRE);
        store(p, b, -2, 0, high + 2, "camp_legion");
        banner(p, 1, 3, high + 1, p.ahead);
        for (int side = -1; side <= 1; side += 2) lamp(p, b, k, side * 2, 0, high + 5);
        for (int n = 0; n < 2; n++) {
            BlockPos q = p.at(n == 0 ? 2 : -1, n == 0 ? 0 : -2, high + 2);
            guard(b, q, "ice_archer", q, 4);
        }
        guard(b, p.at(0, 4, 1), "frost_pillager", heart, 11);
    }

    /** They were sure this time. A shaft down to the slate, a hoist, and at the bottom sometimes even a star. */
    private static void pit(Plan p, Brush b, Look k, Kind kind, BlockPos heart) {
        int deep = b.in(9, 12);
        double wave = b.turn();
        for (int y = 0; y >= -deep; y--) {
            double r = 4.6 - 1.7 * Math.min(1.0, -y / (double) deep);
            for (int u = -7; u <= 7; u++) for (int v = -7; v <= 7; v++) {
                double d = Math.hypot(u, v) + 0.55 * Math.sin(Math.atan2(v, u) * 3 + wave + y * 0.35);
                if (d <= r) p.put(u, v, y, Brush.AIR);
                else if (d <= r + 1.1 && !b.get(p.at(u, v, y)).canOcclude()) p.put(u, v, y, y > -4 ? Blocks.DIRT : k.slate);     // no water, no cave
                else if (d <= r + 1.1 && y < -5 && b.chance(0.5)) p.put(u, v, y, y < -deep + 3 ? Blocks.COBBLED_DEEPSLATE : k.slate);
            }
        }
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) if (Math.hypot(u, v) < 3.6) p.put(u, v, -deep - 1, b.chance(0.4) ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE);
        // ledges with planks go round the wall, a ladder at the back joins them
        for (int y = 1; y >= -deep; y--) {
            p.put(0, -4, y, k.log(Direction.Axis.Y));
            p.put(0, -3, y, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, p.ahead));
        }
        for (int level = 1; level * 4 < deep; level++) for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            double d = Math.hypot(u, v);
            int y = -level * 4;
            double r = 4.6 - 1.7 * -y / (double) deep;
            if (d <= r + 0.3 && d > r - 1.2 && !(u == 0 && v <= -3) && Math.floorMod((int) (Math.toDegrees(Math.atan2(v, u)) / 45) + level * 3, 8) < 5) p.put(u, v, y, Plan.slab(k.slab, true));
        }
        // the hoist
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 4; y++) p.put(side * 5, 0, y, k.log(Direction.Axis.Y));
        for (int u = -5; u <= 5; u++) p.put(u, 0, 5, k.log(p.right.getAxis()));
        for (int side = -1; side <= 1; side += 2) p.put(side * 4, 0, 4, Brush.stairs(() -> k.stairs, side > 0 ? p.right : p.right.getOpposite(), true));
        int rope = b.in(3, deep - 1);
        for (int y = 4; y > 4 - rope; y--) p.put(1, 0, y, Brush.CHAIN);
        store(p, b, 1, 0, 4 - rope, "camp_dig");
        lamp(p, b, k, -3, 0, 4);
        // what they came for
        int found = b.chance(0.6) ? b.in(1, 2) : 0;
        for (int n = 0, t = 0; n < found && t < 40; t++) {
            BlockPos q = p.at(b.in(-3, 3), b.in(-3, 3), -deep + b.in(-1, 1));
            boolean seen = false;
            for (Direction d : Direction.values()) seen |= b.get(q.relative(d)).isAir();
            if (!b.get(q).canOcclude() || !seen) continue;
            b.force(q, block("frostbound:deepslate_aurora_star_ore"));
            n++;
        }
        lamp(p, b, k, 2, 0, -deep + 1);
        guard(b, p.at(0, 0, -deep), "ice_walker", p.at(0, 0, -deep), 4);
        guard(b, p.at(6, 5, 1), "frost_brute", heart, 13);
    }

    private static void spoil(Plan p, Brush b) {
        double r = 2.2 + b.random().nextDouble();
        int high = b.in(2, 3);
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            double h = high + 0.6 - Math.hypot(u, v) * (high + 0.6) / r + 0.5 * Math.sin(u * 1.7 + v * 2.3);
            for (int y = 1; y <= Math.round(h); y++) p.open(u, v, y, (b.chance(0.62) ? Blocks.COBBLED_DEEPSLATE : b.chance(0.6) ? Blocks.GRAVEL : Blocks.TUFF).defaultBlockState());
        }
    }

    // ------------------------------------------------------------------------- the takings
    /** Two or three heaps of one thing each, a hide thrown over them, and the crates with what is worth more. */
    private static void haul(Plan p, Brush b, Look k, String land, Kind kind) {
        String[] goods = k.below ? HAUL_BELOW : HAUL.getOrDefault(land, HAUL_ELSEWHERE);
        int first = b.in(0, goods.length - 1);
        int[][] heaps = {{-1, -1}, {1, -1}, {-1, 1}};
        for (int n = 0; n < heaps.length; n++) {
            BlockState what = block(goods[(first + n) % goods.length]);
            int[] h = heaps[n];
            for (int u = 0; u <= 1; u++) for (int v = 0; v <= 1; v++) {
                int high = u + v == 0 ? 2 : b.in(0, 2);
                for (int y = 1; y <= high; y++) p.put(h[0] - (h[0] > 0 ? 0 : u) + (h[0] > 0 ? u : 0), h[1] - (h[1] > 0 ? 0 : v) + (h[1] > 0 ? v : 0), y, what);
                if (high > 0 && b.chance(0.3)) p.open(h[0] - (h[0] > 0 ? 0 : u) + (h[0] > 0 ? u : 0), h[1] - (h[1] > 0 ? 0 : v) + (h[1] > 0 ? v : 0), high + 1, pelt());
            }
        }
        String table = k.below ? "camp/below" : HAUL.containsKey(land) ? "camp/" + land : "camp/elsewhere";
        store(p, b, 1, 1, 1, table);
        if (b.chance(0.35)) store(p, b, 1, 1, 2, table);
        p.open(2, 1, 1, Clutter.crate());
    }

    /** A long sled for pulling by hand, loaded and tied down. */
    private static void sled(Plan p, Brush b, Look k, String land, Kind kind) {
        String[] goods = k.below ? HAUL_BELOW : HAUL.getOrDefault(land, HAUL_ELSEWHERE);
        BlockState load = block(goods[b.in(0, goods.length - 1)]);
        for (int side = -1; side <= 1; side += 2) {
            for (int v = -2; v <= 2; v++) p.put(side, v, 1, Brush.stairs(() -> k.stairs, side < 0 ? p.right : p.right.getOpposite(), true));
            p.put(side, 3, 1, Brush.stairs(() -> k.stairs, p.ahead, false));                 // the runners turn up in front
        }
        for (int v = -2; v <= 2; v++) p.put(0, v, 1, Plan.slab(k.slab, true));
        int full = b.in(0, 2);
        for (int v = -2; v <= 1; v++) for (int u = -1; u <= 1; u++) {
            int high = v == -2 ? 1 : full == 0 ? b.in(0, 1) : u == 0 ? 2 : 1;
            for (int y = 2; y < 2 + high; y++) p.put(u, v, y, b.chance(0.75) ? load : b.chance(0.5) ? Clutter.crate() : hide());
        }
        if (full > 0) for (int v = -2; v <= 1; v++) p.open(0, v, v == -2 ? 3 : 4, pelt());
        if (b.chance(0.5)) store(p, b, 0, 2, 2, "camp_legion");
        for (int side = -1; side <= 1; side += 2) p.open(side, 2, 2, k.fence.defaultBlockState());
    }

    /** Whoever sits in there did not come along of their own will. The gate has no lock. */
    private static void cage(Plan p, Brush b, Look k, String land) {
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2, rim = Math.abs(u) == 2 || Math.abs(v) == 2;
            for (int y = 1; y <= 2; y++) {
                if (corner) p.put(u, v, y, k.log(Direction.Axis.Y));
                else if (rim && !(u == 0 && v == 2)) p.put(u, v, y, Blocks.IRON_BARS);
                else p.clear(u, v, y);
            }
            p.put(u, v, 3, rim ? k.log(Math.abs(u) == 2 && !corner ? p.ahead.getAxis() : p.right.getAxis()) : Blocks.IRON_BARS.defaultBlockState());
            if (!rim && b.chance(0.5)) p.put(u, v, 0, Blocks.HAY_BLOCK);
        }
        p.put(0, 2, 1, (k.log == Blocks.STRIPPED_SPRUCE_LOG ? Blocks.SPRUCE_FENCE_GATE : Blocks.DARK_OAK_FENCE_GATE).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        p.put(0, 2, 2, Blocks.IRON_BARS);
        String who = b.any(ANIMALS.getOrDefault(land, new String[] {"frostbound:reindeer", "minecraft:fox"}));
        if (BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(who)).create(b.level().getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob) {
            BlockPos at = p.at(0, 0, 1);
            mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, b.random().nextFloat() * 360, 0);
            mob.finalizeSpawn(b.level(), b.level().getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
            mob.setPersistenceRequired();
            b.level().addFreshEntityWithPassengers(mob);
        }
    }

    // ------------------------------------------------------------------------- what stands about
    private static void hides(Plan p, Brush b, Look k) {
        int wide = b.in(3, 4);
        for (int u = 0; u <= wide; u++) {
            boolean post = u == 0 || u == wide;
            for (int y = 1; y <= 2; y++) if (post) p.put(u - wide / 2, 0, y, k.fence);
            p.put(u - wide / 2, 0, 3, k.log(p.right.getAxis()));
            if (!post) p.put(u - wide / 2, 0, 2, CampModule.HANGING_HIDE.get().defaultBlockState().setValue(HangingNetBlock.AXIS, p.right.getAxis()));
        }
        if (b.chance(0.5)) p.open(b.in(-1, 1), 1, 1, pelt());
    }

    private static void racks(Plan p, Brush b, Look k) {
        for (int u = -1; u <= 1; u++) RackAt.place(p, u, 0, p.ahead);
        for (int side = -2; side <= 2; side += 4) if (b.chance(0.6)) p.open(side, 0, 1, Clutter.crate());
        if (b.chance(0.6)) for (int u = -1; u <= 1; u++) p.put(u, -1, 1, k.log(p.right.getAxis()));
    }

    /** Sharpened poles against whoever comes in the night. */
    private static void stakes(Plan p, Brush b, Look k) {
        for (int u = -3; u <= 3; u++) {
            if (b.chance(0.2)) continue;
            BlockPos q = p.at(u, (int) Math.round(-Math.cos(u * 0.5) * 1.2), 0);
            int y = floor(b, q.getX(), q.getZ(), q.getY());
            if (y == Settlement.NONE || Math.abs(y - q.getY()) > 5) continue;
            q = q.atY(y + 1);
            int high = b.in(1, 2);
            for (int n = 0; n < high; n++) b.open(q.above(n), k.log(Direction.Axis.Y));
            BlockState tip = (k.below ? Blocks.POINTED_DRIPSTONE : dev.frostbound.nether.NetherModule.EVERFROST_ICICLE.get()).defaultBlockState();
            if (b.isOpen(q.above(high))) b.force(q.above(high), k.below ? tip : dev.frostbound.nether.EverfrostIcicleBlock.segment(tip, Direction.UP, 0, 1));
        }
    }

    private static void trophy(Plan p, Brush b, Look k, Kind kind) {
        int high = b.in(3, 4);
        for (int y = 1; y <= high; y++) p.put(0, 0, y, k.log(Direction.Axis.Y));
        p.open(0, 0, high + 1, skull(b));
        for (int side = -1; side <= 1; side += 2) {
            p.put(side, 0, high, k.fence);
            p.open(side, 0, high + 1, b.chance(0.4) ? skull(b) : Brush.AIR);
            if (b.chance(0.7)) p.open(side, 0, high - 1, b.chance(0.5) ? Brush.CHAIN : Plan.hung(() -> Blocks.SOUL_LANTERN));
        }
        if (kind != Kind.HOLLOW && kind != Kind.BELOW) banner(p, 0, 1, high - 1, p.ahead);
    }

    private static void bones(Plan p, Brush b) {
        for (int n = 0, m = b.in(4, 7); n < m; n++) {
            int u = b.in(-2, 2), v = b.in(-2, 2);
            p.open(u, v, 1, b.chance(0.55) ? Brush.pillar(() -> Blocks.BONE_BLOCK, b.any(Direction.Axis.X, Direction.Axis.Z)) : skull(b));
        }
    }

    /** They bury their own, after a fashion. */
    private static void graves(Plan p, Brush b, Look k) {
        for (int u = -2; u <= 2; u += 2) {
            if (b.chance(0.2)) continue;
            p.put(u, -1, 1, Blocks.COBBLED_DEEPSLATE_WALL);
            p.open(u, -1, 2, b.chance(0.5) ? skull(b) : Brush.AIR);
            for (int v = 0; v <= 1; v++) p.put(u, v, 0, Blocks.COARSE_DIRT);
            p.open(u, 0, 1, Plan.drift(b.in(2, 4)));
        }
    }

    private static void wood(Plan p, Brush b, Look k) {
        for (int u = -1; u <= 1; u++) for (int y = 1; y <= (u == 0 ? 2 : b.in(1, 2)); y++) p.put(u, -1, y, k.log(p.ahead.getAxis()));
        p.put(b.in(-1, 1), 1, 1, k.log(Direction.Axis.Y));                                    // the chopping block
        if (b.chance(0.5)) p.open(2, 0, 1, Clutter.crate());
    }

    private static void tools(Plan p, Brush b, Look k) {
        p.put(-1, 0, 1, Blocks.SMITHING_TABLE);
        p.put(0, 0, 1, Blocks.STONECUTTER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        store(p, b, 1, 0, 1, "camp_dig");
        for (int side = -2; side <= 2; side += 4) for (int y = 1; y <= 3; y++) p.put(side, 0, y, k.fence);
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) p.put(u, v, 4, v == 0 ? hide() : pelt());
        lamp(p, b, k, 0, 0, 3);
    }

    /** Somebody's snowman, and what the archers think of it. */
    private static void butt(Plan p, Brush b) {
        p.put(0, 0, 1, Blocks.SNOW_BLOCK);
        p.put(0, 0, 2, Blocks.SNOW_BLOCK);
        if (b.chance(0.7)) p.put(0, 0, 3, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, p.ahead));
        else p.open(0, 1, 1, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.side()));
        p.put(0, -1, 1, Blocks.HAY_BLOCK);
        if (b.chance(0.5)) p.put(0, -1, 2, Blocks.HAY_BLOCK);
    }

    /** Racks are stocked where they are placed. */
    private static final class RackAt {
        static void place(Plan p, int u, int v, Direction look) {
            BlockPos q = p.at(u, v, 1);
            if (p.b.reach(q) && p.b.isOpen(q)) OutpostModule.rack(p.b.level(), q, look);
        }
    }

    // ------------------------------------------------------------------------- for the structure
    /** Whether one of the towns of the land lies within this distance. They have been there longer. */
    public static boolean settled(WorldGenLevel level, int x, int z, int margin) {
        var land = Settlement.land(level);
        for (Settlement.Kind kind : TOWNS) {
            if (kind.biome() != null && !near(land, x, z, kind)) continue;
            if (Settlement.near(level, kind, x, z, kind.radius() + margin) != null) return true;
        }
        return false;
    }

    private static boolean near(Settlement.Land land, int x, int z, Settlement.Kind kind) {
        for (int dx = -64; dx <= 64; dx += 64) for (int dz = -64; dz <= 64; dz += 64) if (land.is(x + dx, z + dz, kind.biome())) return true;
        return false;
    }

    private static final List<Settlement.Kind> TOWNS = Arrays.asList(Harbor.HARBOR, Harbor.COVE, Hamlets.POST.kind, Hamlets.FEAST.kind, Hamlets.BATH_HOUSES.kind, Hamlets.GUILD.kind, Outposts.MUSIC_SCHOOL.kind, Outposts.QUILT_GREEN.kind,
            Outposts.SCRIBES.kind, Outposts.CURE.kind, Outposts.WATCH.kind, Landing.TOWN.kind, ValveNine.TOWN.kind, Toastwood.TOWN.kind, Trestle.TOWN.kind, AlmondGulch.TOWN.kind, WaferArch.TOWN.kind, Survey.TOWN.kind, Glade.TOWN.kind, SpindleHollow.TOWN.kind);

    static ResourceKey<net.minecraft.world.level.storage.loot.LootTable> table(String land) {
        return ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/camp/" + land));
    }
}

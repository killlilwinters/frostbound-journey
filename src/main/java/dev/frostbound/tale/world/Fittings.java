package dev.frostbound.tale.world;

import dev.frostbound.keeper.BellRopeBlock;
import dev.frostbound.keeper.CreepingFrostBlock;
import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.keeper.Seal;
import dev.frostbound.nether.EverfrostIcicleBlock;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.tale.CathedralBlocks.Glass;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.StarBlocks;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the great church was full of when its candles stopped: a wedding, a service that had gone on too long, a roof half mended, bells nobody dared to ring any more. All of
 * it in the building's own measure ({@link Dom}): x to the south of the middle line, z from the west door, y from the floor.
 */
final class Fittings {
    private static final Supplier<Block> OAK = () -> Blocks.DARK_OAK_PLANKS, STAIR = () -> Blocks.DARK_OAK_STAIRS, OAK_SLAB = () -> Blocks.DARK_OAK_SLAB, FENCE = () -> Blocks.DARK_OAK_FENCE;

    private final Dom.Fit f;

    private Fittings(Dom.Fit f) {
        this.f = f;
    }

    static void place(Dom.Fit f) {
        Fittings all = new Fittings(f);
        all.aisles();
        all.pulpit();
        all.choir();
        all.banners();
        all.font();
        all.cloakroom();
        all.ringers();
        all.clock();
        all.anchors();
        all.reliquary();
    }

    private void put(int x, int y, int z, BlockState s) {
        f.put(x, y, z, s);
    }

    private void put(int x, int y, int z, Supplier<? extends Block> block) {
        f.put(x, y, z, block.get().defaultBlockState());
    }

    private BlockState stairs(Supplier<? extends Block> block, int dx, int dz, boolean top) {
        return Brush.stairs(block, f.d().way(dx, dz), top);
    }

    private static BlockState shaft() {
        return Brush.pillar(CathedralBlocks.SOOT_BLACKENED_PILLAR, Direction.Axis.Y);
    }

    private static BlockState soot() {
        return CathedralBlocks.SOOT_BLACKENED_ASHLAR.get().defaultBlockState();
    }

    private static BlockState finial() {
        return CathedralBlocks.SOOT_BLACKENED_ASHLAR_WALL.get().defaultBlockState();
    }

    private static BlockState trim() {
        return Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    }

    private static BlockState candles(int n) {
        return Plan.candles(n);
    }

    private static BlockState carpet(DyeColor color) {
        return Blocks.CARPET.pick(color).defaultBlockState();
    }

    // ------------------------------------------------------------------------- the aisles
    private void aisles() {
        sideAltar(1, 24, Glass.SAPPHIRE);
        confessional(1, 31);
        sideAltar(1, 38, Glass.RUBY);
        scaffold(1, 45);
        bier(1, 53);
        votive(-1, 24);
        sideAltar(-1, 31, Glass.EMERALD);
        bier(-1, 39);
        confessional(-1, 45);
        sideAltar(-1, 52, Glass.GOLD);
        for (int side = -1; side <= 1; side += 2) {
            sideAltar(side, 80, Glass.AMETHYST);
            votive(side, 87);
        }
    }

    /** A small altar against the wall, with a painted pane over it that still has a little light of its own. */
    private void sideAltar(int side, int z, Glass glass) {
        for (int k = 0; k <= 4; k++) {
            boolean end = k == 0 || k == 4;
            for (int y = 1; y <= (end ? 5 : 2); y++) put(side * 13, y, z + k, end ? shaft() : soot());
            if (end) put(side * 13, 6, z + k, finial());
            else {
                for (int y = 3; y <= (k == 2 ? 5 : 4); y++) put(side * 13, y, z + k, CathedralBlocks.STAINED.get(k == 2 && y == 4 ? Glass.ROSE_MOSAIC : glass));
                put(side * 13, k == 2 ? 6 : 5, z + k, k == 2 ? finial() : stairs(CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, 0, k == 1 ? 1 : -1, false));
                put(side * 12, 1, z + k, trim());
                put(side * 12, 2, z + k, k == 2 ? CathedralBlocks.SANCTUARY_CANDLE_SHRINE.get().defaultBlockState() : candles(2 + k / 2));
                put(side * 11, 1, z + k, carpet(DyeColor.BLACK));
            }
        }
        put(side * 10, 1, z + 2, stairs(STAIR, -side, 0, false));                                                  // somebody was kneeling here
    }

    /** Two seats and a wall between them. One of the doors is shut. */
    private void confessional(int side, int z) {
        for (int k = 0; k <= 4; k++) {
            boolean wall = k % 2 == 0;
            for (int x = 12; x <= 13; x++) {
                for (int y = 1; y <= 3; y++) if (wall) put(side * x, y, z + k, y == 3 && x == 12 ? Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y) : OAK.get().defaultBlockState());
                put(side * x, 4, z + k, x == 13 ? OAK.get().defaultBlockState() : stairs(STAIR, side, 0, false));
            }
            put(side * 13, 5, z + k, wall ? FENCE.get().defaultBlockState() : Plan.slab(OAK_SLAB, false));
            if (wall) continue;
            if (k == 1) {
                put(side * 13, 1, z + k, stairs(STAIR, side, 0, false));
                for (int y = 1; y <= 3; y++) put(side * 12, y, z + k, y == 3 ? stairs(STAIR, side, 0, true) : Brush.AIR);
            } else {
                f.weeper(side * 13, 1, z + k, -side, 0);
                for (int y = 1; y <= 3; y++) put(side * 12, y, z + k, y == 3 ? OAK.get().defaultBlockState() : FENCE.get().defaultBlockState());
            }
        }
        if (f.here(f.d().pos(side * 11, 2, z + 2))) Clutter.plaque(f.b(), f.d().pos(side * 11, 2, z + 2), f.d().way(-side, 0), "abbey.confession");
        put(side * 11, 1, z + 4, candles(3));
    }

    /** Steps full of small candles, one for every name somebody did not want to forget. */
    private void votive(int side, int z) {
        for (int k = 0; k < 4; k++) {
            put(side * 13, 1, z + k, soot());
            put(side * 13, 2, z + k, trim());
            put(side * 13, 3, z + k, candles(1 + Math.floorMod(k * 3 + z, 4)));
            put(side * 12, 1, z + k, soot());
            put(side * 12, 2, z + k, candles(4 - Math.floorMod(k + z, 3)));
            put(side * 11, 1, z + k, k % 3 == 0 ? candles(2) : carpet(DyeColor.GRAY));
        }
    }

    /** Somebody waits here under a black cloth for a service that never came to an end. */
    private void bier(int side, int z) {
        for (int k = 0; k < 3; k++) {
            put(side * 11, 1, z + k, k == 1 ? OAK.get().defaultBlockState() : stairs(STAIR, 0, k == 0 ? -1 : 1, true));
            put(side * 11, 2, z + k, k == 0 ? candles(1) : carpet(k == 1 ? DyeColor.WHITE : DyeColor.BLACK));
        }
        for (int k = -1; k <= 3; k += 4) for (int x = 9; x <= 13; x += 4) {
            put(side * x, 1, z + k, finial());
            put(side * x, 2, z + k, finial());
            put(side * x, 3, z + k, candles(3));
        }
    }

    /** The masons had got as far as this with the holes in the roof. */
    private void scaffold(int side, int z) {
        BlockState pole = Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0);
        for (int[] at : new int[][] {{11, 0, 7}, {12, 0, 7}, {11, 1, 7}, {12, 1, 7}, {11, 3, 4}, {12, 3, 4}}) for (int y = 1; y <= at[2]; y++) put(side * at[0], y, z + at[1], pole);
        for (int x = 11; x <= 12; x++) for (int k = 2; k <= 4; k++) if (k != 3) put(side * x, 5, z + k, Plan.slab(() -> Blocks.SPRUCE_SLAB, k == 2));
        put(side * 12, 8, z, Clutter.barrel(Direction.UP));
        put(side * 11, 5, z + 3, Clutter.crate());
        for (int k = 0; k < 3; k++) {
            put(side * 9, 1, z + 1 + k, k == 1 ? soot() : Plan.slab(CathedralBlocks.SOOT_BLACKENED_ASHLAR_SLAB, false));
            put(side * 13, 1, z + 2 + k, soot());
            if (k < 2) put(side * 13, 2, z + 2 + k, k == 0 ? soot() : stairs(CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, 0, -1, false));
        }
        put(side * 10, 1, z + 5, () -> Blocks.SMITHING_TABLE);
        put(side * 10, 1, z - 1, Clutter.barrel(Direction.UP));
    }

    // ------------------------------------------------------------------------- where he preached
    /** Against the last pier of the nave, up five steps, under a pointed lid. His first volume lies open on it. */
    private void pulpit() {
        for (int x = -6; x <= -4; x++) for (int z = 55; z <= 57; z++) {
            put(x, 3, z, OAK);
            boolean corner = x != -5 && z != 56;
            if (corner) for (int y = 1; y <= 2; y++) put(x, y, z, y == 1 ? soot() : finial());
            boolean back = x == -6 && z == 56, way = x == -6 && z == 57;                                              // a panelled back against the pier, and the head of the stair
            if ((x != -5 || z != 56) && !way) put(x, 4, z, x == -4 && z == 56 ? Brush.AIR : (back ? OAK : FENCE).get().defaultBlockState());
            if (back || corner && !way) for (int y = 5; y <= 7; y++) put(x, y, z, (back ? OAK : FENCE).get().defaultBlockState());       // they carry the lid
            put(x, 8, z, x == -5 && z == 56 ? OAK.get().defaultBlockState() : corner ? Plan.slab(OAK_SLAB, false) : stairs(STAIR, Integer.signum(-5 - x), Integer.signum(56 - z), false));
        }
        put(-5, 9, 56, shaft());
        put(-5, 10, 56, finial());
        put(-5, 11, 56, () -> Blocks.LIGHTNING_ROD.waxed().oxidized());
        put(-5, 7, 56, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(-5, 1, 56, shaft());
        put(-5, 2, 56, shaft());
        for (int k = 0; k < 3; k++) {                                                                                 // the stair comes up from the crossing
            for (int y = 1; y < 3 - k; y++) put(-6, y, 58 + k, soot());
            put(-6, 3 - k, 58 + k, stairs(CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, 0, -1, false));
        }
        BlockPos desk = f.d().pos(-4, 4, 56);
        if (f.here(desk)) Clutter.lectern(f.b(), desk, f.d().way(-1, 0), "corvin_1");
    }

    // ------------------------------------------------------------------------- where they sang
    private void choir() {
        for (int side = -1; side <= 1; side += 2) for (int z = 74; z <= 83; z++) {
            if (z >= 77 && z <= 79) continue;                                                                          // the pier, and a way through beside it
            put(side * 7, 1, z, OAK);
            for (int y = 2; y <= 4; y++) put(side * 7, y, z, OAK);
            put(side * 7, 5, z, z % 2 == 0 ? FENCE.get().defaultBlockState() : Plan.slab(OAK_SLAB, false));
            put(side * 6, 1, z, OAK);
            put(side * 6, 2, z, stairs(STAIR, side, 0, false));
            put(side * 6, 5, z, stairs(STAIR, side, 0, true));
            put(side * 5, 1, z, stairs(STAIR, side, 0, false));
            if (z % 3 != 0) continue;
            put(side * 4, 1, z, OAK);
            put(side * 4, 2, z, z % 2 == 0 ? candles(2) : ArchiveBlocks.STACKED_TOMES.get().defaultBlockState());
        }
        f.weeper(6, 3, 75, -1, 0);
        f.weeper(-6, 3, 82, 1, 0);
    }

    /** Long dark cloths on the piers of the nave, with the abbey's star on them. */
    private void banners() {
        for (int z = 29; z <= 85; z += 7) if (Math.abs(z - Dom.CROSS) > 8) for (int side = -1; side <= 1; side += 2) {
            BlockPos at = f.d().pos(side * 5, 9, z);
            if (!f.here(at) || !f.b().isOpen(at)) continue;
            f.b().force(at, Blocks.WALL_BANNER.pick(DyeColor.BLACK).defaultBlockState().setValue(WallBannerBlock.FACING, f.d().way(-side, 0)));
            if (!(f.b().level().getBlockEntity(at) instanceof BannerBlockEntity banner)) continue;
            var patterns = f.b().level().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
            BannerPatternLayers cloth = new BannerPatternLayers.Builder().add(patterns.getOrThrow(BannerPatterns.GRADIENT_UP), DyeColor.BLUE).add(patterns.getOrThrow(BannerPatterns.STRAIGHT_CROSS), DyeColor.LIGHT_BLUE)
                .add(patterns.getOrThrow(BannerPatterns.RHOMBUS_MIDDLE), DyeColor.WHITE).add(patterns.getOrThrow(BannerPatterns.CIRCLE_MIDDLE), DyeColor.BLUE).add(patterns.getOrThrow(BannerPatterns.BORDER), DyeColor.BLACK).build();
            banner.applyComponents(DataComponentMap.EMPTY, DataComponentPatch.builder().set(DataComponents.BANNER_PATTERNS, cloth).build());
        }
    }

    // ------------------------------------------------------------------------- the south tower
    /** At the foot of the south tower they gave their children names. The lid still hangs over the water. */
    private void font() {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double r = Math.hypot(x, z);
            if (r > 4.3) continue;
            boolean along = Math.abs(x) > Math.abs(z);
            put(16 + x, 1, 11 + z, r > 3.3 ? stairs(CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, along ? -Integer.signum(x) : 0, along ? 0 : -Integer.signum(z), false) : soot());
            if (r < 1.5) put(16 + x, 2, 11 + z, x == 0 && z == 0 ? trim() : stairs(CathedralBlocks.SOOT_BLACKENED_ASHLAR_STAIRS, x != 0 ? -Integer.signum(x) : 0, x != 0 ? 0 : -Integer.signum(z), true));
            if (r < 1.5) put(16 + x, 6, 11 + z, x == 0 && z == 0 ? OAK.get().defaultBlockState() : x * z == 0 ? stairs(STAIR, -Integer.signum(x), -Integer.signum(z), false) : Plan.slab(OAK_SLAB, false));
            if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                put(16 + x, 2, 11 + z, finial());
                put(16 + x, 3, 11 + z, candles(3));
            }
        }
        put(16, 3, 11, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        put(16, 7, 11, shaft());
        put(16, 8, 11, finial());
        for (int y = 9; y <= 25; y++) put(16, y, 11, Brush.CHAIN);
        for (int k = -1; k <= 1; k++) put(23, 1, 12 + k, stairs(STAIR, 1, 0, false));
        put(23, 1, 16, Clutter.barrel(Direction.UP));
        put(22, 1, 18, () -> Blocks.CAULDRON);
        put(9, 1, 5, Blocks.SOUL_LANTERN.defaultBlockState());
        put(23, 1, 18, Blocks.SOUL_LANTERN.defaultBlockState());
        f.mourner(20, 1, 17, -1, 0);
        f.mourner(9, 1, 17, 1, 0);
        f.weeper(12, 1, 4, 0, 1);
    }

    /** One flight up, the ropes. They are tied up as high as a man can reach. */
    private void ringers() {
        for (int[] rope : new int[][] {{0, 0, 30}, {3, 2, 31}, {-3, 2, 30}, {2, -3, 32}, {-3, -3, 31}}) {
            for (int y = 49; y >= rope[2]; y--) {
                put(16 + rope[0], y, 11 + rope[1], KeeperBlocks.BELL_ROPE.get().defaultBlockState().setValue(BellRopeBlock.PART, y == rope[2] ? BellRopeBlock.Part.TAIL : y == rope[2] + 1 ? BellRopeBlock.Part.GRIP : BellRopeBlock.Part.ROPE));
            }
        }
        for (int k = -1; k <= 1; k++) {
            put(11, 27, 15 + k, k == 0 ? OAK.get().defaultBlockState() : FENCE.get().defaultBlockState());
            put(11, 28, 15 + k, k == 0 ? candles(3) : Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
            put(9, 27, 15 + k, stairs(STAIR, -1, 0, false));
            put(13, 27, 15 + k, stairs(STAIR, 1, 0, false));
        }
        put(22, 27, 17, Clutter.barrel(Direction.UP));
        put(22, 28, 17, Clutter.crate());
        put(21, 27, 18, Clutter.crate());
        put(9, 27, 5, Blocks.SOUL_LANTERN.defaultBlockState());
        f.weeper(20, 27, 16, -1, 0);
        BlockPos desk = f.d().pos(16, 27, 17);
        if (f.here(desk)) Clutter.lectern(f.b(), desk, f.d().way(0, -1), "corvin_2");
        BlockPos board = f.d().pos(14, 28, 18);
        if (f.here(board)) Clutter.plaque(f.b(), board, f.d().way(0, -1), "abbey.ropes");
    }

    // ------------------------------------------------------------------------- the north tower
    /** The guests of the wedding had left their coats and their presents here. */
    private void cloakroom() {
        for (int row = 0; row < 2; row++) for (int k = 0; k <= 8; k++) {                                              // racks, and what hangs on them
            int x = -20 + k, z = 7 + row * 8;
            boolean post = k % 4 == 0;
            put(x, 1, z, post ? FENCE.get().defaultBlockState() : carpet(k % 3 == 0 ? DyeColor.BROWN : DyeColor.GRAY));
            put(x, 2, z, post ? FENCE.get().defaultBlockState() : Brush.AIR);
            put(x, 3, z, Plan.slab(OAK_SLAB, false));
            if (!post && !(row == 1 && k == 6)) coat(x, z, k + row * 9);                                              // one peg is empty
        }
        List<Supplier<? extends Block>> gifts = List.of(ModBlocks.RED_GIFT_BLOCK, ModBlocks.GOLD_GIFT_BLOCK, ModBlocks.GREEN_GIFT_BLOCK, ModBlocks.BLUE_GIFT_BLOCK);
        int n = 0;
        for (int[] g : new int[][] {{-15, 1, 11}, {-16, 1, 11}, {-17, 1, 11}, {-16, 1, 10}, {-15, 1, 12}, {-17, 1, 12}, {-16, 1, 12}, {-16, 2, 11}, {-16, 2, 12}, {-18, 1, 10}, {-13, 1, 11}}) put(g[0], g[1], g[2], gifts.get(n++ % 4));
        put(-23, 1, 11, () -> Blocks.CARTOGRAPHY_TABLE);
        put(-23, 1, 12, OAK);
        put(-23, 2, 12, candles(2));
        put(-9, 1, 5, Blocks.SOUL_LANTERN.defaultBlockState());
        put(-23, 1, 18, Blocks.SOUL_LANTERN.defaultBlockState());
        put(-22, 1, 18, Clutter.barrel(Direction.UP));
        f.weeper(-12, 1, 11, 0, 1);
        BlockPos board = f.d().pos(-12, 2, 18);
        if (f.here(board)) Clutter.plaque(f.b(), board, f.d().way(0, -1), "abbey.guests");
    }

    private static final int[] CLOTH = {0x5A3F2B, 0x7B2E2C, 0x4A4F58, 0x3F5A3E, 0x2B2C33, 0x33476B, 0x8A6A45, 0x6B3A55};

    /** Somebody's coat on its peg. It can be taken down and worn. */
    private void coat(int x, int z, int whose) {
        BlockPos p = f.d().pos(x, 1, z);
        if (!f.here(p)) return;
        ArmorStand peg = EntityTypes.ARMOR_STAND.create(f.b().level().getLevel(), EntitySpawnReason.STRUCTURE);
        if (peg == null) return;
        Direction way = f.d().way(0, whose % 3 == 0 ? -1 : 1);
        peg.snapTo(p.getX() + 0.5, p.getY() + 0.42, p.getZ() + 0.5, way.toYRot() + (f.d().hash(x, 70, z) > 0.5 ? 6 : -5), 0);
        peg.setNoGravity(true);
        peg.setInvisible(true);
        ItemStack cloth = new ItemStack(Items.LEATHER_CHESTPLATE);
        cloth.set(DataComponents.DYED_COLOR, new DyedItemColor(CLOTH[Math.floorMod(whose * 5, CLOTH.length)]));
        peg.setItemSlot(EquipmentSlot.CHEST, cloth);
        f.b().level().addFreshEntity(peg);
    }

    /** The great clock, one flight up. It stopped at six, and ice has grown between its teeth. */
    private void clock() {
        wheel(-18, 35, 14, 4, 1);
        wheel(-12, 32, 14, 2, 0);
        wheel(-12, 39, 13, 3, 1);
        for (int x : new int[] {-23, -9}) for (int y = 27; y <= 44; y++) put(x, y, 14, Brush.pillar(() -> Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        for (int x = -22; x <= -10; x++) put(x, 44, 14, Brush.pillar(() -> Blocks.DARK_OAK_LOG, f.d().way(1, 0).getAxis()));
        for (int y = 33; y <= 49; y++) put(-16, y, 9, Brush.CHAIN);                                                   // the pendulum
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) if (x * y == 0) put(-16 + x, 31 + y, 9, StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState());
        for (int[] ice : new int[][] {{-15, 33, 14}, {-14, 34, 14}, {-15, 34, 13}, {-18, 30, 13}, {-13, 36, 13}, {-16, 29, 9}, {-16, 28, 9}, {-16, 27, 9}, {-15, 27, 9}, {-16, 27, 10}}) put(ice[0], ice[1], ice[2], Blocks.BLUE_ICE.defaultBlockState());
        put(-22, 27, 6, () -> Blocks.SMITHING_TABLE);
        put(-22, 27, 7, OAK);
        put(-22, 28, 7, dev.frostbound.citadel.CitadelModule.GEAR);
        put(-9, 27, 5, Blocks.SOUL_LANTERN.defaultBlockState());
        put(-10, 27, 17, Clutter.crate());
        put(-9, 27, 17, Clutter.barrel(Direction.UP));
        f.weeper(-20, 27, 11, 1, 0);
        BlockPos desk = f.d().pos(-16, 27, 17);
        if (f.here(desk)) Clutter.lectern(f.b(), desk, f.d().way(0, -1), "corvin_3");
        BlockPos board = f.d().pos(-18, 28, 18);
        if (f.here(board)) Clutter.plaque(f.b(), board, f.d().way(0, -1), "abbey.clock");
    }

    /** A cog wheel that stands across the tower. */
    private void wheel(int cx, int cy, int z, int radius, int turn) {
        for (int x = -radius - 1; x <= radius + 1; x++) for (int y = -radius - 1; y <= radius + 1; y++) {
            double r = Math.hypot(x, y), a = Math.atan2(y, x);
            boolean rim = Math.abs(r - radius) < 0.6, spoke = r < radius && (x == 0 || y == 0), tooth = r >= radius + 0.6 && r < radius + 1.3 && Math.floorMod((int) Math.round(a * (radius * 2) / Math.PI) + turn, 2) == 0;
            if (rim || tooth) put(cx + x, cy + y, z, StarBlocks.WEATHERED_BRASS_BLOCK.get().defaultBlockState());
            else if (spoke) put(cx + x, cy + y, z, r < 1 ? Blocks.COPPER_BLOCK.waxed().weathered().defaultBlockState() : Brush.CHAIN.setValue(RotatedPillarBlock.AXIS, x == 0 ? Direction.Axis.Y : f.d().way(1, 0).getAxis()));
        }
    }

    // ------------------------------------------------------------------------- what holds the seal
    /** In each belfry a heart of ice has grown down from where the bell hangs, or should hang. */
    private void anchors() {
        for (int side = -1; side <= 1; side += 2) {
            int x = side * 16, from = side > 0 ? 56 : 59;                                                          // the south tower has kept its bell
            BlockPos heart = f.d().pos(x, 53, 11);
            if (f.here(heart)) f.b().force(heart, KeeperBlocks.SPIRE_ANCHOR.get().defaultBlockState());
            put(x, 52, 11, Blocks.BLUE_ICE.defaultBlockState());
            for (int[] foot : new int[][] {{1, 0, 2}, {-1, 0, 1}, {0, 1, 1}, {0, -1, 2}, {1, 1, 1}, {-1, -1, 1}, {2, 0, 1}, {0, -2, 1}, {-1, 2, 1}}) spike(x + foot[0], 52, 11 + foot[1], Direction.UP, foot[2]);
            // from where the bell hangs, or should hang, the ice has grown down toward it
            put(x, from, 11, Blocks.BLUE_ICE.defaultBlockState());
            for (int[] limb : new int[][] {{1, 0, 2}, {-1, 0, 1}, {0, 1, 2}, {0, -1, 1}, {1, -1, 1}, {-1, 1, 1}}) {
                put(x + limb[0], from + 1, 11 + limb[1], Blocks.BLUE_ICE.defaultBlockState());
                spike(x + limb[0], from, 11 + limb[1], Direction.DOWN, limb[2]);
            }
            put(x, from + 1, 11, Blocks.BLUE_ICE.defaultBlockState());
            spike(x, from - 1, 11, Direction.DOWN, Math.min(2, from - 54));
            veins(x, 52, 11, 7, 5, side);
        }
    }

    private void spike(int x, int y, int z, Direction tip, int length) {
        for (int i = 0; i < length; i++) put(x, y + tip.getStepY() * i, z, EverfrostIcicleBlock.segment(NetherModule.EVERFROST_ICICLE.get().defaultBlockState(), tip, i, length));
    }

    /** Cracks that run out over a floor from one spot, forking as they go. */
    private void veins(int cx, int y, int cz, int many, int reach, int salt) {
        Set<Long> all = new HashSet<>();
        for (int i = 0; i < many; i++) {
            double a = (i + 0.6 * f.d().hash(i, 60 + salt, 1)) * Mth.TWO_PI / many;
            int x = 0, z = 0, steps = reach + (int) (4 * f.d().hash(i, 60 + salt, 2));
            for (int n = 0; n < steps; n++) {
                a += (f.d().hash(i, 64 + salt, n) - 0.5) * 0.8;
                double wx = Math.abs(Math.cos(a)), wz = Math.abs(Math.sin(a));
                if (f.d().hash(i, 68 + salt, n) * (wx + wz) < wx) x += Math.cos(a) > 0 ? 1 : -1;
                else z += Math.sin(a) > 0 ? 1 : -1;
                all.add(BlockPos.asLong(x, 0, z));
            }
        }
        all.add(0L);
        for (long at : all) {
            int x = BlockPos.getX(at), z = BlockPos.getZ(at);
            if (at == 0L || !f.b().get(f.d().pos(cx + x, y - 1, cz + z)).canOcclude()) continue;
            BlockState crack = KeeperBlocks.CREEPING_FROST.get().defaultBlockState().setValue(CreepingFrostBlock.ON, Direction.DOWN);
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                boolean rung = d[0] != 0 && all.contains(BlockPos.asLong(x, 0, z + 1)) && all.contains(BlockPos.asLong(x + d[0], 0, z + 1));
                crack = CreepingFrostBlock.arm(crack, f.d().way(d[0], d[1]), !rung && all.contains(BlockPos.asLong(x + d[0], 0, z + d[1])));
            }
            put(cx + x, y, cz + z, crack);
        }
    }

    /** What the abbey thought most of lies in the middle chapel. While he keeps the church, none of the three can be entered. */
    private void reliquary() {
        BlockPos chest = f.d().pos(0, 2, 105);
        put(0, 1, 105, trim());
        if (f.here(chest)) {
            f.b().force(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, f.d().way(0, -1)));
            f.b().stock(chest, "reliquary");
        }
        for (int side = -1; side <= 1; side += 2) {
            put(side, 1, 105, () -> Blocks.GOLD_BLOCK);
            put(side, 2, 105, candles(4));
            put(side * 2, 1, 104, CathedralBlocks.SANCTUARY_CANDLE_SHRINE.get().defaultBlockState());
        }
        for (int[] c : Seal.chapels()) {
            BlockPos p = f.d().pos(c[0], c[1], c[2]);
            if (f.here(p) && f.b().get(p).isAir()) f.b().force(p, KeeperBlocks.SEAL_ICE.get().defaultBlockState());
        }
    }
}

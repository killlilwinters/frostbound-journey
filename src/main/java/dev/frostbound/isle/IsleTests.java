package dev.frostbound.isle;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.LighthouseIsle;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.FrostCorsair;
import dev.frostbound.entity.mob.FrostPirateCaptain;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One can walk from the sea to the star and to every chest, nobody takes the star before the captain is beaten, and he fights the way he should. */
final class IsleTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("isle_ways", () -> IsleTests::ways);
        tests.register("lamp_ward", () -> IsleTests::ward);
        tests.register("lamp_keeper", () -> IsleTests::keeper);
        tests.register("lamp_crew", () -> IsleTests::crew);
        tests.register("lamp_gunner", () -> IsleTests::gunner);
        tests.register(bus);
    }

    // ------------------------------------------------------------------------------------------------- the island as it is drawn
    private static final int R = LighthouseIsle.REACH, LOW = -LighthouseIsle.DOWN, HIGH = LighthouseIsle.UP;

    /** What a pair of feet makes of a drawing. */
    private static final class Walk {
        final LighthouseIsle isle;
        final byte[] kind;                                                                                  // 0 air, 1 in the way, 2 low enough to step into, 3 to climb, 4 water
        final boolean[] been = new boolean[(2 * R + 1) * (2 * R + 1) * (HIGH - LOW + 1)];

        Walk(LighthouseIsle isle, BlockState[] states) {
            this.isle = isle;
            kind = new byte[states.length];
            for (int i = 1; i < states.length; i++) {
                BlockState s = states[i];
                var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                kind[i] = (byte) (s.getBlock() instanceof LadderBlock || s.getBlock() instanceof TrapDoorBlock ? 3 : s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock ? 0
                    : !s.getFluidState().isEmpty() && shape.isEmpty() ? 4 : shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y) <= 0.5 ? 2 : shape.max(Direction.Axis.Y) > 1 ? 5 : 1);
            }
        }

        int at(int x, int y, int z) {
            if (Math.abs(x) > R || Math.abs(z) > R || y < LOW || y > HIGH) return y <= 0 ? 4 : 0;
            int id = isle.cell(x, y, z);
            return id == 0 ? y <= 0 ? 4 : 0 : kind[id];
        }

        boolean open(int x, int y, int z) { return at(x, y, z) % 5 != 1 && at(x, y, z) != 5; }

        boolean holds(int x, int y, int z) { return at(x, y, z) >= 2 || at(x, y - 1, z) == 1 || at(x, y - 1, z) == 3; }

        int index(int x, int y, int z) { return ((x + R) * (2 * R + 1) + z + R) * (HIGH - LOW + 1) + y - LOW; }

        void from(int x0, int y0, int z0) {
            ArrayDeque<int[]> open = new ArrayDeque<>();
            open.add(new int[] {x0, y0, z0});
            been[index(x0, y0, z0)] = true;
            while (!open.isEmpty()) {
                int[] c = open.remove();
                int x = c[0], y = c[1], z = c[2];
                if (at(x, y, z) >= 3 || at(x, y - 1, z) >= 3 || at(x, y, z) == 4) {
                    step(open, x, y - 1, z);
                    if (at(x, y, z) >= 3) step(open, x, y + 1, z);
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (Math.abs(nx) > R || Math.abs(nz) > R) continue;
                    if (this.open(x, y + 2, z)) step(open, nx, y + 1, nz);
                    for (int down = 0; down <= 4 && this.open(nx, y - down, nz) && this.open(nx, y + 1 - down, nz); down++) if (step(open, nx, y - down, nz)) break;
                }
            }
        }

        private boolean step(ArrayDeque<int[]> open, int x, int y, int z) {
            if (y <= LOW + 1 || y >= HIGH - 1 || !this.open(x, y, z) || !this.open(x, y + 1, z) || !holds(x, y, z)) return false;
            int i = index(x, y, z);
            if (!been[i]) {
                been[i] = true;
                open.add(new int[] {x, y, z});
            }
            return true;
        }

        /** Whether an arm reaches there from some place where one can stand. */
        boolean near(int x, int y, int z, int arm) {
            for (int dx = -arm; dx <= arm; dx++) for (int dz = -arm; dz <= arm; dz++) for (int dy = -2; dy <= 1; dy++)
                if (Math.abs(dx) + Math.abs(dz) <= arm && Math.abs(x + dx) <= R && Math.abs(z + dz) <= R && y + dy > LOW && y + dy < HIGH && been[index(x + dx, y + dy, z + dz)]) return true;
            return false;
        }
    }

    private static void ways(GameTestHelper t) {
        List<String> faults = new ArrayList<>();
        for (long seed : new long[] {1, 327965, -88112233L}) {
            var isle = new LighthouseIsle(seed);
            Walk walk = new Walk(isle, BlockSpecs.states(isle));
            walk.from(-R, 0, -R);
            for (Canvas.Chest c : isle.chests) {
                if (t.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + c.table()))) == LootTable.EMPTY) faults.add("there is no " + c.table());
                if (!walk.near(c.x(), c.y(), c.z(), 2)) faults.add(seed + ": nobody comes to the chest " + c.table() + " at " + c.x() + ", " + c.y() + ", " + c.z());
            }
            for (Canvas.Marker m : isle.markers) {
                if (m.name().equals("archer") && m.y() > 40 && m.x() != 8 || m.name().equals("wraith") || m.name().equals("boat")) continue;
                if (!walk.near(m.x(), m.y(), m.z(), 1)) faults.add(seed + ": nobody comes to the " + m.name() + " at " + m.x() + ", " + m.y() + ", " + m.z());
            }
            if (!walk.near(LighthouseIsle.TX, LighthouseIsle.STAR, LighthouseIsle.TZ, 3)) faults.add(seed + ": nobody comes to the star");
            if (isle.markers.stream().filter(m -> m.name().equals("captain")).count() != 1) faults.add(seed + ": not one captain");
        }
        com.mojang.logging.LogUtils.getLogger().info("Ways on the lighthouse islands: {}", String.join("; ", faults));
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    // ------------------------------------------------------------------------------------------------------------- the ward
    private static ServerPlayer fighter(GameTestHelper t, BlockPos at) {
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(at)));
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.removeAllEffects();                                                                         // the other tests want somebody whom nothing hurts
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900);
        player.setHealth(900);
        return player;
    }

    private static void floor(GameTestHelper t) { for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SPRUCE_PLANKS); }

    private static <T extends Mob> T bring(GameTestHelper t, net.minecraft.world.entity.EntityType<T> type, BlockPos at) {
        ServerLevel level = t.getLevel();
        T mob = type.create(level, EntitySpawnReason.STRUCTURE);
        BlockPos p = t.absolutePos(at);
        mob.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(p), EntitySpawnReason.STRUCTURE, null);
        level.addFreshEntity(mob);
        return mob;
    }

    private static void ward(GameTestHelper t) {
        floor(t);
        ServerLevel level = t.getLevel();
        BlockPos cradle = new BlockPos(7, 3, 7), star = cradle.above(), lamp = t.absolutePos(cradle), top = lamp.above();
        t.setBlock(cradle.below(), Blocks.CALCITE);
        t.setBlock(cradle, IsleModule.CRADLE.get());
        t.setBlock(star, ModBlocks.AURORA_STAR_BLOCK.get());
        LampCradleBlock.Lamp held = (LampCradleBlock.Lamp) level.getBlockEntity(lamp);
        held.found(lamp.offset(-20, 0, 0));
        ServerPlayer player = fighter(t, new BlockPos(4, 2, 7));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_PICKAXE));
        FrostPirateCaptain captain = bring(t, ModEntities.FROST_PIRATE_CAPTAIN.get(), new BlockPos(11, 2, 11));
        captain.setNoAi(true);
        t.runAfterDelay(25, () -> {
            for (BlockPos at : new BlockPos[] {top, lamp}) {
                player.gameMode.destroyBlock(at);
                t.assertFalse(level.getBlockState(at).isAir(), "The ward lets go of " + at.toShortString());
                t.assertTrue(level.getBlockState(at).getDestroyProgress(player, level, at) == 0, "The pick bites into the ward");
            }
            level.explode(null, top.getX() + 0.5, top.getY() + 1.5, top.getZ() + 0.5, 4, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            t.assertFalse(level.getBlockState(top).isAir() || level.getBlockState(lamp).isAir(), "Powder breaks the ward");
            captain.setNoAi(false);
            captain.hurtServer(level, level.damageSources().playerAttack(player), 5000);
            t.assertTrue(captain.isDeadOrDying(), "He cannot be beaten");
            t.assertFalse(held.warded(), "The ward outlives its keeper");
            t.assertTrue(Advances.has(player, "last_watch"), "Nobody has heard that the watch is over");
        });
        t.runAfterDelay(30, () -> {
            t.assertTrue(player.gameMode.destroyBlock(top) && level.getBlockState(top).isAir(), "The star cannot be taken");
            t.assertFalse(held.shines(), "It shines without a star");
        });
        t.runAfterDelay(45, () -> {
            t.assertFalse(AuroraLights.Kept.get(level).known.contains(lamp) && held.shines(), "Ships still steer by it");
            t.setBlock(cradle, Blocks.AIR);
            CitadelTests.leave(player);
            t.succeed();
        });
    }

    // ---------------------------------------------------------------------------------------------------------- the captain
    private static void keeper(GameTestHelper t) {
        floor(t);
        ServerLevel level = t.getLevel();
        ServerPlayer player = fighter(t, new BlockPos(3, 2, 3));
        FrostPirateCaptain captain = bring(t, ModEntities.FROST_PIRATE_CAPTAIN.get(), new BlockPos(10, 2, 10));
        captain.setHomeTo(t.absolutePos(new BlockPos(7, 2, 7)), 9);
        captain.setTarget(player);
        t.assertTrue(captain.getMaxHealth() >= 200 && (captain.getMaxHealth() - 200) % 90 == 0 && captain.getHealth() == captain.getMaxHealth(), "He has " + captain.getMaxHealth());
        t.assertTrue(captain.getMainHandItem().is(IsleModule.GLACIAL_CUTLASS.get()), "He has no cutlass");
        boolean[] seen = new boolean[4];
        float[] full = {captain.getHealth()};
        t.onEachTick(() -> {
            if (captain.isRemoved()) return;
            if (captain.isFog()) {
                seen[0] = true;
                float before = captain.getHealth();
                captain.damageCooldownTime = 0;
                if (captain.hurtServer(level, level.damageSources().playerAttack(player), 10) || captain.getHealth() != before) seen[1] = true;
            }
            if (player.hasEffect(ModEffects.CHILLED)) seen[2] = true;
            // whoever stands still far away makes him come through the fog
            if (t.getTick() % 30 == 0 && !captain.isFog()) {
                Vec3 far = captain.position().subtract(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(7, 2, 7))));
                BlockPos corner = t.absolutePos(new BlockPos(far.x > 0 ? 2 : 12, 2, far.z > 0 ? 2 : 12));
                player.connection.teleport(corner.getX() + 0.5, corner.getY(), corner.getZ() + 0.5, 0, 0);
            }
        });
        t.runAfterDelay(20, () -> {
            Vec3 here = player.position();
            Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            player.setPosRaw(captain.getX() + 40, captain.getY(), captain.getZ());
            boolean hit = captain.hurtServer(level, level.damageSources().arrow(arrow, player), 6);
            player.setPosRaw(here.x, here.y, here.z);
            t.assertFalse(hit, "He is shot from forty blocks away");
            captain.damageCooldownTime = 0;
        });
        t.runAfterDelay(260, () -> {
            t.assertTrue(seen[0], "He never goes through the fog");
            t.assertFalse(seen[1], "Fog can be hit");
            t.assertTrue(seen[2], "He leaves nobody cold");
            t.assertTrue(captain.getHealth() == full[0], "Somebody else has hit him");
            captain.setHealth(captain.getMaxHealth() * 0.45F);
        });
        t.runAfterDelay(400, () -> {
            List<LegionMob> crew = level.getEntitiesOfClass(LegionMob.class, new AABB(t.absolutePos(new BlockPos(7, 3, 7))).inflate(11), m -> m != captain);
            t.assertTrue(!crew.isEmpty(), "Nobody answers his pipe");
            crew.forEach(LegionMob::discard);
            captain.discard();
            CitadelTests.leave(player);
            t.succeed();
        });
    }

    // -------------------------------------------------------------------------------------------------------------- the crew
    private static void crew(GameTestHelper t) {
        floor(t);
        ServerLevel level = t.getLevel();
        ServerPlayer player = fighter(t, new BlockPos(3, 2, 3));
        FrostCorsair blade = bring(t, ModEntities.FROST_CORSAIR.get(), new BlockPos(6, 2, 6)), gun = bring(t, ModEntities.FROST_CORSAIR.get(), new BlockPos(12, 2, 12));
        blade.arm(false);
        gun.arm(true);
        t.assertTrue(gun.armed() && !blade.armed() && blade.getMainHandItem().is(IsleModule.RIMED_CUTLASS.get()), "The crew has the wrong arms");
        blade.setTarget(player);
        gun.setNoAi(true);
        boolean[] chilled = new boolean[1];
        float[] least = {900};
        t.onEachTick(() -> {
            chilled[0] |= player.hasEffect(ModEffects.CHILLED);
            least[0] = Math.min(least[0], player.getHealth());
        });
        t.runAfterDelay(100, () -> {
            t.assertTrue(chilled[0], "His cutlass leaves nobody cold");
            blade.discard();
            gun.setNoAi(false);
            gun.setTarget(player);
            player.setHealth(900);
            least[0] = 900;
        });
        t.runAfterDelay(220, () -> {
            t.assertTrue(least[0] < 899, "His repeater never hits");
            gun.discard();
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IsleModule.GLACIAL_CUTLASS.get()));
            var pig = bring(t, EntityTypes.PIG, new BlockPos(7, 2, 7));
            pig.setHealth(0.1F);                                                                          // nobody winds up for this blow
            player.attack(pig);
            t.assertTrue(pig.isDeadOrDying() && player.hasEffect(MobEffects.SPEED), "The captain's cutlass is only a cutlass");
            player.removeEffect(MobEffects.SPEED);
            t.assertFalse(IsleModule.wearsTricorn(player), "Everybody wears his hat");
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(IsleModule.TRICORN.get()));
            t.assertTrue(IsleModule.wearsTricorn(player), "Nobody can wear his hat");
            CitadelTests.leave(player);
            t.succeed();
        });
    }

    /** The great crossbow of the ship: nothing without a gunner, a gunner who runs to it and hits, silence when he falls, and another who takes it back. */
    private static void gunner(GameTestHelper t) {
        floor(t);
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 3, 7));
        t.setBlock(new BlockPos(3, 2, 7), Blocks.SPRUCE_LOG);
        dev.frostbound.outpost.OutpostModule.crewedBallista(level, at, Direction.NORTH);
        ServerPlayer player = fighter(t, new BlockPos(13, 2, 7));
        var bolts = new HashMap<UUID, Entity>();
        t.onEachTick(() -> {
            for (var bolt : level.getEntitiesOfClass(Arrow.class, new AABB(at).inflate(16))) bolts.put(bolt.getUUID(), bolt.getOwner());
            player.setDeltaMovement(Vec3.ZERO);
        });
        FrostCorsair[] crew = new FrostCorsair[2];
        float[] before = {900};
        t.runAfterDelay(70, () -> {
            t.assertTrue(bolts.isEmpty(), "It shoots although nobody stands at it");
            crew[0] = bring(t, ModEntities.FROST_CORSAIR.get(), new BlockPos(6, 2, 12));
            crew[0].arm(false);
            before[0] = player.getHealth();
        });
        t.runAfterDelay(210, () -> {
            t.assertTrue(crew[0].position().distanceTo(Vec3.atBottomCenterOf(at.below())) < 1.7 && crew[0].getX() < at.getX() + 0.9, "He does not stand behind it but at " + crew[0].position().subtract(Vec3.atBottomCenterOf(at)));
            t.assertTrue(!bolts.isEmpty() && bolts.values().stream().allMatch(o -> o == crew[0]), "He stands at " + crew[0].position().subtract(Vec3.atBottomCenterOf(at)) + " and shoots " + bolts.size() + " times, " + level.getBlockState(at));
            t.assertTrue(player.getHealth() < before[0], "He never hits");
            crew[0].discard();
        });
        t.runAfterDelay(216, bolts::clear);
        t.runAfterDelay(320, () -> {
            t.assertTrue(bolts.isEmpty(), "It goes on without him");
            // somebody takes it, and goes away
            level.getBlockState(at).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            t.assertTrue(bolts.isEmpty() && level.getBlockState(at).toString().contains("phase=3"), "A player cannot take it");
            crew[1] = bring(t, ModEntities.FROST_CORSAIR.get(), new BlockPos(5, 2, 3));
            crew[1].arm(true);
        });
        t.runAfterDelay(480, () -> {
            t.assertTrue(bolts.values().stream().anyMatch(o -> o == crew[1]) && !level.getBlockState(at).toString().contains("phase=3"), "Nobody takes it back: he is at " + crew[1].position().subtract(Vec3.atBottomCenterOf(at)) + " after " + crew[1].getTarget() + " at " + player.position().subtract(Vec3.atBottomCenterOf(at)) + ", " + level.getBlockState(at) + ", " + bolts.size() + " bolts, " + crew[1].goalSelector.getAvailableGoals().stream().filter(net.minecraft.world.entity.ai.goal.WrappedGoal::isRunning).map(g -> g.getGoal().getClass().getSimpleName()).toList());
            // and whoever comes close has to be fought by hand
            player.teleportTo(at.getX() + 2.5, at.getY() - 1, at.getZ() + 0.5);
        });
        t.runAfterDelay(500, () -> {
            t.assertTrue(crew[1].getTarget() == player && crew[1].isAggressive(), "He stays at it while somebody stands before him, after " + crew[1].getTarget());
            crew[1].discard();
            CitadelTests.leave(player);
            t.succeed();
        });
    }

    private IsleTests() {}
}

package dev.frostbound.raid;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.LegionMob;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One village, one night, three waves; and what the two newcomers can do and cannot. */
final class RaidTests {
    private static final BlockPos VILLAGE = new BlockPos(12600, 100, 9400), YARD = new BlockPos(12600, 100, 9800);
    private static final int WIDE = 56;

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("village_raid", () -> RaidTests::raid);
        tests.register("raid_newcomers", () -> RaidTests::newcomers);
        tests.register(bus);
    }

    private static void keep(ServerLevel level, BlockPos at, int r, boolean on) {
        for (int cx = at.getX() - r >> 4; cx <= at.getX() + r >> 4; cx++) for (int cz = at.getZ() - r >> 4; cz <= at.getZ() + r >> 4; cz++) level.setChunkForced(cx, cz, on);
    }

    private static void floor(ServerLevel level, BlockPos at, int r) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, -1, r))) level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static <T extends LivingEntity> T put(ServerLevel level, EntityType<T> type, BlockPos at) {
        T e = type.spawn(level, at, EntitySpawnReason.EVENT);
        if (e instanceof net.minecraft.world.entity.Mob m) m.setPersistenceRequired();
        return e;
    }

    // ------------------------------------------------------------------------------------------------------ the whole night
    private static void raid(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        keep(level, VILLAGE, WIDE, true);
        LegionRaids raids = LegionRaids.get(level.getServer());
        ServerPlayer[] player = new ServerPlayer[1];
        Warband[] band = new Warband[1];
        double[] far = new double[1];
        t.startSequence().thenIdle(20).thenExecute(() -> {
            floor(level, VILLAGE, WIDE - 6);
            t.assertTrue(LegionRaids.village(level, VILLAGE.offset(5, 0, 5)) == null, "There is a village where nobody lives");
            level.setBlockAndUpdate(VILLAGE, Blocks.BELL.defaultBlockState());
            for (BlockPos p : BlockPos.betweenClosed(VILLAGE.offset(2, 0, -2), VILLAGE.offset(6, 3, 2))) {                     // a house without a door
                boolean wall = p.getX() == VILLAGE.getX() + 2 || p.getX() == VILLAGE.getX() + 6 || Math.abs(p.getZ() - VILLAGE.getZ()) == 2 || p.getY() == VILLAGE.getY() + 3;
                if (wall) level.setBlockAndUpdate(p, Blocks.STONE_BRICKS.defaultBlockState());
            }
            for (int k = 0; k < 4; k++) put(level, EntityTypes.VILLAGER, VILLAGE.offset(3 + k % 3, 0, k / 3));
            player[0] = CitadelTests.fighter(t, Vec3.atBottomCenterOf(VILLAGE.offset(-3, 0, 0)));
        }).thenIdle(25).thenExecute(() -> {
            t.assertTrue(VILLAGE.equals(LegionRaids.village(level, VILLAGE.offset(9, 0, 9))), "The village is at " + LegionRaids.village(level, VILLAGE.offset(9, 0, 9)));
            t.assertTrue(raids.begin(level, VILLAGE, true), "They find no way over an open field");
            band[0] = raids.at(VILLAGE.offset(20, 0, 20));
            t.assertTrue(band[0] != null && LegionRaids.near(level, VILLAGE) && !LegionRaids.near(level, VILLAGE.offset(400, 0, 0)), "Nobody knows of the raid");
            t.assertFalse(raids.begin(level, VILLAGE, true), "Two raids on one village at once");
            t.assertTrue(band[0].waves() == 3 && band[0].left() == 0, "They are there before one could hear them");
            far[0] = Math.sqrt(band[0].muster().distSqr(VILLAGE));
            t.assertTrue(far[0] >= 33, "They gather only " + far[0] + " blocks away");
            band[0].hurry(level);
        }).thenWaitUntil(() -> t.assertTrue(band[0].wave() == 1 && band[0].soldiers(level).size() >= 4, "Wave " + band[0].wave() + " with " + band[0].left()))
        .thenExecute(() -> {
            t.assertTrue(player[0].getData(RaidModule.UNDER_RAID) || level.getServer().getTickCount() % 20 != 0, "The player's client is not told");
            Warband copy = Warband.CODEC.parse(NbtOps.INSTANCE, Warband.CODEC.encodeStart(NbtOps.INSTANCE, band[0]).getOrThrow()).getOrThrow();
            t.assertTrue(copy.wave() == 1 && copy.waves() == 3 && copy.left() == band[0].left() && copy.muster().equals(band[0].muster()), "It is another raid after a restart");
            // somebody fell in the moment the server stopped: the copy does not wait for him
            LegionMob one = band[0].soldiers(level).getFirst();
            one.discard();
            copy.tick(level);
            t.assertTrue(copy.left() == band[0].left() - 1, "After a restart " + copy.left() + " of " + band[0].left() + " are left");
        }).thenWaitUntil(() -> t.assertTrue(band[0].soldiers(level).stream().anyMatch(m -> m.blockPosition().closerThan(VILLAGE, 12)),
            "The nearest is still " + band[0].soldiers(level).stream().mapToDouble(m -> Math.sqrt(m.blockPosition().distSqr(VILLAGE))).min().orElse(-1) + " away"))
        .thenExecute(() -> beat(level, band[0], player[0])).thenWaitUntil(() -> next(t, level, band[0], 2)).thenExecute(() -> {
            List<LegionMob> here = band[0].soldiers(level);
            t.assertTrue(here.stream().anyMatch(Rimehorn.class::isInstance) && here.stream().anyMatch(Lobber.class::isInstance), "The second wave comes without its beast or without anybody who throws");
            beat(level, band[0], player[0]);
        }).thenWaitUntil(() -> next(t, level, band[0], 3)).thenExecute(() -> beat(level, band[0], player[0]))
        .thenWaitUntil(() -> t.assertTrue(band[0].end() == Warband.End.HELD, "After the last wave it is " + band[0].end())).thenExecute(() -> {
            t.assertTrue(player[0].hasEffect(MobEffects.HERO_OF_THE_VILLAGE) && Advances.has(player[0], "village_held"), "Nobody says thank you");
            t.assertTrue(band[0].stash != null && level.getBlockEntity(band[0].stash) instanceof RandomizableContainerBlockEntity box && Warband.BAGGAGE.equals(box.getLootTable()), "They have left nothing behind");
            // one who had to go before the end
            ServerPlayer late = CitadelTests.fighter(t, Vec3.atBottomCenterOf(VILLAGE.offset(-3, 0, 0)));
            LegionRaids.back(new PlayerEvent.PlayerLoggedInEvent(late));
            t.assertFalse(Advances.has(late, "village_held"), "Thanks for nothing");
            raids.owe(late.getUUID(), 3);
            LegionRaids.back(new PlayerEvent.PlayerLoggedInEvent(late));
            t.assertTrue(late.hasEffect(MobEffects.HERO_OF_THE_VILLAGE) && Advances.has(late, "village_held"), "Whoever was away at the end is forgotten");
            CitadelTests.leave(late);
            t.assertTrue(raids.at(VILLAGE) == null, "It goes on although it is over");
            t.assertTrue(level.getEntitiesOfClass(Villager.class, new AABB(VILLAGE).inflate(12)).size() == 4, "Villagers are missing");
            level.getEntitiesOfClass(Villager.class, new AABB(VILLAGE).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
            CitadelTests.leave(player[0]);
            keep(level, VILLAGE, WIDE, false);
        }).thenSucceed();
    }

    private static void beat(ServerLevel level, Warband band, ServerPlayer by) {
        for (LegionMob m : band.soldiers(level)) {
            m.damageCooldownTime = 0;
            m.hurtServer(level, level.damageSources().playerAttack(by), 5000);
        }
    }

    private static void next(GameTestHelper t, ServerLevel level, Warband band, int wave) {
        band.hurry(level);
        t.assertTrue(band.wave() == wave && band.soldiers(level).size() >= 4, "Wave " + band.wave() + " with " + band.left() + " instead of wave " + wave);
    }

    // ------------------------------------------------------------------------------------------------------ the two newcomers
    private static void newcomers(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        keep(level, YARD, 24, true);
        BlockPos fence = YARD.offset(-3, 1, 14), stone = YARD.offset(0, 1, 14), barrel = YARD.offset(3, 1, 14);
        Lobber[] lobber = new Lobber[1];
        Rimehorn[] beast = new Rimehorn[1];
        LivingEntity[] golem = new LivingEntity[1];
        t.startSequence().thenIdle(20).thenExecute(() -> {
            floor(level, YARD, 22);
            for (BlockPos p : BlockPos.betweenClosed(fence.offset(-1, -1, 0), fence.offset(1, 1, 0))) level.setBlockAndUpdate(p, Blocks.SPRUCE_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(stone, Blocks.STONE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            lobber[0] = put(level, ModEntities.LOBBER.get(), YARD);
            lobber[0].setNoAi(true);
            for (BlockPos p : List.of(fence, stone, barrel)) lobber[0].lob(level, Vec3.atCenterOf(p), 0);
        }).thenIdle(45).thenExecute(() -> {
            int gone = 0;
            for (BlockPos p : BlockPos.betweenClosed(fence.offset(-1, -1, 0), fence.offset(1, 1, 0))) if (level.getBlockState(p).isAir()) gone++;
            t.assertTrue(gone == 1, "A lump takes " + gone + " planks out of a wall");
            t.assertTrue(level.getBlockState(stone).is(Blocks.STONE_BRICKS) && level.getBlockState(barrel).is(Blocks.BARREL), "It breaks more than wood and glass");
            // left alone and sent to a village it throws at the houses by itself; there is no way round this one
            for (BlockPos p : BlockPos.betweenClosed(YARD.offset(-22, 0, 15), YARD.offset(22, 5, 15))) level.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            lobber[0].setNoAi(false);
        }).thenWaitUntil(() -> {
            lobber[0].march(YARD.offset(0, 0, 20));
            t.assertTrue(BlockPos.betweenClosedStream(YARD.offset(-22, 0, 15), YARD.offset(22, 5, 15)).anyMatch(p -> level.getBlockState(p).isAir()), "It does nothing to the houses from " + lobber[0].position());
        }).thenExecute(() -> {
            lobber[0].discard();
            // the beast runs down whoever stands there, and when it does not know where it is, it is easier to hurt
            beast[0] = put(level, ModEntities.RIMEHORN.get(), YARD.offset(-12, 0, -8));
            float before = beast[0].getHealth();
            beast[0].stun(30);
            t.assertTrue(beast[0].mood() == Rimehorn.STUNNED, "It is not stunned");
            beast[0].hurtServer(level, level.damageSources().magic(), 10);
            t.assertTrue(Math.abs(before - beast[0].getHealth() - 15) < 0.01, "Dazed it loses " + (before - beast[0].getHealth()) + " instead of 15");
            golem[0] = put(level, EntityTypes.IRON_GOLEM, YARD.offset(6, 0, -8));
            ((net.minecraft.world.entity.Mob) golem[0]).setNoAi(true);
        }).thenWaitUntil(() -> t.assertTrue(golem[0].getHealth() < golem[0].getMaxHealth(), "The golem has not been touched; the beast is at " + beast[0].position() + " and wants " + beast[0].getTarget()))
        .thenExecute(() -> {
            t.assertTrue(beast[0].mood() != Rimehorn.STUNNED, "It never comes to its senses");
            golem[0].discard();
            beast[0].discard();
            keep(level, YARD, 24, false);
        }).thenSucceed();
    }
}

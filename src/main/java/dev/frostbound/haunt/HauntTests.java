package dev.frostbound.haunt;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.survival.WarmthManager;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Always behind, never through a floor of boards, a fright and no wound, and one blow is enough. */
final class HauntTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("buried_one", () -> HauntTests::visit);
        tests.register(bus);
    }

    private static void floor(GameTestHelper t, Block block) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 1; y <= 2; y++) t.setBlock(new BlockPos(x, y, z), block);
    }

    private static void visit(GameTestHelper t) {
        floor(t, Blocks.DIRT);
        ServerLevel level = t.getLevel();
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(7, 3, 7))));
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        for (int turn = 0; turn < 8; turn++) {
            player.setYRot(turn * 45);
            player.setYHeadRot(turn * 45);
            BlockPos spot = Haunts.behind(player);
            t.assertTrue(spot != null, "Nothing can come up behind somebody who looks to " + turn * 45);
            Vec3 to = Vec3.atBottomCenterOf(spot).subtract(player.position());
            double seen = to.normalize().dot(Vec3.directionFromRotation(0, turn * 45));
            t.assertTrue(seen < -0.6 && to.length() < 5, "It would come up before their eyes: " + seen);
        }
        floor(t, Blocks.SPRUCE_PLANKS);
        t.assertTrue(Haunts.behind(player) == null, "It comes up through a floor of boards");
        floor(t, Blocks.DIRT);

        WarmthManager.set(player, 80);
        float health = player.getHealth();
        BuriedOne first = Haunts.rise(level, Haunts.behind(player), player, BuriedOne.Way.BELLS);
        BuriedOne[] second = new BuriedOne[1];
        t.runAfterDelay(20, () -> t.assertTrue(WarmthManager.get(player) > 75 && first.isAlive(), "It frightens before it is there"));
        t.runAfterDelay(34, () -> {
            t.assertTrue(first.isOut() && WarmthManager.get(player) < 74, "The fright costs no warmth: " + WarmthManager.get(player));
            t.assertTrue(player.getHealth() == health, "The fright costs hearts");
            t.assertFalse(first.hurtServer(level, level.damageSources().cactus(), 5), "A cactus sends it back");
        });
        t.runAfterDelay(112, () -> {
            t.assertTrue(first.isRemoved(), "It stays for good");
            WarmthManager.set(player, WarmthManager.COLD + 2);
            second[0] = Haunts.rise(level, Haunts.behind(player), player, BuriedOne.Way.SCREAM);
        });
        t.runAfterDelay(132, () -> {
            t.assertTrue(WarmthManager.get(player) > WarmthManager.COLD - 2, "It freezes somebody who is cold already: " + WarmthManager.get(player));
            t.assertTrue(second[0].hurtServer(level, level.damageSources().playerAttack(player), 1) && second[0].struck(), "A blow does nothing");
            t.assertFalse(second[0].hurtServer(level, level.damageSources().playerAttack(player), 1), "It can be struck twice");
            t.assertTrue(Advances.has(player, "sent_back"), "Nobody has noted the blow down");
            t.assertFalse(level.getEntitiesOfClass(ExperienceOrb.class, second[0].getBoundingBox().inflate(3)).isEmpty() && player.totalExperience == 0, "No experience for so much nerve");
        });
        t.runAfterDelay(158, () -> {
            t.assertTrue(second[0].isRemoved(), "It does not go when it is struck");
            CitadelTests.leave(player);
            t.succeed();
        });
    }
}

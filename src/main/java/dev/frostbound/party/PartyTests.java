package dev.frostbound.party;

import dev.frostbound.Frostbound;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A countdown from ten with a rack and a dispenser beside the clock, and the last seconds of a real year. */
final class PartyTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("countdown", () -> PartyTests::countdown);
        tests.register("midnight", () -> PartyTests::midnight);
        tests.register(bus);
    }

    private static void countdown(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = new BlockPos(0, 1, 0), rackAt = new BlockPos(2, 1, 0), dispenserAt = new BlockPos(0, 1, 2), idleAt = new BlockPos(2, 1, 2), lampAt = new BlockPos(1, 1, 0);
        t.setBlock(at, PartyModule.CLOCK.get());
        t.setBlock(rackAt, PartyModule.RACK.get());
        t.setBlock(dispenserAt, Blocks.DISPENSER);
        t.setBlock(idleAt, Blocks.DISPENSER);
        t.setBlock(lampAt, Blocks.REDSTONE_LAMP);
        CountdownClockEntity clock = t.getBlockEntity(at, CountdownClockEntity.class);
        FireworkRackEntity rack = t.getBlockEntity(rackAt, FireworkRackEntity.class);
        DispenserBlockEntity dispenser = t.getBlockEntity(dispenserAt, DispenserBlockEntity.class), idle = t.getBlockEntity(idleAt, DispenserBlockEntity.class);
        for (int slot = 0; slot < 9; slot++) rack.setItem(slot, new ItemStack(Items.FIREWORK_ROCKET, 10));
        dispenser.setItem(0, new ItemStack(Items.FIREWORK_ROCKET, 20));
        idle.setItem(0, new ItemStack(Items.ARROW, 20));
        t.assertTrue(level.getBlockState(t.absolutePos(rackAt)).getValue(FireworkRackBlock.ROCKETS) == 3, "The full rack looks empty");
        clock.set(level, CountdownClockEntity.Mode.TIMER, 3, 2050, ZoneId.systemDefault());
        t.assertTrue(clock.secondsLeft(0.0F) == 10, "The shortest countdown is ten seconds, not " + clock.secondsLeft(0.0F));
        t.startSequence()
            .thenExecuteAfter(100, () -> {
                t.assertTrue(clock.secondsLeft(0.0F) == 5 && clock.comparator() == 10, "Half way: " + clock.secondsLeft(0.0F) + " s, comparator " + clock.comparator());
                t.assertTrue(!lit(t, lampAt) && rack.getItem(0).getCount() == 10, "Too early");
            })
            .thenExecuteAfter(104, () -> {
                t.assertTrue(clock.mode() == CountdownClockEntity.Mode.IDLE && clock.afterglow(0.0F) >= 0.0F, "It does not strike: " + clock.mode());
                t.assertTrue(clock.year() == 2050, "The year chosen by hand was 2050, not " + clock.year());
                t.assertTrue(lit(t, lampAt), "No redstone pulse");
                t.assertTrue(clock.linked() == 2, "Linked: " + clock.linked());
                // the server stops in the middle of it and comes back
                clock.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), clock.saveCustomOnly(level.registryAccess())));
            })
            .thenExecuteAfter(250, () -> {
                int left = 0;
                for (int slot = 0; slot < 9; slot++) left += rack.getItem(slot).getCount();
                t.assertTrue(left == 90 - 12 * 3, "The rack still holds " + left);
                t.assertTrue(dispenser.getItem(0).getCount() == 8, "The dispenser still holds " + dispenser.getItem(0).getCount());
                t.assertTrue(idle.getItem(0).getCount() == 20, "Arrows are no fireworks");
                t.assertTrue(!lit(t, lampAt), "The pulse does not end");
            })
            .thenSucceed();
    }

    private static boolean lit(GameTestHelper t, BlockPos lamp) {
        return t.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT);
    }

    /** Three seconds to midnight on New Year's Eve where the player lives, on a server that stands half a day away. The wall clock runs with the game. */
    private static void midnight(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = new BlockPos(1, 1, 1);
        t.setBlock(at, PartyModule.CLOCK.get());
        CountdownClockEntity clock = t.getBlockEntity(at, CountdownClockEntity.class);
        int thisYear = LocalDate.now().getYear();
        ZoneId home = ZoneId.of(ZoneId.systemDefault().getRules().getOffset(java.time.Instant.now()).getTotalSeconds() < 0 ? "Pacific/Auckland" : "America/Los_Angeles");
        t.assertTrue(CountdownClockEntity.comingYear(LocalDateTime.of(2031, 7, 1, 12, 0).atZone(home).toInstant().toEpochMilli(), home) == 2032
            && CountdownClockEntity.comingYear(LocalDateTime.of(2032, 1, 1, 0, 1).atZone(home).toInstant().toEpochMilli(), home) == 2032, "The calendar names the wrong year");
        t.assertTrue(CountdownClockEntity.zone("Nowhere/At_All").equals(ZoneId.systemDefault()), "A place that does not exist");
        long eve = LocalDateTime.of(thisYear, 12, 31, 23, 59, 57).atZone(home).toInstant().toEpochMilli(), start = level.getGameTime();
        CountdownClockEntity.wall = () -> eve + (level.getGameTime() - start) * 50L;
        clock.set(level, CountdownClockEntity.Mode.MIDNIGHT, 0, CountdownClockEntity.CALENDAR, home);
        t.assertTrue(clock.secondsLeft(0.0F) == 3, "To midnight: " + clock.secondsLeft(0.0F));
        t.startSequence()
            .thenExecuteAfter(70, () -> {
                t.assertTrue(clock.afterglow(0.0F) >= 0.0F && clock.year() == thisYear + 1, "Year " + clock.year());
                t.assertTrue(clock.mode() == CountdownClockEntity.Mode.MIDNIGHT && clock.secondsLeft(0.0F) > 86_000, "It does not wait for the next night: " + clock.secondsLeft(0.0F));
                CountdownClockEntity.wall = System::currentTimeMillis;
            })
            .thenSucceed();
    }

    private PartyTests() {}
}

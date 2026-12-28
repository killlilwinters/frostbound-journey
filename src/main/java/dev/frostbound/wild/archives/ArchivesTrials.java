package dev.frostbound.wild.archives;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/sunken_frost_archives.py as well. */
public final class ArchivesTrials {
    private static final BlockPos SHELF = new BlockPos(12, 2, 7);

    private ArchivesTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_archives_worm", () -> ArchivesTrials::worm);
        tests.register("wild_archives_worm_no_way", () -> ArchivesTrials::wormNoWay);
        tests.register("wild_archives_worm_hurt", () -> ArchivesTrials::wormHurt);
        tests.register("wild_archives_worm_no_floor", () -> ArchivesTrials::wormNoFloor);
        tests.register("wild_archives_words", () -> ArchivesTrials::words);
        tests.register("wild_archives_fine", () -> ArchivesTrials::fine);
        tests.register("wild_archives_struck", () -> ArchivesTrials::struck);
        tests.register("wild_archives_blot", () -> ArchivesTrials::blot);
        tests.register("wild_archives_wall", () -> ArchivesTrials::wall);
        tests.register("wild_archives_got_away", () -> ArchivesTrials::gotAway);
        tests.register("wild_archives_book", () -> ArchivesTrials::book);
        tests.register("wild_archives_hopes", () -> ArchivesTrials::hopes);
        tests.register("wild_archives_dies", () -> t -> letsGo(t, one -> one.kill(t.getLevel())));
        tests.register("wild_archives_unloaded", () -> t -> letsGo(t, one -> one.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)));
    }

    private static List<WrittenWord> writing(GameTestHelper t) { return t.getEntities(ArchivesLife.WRITTEN_WORD.get()); }

    // ------------------------------------------------------------------------- the worm
    private static Bookworm library(GameTestHelper t) {
        WildTests.floor(t, ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get());
        for (int y = 2; y <= 3; y++) t.setBlock(SHELF.atY(y), ArchiveBlocks.FROSTED_BOOKSHELF.get());
        for (int z = 3; z <= 11; z++) for (int y = 2; y <= 3; y++) t.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        return t.spawn(ArchivesLife.BOOKWORM.get(), new BlockPos(3, 2, 7));
    }

    /** Round the wall, a whole book, three hiccups, one word. The shelf is what it was, all the time. */
    private static void worm(GameTestHelper t) {
        Bookworm worm = library(t);
        ServerPlayer watcher = t.makeMockServerPlayerInLevel();
        watcher.snapTo(t.absoluteVec(new Vec3(8.5, 2, 12.5)));
        t.onEachTick(() -> t.assertTrue(t.getBlockState(SHELF).is(ArchiveBlocks.FROSTED_BOOKSHELF.get()), "The shelf is gone"));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(worm.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(worm.perform(t.getLevel()) && !worm.acts().busy(), "It does not find the way round the wall"))
            .thenWaitUntil(() -> t.assertTrue(worm.acts().is(Bookworm.TAKE), "It does not begin: " + worm.acts().now()))
            .thenExecute(() -> {
                Vec3 at = t.relativeVec(worm.position());
                double far = Math.hypot(at.x - 12.5, at.z - 7.5);
                t.assertTrue(Math.abs(far - 1.8) < 0.15, "It stands " + far + " from the shelf");
                t.assertTrue(writing(t).isEmpty(), "It has the hiccups already");
            })
            .thenWaitUntil(() -> t.assertTrue(worm.acts().is(Bookworm.READ) && worm.word() != null && worm.word().there() == 100, "It has nothing to say: " + worm.acts().now()))
            .thenExecute(() -> t.assertTrue(writing(t).size() == 1 && !writing(t).getFirst().isPickable(), "There are " + writing(t).size() + " words"))
            .thenWaitUntil(() -> t.assertTrue(!worm.acts().is(Bookworm.READ) && writing(t).isEmpty(), "It never ends"))          // it may have gone for the next book already
            .thenExecute(() -> {
                var it = t.getLevel().getServer().getAdvancements().get(Frostbound.id("story/loose_letters"));
                boolean seen = it != null && watcher.getAdvancements().getOrStartProgress(it).isDone();
                CitadelTests.leave(watcher);
                t.assertTrue(seen, "Nobody has seen it");
            })
            .thenSucceed();
    }

    private static void wormNoWay(GameTestHelper t) {
        Bookworm worm = library(t);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 7; y++) t.setBlock(new BlockPos(6, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(worm.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(worm.perform(t.getLevel()), "It thinks it can get through glass"))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(worm.acts().busy() || worm.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Frightened in the middle of a word: it runs, and the letters are gone soon after. */
    private static void wormHurt(GameTestHelper t) {
        Bookworm worm = library(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(worm.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(worm.perform(t.getLevel()), "It does not find the way"))
            .thenWaitUntil(() -> t.assertTrue(worm.acts().is(Bookworm.HICCUP) && worm.word() != null, "It does not have the hiccups"))
            .thenExecute(() -> worm.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!worm.acts().busy() && worm.word() == null, "It does not mind"))
            .thenWaitUntil(() -> t.assertTrue(writing(t).isEmpty(), "The letters stay"))
            .thenSucceed();
    }

    /** Somebody takes the flagstone away from under it in the middle of a word. */
    private static void wormNoFloor(GameTestHelper t) {
        Bookworm worm = library(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(worm.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertTrue(worm.perform(t.getLevel()), "It does not find the way"))
            .thenWaitUntil(() -> t.assertTrue(worm.acts().is(Bookworm.HICCUP) && worm.word() != null, "It does not have the hiccups"))
            .thenExecute(() -> t.getLevel().removeBlock(worm.blockPosition().below(), false))
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(!worm.acts().busy() && worm.word() == null, "It does not mind"))
            .thenWaitUntil(() -> t.assertTrue(writing(t).isEmpty(), "The letters stay"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the clerk
    private static TheOverdue office(GameTestHelper t) {
        WildTests.floor(t, ArchiveBlocks.SNOW_DUSTED_FLAGSTONE.get());
        TheOverdue one = t.spawn(ArchivesLife.THE_OVERDUE.get(), new BlockPos(7, 2, 3));
        one.targetSelector.removeAllGoals(goal -> true);
        one.goalSelector.removeAllGoals(goal -> true);
        return one;
    }

    private static Villager person(GameTestHelper t, Vec3 at) {
        Villager one = t.spawn(EntityTypes.VILLAGER, at);
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return one;
    }

    /** Slower than they were born to be? */
    private static boolean weighed(LivingEntity one) { return one.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(m -> m.id().getPath().startsWith("overdue_")); }

    /** Three demands, two people. Each time one of them does it and the other one does not; and doing it pays for the last time. */
    private static void words(GameTestHelper t) {
        TheOverdue clerk = office(t);
        ServerPlayer a = CitadelTests.fighter(t, t.absoluteVec(new Vec3(4.5, 2, 9.5))), b = CitadelTests.fighter(t, t.absoluteVec(new Vec3(10.5, 2, 9.5)));
        int[] ticks = {0};
        Runnable pace = () -> b.snapTo(t.absoluteVec(new Vec3(10.5, 2, 7.5 + ticks[0]++ % 4)));                     // up and down, never far from where they were
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, a, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.KNEEL) && clerk.word() != null && clerk.word().there() == 100, "He does not write it"))
            .thenIdle(25)                                                                                          // quite late, but in time
            .thenExecute(() -> a.setShiftKeyDown(true))
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.STAMP), "He does not stamp it: " + clerk.acts().now()))
            .thenIdle(12)
            .thenExecute(() -> {
                a.setShiftKeyDown(false);
                t.assertTrue(clerk.unpaid(a) == 0 && !weighed(a) && clerk.unpaid(b) == 1 && weighed(b), "KNEEL: " + clerk.unpaid(a) + ", " + clerk.unpaid(b));
            })
            .thenWaitUntil(() -> t.assertFalse(clerk.acts().busy(), "He is still at it"))
            .thenExecute(() -> demand(t, clerk, a, TheOverdue.Demand.STILL))
            .thenWaitUntil(() -> {
                if (clerk.acts().is(TheOverdue.STILL)) a.snapTo(t.absoluteVec(new Vec3(4.5, 2, 9.5 + ticks[0]++ % 2 * 0.4)));
                t.assertTrue(clerk.acts().is(TheOverdue.STAMP), "He does not stamp it: " + clerk.acts().now());
            })
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(clerk.unpaid(a) == 1 && weighed(a) && clerk.unpaid(b) == 0 && !weighed(b), "STILL: " + clerk.unpaid(a) + ", " + clerk.unpaid(b)))
            .thenWaitUntil(() -> t.assertFalse(clerk.acts().busy(), "He is still at it"))
            .thenExecute(() -> demand(t, clerk, a, TheOverdue.Demand.RUN))
            .thenWaitUntil(() -> {
                if (clerk.acts().is(TheOverdue.RUN)) {
                    pace.run();
                    a.snapTo(t.absoluteVec(new Vec3(2.5 + Math.min(10, clerk.acts().gone() * 0.17), 2, 11.5)));      // no faster than one walks
                }
                t.assertTrue(clerk.acts().is(TheOverdue.STAMP) || clerk.acts().is(TheOverdue.NOTHING), "He never ends");
            })
            .thenExecute(() -> {
                CitadelTests.leave(a);
                CitadelTests.leave(b);
                t.assertTrue(clerk.unpaid(a) == 0 && !weighed(a) && clerk.hasObeyed(a), "RUN: " + clerk.unpaid(a));
            })
            .thenSucceed();
    }

    private static void demand(GameTestHelper t, TheOverdue clerk, LivingEntity of, TheOverdue.Demand what) {
        clerk.setTarget(of);
        t.assertTrue(clerk.writes(t.getLevel(), what), "He does not write");
    }

    /** What it costs somebody who cannot read: a little, and never more than eight, even with the largest debt. */
    private static void fine(GameTestHelper t) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.STAMP), "He does not stamp it"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth(), "It costs something before it is stamped"))
            .thenWaitUntil(() -> t.assertTrue(clerk.unpaid(one) == 1, "It costs nothing"))
            .thenExecute(() -> t.assertTrue(one.getHealth() < one.getMaxHealth() && one.getHealth() > one.getMaxHealth() - 4 && weighed(one), "They have " + one.getHealth() + " left"))
            .thenSucceed();
    }

    /** A friend strikes a letter. It is void, for everybody. */
    private static void struck(GameTestHelper t) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.KNEEL) && clerk.acts().gone() > 20, "He does not write it"))
            .thenExecute(() -> {
                WrittenWord word = clerk.word();
                t.assertTrue(word != null && word.isPickable() && word.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(one), 1), "One cannot strike it");
                t.assertTrue(clerk.acts().is(TheOverdue.BLOT) && word.struck() >= 0 && word.state() == WrittenWord.RUNS, "He does not mind");
            })
            .thenWaitUntil(() -> t.assertTrue(!clerk.acts().busy() && writing(t).isEmpty(), "It does not go away"))
            .thenExecute(() -> t.assertTrue(one.getHealth() == one.getMaxHealth() && clerk.unpaid(one) == 0, "It has cost something all the same"))
            .thenSucceed();
    }

    /** Hit him while he writes, and it is a blot. */
    private static void blot(GameTestHelper t) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.RUN))
            .thenIdle(12)
            .thenExecute(() -> {
                clerk.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 3);
                t.assertTrue(clerk.acts().is(TheOverdue.WRITE), "That was not much");
                clerk.damageCooldownTime = 0;
                clerk.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 3);
                t.assertTrue(clerk.acts().is(TheOverdue.BLOT) && clerk.word() == null, "Nothing disturbs him");
            })
            .thenIdle(40)
            .thenExecute(() -> t.assertTrue(writing(t).isEmpty() && one.getHealth() == one.getMaxHealth(), "The word stays"))
            .thenSucceed();
    }

    /** Who cannot see it is not asked. */
    private static void wall(GameTestHelper t) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5)), other = person(t, new Vec3(2.5, 2, 9.5));
        for (int y = 2; y <= 6; y++) for (int x = 1; x <= 4; x++) t.setBlock(new BlockPos(x, y, 7), Blocks.STONE);
        for (int y = 2; y <= 6; y++) for (int z = 7; z <= 13; z++) t.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                other.setTarget(null);
                demand(t, clerk, other, TheOverdue.Demand.KNEEL);
            })
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.NOTHING) || clerk.acts().is(TheOverdue.STAMP), "He never ends"))
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(clerk.unpaid(other) == 0 && other.getHealth() == other.getMaxHealth() && one.getHealth() == one.getMaxHealth(), "It counts through a wall"))
            .thenSucceed();
    }

    /** They could read it, and they have got behind a wall before he stamps it. Then there is nobody to pay. */
    private static void gotAway(GameTestHelper t) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.KNEEL) && clerk.acts().gone() > 10, "He does not write it"))
            .thenExecute(() -> { for (int x = 1; x <= 13; x++) for (int y = 2; y <= 6; y++) t.setBlock(new BlockPos(x, y, 7), Blocks.STONE); })
            .thenWaitUntil(() -> t.assertFalse(clerk.acts().is(TheOverdue.KNEEL), "He never ends"))
            .thenExecute(() -> t.assertTrue(clerk.acts().is(TheOverdue.NOTHING), "He stamps it all the same: " + clerk.acts().now()))
            .thenIdle(12)
            .thenExecute(() -> t.assertTrue(clerk.unpaid(one) == 0 && !weighed(one) && one.getHealth() == one.getMaxHealth(), "They have to pay all the same"))
            .thenSucceed();
    }

    /** One book pays for everybody. Three, and he goes. */
    private static void book(GameTestHelper t) {
        TheOverdue clerk = office(t);
        ServerPlayer a = CitadelTests.fighter(t, t.absoluteVec(new Vec3(7.5, 2, 7.5)));
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK, 5));
        int[] given = {0};
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, a, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(clerk.unpaid(a) == 1 && weighed(a), "He does not fine them"))
            .thenWaitUntil(() -> {
                if (!clerk.isRemoved() && !clerk.acts().is(TheOverdue.RETURNED) && !clerk.acts().is(TheOverdue.CLOSED) && clerk.interact(a, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction()) {
                    given[0]++;
                    t.assertTrue(clerk.unpaid(a) == 0 && !weighed(a) && clerk.getTarget() == null, "He is not content");
                }
                t.assertTrue(clerk.isRemoved(), "He does not close his ledger after " + given[0]);
            })
            .thenExecute(() -> {
                int left = a.getItemInHand(InteractionHand.MAIN_HAND).getCount();
                CitadelTests.leave(a);
                t.assertTrue(given[0] == TheOverdue.BOOKS && left == 5 - given[0], "He has taken " + (5 - left) + " and wanted " + given[0]);
            })
            .thenSucceed();
    }

    /** Somebody holds a book, and he does nothing but wait for it. It is put away, and he does not. It is there again, somebody hits him, and that was that. */
    private static void hopes(GameTestHelper t) {
        TheOverdue clerk = office(t);
        ServerPlayer a = CitadelTests.fighter(t, t.absoluteVec(new Vec3(7.5, 2, 7.5)));
        t.startSequence()
            .thenIdle(15)
            .thenExecute(() -> {
                t.assertFalse(clerk.acts().busy(), "He hopes for nothing");
                a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK));
            })
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.HOPES), "He does not see it"))
            .thenIdle(20)
            .thenExecute(() -> {
                t.assertTrue(clerk.acts().is(TheOverdue.HOPES), "He does not wait");
                a.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertFalse(clerk.acts().busy(), "He does not see that it is gone");
                a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK));
            })
            .thenWaitUntil(() -> t.assertTrue(clerk.acts().is(TheOverdue.HOPES), "He has given up hope"))
            .thenExecute(() -> clerk.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1))
            .thenIdle(20)
            .thenExecute(() -> {
                CitadelTests.leave(a);
                t.assertFalse(clerk.acts().busy(), "He lets them do as they like with him");
            })
            .thenSucceed();
    }

    /** With him everything ends that anybody owes him, and what he has written. */
    private static void letsGo(GameTestHelper t, Consumer<TheOverdue> end) {
        TheOverdue clerk = office(t);
        Villager one = person(t, new Vec3(7.5, 2, 9.5));
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.KNEEL))
            .thenWaitUntil(() -> t.assertTrue(weighed(one) && !clerk.acts().busy(), "He does not fine them"))
            .thenExecute(() -> demand(t, clerk, one, TheOverdue.Demand.KNEEL))
            .thenIdle(20)
            .thenExecute(() -> {
                end.accept(clerk);
                t.assertFalse(weighed(one), "They still owe him");
            })
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(writing(t).isEmpty(), "The word stays"))
            .thenSucceed();
    }
}

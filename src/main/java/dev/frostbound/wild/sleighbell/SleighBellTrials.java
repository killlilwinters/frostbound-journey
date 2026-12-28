package dev.frostbound.wild.sleighbell;

import dev.frostbound.Frostbound;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildTests;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/sleigh_bell_woods.py as well. */
public final class SleighBellTrials {
    private SleighBellTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_sleighbell_owl", () -> SleighBellTrials::owl);
        tests.register("wild_sleighbell_owl_no_way", () -> SleighBellTrials::owlNoWay);
        tests.register("wild_sleighbell_owl_watched", () -> SleighBellTrials::owlWatched);
        tests.register("wild_sleighbell_owl_seat", () -> SleighBellTrials::owlSeat);
        tests.register("wild_sleighbell_owl_post_gone", () -> SleighBellTrials::owlPostGone);
        tests.register("wild_sleighbell_hounds_nobody", () -> SleighBellTrials::houndsNobody);
        tests.register("wild_sleighbell_hounds_parted", () -> SleighBellTrials::houndsParted);
        tests.register("wild_sleighbell_owl_post", () -> SleighBellTrials::owlPost);
        tests.register("wild_sleighbell_owl_post_late", () -> SleighBellTrials::owlPostLate);
        tests.register("wild_sleighbell_owl_post_table", () -> SleighBellTrials::owlPostTable);
        tests.register("wild_sleighbell_hounds", () -> SleighBellTrials::hounds);
        tests.register("wild_sleighbell_hounds_halt", () -> SleighBellTrials::houndsHalt);
        tests.register("wild_sleighbell_hounds_no_way", () -> SleighBellTrials::houndsNoWay);
        tests.register("wild_sleighbell_hounds_jump", () -> SleighBellTrials::houndsJump);
        tests.register("wild_sleighbell_hounds_snag", () -> SleighBellTrials::houndsSnag);
        tests.register("wild_sleighbell_hounds_widow", () -> SleighBellTrials::houndsWidow);
        tests.register("wild_sleighbell_fallen", () -> SleighBellTrials::fallen);
    }

    // ------------------------------------------------------------------------- the owl
    private static ServerPlayer reader(GameTestHelper t, Vec3 at) {
        ServerPlayer one = t.makeMockServerPlayerInLevel();
        one.snapTo(t.absoluteVec(at));
        return one;
    }

    private static void home(GameTestHelper t, ServerPlayer one) { t.getLevel().getServer().getPlayerList().remove(one); }

    /** A wall up to the ceiling with one gap. It flies through the gap and sits down in full view, and nothing begins before that. */
    private static void owl(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int z = 1; z <= 13; z++) for (int y = 2; y <= 8; y++) if (z < 8 || y > 5) t.setBlock(new BlockPos(4, y, z), Blocks.STONE);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 3.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 3));
        owl.nextPost = Long.MAX_VALUE;                                                                             // nothing for you today
        int[] way = {0, 0};
        Set<Act> seen = new HashSet<>();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(owl.errand().busy() || owl.perform(t.getLevel()), "It does not find the way through the gap"))      // the places it thinks of are left to chance
            .thenWaitUntil(() -> {
                if (owl.acts().busy()) seen.add(owl.acts().now());
                if (owl.errand().busy()) {
                    way[0]++;
                    if (!owl.onGround()) way[1]++;
                }
                t.assertTrue(owl.acts().is(PostalOwl.WATCH), "It is still on its way: " + owl.acts().now() + " at " + t.relativeVec(owl.position()));
            })
            .thenExecute(() -> {
                t.assertTrue(owl.onGround() && one.hasLineOfSight(owl), "It began where nobody sees it: " + t.relativeVec(owl.position()));
                t.assertTrue(seen.contains(PostalOwl.RISE) && seen.contains(PostalOwl.ALIGHT), "It does not take off and land, only " + seen);
                t.assertTrue(way[1] > way[0] * 0.6, "It walks: in the air for " + way[1] + " of " + way[0] + " ticks");
            })
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.OPEN) && owl.onGround(), "It does not open the letter"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.READ), "It does not read it"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.SHOCK), "It is not shocked"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.SEAL), "It does not seal it again"))
            .thenWaitUntil(() -> t.assertFalse(owl.acts().busy(), "It never stops"))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    /** It has just sealed the letter, and it is for whoever has watched it. */
    private static PostalOwl postman(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(3, 2, 3));
        owl.letter(new ItemStack(Items.FILLED_MAP));
        return owl;
    }

    private static boolean delivered(GameTestHelper t, ServerPlayer one) {
        return one.getInventory().contains(stack -> stack.is(Items.FILLED_MAP)) || t.getLevel().getEntitiesOfClass(ItemEntity.class, one.getBoundingBox().inflate(3)).stream().anyMatch(item -> item.getItem().is(Items.FILLED_MAP));
    }

    /** It looks at the address, flies to them, sits down before them and lets go of it: once, and then not again today. */
    private static void owlPost(GameTestHelper t) {
        PostalOwl owl = postman(t);
        ServerPlayer one = reader(t, new Vec3(10.5, 2, 9.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> owl.acts().start(PostalOwl.SEAL))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.ADDRESS), "It does not read the address"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.DELIVER), "It does not come: " + t.relativeVec(owl.position())))
            .thenExecute(() -> t.assertTrue(owl.distanceTo(one) > 1 && owl.distanceTo(one) < 4 && !delivered(t, one), "It delivers from " + owl.distanceTo(one) + " blocks away"))
            .thenWaitUntil(() -> t.assertTrue(owl.onGround() && owl.acts().is(PostalOwl.DELIVER) && !delivered(t, one), "It does not sit down"))
            .thenWaitUntil(() -> t.assertTrue(!owl.hasLetter() && delivered(t, one), "It keeps the letter"))
            .thenExecute(() -> t.assertTrue(owl.nextPost > t.getLevel().getGameTime() + 20000, "It has another one right away"))
            .thenWaitUntil(() -> t.assertFalse(owl.acts().busy(), "It stands there saluting forever"))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    /** Somebody takes the stump away that it sits on. */
    private static void owlSeat(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        BlockPos stump = new BlockPos(7, 2, 7);
        t.setBlock(stump, Blocks.SPRUCE_LOG);
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), stump.above());
        owl.nextPost = Long.MAX_VALUE;
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> owl.acts().start(PostalOwl.OPEN))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.READ) && owl.acts().gone() > 4, "It does not read"))
            .thenExecute(() -> t.setBlock(stump, Blocks.AIR))
            .thenIdle(8)
            .thenExecuteFor(20, () -> t.assertFalse(owl.acts().busy() && !owl.acts().is(PostalOwl.RISE), "It reads on in the air: " + owl.acts().now()))
            .thenSucceed();
    }

    /** They are gone before it has let go of the letter. It keeps it for another time. */
    private static void owlPostGone(GameTestHelper t) {
        PostalOwl owl = postman(t);
        ServerPlayer one = reader(t, new Vec3(10.5, 2, 9.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> owl.acts().start(PostalOwl.SEAL))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.DELIVER) && owl.acts().gone() > 4, "It does not come: " + t.relativeVec(owl.position())))
            .thenExecute(() -> home(t, one))
            .thenIdle(8)
            .thenExecute(() -> t.assertTrue(!owl.acts().is(PostalOwl.DELIVER) && owl.hasLetter(), "It salutes nobody, or has thrown the letter away"))
            .thenSucceed();
    }

    /** They walk on while it is in the air. It comes after them. */
    private static void owlPostLate(GameTestHelper t) {
        PostalOwl owl = postman(t);
        ServerPlayer one = reader(t, new Vec3(10.5, 2, 9.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> owl.acts().start(PostalOwl.SEAL))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.ADDRESS), "It does not read the address"))
            .thenWaitUntil(() -> t.assertTrue(owl.errand().busy(), "It does not set out"))
            .thenExecute(() -> one.snapTo(t.absoluteVec(new Vec3(3.5, 2, 11.5))))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.DELIVER) && owl.distanceTo(one) < 4, "It does not come after them: " + t.relativeVec(owl.position())))
            .thenWaitUntil(() -> t.assertTrue(!owl.hasLetter() && delivered(t, one), "It keeps the letter"))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    /** There is a table for what is in the letters; and an owl that has had one today flies away as ever. */
    private static void owlPostTable(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(3, 2, 3));
        owl.nextPost = Long.MAX_VALUE;
        ServerPlayer one = reader(t, new Vec3(10.5, 2, 9.5));
        for (String table : List.of("owl_post", "owl_post_gift", "gifts/map_village", "gifts/map_camp", "gifts/map_outpost", "gifts/map_light"))
            t.assertTrue(t.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id(table))) != LootTable.EMPTY, "There is no table " + table);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> owl.acts().start(PostalOwl.SEAL))
            .thenWaitUntil(() -> t.assertFalse(owl.acts().is(PostalOwl.SEAL), "It never stops stamping"))
            .thenExecute(() -> t.assertFalse(owl.acts().is(PostalOwl.ADDRESS) || owl.hasLetter(), "It has got another one"))
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    /** In a cage of glass: it does not even try. */
    private static void owlNoWay(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        for (int x = 1; x <= 3; x++) for (int z = 2; z <= 4; z++) for (int y = 2; y <= 4; y++) if (x != 2 || z != 3 || y == 4) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 7.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 3));
        owl.nextPost = Long.MAX_VALUE;                                                                             // nothing for you today
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(owl.perform(t.getLevel()), "It thinks it can fly through glass"))
            .thenExecute(() -> home(t, one))
            .thenIdle(40)
            .thenExecute(() -> t.assertFalse(owl.acts().busy() && !owl.acts().is(PostalOwl.RISE) || owl.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** Somebody reads along. */
    private static void owlWatched(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = reader(t, new Vec3(12.5, 2, 7.5));
        PostalOwl owl = t.spawn(SleighBellLife.POSTAL_OWL.get(), new BlockPos(2, 2, 7));
        owl.nextPost = Long.MAX_VALUE;                                                                             // nothing for you today
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(owl.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(owl.errand().busy() || owl.perform(t.getLevel()), "It does not find a place"))
            .thenWaitUntil(() -> t.assertTrue(owl.acts().is(PostalOwl.READ) && owl.acts().gone() > 12, "It does not read"))
            .thenExecute(() -> one.snapTo(owl.position().add(1.2, 0, 0)))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(owl.acts().is(PostalOwl.SHOCK), "It has not noticed: " + owl.acts().now()))
            .thenIdle(14)
            .thenExecute(() -> {
                Vec3 to = one.position().subtract(owl.position()).multiply(1, 0, 1).normalize();
                t.assertTrue(owl.acts().is(PostalOwl.SHOCK) && owl.getForward().multiply(1, 0, 1).normalize().dot(to) > 0.9, "It does not look at whoever has read along");
            })
            .thenExecute(() -> home(t, one))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the hounds
    private record Pack(TraceHound a, TraceHound b, Villager one) {
        TraceHound first() { return a.leads() ? a : b; }
        boolean both(Act act) { return a.acts().is(act) && b.acts().is(act); }
        String now() { return a.acts().now() + " and " + b.acts().now(); }
    }

    private static Pack pack(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TraceHound a = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(2, 2, 2)), b = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(2, 2, 4));
        a.pair(b);
        Villager one = t.spawn(EntityTypes.VILLAGER, new Vec3(8.5, 2, 9));
        one.goalSelector.removeAllGoals(goal -> true);
        one.getBrain().removeAllBehaviors();
        return new Pack(a, b, one);
    }

    private static net.minecraft.gametest.framework.GameTestSequence begin(GameTestHelper t, Pack p) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(p.a.onGround() && p.b.onGround() && p.one.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                p.a.setTarget(p.one);
                p.b.setTarget(p.one);
                t.assertTrue(p.first().perform(t.getLevel()), "They do not find a way to where they begin");
            })
            .thenWaitUntil(() -> {
                t.assertFalse(p.a.acts().is(TraceHound.RUN) || p.b.acts().is(TraceHound.RUN), "One of them runs before the other one is there");
                t.assertTrue(p.both(TraceHound.BRACE), "They do not take their places: " + p.now());
                double apart = p.a.distanceTo(p.b), far = p.a.position().add(p.b.position()).scale(0.5).distanceTo(p.one.position());
                t.assertTrue(apart > 2 && apart < 5 && far > 5, "They begin " + apart + " blocks apart and " + far + " away");
            });
    }

    /** Round a wall to their places, both at once, and whoever stands still is off their feet, once. */
    private static void hounds(GameTestHelper t) {
        Pack p = pack(t);
        for (int y = 2; y <= 4; y++) for (int z = 1; z <= 2; z++) t.setBlock(new BlockPos(4, y, z), Blocks.STONE);
        Vec3 before = p.one.position();
        Vec3[] last = {null, null};
        double[] fast = {0, 0};
        begin(t, p)
            .thenWaitUntil(() -> {
                last[0] = p.a.position();
                t.assertTrue(p.both(TraceHound.RUN), "They do not run: " + p.now());
            })
            .thenIdle(1)
            .thenExecute(() -> fast[0] = p.a.position().distanceTo(last[0]))
            .thenWaitUntil(() -> t.assertTrue(p.a.acts().gone() > 6, "They never get going"))
            .thenExecute(() -> last[0] = p.a.position())
            .thenIdle(1)
            .thenExecute(() -> {
                fast[1] = p.a.position().distanceTo(last[0]);
                t.assertTrue(fast[0] < 0.45 && fast[1] > 0.5, "They do not get faster: first " + fast[0] + ", then " + fast[1]);
                t.assertTrue(p.a.taut(1) > 0.95F, "They run with a rope that hangs down: " + p.a.taut(1));
            })
            .thenWaitUntil(() -> t.assertTrue(p.one.getHealth() < p.one.getMaxHealth(), "The rope goes through them: " + p.now()))
            .thenWaitUntil(() -> t.assertFalse(p.a.acts().is(TraceHound.RUN) || p.b.acts().is(TraceHound.RUN), "They never stop"))
            .thenExecute(() -> {
                t.assertTrue(p.both(TraceHound.HALT), "They stop without braking: " + p.now());
                last[0] = p.a.position();
                last[1] = p.b.position();
            })
            .thenWaitUntil(() -> t.assertFalse(p.a.acts().is(TraceHound.HALT) || p.b.acts().is(TraceHound.HALT), "They slide forever"))
            .thenExecute(() -> {
                double slid = Math.max(p.a.position().distanceTo(last[0]), p.b.position().distanceTo(last[1]));
                t.assertTrue(slid < 2 && p.a.onGround() && p.b.onGround(), "They slide over the edge: " + slid + " blocks, " + t.relativeVec(p.a.position()) + " and " + t.relativeVec(p.b.position()));      // the floor ends before their run does
                t.assertTrue(p.one.getHealth() >= p.one.getMaxHealth() - 3.6, "It has hit them more than once: " + p.one.getHealth());
                t.assertTrue(p.one.position().distanceTo(before) > 0.8, "They have not been dragged");
                t.assertFalse(p.a.acts().is(TraceHound.STUNNED), "They have got caught on nothing");
            })
            .thenSucceed();
    }

    /** Where there is room they slide on for a bit, slower and slower. */
    private static void houndsHalt(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        TraceHound one = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(7, 2, 7));
        Vec3[] from = {null, null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(one.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                from[0] = one.position();
                one.acts().start(TraceHound.HALT);
            })
            .thenWaitUntil(() -> t.assertTrue(one.acts().gone() >= 4, "It does not brake"))
            .thenExecute(() -> from[1] = one.position())
            .thenWaitUntil(() -> t.assertFalse(one.acts().is(TraceHound.HALT), "It slides forever"))
            .thenExecute(() -> {
                double first = from[1].distanceTo(from[0]), then = one.position().distanceTo(from[1]);
                t.assertTrue(first + then > 0.9 && first + then < 2 && first > then, "It slides for " + first + " blocks and then for " + then);
            })
            .thenSucceed();
    }

    /** Whoever they brace themselves for is gone. */
    private static void houndsNobody(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenExecute(p.one::discard)
            .thenIdle(9)
            .thenExecuteFor(30, () -> t.assertFalse(p.a.acts().busy() || p.b.acts().busy(), "They run at nobody: " + p.now()))
            .thenSucceed();
    }

    /** One of them is taken out of it. The other one does not wait for ever, and does not run alone. */
    private static void houndsParted(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenExecute(() -> p.b.acts().stop())
            .thenIdle(9)
            .thenExecute(() -> t.assertFalse(p.a.acts().is(TraceHound.BRACE) && p.a.acts().gone() >= 9 || p.a.acts().is(TraceHound.RUN) || p.b.acts().is(TraceHound.RUN), "It goes on alone: " + p.now()))      // they may begin anew
            .thenSucceed();
    }

    /** One of them is behind glass: they do not even try, neither of them. */
    private static void houndsNoWay(GameTestHelper t) {
        Pack p = pack(t);
        for (int x = 1; x <= 3; x++) for (int z = 3; z <= 5; z++) for (int y = 2; y <= 3; y++) if (x != 2 || z != 4) t.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(p.a.onGround() && p.b.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                p.a.setTarget(p.one);
                p.b.setTarget(p.one);
                t.assertFalse(p.first().perform(t.getLevel()), "They think they can walk through glass");
                t.assertFalse(p.a.errand().busy() || p.b.errand().busy(), "One of them sets out all the same");
            })
            .thenSucceed();
    }

    /** Whoever has jumped has the rope under their feet. */
    private static void houndsJump(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenWaitUntil(() -> t.assertTrue(p.both(TraceHound.RUN), "They do not run: " + p.now()))
            .thenExecute(() -> {
                p.one.setNoGravity(true);
                p.one.setDeltaMovement(Vec3.ZERO);
                p.one.snapTo(p.one.position().add(0, 0.8, 0));
            })
            .thenWaitUntil(() -> t.assertFalse(p.a.acts().is(TraceHound.RUN), "They never stop"))
            .thenExecute(() -> t.assertTrue(p.one.getHealth() == p.one.getMaxHealth(), "The rope has hit somebody who was above it"))
            .thenSucceed();
    }

    /** A tree in the way of the rope. */
    private static void houndsSnag(GameTestHelper t) {
        Pack p = pack(t);
        begin(t, p)
            .thenWaitUntil(() -> t.assertTrue(p.a.acts().gone() > 14, "They do not wait"))
            .thenExecute(() -> {
                Vec3 middle = t.relativeVec(p.a.position().add(p.b.position()).scale(0.5).lerp(p.one.position(), 0.5));
                for (int y = 2; y <= 4; y++) t.setBlock(new BlockPos((int) middle.x, y, (int) middle.z), Blocks.SPRUCE_LOG);
            })
            .thenWaitUntil(() -> t.assertTrue(p.both(TraceHound.STUNNED), "The rope goes through a tree: " + p.now()))
            .thenExecute(() -> {
                t.assertTrue(p.a.getHealth() < p.a.getMaxHealth() && p.b.getHealth() < p.b.getMaxHealth(), "It does not hurt them");
                t.assertTrue(p.one.getHealth() == p.one.getMaxHealth(), "It has hit somebody behind a tree");
            })
            .thenSucceed();
    }

    /** One dies in the middle of it. Nothing is left of the attack; the other one howls, and takes up with the next one that is alone. */
    private static void houndsWidow(GameTestHelper t) {
        Pack p = pack(t);
        TraceHound[] third = {null};
        begin(t, p)
            .thenExecute(() -> p.a.kill(t.getLevel()))
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(p.b.acts().is(TraceHound.HOWL) && p.b.partner() == null, "It does not howl: " + p.now());
                p.one.discard();
                third[0] = t.spawn(SleighBellLife.TRACE_HOUND.get(), new BlockPos(11, 2, 11));
            })
            .thenWaitUntil(() -> t.assertTrue(p.b.partner() == third[0] && third[0].partner() == p.b, "It stays alone"))
            .thenSucceed();
    }

    /** Whoever has been tripped lies for a moment and gets up again by themselves, on both sides: in a world of one's own the server and the screen have a player each, with one number between them. */
    private static void fallen(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer one = reader(t, new Vec3(7.5, 2, 7.5));
        Fallen.lay(one, TraceHound.LIES);
        t.assertTrue(one.getForcedPose() == Pose.SWIMMING && Fallen.lies(one), "They do not fall");
        for (int k = 0; k < TraceHound.LIES; k++) Fallen.tick(one);
        t.assertTrue(one.getForcedPose() == null && !Fallen.lies(one), "They never get up");
        ServerPlayer same = reader(t, new Vec3(9.5, 2, 7.5));
        int number = same.getId();
        same.setId(one.getId());
        for (ServerPlayer side : List.of(one, same)) Fallen.lay(side, TraceHound.LIES);
        for (int k = 0; k < TraceHound.LIES; k++) for (ServerPlayer side : List.of(one, same)) Fallen.tick(side);
        same.setId(number);
        t.assertTrue(one.getForcedPose() == null && same.getForcedPose() == null, "One side gets up and leaves the other lying");
        home(t, one);
        home(t, same);
        t.succeed();
    }
}

package dev.frostbound.wild.solstice;

import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/heaven_touched_solstice_glade.py as well. */
public final class SolsticeTrials {
    private SolsticeTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_solstice_climb", () -> SolsticeTrials::climb);
        tests.register("wild_solstice_no_light", () -> SolsticeTrials::noLight);
        tests.register("wild_solstice_blocked", () -> SolsticeTrials::blocked);
        tests.register("wild_solstice_safe", () -> SolsticeTrials::safe);
        tests.register("wild_solstice_saved", () -> SolsticeTrials::saved);
        tests.register("wild_solstice_gift", () -> SolsticeTrials::gift);
        tests.register("wild_solstice_gift_kept", () -> SolsticeTrials::giftKept);
        tests.register("wild_solstice_dim", () -> SolsticeTrials::dim);
        tests.register("wild_solstice_free", () -> SolsticeTrials::free);
        tests.register("wild_solstice_taken", () -> SolsticeTrials::taken);
        tests.register("wild_solstice_dodged", () -> SolsticeTrials::dodged);
        tests.register("wild_solstice_beaten", () -> SolsticeTrials::beaten);
        tests.register("wild_solstice_reach", () -> SolsticeTrials::reach);
        tests.register("wild_solstice_friend", () -> SolsticeTrials::friend);
        tests.register("wild_solstice_aloud", () -> SolsticeTrials::aloud);
        tests.register("wild_solstice_light", () -> SolsticeTrials::light);
        tests.register("wild_solstice_unloaded", () -> SolsticeTrials::unloaded);
        tests.register("wild_solstice_left", () -> SolsticeTrials::left);
        tests.register("wild_solstice_died", () -> SolsticeTrials::died);
        tests.register("wild_solstice_elsewhere", () -> SolsticeTrials::elsewhere);
        tests.register("wild_solstice_full", () -> SolsticeTrials::full);
        tests.register("wild_solstice_two", () -> SolsticeTrials::two);
        tests.register("wild_solstice_spared", () -> SolsticeTrials::spared);
        tests.register("wild_solstice_tired", () -> SolsticeTrials::tired);
        tests.register("wild_solstice_near", () -> SolsticeTrials::near);
        tests.register("wild_solstice_struck", () -> SolsticeTrials::struck);
        tests.register("wild_solstice_struck_found", () -> SolsticeTrials::struckFound);
        tests.register("wild_solstice_light_gone", () -> SolsticeTrials::lightGone);
        tests.register("wild_solstice_peace", () -> SolsticeTrials::peace);
    }

    private static final BlockPos LIGHT = new BlockPos(8, 2, 7);

    private static <T extends Entity> List<T> all(GameTestHelper t, Class<T> what) {
        return t.getLevel().getEntitiesOfClass(what, AABB.encapsulatingFullBlocks(t.absolutePos(BlockPos.ZERO), t.absolutePos(new BlockPos(14, 18, 14))));
    }

    private static ServerPlayer player(GameTestHelper t, double x, double z) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(new Vec3(x, 2, z)));
        p.removeAllEffects();
        lives(t, () -> p);
        return p;
    }

    /** Nobody sits behind these players: their connection is never asked for anything, and so nobody tells them that a moment has passed, or that there is a floor under them. */
    private static void lives(GameTestHelper t, Supplier<ServerPlayer> who) {
        t.onEachTick(() -> {
            ServerPlayer p = who.get();
            if (p == null || p.isRemoved() || !p.isAlive()) return;
            p.setOnGround(true);
            p.doTick();
        });
    }

    private static double floor(GameTestHelper t) { return t.absoluteVec(new Vec3(0, 2, 0)).y; }

    // ------------------------------------------------------------------------- the hart
    private static WishHart hart(GameTestHelper t, boolean light) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        if (light) t.setBlock(LIGHT, SweetBlocks.CELESTIAL_LIGHT_BEAM.get());
        ceiling(t, 9);
        return t.spawn(SolsticeLife.WISH_HART.get(), new BlockPos(2, 2, 3));
    }

    /** The arena is lower than one half turn with antlers. Up to 9 there is room for one of them, without a ceiling for all three. */
    private static void ceiling(GameTestHelper t, int at) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) for (int y = 7; y < 10; y++) t.setBlock(new BlockPos(x, y, z), y == at ? Blocks.BARRIER : Blocks.AIR);
    }

    private static GameTestSequence begins(GameTestHelper t, WishHart hart) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(hart.errand().busy() || hart.acts().busy() || hart.perform(t.getLevel()), "It does not want to"));
    }

    /** All of it. It walks up, and at every moment there is something under it; no more than so much above the ground; and it is back where it began, unharmed and with its head free. */
    private static void climb(GameTestHelper t) {
        WishHart hart = hart(t, true);
        ServerPlayer p = player(t, 12.5, 12.5);
        double[] high = {0};
        int[] bare = {0, 0}, lay = {0};
        double[] jump = {0};
        Vec3[] last = {null};
        t.onEachTick(() -> {
            if (hart.acts().is(WishHart.PICK) && hart.acts().gone() < 18 && all(t, RisenLetter.class).stream().anyMatch(l -> l.distanceTo(hart) < 2.6)) lay[0]++;
            if (hart.climbs() && last[0] != null) jump[0] = Math.max(jump[0], hart.position().distanceTo(last[0]));
            last[0] = hart.climbs() ? hart.position() : null;
            if (!hart.climbs() || hart.way() == null) return;
            double up = hart.getY() - floor(t);
            high[0] = Math.max(high[0], up);
            if (up < 0.6) return;
            bare[1]++;
            if (t.getLevel().getEntitiesOfClass(LightTread.class, hart.getBoundingBox().inflate(0.6, 0.8, 0.6)).size() < 2) bare[0]++;
        });
        begins(t, hart)
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.CLIMB), "It does not go up: " + hart.acts().now()))
            .thenExecute(() -> t.assertTrue(hart.letter() == WishHart.FOUND && hart.position().distanceTo(hart.way().at(0)) < 1, "It has no letter, or began somewhere else"))
            .thenExecute(() -> t.assertTrue(lay[0] > 10 && all(t, RisenLetter.class).isEmpty(), "Nothing lay where it bowed, or it still lies there: " + lay[0]))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.OFFER), "It never gets there"))
            .thenExecute(() -> t.assertTrue(Math.abs(hart.getY() - floor(t) - hart.way().top()) < 0.2 && high[0] > 2, "It is at " + (hart.getY() - floor(t)) + " and not at " + hart.way().top()))
            .thenIdle(30)
            .thenExecute(() -> t.assertTrue(hart.letter() == WishHart.NOTHING && all(t, RisenLetter.class).size() == 1 && Advances.has(p, "carried_up"), "It does not let go of it"))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.DOWN), "It stays up there"))
            .thenWaitUntil(() -> t.assertTrue(!hart.acts().busy() && hart.onGround(), "It never comes down"))
            .thenIdle(25)
            .thenExecute(() -> {
                t.assertTrue(hart.getHealth() == hart.getMaxHealth() && Math.abs(hart.getY() - floor(t)) < 0.1, "It has hurt itself");
                t.assertTrue(bare[1] > 60 && bare[0] * 20 < bare[1], "It walks on nothing: " + bare[0] + " of " + bare[1] + " ticks");
                t.assertTrue(all(t, LightTread.class).isEmpty(), "Its light stays there");
                t.assertTrue(jump[0] < 0.16, "It does not walk, it jumps: " + jump[0]);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Without a light it is only a stag. */
    private static void noLight(GameTestHelper t) {
        WishHart hart = hart(t, false);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(hart.perform(t.getLevel()), "It climbs up nothing"); })
            .thenExecute(() -> t.assertFalse(hart.errand().busy() || hart.acts().busy() || hart.letter() != WishHart.NOTHING, "It has begun all the same"))
            .thenSucceed();
    }

    /** A path of the game ends beside the spot for one as wide as this. From wherever it stands it walks the last bit, too, and does not stop two steps before it. */
    private static void near(GameTestHelper t) {
        WishHart hart = hart(t, false);
        GameTestSequence all = t.startSequence().thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"));
        double[][] off = {{1.18, 1.18}, {1.5, 1.5}, {1.6, 0.9}, {-1.18, 1.18}, {-1.5, -1.5}, {0.9, 1.6}};
        for (double[] one : off) {
            boolean[] there = {false, false};
            Vec3 spot = t.absoluteVec(new Vec3(7.12, 2, 7.12));
            all.thenExecute(() -> {
                    hart.snapTo(spot.x + one[0], spot.y, spot.z + one[1]);
                    t.assertTrue(hart.errand().begin(spot, null, 0.7, 1.1, 200, () -> there[0] = true, () -> there[1] = true), "There is no way");
                })
                .thenWaitUntil(() -> t.assertTrue(there[0] || there[1], "It stands there"))
                .thenExecute(() -> t.assertTrue(there[0] && hart.position().distanceTo(spot) < 0.75, "It has given up %.1f %.1f from it".formatted(hart.getX() - spot.x, hart.getZ() - spot.z)));
        }
        all.thenSucceed();
    }

    /** Somebody has built something into the light. When it is gone the way is free again. */
    private static void blocked(GameTestHelper t) {
        WishHart hart = hart(t, true);
        t.setBlock(new BlockPos(10, 4, 7), Blocks.STONE);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenExecute(() -> { for (int k = 0; k < 5; k++) t.assertFalse(hart.perform(t.getLevel()), "It walks through stone"); })
            .thenExecute(() -> t.setBlock(new BlockPos(10, 4, 7), Blocks.AIR))
            .thenWaitUntil(() -> t.assertTrue(hart.errand().busy() || hart.acts().busy() || hart.perform(t.getLevel()), "It was not the stone"))
            .thenSucceed();
    }

    private static GameTestSequence halfway(GameTestHelper t, WishHart hart) {
        return begins(t, hart).thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.CLIMB) && hart.getY() > floor(t) + 1.6, "It is not up there yet"));
    }

    /** Struck in the middle of the way. Down it comes, slowly. */
    private static void safe(GameTestHelper t) {
        WishHart hart = hart(t, true);
        float[] left = {0};
        double[] last = {0, 0};
        halfway(t, hart)
            .thenExecute(() -> {
                hart.hurtServer(t.getLevel(), t.getLevel().damageSources().mobAttack(hart), 1);
                left[0] = hart.getHealth();
                last[0] = hart.getY();
                t.assertFalse(hart.climbs(), "It walks on");
            })
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(hart.getY() > last[0] - 0.9 && !hart.isNoGravity(), "It falls like a stone: " + (last[0] - hart.getY())))
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenIdle(5)
            .thenExecute(() -> t.assertTrue(hart.getHealth() == left[0] && Math.abs(hart.getY() - floor(t)) < 0.1, "It has hurt itself"))
            .thenSucceed();
    }

    /** The game stops while it is up there. What is loaded again comes down, has its letter, and tries once more. */
    private static void saved(GameTestHelper t) {
        WishHart hart = hart(t, true);
        WishHart[] again = {null};
        halfway(t, hart)
            .thenExecute(() -> {
                TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, t.getLevel().registryAccess());
                hart.saveWithoutId(out);
                Vec3 at = hart.position();
                hart.discard();
                again[0] = SolsticeLife.WISH_HART.get().create(t.getLevel(), EntitySpawnReason.LOAD);
                again[0].load(TagValueInput.create(ProblemReporter.DISCARDING, t.getLevel().registryAccess(), out.buildResult()));
                t.assertTrue(again[0].position().distanceTo(at) < 0.1 && again[0].letter() == WishHart.FOUND, "It has forgotten its letter");
                t.getLevel().addFreshEntity(again[0]);
            })
            .thenWaitUntil(() -> t.assertTrue(again[0].onGround(), "It hangs there for ever"))
            .thenExecute(() -> t.assertTrue(again[0].getHealth() == again[0].getMaxHealth() && !again[0].isNoGravity(), "It has hurt itself"))
            .thenWaitUntil(() -> t.assertTrue(again[0].acts().is(WishHart.CLIMB) || !again[0].errand().busy() && !again[0].acts().busy() && again[0].perform(t.getLevel()) && again[0].acts().is(WishHart.CLIMB), "It gives up"))
            .thenSucceed();
    }

    /** Somebody gives it a sheet of paper: exactly one. It comes back with an answer and lays it before them; and that is enough for three days. */
    private static void gift(GameTestHelper t) {
        WishHart hart = hart(t, true);
        ServerPlayer p = player(t, 3.5, 5.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAPER, 3));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> {
                if (hart.letter() == WishHart.NOTHING) hart.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(hart.letter() == WishHart.GIVEN, "It does not take it");
            })
            .thenExecute(() -> t.assertTrue(p.getMainHandItem().getCount() == 2 && hart.given().is(Items.PAPER) && hart.given().getCount() == 1 && !WishHart.mayWish(p), "It takes " + (3 - p.getMainHandItem().getCount())))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.RECEIVE), "Nobody answers"))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.LAY), "It keeps it for itself"))
            .thenIdle(24)
            .thenExecute(() -> {
                List<ItemEntity> items = all(t, ItemEntity.class);
                int there = items.size() + (int) p.getInventory().getNonEquipmentItems().stream().filter(s -> !s.isEmpty() && !s.is(Items.PAPER) || s.has(DataComponents.LORE)).count();
                t.assertTrue(there >= 2 && hart.letter() == WishHart.NOTHING && hart.distanceTo(p) < 5, "There is no answer: " + items);
            })
            .thenWaitUntil(() -> t.assertFalse(hart.acts().busy() || hart.errand().busy(), "It lies down for ever"))
            .thenExecute(() -> {
                int before = p.getMainHandItem().getCount();
                hart.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(hart.acts().is(WishHart.REFUSE) && p.getMainHandItem().getCount() == before && hart.letter() == WishHart.NOTHING, "It has nothing else to do");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** It dies with somebody's book between its antlers: the book lies there. And without a light it does not take one at all. */
    private static void giftKept(GameTestHelper t) {
        WishHart hart = hart(t, false);
        ServerPlayer p = player(t, 4.5, 5.5);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.CUSTOM_NAME, Component.literal("A wish"));
        p.setItemInHand(InteractionHand.MAIN_HAND, book);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                hart.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(hart.acts().is(WishHart.REFUSE) && p.getMainHandItem().is(Items.WRITTEN_BOOK) && WishHart.mayWish(p), "It takes it although it knows no way");
                t.setBlock(LIGHT, SweetBlocks.CELESTIAL_LIGHT_BEAM.get());
            })
            .thenWaitUntil(() -> {
                if (!hart.acts().busy()) hart.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(hart.letter() == WishHart.GIVEN && p.getMainHandItem().isEmpty(), "It does not take it");
            })
            .thenIdle(20)
            .thenExecute(() -> hart.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> {
                boolean lies = all(t, ItemEntity.class).stream().anyMatch(i -> i.getItem().is(Items.WRITTEN_BOOK) && i.getItem().has(DataComponents.CUSTOM_NAME));
                t.assertTrue(lies || p.getInventory().contains(s -> s.is(Items.WRITTEN_BOOK)), "The book is gone");
                t.assertTrue(WishHart.mayWish(p), "They may not ask again");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Whoever strikes it is looked at. It neither runs nor strikes back, and there is nothing to see for a while. */
    private static void dim(GameTestHelper t) {
        WishHart hart = hart(t, true);
        ServerPlayer p = player(t, 4.5, 4.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenExecute(() -> {
                hart.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 2);
                t.assertTrue(hart.isDim() && hart.acts().is(WishHart.LOOK), "It does not mind");
            })
            .thenIdle(70)
            .thenExecute(() -> {
                t.assertTrue(p.getHealth() == p.getMaxHealth() && !hart.acts().busy() && hart.isDim(), "It strikes back, or has forgotten it");
                for (int k = 0; k < 5; k++) t.assertFalse(hart.perform(t.getLevel()), "It goes on as if nothing had happened");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** The light is whole again. It goes up with nothing and comes down with something, for whoever is there. */
    private static void free(GameTestHelper t) {
        WishHart hart = hart(t, true);
        hart.free = true;
        ceiling(t, -1);
        ServerPlayer p = player(t, 3.5, 10.5);
        begins(t, hart)
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.CLIMB_EMPTY) && hart.letter() == WishHart.NOTHING, "It does not go up"))
            .thenExecute(() -> t.assertTrue(hart.way().halves() == 3, "It has all the room there is, and goes up " + hart.way().halves()))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.DOWN_CARRYING) && hart.letter() == WishHart.ANSWER && Advances.has(p, "carried_up"), "Nothing comes down to it"))
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.LAY), "It is for nobody"))
            .thenWaitUntil(() -> t.assertTrue(hart.letter() == WishHart.NOTHING && !hart.acts().busy() && !WishHart.mayWish(p), "It keeps it"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- the letters
    private static TheUnanswered swirl(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        return t.spawn(SolsticeLife.THE_UNANSWERED.get(), new BlockPos(3, 2, 7));
    }

    /** One that nobody could mistake for another one. */
    private static ItemStack tool() {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Grandfather's"));
        tool.setDamageValue(17);
        return tool;
    }

    private static boolean isIt(ItemStack stack) { return stack.is(Items.IRON_PICKAXE) && stack.getDamageValue() == 17 && stack.has(DataComponents.CUSTOM_NAME) && stack.getCount() == 1; }

    /** How many of it there are in the whole world: in the inventory, kept for its owner, and on the ground. It has to be one, always. */
    private static int count(GameTestHelper t, ServerPlayer p) {
        int n = 0;
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) if (isIt(p.getInventory().getItem(k))) n++;
        if (Keepsake.has(p) && isIt(p.getData(SolsticeLife.KEEPSAKE).stack())) n++;
        for (ItemEntity one : all(t, ItemEntity.class)) if (isIt(one.getItem())) n++;
        return n;
    }

    private static ServerPlayer victim(GameTestHelper t, double x, double z) {
        ServerPlayer p = player(t, x, z);
        p.getInventory().setSelectedSlot(4);
        p.setItemInHand(InteractionHand.MAIN_HAND, tool());
        return p;
    }

    /** Whoever has just joined cannot be hurt for three seconds, and what does not hurt takes nothing. */
    private static final int PROTECTED = 60;

    /** It has taken it. They stand still meanwhile. */
    private static GameTestSequence robbed(GameTestHelper t, TheUnanswered it, ServerPlayer p) {
        return t.startSequence()
            .thenWaitUntil(() -> {
                if (it.owner() == null && !it.acts().busy() && it.onGround() && t.getTick() > PROTECTED) {
                    it.setTarget(p);
                    it.perform(t.getLevel());
                }
                t.assertTrue(it.owner() == p, "It takes nothing");
            })
            .thenExecute(() -> {
                t.assertTrue(p.getMainHandItem().is(SolsticeLife.UNANSWERED_LETTER) && Keepsake.has(p) && isIt(it.shown()) && count(t, p) == 1, "That is not how it takes things: " + count(t, p));
                t.assertTrue(p.getHealth() < p.getMaxHealth() && p.getHealth() > p.getMaxHealth() - 5, "It hurts by " + (p.getMaxHealth() - p.getHealth()));
            });
    }

    private static void back(GameTestHelper t, ServerPlayer p) { t.assertTrue(isIt(p.getInventory().getItem(4)) && !Keepsake.has(p) && count(t, p) == 1, "They do not have it back: " + count(t, p)); }

    /** While it has the thing it stays near and out of reach, opens now and then, and the thing exists once. */
    private static void taken(GameTestHelper t) {
        int[] looks = {0};
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecuteFor(150, () -> {
                t.assertTrue(count(t, p) == 1 && it.owner() == p, "There are " + count(t, p));
                Vec3 to = p.position().subtract(it.position()).multiply(1, 0, 1).normalize();
                if (to.dot(Vec3.directionFromRotation(0, it.yBodyRot)) > 0.5) looks[0]++;
            })
            .thenExecute(() -> t.assertTrue(looks[0] > 100, "It turns its back on whom it has robbed: " + looks[0]))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenIdle(2)
            .thenExecute(() -> t.assertTrue(it.owner() == null && it.shown().isEmpty(), "It carries it about for nobody"))
            .thenSucceed();
    }

    /** A step aside. It blows past, and then stands open and empty. */
    private static void dodged(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> {
                if (!it.acts().busy()) {
                    it.setTarget(p);
                    it.perform(t.getLevel());
                }
                t.assertTrue(it.acts().is(TheUnanswered.GATHER) && it.acts().gone() >= 24, "It does not announce itself");
            })
            .thenExecute(() -> {
                Vec3 way = p.position().subtract(it.position()).multiply(1, 0, 1).normalize(), aside = p.position().add(-way.z * 2, 0, way.x * 2);
                p.teleportTo(aside.x, aside.y, aside.z);
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheUnanswered.OPEN), "It turns round corners: " + it.acts().now()))
            .thenExecute(() -> {
                t.assertTrue(isIt(p.getMainHandItem()) && p.getHealth() == p.getMaxHealth(), "It has got them all the same");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Beaten: in the next tick it is in the same place of the inventory. */
    private static void beaten(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 1000))
            .thenIdle(1)
            .thenExecute(() -> {
                back(t, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** At the wrong moment it cuts. When it opens one can reach in. */
    private static void reach(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It never settles"))
            .thenExecute(() -> {
                it.interact(p, InteractionHand.OFF_HAND, Vec3.ZERO);
                t.assertTrue(it.acts().is(TheUnanswered.CUT) && it.owner() == p, "One can always reach in");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheUnanswered.OPEN), "It never opens"))
            .thenExecute(() -> it.interact(p, InteractionHand.OFF_HAND, Vec3.ZERO))
            .thenIdle(1)
            .thenExecute(() -> {
                back(t, p);
                t.assertTrue(it.owner() == null && !it.canAttack(p), "It takes it again at once");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A friend reaches in. It is not theirs, and they do not get it. */
    private static void friend(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5), friend = player(t, 12.5, 12.5);
        robbed(t, it, p)
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheUnanswered.OPEN), "It never opens"))
            .thenExecute(() -> it.interact(friend, InteractionHand.MAIN_HAND, Vec3.ZERO))
            .thenIdle(1)
            .thenExecute(() -> {
                back(t, p);
                t.assertFalse(friend.getInventory().contains(s -> isIt(s)), "The friend has it");
                CitadelTests.leave(p);
                CitadelTests.leave(friend);
            })
            .thenSucceed();
    }

    private static void reads(GameTestHelper t, ServerPlayer p, int slot) {
        p.getInventory().setSelectedSlot(slot);
        p.getMainHandItem().use(t.getLevel(), p, InteractionHand.MAIN_HAND);
    }

    /** The letter it has put into their hand, read aloud. It listens and gives back what it has. After the third one it goes, and is not killed. */
    private static void aloud(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> {
                p.getInventory().setItem(7, SolsticeLife.UNANSWERED_LETTER.toStack());
                reads(t, p, 4);
                t.assertTrue(it.acts().is(TheUnanswered.LISTEN) && it.readings() == 1 && Advances.has(p, "read_aloud"), "It does not listen");
            })
            .thenIdle(50)
            .thenExecute(() -> back(t, p))
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It listens for ever"))
            .thenExecute(() -> {
                reads(t, p, 7);
                t.assertTrue(p.getMainHandItem().has(DataComponents.LORE) && it.acts().is(TheUnanswered.LISTEN), "There is nothing in it");
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().busy(), "It listens for ever"))
            .thenExecute(() -> {
                reads(t, p, 7);
                t.assertTrue(it.acts().is(TheUnanswered.ANSWERED), "It wants still more");
            })
            .thenWaitUntil(() -> t.assertTrue(it.isRemoved() && it.getHealth() > 0, "It stays"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** The light comes to it here: it is at rest, and everything goes up. */
    private static void light(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> t.setBlock(LIGHT, SweetBlocks.CELESTIAL_LIGHT_BEAM.get()))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(TheUnanswered.ANSWERED), "It does not see it"))
            .thenIdle(5)
            .thenExecute(() -> back(t, p))
            .thenWaitUntil(() -> t.assertTrue(it.isRemoved() && it.getHealth() > 0, "It stays"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** Nobody is near it any more, its part of the world is put away. */
    private static void unloaded(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> it.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK))
            .thenIdle(1)
            .thenExecute(() -> {
                back(t, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** They leave the game, or the server stops: what is written down then is what they come back with. It is in there once, and it is given to whoever comes back. */
    private static void left(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        ServerPlayer[] again = {null};
        lives(t, () -> again[0]);
        robbed(t, it, p)
            .thenExecute(() -> {
                TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, t.getLevel().registryAccess());
                p.saveWithoutId(out);                                                                             // the same that goes into their file
                CitadelTests.leave(p);
                again[0] = CitadelTests.fighter(t, t.absoluteVec(new Vec3(9.5, 2, 7.5)));
                again[0].load(TagValueInput.create(ProblemReporter.DISCARDING, t.getLevel().registryAccess(), out.buildResult()));
                t.assertTrue(count(t, again[0]) == 1, "There are " + count(t, again[0]) + " in the file");
            })
            .thenWaitUntil(() -> back(t, again[0]))
            .thenExecute(() -> {
                t.assertTrue(it.owner() == null, "It carries it for somebody who has left");
                CitadelTests.leave(again[0]);
            })
            .thenSucceed();
    }

    /** They die. It is not among what they drop, and whoever wakes up has it. */
    private static void died(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        ServerPlayer[] again = {null};
        lives(t, () -> again[0]);
        robbed(t, it, p)
            .thenExecute(() -> p.kill(t.getLevel()))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(all(t, ItemEntity.class).stream().noneMatch(i -> isIt(i.getItem())) && Keepsake.has(p) && it.owner() == null, "It lies about");
                again[0] = p.level().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
            })
            .thenWaitUntil(() -> t.assertTrue(again[0].getInventory().contains(s -> isIt(s)) && !Keepsake.has(again[0]), "Whoever wakes up does not have it"))
            .thenExecute(() -> CitadelTests.leave(again[0]))
            .thenSucceed();
    }

    /** They go into another world, and from there into creative. */
    private static void elsewhere(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> {
                ServerLevel other = t.getLevel().getServer().getLevel(t.getLevel().dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER);
                p.teleportTo(other, 0.5, 200, 0.5, java.util.Set.of(), 0, 0, true);
            })
            .thenWaitUntil(() -> back(t, p))
            .thenExecute(() -> {
                t.assertTrue(it.owner() == null, "It carries it for somebody who is not here");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Everything is full. If it is only the letter that is in the way, it makes way. If not, the thing waits; and as soon as there is room it is there. */
    private static void full(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenExecute(() -> {
                for (int k = 0; k < 36; k++) p.getInventory().setItem(k, new ItemStack(Items.COBBLESTONE, 64));
                it.discard();
            })
            .thenIdle(45)
            .thenExecute(() -> {
                t.assertTrue(Keepsake.has(p) && count(t, p) == 1, "It has fallen down, or is gone");
                p.getInventory().setItem(20, ItemStack.EMPTY);
            })
            .thenWaitUntil(() -> t.assertTrue(isIt(p.getInventory().getItem(20)) && !Keepsake.has(p) && count(t, p) == 1, "There is room now"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** A second one, and a second tool. It leaves them that. */
    private static void two(GameTestHelper t) {
        TheUnanswered it = swirl(t), other = t.spawn(SolsticeLife.THE_UNANSWERED.get(), new BlockPos(3, 2, 4));
        ServerPlayer p = victim(t, 9.5, 7.5);
        TheUnanswered[] thief = {null};
        t.startSequence()
            .thenWaitUntil(() -> {
                if (!it.acts().busy() && it.owner() == null && other.owner() == null) {
                    it.setTarget(p);
                    it.perform(t.getLevel());
                }
                thief[0] = it.owner() == p ? it : other.owner() == p ? other : null;
                t.assertTrue(thief[0] != null, "Nobody takes anything");
            })
            .thenExecute(() -> {
                p.getInventory().setSelectedSlot(1);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                TheUnanswered second = thief[0] == it ? other : it;
                t.assertFalse(Keepsake.wanted(p), "It would take that as well");
                t.assertTrue(Keepsake.take(p, second).isEmpty() && p.getMainHandItem().is(Items.DIAMOND_SWORD), "It has taken that as well");
                second.kill(t.getLevel());
            })
            .thenIdle(5)
            .thenExecute(() -> {
                t.assertTrue(thief[0].owner() == p && Keepsake.has(p) && count(t, p) == 1, "The wrong one has let go");
                thief[0].kill(t.getLevel());
            })
            .thenIdle(1)
            .thenExecute(() -> {
                back(t, p);
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** What it leaves alone: food, blocks, an empty hand; and whoever plays in creative. */
    private static void spared(GameTestHelper t) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        ServerPlayer p = player(t, 9.5, 7.5);
        t.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.BREAD), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.SHULKER_BOX))) {
                    p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    t.assertFalse(Keepsake.wanted(p), "It wants " + stack);
                }
                for (ItemStack stack : List.of(new ItemStack(Items.WOODEN_AXE), new ItemStack(Items.BOW), new ItemStack(Items.NETHERITE_SWORD))) {
                    p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    t.assertTrue(Keepsake.wanted(p), "It does not want " + stack);
                }
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Nobody does anything. After three quarters of a minute it gives it back. */
    private static void tired(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer p = victim(t, 9.5, 7.5);
        robbed(t, it, p)
            .thenIdle(TheUnanswered.TIRED - 100)
            .thenExecute(() -> t.assertTrue(Keepsake.has(p) && count(t, p) == 1, "It has given it back too early"))
            .thenWaitUntil(() -> back(t, p))
            .thenExecute(() -> {
                t.assertTrue(it.isAlive(), "It is gone");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------------- disturbed
    private static int paper(GameTestHelper t, ServerPlayer p) {
        return p.getInventory().countItem(Items.PAPER) + all(t, ItemEntity.class).stream().filter(i -> i.getItem().is(Items.PAPER)).mapToInt(i -> i.getItem().getCount()).sum();
    }

    /** With somebody's letter on its head it is hurt by nobody in particular. The letter lies there, once; they may ask again; and it does not set out again by itself. */
    private static void struck(GameTestHelper t) {
        WishHart hart = hart(t, true);
        ServerPlayer p = player(t, 3.5, 5.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAPER, 3));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> {
                if (hart.letter() == WishHart.NOTHING) hart.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(hart.letter() == WishHart.GIVEN && hart.acts().is(WishHart.CLIMB) && hart.getY() > floor(t) + 1, "It does not carry it up");
            })
            .thenExecute(() -> {
                t.assertTrue(paper(t, p) == 2, "There are " + paper(t, p) + " besides the one it carries");
                hart.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1);
                t.assertTrue(!hart.climbs() && hart.letter() == WishHart.NOTHING && hart.given().isEmpty() && WishHart.mayWish(p), "It keeps the letter");
            })
            .thenExecuteFor(260, () -> {
                t.assertTrue(paper(t, p) == 3, "There are " + paper(t, p) + " sheets");
                t.assertFalse(hart.climbs() || hart.errand().busy(), "It sets out again as if nothing had happened");
            })
            .thenExecute(() -> {
                t.assertTrue(hart.onGround() && !hart.inTheMood(), "It hangs in the air, or is in the mood again already");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** The same with one it has found in the snow, struck while it bows to it: the letter does not stay behind either. */
    private static void struckFound(GameTestHelper t) {
        WishHart hart = hart(t, true);
        begins(t, hart)
            .thenWaitUntil(() -> t.assertTrue(hart.acts().is(WishHart.PICK) && hart.acts().gone() > 4, "It does not bow"))
            .thenExecute(() -> hart.hurtServer(t.getLevel(), t.getLevel().damageSources().magic(), 1))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(!hart.acts().busy() && hart.letter() == WishHart.NOTHING && all(t, RisenLetter.class).isEmpty(), "Its letter still lies there"))
            .thenSucceed();
    }

    /** The light goes out while it walks round it. */
    private static void lightGone(GameTestHelper t) {
        WishHart hart = hart(t, true);
        halfway(t, hart)
            .thenExecute(() -> t.setBlock(LIGHT, Blocks.AIR))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(!hart.climbs() && !hart.acts().busy() && !hart.isNoGravity() && hart.letter() == WishHart.NOTHING, "It walks round nothing: " + hart.acts().now()))
            .thenWaitUntil(() -> t.assertTrue(hart.onGround(), "It hangs in the air"))
            .thenIdle(25)
            .thenExecute(() -> t.assertTrue(hart.getHealth() == hart.getMaxHealth() && all(t, LightTread.class).isEmpty() && all(t, RisenLetter.class).isEmpty(), "Something of it stays there, or it has hurt itself"))
            .thenSucceed();
    }

    /** It has made its peace with one of them. That one stands in the way when it goes for somebody else, and it blows past them. */
    private static void peace(GameTestHelper t) {
        TheUnanswered it = swirl(t);
        ServerPlayer friend = victim(t, 12.5, 12.5), other = victim(t, 9.5, 7.5);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && it.listen(t.getLevel(), friend), "It does not listen"))
            .thenWaitUntil(() -> {
                if (!it.acts().busy() && t.getTick() > PROTECTED) {
                    it.setTarget(other);
                    it.perform(t.getLevel());
                }
                t.assertTrue(it.acts().is(TheUnanswered.GATHER) && it.acts().gone() >= 24, "It does not begin");
            })
            .thenExecute(() -> {
                Vec3 between = it.position().lerp(other.position(), 0.5);
                friend.teleportTo(between.x, other.getY(), between.z);
            })
            .thenWaitUntil(() -> t.assertTrue(it.owner() != null, "It takes nothing"))
            .thenExecute(() -> {
                t.assertTrue(it.owner() == other && isIt(friend.getMainHandItem()) && friend.getHealth() == friend.getMaxHealth(), "It has forgotten its peace");
                CitadelTests.leave(friend);
                CitadelTests.leave(other);
            })
            .thenSucceed();
    }
}

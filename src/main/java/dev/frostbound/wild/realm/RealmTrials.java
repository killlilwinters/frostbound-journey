package dev.frostbound.wild.realm;

import dev.frostbound.block.StockingBlock;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.WildTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tried out without anybody watching. The names stand in TESTS of tools/mobs/wild/santas_realm.py as well. */
public final class RealmTrials {
    private RealmTrials() {}

    public static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("wild_realm_stoat", () -> RealmTrials::stoat);
        tests.register("wild_realm_stoat_no_stocking", () -> RealmTrials::noStocking);
        tests.register("wild_realm_stoat_taken_down", () -> RealmTrials::takenDown);
        tests.register("wild_realm_stoat_hurt", () -> RealmTrials::stoatHurt);
        tests.register("wild_realm_stoat_gives", () -> RealmTrials::gives);
        tests.register("wild_realm_stoat_sniffs_nothing", () -> RealmTrials::sniffsNothing);
        tests.register("wild_realm_stoat_friend_leaves", () -> RealmTrials::friendLeaves);
        tests.register("wild_realm_stoat_wall_gone", () -> RealmTrials::wallGone);
        tests.register("wild_realm_nobody", () -> RealmTrials::nobody);
        tests.register("wild_realm_nut_back", () -> RealmTrials::nutBack);
        tests.register("wild_realm_where", () -> RealmTrials::where);
        tests.register("wild_realm_bitten", () -> RealmTrials::bitten);
        tests.register("wild_realm_shut", () -> RealmTrials::shut);
        tests.register("wild_realm_attack", () -> RealmTrials::attack);
        tests.register("wild_realm_chops", () -> RealmTrials::chops);
        tests.register("wild_realm_hard", () -> RealmTrials::hard);
        tests.register("wild_realm_thrown", () -> RealmTrials::thrown);
        tests.register("wild_realm_thaws", () -> RealmTrials::thaws);
        tests.register("wild_realm_owner_dies", () -> RealmTrials::ownerDies);
        tests.register("wild_realm_owner_leaves", () -> RealmTrials::ownerLeaves);
        tests.register("wild_realm_let_fall", () -> RealmTrials::letFall);
        tests.register("wild_realm_unloaded", () -> RealmTrials::unloaded);
        tests.register("wild_realm_two", () -> RealmTrials::two);
        tests.register("wild_realm_full_pockets", () -> RealmTrials::fullPockets);
    }

    // ------------------------------------------------------------------------------------------- the stoat
    private static final BlockPos HOOK = new BlockPos(7, 3, 2);

    /** A room with a stocking on the wall, one block above the floor. */
    private static StockingStoat room(GameTestHelper t) {
        WildTests.floor(t, Blocks.SPRUCE_PLANKS);
        for (int x = 1; x < 14; x++) for (int y = 2; y < 5; y++) t.setBlock(new BlockPos(x, y, 1), Blocks.SPRUCE_PLANKS);
        t.setBlock(new BlockPos(4, 2, 9), Blocks.SPRUCE_PLANKS);
        t.setBlock(new BlockPos(10, 2, 7), Blocks.SPRUCE_PLANKS);
        t.setBlock(HOOK, ModBlocks.GREEN_STOCKING.get().defaultBlockState().setValue(StockingBlock.FACING, Direction.SOUTH).setValue(StockingBlock.FILLED, true));
        return t.spawn(RealmLife.STOCKING_STOAT.get(), new BlockPos(9, 2, 10));
    }

    private static GameTestSequence inside(GameTestHelper t, StockingStoat stoat) {
        return t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(stoat.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(stoat.errand().busy() || stoat.acts().busy() || stoat.perform(t.getLevel()), "It does not smell the stocking"))
            .thenWaitUntil(() -> t.assertTrue(stoat.stage() == StockingStoat.INSIDE, "It never gets in"));
    }

    /** In at the top, against a wall, out at the toe, and the stocking hangs as it hung: full, and never gone for a moment. */
    private static void stoat(GameTestHelper t) {
        StockingStoat stoat = room(t);
        BlockState[] was = {null};
        Vec3[] at = new Vec3[3];
        float[] looks = {0};
        Runnable hangs = () -> t.assertTrue(t.getBlockState(HOOK) == was[0], "The stocking has been touched");
        inside(t, stoat)
            .thenExecute(() -> {
                was[0] = t.getBlockState(HOOK);
                at[0] = stoat.position();
                t.assertTrue(was[0].getValue(StockingBlock.FILLED) && stoat.green(), "It is another stocking");
                t.assertTrue(stoat.acts().is(StockingStoat.LEAP.get(1)), "It leaps to the wrong height: " + stoat.acts().now());
                t.assertTrue(stoat.position().distanceTo(t.absoluteVec(new Vec3(7.5, 2, 2.6))) < 0.35, "It is not under the stocking: " + t.relativeVec(stoat.position()));
            })
            .thenWaitUntil(() -> { hangs.run(); t.assertTrue(stoat.acts().is(StockingStoat.BUMP) && stoat.acts().gone() > 5, "It never bumps into anything"); })
            .thenExecute(() -> {
                at[1] = stoat.position();
                t.assertTrue(at[0].distanceTo(at[1]) > 1.5, "It has hardly gone anywhere");
                BlockPos ahead = BlockPos.containing(at[1].add(Vec3.directionFromRotation(0, stoat.getYRot()).scale(1)));
                t.assertTrue(!t.getLevel().getBlockState(ahead).isAir(), "There is nothing there to bump into");
            })
            .thenWaitUntil(() -> {
                hangs.run();
                if (at[2] != null) t.assertTrue(stoat.position().distanceTo(at[2]) < 0.3 && Mth.degreesDifferenceAbs(stoat.getYRot(), looks[0]) <= 91, "It is thrown about when it is out: " + stoat.position().distanceTo(at[2]) + ", " + Mth.degreesDifferenceAbs(stoat.getYRot(), looks[0]));
                boolean out = stoat.stage() == StockingStoat.DRAGGING;
                if (stoat.acts().is(StockingStoat.WRIGGLE)) {
                    at[2] = stoat.position();
                    looks[0] = stoat.getYRot();
                }
                t.assertTrue(out, "It never gets out");
            })
            .thenWaitUntil(() -> { hangs.run(); t.assertTrue(stoat.acts().is(StockingStoat.HANG.get(1)), "It does not hang it up again"); })
            .thenWaitUntil(() -> t.assertTrue(stoat.acts().is(StockingStoat.ADMIRE), "It does not look at what it has found"))
            .thenExecute(() -> {
                t.assertTrue(stoat.stage() == StockingStoat.PLAIN && stoat.hook() == null, "It still has it");
                t.assertTrue(stoat.position().subtract(t.absoluteVec(new Vec3(7.5, 2, 2.6))).horizontalDistance() < 0.05, "It has hung it up somewhere else: " + t.relativeVec(stoat.position()));
            })
            .thenWaitUntil(() -> { hangs.run(); t.assertFalse(stoat.acts().busy(), "It is never done"); })
            .thenSucceed();
    }

    private static void noStocking(GameTestHelper t) {
        StockingStoat stoat = room(t);
        t.setBlock(HOOK, Blocks.AIR);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(stoat.onGround(), "It hangs in the air"))
            .thenExecute(() -> t.assertFalse(stoat.perform(t.getLevel()), "There is no stocking"))
            .thenIdle(20)
            .thenExecute(() -> t.assertFalse(stoat.acts().busy() || stoat.errand().busy(), "It plays its scene all the same"))
            .thenSucceed();
    }

    /** What hangs nowhere any more is not hopping about either. */
    private static void takenDown(GameTestHelper t) {
        StockingStoat stoat = room(t);
        inside(t, stoat)
            .thenExecute(() -> t.setBlock(HOOK, Blocks.AIR))
            .thenIdle(3)
            .thenExecute(() -> t.assertTrue(stoat.stage() == StockingStoat.PLAIN && !stoat.acts().busy() && !stoat.errand().busy(), "It hops about in a stocking that is not there"))
            .thenSucceed();
    }

    /** Taken down under its nose. */
    private static void sniffsNothing(GameTestHelper t) {
        StockingStoat stoat = room(t);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(stoat.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(stoat.errand().busy() || stoat.acts().busy() || stoat.perform(t.getLevel()), "It does not smell the stocking"))
            .thenWaitUntil(() -> t.assertTrue(stoat.acts().is(StockingStoat.SNIFF) && stoat.acts().gone() > 3, "It does not sniff"))
            .thenExecute(() -> t.setBlock(HOOK, Blocks.AIR))
            .thenIdle(6)
            .thenExecute(() -> t.assertTrue(stoat.stage() == StockingStoat.PLAIN && stoat.hook() == null && !stoat.acts().busy(), "It sniffs at a stocking that is not there: " + stoat.acts().now()))
            .thenIdle(20)
            .thenExecute(() -> t.assertTrue(stoat.stage() == StockingStoat.PLAIN && !stoat.acts().busy(), "It leaps into nothing"))
            .thenSucceed();
    }

    /** What it was going to hop against is taken away while it is on its way: it goes on until there is something else. */
    private static void wallGone(GameTestHelper t) {
        StockingStoat stoat = room(t);
        inside(t, stoat)
            .thenWaitUntil(() -> t.assertTrue(stoat.errand().busy(), "It goes nowhere"))
            .thenExecute(() -> {
                for (int x = 1; x < 14; x++) t.setBlock(new BlockPos(x, 2, 1), Blocks.AIR);
                t.setBlock(new BlockPos(4, 2, 9), Blocks.AIR);
                t.setBlock(new BlockPos(10, 2, 7), Blocks.AIR);
                t.setBlock(new BlockPos(5, 2, 6), Blocks.SPRUCE_PLANKS);
                t.setBlock(new BlockPos(10, 2, 5), Blocks.SPRUCE_PLANKS);
            })
            .thenWaitUntil(() -> t.assertTrue(stoat.acts().is(StockingStoat.BUMP) && stoat.acts().gone() > 5, "It never bumps into anything"))
            .thenExecute(() -> {
                BlockPos ahead = BlockPos.containing(stoat.position().add(Vec3.directionFromRotation(0, stoat.getYRot())));
                t.assertFalse(t.getLevel().getBlockState(ahead).isAir(), "It bumps into what is gone, at " + t.relativePos(ahead));
            })
            .thenSucceed();
    }

    /** Whoever it brings something walks away before it has laid it down, and the next time leaves the game while it is on its way. It keeps it. */
    private static void friendLeaves(GameTestHelper t) {
        StockingStoat stoat = room(t);
        ServerPlayer one = player(t, new Vec3(3.5, 2, 5.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(stoat.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(stoat.bring(one), "It finds no way to them"))
            .thenWaitUntil(() -> t.assertTrue(stoat.acts().is(StockingStoat.GIVE), "It never gets there"))
            .thenExecute(() -> one.snapTo(t.absoluteVec(new Vec3(12.5, 2, 12.5))))
            .thenIdle(10)
            .thenExecute(() -> t.assertTrue(items(t).isEmpty() && stoat.stage() == StockingStoat.PLAIN && !stoat.acts().is(StockingStoat.GIVE), "It gives it to nobody"))
            .thenWaitUntil(() -> t.assertTrue(stoat.bring(one), "It finds no way to them any more"))
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(stoat.stage() == StockingStoat.CARRYING, "It has nothing for them");
                CitadelTests.leave(one);
            })
            .thenIdle(4)
            .thenExecute(() -> t.assertTrue(items(t).isEmpty() && stoat.stage() == StockingStoat.PLAIN && !stoat.acts().is(StockingStoat.GIVE), "It goes on although there is nobody"))
            .thenSucceed();
    }

    private static void stoatHurt(GameTestHelper t) {
        StockingStoat stoat = room(t);
        inside(t, stoat)
            .thenExecute(() -> {
                stoat.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 1);
                t.assertTrue(stoat.stage() == StockingStoat.PLAIN && stoat.hook() == null && !stoat.acts().busy(), "It is still in it");
                t.assertTrue(t.getBlockState(HOOK).getBlock() instanceof StockingBlock, "The stocking is gone");
            })
            .thenSucceed();
    }

    /** One thing, laid before their feet. */
    private static void gives(GameTestHelper t) {
        StockingStoat stoat = room(t);
        ServerPlayer one = player(t, new Vec3(3.5, 2, 5.5));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(stoat.onGround(), "It hangs in the air"))
            .thenWaitUntil(() -> t.assertTrue(stoat.bring(one), "It finds no way to them"))
            .thenWaitUntil(() -> t.assertTrue(!items(t).isEmpty(), "It brings nothing"))
            .thenExecute(() -> {
                t.assertTrue(items(t).size() == 1 && items(t).getFirst().getItem().getCount() == 1, "It brings too much");
                t.assertTrue(items(t).getFirst().distanceTo(one) < 2, "It has laid it down somewhere else");
                CitadelTests.leave(one);
            })
            .thenWaitUntil(() -> t.assertTrue(stoat.stage() == StockingStoat.PLAIN && !stoat.acts().busy(), "It is never done"))
            .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------- where he may stand
    /** Not on the road, not in the village, not near the Citadel; and he is known to the land he belongs to. */
    private static void where(GameTestHelper t) {
        for (int[] p : new int[][] {{0, -192}, {0, -128}, {0, -64}, {60, -300}, {-110, 0}, {0, 24}, {180, 60}, {-200, 24}}) t.assertFalse(RealmLife.remote(p[0], p[1]), "He stands where everybody comes by: " + p[0] + ", " + p[1]);
        for (int[] p : new int[][] {{300, 200}, {-320, -200}, {0, 400}, {0, -600}}) t.assertTrue(RealmLife.remote(p[0], p[1]), "He stands nowhere: " + p[0] + ", " + p[1]);
        comes(t, RealmLife.LAND, RealmLife.RIMECRACKER.get());
        t.succeed();
    }

    /** Is it among the monsters of its land, as the game reckons it with everything that has been added? */
    public static void comes(GameTestHelper t, String land, EntityType<?> who) {
        var biome = t.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, dev.frostbound.Frostbound.id(land))).value();
        var spawns = biome.getModifiedEnvironmentAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, EnvironmentAttributes.NATURAL_MOB_SPAWNS.defaultValue());
        t.assertTrue(spawns.getMobsInCategory(MobCategory.MONSTER).unwrap().stream().anyMatch(w -> w.value().type() == who), "Its land does not know " + who);
    }

    // ------------------------------------------------------------------------------------------- the nutcracker
    private static ServerPlayer player(GameTestHelper t, Vec3 at) {
        ServerPlayer p = CitadelTests.fighter(t, t.absoluteVec(at));
        p.connection.markClientLoaded();                                                                              // before that nothing can hurt them
        p.removeAllEffects();
        p.getInventory().clearContent();
        return p;
    }

    private static List<ItemEntity> items(GameTestHelper t) { return t.getLevel().getEntitiesOfClass(ItemEntity.class, t.getBounds().inflate(4)); }

    /** He stands in the middle and looks to the south. */
    private static Rimecracker cracker(GameTestHelper t) { return cracker(t, new Vec3(7.5, 2, 6.5)); }

    private static Rimecracker cracker(GameTestHelper t, Vec3 at) {
        WildTests.floor(t, Blocks.SNOW_BLOCK);
        Rimecracker it = t.spawn(RealmLife.RIMECRACKER.get(), at);
        turn(it);
        it.setPersistenceRequired();
        return it;
    }

    private static void turn(Rimecracker it) {
        it.setYRot(0);
        it.yBodyRot = it.yHeadRot = 0;
    }

    /** How many of it there are in all the world of this test: with these players, on the ground, and in anybody's hands. */
    private static int count(GameTestHelper t, Item what, ServerPlayer... who) {
        int n = 0;
        for (ItemEntity one : items(t)) if (one.getItem().is(what)) n += one.getItem().getCount();
        for (ServerPlayer p : who) n += p.getInventory().countItem(what);
        return n;
    }

    /** His mouth is open, and somebody strikes with a blade. */
    private static ItemStack bite(GameTestHelper t, Rimecracker it, ServerPlayer p, Item what) {
        ItemStack blade = new ItemStack(what);
        blade.setDamageValue(3);
        p.setItemInHand(InteractionHand.MAIN_HAND, blade);
        p.snapTo(it.getX(), it.getY(), it.getZ() + 2.2, 180, 0);
        turn(it);
        it.acts().start(Rimecracker.GAPE);
        float health = it.getHealth();
        p.attack(it);
        t.assertTrue(it.blade() == blade && p.getMainHandItem() == blade && it.whose() == p.getId() && it.acts().is(Rimecracker.CATCH), "He has not bitten: " + it.acts().now());
        t.assertTrue(it.getHealth() == health && blade.getDamageValue() == 3, "It has hurt him, or the blade");
        t.assertTrue(ItemStack.matches(it.shown(), blade), "One sees another blade in his mouth");
        return blade;
    }

    /** One cannot strike with it as long as he has it. The lever on his back sets it free at once, and only from behind. */
    private static void bitten(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9)), friend = player(t, new Vec3(7.5, 2, 4.5));
        Pig pig = t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(9, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                bite(t, it, p, Items.DIAMOND_SWORD);
                p.attack(pig);
                t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "One strikes with a blade that is between his teeth");
                it.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(it.blade() != null, "One gets at the lever from in front");
                friend.snapTo(it.getX(), it.getY(), it.getZ() - 1.6);
                it.mobInteract(friend, InteractionHand.MAIN_HAND);
                t.assertTrue(it.blade() == null && it.shown().isEmpty() && it.acts().is(Rimecracker.PULLED) && Bitten.by(p) == null, "The lever does not help");
                p.attack(pig);
                t.assertTrue(pig.getHealth() < pig.getMaxHealth(), "One cannot use it although it is free");
                t.assertTrue(count(t, Items.DIAMOND_SWORD, p, friend) == 1, "There are more or fewer of it now");
                CitadelTests.leave(p);
                CitadelTests.leave(friend);
            })
            .thenSucceed();
    }

    /** Shut teeth are what one has to strike. And from behind an open mouth is no danger. */
    private static void shut(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                it.acts().start(Rimecracker.SHUT);
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 4);
                t.assertTrue(it.cracks() == 1 && it.acts().is(Rimecracker.CRACK) && it.getHealth() == it.getMaxHealth() - 8, "He does not crack: " + it.getHealth());
                it.damageCooldownTime = 0;
                it.acts().start(Rimecracker.GAPE);
                turn(it);
                p.snapTo(it.getX(), it.getY(), it.getZ() - 2);
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 4);
                t.assertTrue(it.blade() == null && it.getHealth() == it.getMaxHealth() - 12, "He bites backward");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** By himself: the lever, the mouth, the way to his victim, and shut. A pig has no blade, so it is bitten, and not thrown anywhere. */
    private static void attack(GameTestHelper t) {
        Rimecracker it = cracker(t, new Vec3(7.5, 2, 3.5));
        Pig pig = t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(7, 2, 9));
        Vec3[] at = {null};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround() && pig.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                at[0] = pig.position();
                it.setTarget(pig);
                t.assertTrue(it.acts().busy() || it.perform(t.getLevel()), "He does not begin");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Rimecracker.GAPE), "His mouth stays shut"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Rimecracker.SNAP), "He never bites"))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Rimecracker.SHUT), "He never shuts it"))
            .thenExecute(() -> t.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.position().distanceTo(at[0]) < 0.6, "The pig is not bitten, or somewhere else: " + pig.getHealth() + ", " + pig.position().distanceTo(at[0])))
            .thenSucceed();
    }

    /** Whom he opened his mouth for is gone: once while the lever goes up, once when it is open. */
    private static void nobody(GameTestHelper t) {
        Rimecracker it = cracker(t, new Vec3(7.5, 2, 2.5));
        Pig first = t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(6, 2, 11)), second = t.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(9, 2, 11));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                it.setTarget(first);
                t.assertTrue(it.acts().is(Rimecracker.RAISE) || it.perform(t.getLevel()), "He does not begin");
            })
            .thenIdle(3)
            .thenExecute(first::discard)
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "He goes on for nobody: " + it.acts().now()))
            .thenExecute(() -> {
                it.setTarget(second);
                t.assertTrue(it.acts().is(Rimecracker.RAISE) || it.perform(t.getLevel()), "He does not begin again");
            })
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Rimecracker.GAPE), "His mouth stays shut"))
            .thenExecute(second::discard)
            .thenIdle(6)
            .thenExecute(() -> t.assertFalse(it.acts().busy(), "He comes with his mouth open, and there is nobody: " + it.acts().now()))
            .thenSucceed();
    }

    /** A walnut that he has not cracked yet is not lost: not when he falls off something, and not when he dies. */
    private static void nutBack(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RealmLife.WALNUT.get(), 2));
                it.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(it.acts().is(Rimecracker.JAM) && count(t, RealmLife.WALNUT.get(), p) == 1, "He does not take it");
                it.setPos(it.position().add(0, 11, 0));                                                            // onto the roof of the arena, five blocks below
            })
            .thenWaitUntil(() -> t.assertFalse(it.acts().is(Rimecracker.JAM), "He cracks it in the air"))
            .thenExecute(() -> t.assertTrue(count(t, RealmLife.WALNUT.get(), p) == 2 && count(t, RealmLife.WALNUT_HALVES.get(), p) == 0, "It is lost: " + count(t, RealmLife.WALNUT.get(), p)))
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He never comes down"))
            .thenExecute(() -> {
                int had = count(t, RealmLife.WALNUT.get(), p);
                it.mobInteract(p, InteractionHand.MAIN_HAND);
                t.assertTrue(it.acts().is(Rimecracker.JAM) && count(t, RealmLife.WALNUT.get(), p) == had - 1, "He does not take another");
                it.damageCooldownTime = 0;
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 500);
                t.assertTrue(!it.isAlive() && count(t, RealmLife.WALNUT.get(), p) >= had, "It is gone with him");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** He strikes with it twice at most, spits it out, and it is as it was. */
    private static void chops(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2000, 4));                                           // so that they live; but he has to see somebody in them whom he can hurt
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> bite(t, it, p, Items.IRON_AXE))
            .thenWaitUntil(() -> t.assertTrue(it.acts().is(Rimecracker.CHOP), "He does not strike with it"))
            .thenWaitUntil(() -> t.assertTrue(it.blade() == null, "He keeps it"))
            .thenExecute(() -> {
                t.assertTrue(it.acts().is(Rimecracker.SPIT), "He does not spit it out: " + it.acts().now());
                t.assertTrue(p.getMainHandItem().getDamageValue() == 3 && count(t, Items.IRON_AXE, p) == 1, "It has suffered");
                t.assertFalse(p.getCooldowns().isOnCooldown(p.getMainHandItem()), "One still cannot use it");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** A stone in the hand, a walnut, and the bare hand. A walnut makes him let go of whatever he has, and there is something to eat in it. */
    private static void hard(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                p.snapTo(it.getX(), it.getY(), it.getZ() + 2.2, 180, 0);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
                turn(it);
                it.acts().start(Rimecracker.GAPE);
                p.attack(it);
                t.assertTrue(it.acts().is(Rimecracker.JAM) && p.getMainHandItem().getCount() == 1, "A stone does not stop him");
                it.damageCooldownTime = 0;
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                it.acts().start(Rimecracker.GAPE);
                float health = p.getHealth();
                p.attack(it);
                t.assertTrue(it.acts().is(Rimecracker.SHUT) && p.getHealth() < health, "He does not mind a hand between his teeth: " + it.acts().now() + ", " + p.getHealth());
                it.damageCooldownTime = 0;
                ItemStack blade = bite(t, it, p, Items.IRON_SWORD);
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(RealmLife.WALNUT.get(), 2));
                it.mobInteract(p, InteractionHand.OFF_HAND);
                t.assertTrue(it.blade() == null && it.acts().is(Rimecracker.JAM) && p.getOffhandItem().getCount() == 1 && p.getMainHandItem() == blade, "He can resist a walnut");
            })
            .thenWaitUntil(() -> t.assertTrue(count(t, RealmLife.WALNUT_HALVES.get()) == 1, "He does not crack it"))
            .thenExecute(() -> CitadelTests.leave(p))
            .thenSucceed();
    }

    /** An arrow hurts him, and he bites on nothing. A trident he chokes on, and it is not his. */
    private static void thrown(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 12));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                Arrow arrow = new Arrow(t.getLevel(), p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
                hit(t, it, arrow, t.getLevel().damageSources().arrow(arrow, p));
                t.assertTrue(it.acts().is(Rimecracker.SHUT) && it.getHealth() < it.getMaxHealth(), "He does not notice an arrow: " + it.acts().now());
                it.damageCooldownTime = 0;
                ThrownTrident trident = new ThrownTrident(t.getLevel(), p, new ItemStack(Items.TRIDENT));
                hit(t, it, trident, t.getLevel().damageSources().trident(trident, p));
                t.assertTrue(it.acts().is(Rimecracker.JAM) && it.blade() == null, "He does not choke on a trident: " + it.acts().now());
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    private static void hit(GameTestHelper t, Rimecracker it, Projectile with, DamageSource how) {
        turn(it);
        it.acts().start(Rimecracker.GAPE);
        with.setPos(it.getX(), it.getY() + 1.7, it.getZ() + 1.5);
        it.hurtServer(t.getLevel(), how, 3);
        with.discard();
    }

    /** He dies with a blade between his teeth. It is with its owner, there is one of it, and somebody stands there and shares his walnut. */
    private static void thaws(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        List<ThawedGuard>[] who = new List[1];
        float[] looks = {0, 0};
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                ItemStack blade = bite(t, it, p, Items.IRON_SWORD);
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(p), 500);
                t.assertTrue(it.isDeadOrDying() && p.getMainHandItem() == blade && Bitten.by(p) == null && count(t, Items.IRON_SWORD, p) == 1, "The blade has died with him");
                who[0] = t.getLevel().getEntitiesOfClass(ThawedGuard.class, new AABB(it.position(), it.position()).inflate(1));
                t.assertTrue(who[0].size() == 1, "Nobody has stood in the ice");
            })
            .thenWaitUntil(() -> t.assertTrue(it.isRemoved(), "What is left of him falls over"))
            .thenWaitUntil(() -> t.assertTrue(count(t, RealmLife.WALNUT_HALVES.get()) == 1, "He keeps the nut to himself"))
            .thenWaitUntil(() -> {
                boolean off = who[0].getFirst().isOff();
                if (!off) looks[0] = who[0].getFirst().getYRot();
                t.assertTrue(off, "He stands there for ever");
            })
            .thenWaitUntil(() -> {
                float now = who[0].getFirst().getYRot();
                looks[1] = Math.max(looks[1], Mth.degreesDifferenceAbs(now, looks[0]));
                looks[0] = now;
                t.assertTrue(who[0].getFirst().isRemoved(), "He never gets home");
            })
            .thenExecute(() -> {
                t.assertTrue(looks[1] > 0 && looks[1] < 40, "He turns round in one jerk, or not at all: " + looks[1]);
                t.assertTrue(count(t, Items.IRON_SWORD, p) == 1 && count(t, RealmLife.WALNUT_HALVES.get(), p) == 1, "There is more or less of it now");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** What falls to the ground when somebody dies is everything they had, and this is part of it. (With keepInventory it is kept like everything else: he has never taken it out.) */
    private static void ownerDies(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                bite(t, it, p, Items.IRON_SWORD);
                p.hurtServer(t.getLevel(), t.getLevel().damageSources().fellOutOfWorld(), 500);
                t.assertTrue(p.isDeadOrDying(), "They live");
            })
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(it.blade() == null && it.shown().isEmpty() && Bitten.by(p) == null, "He still has it");
                t.assertTrue(count(t, Items.IRON_SWORD, p) == 1, "There are " + count(t, Items.IRON_SWORD, p) + " of it now");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** They log out; and somebody is suddenly somewhere else, through a portal or a pearl. */
    private static void ownerLeaves(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9)), q = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                bite(t, it, p, Items.IRON_SWORD);
                CitadelTests.leave(p);
                t.assertTrue(it.blade() == null && it.shown().isEmpty() && Bitten.by(p) == null && count(t, Items.IRON_SWORD, p) == 1, "It has not left with its owner");
                bite(t, it, q, Items.IRON_SWORD);
                q.snapTo(it.getX(), it.getY() + 60, it.getZ());
            })
            .thenIdle(3)
            .thenExecute(() -> {
                t.assertTrue(it.blade() == null && Bitten.by(q) == null && count(t, Items.IRON_SWORD, q) == 1, "He holds on to it from afar");
                bite(t, it, q, Items.IRON_SWORD);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent(q, t.getLevel().dimension(), dev.frostbound.realm.RealmModule.REALM));
                t.assertTrue(it.blade() == null && count(t, Items.IRON_SWORD, q) == 1, "He holds on to it from another world");
                CitadelTests.leave(q);
            })
            .thenSucceed();
    }

    /** Whoever lets it fall has it on the ground, once, and he has nothing. And in a chest it is out of his reach as well. */
    private static void letFall(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                bite(t, it, p, Items.IRON_SWORD);
                p.drop(true);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(it.blade() == null && it.shown().isEmpty(), "He still has it");
                t.assertTrue(p.getInventory().countItem(Items.IRON_SWORD) == 0 && count(t, Items.IRON_SWORD, p) == 1, "There are " + count(t, Items.IRON_SWORD, p) + " of it now");
                bite(t, it, p, Items.IRON_AXE);
                p.getInventory().setItem(p.getInventory().getSelectedSlot(), ItemStack.EMPTY);
            })
            .thenIdle(2)
            .thenExecute(() -> {
                t.assertTrue(it.blade() == null && it.shown().isEmpty() && Bitten.by(p) == null, "He holds what is not there any more");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** His chunk is unloaded, the server stops: nothing of it is ever written down. */
    private static void unloaded(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                ItemStack blade = bite(t, it, p, Items.IRON_SWORD);
                TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, t.getLevel().registryAccess());
                it.saveWithoutId(out);
                t.assertFalse(out.buildResult().toString().contains("iron_sword"), "He is saved with it, and then there are two");
                it.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                t.assertTrue(Bitten.by(p) == null && p.getMainHandItem() == blade && !p.getCooldowns().isOnCooldown(blade) && count(t, Items.IRON_SWORD, p) == 1, "It is still between his teeth");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }

    /** Two of them and two players: each has the one that is his, and nobody has the wrong one. */
    private static void two(GameTestHelper t) {
        Rimecracker a = cracker(t, new Vec3(4.5, 2, 6.5)), b = t.spawn(RealmLife.RIMECRACKER.get(), new Vec3(10.5, 2, 6.5));
        ServerPlayer p = player(t, new Vec3(4.5, 2, 9)), q = player(t, new Vec3(10.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(a.onGround() && b.onGround(), "They hang in the air"))
            .thenExecute(() -> {
                ItemStack mine = bite(t, a, p, Items.IRON_SWORD), theirs = bite(t, b, q, Items.IRON_SWORD);
                t.assertTrue(Bitten.by(p) == a && Bitten.by(q) == b, "They have mixed them up");
                ItemStack second = new ItemStack(Items.DIAMOND_SWORD);
                p.getInventory().setItem(5, mine);
                p.setItemInHand(InteractionHand.MAIN_HAND, second);
                turn(b);
                b.letGo();
                p.snapTo(b.getX(), b.getY(), b.getZ() + 2.2, 180, 0);
                b.damageCooldownTime = 0;
                b.acts().start(Rimecracker.GAPE);
                p.attack(b);
                t.assertTrue(b.blade() == null && a.blade() == mine, "Somebody has lost the use of two");
                a.letGo();
                t.assertTrue(count(t, Items.IRON_SWORD, p, q) == 2 && count(t, Items.DIAMOND_SWORD, p, q) == 1 && q.getInventory().contains(theirs), "There are more or fewer of them now");
                CitadelTests.leave(p);
                CitadelTests.leave(q);
            })
            .thenSucceed();
    }

    /** No room for anything: it needs none. */
    private static void fullPockets(GameTestHelper t) {
        Rimecracker it = cracker(t);
        ServerPlayer p = player(t, new Vec3(7.5, 2, 9));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(it.onGround(), "He hangs in the air"))
            .thenExecute(() -> {
                for (int k = 0; k < 36; k++) p.getInventory().setItem(k, new ItemStack(Items.SNOWBALL, 16));
                ItemStack blade = bite(t, it, p, Items.IRON_SWORD);
                int slot = p.getInventory().getSelectedSlot();
                it.damageCooldownTime = 0;
                it.hurtServer(t.getLevel(), t.getLevel().damageSources().generic(), 7);
                t.assertTrue(it.blade() == null, "It does not hurt him enough");
                t.assertTrue(p.getInventory().getItem(slot) == blade && count(t, Items.IRON_SWORD, p) == 1 && items(t).isEmpty(), "It is not where it was");
                CitadelTests.leave(p);
            })
            .thenSucceed();
    }
}

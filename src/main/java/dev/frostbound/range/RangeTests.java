package dev.frostbound.range;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Rings the bell and shoots the whole course, once well and once badly. */
final class RangeTests {
    private static final int X = 12000, Y = 100, Z = 9000;

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("archery_range", () -> RangeTests::course);
        tests.register("candy_cane_arrow", () -> RangeTests::arrow);
        tests.register(bus);
    }

    private static void course(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        for (int cx = X - 32 >> 4; cx <= X + 32 >> 4; cx++) for (int cz = Z - 16 >> 4; cz <= Z + 48 >> 4; cz++) level.setChunkForced(cx, cz, true);
        t.runAfterDelay(20, () -> shoot(t, level));                                                        // until then no prize could be seen there
    }

    private static void shoot(GameTestHelper t, ServerLevel level) {
        BlockPos bell = new BlockPos(X, Y, Z);
        for (BlockPos p : BlockPos.betweenClosed(X - 24, Y - 1, Z - 6, X + 24, Y - 1, Z + 44)) level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlockAndUpdate(bell, RangeModule.BELL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        var figure = RangeModule.TARGET.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        List<BlockPos> figures = new ArrayList<>();
        for (int k = 0; k < 12; k++) figures.add(new BlockPos(X - 22 + 4 * k, Y, Z + 14 + (k * 7 % 5) * 6));
        for (int k = 0; k < 9; k++) figures.add(new BlockPos(X - 4 + k, Y + 3, Z + 10));
        for (BlockPos p : figures) level.setBlockAndUpdate(p, figure);
        BlockPos hidden = new BlockPos(X + 1, Y, Z + 42), behind = new BlockPos(X, Y, Z - 4);
        level.setBlockAndUpdate(hidden, figure);
        for (BlockPos p : BlockPos.betweenClosed(X - 1, Y, Z + 41, X + 3, Y + 2, Z + 41)) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(behind, figure);
        var ringer = (RangeBellBlockEntity) level.getBlockEntity(bell);
        ServerPlayer player = dev.frostbound.citadel.CitadelTests.fighter(t, Vec3.atBottomCenterOf(bell.north(2)));
        ringer.survey(level);
        t.assertTrue(ringer.stands() == 12 && ringer.rails() == 1, "It sees " + ringer.stands() + " figures and " + ringer.rails() + " rows");
        // the first shooter does not hit anything
        ringer.ring(level, player);
        t.assertTrue(ringer.running() && figures.stream().allMatch(p -> level.getBlockState(p).getValue(RangeTargetBlock.DOWN)), "The figures do not lie down when the bell rings");
        t.assertFalse(level.getBlockState(hidden).getValue(RangeTargetBlock.DOWN), "One that cannot be seen takes part");
        run(ringer, level, player, 0);
        t.assertFalse(ringer.running(), "It goes on although nothing was hit");
        t.assertTrue(figures.stream().noneMatch(p -> level.getBlockState(p).getValue(RangeTargetBlock.DOWN)), "Afterwards not all of them stand again");
        t.assertTrue(won(level, bell, RangeModule.LONGBOW.get()) + won(level, bell, RangeModule.CANDY_CANE_ARROW.get()) == 0, "There is a prize for nothing");
        // the second shooter hits all of them, and does so twice
        ringer.ring(level, player);
        run(ringer, level, player, 1);
        t.assertTrue(won(level, bell, RangeModule.LONGBOW.get()) == 1, "No longbow for the whole course");
        t.assertTrue(Advances.has(player, "gulch_marksman"), "Nobody has noted it down");
        t.assertTrue(won(level, bell, RangeModule.CANDY_CANE_ARROW.get()) == 10, "Not ten arrows but " + won(level, bell, RangeModule.CANDY_CANE_ARROW.get()));
        level.getEntitiesOfClass(ItemEntity.class, new AABB(bell).inflate(6)).forEach(Entity::discard);
        ringer.ring(level, player);
        run(ringer, level, player, 1);
        t.assertTrue(won(level, bell, RangeModule.LONGBOW.get()) == 0 && won(level, bell, Items.EMERALD) == 4, "The second time there should be emeralds, not another bow");
        level.getEntitiesOfClass(ItemEntity.class, new AABB(bell).inflate(6)).forEach(Entity::discard);
        // whoever walks away has given up
        ringer.ring(level, player);
        for (int k = 0; k < 90; k++) ringer.tick(level);
        player.setPos(Vec3.atBottomCenterOf(bell.north(20)));
        ringer.tick(level);
        t.assertFalse(ringer.running(), "The round goes on without a shooter");
        dev.frostbound.citadel.CitadelTests.leave(player);
        for (int cx = X - 32 >> 4; cx <= X + 32 >> 4; cx++) for (int cz = Z - 16 >> 4; cz <= Z + 48 >> 4; cz++) level.setChunkForced(cx, cz, false);
        t.succeed();
    }

    /** Lets the clock run until the course is over. {@code share}: how many of the figures are hit. */
    private static void run(RangeBellBlockEntity bell, ServerLevel level, ServerPlayer player, double share) {
        for (int k = 0; k < 6000 && bell.running(); k++) {
            bell.tick(level);
            if (share > 0 && k % 9 == 0 && !bell.up().isEmpty()) {
                BlockPos q = bell.up().iterator().next();
                RangeBellBlockEntity.struck(level, q, new CandyCaneArrow(level, player, new ItemStack(Items.ARROW), null), 2);
            }
        }
    }

    private static int won(ServerLevel level, BlockPos bell, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(bell).inflate(6)).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** Shot at a figure it makes it lie down, shot at somebody it sticks to them. The longbow needs longer and shoots faster. */
    private static void arrow(GameTestHelper t) {
        t.assertTrue(LongbowItem.power(20) < 1 && LongbowItem.power(30) == 1, "The longbow is drawn as quickly as any other");
        BlockPos q = new BlockPos(0, 64, 0);
        t.assertTrue(RangeTargetBlock.ring(q, new Vec3(0.5, 64.19, 0)) == 3 && RangeTargetBlock.ring(q, new Vec3(0.7, 64.2, 0)) == 2 && RangeTargetBlock.ring(q, new Vec3(1, 64.2, 0.7)) == 2 && RangeTargetBlock.ring(q, new Vec3(0.5, 64.9, 0)) == 1, "The rings are somewhere else");
        var pig = t.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(1, 2, 3));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        t.startSequence().thenWaitUntil(() -> t.assertTrue(pig.tickCount > 5, "The chunk is still asleep")).thenExecute(() -> {      // nothing in a new chunk can be hit before the chunk itself is awake
            CandyCaneArrow arrow = new CandyCaneArrow(t.getLevel(), pig.getX(), pig.getY() + 0.5, pig.getZ() - 2, new ItemStack(RangeModule.CANDY_CANE_ARROW.get()));
            arrow.shoot(0, 0, 1, 1.5F, 0);
            t.getLevel().addFreshEntity(arrow);
        }).thenIdle(10).thenExecute(() -> {
            t.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "It does not stick");
            t.assertTrue(pig.getHealth() < pig.getMaxHealth(), "It does not hurt");
        }).thenSucceed();
    }

    private RangeTests() {}
}

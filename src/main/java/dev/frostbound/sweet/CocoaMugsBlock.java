package dev.frostbound.sweet;

import dev.frostbound.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Up to four mugs on a table, all of them full or all of them empty. A hand takes one; whoever sneaks with a mug in hand puts one down (SweetEvents). */
public class CocoaMugsBlock extends Block {
    public static final IntegerProperty MUGS = IntegerProperty.create("mugs", 1, 4);
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape ONE = box(5, 0, 5, 11, 6, 11), MORE = box(1, 0, 1, 15, 6, 15);

    public CocoaMugsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MUGS, 1).setValue(FULL, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(MUGS, FULL); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(MUGS) == 1 ? ONE : MORE; }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return canSupportCenter(level, pos.below(), Direction.UP); }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos, BlockState other, RandomSource random) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, otherPos, other, random);
    }

    static Item mug(boolean full) { return full ? ModItems.HOT_COCOA_MUG.get() : ModItems.EMPTY_MUG.get(); }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) { return List.of(new ItemStack(mug(state.getValue(FULL)), state.getValue(MUGS))); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack one = new ItemStack(mug(state.getValue(FULL)));
        if (!player.addItem(one)) player.drop(one, false, Prediction.SERVER_ONLY);
        int left = state.getValue(MUGS) - 1;
        if (left == 0) level.removeBlock(pos, false);
        else level.setBlockAndUpdate(pos, state.setValue(MUGS, left));
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    /** Puts a mug from this hand on top of what was clicked, or next to the ones that stand there. */
    static boolean putDown(Level level, BlockPos clicked, Direction face, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean full = held.is(ModItems.HOT_COCOA_MUG);
        if (!full && !held.is(ModItems.EMPTY_MUG)) return false;
        Block mugs = SweetBlocks.COCOA_MUGS.get();
        BlockState there = level.getBlockState(clicked), next;
        BlockPos at = clicked;
        if (there.is(mugs)) {
            if (there.getValue(FULL) != full || there.getValue(MUGS) == 4) return false;
            next = there.cycle(MUGS);
        } else {
            at = clicked.relative(face);
            next = mugs.defaultBlockState().setValue(FULL, full);
            if (face != Direction.UP || !level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty() || !next.canSurvive(level, at)) return false;
        }
        if (!player.mayUseItemAt(at, face, held)) return false;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(at, next);
            level.playSound(null, at, SoundEvents.DECORATED_POT.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.6F, 1.3F);
            held.consume(1, player);
        }
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FULL) && random.nextInt(5) == 0) level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.45, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.01, 0);
    }
}

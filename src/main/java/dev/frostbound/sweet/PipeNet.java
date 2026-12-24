package dev.frostbound.sweet;

import dev.frostbound.core.ServerTasks;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** All pipes, joints, valves and pumps that hang together. A net is never stored: it is whatever can be reached from one of its blocks. */
public final class PipeNet {
    /** Larger works are filled piece by piece: whoever pours again further along fills the rest. */
    static final int LARGEST = 512;
    private static final int BLOCKS_A_TICK = 2;

    /** Can a pipe grow an arm toward this? */
    public static boolean joins(BlockState state) {
        return state.getBlock() instanceof GlassPipeBlock || state.getBlock() instanceof CopperFittingBlock;
    }

    public static PipeContents contents(BlockState state) {
        return state.hasProperty(GlassPipeBlock.CONTENTS) ? state.getValue(GlassPipeBlock.CONTENTS) : PipeContents.EMPTY;
    }

    /** What the pipes around this fitting carry, or EMPTY. Looks through other fittings. */
    static PipeContents near(BlockGetter level, BlockPos start) {
        for (BlockPos pos : reach(level, start, 24).keySet()) {
            PipeContents contents = contents(level.getBlockState(pos));
            if (contents != PipeContents.EMPTY) return contents;
        }
        return PipeContents.EMPTY;
    }

    /** Every block of the net with its distance from the start. */
    static Map<BlockPos, Integer> reach(BlockGetter level, BlockPos start, int most) {
        Map<BlockPos, Integer> steps = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        steps.put(start.immutable(), 0);
        open.add(start.immutable());
        while (!open.isEmpty() && steps.size() < most) {
            BlockPos at = open.remove();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (!steps.containsKey(next) && (!(level instanceof Level world) || world.isLoaded(next)) && joins(level.getBlockState(next))) {
                    steps.put(next, steps.get(at) + 1);
                    open.add(next);
                }
            }
        }
        return steps;
    }

    /** The liquid runs along the pipes, two blocks a tick, so everybody can watch it come. */
    public static void fill(Level level, BlockPos start, PipeContents contents) {
        TreeMap<Integer, List<BlockPos>> waves = new TreeMap<>();
        reach(level, start, LARGEST).forEach((pos, step) -> waves.computeIfAbsent(step / BLOCKS_A_TICK, k -> new ArrayList<>()).add(pos));
        waves.forEach((tick, wave) -> ServerTasks.schedule(tick + 1, () -> {
            for (BlockPos pos : wave) {
                if (!level.isLoaded(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.hasProperty(GlassPipeBlock.CONTENTS)) level.setBlock(pos, state.setValue(GlassPipeBlock.CONTENTS, contents), 2);
            }
        }));
    }

    /** A full bucket poured into a pipe fills the net. Null if the thing in the hand is something else. */
    static @Nullable InteractionResult pour(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(stack.getItem() instanceof BucketItem bucket) || !player.mayBuild()) return null;
        PipeContents contents = PipeContents.of(bucket.getContent().defaultFluidState());
        if (contents == PipeContents.EMPTY) return null;
        if (!level.isClientSide()) {
            fill(level, pos, contents);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    private PipeNet() {}
}

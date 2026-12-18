package dev.frostbound.fair;

import dev.frostbound.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

final class GalleryBellBlockEntity extends BlockEntity {
    private static final int DURATION = 30 * 20;
    private final List<BlockPos> targets = new ArrayList<>();
    private @Nullable UUID starter;
    private boolean powered;
    private long end;
    private long nextPop;
    private int score;

    GalleryBellBlockEntity(BlockPos pos, BlockState state) {
        super(HolidayFair.BELL_ENTITY.get(), pos, state);
    }

    void power(ServerLevel level, boolean signal) {
        if (signal == powered) return;
        powered = signal;
        setChanged();
        if (signal) start(level, level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 16, false));
    }

    void start(ServerLevel level, @Nullable Player player) {
        if (end != 0) {
            if (player != null) player.sendOverlayMessage(Component.translatable("fair.frostbound.round_busy"));
            return;
        }
        starter = player == null ? null : player.getUUID();
        score = 0;
        nextPop = 0;
        end = level.getGameTime() + DURATION;
        ring(level);
        showScore(level);
        setChanged();
    }

    private void findTargets(ServerLevel level) {
        Direction front = getBlockState().getValue(FairBlock.FACING);
        Direction side = front.getClockWise();
        BlockPos near = worldPosition.relative(front).relative(side, -8).below(4);
        BlockPos far = worldPosition.relative(front, 16).relative(side, 8).above(4);
        for (BlockPos pos : BlockPos.betweenClosed(near, far)) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(HolidayFair.SNOWBALL_TARGET.get())) {
                targets.add(pos.immutable());
            }
        }
    }

    void tick(ServerLevel level) {
        if (end == 0) return;
        long now = level.getGameTime();
        if (nextPop == 0) findTargets(level);
        if (now >= end) {
            finish(level);
            return;
        }
        if ((end - now) % 20 == 0) showScore(level);
        if (now < nextPop) return;
        var random = level.getRandom();
        nextPop = now + 9 + random.nextInt(10);
        if (targets.isEmpty()) return;
        int start = random.nextInt(targets.size());
        for (int i = 0; i < targets.size(); i++) {
            BlockPos pos = targets.get((start + i) % targets.size());
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof SnowballTargetBlock.Target target
                    && target.raise(level, worldPosition, end, 30 + random.nextInt(21))) break;
        }
    }

    void hit(ServerLevel level, long roundEnd) {
        if (end != roundEnd || level.getGameTime() >= end) return;
        score++;
        setChanged();
        showScore(level);
    }

    private void showScore(ServerLevel level) {
        Player player = starter == null ? null : level.getPlayerByUUID(starter);
        if (player != null) {
            long seconds = Math.max(0, (end - level.getGameTime() + 19) / 20);
            player.sendOverlayMessage(Component.translatable("fair.frostbound.score", score, seconds));
        }
    }

    private void ring(ServerLevel level) {
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1, 1);
    }

    private void finish(ServerLevel level) {
        lowerTargets(level);
        showScore(level);
        end = 0;
        starter = null;
        setChanged();
        ring(level);
        int tokens = score >= 15 ? 4 : score >= 10 ? 3 : score >= 6 ? 2 : score >= 3 ? 1 : 0;
        if (tokens > 0) {
            Block.popResourceFromFace(level, worldPosition, Direction.UP, new ItemStack(ModItems.FESTIVE_FAIR_TOKEN.get(), tokens));
        }
        if (score >= 15) {
            var trophy = level.getRandom().nextBoolean() ? HolidayFair.REINDEER_PLUSHIE : HolidayFair.SNOWMAN_PLUSHIE;
            Block.popResourceFromFace(level, worldPosition, Direction.UP, new ItemStack(trophy.get()));
        }
    }

    private void lowerTargets(ServerLevel level) {
        for (BlockPos pos : targets) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof SnowballTargetBlock.Target target) {
                target.lowerFor(level, worldPosition);
            }
        }
        targets.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) lowerTargets(server);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("powered", powered);
        if (end == 0) return;
        output.putLong("end", end);
        output.putInt("score", score);
        output.storeNullable("starter", UUIDUtil.CODEC, starter);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        powered = input.getBooleanOr("powered", false);
        end = input.getLongOr("end", 0);
        score = input.getIntOr("score", 0);
        starter = input.read("starter", UUIDUtil.CODEC).orElse(null);
        nextPop = 0;
        targets.clear();
    }
}

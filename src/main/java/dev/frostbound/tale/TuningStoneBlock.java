package dev.frostbound.tale;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** The stone in the middle of the spiral. Whoever steps on it is played six notes on whatever pipes and crystals stand around, never the same six. */
public class TuningStoneBlock extends Block {
    private static final int NOTES = 6, BEAT = 5, REST = 60, AROUND = 18, UP = 20;
    /** 0 waits; 1 to 6 is the note that comes next; 7 rests until it can be played again. */
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, NOTES + 1);

    public TuningStoneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STEP, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEP);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel && entity instanceof Player && state.getValue(STEP) == 0) {
            level.setBlockAndUpdate(pos, state.setValue(STEP, 1));
            level.scheduleTick(pos, this, 1);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int step = state.getValue(STEP);
        if (step == 0) return;
        if (step > NOTES) {
            level.setBlockAndUpdate(pos, state.setValue(STEP, 0));
            return;
        }
        play(level, pos, random);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + random.nextDouble(), pos.getY() + 1.2, pos.getZ() + random.nextDouble(), 0, step / 7.0, 0, 0, 1);
        level.setBlockAndUpdate(pos, state.setValue(STEP, step + 1));
        level.scheduleTick(pos, this, step == NOTES ? REST : BEAT);
    }

    private static void play(ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> pipes = new ArrayList<>(), chimes = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-AROUND, -2, -AROUND), pos.offset(AROUND, UP, AROUND))) {
            if (!TaleEvents.mayHold(level, p, s -> s.getBlock() instanceof OrganPipeBlock || s.getBlock() instanceof NoteChimeBlock)) continue;
            Block block = level.getBlockState(p).getBlock();
            if (block instanceof NoteChimeBlock) chimes.add(p.immutable());
            else if (block instanceof OrganPipeBlock && !(level.getBlockState(p.above()).getBlock() instanceof OrganPipeBlock)) pipes.add(p.immutable());
        }
        if (!pipes.isEmpty()) OrganPipeBlock.play(level, pipes.get(random.nextInt(pipes.size())), 1.6F);
        if (!chimes.isEmpty() && (pipes.isEmpty() || random.nextBoolean())) {
            BlockPos p = chimes.get(random.nextInt(chimes.size()));
            ((NoteChimeBlock) level.getBlockState(p).getBlock()).ring(level, p, 1.6F);
        }
    }
}

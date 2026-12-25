package dev.frostbound.cotton;

import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A small Old Dizzy for the home. Three spoons of sugar go in, a dye if one wants a certain color, then it spins, and a block of cotton candy comes out. Whoever holds a sheet of paper into it gets a cone.
 * Hoppers can fill it from above and empty it from below, as they do with a composter.
 */
public class SugarSpinnerBlock extends Block implements WorldlyContainerHolder {
    /** Spoons of sugar in it, then turning, then done. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
    public static final EnumProperty<Flavor> FLAVOR = EnumProperty.create("flavor", Flavor.class);
    public static final int TURNS = 3, DONE = 4;
    private static final int SPIN = 70;
    private static final VoxelShape SHAPE = Shapes.or(box(5, 0, 5, 11, 4, 11), box(3, 0, 3, 13, 2, 13), box(1, 4, 1, 15, 6, 15), box(1, 6, 1, 3, 13, 15), box(13, 6, 1, 15, 13, 15), box(3, 6, 1, 13, 13, 3), box(3, 6, 13, 13, 13, 15));

    public SugarSpinnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0).setValue(FLAVOR, Flavor.PINK));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(STAGE, FLAVOR); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    private static @Nullable Flavor dye(ItemStack stack) {
        return stack.is(Items.DYE.pick(DyeColor.PINK)) || stack.is(Items.SWEET_BERRIES) ? Flavor.PINK : stack.is(Items.DYE.pick(DyeColor.PURPLE)) || stack.is(Items.DYE.pick(DyeColor.MAGENTA)) ? Flavor.LILAC : stack.is(Items.DYE.pick(DyeColor.YELLOW)) ? Flavor.LEMON : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        if (stage < TURNS && held.is(Items.SUGAR)) {
            if (level instanceof ServerLevel server) {
                spoon(server, state, pos);
                held.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        Flavor color = dye(held);
        if (stage < TURNS && color != null && (stage == 0 || state.getValue(FLAVOR) != color)) {
            if (stage == 0) return InteractionResult.CONSUME;                                                                        // there is nothing in it yet that could take a color
            if (level instanceof ServerLevel server) {
                server.setBlockAndUpdate(pos, state.setValue(FLAVOR, color));
                server.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8F, 1.1F);
                held.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (stage == DONE) {
            if (level instanceof ServerLevel server) {
                boolean paper = held.is(Items.PAPER);
                ItemStack made = paper ? new ItemStack(Cotton.CONES.get(state.getValue(FLAVOR)).get()) : new ItemStack(Cotton.CANDY.get(state.getValue(FLAVOR)).get());
                if (paper) held.consume(1, player);
                if (!player.addItem(made)) player.drop(made, false, Prediction.SERVER_ONLY);
                clear(server, state, pos);
                if (player instanceof ServerPlayer one) Advances.grant(List.of(one), "sugar_spinner");
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(held, state, level, pos, player, hand, hit);
    }

    private void spoon(ServerLevel level, BlockState state, BlockPos pos) {
        int stage = state.getValue(STAGE) + 1;
        if (stage == 1) state = state.setValue(FLAVOR, Flavor.any(level.getRandom()));                                                  // unless somebody says which
        level.setBlockAndUpdate(pos, state.setValue(STAGE, stage));
        level.playSound(null, pos, CitadelSounds.vanilla("block.sand.place"), SoundSource.BLOCKS, 0.7F, 1.5F + stage * 0.1F);
        if (stage < TURNS) return;
        level.scheduleTick(pos, this, SPIN);
        level.playSound(null, pos, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.12F, 1.9F);
    }

    private static void clear(LevelAccessor level, BlockState state, BlockPos pos) {
        level.setBlock(pos, state.setValue(STAGE, 0), 3);
        level.playSound(null, pos, CitadelSounds.vanilla("block.wool.break"), SoundSource.BLOCKS, 0.8F, 1.4F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != TURNS) return;
        level.setBlockAndUpdate(pos, state.setValue(STAGE, DONE));
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, 1.6F);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (state.getValue(STAGE) == TURNS && !old.is(this)) level.scheduleTick(pos, this, SPIN);                                              // wherever a command or a builder has put a running one
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != TURNS) return;
        DustParticleOptions thread = new DustParticleOptions(state.getValue(FLAVOR).rgb, 0.6F);
        double turn = level.getGameTime() * 0.55;
        for (int k = 0; k < 5; k++) {
            double a = turn + k * Math.TAU / 5;
            level.addParticle(thread, pos.getX() + 0.5 + Math.cos(a) * 0.36, pos.getY() + 0.8 + random.nextDouble() * 0.12, pos.getZ() + 0.5 + Math.sin(a) * 0.36, 0, 0, 0);
        }
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) { return state.getValue(STAGE) * 3; }

    // ------------------------------------------------------------------------- for hoppers
    @Override
    public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        return new Drum(state, level, pos);
    }

    private final class Drum extends SimpleContainer implements WorldlyContainer {
        private final BlockState state;
        private final LevelAccessor level;
        private final BlockPos pos;
        private final boolean done;
        private boolean used;

        Drum(BlockState state, LevelAccessor level, BlockPos pos) {
            super(state.getValue(STAGE) == DONE ? new ItemStack(Cotton.CANDY.get(state.getValue(FLAVOR)).get()) : ItemStack.EMPTY);
            this.state = state;
            this.level = level;
            this.pos = pos;
            done = state.getValue(STAGE) == DONE;
        }

        @Override public int getMaxStackSize() { return 1; }
        @Override public int[] getSlotsForFace(Direction side) { return side == (done ? Direction.DOWN : Direction.UP) ? new int[] {0} : new int[0]; }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return !used && !done && side == Direction.UP && state.getValue(STAGE) < TURNS && stack.is(Items.SUGAR); }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return !used && done && side == Direction.DOWN; }

        @Override
        public void setChanged() {
            if (used) return;
            if (done) {
                used = true;
                clear(level, state, pos);
            } else if (getItem(0).is(Items.SUGAR) && level instanceof ServerLevel server) {
                used = true;
                spoon(server, state, pos);
                removeItemNoUpdate(0);
            }
        }
    }
}

package dev.frostbound.works;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A length of ice that shot out of something and stopped. It points along {@code facing} and may lean one step sideways for every two forward. A whole lance is
 * three of them, two blocks apart along its way: the picture of each reaches half way to the next.
 */
public class FrostLanceBlock extends Block {
    public enum Part implements StringRepresentable {
        BASE("base", 14), MIDDLE("middle", 10), TIP("tip", 6);

        private final String id;
        final int thick;

        Part(String id, int thick) {
            this.id = id;
            this.thick = thick;
        }

        @Override public String getSerializedName() { return id; }
    }

    public enum Lean implements StringRepresentable {
        NONE(null), DOWN(Direction.DOWN), UP(Direction.UP), NORTH(Direction.NORTH), SOUTH(Direction.SOUTH), WEST(Direction.WEST), EAST(Direction.EAST);

        final @Nullable Direction side;

        Lean(@Nullable Direction side) { this.side = side; }

        static Lean of(@Nullable Direction side) { return side == null ? NONE : values()[side.ordinal() + 1]; }

        @Override public String getSerializedName() { return side == null ? "none" : side.getSerializedName(); }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Lean> LEAN = EnumProperty.create("lean", Lean.class);

    public FrostLanceBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(PART, Part.TIP).setValue(LEAN, Lean.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, PART, LEAN); }

    /** Set on the end of another one it goes on where that one stops, the way that one leans, and a size smaller. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState behind = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        if (behind.is(this)) return defaultBlockState().setValue(FACING, behind.getValue(FACING)).setValue(LEAN, behind.getValue(LEAN)).setValue(PART, behind.getValue(PART) == Part.BASE ? Part.MIDDLE : Part.TIP);
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** A bare hand bends it another way; sneaking makes it thicker, and thin again after that. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            BlockState next = player.isSecondaryUseActive() ? state.cycle(PART) : state.cycle(LEAN);
            while (next.getValue(LEAN).side != null && next.getValue(LEAN).side.getAxis() == next.getValue(FACING).getAxis()) next = next.cycle(LEAN);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.GLASS.hitSound().orElseThrow().value(), SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double a = 8 - state.getValue(PART).thick / 2.0, b = 16 - a;
        return switch (state.getValue(FACING).getAxis()) {
            case X -> Block.box(0, a, a, 16, b, b);
            case Y -> Block.box(a, 0, a, b, 16, b);
            case Z -> Block.box(a, a, 0, b, b, 16);
        };
    }

    /** As bad an idea as on dripstone. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (state.getValue(FACING) == Direction.UP && state.getValue(PART) == Part.TIP) entity.causeFallDamage(fallDistance + 2.5, 2, level.damageSources().stalagmite());
        else super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction lean = state.getValue(LEAN).side;
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(LEAN, Lean.of(lean == null ? null : rotation.rotate(lean)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction lean = state.getValue(LEAN).side;
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(LEAN, Lean.of(lean == null ? null : mirror.mirror(lean)));
    }
}

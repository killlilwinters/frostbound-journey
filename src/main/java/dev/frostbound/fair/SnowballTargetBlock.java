package dev.frostbound.fair;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

final class SnowballTargetBlock extends FairBlock implements EntityBlock {
    static final BooleanProperty RAISED = BooleanProperty.create("raised");
    private static final Map<Direction, VoxelShape> UP = Shapes.rotateHorizontal(box(1, 0, 6, 15, 16, 10));

    SnowballTargetBlock(Properties properties) {
        super(properties, box(1, 0, 1, 15, 4, 15));
        registerDefaultState(defaultBlockState().setValue(RAISED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RAISED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(RAISED) ? UP.get(state.getValue(FACING)) : super.getShape(state, level, pos, context);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Target(pos, state);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel server && projectile instanceof Snowball && state.getValue(RAISED)
                && level.getBlockEntity(hit.getBlockPos()) instanceof Target target) {
            target.hit(server);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(RAISED) && level.getBlockEntity(pos) instanceof Target target) target.expire(level);
    }

    /** No idle ticker. A scheduled tick folds the target even if its bell unloads. */
    static final class Target extends BlockEntity {
        private @Nullable BlockPos bell;
        private long roundEnd;
        private long expires;

        Target(BlockPos pos, BlockState state) {
            super(HolidayFair.TARGET_ENTITY.get(), pos, state);
        }

        boolean raise(ServerLevel level, BlockPos owner, long end, int duration) {
            if (getBlockState().getValue(RAISED)) return false;
            bell = owner;
            roundEnd = end;
            expires = Math.min(end, level.getGameTime() + duration);
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(RAISED, true));
            level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) (expires - level.getGameTime()));
            setChanged();
            return true;
        }

        void expire(ServerLevel level) {
            long left = expires - level.getGameTime();
            if (left <= 0) lower(level);
            else level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) left);
        }

        void hit(ServerLevel level) {
            if (bell != null && level.getGameTime() < expires && level.hasChunkAt(bell)
                    && level.getBlockEntity(bell) instanceof GalleryBellBlockEntity gallery) {
                gallery.hit(level, roundEnd);
                level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 1, 1.6F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
                        worldPosition.getZ() + 0.5, 12, 0.35, 0.3, 0.35, 0.04);
            }
            lower(level);
        }

        void lowerFor(ServerLevel level, BlockPos owner) {
            if (owner.equals(bell)) lower(level);
        }

        private void lower(ServerLevel level) {
            bell = null;
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(RAISED, false));
            setChanged();
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            if (bell == null) return;
            output.store("bell", BlockPos.CODEC, bell);
            output.putLong("round_end", roundEnd);
            output.putLong("expires", expires);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            bell = input.read("bell", BlockPos.CODEC).orElse(null);
            roundEnd = input.getLongOr("round_end", 0);
            expires = input.getLongOr("expires", 0);
        }
    }
}

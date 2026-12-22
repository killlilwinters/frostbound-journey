package dev.frostbound.entity.block;

import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.golem.FestiveSnowGolem;
import dev.frostbound.entity.golem.NutcrackerGolem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Carved Holiday Pumpkin. On two snow blocks it comes alive as a Festive Snow Golem. On an iron-golem frame nothing
 * happens until somebody winds it up with a Clockwork Heart: then it is a Nutcracker Golem.
 */
public class CarvedHolidayPumpkinBlock extends HorizontalDirectionalBlock {
    public CarvedHolidayPumpkinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (oldState.is(this) || !(level instanceof ServerLevel server)) return;
        if (!level.getBlockState(pos.below()).is(Blocks.SNOW_BLOCK) || !level.getBlockState(pos.below(2)).is(Blocks.SNOW_BLOCK)) return;
        FestiveSnowGolem golem = ModEntities.FESTIVE_SNOW_GOLEM.get().create(server, EntitySpawnReason.TRIGGERED);
        if (golem == null) return;
        bringToLife(server, golem, List.of(pos, pos.below(), pos.below(2)), pos.below(2), state.getValue(FACING));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(MobItems.CLOCKWORK_HEART.get())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        List<BlockPos> frame = nutcrackerFrame(level, pos);
        if (frame == null) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            NutcrackerGolem golem = ModEntities.NUTCRACKER_GOLEM.get().create(server, EntitySpawnReason.TRIGGERED);
            if (golem == null) return InteractionResult.FAIL;
            golem.setPlayerCreated(true);
            stack.consume(1, player);
            bringToLife(server, golem, frame, pos.below(2), state.getValue(FACING));
            golem.playSound(MobSounds.CLOCKWORK_WIND.get(), 1.5F, 0.9F);
            golem.salute();
        }
        return InteractionResult.SUCCESS;
    }

    /** The pumpkin, the four iron blocks of a golem's T, or null if the shape is wrong. */
    private static List<BlockPos> nutcrackerFrame(Level level, BlockPos head) {
        BlockPos chest = head.below();
        BlockPos legs = chest.below();
        if (!level.getBlockState(chest).is(Blocks.IRON_BLOCK) || !level.getBlockState(legs).is(Blocks.IRON_BLOCK)) return null;
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            BlockPos left = chest.relative(axis, -1);
            BlockPos right = chest.relative(axis, 1);
            if (level.getBlockState(left).is(Blocks.IRON_BLOCK) && level.getBlockState(right).is(Blocks.IRON_BLOCK)) {
                return new ArrayList<>(List.of(head, chest, left, right, legs));
            }
        }
        return null;
    }

    private static void bringToLife(ServerLevel level, Entity golem, List<BlockPos> body, BlockPos feet, Direction facing) {
        for (BlockPos pos : body) {
            level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        golem.snapTo(feet.getX() + 0.5, feet.getY() + 0.05, feet.getZ() + 0.5, facing.toYRot(), 0.0F);
        golem.setYHeadRot(facing.toYRot());
        golem.setYBodyRot(facing.toYRot());
        level.addFreshEntity(golem);
        level.sendParticles(ParticleTypes.SNOWFLAKE, golem.getX(), golem.getY(0.6), golem.getZ(), 50, 0.6, 0.8, 0.6, 0.1);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, golem.getX(), golem.getY(0.6), golem.getZ(), 16, 0.7, 0.9, 0.7, 0.1);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(5.0))) {
            CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
        }
        for (BlockPos pos : body) level.updateNeighborsAt(pos, Blocks.AIR);
    }
}

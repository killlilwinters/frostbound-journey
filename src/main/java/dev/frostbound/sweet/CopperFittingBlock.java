package dev.frostbound.sweet;

import dev.frostbound.entity.MobTags;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Copper housings between the glass: a plain joint, a valve with a tap on one side, a pump that drinks from whatever liquid it touches. */
public class CopperFittingBlock extends Block {
    public CopperFittingBlock(Properties properties) { super(properties); }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult poured = PipeNet.pour(stack, level, pos, player, hand);
        return poured != null ? poured : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Turn it for a bucket, a mug or a bottle of what is in the pipes. An empty hand lets the pressure out. */
    public static class Valve extends CopperFittingBlock {
        private static final int REST = 30;

        public Valve(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(DirectionalBlock.FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(DirectionalBlock.FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(DirectionalBlock.FACING, context.getNearestLookingDirection().getOpposite());
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack drawn = draw(stack, PipeNet.near(level, pos));
            if (drawn.isEmpty()) return super.useItemOn(stack, state, level, pos, player, hand, hit);
            return fill(stack, drawn, level, pos, player, hand);
        }

        private static InteractionResult fill(ItemStack stack, ItemStack drawn, Level level, BlockPos pos, Player player, InteractionHand hand) {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, drawn));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.9F, 0.85F);
            }
            return InteractionResult.SUCCESS;
        }

        private static ItemStack draw(ItemStack vessel, PipeContents contents) {
            if (vessel.is(Items.BUCKET) && contents.fluid() != null) return new ItemStack(BuiltInRegistries.ITEM.getValueOrThrow(contents.fluid().getBucket()));
            if (vessel.is(ModItems.EMPTY_MUG) && contents == PipeContents.CHOCOLATE) return new ItemStack(ModItems.HOT_COCOA_MUG.get());
            if (vessel.is(Items.GLASS_BOTTLE) && contents == PipeContents.RAINBOW_NECTAR) return new ItemStack(SweetItems.RAINBOW_NECTAR.get());
            return ItemStack.EMPTY;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            PipeContents contents = PipeNet.near(level, pos);
            if (contents == PipeContents.EMPTY) return InteractionResult.PASS;
            ItemStack other = player.getOffhandItem(), drawn = draw(other, contents);
            if (!drawn.isEmpty()) return fill(other, drawn, level, pos, player, InteractionHand.OFF_HAND);
            if (level instanceof ServerLevel server) {
                if (server.getBlockTicks().hasScheduledTick(pos, this)) return InteractionResult.CONSUME;
                server.scheduleTick(pos, this, REST);
                burst(server, pos, state.getValue(DirectionalBlock.FACING));
            }
            return InteractionResult.SUCCESS;
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

        /** Warm steam: friends thaw in it, everything made of ice is thrown back and loses its frost. */
        public static void burst(ServerLevel level, BlockPos pos, Direction out) {
            Vec3 mouth = Vec3.atCenterOf(pos).add(out.getUnitVec3().scale(0.7)), way = out.getUnitVec3();
            for (int i = 0; i < 14; i++) level.sendParticles(ModParticles.STEAM.get(), mouth.x + way.x * i * 0.25, mouth.y + way.y * i * 0.25, mouth.z + way.z * i * 0.25, 3, 0.12 + i * 0.03, 0.12 + i * 0.03, 0.12 + i * 0.03, 0.02);
            level.playSound(null, pos, ModSounds.STEAM_HISS.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
            AABB cloud = AABB.ofSize(mouth.add(way.scale(1.8)), 2.4 + Math.abs(way.x) * 2, 2.4 + Math.abs(way.y) * 2, 2.4 + Math.abs(way.z) * 2);
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, cloud)) {
                living.removeEffect(ModEffects.CHILLED);
                living.removeEffect(ModEffects.FLASH_FREEZE);
                living.setTicksFrozen(0);
                if (living instanceof Player player) WarmthManager.add(player, 25.0F);
                if (living.is(MobTags.FROST_LEGION)) {
                    living.knockback(1.4, -way.x, -way.z, level.damageSources().generic(), 0);
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
                    living.addEffect(new MobEffectInstance(ModEffects.THAW, 120, 0));
                }
            }
        }
    }

    /** Set it beside a source and the whole net fills by itself. */
    public static class Pump extends CopperFittingBlock {
        public Pump(Properties properties) { super(properties); }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            super.onPlace(state, level, pos, old, moved);
            drink(level, pos);
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
            super.neighborChanged(state, level, pos, block, orientation, moved);
            drink(level, pos);
        }

        private static void drink(Level level, BlockPos pos) {
            if (level.isClientSide()) return;
            PipeContents now = PipeNet.near(level, pos);
            for (Direction side : Direction.values()) {
                PipeContents found = PipeContents.of(level.getFluidState(pos.relative(side)));
                if (found == PipeContents.EMPTY || found == now && now != PipeContents.EMPTY) continue;
                PipeNet.fill(level, pos, found);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 0.6F);
                return;
            }
        }
    }
}

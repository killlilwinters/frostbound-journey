package dev.frostbound.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A low stepped pedestal with vigil candles. Within its light the blizzard is quiet and nothing hostile rises from the stones (HallowedGround). */
public class CandleShrineBlock extends Block {
    /** Where the wicks burn: x, y, z in sixteenths. The model in tools/assets/tale_assets_10_12.py has the same. */
    private static final int[][] WICKS = {{8, 18, 7}, {4, 14, 6}, {12, 15, 5}, {5, 12, 12}, {11, 13, 11}};
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(2, 4, 2, 14, 8, 14), Block.box(3, 8, 4, 13, 14, 13));

    /** The cold round the cathedral blew the candles out. Any flame lights them again. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CandleShrineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT) || !held.is(Items.FLINT_AND_STEEL) && !held.is(Items.FIRE_CHARGE) && !held.is(ItemTags.CANDLES) && !held.is(Items.TORCH)) return super.useItemOn(held, state, level, pos, player, hand, hit);
        level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL_IMMEDIATE);
        if (held.isDamageableItem()) held.hurtAndBreak(1, player, hand.asEquipmentSlot());
        else if (held.is(Items.FIRE_CHARGE)) held.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || random.nextInt(3) != 0) return;
        int[] w = WICKS[random.nextInt(WICKS.length)];
        level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, pos.getX() + w[0] / 16.0, pos.getY() + w[1] / 16.0, pos.getZ() + w[2] / 16.0, 0, 0, 0);
    }
}

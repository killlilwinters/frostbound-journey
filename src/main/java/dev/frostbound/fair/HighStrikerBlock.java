package dev.frostbound.fair;

import dev.frostbound.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The pad of a high striker. A blow sends a light up the column of redstone lamps behind it: how far depends on the weapon, on a full swing, on
 * jumping, and a little on luck. If it gets to the top, the bell above rings and the fair pays a token.
 */
final class HighStrikerBlock extends FairBlock {
    /** How many lamps the light still has to reach; zero while it falls or rests. */
    static final IntegerProperty STRENGTH = IntegerProperty.create("strength", 0, 15);
    private static final int TALLEST = 15, PAYS_FROM = 7, RISE = 2, HANG = 14;

    HighStrikerBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 10, 16));
        registerDefaultState(defaultBlockState().setValue(STRENGTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STRENGTH);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server) strike(state, server, pos, power(player, server.getRandom()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("fair.frostbound.striker"));
        return InteractionResult.SUCCESS;
    }

    private static double power(Player player, RandomSource random) {
        double weapon = Math.min(12, player.getAttributeValue(Attributes.ATTACK_DAMAGE)), charge = player.getAttackStrengthScale(0.5F);
        double blow = 0.33 + 0.045 * weapon + (player.fallDistance > 0 && !player.onGround() ? 0.15 : 0);
        return blow * (0.2 + 0.8 * charge * charge) * (0.8 + 0.3 * random.nextDouble());
    }

    /** {@code power} is the share of the column that the light climbs. */
    static void strike(BlockState state, ServerLevel level, BlockPos pos, double power) {
        int height = height(state, level, pos);
        if (state.getValue(STRENGTH) > 0 || height > 0 && lit(level, lamp(state, pos, 1))) return;
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.7F, 0.7F);
        int reach = Math.clamp(Math.round(power * height), Math.min(1, height), height);
        if (reach == 0) return;
        level.setBlock(pos, state.setValue(STRENGTH, reach), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), RISE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int reach = state.getValue(STRENGTH), height = height(state, level, pos), on = 0;
        while (on < height && lit(level, lamp(state, pos, on + 1))) on++;
        if (reach > on && on < height) {
            light(level, lamp(state, pos, on + 1), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundSource.BLOCKS, 0.9F, 0.6F + 1.2F * on / height);
            level.scheduleTick(pos, this, RISE);
        } else if (reach > 0) {
            if (on == height) win(state, level, pos, height);
            else level.playSound(null, pos, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 0.7F, 0.8F);
            level.setBlock(pos, state.setValue(STRENGTH, 0), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, HANG);
        } else if (on > 0) {
            light(level, lamp(state, pos, on), false);
            level.scheduleTick(pos, this, 1);
        }
    }

    private static void win(BlockState state, ServerLevel level, BlockPos pos, int height) {
        BlockPos top = lamp(state, pos, height);
        for (int i = 1; i <= 3; i++) {
            BlockPos above = top.above(i);
            if (level.getBlockState(above).getBlock() instanceof BellBlock bell) bell.attemptToRing(level, above, state.getValue(FACING));
        }
        level.sendParticles(ParticleTypes.FIREWORK, top.getX() + 0.5, top.getY() + 1.5, top.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.12);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.3F);
        if (height >= PAYS_FROM) Block.popResourceFromFace(level, pos, state.getValue(FACING), new ItemStack(ModItems.FESTIVE_FAIR_TOKEN.get()));
    }

    /** The nth lamp of the column, which stands behind the pad and begins one block up. */
    private static BlockPos lamp(BlockState state, BlockPos pos, int n) {
        return pos.relative(state.getValue(FACING).getOpposite()).above(n);
    }

    private static int height(BlockState state, ServerLevel level, BlockPos pos) {
        int n = 0;
        while (n < TALLEST && level.getBlockState(lamp(state, pos, n + 1)).is(Blocks.REDSTONE_LAMP)) n++;
        return n;
    }

    private static boolean lit(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getValue(BlockStateProperties.LIT);
    }

    /** Only shown, never powered: no neighbour hears of it, so the lamp does not switch itself off again. */
    private static void light(ServerLevel level, BlockPos pos, boolean on) {
        BlockState lamp = level.getBlockState(pos);
        if (lamp.is(Blocks.REDSTONE_LAMP)) level.setBlock(pos, lamp.setValue(BlockStateProperties.LIT, on), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        for (int n = height(state, level, pos); n > 0; n--) light(level, lamp(state, pos, n), false);
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}

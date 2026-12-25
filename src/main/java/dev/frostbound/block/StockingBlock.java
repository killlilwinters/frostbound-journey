package dev.frostbound.block;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModTags;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/** Hang it near a fire and go to bed in the same house. Not every night, but on some mornings it is not empty. */
public final class StockingBlock extends WallDecorBlock {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final ResourceKey<LootTable> CONTENTS = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/stocking"));
    private static final int HOUSE = 10, HEARTH = 5;
    private static final float LUCK = 0.4F;

    public StockingBlock(Properties properties, double x0, double y0, double x1, double y1, double out) {
        super(properties, x0, y0, x1, y1, out);
        registerDefaultState(defaultBlockState().setValue(FILLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FILLED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FILLED)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(FILLED, false), UPDATE_ALL);
            LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            for (ItemStack stack : server.getServer().reloadableRegistries().getLootTable(CONTENTS).getRandomItems(params)) popResourceFromFace(level, pos, state.getValue(FACING), stack);
            if (player instanceof ServerPlayer owner) Advances.grant(List.of(owner), "hung_with_care");
            level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 0.9F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        return InteractionResult.SUCCESS;
    }

    // ---------------------------------------------------------------------------------------------------- the night
    public static void install(IEventBus gameBus) {
        gameBus.addListener((SleepFinishedTimeEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level) for (ServerPlayer player : level.players()) if (player.isSleeping() && level.getRandom().nextFloat() < LUCK) visit(level, player, player.blockPosition());
        });
    }

    /** Somebody has come down the chimney. One stocking for everybody who slept, and those who were asleep hear bells a long way off. */
    public static boolean visit(ServerLevel level, ServerPlayer player, BlockPos bed) {
        List<BlockPos> hung = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(bed.offset(-HOUSE, -5, -HOUSE), bed.offset(HOUSE, 5, HOUSE))) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof StockingBlock && !state.getValue(FILLED) && warm(level, p)) hung.add(p.immutable());
        }
        if (hung.isEmpty()) return false;
        Collections.shuffle(hung, new java.util.Random(level.getRandom().nextLong()));
        BlockPos one = hung.getFirst();
        level.setBlock(one, level.getBlockState(one).setValue(FILLED, true), UPDATE_ALL);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(dev.frostbound.entity.MobSounds.SLEIGH_BELLS, SoundSource.AMBIENT, bed.getX(), bed.getY() + 14, bed.getZ() + 10, 1.6F, 1.0F, level.getRandom().nextLong()));
        return true;
    }

    /** A fire that burns, a stove that is lit, anything that keeps a room warm. */
    private static boolean warm(LevelReader level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-HEARTH, -4, -HEARTH), pos.offset(HEARTH, 2, HEARTH))) {
            BlockState state = level.getBlockState(p);
            if (state.is(ModTags.Blocks.WARMTH_SOURCES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true)) return true;
        }
        return false;
    }
}

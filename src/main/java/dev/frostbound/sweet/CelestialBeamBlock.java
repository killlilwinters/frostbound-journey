package dev.frostbound.sweet;

import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.survival.WarmthManager;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The foot of the light in a Solstice Glade. While the winter is cursed it is thin and flickers; once the heavens are open again it blazes, and whoever stands anywhere in the glade is
 * healed, lucky and warm through and through.
 */
public class CelestialBeamBlock extends Block implements EntityBlock {
    /** How far from the middle the grace of the glade reaches. */
    public static final int GRACE = 24;
    /** What a client does with every beam in sight, each tick. */
    public static Consumer<BlockEntity> sparkle = beam -> {};

    public CelestialBeamBlock(Properties properties) { super(properties); }

    static void tick(Level level, BlockPos pos, BlockState state, BlockEntity beam) {
        if (level.isClientSide()) sparkle.accept(beam);
        else if (level.getGameTime() % 40 == 0) bless((ServerLevel) level, pos);
    }

    static void bless(ServerLevel level, BlockPos pos) {
        if (!FrostboundWorldData.get(level.getServer()).isSantaRescued()) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || Math.abs(player.getY() - pos.getY()) > 24 || Math.hypot(player.getX() - pos.getX() - 0.5, player.getZ() - pos.getZ() - 0.5) > GRACE) continue;
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 110, 0, true, false, true));
            WarmthManager.set(player, 100);
        }
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweetModule.BeamEntity(pos, state); }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == SweetModule.BEAM.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) CelestialBeamBlock::tick : null;
    }
}

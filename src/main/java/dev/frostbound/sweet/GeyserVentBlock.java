package dev.frostbound.sweet;

import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A mouth of the hot springs. It rumbles for a second and a half, then throws steam, and whoever stands in it, high into the air.
 * When it goes off follows from the clock and its place alone: neighbours take turns, and server and client agree without a word.
 */
public class GeyserVentBlock extends Block implements EntityBlock {
    static final int PERIOD = 260, RUMBLE = 30, BLAST = 46, HIGH = 23;
    /** Leaves the ground fast enough for 20 to 25 blocks, with the drag of the air counted in. */
    private static final double LIFT = 2.15;

    public GeyserVentBlock(Properties properties) { super(properties); }

    /** Ticks since the last eruption began to rumble. Vents that stand close together form a slow wave. */
    static int phase(Level level, BlockPos pos) {
        return (int) Math.floorMod(level.getGameTime() + Math.floorDiv(pos.getX(), 5) * 37L + Math.floorDiv(pos.getZ(), 5) * 61L, (long) PERIOD);
    }

    /** Is the way up free? Under a roof it only hisses, so nobody is ever pressed into a ceiling. */
    private static int column(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 1; i <= HIGH; i++) if (level.getBlockState(at.setWithOffset(pos, 0, i, 0)).isCollisionShapeFullBlock(level, at)) return i - 1;
        return HIGH;
    }

    static void tick(Level level, BlockPos pos, BlockState state, BlockEntity vent) {
        int phase = phase(level, pos);
        if (phase >= RUMBLE + BLAST) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 1, z = pos.getZ() + 0.5;
        if (level.isClientSide()) {
            var random = level.getRandom();
            if (phase == 0) level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1.6F, 0.4F, false);
            if (phase < RUMBLE) {
                if (phase % 3 == 0) level.addParticle(ModParticles.STEAM.get(), x + random.nextGaussian() * 0.15, y, z + random.nextGaussian() * 0.15, 0, 0.05 + phase * 0.003, 0);
                return;
            }
            if (phase == RUMBLE) level.playLocalSound(pos, ModSounds.STEAM_HISS.get(), SoundSource.BLOCKS, 3.0F, 0.45F, false);
            int high = column(level, pos);
            double full = Math.min(1, (phase - RUMBLE) / 8.0) * (phase > RUMBLE + BLAST - 12 ? 0.5 : 1);
            for (int i = 0; i < 9; i++) {
                double up = Math.pow(random.nextDouble(), 0.8) * high * full, wide = 0.10 + up * 0.030;
                level.addAlwaysVisibleParticle(ModParticles.STEAM.get(), true, x + random.nextGaussian() * wide, y + up, z + random.nextGaussian() * wide, 0, 0.12 + 0.10 * random.nextDouble(), 0);
            }
            return;
        }
        if (phase < RUMBLE || phase > RUMBLE + BLAST - 10) return;
        int high = column(level, pos);
        if (high < 3) return;
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos.above()).inflate(0.1, 0.6, 0.1), e -> !(e instanceof FallingBlockEntity) && e.isPushable())) {
            double lift = high >= HIGH ? LIFT : Math.sqrt(Math.max(0, high - 2) * 0.17);       // not into the ceiling
            Vec3 now = entity.getDeltaMovement();
            entity.setDeltaMovement(now.x * 0.4, lift, now.z * 0.4);
            entity.syncVelocity = true;
            entity.resetFallDistance();
            if (entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 3 + 40, 0, false, false, true));
        }
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweetModule.VentEntity(pos, state); }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == SweetModule.VENT.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) GeyserVentBlock::tick : null;
    }
}

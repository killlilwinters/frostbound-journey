package dev.frostbound.keeper;

import dev.frostbound.citadel.CitadelSounds;
import dev.frostbound.effect.ChilledEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * One of the two hearts of ice that hold the chains. A pickaxe gets through it, slowly, and it does not keep still meanwhile: every few seconds it breathes in, and then
 * throws everybody back who stands too near. The belfry has open arches on all sides.
 */
public class SpireAnchorBlock extends BaseEntityBlock {
    static final int REST = 110, BREATH = 34;
    private static final double REACH = 6.5;

    public SpireAnchorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Heart(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, KeeperBlocks.ANCHOR.get(), (l, pos, s, heart) -> heart.beat((ServerLevel) l, pos));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        Seal.release(level, pos);
    }

    public static class Heart extends BlockEntity {
        private int timer;

        public Heart(BlockPos pos, BlockState state) {
            super(KeeperBlocks.ANCHOR.get(), pos, state);
        }

        void beat(ServerLevel level, BlockPos pos) {
            Vec3 c = Vec3.atCenterOf(pos);
            if (level.getGameTime() % 40 == 0) level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.6F, 0.6F);
            if (timer == 0) {
                if (level.getGameTime() % 10 != 0 || close(level, c).isEmpty()) return;
                timer = REST;
            }
            timer--;
            if (timer == BREATH) level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 1.7F);
            if (timer < BREATH && timer > 0) {                                                              // it draws the air in: time to hold on to something
                for (int i = 0; i < 4; i++) {
                    Vec3 way = new Vec3(level.getRandom().nextGaussian(), level.getRandom().nextGaussian() * 0.5, level.getRandom().nextGaussian()).normalize();
                    Vec3 from = c.add(way.scale(1.0 + timer * 0.12));
                    level.sendParticles(ParticleTypes.SNOWFLAKE, from.x, from.y, from.z, 0, -way.x, -way.y, -way.z, 0.16);
                }
            }
            if (timer == 0) blast(level, c);
        }

        private static java.util.List<Player> close(ServerLevel level, Vec3 c) {
            return level.getEntitiesOfClass(Player.class, net.minecraft.world.phys.AABB.ofSize(c, REACH * 2, 6, REACH * 2), p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && p.position().subtract(c).horizontalDistance() <= REACH);
        }

        private static void blast(ServerLevel level, Vec3 c) {
            level.playSound(null, BlockPos.containing(c), CitadelSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 1.6F, 0.6F);
            level.playSound(null, BlockPos.containing(c), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.BLOCKS, 1.6F, 0.7F);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24;
                level.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y - 0.4, c.z, 0, Math.cos(a), 0.05, Math.sin(a), 0.55);
            }
            for (Player p : close(level, c)) {
                boolean braced = p.isBlocking() || p.isCrouching();
                Vec3 away = p.position().subtract(c).multiply(1, 0, 1);
                away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
                p.push(away.x * (braced ? 0.35 : 1.15), braced ? 0.05 : 0.32, away.z * (braced ? 0.35 : 1.15));
                p.syncVelocity = true;
                p.hurtServer(level, level.damageSources().freeze(), braced ? 1 : 4);
                ChilledEffect.apply(p, braced ? 3 : 7, 0, null);
            }
        }
    }
}

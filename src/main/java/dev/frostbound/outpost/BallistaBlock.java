package dev.frostbound.outpost;

import dev.frostbound.config.FrostboundConfig;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The foot is this block and stays as it was put down. The bow is a {@link BallistaEntity} and turns: after whoever it is shooting at, or to where the player who fires it looks.
 * Those on the ship need one of the crew to shoot them, see {@link BallistaCrewGoal}.
 */
final class BallistaBlock extends FixtureBlock implements EntityBlock {
    /** From here on a line leaves the block of the ballista itself, whichever way it goes. */
    private static final double OUT = 0.9;

    BallistaBlock(Properties p) { super(p); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BallistaEntity(pos, state); }

    @SuppressWarnings("unchecked")
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != OutpostModule.BALLISTA_ENTITY.get()) return null;
        BlockEntityTicker<BallistaEntity> ticker = level.isClientSide() ? BallistaEntity::turn : BallistaEntity::follow;
        return (BlockEntityTicker<T>)ticker;
    }

    // ------------------------------------------------------------------------- shooting
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int phase = state.getValue(PHASE);
        if (phase == 3 || !(level.getBlockEntity(pos) instanceof BallistaEntity ballista)) return;
        if (phase == 2) {
            change(level, pos, state, 0, 10);
            return;
        }
        ServerPlayer target = ballista.deserted() ? null : target(level, ballista, ballista.foes());
        ballista.follow(target);
        if (target == null) change(level, pos, state, 0, 20);
        else if (phase == 0) {
            level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 3, 0.55F);
            Vec3 muzzle = ballista.pivot(), eye = target.getEyePosition(), direction = eye.subtract(muzzle).normalize();
            for (double i = BallistaEntity.REACH; i < muzzle.distanceTo(eye); i += 2) {
                Vec3 v = muzzle.add(direction.scale(i));
                level.sendParticles(ParticleTypes.SNOWFLAKE, v.x, v.y, v.z, 2, .08, .08, .08, .01);
            }
            change(level, pos, state, 1, 26);
        } else {
            Vec3 direction = ballista.direction();
            shoot(level, muzzle(level, ballista.pivot(), direction), direction, true, ballista.gunner());
            change(level, pos, state, 2, 90);
        }
    }

    /** The nearest player it can see and tilt its bow to. */
    static ServerPlayer target(ServerLevel level, BallistaEntity ballista, Predicate<LivingEntity> foes) {
        double nearest = FrostboundConfig.SERVER.ballistaRange.get();
        ServerPlayer target = null;
        for (ServerPlayer player : level.players()) {
            Vec3 eye = player.getEyePosition(), pivot = ballista.pivot();
            double distance = pivot.distanceTo(eye);
            if (player.isCreative() || player.isSpectator() || !player.isAlive() || !foes.test(player) || distance > nearest
                    || player.getY() < ballista.getBlockPos().getY() - 24 || !level.canSeeSky(player.blockPosition().above())) continue;
            Vec3 direction = eye.subtract(pivot).normalize();
            if (!BallistaEntity.tiltsTo(direction)) continue;
            if (distance < OUT || free(level, pivot.add(direction.scale(OUT)), eye)) {
                nearest = distance;
                target = player;
            }
        }
        return target;
    }

    /** Where a bolt starts: at the point of the bow, or right before the ballista if something is in the way there. */
    private static Vec3 muzzle(ServerLevel level, Vec3 pivot, Vec3 direction) {
        Vec3 point = pivot.add(direction.scale(BallistaEntity.REACH)), out = pivot.add(direction.scale(OUT));
        return free(level, out, point) ? point : out;
    }

    private static boolean free(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var item = new ItemStack(asItem());
        if (level instanceof ServerLevel server && !player.getCooldowns().isOnCooldown(item) && level.getBlockEntity(pos) instanceof BallistaEntity ballista) {
            level.setBlock(pos, state.setValue(PHASE, 3), 2);
            ballista.follow(null);
            ballista.aim(player.getLookAngle());
            Vec3 direction = ballista.direction();
            shoot(server, muzzle(server, ballista.pivot(), direction), direction, true, player);
            player.getCooldowns().addCooldown(item, 45);
        }
        return InteractionResult.SUCCESS;
    }
}

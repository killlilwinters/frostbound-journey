package dev.frostbound.outpost;

import dev.frostbound.config.FrostboundConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class FixtureBlock extends HorizontalDirectionalBlock {
    static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 3);
    // 0 ready, 1 spikes extended / ballista winding, 2 cooldown, 3 captured
    FixtureBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PHASE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PHASE);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this == OutpostModule.BANNER.get()) {
            return switch (state.getValue(FACING)) {
                case NORTH -> box(0,0,10,16,16,15);
                case SOUTH -> box(0,0,1,16,16,6);
                case EAST -> box(1,0,0,6,16,16);
                default -> box(10,0,0,15,16,16);
            };
        }
        if (this == OutpostModule.RACK.get()) return state.getValue(FACING).getAxis() == Direction.Axis.X
                ? box(4,0,0,12,16,16) : box(0,0,4,16,16,12);
        return Shapes.block();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(PHASE, this == OutpostModule.BALLISTA.get() ? 3 : 0);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean piston) {
        if (!old.is(this) && (this == OutpostModule.DART.get() || this == OutpostModule.SPIKE.get()
                || this == OutpostModule.BALLISTA.get())) level.scheduleTick(pos, this, 4);
    }

    private void change(ServerLevel level, BlockPos pos, BlockState state, int phase, int delay) {
        level.setBlock(pos, state.setValue(PHASE, phase), 2);
        level.scheduleTick(pos, this, delay);
    }

    private static boolean pressed(ServerLevel level, BlockPos pos) {
        var plate = level.getBlockState(pos);
        return plate.is(Blocks.STONE_PRESSURE_PLATE) && plate.getValue(BlockStateProperties.POWERED);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int phase = state.getValue(PHASE);
        if (this == OutpostModule.BALLISTA.get()) {
            aim(level, pos, state, phase);
            return;
        }
        if (phase == 1) {
            change(level, pos, state, 2, FrostboundConfig.SERVER.trapCooldown.get() - 8);
            return;
        }
        if (phase == 2) {
            change(level, pos, state, 0, 4);
            return;
        }
        Direction facing = state.getValue(FACING);
        Direction side = facing.getClockWise();
        if (this == OutpostModule.DART.get() && pressed(level, pos.relative(facing, 2).below())) {
            Vec3 dir = Vec3.atLowerCornerOf(facing.getUnitVec3i());
            shoot(level, Vec3.atCenterOf(pos).add(dir.scale(0.6)).add(0,-0.35,0), dir, false, null);
            change(level, pos, state, 2, FrostboundConfig.SERVER.trapCooldown.get());
        } else if (this == OutpostModule.SPIKE.get() && (pressed(level, pos.above())
                || pressed(level, pos.above().relative(side)) || pressed(level, pos.above().relative(side.getOpposite())))) {
            AABB lane = new AABB(pos.above()).inflate(Math.abs(side.getStepX()), 0, Math.abs(side.getStepZ()));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, lane)) e.hurtServer(level, level.damageSources().cactus(), 5);
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1, 1.4F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX()+0.5, pos.getY()+1.3, pos.getZ()+0.5, 24, .35, .3, .35, .08);
            change(level, pos, state, 1, 8);
        } else level.scheduleTick(pos, this, 4);
    }

    private void aim(ServerLevel level, BlockPos pos, BlockState state, int phase) {
        if (phase == 3) return;
        if (phase == 2) {
            change(level, pos, state, 0, 10);
            return;
        }
        Vec3 muzzle = Vec3.atCenterOf(pos).add(0, 3.5, 0);
        double nearest = FrostboundConfig.SERVER.ballistaRange.get();
        ServerPlayer target = null;
        for (ServerPlayer player : level.players()) {
            double distance = muzzle.distanceTo(player.getEyePosition());
            if (player.isCreative() || player.isSpectator() || !player.isAlive() || distance > nearest
                    || player.getY() < pos.getY() - 24 || !level.canSeeSky(player.blockPosition().above())) continue;
            if (level.clip(new ClipContext(muzzle, player.getEyePosition(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                nearest = distance;
                target = player;
            }
        }
        if (target == null) change(level, pos, state, 0, 20);
        else if (phase == 0) {
            level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 3, 0.55F);
            Vec3 direction = target.getEyePosition().subtract(muzzle).normalize();
            for (int i = 0; i < nearest; i += 2) {
                Vec3 v = muzzle.add(direction.scale(i));
                level.sendParticles(ParticleTypes.SNOWFLAKE, v.x, v.y, v.z, 2, .08, .08, .08, .01);
            }
            change(level, pos, state, 1, 26);
        } else {
            shoot(level, muzzle, target.getEyePosition().subtract(muzzle), true, null);
            change(level, pos, state, 2, 90);
        }
    }

    private static void shoot(ServerLevel level, Vec3 origin, Vec3 direction, boolean heavy, Player owner) {
        var tip = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.SLOWNESS);
        Arrow bolt = new Arrow(level, origin.x, origin.y, origin.z, tip, null);
        if (owner != null) bolt.setOwner(owner);
        bolt.pickup = AbstractArrow.Pickup.DISALLOWED;
        bolt.setNoGravity(true);
        bolt.setBaseDamage(heavy ? 7 : 2);
        bolt.shoot(direction.x, direction.y, direction.z, heavy ? 1.05F : 1.6F, 0);
        level.addFreshEntity(bolt);
        level.playSound(null, BlockPos.containing(origin), SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 2, heavy ? .6F : 1.4F);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (this == OutpostModule.PEDESTAL.get()) {
            if (level instanceof ServerLevel && level.getBlockState(pos).is(this)) {
                level.setBlockAndUpdate(pos, Blocks.SOUL_LANTERN.defaultBlockState());
                player.getInventory().placeItemBackInInventory(new ItemStack(OutpostModule.KEY.get()), net.minecraft.util.Prediction.SERVER_ONLY);
            }
        } else if (this == OutpostModule.BALLISTA.get()) {
            if (level instanceof ServerLevel server && !player.getCooldowns().isOnCooldown(new ItemStack(asItem()))) {
                level.setBlock(pos, state.setValue(PHASE, 3), 2);
                shoot(server, Vec3.atCenterOf(pos).add(0, 1, 0), player.getLookAngle(), true, player);
                player.getCooldowns().addCooldown(new ItemStack(asItem()), 45);
            }
        } else return InteractionResult.PASS;
        return InteractionResult.SUCCESS;
    }
}

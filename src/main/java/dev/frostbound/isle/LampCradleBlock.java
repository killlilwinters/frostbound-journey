package dev.frostbound.isle;

import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;

/**
 * Claws of brass that hold a block of Aurora Star. With one in it, it is the lamp of a lighthouse: shafts of many colours go round from it, and they can be seen from far beyond the land that is loaded.
 *
 * <p>In the Aurora Light a ward of frost lies on both until the captain who keeps them is beaten.
 */
public final class LampCradleBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 4, 14), Block.box(5, 4, 5, 11, 9, 11), Block.box(1, 9, 1, 15, 15, 15));

    LampCradleBlock(Properties p) { super(p); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Lamp(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, IsleModule.LAMP.get(), (l, pos, s, lamp) -> lamp.watch((ServerLevel) l));
    }

    static void install(IEventBus bus) {
        bus.addListener((BreakBlockEvent e) -> {
            Lamp lamp = guarding(e.getLevel(), e.getPos());
            if (lamp == null || e.getPlayer().isCreative()) return;
            e.setCanceled(true);
            if (e.getPlayer() instanceof ServerPlayer player) lamp.refuse(player);
        });
        bus.addListener((PlayerEvent.BreakSpeed e) -> {
            BlockPos at = e.getPosition().orElse(null);
            if (at != null && guarding(e.getEntity().level(), at) != null) e.setNewSpeed(0);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock e) -> {
            Lamp lamp = guarding(e.getLevel(), e.getPos());
            if (lamp != null && !e.getEntity().isCreative() && e.getEntity() instanceof ServerPlayer player) lamp.refuse(player);
        });
        bus.addListener((ExplosionEvent.Detonate e) -> e.getAffectedBlocks().removeIf(at -> guarding(e.getLevel(), at) != null));
    }

    /** Breaks the ward of the nearest lamp that somebody found burning at sea. */
    public static void release(ServerLevel level, BlockPos near, double within) {
        AuroraLights.Kept.get(level).known.stream().filter(at -> at.closerThan(near, within)).min(java.util.Comparator.comparingDouble(at -> at.distSqr(near)))
            .ifPresent(at -> { if (level.getBlockEntity(at) instanceof Lamp lamp) lamp.release(level); });
    }

    /** The lamp whose ward lies on this block, if there is one: on the cradle itself or on the star above it. */
    static @Nullable Lamp guarding(LevelAccessor level, BlockPos pos) {
        BlockPos at = level.getBlockState(pos).is(ModBlocks.AURORA_STAR_BLOCK.get()) ? pos.below() : pos;
        return level.getBlockEntity(at) instanceof Lamp lamp && lamp.warded ? lamp : null;
    }

    public static final class Lamp extends BlockEntity {
        private boolean warded, natural, lit;
        private int alone;
        private long refused, horn, tolls, groans;
        private BlockPos ship = BlockPos.ZERO;

        Lamp(BlockPos pos, BlockState state) { super(IsleModule.LAMP.get(), pos, state); }

        public boolean warded() { return warded; }

        /** Whether it belongs to a lighthouse that nobody built. */
        public boolean natural() { return natural; }

        public boolean shines() { return level != null && level.getBlockState(worldPosition.above()).is(ModBlocks.AURORA_STAR_BLOCK.get()); }

        /** The captain's lamp, as it is found. */
        void found(BlockPos ship) {
            warded = natural = lit = true;
            this.ship = ship;
            setChanged();
        }

        private void watch(ServerLevel level) {
            if (level.getGameTime() % 10 != 0) return;
            boolean now = shines();
            AuroraLights.Kept kept = AuroraLights.Kept.get(level);
            if (kept != null) kept.note(worldPosition, now, natural);
            if (now != lit) {
                lit = now;
                setChanged();
                var at = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition.above());
                level.playSound(null, at.x, at.y, at.z, (now ? IsleModule.LAMP_LIT : IsleModule.LAMP_OUT).get(), SoundSource.BLOCKS, 4.0F, 1.0F);
                level.sendParticles(now ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 60, 0.5, 0.5, 0.5, 0.12);
                AuroraLights.hurry();
            }
            if (natural) sound(level);
            if (!warded) return;
            var at = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition.above());
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 3, 0.75, 0.7, 0.75, 0.005);
            // a ward whose keeper is gone for good, however that came about, does not stay for ever
            if (level.getGameTime() % 100 != 0 || level.getNearestPlayer(at.x, at.y, at.z, 24, false) == null) return;
            alone = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(96), e -> e.isAlive() && e.is(IsleTags.LAMP_KEEPERS)).isEmpty() ? alone + 1 : 0;
            if (alone >= 6) release(level);
        }

        /** What is heard of the place long before anybody has set foot on it: its horn, its fog bell, and the timbers of the ship that lies in the ice. */
        private void sound(ServerLevel level) {
            long now = level.getGameTime();
            var random = level.getRandom();
            if (now >= horn) {
                if (horn != 0) level.playSound(null, worldPosition, IsleModule.FOGHORN.get(), SoundSource.AMBIENT, 6.0F, 0.97F + random.nextFloat() * 0.06F);
                horn = now + 1100 + random.nextInt(900);
            }
            if (now >= tolls) {
                if (tolls != 0) level.playSound(null, worldPosition.below(38), IsleModule.FOG_BELL.get(), SoundSource.AMBIENT, 3.5F, 0.98F + random.nextFloat() * 0.04F);
                tolls = now + 700 + random.nextInt(900);
            }
            if (now >= groans && ship != BlockPos.ZERO) {
                BlockPos at = ship.offset(random.nextInt(9) - 4, random.nextInt(5), random.nextInt(9) - 4);
                if (groans != 0) level.playSound(null, at, IsleModule.HULL.get(), SoundSource.AMBIENT, 2.4F, 0.85F + random.nextFloat() * 0.25F);
                groans = now + 160 + random.nextInt(320);
            }
        }

        /** The ward breaks. */
        public void release(ServerLevel level) {
            if (!warded) return;
            warded = false;
            sync(level);
            var at = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition.above());
            level.playSound(null, at.x, at.y, at.z, IsleModule.WARD_GONE.get(), SoundSource.BLOCKS, 2.5F, 1.0F);
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y, at.z, 140, 0.8, 0.8, 0.8, 0.15);
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 120, 1.0, 1.0, 1.0, 0.15);
        }

        private void refuse(ServerPlayer player) {
            ServerLevel level = player.level();
            if (level.getGameTime() < refused + 12) return;
            refused = level.getGameTime();
            var at = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition.above());
            level.playSound(null, at.x, at.y, at.z, IsleModule.WARD.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 24, 0.7, 0.7, 0.7, 0.06);
            player.sendOverlayMessage(Component.translatable("message.frostbound.lighthouse.ward"));
        }

        private void sync(ServerLevel level) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            super.preRemoveSideEffects(pos, state);
            if (level instanceof ServerLevel server) {
                AuroraLights.Kept kept = AuroraLights.Kept.get(server);
                if (kept != null) kept.note(pos, false, natural);
                AuroraLights.hurry();
            }
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putBoolean("Warded", warded);
            output.putBoolean("Natural", natural);
            output.putBoolean("Lit", lit);
            output.store("Ship", BlockPos.CODEC, ship);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            warded = input.getBooleanOr("Warded", false);
            natural = input.getBooleanOr("Natural", false);
            lit = input.getBooleanOr("Lit", false);
            ship = input.read("Ship", BlockPos.CODEC).orElse(BlockPos.ZERO);
        }

        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override public CompoundTag getUpdateTag(HolderGetter.Provider registries) { return saveCustomOnly(registries); }
    }
}

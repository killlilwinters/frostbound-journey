package dev.frostbound.wild.bellflower;

import dev.frostbound.registry.ModParticles;
import dev.frostbound.tale.TaleBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A flower with somebody on it. A block cannot bend, so this one bends in its place, and those who watch are told that there is only air where the flower stands. The world itself never hears of it: the block stays
 * where it is the whole time, whatever happens to the bee, to this or to the server, and there is nothing to be put back. When this is gone everybody is told again what is really there.
 */
public class FrostbellStalk extends Entity {
    private static final EntityDataAccessor<Float> BEND = SynchedEntityData.defineId(FrostbellStalk.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<BlockState> FLOWER = SynchedEntityData.defineId(FrostbellStalk.class, EntityDataSerializers.BLOCK_STATE);
    /** How long the stalk is, and by how much its top has turned over when it is all the way down. */
    static final double LONG = 13 / 16.0, OVER = Math.toRadians(150);
    /** For so many ticks it swings after somebody has got off. */
    private static final int SWINGS = 50;

    private @Nullable MuffBee bee;
    private float weight;
    private int loose = -1;
    /** For the one who draws it. */
    float bend, before;

    public FrostbellStalk(EntityType<? extends FrostbellStalk> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** The small flowers of the meadow that hang their heads. The big ones are another matter. */
    static boolean carries(BlockState state) { return state.is(TaleBlocks.FROSTBELL) || state.is(TaleBlocks.SNOWDROP_CLUSTER) || state.is(TaleBlocks.FROST_CROCUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(BEND, 0F);
        data.define(FLOWER, Blocks.AIR.defaultBlockState());
    }

    void grow(BlockPos at, BlockState flower, float yaw, MuffBee bee) {
        this.bee = bee;
        Vec3 off = flower.getOffset(at);
        snapTo(at.getX() + 0.5 + off.x, at.getY() + off.y, at.getZ() + 0.5 + off.z, yaw, 0);
        entityData.set(FLOWER, flower);
    }

    public BlockState flower() { return entityData.get(FLOWER); }

    /** How much the bee weighs down on it, from 0 to 1. */
    void weigh(float weight) { this.weight = weight; }

    /** Where the top of a stalk is that is bent so far: x is how far out, y how high. */
    static Vec3 tip(double bend) {
        double over = OVER * bend;
        return Math.abs(over) < 1.0E-3 ? new Vec3(0, LONG, 0) : new Vec3(LONG * (1 - Math.cos(over)) / over, LONG * Math.sin(over) / over, 0);
    }

    /** Whoever sat on it is off. It comes up again, and what hangs from it rings. */
    void letGo() {
        if (loose >= 0) return;
        loose = 0;
        bee = null;
        if (weight < 0.5F) return;
        playSound(BellflowerLife.RING.get(), 1.0F, 1.0F);
        if (level() instanceof ServerLevel level) level.sendParticles(ModParticles.POLLEN.get(), getX(), getY() + 0.8, getZ(), 14, 0.35, 0.2, 0.35, 0.03);
    }

    boolean swings() { return loose >= 0; }

    @Override
    public void tick() {
        super.tick();
        before = bend;
        if (!(level() instanceof ServerLevel level)) {
            bend = entityData.get(BEND);
            return;
        }
        if (!level.getBlockState(blockPosition()).is(flower().getBlock()) || loose > SWINGS) {
            discard();
            return;
        }
        if (tickCount % 20 == 1) tell(level, Blocks.AIR.defaultBlockState());                                       // again and again: somebody may have come only now
        if (loose < 0 && (bee == null || !bee.isAlive() || bee.isRemoved() || !bee.sitsOn(this))) letGo();
        float now = loose < 0 ? weight : weight * (float) (Math.exp(-loose / 9.0) * Math.cos(loose * 0.75));
        if (loose >= 0) {
            loose++;
            if (loose == 9 && weight > 0.5F) playSound(BellflowerLife.RING.get(), 0.5F, 1.26F);
        }
        entityData.set(BEND, now);
    }

    private void tell(ServerLevel level, BlockState what) {
        BlockPos at = blockPosition();
        for (ServerPlayer one : level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(at), false)) one.connection.send(new ClientboundBlockUpdatePacket(at, what));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!isRemoved() && level() instanceof ServerLevel level && level.isLoaded(blockPosition())) tell(level, level.getBlockState(blockPosition()));
        super.remove(reason);
    }

    /** Somebody picks it from under the bee: then it is the flower that is picked. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || !(source.getDirectEntity() instanceof ServerPlayer one)) return false;
        BlockPos at = blockPosition();
        discard();
        one.gameMode.destroyBlock(at);
        return true;
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

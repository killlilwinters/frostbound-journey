package dev.frostbound.outpost;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where the bow of a ballista points. The server decides, and every client turns the bow there smoothly. */
final class BallistaEntity extends BlockEntity {
    /** The pin the bow tilts about, from the bottom of the block, and how far its point is from there. */
    static final double PIVOT = 12 / 16.0, REACH = 1.4;
    /** Any steeper and the butt would go through the foot. */
    private static final float UP = -55, DOWN = 50;
    private static final float QUICK = 18;
    private float yaw, pitch;
    private float shownYaw, shownPitch, lastYaw, lastPitch;
    private boolean told;
    private int target = -1;
    private boolean crewed, ready;
    private @Nullable Mob gunner;
    private Predicate<LivingEntity> foes = who -> true;
    private long seen;

    BallistaEntity(BlockPos pos, BlockState state) {
        super(OutpostModule.BALLISTA_ENTITY.get(), pos, state);
        yaw = shownYaw = lastYaw = state.getValue(HorizontalDirectionalBlock.FACING).toYRot();
    }

    Vec3 pivot() { return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + PIVOT, worldPosition.getZ() + 0.5); }

    /** The way the bow points now, and with it the way of the bolt. */
    Vec3 direction() { return Vec3.directionFromRotation(pitch, yaw); }

    void aim(Vec3 look) {
        aim(look.horizontalDistanceSqr() < 1.0E-6 ? yaw : (float)Math.toDegrees(Math.atan2(-look.x, look.z)), (float)-Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
    }

    static boolean tiltsTo(Vec3 way) {
        double tilt = -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        return tilt >= UP && tilt <= DOWN;
    }

    private void aim(float toYaw, float toPitch) {
        toYaw = Mth.wrapDegrees(toYaw);
        toPitch = Math.clamp(toPitch, UP, DOWN);
        if (Math.abs(Mth.wrapDegrees(toYaw - yaw)) < 0.3F && Math.abs(toPitch - pitch) < 0.3F) return;
        yaw = toYaw;
        pitch = toPitch;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- the crew
    /** Whether it needs somebody to shoot it. The ones on the towers of the Legion shoot by themselves. */
    boolean crewed() { return crewed; }

    void crewed(boolean now) {
        crewed = now;
        setChanged();
    }

    /** Somebody is on his way to it, or stands at it already. He has to say so every tick, and whom he would shoot. */
    void man(Mob who, boolean there, Predicate<LivingEntity> foes) {
        gunner = who;
        this.foes = foes;
        ready = there;
        seen = level == null ? 0 : level.getGameTime();
    }

    void leave(Mob who) { if (gunner == who) gunner = null; }

    @Nullable Mob gunner() {
        if (gunner != null && (!gunner.isAlive() || level == null || level.getGameTime() - seen > 5)) gunner = null;
        return gunner;
    }

    Predicate<LivingEntity> foes() { return crewed ? foes : who -> true; }

    /** Nobody stands at it who should. */
    boolean deserted() { return crewed && (gunner() == null || !ready); }

    /** Keeps the bow on this player until told otherwise. */
    void follow(ServerPlayer player) {
        target = player == null ? -1 : player.getId();
        if (player != null) aim(player.getEyePosition().subtract(pivot()));
    }

    static void follow(Level level, BlockPos pos, BlockState state, BallistaEntity ballista) {
        if (ballista.target < 0 || level.getGameTime() % 2 != 0) return;
        if (state.getValue(FixtureBlock.PHASE) != 3 && !ballista.deserted() && level instanceof ServerLevel server && server.getEntity(ballista.target) instanceof ServerPlayer player && player.isAlive()) ballista.follow(player);
        else ballista.target = -1;
    }

    // ------------------------------------------------------------------------- client
    static void turn(Level level, BlockPos pos, BlockState state, BallistaEntity ballista) {
        ballista.lastYaw = ballista.shownYaw;
        ballista.lastPitch = ballista.shownPitch;
        ballista.shownYaw += step(Mth.wrapDegrees(ballista.yaw - ballista.shownYaw));
        ballista.shownPitch += step(ballista.pitch - ballista.shownPitch);
    }

    private static float step(float left) { return Math.abs(left) < 0.2F ? left : Math.clamp(left * 0.45F, -QUICK, QUICK); }

    float shownYaw(float partial) { return Mth.lerp(partial, lastYaw, shownYaw); }

    float shownPitch(float partial) { return Mth.lerp(partial, lastPitch, shownPitch); }

    // ------------------------------------------------------------------------- saving
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putFloat("yaw", yaw);
        out.putFloat("pitch", pitch);
        if (crewed) out.putBoolean("crewed", true);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        yaw = input.getFloatOr("yaw", yaw);
        pitch = input.getFloatOr("pitch", pitch);
        crewed = input.getBooleanOr("crewed", false);
        if (told) return;
        // the first thing a client hears about it is how it stands, not a turn
        told = true;
        shownYaw = lastYaw = yaw;
        shownPitch = lastPitch = pitch;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public CompoundTag getUpdateTag(HolderGetter.Provider registries) { return saveCustomOnly(registries); }
}

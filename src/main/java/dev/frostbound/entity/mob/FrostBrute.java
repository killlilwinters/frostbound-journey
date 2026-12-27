package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.projectile.IceChunk;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Frost Brute: a glacial juggernaut. Hammer sweeps up close, a shield-breaking ground slam, boulders at range. */
public class FrostBrute extends LegionMob {
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(FrostBrute.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SLEEP = looping("misc.sleep");
    private static final float SWING_DAMAGE = 11.0F;
    private static final float SLAM_DAMAGE = 10.0F;

    public FrostBrute(EntityType<? extends FrostBrute> type, Level level) {
        super(type, level);
        xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 100.0)
            .add(Attributes.MOVEMENT_SPEED, 0.26)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.ATTACK_DAMAGE, SWING_DAMAGE)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new SleepGoal());
        goalSelector.addGoal(3, new HeavyAttackGoal<>(this, 1.1, moves()));
    }

    // ------------------------------------------------------------------------------------------------------------ sleep
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ASLEEP, false);
    }

    /** It sits down and snores. Whoever creeps gets past it; steps, blows and bumping into it wake it up. */
    public void sleep() { entityData.set(ASLEEP, true); }

    public boolean isAsleep() { return entityData.get(ASLEEP); }

    void wake(@Nullable LivingEntity by) {
        if (!isAsleep()) return;
        entityData.set(ASLEEP, false);
        playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.8F);
        if (by != null && canAttack(by)) setTarget(by);
    }

    @Override protected boolean notices(LivingEntity target) { return !isAsleep() && super.notices(target); }

    @Override
    public void setTarget(@Nullable LivingEntity target) { if (target == null || !isAsleep()) super.setTarget(target); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        wake(source.getEntity() instanceof LivingEntity by ? by : null);
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!isAsleep()) return;
        if (tickCount % 80 == 0) {
            playSound(SoundEvents.RAVAGER_AMBIENT, 0.7F, 0.45F);
            Vec3 mouth = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(1.1)).add(0, 1.5, 0);
            level.sendParticles(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y, mouth.z, 7, 0.15, 0.1, 0.15, 0.03);
        }
        if (tickCount % 4 != 0) return;
        for (Player player : level.players()) {
            if (player.isSpectator() || player.isCreative()) continue;
            double far = distanceTo(player), heard = player.isSteppingCarefully() ? 1.6 : player.isSprinting() ? 9 : player.getKnownMovement().horizontalDistanceSqr() > 1.0E-4 ? 5.5 : 2;
            if (far < heard) {
                wake(player);
                return;
            }
        }
    }

    @Override public boolean isPushable() { return !isAsleep() && super.isPushable(); }

    @Override protected @Nullable SoundEvent getAmbientSound() { return isAsleep() ? null : super.getAmbientSound(); }

    @Override protected RawAnimation loop() { return isAsleep() ? SLEEP : super.loop(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("asleep", isAsleep());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(ASLEEP, input.getBooleanOr("asleep", false));
    }

    private class SleepGoal extends Goal {
        SleepGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return isAsleep(); }

        @Override public void start() { getNavigation().stop(); }
    }

    // ------------------------------------------------------------------------------------------------------------ the hammer

    /** What it can do with that hammer. Asked for once, while it is still being made. */
    protected List<HeavyAttackGoal.Move> moves() {
        return List.of(
            new HeavyAttackGoal.Move("swing", 10, 18, 0.0, 1.9, 0, 5, this::swing),
            new HeavyAttackGoal.Move("slam", 14, 26, 0.0, 2.8, 110, 6, this::slam),
            new HeavyAttackGoal.Move("throw", 11, 20, 6.0, 20.0, 70, 4, this::hurlIce));
    }

    private void swing(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.HEAVY_SWING.get(), 1.2F, 0.9F + getRandom().nextFloat() * 0.2F);
        HeavyAttacks.sweep(level, this, 2.4, 150.0F, SWING_DAMAGE, 1.3, v -> ChilledEffect.apply(v, 3, 0, this));
    }

    private void slam(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 2.0F, 0.85F + getRandom().nextFloat() * 0.15F);
        HeavyAttacks.slam(level, this, HeavyAttacks.inFrontOf(this, 1.8), 4.2, SLAM_DAMAGE, 0.55, 5.0F,
            v -> ChilledEffect.apply(v, 5, 1, this));
    }

    public void hurlIce(ServerLevel level, LivingEntity target) {
        IceChunk chunk = new IceChunk(level, this);
        // from above its head, or from the hip where the ceiling is too low for that and for the arc
        boolean low = level.clip(new ClipContext(getEyePosition(), position().add(0, 4.4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
        chunk.setPos(getX(), getY() + (low ? 1.5 : 3.3), getZ());
        Vec3 aim = target.position().add(target.getDeltaMovement().multiply(6, 0, 6));
        double dx = aim.x - getX();
        double dz = aim.z - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        Projectile.spawnProjectileUsingShoot(chunk, level, ItemStack.EMPTY, dx, target.getY(0.3) - chunk.getY() + flat * 0.24, dz, 1.25F, 3.0F);
        playSound(MobSounds.HEAVY_SWING.get(), 1.3F, 0.7F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.35F, 0.8F);
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing"))
            .triggerableAnim("slam", once("attack.slam"))
            .triggerableAnim("throw", once("attack.throw"));
    }
}

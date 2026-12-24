package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.projectile.IceChunk;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Frost Brute: a glacial juggernaut. Hammer sweeps up close, a shield-breaking ground slam, boulders at range. */
public class FrostBrute extends LegionMob {
    private static final float SWING_DAMAGE = 11.0F;
    private static final float SLAM_DAMAGE = 10.0F;

    public FrostBrute(EntityType<? extends FrostBrute> type, Level level) {
        super(type, level);
        xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 90.0)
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
        goalSelector.addGoal(3, new HeavyAttackGoal<>(this, 1.1, moves()));
    }

    /** What it can do with that hammer. Asked for once, while it is still being made. */
    protected List<HeavyAttackGoal.Move> moves() {
        return List.of(
            new HeavyAttackGoal.Move("swing", 10, 18, 0.0, 1.9, 0, 5, this::swing),
            new HeavyAttackGoal.Move("slam", 14, 26, 0.0, 2.8, 110, 6, this::slam),
            new HeavyAttackGoal.Move("throw", 11, 20, 6.0, 20.0, 90, 4, this::hurlIce));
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

    private void hurlIce(ServerLevel level, LivingEntity target) {
        IceChunk chunk = new IceChunk(level, this);
        chunk.setPos(getX(), getY() + 3.3, getZ());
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

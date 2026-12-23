package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Labyrinth Warden: the elite knight who carries the Vault Key. Fast greatsword arcs, a leaping slam that disables
 * shields, and a roar that hardens every undead soldier within earshot. Its health shows on a boss bar.
 */
public class LabyrinthWarden extends LegionMob {
    private static final double BAR_RANGE = 26.0;

    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), getDisplayName(), barColor(),
        BossEvent.BossBarOverlay.NOTCHED_6);

    public LabyrinthWarden(EntityType<? extends LabyrinthWarden> type, Level level) {
        super(type, level);
        xpReward = 60;
        bossBar.setPlayBossMusic(true);
    }

    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.BLUE;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 160.0)
            .add(Attributes.MOVEMENT_SPEED, 0.29)
            .add(Attributes.ARMOR, 12.0)
            .add(Attributes.ARMOR_TOUGHNESS, 4.0)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new HeavyAttackGoal<>(this, 1.15, List.of(
            new HeavyAttackGoal.Move("roar", 12, 32, 0.0, 14.0, 400, 5, this::roar),
            new HeavyAttackGoal.Move("swing", 7, 15, 0.0, 2.3, 0, 6, this::cleave),
            new HeavyAttackGoal.Move("slam", 12, 22, 0.0, 5.0, 130, 5, this::leapSlam))));
    }

    private void cleave(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.HEAVY_SWING.get(), 1.0F, 1.15F + getRandom().nextFloat() * 0.2F);
        HeavyAttacks.sweep(level, this, 2.8, 170.0F, 10.0F, 0.7, v -> ChilledEffect.apply(v, 4, 0, this));
    }

    private void leapSlam(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 1.6F, 1.05F);
        Vec3 impact = HeavyAttacks.inFrontOf(this, 2.2);
        HeavyAttacks.slam(level, this, impact, 3.4, 12.0F, 0.45, 4.0F, v -> ChilledEffect.apply(v, 6, 1, this));
        // A crack of ice runs on along the corridor.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
        for (int i = 3; i < 10; i++) {
            Vec3 p = position().add(ahead.scale(i));
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 0.2, p.z, 6, 0.2, 0.3, 0.2, 0.04);
        }
    }

    private void roar(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.WARDEN_ROAR.get(), 2.5F, 1.0F);
        rally(target, 24.0);
        for (LegionMob soldier : level.getEntitiesOfClass(LegionMob.class, getBoundingBox().inflate(16.0, 6.0, 16.0))) {
            soldier.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0), this);
            soldier.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0), this);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, soldier.getX(), soldier.getEyeY() + 0.4, soldier.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        }
    }

    // ------------------------------------------------------------------------------------------------------- boss bar
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 != 0) return;
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (player.level() != level || distanceToSqr(player) > BAR_RANGE * BAR_RANGE * 1.5) bossBar.removePlayer(player);
        }
        if (getTarget() == null) return;
        for (ServerPlayer player : level.players()) {
            if (distanceToSqr(player) < BAR_RANGE * BAR_RANGE && !bossBar.getPlayers().contains(player)) bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        bossBar.removeAllPlayers();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.5F, 0.8F);
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing"))
            .triggerableAnim("slam", once("attack.slam"))
            .triggerableAnim("roar", once("misc.roar"));
    }
}

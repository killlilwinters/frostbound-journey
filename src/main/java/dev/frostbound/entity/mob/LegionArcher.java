package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.projectile.FrostArrow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Shared bowmanship of the Ice Archer and the labyrinth's crypt skeleton: freezing arrows from a Crystalline Bow. */
public abstract class LegionArcher extends LegionMob implements RangedAttackMob {
    private static final RawAnimation AIM = looping("attack.aim");

    protected LegionArcher(EntityType<? extends LegionArcher> type, Level level) {
        super(type, level);
    }

    /** Ticks between shots on normal difficulty. */
    protected abstract int shotInterval();

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // LegionMob is a Monster, so this resolves to the Mob & RangedAttackMob constructor NeoForge widened.
        RangedBowAttackGoal<LegionArcher> bow = new RangedBowAttackGoal<>(this, 1.0, shotInterval(), 15.0F);
        if (level() != null && level().getDifficulty() == Difficulty.HARD) bow.setMinAttackInterval(shotInterval() * 2 / 3);
        goalSelector.addGoal(3, bow);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel level)) return;
        ItemStack bow = getMainHandItem();
        FrostArrow arrow = new FrostArrow(level, this, bow);
        arrow.setBaseDamageFromMob(power);
        double dx = target.getX() - getX();
        double dy = target.getY(0.3333333333333333) - arrow.getY();
        double dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        Projectile.spawnProjectileUsingShoot(arrow, level, ItemStack.EMPTY, dx, dy + flat * 0.2, dz, 1.6F, rangedAttackUncertainty(level));
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.2F + getRandom().nextFloat() * 0.3F);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(MobItems.CRYSTALLINE_BOW.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    protected RawAnimation loop() {
        return isAggressive() ? AIM : IDLE;
    }

    @Override
    public boolean armsBusy() {
        return isAggressive();
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("swing", once("attack.swing"));
    }
}

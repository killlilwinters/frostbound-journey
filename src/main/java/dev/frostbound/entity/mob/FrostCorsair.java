package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.ai.RepeaterGoal;
import dev.frostbound.isle.IsleModule;
import dev.frostbound.outpost.BallistaCrewGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Frost Corsair: one of the captain's men. Most of them have a cutlass, and the best shots a repeater that the Legion gave them. Any of them can shoot the great crossbows on deck. */
public class FrostCorsair extends Spectre implements RepeaterGoal.Gunner {
    private static final EntityDataAccessor<Boolean> RELOADING = SynchedEntityData.defineId(FrostCorsair.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation HUNT = looping("move.hunt"), AIM = looping("attack.aim"), RELOAD = RawAnimation.begin().thenPlayAndHold("attack.reload");

    public FrostCorsair(EntityType<? extends FrostCorsair> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 2.0)
            .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(RELOADING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new BallistaCrewGoal(this, this::notices, () -> triggerAnim("action", "swing")));
        goalSelector.addGoal(3, new RepeaterGoal<>(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !armed() && super.canUse(); }
        });
    }

    @Override public boolean armed() { return getMainHandItem().is(MobItems.FROST_REPEATER.get()); }

    @Override public void reloading(boolean now) { entityData.set(RELOADING, now); }

    /** Gives him the one or the other. */
    public void arm(boolean repeater) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(repeater ? MobItems.FROST_REPEATER.get() : IsleModule.RIMED_CUTLASS.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.07F);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("action", "swing");
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity victim) ChilledEffect.apply(victim, 5, 0, this);
        return hurt;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) { arm(random.nextInt(4) == 0); }

    @Override
    protected RawAnimation loop() {
        if (armed()) return entityData.get(RELOADING) ? RELOAD : isAggressive() ? AIM : IDLE;
        return isAggressive() ? HUNT : IDLE;
    }

    @Override public boolean armsBusy() { return isAggressive(); }

    @Override protected void addActions(AnimationController<LegionMob> action) { action.triggerableAnim("swing", once("attack.swing")); }
}

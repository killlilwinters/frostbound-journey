package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.RepeaterGoal;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Frost-Sworn Pillager: a drilled soldier in dark iron and fur. It reloads behind its shield brothers, looses three
 * glowing Frost Bolts in a burst, gives ground when rushed, and blows an icy war horn that wakes the fortress.
 */
public class FrostPillager extends LegionMob implements RepeaterGoal.Gunner {
    private static final EntityDataAccessor<Boolean> RELOADING = SynchedEntityData.defineId(FrostPillager.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation AIM = looping("attack.aim");
    private static final RawAnimation RELOAD = RawAnimation.begin().thenPlayAndHold("attack.reload");

    /** One horn per squad: nobody nearby blows again until this tick. */
    private int hornReadyAt = 40;

    public FrostPillager(EntityType<? extends FrostPillager> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 32.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.ARMOR, 7.0)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.FOLLOW_RANGE, 38.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(RELOADING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new WarHornGoal());
        goalSelector.addGoal(3, new RepeaterGoal<>(this));
    }

    @Override
    protected double rallyRadius() {
        return 22.0;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(MobItems.FROST_REPEATER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    @Override
    public void reloading(boolean now) {
        entityData.set(RELOADING, now);
    }

    @Override
    protected RawAnimation loop() {
        return entityData.get(RELOADING) ? RELOAD : isAggressive() ? AIM : IDLE;
    }

    @Override
    public boolean armsBusy() {
        return true; // both hands stay on the repeater
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("horn", once("misc.horn")).triggerableAnim("swing", once("attack.swing"));
    }

    /** Two seconds of horn: the garrison wakes and a few Ice Walkers come running out of the snow. */
    private class WarHornGoal extends Goal {
        private static final int LENGTH = 40;
        private int timer;

        WarHornGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || tickCount < hornReadyAt || distanceToSqr(target) < 16.0) return false;
            // Hurt soldiers call for help at once; the rest only now and then, so a squad sounds one horn, not five.
            return getHealth() < getMaxHealth() * 0.6F || getRandom().nextInt(reducedTickDelay(160)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return timer < LENGTH;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            timer = 0;
            getNavigation().stop();
            triggerAnim("action", "horn");
            for (FrostPillager mate : level().getEntitiesOfClass(FrostPillager.class, getBoundingBox().inflate(32.0))) {
                mate.hornReadyAt = mate.tickCount + 900;
            }
        }

        @Override
        public void tick() {
            timer++;
            if (!(level() instanceof ServerLevel level)) return;
            if (timer == 6) playSound(MobSounds.WAR_HORN.get(), 3.5F, 0.95F + getRandom().nextFloat() * 0.1F);
            if (timer > 6 && timer < 34) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getEyeY() + 0.2, getZ(), 2, 0.3, 0.2, 0.3, 0.1);
            }
            LivingEntity target = getTarget();
            if (timer == LENGTH - 6 && target != null) {
                rally(target, 40.0);
                LegionSpawns.reinforce(level, FrostPillager.this, target, 1 + getRandom().nextInt(3));
            }
        }
    }
}

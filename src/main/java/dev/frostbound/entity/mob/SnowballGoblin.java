package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import dev.frostbound.entity.projectile.PackedSnowball;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Snowball Goblin: a cackling imp in a stolen red hat. It pelts players with packed snowballs, grabs items off the
 * ground and runs for it. Whatever it stole goes in the sack, and drops when you catch it.
 */
public class SnowballGoblin extends LegionMob implements RangedAttackMob {
    public SnowballGoblin(EntityType<? extends SnowballGoblin> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 12.0)
            .add(Attributes.MOVEMENT_SPEED, 0.33)
            .add(Attributes.ATTACK_DAMAGE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 22.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, me -> hasLoot(), 18.0F, 1.1, 1.35, p -> !p.isSpectator()));
        goalSelector.addGoal(2, new StealGoal());
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.1, () -> 22, () -> 38, 11.0F));
    }

    @Override
    protected double rallyRadius() {
        return 10.0;
    }

    // -------------------------------------------------------------------------------------------------------- thieving
    /** Whether it runs off with what lies about. */
    protected boolean thieves() {
        return true;
    }

    public boolean hasLoot() {
        return !getItemBySlot(EquipmentSlot.OFFHAND).isEmpty();
    }

    private void steal(ServerLevel level, ItemEntity item) {
        ItemStack stack = item.getItem().copy();
        take(item, stack.getCount());
        item.discard();
        setItemSlot(EquipmentSlot.OFFHAND, stack);
        setGuaranteedDrop(EquipmentSlot.OFFHAND);
        setPersistenceRequired(); // never despawn with somebody's diamonds
        setTarget(null);
        triggerAnim("action", "cackle");
        playSound(SoundEvents.ITEM_PICKUP, 0.6F, 1.6F);
        playAmbientSound();
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
    }

    // ------------------------------------------------------------------------------------------------------- snowballs
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel level) || hasLoot()) return;
        triggerAnim("action", "throw");
        pelt(level, target, 7.0F);
    }

    protected final void pelt(ServerLevel level, LivingEntity target, float spread) {
        PackedSnowball ball = new PackedSnowball(level, this, new ItemStack(Items.SNOWBALL)).strength(1.0F, 1.1F, 0);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.2;
        Projectile.spawnProjectileUsingShoot(ball, level, ItemStack.EMPTY, dx, target.getEyeY() - 0.6 - ball.getY() + arc, dz, 1.5F, spread);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.9F, 1.3F + getRandom().nextFloat() * 0.4F);
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (!level().isClientSide() && getRandom().nextInt(3) == 0) triggerAnim("action", "cackle");
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("throw", once("attack.throw")).triggerableAnim("cackle", once("misc.cackle"));
    }

    /** Scurry to the nearest dropped item and pocket it. */
    private class StealGoal extends Goal {
        private @Nullable ItemEntity prize;
        private int giveUp;

        StealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!thieves() || hasLoot() || getRandom().nextInt(reducedTickDelay(10)) != 0) return false;
            prize = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12.0, 4.0, 12.0),
                    i -> i.isAlive() && !i.getItem().isEmpty() && !i.hasPickUpDelay() && getSensing().hasLineOfSight(i)).stream()
                .min(Comparator.comparingDouble(SnowballGoblin.this::distanceToSqr)).orElse(null);
            return prize != null && getNavigation().moveTo(prize, 1.35);
        }

        @Override
        public boolean canContinueToUse() {
            return prize != null && prize.isAlive() && !hasLoot() && giveUp > 0;
        }

        @Override
        public void start() {
            giveUp = 120;
        }

        @Override
        public void stop() {
            prize = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            giveUp--;
            if (prize == null) return;
            getLookControl().setLookAt(prize);
            if (giveUp % 8 == 0) getNavigation().moveTo(prize, 1.35);
            if (distanceToSqr(prize) < 1.7 && level() instanceof ServerLevel level) steal(level, prize);
        }
    }
}

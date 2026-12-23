package dev.frostbound.entity.animal;

import dev.frostbound.keeper.IceBound;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.registry.ModEffects;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Festive Llama (spec section 8): the caravan hauler. Once chested it always carries fifteen slots, and no blizzard or
 * ice magic can slow it down. Lead one and the rest of the festive llamas fall in behind it.
 */
public class FestiveLlama extends Llama implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int stride;

    public FestiveLlama(EntityType<? extends FestiveLlama> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Llama.createAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new FestiveCaravanGoal());
    }

    @Override
    public int getInventoryColumns() {
        return hasChest() ? 5 : 0;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.SLOWNESS) && !effect.is(ModEffects.CHILLED) && super.canBeAffected(effect);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected @Nullable Llama makeNewLlama() {
        return ModEntities.FESTIVE_LLAMA.get().create(level(), EntitySpawnReason.BREEDING);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        super.performRangedAttack(target, power);
        triggerAnim("action", "spit");
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        if (++stride % 3 == 0) playSound(MobSounds.SLEIGH_BELLS.get(), 0.12F, 1.35F + getRandom().nextFloat() * 0.1F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FestiveLlama>("loop", 4, test -> IceBound.holds(this) ? PlayState.STOP : test.setAndContinue(IDLE)));
        controllers.add(new AnimationController<FestiveLlama>("action", 1, test -> PlayState.STOP)
            .triggerableAnim("spit", RawAnimation.begin().thenPlay("attack.spit")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** Vanilla's caravan goal only recognises the two vanilla llama types, so festive llamas queue up by themselves. */
    private class FestiveCaravanGoal extends Goal {
        private static final int LONGEST = 9;
        private int repath;

        FestiveCaravanGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isLeashed() || inCaravan()) return false;
            Optional<FestiveLlama> leader = level().getEntitiesOfClass(FestiveLlama.class, getBoundingBox().inflate(9.0, 4.0, 9.0),
                    l -> l != FestiveLlama.this && !l.hasCaravanTail() && places(l) > 0 && places(l) < LONGEST).stream()
                .min(Comparator.comparingInt((FestiveLlama l) -> l.isLeashed() ? 1 : 0).thenComparingDouble(FestiveLlama.this::distanceToSqr));
            if (leader.isEmpty() || distanceToSqr(leader.get()) < 4.0) return false;
            joinCaravan(leader.get());
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            Llama head = getCaravanHead();
            return head != null && head.isAlive() && places(head) > 0 && distanceToSqr(head) < 676.0;
        }

        @Override
        public void stop() {
            leaveCaravan();
        }

        @Override
        public void tick() {
            Llama head = getCaravanHead();
            if (head == null || isLeashed()) return;
            getLookControl().setLookAt(head, 10.0F, getMaxHeadXRot());
            double distance = distanceTo(head);
            if (--repath <= 0 && distance > 3.0) {
                repath = 5;
                getNavigation().moveTo(head, distance > 8.0 ? 2.6 : 2.0);
            } else if (distance <= 2.5) {
                getNavigation().stop();
            }
        }

        /** How many llamas stand between this one and the hand holding the lead, itself included; 0 if nobody leads. */
        private int places(Llama llama) {
            Llama at = llama;
            for (int i = 1; i <= LONGEST; i++) {
                if (at.isLeashed()) return i;
                at = at.getCaravanHead();
                if (at == null) return 0;
            }
            return 0;
        }
    }
}

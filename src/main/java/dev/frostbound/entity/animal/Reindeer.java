package dev.frostbound.entity.animal;

import dev.frostbound.keeper.IceBound;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.MobTags;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.gear.WinterGear;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Reindeer (spec section 8): herds of the Gift Tundra and Frosted Pine Valley. Won over with snow lichen or carrots,
 * then saddled and ridden. They keep their footing on ice, outrun horses on snow and clear snowdrifts in stride. A tame
 * one wears a belled collar. One in fifty is born with a red nose that really glows.
 */
public class Reindeer extends AbstractHorse implements GeoEntity {
    private static final EntityDataAccessor<Boolean> RED_NOSE = SynchedEntityData.defineId(Reindeer.class, EntityDataSerializers.BOOLEAN);
    private static final int RED_NOSE_ODDS = 50;
    private static final float SNOW_SPEED = 1.45F;
    /** Ordinary ground friction; anything slicker is brought back to this. */
    private static final float SURE_FOOTED = 0.6F;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation GRAZE = RawAnimation.begin().thenPlay("misc.graze");
    private static final RawAnimation LEAP = RawAnimation.begin().thenPlayAndHold("move.leap");
    private static final RawAnimation JINGLE = RawAnimation.begin().thenLoop("move.jingle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int airTicks;
    private int stride;

    public Reindeer(EntityType<? extends Reindeer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes()
            .add(Attributes.MAX_HEALTH, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.JUMP_STRENGTH, 0.8);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(20 + random.nextInt(9));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.22 + random.nextDouble() * 0.05);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.7 + random.nextDouble() * 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(RED_NOSE, false);
    }

    @Override
    protected void addBehaviourGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(MobTags.REINDEER_FOOD), false));
    }

    // ------------------------------------------------------------------------------------------------------- red nose
    public boolean hasRedNose() {
        return entityData.get(RED_NOSE);
    }

    public void setRedNose(boolean red) {
        entityData.set(RED_NOSE, red);
    }

    /** Light the air around the nose. The glow block fades by itself once the reindeer has moved on. */
    private void lightTheWay(ServerLevel level) {
        BlockPos nose = BlockPos.containing(getEyePosition().add(getLookAngle().multiply(1, 0, 1).scale(0.6)));
        if (level.getBlockState(nose).isAir()) level.setBlock(nose, MobItems.REINDEER_GLOW.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---------------------------------------------------------------------------------------------------- snow running
    public boolean onSnow() {
        return level().getBlockState(blockPosition()).is(WinterGear.SNOWSHOE_SURFACES)
            || level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).is(WinterGear.SNOWSHOE_SURFACES);
    }

    @Override
    protected float getRiddenSpeed(Player controller) {
        return super.getRiddenSpeed(controller) * (onSnow() ? SNOW_SPEED : 1.0F);
    }

    @Override
    public float maxUpStep() {
        return Math.max(super.maxUpStep(), getControllingPassenger() instanceof Player && onSnow() ? 1.5F : 1.0F);
    }

    /** Cancel out slippery ground: scale friction so ice grips like grass. Runs on both sides because riders steer. */
    private void keepFooting() {
        BlockPos below = getBlockPosBelowThatAffectsMyMovement();
        float slip = level().getBlockState(below).getFriction(level(), below, this);
        double modifier = slip > SURE_FOOTED ? (1.0 - SURE_FOOTED) / Math.max(0.001, 1.0 - slip) : 1.0;
        AttributeInstance friction = getAttribute(Attributes.FRICTION_MODIFIER);
        if (friction != null && Math.abs(friction.getBaseValue() - modifier) > 1.0E-3) friction.setBaseValue(modifier);
    }

    @Override
    public void aiStep() {
        keepFooting();
        super.aiStep();
        airTicks = onGround() || isInWater() ? 0 : airTicks + 1;
        if (tickCount % 4 == 0 && hasRedNose() && level() instanceof ServerLevel level) lightTheWay(level);
    }

    // --------------------------------------------------------------------------------------------------------- taming
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean openInventory = !isBaby() && isTamed() && player.isSecondaryUseActive();
        if (!isVehicle() && !openInventory && !held.isEmpty()) {
            if (isFood(held)) return fedFood(player, held);
            if (!isTamed()) {
                makeMad();
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(MobTags.REINDEER_FOOD);
    }

    @Override
    protected boolean handleEating(Player player, ItemStack stack) {
        boolean used = false;
        boolean treat = stack.is(Items.GOLDEN_CARROT);
        if (getHealth() < getMaxHealth()) {
            healNaturally(treat ? 8.0F : 4.0F);
            used = true;
        }
        if (isBaby() && !isAgeLocked()) {
            if (!level().isClientSide()) ageUp(60);
            used = true;
        }
        if (!isTamed()) {
            if (!level().isClientSide()) {
                boolean won = treat || getRandom().nextInt(3) == 0;
                if (won) tameWithName(player);
                else level().broadcastEntityEvent(this, (byte) 6);
            }
            used = true;
        } else if (!isBaby() && getAge() == 0 && !isInLove()) {
            if (!level().isClientSide()) setInLove(player);
            used = true;
        }
        if (used && !isSilent()) {
            level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.HORSE_EAT, getSoundSource(), 1.0F, 1.1F);
        }
        return used;
    }

    @Override
    public boolean canMate(Animal partner) {
        return partner != this && partner instanceof Reindeer other && canParent() && other.canParent();
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Reindeer calf = ModEntities.REINDEER.get().create(level, EntitySpawnReason.BREEDING);
        if (calf != null) {
            calf.randomizeAttributes(getRandom());
            boolean nosy = hasRedNose() || partner instanceof Reindeer other && other.hasRedNose();
            calf.setRedNose(getRandom().nextInt(nosy ? 4 : RED_NOSE_ODDS) == 0);
        }
        return calf;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData groupData) {
        randomizeAttributes(level.getRandom());
        setRedNose(level.getRandom().nextInt(RED_NOSE_ODDS) == 0);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("RedNose", hasRedNose());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setRedNose(input.getBooleanOr("RedNose", false));
    }

    // --------------------------------------------------------------------------------------------------------- sounds
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        if (isTamed() && ++stride % 2 == 0) {
            playSound(MobSounds.SLEIGH_BELLS.get(), isVehicle() ? 0.35F : 0.2F, 0.95F + getRandom().nextFloat() * 0.1F);
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return MobSounds.voice(this, "ambient");
    }

    @Override
    protected @Nullable SoundEvent getAngrySound() {
        return MobSounds.voice(this, "hurt");
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return MobSounds.voice(this, "hurt");
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return MobSounds.voice(this, "death");
    }

    // ------------------------------------------------------------------------------------------------------ animation
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Reindeer>("loop", 4, test ->
            IceBound.holds(this) ? PlayState.STOP : test.setAndContinue(airTicks > 3 ? LEAP : isEating() ? GRAZE : IDLE)));
        controllers.add(new AnimationController<Reindeer>("bells", 2, test -> {
            if (!isTamed() || walkAnimation.speed() < 0.15F) return PlayState.STOP;
            return test.setAndContinue(JINGLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}

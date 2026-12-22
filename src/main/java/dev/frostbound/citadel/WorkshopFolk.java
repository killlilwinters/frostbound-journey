package dev.frostbound.citadel;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.MobSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What Santa and his elves have in common: they talk, they trade once they are free, and the king's soldiers leave them be. */
public abstract class WorkshopFolk extends AbstractVillager implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private long restockedOn;

    protected WorkshopFolk(EntityType<? extends WorkshopFolk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    static boolean freed(ServerLevel level) {
        return FrostboundWorldData.get(level.getServer()).isSantaRescued();
    }

    /** Speaks to one player, the way players do in chat. */
    void say(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(), Component.translatable(key, args)));
        makeSound(getAmbientSound());
    }

    // --------------------------------------------------------------------------------------------------------- trading
    /** What to say or do instead of trading; null opens the menu. */
    protected abstract @Nullable InteractionResult answer(ServerLevel level, ServerPlayer player);

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || hand != InteractionHand.MAIN_HAND) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level) || !(player instanceof ServerPlayer guest)) return InteractionResult.SUCCESS;
        InteractionResult answer = answer(level, guest);
        if (answer != null) return answer;
        long today = FrostboundServerEvents.currentDay(level.getServer());
        if (today != restockedOn) {
            restockedOn = today;
            getOffers().forEach(MerchantOffer::resetUses);
        }
        if (getOffers().isEmpty()) return InteractionResult.CONSUME;
        setTradingPlayer(player);
        openTradingScreen(player, getDisplayName(), 1);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override public boolean showProgressBar() { return false; }
    @Override public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) { return null; }
    @Override public boolean removeWhenFarAway(double distSqr) { return false; }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), 3 + getRandom().nextInt(4)));
        }
    }

    // ---------------------------------------------------------------------------------------------------------- voices
    @Override protected @Nullable SoundEvent getAmbientSound() { return MobSounds.voice(this, "ambient"); }
    @Override protected SoundEvent getTradeUpdatedSound(boolean valid) { return valid ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.VILLAGER_NO; }
    @Override public SoundEvent getNotifyTradeSound() { return MobSounds.SLEIGH_BELLS.get(); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        SoundEvent own = MobSounds.voice(this, "hurt");
        return own == null ? SoundEvents.VILLAGER_HURT : own;
    }

    @Override
    protected SoundEvent getDeathSound() {
        SoundEvent own = MobSounds.voice(this, "death");
        return own == null ? SoundEvents.VILLAGER_DEATH : own;
    }

    // ----------------------------------------------------------------------------------------------------------- data
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("RestockedOn", restockedOn);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        restockedOn = input.getLongOr("RestockedOn", 0L);
    }

    // ------------------------------------------------------------------------------------------------------ animation
    /** Runs on the client: read synced data only. */
    protected RawAnimation loop() { return IDLE; }

    protected abstract String[] gestures();

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<WorkshopFolk>("loop", 5, test -> test.setAndContinue(loop())));
        AnimationController<WorkshopFolk> action = new AnimationController<>("action", 3, test -> PlayState.STOP);
        for (String gesture : gestures()) action.triggerableAnim(gesture, RawAnimation.begin().thenPlay("misc." + gesture));
        controllers.add(action);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

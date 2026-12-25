package dev.frostbound.entity.golem;

import dev.frostbound.keeper.IceBound;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.village.VillageGuards;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveBackToVillageGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.DefendVillageTargetGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Nutcracker Golem (spec section 8): Santa's royal guard, a clockwork soldier at iron-golem scale with a candy-striped
 * halberd. It sweeps crowds, brings the halberd down on strong targets, and salutes the friends who built it. Repair it
 * with iron or clockwork scrap.
 */
public class NutcrackerGolem extends IronGolem implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final float SCRAP_REPAIR = 20.0F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int nextSalute = 40;

    public NutcrackerGolem(EntityType<? extends NutcrackerGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes()
            .add(Attributes.MAX_HEALTH, 120.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27)
            .add(Attributes.ARMOR, 6.0)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new HeavyAttackGoal<>(this, 1.0, List.of(
            new HeavyAttackGoal.Move("swing", 9, 16, 0.0, 2.6, 0, 5, this::sweep),
            new HeavyAttackGoal.Move("slam", 11, 20, 0.0, 3.0, 100, 4, this::slam))));
        goalSelector.addGoal(2, new MoveBackToVillageGoal(this, 0.6, false));
        goalSelector.addGoal(4, new GolemRandomStrollInVillageGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new DefendVillageTargetGoal(this));
        targetSelector.addGoal(2, new HurtByTargetGoal(this));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false,
            (target, level) -> target instanceof Enemy && !(target instanceof Creeper)));
    }

    private void sweep(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.HEAVY_SWING.get(), 1.0F, 1.1F);
        HeavyAttacks.sweep(level, this, 3.0, 160.0F, 14.0F, 1.0, v -> {});
    }

    private void slam(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 1.4F, 1.2F);
        HeavyAttacks.slam(level, this, HeavyAttacks.inFrontOf(this, 2.4), 2.6, 20.0F, 0.4, 0.0F, v -> {});
    }

    /** Snap to attention: played when the golem is built and when a friend walks up. */
    public void salute() {
        nextSalute = tickCount + 1200;
        triggerAnim("action", "salute");
        playSound(MobSounds.CLOCKWORK_WIND.get(), 1.0F, 1.0F);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 200 == 7) VillageGuards.showUp(level, this);
        if (tickCount % 20 != 0 || tickCount < nextSalute || getTarget() != null) return;
        Player friend = level.getNearestPlayer(this, 6.0);
        if (friend != null && !friend.isSpectator() && getSensing().hasLineOfSight(friend)) salute();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.CLOCKWORK_SCRAP.get()) && getHealth() < getMaxHealth()) {
            if (level() instanceof ServerLevel level) {
                heal(SCRAP_REPAIR);
                held.consume(1, player);
                level.sendParticles(ParticleTypes.WAX_ON, getX(), getY(0.6), getZ(), 8, 0.5, 0.7, 0.5, 0.0);
                playSound(MobSounds.CLOCKWORK_WIND.get(), 1.0F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return MobSounds.voice(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        SoundEvent own = MobSounds.voice(this, "hurt");
        return own == null ? super.getHurtSound(source) : own;
    }

    @Override
    protected SoundEvent getDeathSound() {
        SoundEvent own = MobSounds.voice(this, "death");
        return own == null ? super.getDeathSound() : own;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD.stepSound().orElseThrow().value(), 0.9F, 0.7F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<NutcrackerGolem>("loop", 4, test -> IceBound.holds(this) ? PlayState.STOP : test.setAndContinue(IDLE)));
        controllers.add(new AnimationController<NutcrackerGolem>("action", 2, test -> PlayState.STOP)
            .triggerableAnim("swing", RawAnimation.begin().thenPlay("attack.swing"))
            .triggerableAnim("slam", RawAnimation.begin().thenPlay("attack.slam"))
            .triggerableAnim("salute", RawAnimation.begin().thenPlay("misc.salute")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}

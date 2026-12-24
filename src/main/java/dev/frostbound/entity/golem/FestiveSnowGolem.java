package dev.frostbound.entity.golem;

import dev.frostbound.keeper.IceBound;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.entity.projectile.PackedSnowball;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Festive Snow Golem (spec section 8): a vanilla snow golem in a hat and scarf, or built around a Carved Holiday
 * Pumpkin. 24 HP, rain-proof, and its rapid packed snowballs do real damage. Feed it snowballs to patch it up.
 */
public class FestiveSnowGolem extends SnowGolem implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final float REPAIR = 3.0F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public FestiveSnowGolem(EntityType<? extends FestiveSnowGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new RangedAttackGoal(this, 1.2, 12, 14.0F));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0, 1.0E-5F));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Player.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, (target, level) -> target instanceof Enemy));
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean readyForShearing() {
        return false;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel level)) return;
        triggerAnim("action", "throw");
        PackedSnowball ball = new PackedSnowball(level, this, new ItemStack(Items.SNOWBALL)).strength(2.0F + getRandom().nextInt(2), 0.35F, 40);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.12;
        Projectile.spawnProjectileUsingShoot(ball, level, ItemStack.EMPTY, dx, target.getY(0.6) - ball.getY() + arc, dz, 1.9F, 5.0F);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 1.0F, 0.9F + getRandom().nextFloat() * 0.4F);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SNOWBALL) && getHealth() < getMaxHealth()) {
            if (level() instanceof ServerLevel level) {
                heal(REPAIR);
                held.consume(1, player);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), getX(), getY(0.6), getZ(), 10, 0.3, 0.4, 0.3, 0.02);
                playSound(SoundEvents.SNOW.placeSound().orElseThrow().value(), 1.0F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FestiveSnowGolem>("loop", 4, test -> IceBound.holds(this) ? PlayState.STOP : test.setAndContinue(IDLE)));
        controllers.add(new AnimationController<FestiveSnowGolem>("action", 1, test -> PlayState.STOP)
            .triggerableAnim("throw", RawAnimation.begin().thenPlay("attack.throw")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}

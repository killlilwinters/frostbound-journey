package dev.frostbound.wild.parish;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.Frostbound;
import dev.frostbound.wild.Rooted;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Hands of ice round somebody's ankles. Whoever they hold cannot take a step and cannot jump, but can look round, strike and be struck. They never pull anybody anywhere. If the ones they belong to are gone, or whoever they held is
 * somewhere else or in danger, they let go: this is the only place where that is done, and it is done whenever this is removed, for whatever reason.
 */
public class ColdGrasp extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> WHOM = SynchedEntityData.defineId(ColdGrasp.class, EntityDataSerializers.INT);
    static final Identifier HELD = Frostbound.id("cold_grasp");
    static final int LONGEST = 70, PULLS = 4;
    private static final RawAnimation IDLE = RawAnimation.begin().thenPlay("misc.rise").thenLoop("misc.idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable LivingEntity victim;
    private @Nullable Pallbearers whose;
    private int pulled;

    public ColdGrasp(EntityType<? extends ColdGrasp> type, Level level) { super(type, level); }

    ColdGrasp(ServerLevel level, Pallbearers whose, LivingEntity victim) {
        this(ParishLife.COLD_GRASP.get(), level);
        this.whose = whose;
        this.victim = victim;
        entityData.set(WHOM, victim.getId());
        setPos(victim.position());
        weigh(victim, Attributes.MOVEMENT_SPEED, true);
        weigh(victim, Attributes.JUMP_STRENGTH, true);
        Rooted.by(victim, HELD, this);
        victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
        victim.needsSync = true;
    }

    private static void weigh(LivingEntity one, Holder<Attribute> what, boolean on) {
        var trait = one.getAttribute(what);
        if (trait == null) return;
        if (on) trait.addOrUpdateTransientModifier(new AttributeModifier(HELD, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else trait.removeModifier(HELD);
    }

    @Nullable LivingEntity victim() { return victim; }

    /** They are to be cold and no more than that: whoever burns, drowns, is stuck in something or falls has to be able to get away. */
    private static boolean danger(LivingEntity one) { return one.isOnFire() || one.isInLava() || one.isUnderWater() || one.isInWall() || one.isInPowderSnow || one.fallDistance > 1; }

    /** Whoever strikes at the coffin while they are held gets a finger loose. True if that was the last one. */
    boolean pull() { return ++pulled >= PULLS; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(WHOM, 0); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (level().getEntity(entityData.get(WHOM)) instanceof LivingEntity one) setPos(one.position());
            return;
        }
        if (victim == null || whose == null || !victim.isAlive() || victim.isRemoved() || victim.level() != level || !whose.isAlive() || whose.isRemoved() || whose.level() != level || tickCount > LONGEST
            || victim.distanceToSqr(whose) > 6 * 6 || !whose.canAttack(victim) || danger(victim)) {
            discard();
            return;
        }
        setPos(victim.position());
        if (tickCount % 5 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 2, 0.3, 0.2, 0.3, 0);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (victim != null && !level().isClientSide()) {
            weigh(victim, Attributes.MOVEMENT_SPEED, false);
            weigh(victim, Attributes.JUMP_STRENGTH, false);
            if (!isRemoved()) {
                playSound(ParishLife.LET_GO.get(), 0.9F, 1);
                if (level() instanceof ServerLevel level) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + 0.35, getZ(), 24, 0.3, 0.2, 0.3, 0.05);      // they break
            }
        }
        super.remove(reason);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<ColdGrasp>("grasp", 0, test -> test.setAndContinue(IDLE))); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}

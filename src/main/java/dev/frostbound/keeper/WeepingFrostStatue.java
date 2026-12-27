package dev.frostbound.keeper;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.core.Gaze;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.LegionMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A chorister of the abbey who was singing when the door opened. While anybody looks it is a block of ice, and only a pickaxe leaves a mark on it. When nobody does, it comes
 * nearer, without a sound, and stands differently each time they turn round. It cannot be told from the mourners of stone beside it until then.
 */
public class WeepingFrostStatue extends LegionMob {
    public enum Stance { WEEPING, PRAYING, TURNING, REACHING, ONE_ARM, OVER }

    private static final double EYES = 40.0;
    /** How near somebody must come before one that nobody has called takes notice. */
    private static final double NOTICE = 13.0;
    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(WeepingFrostStatue.class, EntityDataSerializers.BYTE);
    private static final RawAnimation[] POSES = java.util.Arrays.stream(Stance.values()).map(s -> looping("pose." + s.name().toLowerCase(java.util.Locale.ROOT))).toArray(RawAnimation[]::new);

    private boolean seen = true;
    /** Ticks it still stands after a blow, so that whoever was struck can turn round. */
    private int spent;
    private int nextStance;
    /** The hour at which one that only visits is gone again, or 0. */
    private long until;

    public WeepingFrostStatue(EntityType<? extends WeepingFrostStatue> type, Level level) {
        super(type, level);
        xpReward = 10;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 36.0)
            .add(Attributes.MOVEMENT_SPEED, 0.36)
            .add(Attributes.ARMOR, 6.0)
            .add(Attributes.ATTACK_DAMAGE, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(STANCE, (byte) 0);
    }

    public Stance stance() {
        return Stance.values()[Math.clamp(entityData.get(STANCE), 0, Stance.values().length - 1)];
    }

    public void stance(Stance stance) {
        entityData.set(STANCE, (byte) stance.ordinal());
    }

    /** It does not belong here and stays only for so long. It goes when nobody is looking. */
    public void visit(int ticks) { until = level().getGameTime() + ticks; }

    /** True as long as somebody has it in view. */
    public boolean isSeen() { return seen; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
    }

    @Override protected void addIdleGoals() {}
    @Override protected double rallyRadius() { return 0.0; }

    @Override
    protected boolean notices(LivingEntity target) {
        return distanceToSqr(target) <= NOTICE * NOTICE;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || !level().isClientSide() && (seen || spent > 0);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level && isAlive()) {
            boolean before = seen;
            seen = watched(level);
            if (spent > 0) spent--;
            if (seen || spent > 0) {
                getNavigation().stop();
                setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
                if (!before && getTarget() != null && distanceTo(getTarget()) < 12) playSound(MobSounds.ICE_SHATTER.get(), 0.25F, 1.7F);
            } else if (until > 0 && level.getGameTime() >= until) {
                crumble(level);
                return;
            } else strike();
        }
        super.tick();
    }

    /** Takes another stance while nobody can see it. */
    private void strike() {
        if (tickCount < nextStance) return;
        nextStance = tickCount + 12;
        LivingEntity target = getTarget();
        boolean other = getId() % 2 == 0;
        if (target == null) {
            if (stance() != Stance.PRAYING && stance() != Stance.WEEPING) stance(other ? Stance.PRAYING : Stance.WEEPING);
            return;
        }
        double far = distanceTo(target);
        stance(far < 3.4 ? Stance.OVER : far < 8 ? other ? Stance.REACHING : Stance.ONE_ARM : Stance.TURNING);
    }

    private boolean watched(ServerLevel level) {
        Vec3 middle = position().add(0, 1.2, 0);
        for (ServerPlayer player : level.players()) {
            if (Gaze.sees(player, middle, EYES, 62) && player.hasLineOfSight(this)) return true;
        }
        return false;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        spent = 26;
        stance(Stance.OVER);
        if (hurt && target instanceof LivingEntity victim) {
            playSound(MobSounds.ICE_SHATTER.get(), 1.2F, 0.7F);
            ChilledEffect.apply(victim, 6, 1, this);
        }
        return hurt;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_FALL)) return false;
        boolean pick = source.getWeaponItem() != null && source.getWeaponItem().is(ItemTags.PICKAXES);
        if (pick) damage *= 2.0F;
        else if (seen) {
            damage *= 0.12F;
            playSound(dev.frostbound.citadel.CitadelSounds.vanilla("block.glass.hit"), 0.9F, 0.7F);
        }
        return super.hurtServer(level, source, damage);
    }

    /** Falls to pieces, with nobody to blame for it. */
    void crumble(ServerLevel level) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), getX(), getY(0.5), getZ(), 60, 0.3, 0.7, 0.3, 0.1);
        playSound(MobSounds.ICE_SHATTER.get(), 1.4F, 0.9F);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Stance", stance().ordinal());
        if (until > 0) output.putLong("Until", until);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        stance(Stance.values()[Math.clamp(input.getIntOr("Stance", 0), 0, Stance.values().length - 1)]);
        until = input.getLongOr("Until", 0L);
    }

    @Override public boolean removeWhenFarAway(double distSqr) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}

    /** It cries only while it believes itself alone. Whoever hears it has just looked the wrong way. */
    @Override
    protected net.minecraft.sounds.@org.jspecify.annotations.Nullable SoundEvent getAmbientSound() {
        return seen || spent > 0 ? null : super.getAmbientSound();
    }

    @Override public int getAmbientSoundInterval() { return 260; }

    /** It dies as what it is: no toppling over, no red. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level) crumble(level);
    }

    @Override
    protected RawAnimation loop() {
        return POSES[stance().ordinal()];
    }

    @Override
    public boolean armsBusy() {
        return true;
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {}
}

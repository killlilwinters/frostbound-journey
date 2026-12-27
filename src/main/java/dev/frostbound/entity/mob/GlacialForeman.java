package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.works.WorksData;
import dev.frostbound.works.WorksKeeper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Glacial Foreman: the Frost King's own overseer, who came into the works through a pipe. As long as he wears his ice, most of a blow glances off. Steam takes it from him for ten
 * seconds, and he knows it: there are four taps in his wing, and it is worth luring him in front of one.
 */
public class GlacialForeman extends FrostBrute {
    private static final EntityDataAccessor<Boolean> ARMOURED = SynchedEntityData.defineId(GlacialForeman.class, EntityDataSerializers.BOOLEAN);
    /** What is left of a blow that hits the ice, and how long he stands without it. */
    static final float GLANCE = 0.3F;
    static final int BARE = 200;

    private final BossBar bar = new BossBar(this, BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10, 34);
    private int bareUntil, glanced;
    private boolean measured;

    public GlacialForeman(EntityType<? extends GlacialForeman> type, Level level) {
        super(type, level);
        xpReward = 80;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FrostBrute.createAttributes()
            .add(Attributes.MAX_HEALTH, 200.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ARMOURED, true);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9));
    }

    @Override
    protected List<HeavyAttackGoal.Move> moves() {
        List<HeavyAttackGoal.Move> all = new ArrayList<>(super.moves());
        all.add(new HeavyAttackGoal.Move("frost_slam", 27, 44, 0.0, 6.5, 240, 5, this::frostSlam));
        return all;
    }

    /** The whole hammer, from as high as it goes. It is slow, and everybody within seven blocks should be somewhere else by then. */
    private void frostSlam(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 2.6F, 0.6F);
        Vec3 impact = HeavyAttacks.inFrontOf(this, 2.4);
        HeavyAttacks.slam(level, this, impact, 7.0, 15.0F, 0.75, 6.0F, v -> ChilledEffect.apply(v, 8, 2, this));
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x + Math.cos(a) * 6.6, impact.y + 0.3, impact.z + Math.sin(a) * 6.6, 3, 0.1, 0.3, 0.1, 0.05);
        }
    }

    // ------------------------------------------------------------------------------------------------------- the ice
    public boolean armoured() { return entityData.get(ARMOURED); }

    /** Steam, or anything else that thaws, has got him. */
    public void steamed(ServerLevel level) {
        bareUntil = tickCount + BARE;
        if (!armoured() || !isAlive()) return;
        entityData.set(ARMOURED, false);
        bar.colour(BossEvent.BossBarColor.RED);
        triggerAnim("action", "stagger");
        playSound(MobSounds.FOREMAN_BARE.get(), 1.8F, 0.9F);
        addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY(0.65), getZ(), 90, 0.8, 0.8, 0.8, 0.1);
    }

    private void freeze(ServerLevel level) {
        entityData.set(ARMOURED, true);
        bar.colour(BossEvent.BossBarColor.BLUE);
        playSound(MobSounds.FOREMAN_FREEZE.get(), 1.6F, 0.8F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.6), getZ(), 60, 0.9, 0.9, 0.9, 0.02);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!armoured() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        boolean hurt = super.hurtServer(level, source, damage * GLANCE);
        if (hurt) {
            playSound(MobSounds.FOREMAN_ARMOUR.get(), 1.0F, 0.9F + getRandom().nextFloat() * 0.2F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY(0.7), getZ(), 8, 0.6, 0.5, 0.6, 0.05);
            if (source.getEntity() instanceof ServerPlayer player && glanced++ % 12 == 3) player.sendOverlayMessage(Component.translatable("message.frostbound.works.armour"));
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bar.tick(level);
        if (!armoured()) {
            if (tickCount >= bareUntil) freeze(level);
            else if (tickCount % 6 == 0) level.sendParticles(ParticleTypes.DRIPPING_WATER, getX(), getY(0.7), getZ(), 5, 0.6, 0.6, 0.6, 0);
        }
    }

    /** The more come for him, the longer he stands: he is measured against them when he first sees one. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (measured || getTarget() == null || !(level() instanceof ServerLevel level)) return;
        measured = true;
        int party = Math.clamp(level.getPlayers(p -> p.closerThan(this, 48) && !p.isCreative() && !p.isSpectator()).size(), 1, 8);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(150 + 50.0 * party);
        setHealth(getMaxHealth());
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !dead;
        super.die(source);
        if (first && level() instanceof ServerLevel level) WorksKeeper.beaten(level, this, WorksData.Step.THAWED);
    }

    // ----------------------------------------------------------------------------------------------------------- data
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.lose(player);
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        bar.clear();
    }

    @Override public boolean removeWhenFarAway(double distSqr) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Measured", measured);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        measured = input.getBooleanOr("Measured", false);
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        super.addActions(action);
        action.triggerableAnim("frost_slam", once("attack.frost_slam")).triggerableAnim("stagger", once("misc.stagger"));
    }
}

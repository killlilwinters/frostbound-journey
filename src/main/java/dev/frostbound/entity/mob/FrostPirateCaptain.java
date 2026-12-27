package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.isle.IsleModule;
import dev.frostbound.isle.LampCradleBlock;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Captain Frostbeard, who took the star out of the sky for his lamp. A broad cut with the cutlass for whoever stands before him, a wave of ice along the ground for whoever keeps away
 * (it can be jumped), and for whoever looks elsewhere a step through the fog that ends behind their back. Half beaten, he whistles for the watch.
 */
public class FrostPirateCaptain extends Spectre {
    private static final RawAnimation HUNT = looping("move.hunt");
    /** From further away than this nothing that is shot at him finds more than fog. */
    private static final double SIGHT = 26;
    private static final int WAVE = 13;

    private final BossBar bar = new BossBar(this, BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_6, 44, Component.translatable("entity.frostbound.frost_pirate_captain.title")).music();
    private final List<Wave> waves = new ArrayList<>();
    private boolean measured;
    private int called, busyUntil, idle;

    /** A crest of ice on its way along the ground. */
    private static final class Wave {
        final Vec3 from, along;
        final Set<UUID> struck = new HashSet<>();
        double gone;
        double floor;

        Wave(Vec3 from, Vec3 along) {
            this.from = from;
            this.along = along;
            floor = from.y;
        }
    }

    public FrostPirateCaptain(EntityType<? extends FrostPirateCaptain> type, Level level) {
        super(type, level);
        xpReward = 120;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 180.0).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.ARMOR, 8.0).add(Attributes.ATTACK_DAMAGE, 7.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new WhistleGoal());
        goalSelector.addGoal(2, new FogDashGoal());
        goalSelector.addGoal(3, new HeavyAttackGoal<>(this, 1.15, List.of(
            new HeavyAttackGoal.Move("cleave", 12, 22, 0.0, 2.6, 24, 10, this::cleave),
            new HeavyAttackGoal.Move("broadside", 16, 30, 1.5, 12.0, 130, 7, this::broadside))) {
            @Override protected void begun(Move move, LivingEntity target) { busyUntil = tickCount + move.length(); }
        });
    }

    @Override protected double rallyRadius() { return 30.0; }

    // ------------------------------------------------------------------------------------------------- how he fights
    private void cleave(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.HEAVY_SWING.get(), 1.2F, 1.35F);
        HeavyAttacks.sweep(level, this, 3.0, 150.0F, 10.0F, 0.8, v -> ChilledEffect.apply(v, 7, 1, this));
        Vec3 edge = HeavyAttacks.inFrontOf(this, 1.7);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, edge.x, getY(0.55), edge.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, edge.x, getY(0.5), edge.z, 14, 0.8, 0.3, 0.8, 0.05);
    }

    private void broadside(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 1.8F, 0.85F);
        Vec3 along = target.position().subtract(position()).multiply(1, 0, 1);
        waves.add(new Wave(position(), along.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, yBodyRot) : along.normalize()));
    }

    /** The crest goes on by most of a block each tick, wider and wider, up steps and down them, until it comes to a wall or an edge. */
    private void roll(ServerLevel level) {
        waves.removeIf(w -> {
            w.gone += 0.85;
            Vec3 crest = w.from.add(w.along.scale(1.0 + w.gone));
            double floor = floor(level, crest.x, w.floor, crest.z);
            if (Double.isNaN(floor) || w.gone > WAVE) return true;
            w.floor = floor;
            double half = 0.9 + w.gone * 0.3;
            var ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
            for (double s = -half; s <= half; s += 0.8) {
                double x = crest.x - w.along.z * s, z = crest.z + w.along.x * s, y = floor(level, x, floor, z);
                if (Double.isNaN(y)) continue;
                level.sendParticles(ice, x, y + 0.25, z, 5, 0.25, 0.3, 0.25, 0.1);
                level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.5, z, 1, 0.2, 0.3, 0.2, 0.03);
                BlockPos at = BlockPos.containing(x, y + 0.05, z);
                BlockState shards = MobItems.FROST_SHARDS.get().defaultBlockState();
                if (getRandom().nextInt(3) == 0 && level.getBlockState(at).isAir() && shards.canSurvive(level, at)) level.setBlock(at, shards, Block.UPDATE_ALL);
            }
            if ((int) (w.gone / 0.85) % 3 == 0) level.playSound(null, crest.x, floor, crest.z, MobSounds.ICE_SHATTER.get(), getSoundSource(), 0.9F, 0.6F + getRandom().nextFloat() * 0.15F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(crest, crest).inflate(half + 1, 2, half + 1), v -> v != this && v.isAlive() && !v.isAlliedTo(this) && canAttack(v))) {
                Vec3 to = victim.position().subtract(crest);
                double ahead = Math.abs(to.x * w.along.x + to.z * w.along.z), aside = Math.abs(to.z * w.along.x - to.x * w.along.z), over = victim.getY() - floor;
                if (ahead > 1.0 || aside > half + 0.3 || over > 0.75 || over < -1.5 || !w.struck.add(victim.getUUID())) continue;
                DamageSource source = level.damageSources().mobAttack(this);
                if (!victim.hurtServer(level, source, 9.0F)) continue;
                ChilledEffect.apply(victim, 9, 2, this);
                victim.knockback(0.7, -w.along.x, -w.along.z, source, 9.0F);
            }
            return false;
        });
    }

    /** Where the ground is at a place, not more than a step and a half above or below; no number if there is none, or a wall. */
    private static double floor(ServerLevel level, double x, double near, double z) {
        for (double y : new double[]{near, near + 1, near - 1, near - 2}) {
            BlockPos at = BlockPos.containing(x, y - 0.05, z);
            var under = level.getBlockState(at).getCollisionShape(level, at);
            if (!under.isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) return at.getY() + under.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() != null && source.getDirectEntity() != source.getEntity() && distanceToSqr(source.getEntity()) > SIGHT * SIGHT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.6), getZ(), 12, 0.3, 0.6, 0.3, 0.03);
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bar.tick(level);
        roll(level);
        idle = getTarget() == null ? idle + 1 : 0;
        if (idle > 300 && idle % 20 == 0 && getHealth() < getMaxHealth()) heal(getMaxHealth() / 40);                             // whoever runs away has to begin again
        if (idle > 1200) { measured = false; called = 0; }
    }

    /** The more come for him, the longer he stands: he is measured against them when he first sees one. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (measured || getTarget() == null || !(level() instanceof ServerLevel level)) return;
        measured = true;
        float whole = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(180 + 75.0 * (party(level) - 1));
        setHealth(getMaxHealth() * whole);
    }

    private int party(ServerLevel level) { return Math.clamp(level.getPlayers(p -> p.closerThan(this, 64) && !p.isCreative() && !p.isSpectator()).size(), 1, 8); }

    /** With him the ward on the lamp goes. */
    @Override
    public void die(DamageSource source) {
        boolean first = !dead;
        super.die(source);
        if (!first || !(level() instanceof ServerLevel level)) return;
        LampCradleBlock.release(level, blockPosition(), 128);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.5), getZ(), 90, 0.8, 1.0, 0.8, 0.06);
        Advances.grant(level.getPlayers(p -> p.closerThan(this, 64) && !p.isSpectator()), "last_watch");
    }

    // ---------------------------------------------------------------------------------------------------------- goals
    /** Six ticks to turn into fog, six more to come out of it behind somebody's back, and then the point of the cutlass. */
    private class FogDashGoal extends Goal {
        private int timer, readyAt = 60;

        FogDashGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || tickCount < readyAt || tickCount < busyUntil || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target)) return false;
            double far = distanceTo(target);
            return far > 4 && far < 30 && getRandom().nextInt(reducedTickDelay(far > 12 ? 10 : 30)) == 0;
        }

        @Override public boolean canContinueToUse() { return timer < 30; }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = 0;
            readyAt = tickCount + (getHealth() < getMaxHealth() / 2 ? 80 : 130) + getRandom().nextInt(40);
            getNavigation().stop();
            fog(true);
            triggerAnim("action", "fog");
            playSound(IsleModule.DASH.get(), 1.5F, 0.9F);
        }

        @Override
        public void stop() { fog(false); }

        @Override
        public void tick() {
            timer++;
            LivingEntity target = getTarget();
            if (!(level() instanceof ServerLevel level)) return;
            if (timer < 12 && timer % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.4), getZ(), 6, 0.35, 0.6, 0.35, 0.01);
            if (target == null) {
                if (timer < 12) timer = 30;
                return;
            }
            if (timer < 17) {
                getLookControl().setLookAt(target, 180.0F, 60.0F);
                float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0F;
                setYRot(yaw);
                setYBodyRot(yaw);
                setYHeadRot(yaw);
            }
            switch (timer) {
                case 6 -> {
                    Vec3 behind = footing(level, target.position(), target.getYRot() + 180.0F, 2.3);
                    if (behind != null) drift(level, behind);
                    triggerAnim("action", "unfog");
                }
                case 12 -> {
                    fog(false);
                    triggerAnim("action", "lunge");
                }
                case 18 -> {
                    playSound(MobSounds.HEAVY_SWING.get(), 1.0F, 1.6F);
                    HeavyAttacks.sweep(level, FrostPirateCaptain.this, 2.6, 80.0F, 8.0F, 0.5, v -> ChilledEffect.apply(v, 6, 1, FrostPirateCaptain.this));
                }
                default -> {}
            }
        }
    }

    /** The bosun's pipe on his chest. Once at half his strength, and once more near the end if there are many against him. */
    private class WhistleGoal extends Goal {
        private int timer;

        WhistleGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (getTarget() == null || tickCount < busyUntil || isFog()) return false;
            float left = getHealth() / getMaxHealth();
            return left < 0.5F && called == 0 || left < 0.2F && called == 1 && level() instanceof ServerLevel level && party(level) > 2;
        }

        @Override public boolean canContinueToUse() { return timer < 36; }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = 0;
            called++;
            busyUntil = tickCount + 36;
            getNavigation().stop();
            triggerAnim("action", "whistle");
        }

        @Override
        public void tick() {
            timer++;
            if (timer == 8) playSound(IsleModule.WHISTLE.get(), 3.0F, 0.97F + getRandom().nextFloat() * 0.06F);
            if (timer != 24 || !(level() instanceof ServerLevel level)) return;
            int party = party(level);
            if (getRandom().nextInt(3) == 0) for (int i = 0; i < 1 + party / 3; i++) answer(level, ModEntities.FROST_WRAITH.get(), i);
            else for (int i = 0; i < 2 + getRandom().nextInt(2) + party / 4; i++) answer(level, ModEntities.FROST_CORSAIR.get(), i);
        }

        private void answer(ServerLevel level, EntityType<? extends LegionMob> type, int i) {
            Vec3 at = footing(level, position(), yBodyRot + 120.0F + 70.0F * i, 3.5);
            if (at == null || !(type.create(level, EntitySpawnReason.MOB_SUMMONED) instanceof LegionMob mate)) return;
            mate.snapTo(at.x, at.y, at.z, getYRot(), 0);
            mate.finalizeSpawn(level, level.getCurrentDifficultyAt(mate.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
            if (hasHome()) mate.setHomeTo(getHomePosition(), 16);
            level.addFreshEntityWithPassengers(mate);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 26, 0.35, 0.7, 0.35, 0.03);
            if (getTarget() != null) mate.setTarget(getTarget());
        }
    }

    // ----------------------------------------------------------------------------------------------------------- data
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IsleModule.GLACIAL_CUTLASS.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);                                                                                // his loot table has it
    }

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
        output.putInt("Called", called);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        measured = input.getBooleanOr("Measured", false);
        called = input.getIntOr("Called", 0);
    }

    // ----------------------------------------------------------------------------------------------------- animation
    @Override protected RawAnimation loop() { return isAggressive() ? HUNT : IDLE; }

    @Override public boolean armsBusy() { return true; }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        for (String move : List.of("cleave", "lunge", "broadside")) action.triggerableAnim(move, once("attack." + move));
        for (String move : List.of("whistle", "fog", "unfog")) action.triggerableAnim(move, once("misc." + move));
    }
}

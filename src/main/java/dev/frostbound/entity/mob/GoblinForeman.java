package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.works.WorksData;
import dev.frostbound.works.WorksKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Goblin Foreman: has the run of the conveyor floor and the wrench of the works in his fist. He throws three at a time, and twice in a fight he puts the whistle to his lips and
 * the night shift comes out from between the crates.
 */
public class GoblinForeman extends SnowballGoblin {
    private static final int VOLLEY = 3, GAP = 6;
    private final BossBar bar = new BossBar(this, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS, 30);
    private @Nullable LivingEntity mark;
    private int shots, shotAt, whistles;

    public GoblinForeman(EntityType<? extends GoblinForeman> type, Level level) {
        super(type, level);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 70.0)
            .add(Attributes.MOVEMENT_SPEED, 0.34)
            .add(Attributes.ATTACK_DAMAGE, 2.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.35)
            .add(Attributes.SCALE, 1.5)
            .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    /** He has people for that. */
    @Override protected boolean thieves() { return false; }

    @Override protected double rallyRadius() { return 30.0; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        triggerAnim("action", "volley");
        mark = target;
        shots = VOLLEY;
        shotAt = tickCount + 4;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bar.tick(level);
        if (shots > 0 && tickCount >= shotAt) {
            shots--;
            shotAt += GAP;
            if (mark != null && mark.isAlive() && mark.level() == level) pelt(level, mark, 5.0F);
        }
        if (getTarget() != null && isAlive() && getHealth() < getMaxHealth() * (2 - whistles) / 3) whistle(level);
    }

    private void whistle(ServerLevel level) {
        whistles++;
        shots = 0;
        triggerAnim("action", "whistle");
        playSound(MobSounds.FOREMAN_WHISTLE.get(), 2.0F, 1.0F);
        LivingEntity target = getTarget();
        int come = 2 + level.getPlayers(p -> p.closerThan(this, 32) && !p.isCreative() && !p.isSpectator()).size();
        for (int tries = 0; tries < 60 && come > 0; tries++) {
            BlockPos at = blockPosition().offset(getRandom().nextInt(15) - 7, getRandom().nextInt(3) - 1, getRandom().nextInt(15) - 7);
            if (!level.getBlockState(at.below()).isCollisionShapeFullBlock(level, at.below()) || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) continue;
            SnowballGoblin help = ModEntities.SNOWBALL_GOBLIN.get().spawn(level, at, EntitySpawnReason.REINFORCEMENT);
            if (help == null) continue;
            level.sendParticles(ParticleTypes.POOF, help.getX(), help.getY(0.5), help.getZ(), 12, 0.3, 0.4, 0.3, 0.03);
            if (target != null) help.setTarget(target);
            come--;
        }
        for (SnowballGoblin goblin : level.getEntitiesOfClass(SnowballGoblin.class, getBoundingBox().inflate(30, 10, 30))) {
            if (target != null && goblin.getTarget() == null) goblin.setTarget(target);
            goblin.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0), this);
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !dead;
        super.die(source);
        if (first && level() instanceof ServerLevel level) WorksKeeper.beaten(level, this, WorksData.Step.GOBLINS);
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
        output.putInt("Whistles", whistles);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        whistles = input.getIntOr("Whistles", 0);
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        super.addActions(action);
        action.triggerableAnim("volley", once("attack.volley")).triggerableAnim("whistle", once("misc.whistle"));
    }
}

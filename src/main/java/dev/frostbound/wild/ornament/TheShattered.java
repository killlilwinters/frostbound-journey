package dev.frostbound.wild.ornament;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A glazier's man. They had sent him up here for blue glass, and he looked into one of the great baubles a little too long on the night when it froze. What it showed is still walking about, with the panes on its back.
 *
 * <p>It folds up, and then every crack in it opens, and there are five of it in a ring ({@link MirrorRing}). Whoever walks out between two of them comes in again on the other side. Four are only glass: they carry the
 * blade in the wrong hand, leave no trace in the snow and do not breathe. The fifth one is he.
 */
public class TheShattered extends WildMonster {
    static final Act SPLIT = Act.still("misc.split", 26), RISE = Act.still("misc.rise", 18), RING = Act.looping("misc.ring", 100, true), RING_BACK = Act.looping("misc.ring_back", 100, true), CLOSE = Act.still("misc.close", 38), BROKEN = Act.still("misc.broken", 50), SWING = Act.moving("attack.swing", 16);
    private static final EntityDataAccessor<Boolean> IMAGE = SynchedEntityData.defineId(TheShattered.class, EntityDataSerializers.BOOLEAN);

    private @Nullable MirrorRing ring;
    private Vec3 middle = Vec3.ZERO;

    public TheShattered(EntityType<? extends TheShattered> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SPLIT, RISE, RING, RING_BACK, CLOSE, BROKEN, SWING}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(IMAGE, false);
    }

    /** Only a picture of it. */
    public boolean isImage() { return entityData.get(IMAGE); }

    @Nullable MirrorRing ring() { return ring; }

    void ring(@Nullable MirrorRing ring) { this.ring = ring; }

    /** The game makes everything visible that has just come into the world. The pictures would be there before the real one, and one would know it by that. */
    @Override
    protected void updateInvisibilityStatus() {
        super.updateInvisibilityStatus();
        if (acts().is(RISE) && acts().gone() < MirrorRing.HIDDEN) setInvisible(true);
    }

    /** It goes round, one way or the other. */
    boolean circles() { return acts().is(RING) || acts().is(RING_BACK); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(SWING);
            }
        });
    }

    // ------------------------------------------------------------------------- the attack
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 10 == 0 && far > 6 && far < 81 && Math.abs(target.getY() - getY()) < 4 && !target.isPassenger() && hasLineOfSight(target);
    }

    /** There has to be room for at least four of it round the one it means. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || isImage() || ring != null || MirrorRing.places(level, this, target.position(), 0).size() < 4) return false;
        middle = target.position();
        acts().start(SPLIT);
        playSound(OrnamentLife.CRACK.get(), 1.0F, 0.8F);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == SPLIT) {
            if (target != null && target.isAlive()) {
                getLookControl().setLookAt(target);
                if (gone < 16 && target.distanceToSqr(this) < 144) middle = target.position();                      // from here on it stays where it is
            }
            if (gone % 4 == 0) Blows.ring(level, middle, MirrorRing.RADIUS, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), 30);
            if (gone == 9 || gone == 15) playSound(OrnamentLife.CRACK.get(), 0.8F, 1 + gone * 0.03F);
        } else if (act == SWING && gone == 8) {
            for (LivingEntity victim : Blows.before(this, 2.6, 110)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 1, position(), 0.3);
        } else if (ring != null) ring.tick(level, act, gone);
    }

    /** There has to be somebody it is meant for: in the ring, or at least near it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == SPLIT) return near(position(), 14);
        return ring == null || act == CLOSE || ring.holds() || near(middle, MirrorRing.RADIUS + 2.5);
    }

    private boolean near(Vec3 at, double far) {
        LivingEntity target = getTarget();
        return target != null && target.isAlive() && target.level() == level() && target.distanceToSqr(at) < far * far;
    }

    /** Nobody is left to play this with: it is one again. */
    @Override
    protected void letItBe() {
        if (ring != null && !isImage() && level() instanceof ServerLevel level) ring.dissolve(level);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SPLIT) {
            MirrorRing made = new MirrorRing(this, middle);
            if (made.open(level)) ring = made;
        } else if (act == RISE && ring != null) ring.go();
        else if (act == CLOSE && ring != null) ring.dissolve(level);
    }

    /** A picture of it, to stand in the ring with it. Nothing about it is different that is not meant to be. */
    @Nullable TheShattered image(ServerLevel level, MirrorRing of) {
        TheShattered one = OrnamentLife.THE_SHATTERED.get().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (one == null) return null;
        one.entityData.set(IMAGE, true);
        one.setNoAi(true);
        one.setHealth(getHealth());
        one.setCustomName(getCustomName());
        one.ring = of;
        return one;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isImage()) {
            if (source.getEntity() == null || ring == null) return false;
            ring.burst(level, this, source.getEntity());
            return true;
        }
        boolean hurt = super.hurtServer(level, source, acts().is(BROKEN) ? amount * 1.5F : amount);
        if (hurt && ring != null && source.getEntity() != null && isAlive()) {
            ring.dissolve(level);
            acts().start(BROKEN);
            playSound(OrnamentLife.SHATTER.get(), 1.0F, 0.7F);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isImage() || !(level() instanceof ServerLevel)) return;
        if (ring == null || ring.isOver()) discard();                                                             // nothing is left of a picture when there is nobody before the mirror
    }

    /** Saved in the very moment in which nobody could see it, it would never be seen again. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (ring == null && tickCount % 20 == 0 && isInvisible() && !hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)) setInvisible(false);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (ring != null && !isImage() && level() instanceof ServerLevel level) ring.dissolve(level);
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (ring != null && !isImage() && level() instanceof ServerLevel level) ring.dissolve(level);
        super.die(source);
    }

    @Override public boolean shouldBeSaved() { return !isImage() && super.shouldBeSaved(); }
    @Override public boolean isPushable() { return ring == null && super.isPushable(); }
    @Override public boolean removeWhenFarAway(double distance) { return !isImage() && super.removeWhenFarAway(distance); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { if (!isImage()) playSound(OrnamentLife.STEP.get(), 0.3F, 0.9F + random.nextFloat() * 0.2F); }
    @Override protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() { return isImage() ? null : super.getAmbientSound(); }
}

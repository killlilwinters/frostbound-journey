package dev.frostbound.wild.musicbox;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.tinsel.Footing;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The first dancer the toymaker carved for the big box. Once she came down beside the beat, and he put another one in her place and her in a drawer. The drawer froze shut, and she froze to what she stands on. It is
 * nobody who winds her up now.
 *
 * <p>While her tune plays she turns, and whatever is thrown or struck at her comes back at whoever did it, though never harder than she would have hit them herself. So one gets out of her way and listens. The tune gets
 * slower, and lower, and stops, and then she hangs there and can be hit twice as well as before; and while the key in her back turns by itself one can knock the spring loose again. If she runs into a wall or a tree on
 * the way the music is over at once.
 */
public class FrozenPrima extends WildMonster {
    static final Act START = Act.still("attack.start", 24), SPIN = Act.still("attack.spin", 130), DOWN = Act.still("attack.down", 70), WIND = Act.still("attack.wind", 44),
        RATTLE = Act.still("attack.rattle", 50), CHOP = Act.still("attack.chop", 14);
    /** For so long the tune plays as it should. The rest of the act it gets slower: all of it is one act, because nobody who is turning can pass from one into the next without a jolt. */
    static final int PLAYS = 100;
    private static final EntityDataAccessor<Boolean> WOUND = SynchedEntityData.defineId(FrozenPrima.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation UNWOUND = RawAnimation.begin().thenLoop("misc.unwound");
    /** How far her hand gets, how fast she drifts, by how many degrees a tick she can change her way. */
    static final double REACH = 1.9, DRIFT = 0.17;
    private static final float BENDS = 3.5F;
    /** So often at most does one turn hit the same one, with so much of her strength, and so many ticks lie between. */
    private static final int HITS = 4, BETWEEN = 20;
    private static final double SWEEP = 0.5;
    /** So much pain while the key turns, and the spring runs back. */
    static final float LOOSE = 5;
    /** What her cylinder plays, one note in four ticks, in half tones above the lowest one of a note block. The tune goes round and round. */
    private static final int[] TUNE = {18, 13, 9, 20, 13, 9, 21, 16, 13, 20, 16, 11, 18, 14, 11, 16, 14, 9, 17, 13, 8, 13, 8, 5};
    /** When the last notes come, and how much too low they are. */
    private static final int[] LAST = {0, 5, 11, 18, 26};

    private final Map<LivingEntity, int[]> swept = new HashMap<>();
    private float goes, pain;
    private int blocked, idle;

    public FrozenPrima(EntityType<? extends FrozenPrima> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
    }

    @Override protected Act[] repertoire() { return new Act[] {START, SPIN, DOWN, WIND, RATTLE, CHOP}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(WOUND, true);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override public boolean canUse() { return isWound() && super.canUse(); }
            @Override public boolean canContinueToUse() { return isWound() && super.canContinueToUse(); }

            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(CHOP);
            }
        });
    }

    /** Is there anything left in her spring? */
    public boolean isWound() { return entityData.get(WOUND); }

    void wound(boolean wound) { entityData.set(WOUND, wound); }

    /** Does the tune play? Then nothing gets at her. */
    public boolean turns() { return acts().is(SPIN); }

    @Override protected RawAnimation loop() { return isWound() ? IDLE : UNWOUND; }

    // ------------------------------------------------------------------------- the tune
    @Override protected boolean ready(LivingEntity target) { return isWound() && distanceToSqr(target) < 7 * 7 && Math.abs(target.getY() - getY()) < 2 && hasLineOfSight(target); }

    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || acts().busy()) return false;
        if (!isWound()) {
            acts().start(WIND);
            return true;
        }
        LivingEntity target = getTarget();
        if (target == null || !ready(target)) return false;
        face(target);
        acts().start(START);
        return true;
    }

    void face(LivingEntity target) {
        goes = yaw(target);
        setYRot(goes);
        yBodyRot = yHeadRot = goes;
    }

    private float yaw(LivingEntity target) { return (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90; }

    private void pluck(int tone, float loud, float flat) { playSound(MusicBoxLife.PLUCK.get(), loud, (float) Math.pow(2, (tone - 12 - flat) / 12.0)); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == START) {
            if (gone == 4 || gone == 10 || gone == 17) playSound(MusicBoxLife.CLICK.get(), 1, 0.7F + gone * 0.03F);
            if (gone % 4 == 2) Blows.ring(level, position(), REACH, ParticleTypes.SNOWFLAKE, 20);                        // this is how far her hand gets
            if (gone == 21) {
                playSound(MusicBoxLife.WHIRL.get(), 1, 1);
                ice(level, 20);
            }
        } else if (act == SPIN && gone < PLAYS) {
            if (gone == 0) {
                swept.clear();
                blocked = 0;
            }
            if (gone % 4 == 0) pluck(TUNE[gone / 4 % TUNE.length], 1, 0);
            if (gone % 5 == 0) Blows.ring(level, position(), REACH, ParticleTypes.SNOWFLAKE, 8);
            drift(level, DRIFT * Math.min(1, (gone + 1) / 7.0));                                                      // brass on ice: it takes a moment to get going
            if (acts().is(SPIN)) sweep(level);
        } else if (act == SPIN) {
            int late = gone - PLAYS;
            for (int k = 0; k < LAST.length; k++) if (LAST[k] == late) pluck(TUNE[(25 + k) % TUNE.length], 1 - k * 0.1F, 1 + k * 1.6F);
            drift(level, DRIFT * (1 - late / (double) (SPIN.ticks() - PLAYS)));
            if (late < 16 && acts().is(SPIN)) sweep(level);
        } else if (act == DOWN) {
            if (gone == 0) playSound(MusicBoxLife.RUN_DOWN.get(), 1, 1);
            if (gone == 8) playSound(MusicBoxLife.CLICK.get(), 0.8F, 0.5F);
        } else if (act == WIND) {
            if (gone == 8 || gone == 18 || gone == 28 || gone == 38) playSound(MusicBoxLife.CLICK.get(), 1.2F, 0.6F + gone * 0.012F);
        } else if (act == RATTLE) {
            if (gone < 26 && gone % 4 == 0) playSound(MusicBoxLife.RATTLE.get(), 1, 1.5F - gone * 0.03F);
            if (gone < 20 && gone % 3 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.2, getZ(), 3, 0.2, 0.2, 0.2, 0.2);
        } else if (act == CHOP && gone == 7) {
            for (LivingEntity one : Blows.before(this, 2.5, 110)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.7);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == START) acts().start(SPIN);
        else if (act == SPIN) stopped();
        else if (act == DOWN) {
            pain = 0;
            acts().start(WIND);
        } else if (act == WIND) wound(true);
    }

    private void stopped() {
        wound(false);
        idle = 0;
        acts().start(DOWN);
    }

    /** Over the ground toward whoever she is after, in a wide curve. She does not leave the ground; and if she runs into something solid it is over. */
    private void drift(ServerLevel level, double fast) {
        LivingEntity target = getTarget();
        boolean after = target != null && target.isAlive();
        if (after) goes = Mth.approachDegrees(goes, yaw(target), BENDS);
        Vec3 step = Vec3.directionFromRotation(0, goes).scale(fast), next = position().add(step);
        if (!after || distanceToSqr(target) < 1.4) step = Vec3.ZERO;                                                  // with nobody to go to she turns on the spot, and right through somebody she does not go
        else if (Footing.near(level, BlockPos.containing(next.x, getY() + 0.1, next.z), 1, 2, 2) == null && !level.noCollision(this, getBoundingBox().move(0, -0.2, 0))
            && level.noCollision(this, getBoundingBox().move(step.scale(2)))) step = Vec3.ZERO;                         // an edge
        Vec3 was = position();
        move(MoverType.SELF, step.add(0, -0.15, 0));
        if (tickCount % 9 == 0) playSound(MusicBoxLife.GLIDE.get(), 0.6F, 1);
        if (tickCount % 3 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.02, 0.4, 0.02);
        blocked = step.lengthSqr() > 0.01 && position().subtract(was).horizontalDistanceSqr() < step.lengthSqr() * 0.2 ? blocked + 1 : 0;
        if (blocked < 3) return;
        playSound(MusicBoxLife.JAM.get(), 1, 1);
        ice(level, 12);
        stopped();
    }

    private void ice(ServerLevel level, int how) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + 0.2, getZ(), how, 0.4, 0.1, 0.4, 0.1);
    }

    private void sweep(ServerLevel level) {
        for (LivingEntity one : Blows.around(this, position(), REACH - 0.3, 2.2)) {
            int[] had = swept.computeIfAbsent(one, k -> new int[] {0, -BETWEEN});
            if (had[0] >= HITS || tickCount - had[1] < BETWEEN || !hasLineOfSight(one)) continue;
            if (!Blows.strike(level, this, one, SWEEP, position(), 0.9)) continue;
            had[0]++;
            had[1] = tickCount;
        }
    }

    /** In the air she cannot turn. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return fallDistance < 1.5 && super.goesOn(level, act, gone); }

    // ------------------------------------------------------------------------- what comes back
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity by = source.getDirectEntity();
        if (turns() && by != null) {
            if (by instanceof LivingEntity one && one != this && !Blows.ownSide(one) && !source.is(DamageTypes.THORNS)) back(level, one, amount);
            return false;                                                                                           // an arrow has been turned round before it got here
        }
        boolean hurt = super.hurtServer(level, source, acts().is(DOWN) || acts().is(RATTLE) ? amount * 1.5F : amount);
        if (hurt && isAlive() && acts().is(WIND) && (pain += amount) >= LOOSE) {
            pain = 0;
            idle = 0;
            acts().start(RATTLE);
        }
        return hurt;
    }

    /** One's own blow, but never a harder one than hers. */
    private void back(ServerLevel level, LivingEntity one, float amount) {
        float most = (float) getAttributeValue(Attributes.ATTACK_DAMAGE), comes = Math.min(amount, most);
        DamageSource source = damageSources().mobAttack(this);
        if (one.hurtServer(level, source, comes)) {
            one.knockback(1.0, getX() - one.getX(), getZ() - one.getZ(), source, comes);
            one.needsSync = true;
        }
        ring(level, one.position().add(0, one.getBbHeight() * 0.6, 0));
    }

    private void ring(ServerLevel level, Vec3 from) {
        playSound(MusicBoxLife.THROWN_BACK.get(), 1, 1);
        Vec3 at = position().add(0, 1.2, 0), to = from.subtract(at).normalize().scale(0.7);
        level.sendParticles(ParticleTypes.CRIT, at.x + to.x, at.y + to.y, at.z + to.z, 8, 0.1, 0.1, 0.1, 0.3);
    }

    /** Back to whoever has shot it, and slowly enough that one can step aside. */
    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        if (!turns()) return super.deflection(projectile);
        return (thrown, by, random, power) -> {
            Entity owner = thrown.getOwner();
            Vec3 was = thrown.getDeltaMovement(), at = thrown.position();
            double fast = Math.clamp(was.length() * 0.6, 0.6, 1.1);
            Vec3 to = owner != null && owner != this && !(thrown instanceof ThrownTrident) ? owner.getEyePosition().subtract(at) : was.scale(-1);
            double far = to.length(), ticks = far / fast;
            thrown.setDeltaMovement(to.normalize().scale(fast).add(0, owner == null ? 0 : Math.min(0.5, thrown.getGravity() * ticks * 0.5), 0));
            thrown.needsSync = true;
            if (thrown instanceof AbstractArrow arrow) {
                arrow.setCritArrow(false);
                arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6 / fast);                        // an arrow hurts by its speed, and by what the bow has given it
            }
            if (level() instanceof ServerLevel level) ring(level, at);
        };
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isWound() || acts().busy() || !onGround()) idle = 0;
        else if (++idle > 40) perform(level);                                                                       // it is nobody who does it
        if (!acts().busy() && !getNavigation().isDone() && tickCount % 11 == 0 && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) playSound(MusicBoxLife.GLIDE.get(), 0.5F, 0.9F);
    }

    @Override public boolean isPushable() { return !turns() && super.isPushable(); }

    /** She has no feet. */
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("wound", isWound() && !turns());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        wound(input.getBooleanOr("wound", true));
    }

}

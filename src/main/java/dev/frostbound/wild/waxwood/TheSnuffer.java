package dev.frostbound.wild.waxwood;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.tinsel.Footing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It was his round, every evening at ten: all of them out, except the nine for the harbor. He is still on it, and has forgotten the nine. Each light that he puts out burns on in his lamp, and he grows with it; and then he
 * takes the cone off its hook and claps it over somebody, as if they were a candle too. For as long as it stands there he leans toward it with his whole weight, and points the pole at it, and what comes out of the wick of
 * a candle that has been put out runs from the one to the other.
 *
 * <p>What he has taken can be had back. Every light that is lit again, and every new one before his nose, makes him smaller, hurts him and spoils whatever he is about. What nobody lights again comes back by itself:
 * {@link Snuffed} keeps the list.
 */
public class TheSnuffer extends WildMonster {
    static final Act SWEEP = Act.still("attack.sweep", 16), SNUFF = Act.still("attack.snuff", 38), FLING = Act.still("attack.fling", 20), PRESS = Act.looping("attack.press", 160, true), FETCH = Act.still("attack.fetch", 20),
        MISSED = Act.still("misc.missed", 44), RECOIL = Act.still("misc.recoil", 28);
    /** So many lights fit into his lamp. */
    static final int MOST = 5;
    /** How near a new light has to be. */
    static final double DAZZLED = 8;
    private static final EntityDataAccessor<Integer> LIGHTS = SynchedEntityData.defineId(TheSnuffer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EMPTY_HOOK = SynchedEntityData.defineId(TheSnuffer.class, EntityDataSerializers.BOOLEAN);
    /** How far from a light he stands when he puts it out: as far as his pole reaches, before he has grown. */
    private static final double POLE = 38 / 16.0;
    private static final int REACH = 10;
    /** What a light costs him, and what it takes to make him let go of the bell. */
    private static final float SINGE = 4, ENOUGH = 6;

    private @Nullable BlockPos light;
    private @Nullable SnufferBell bell;
    private int round = 40, idle, dazzled;
    private float suffered;

    public TheSnuffer(EntityType<? extends TheSnuffer> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, strength(0)).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.SCALE, size(0));
    }

    private static double strength(int lights) { return 3 + 0.35 * lights; }

    private static double size(int lights) { return 0.85 + 0.07 * lights; }

    @Override protected Act[] repertoire() { return new Act[] {SWEEP, SNUFF, FLING, PRESS, FETCH, MISSED, RECOIL}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LIGHTS, 0);
        data.define(EMPTY_HOOK, false);
    }

    /** How many burn in his lamp. */
    public int lights() { return entityData.get(LIGHTS); }

    public boolean hookIsEmpty() { return entityData.get(EMPTY_HOOK); }

    @Nullable SnufferBell bell() { return bell; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(SWEEP);
            }
        });
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- his round
    /** The next light that he can get to, on the ground he walks on. What stands on a table or on a wall is safe from him: he does not reach up. */
    boolean goesToALight(ServerLevel level) {
        if (lights() >= MOST || !onGround() || !level.getGameRules().get(GameRules.MOB_GRIEFING)) return false;
        Snuffed all = Snuffed.get(level.getServer());
        double far = POLE * getScale();
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 1, REACH)) {
            if (!all.burns(level, p) || all.isOut(level, p)) continue;
            BlockPos it = p.immutable();
            Vec3 middle = Vec3.atBottomCenterOf(it);
            double to = Math.atan2(getZ() - middle.z, getX() - middle.x);
            for (int k = 0; k < 8; k++) {
                double a = to + (k % 2 == 0 ? 1 : -1) * (k + 1) / 2 * Math.PI / 4;
                Vec3 spot = middle.add(Math.cos(a) * far, 0, Math.sin(a) * far);
                if (!Footing.stands(level, BlockPos.containing(spot.add(0, 0.1, 0)), 3) || !Footing.clear(level, spot.add(0, 1.6, 0), middle.add(0, 0.9, 0), this)) continue;
                if (goThen(spot, middle, 1.0, () -> begin(it))) return true;
                if (++tried == 3) return false;
            }
        }
        return false;
    }

    private void begin(BlockPos it) {
        light = it;
        acts().start(SNUFF);
    }

    private void take(ServerLevel level) {
        if (light == null || !Snuffed.get(level.getServer()).snuff(level, light, getUUID())) return;
        playSound(WaxwoodLife.SNUFF.get(), 1, 1);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, light.getX() + 0.5, light.getY() + 0.5, light.getZ() + 0.5, 8, 0.1, 0.15, 0.1, 0.01);
        has(lights() + 1);
        heal(2);
        playSound(WaxwoodLife.GROW.get(), 0.6F, 0.9F + 0.08F * lights());
    }

    private void has(int lights) {
        entityData.set(LIGHTS, Math.clamp(lights, 0, MOST));
        AttributeInstance hand = getAttribute(Attributes.ATTACK_DAMAGE);
        if (hand != null) hand.setBaseValue(strength(lights()));
    }

    /**
     * One of the lights he had is his no longer, or there is a new one.
     * @param defied somebody has lit it. If it has only come back by itself he is a little smaller, and that is all
     */
    void lost(BlockPos where, boolean defied, @Nullable Player who) {
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        has(lights() - 1);
        if (!defied || dazzled > 0) return;
        dazzled = 15;
        if (light != null && light.equals(where)) light = null;
        errand().forget();
        if (bell != null) bell.back(true);
        playSound(WaxwoodLife.RECOIL.get(), 1, 1);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.6), getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        Vec3 from = Vec3.atCenterOf(where);
        face(from);
        acts().start(RECOIL);
        damageCooldownTime = 0;
        hurtServer(level, who == null ? damageSources().magic() : damageSources().indirectMagic(who, who), SINGE);
        if (isAlive()) knockback(0.35, from.x - getX(), from.z - getZ(), damageSources().magic(), SINGE);
    }

    // ------------------------------------------------------------------------- the bell
    /** Where it leaves the hook, and where it comes back to it: he holds the pole out for it. */
    Vec3 hook(boolean leaves) {
        Vec3 out = Vec3.directionFromRotation(0, yBodyRot).scale(leaves ? 2.45 : 0.92).add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.35));
        return position().add(out.add(0, leaves ? 1.35 : 2.88, 0).scale(getScale()));
    }

    /** The end of the pole while he holds it out toward the bell. */
    private Vec3 tip() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2.35).add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.5)).add(0, 1.6, 0).scale(getScale())); }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 0.8 && far < 100 && !target.isPassenger() && !target.isSleeping() && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !ready(target) || bell != null || Double.isNaN(SnufferBell.ground(level, target.position(), this))) return false;
        face(target.position());
        acts().start(FLING);
        return true;
    }

    /** The pole is long: whoever is right before him makes him take a step back first, if there is ground for it. */
    private void makesRoom(ServerLevel level, LivingEntity target) {
        Vec3 off = position().subtract(target.position()).multiply(1, 0, 1);
        if (off.length() > 2.4) return;
        Vec3 way = off.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, yBodyRot).reverse() : off.normalize();
        if (Footing.stands(level, BlockPos.containing(position().add(way.scale(0.6)).add(0, 0.1, 0)), 3)) move(MoverType.SELF, way.scale(0.12));
    }

    private void fling(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        bell = new SnufferBell(level, this, target);
        level.addFreshEntity(bell);
        entityData.set(EMPTY_HOOK, true);
        playSound(WaxwoodLife.FLING.get(), 1, 1);
    }

    /** It is down. Is anybody under it? */
    void clapped(boolean somebody) {
        suffered = 0;
        if (!somebody) acts().start(MISSED);
    }

    /** It is on its way back. */
    void comes() { if (acts().is(PRESS)) acts().start(FETCH); }

    /** It hangs on its hook again. */
    void fetched() {
        bell = null;
        entityData.set(EMPTY_HOOK, false);
        comes();
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SWEEP) {
            if (gone == 6) playSound(WaxwoodLife.SWISH.get(), 0.8F, 1);
            if (gone == 8) for (LivingEntity one : Blows.before(this, 2.6 * getScale(), 100)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.5);
        } else if (act == SNUFF) {
            if (light != null && gone < 10) {                                                                      // walking is not exact, and the cone is not wide
                Vec3 middle = Vec3.atBottomCenterOf(light), off = position().subtract(middle).multiply(1, 0, 1);
                double wrong = POLE * getScale() - off.length();
                face(middle);
                move(MoverType.SELF, off.normalize().scale(Math.clamp(wrong, -0.12, 0.12)));
            }
            if (gone == 2) playSound(WaxwoodLife.RAISE.get(), 0.7F, 1);
            if (gone == 18) take(level);
        } else if (act == FLING) {
            LivingEntity target = getTarget();
            if (target != null && gone < 15) {
                face(target.position());
                makesRoom(level, target);
            }
            if (gone == 0) playSound(WaxwoodLife.RAISE.get(), 1.2F, 0.8F);
            if (gone == 15) fling(level);
        } else if (act == PRESS && bell != null) {
            Errand.turn(this, bell.position());
            if (gone % 2 == 0 && (bell.state() == SnufferBell.SHUT || bell.state() == SnufferBell.LIFTED)) {
                Vec3 from = tip(), way = bell.position().add(0, 2.4, 0).subtract(from);
                Vec3 at = from.add(way.scale((gone / 2 % 9 + random.nextDouble()) / 9));
                level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, way.x, way.y, way.z, 0.02);
            }
        }
    }

    /** There is nothing to put out where somebody has taken the candle away. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act != SNUFF || gone > 18 || light != null && Snuffed.get(level.getServer()).burns(level, light));
    }

    @Override
    protected void letItBe() {
        light = null;
        if (bell != null) bell.back(true);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SNUFF) light = null;
        else if (act == FLING && bell != null) acts().start(PRESS);
        else if (act == PRESS && bell != null) bell.back(true);
        else if (act == MISSED && bell != null) {
            bell.back(false);
            acts().start(FETCH);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (dazzled > 0) dazzled--;
        if (bell != null && bell.isRemoved()) fetched();
        grow(level);
        LivingEntity target = getTarget();
        idle = target == null ? idle + 1 : 0;
        if (idle == 400 && lights() > 0) Snuffed.get(level.getServer()).release(level, getUUID());                  // nobody is here. It was not ten yet, perhaps
        if (acts().busy() || errand().busy() || --round > 0) return;
        boolean time = target == null ? idle < 400 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 24) : distanceToSqr(target) > 16;
        round = time && goesToALight(level) ? 50 : 60;
        if (idle > 1600) idle = 0;
    }

    /** Slowly, and only where there is room for it. */
    private void grow(ServerLevel level) {
        AttributeInstance size = getAttribute(Attributes.SCALE);
        if (size == null) return;
        double wrong = size(lights()) - size.getBaseValue();
        if (Math.abs(wrong) < 0.001 || wrong > 0 && !level.noCollision(this, getBoundingBox().inflate(0.03, 0, 0.03).expandTowards(0, 0.1, 0).move(0, 0.01, 0))) return;
        size.setBaseValue(size.getBaseValue() + Math.clamp(wrong, -0.012, 0.012));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(MISSED) ? amount * 1.5F : amount);
        if (hurt && bell != null && acts().is(PRESS) && (suffered += amount) >= ENOUGH) bell.back(true);
        return hurt;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            if (bell != null) bell.discard();
            Snuffed.get(level.getServer()).release(level, getUUID());
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        if (bell != null) bell.discard();
        Snuffed.get(level.getServer()).release(level, getUUID());
    }
}

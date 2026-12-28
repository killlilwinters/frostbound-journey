package dev.frostbound.wild.apothecary;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The still from the back room of The Remedy. It used to take the good out of herbs. There are no herbs in there any more, and it takes it out of whoever comes along.
 *
 * <p>It throws two flasks, an amber one and a teal one, so that somebody stands between them ({@link BogDraught}). What goes up there takes some of their strength along ({@link Distilled}), over to the glass in its middle, where
 * everybody can see it. After a while it drinks that. Until then a few blows against the glass are enough, and it all runs back to where it belongs.
 *
 * <p>Out: do not stand where the two meet. Stay so close to it that both come down before its own feet. Or stand apart: it only ever aims at one.
 */
public class BogDistiller extends WildMonster {
    static final Act AMBER = Act.still("draught.amber", 38), TEAL = Act.still("draught.teal", 38), DRAW = Act.still("draught.draw", 40), DRINK = Act.still("draught.drink", 60), SPILL = Act.still("draught.spill", 50), BOIL = Act.still("draught.boil", 60),
        LADLE = Act.moving("attack.ladle", 18);
    private static final EntityDataAccessor<Boolean> LADEN = SynchedEntityData.defineId(BogDistiller.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FULL = RawAnimation.begin().thenLoop("misc.laden");
    /** The tick in which the flask leaves its hand; until how far away the second one is still aimed at the first; how long it keeps what it has drawn; and how many blows the glass stands. */
    static final int LET_GO = 26, KEEPS = 120, STRENGTH = 3;
    static final int WEAK_FOR = 240;
    /** How far beside its victim the first flask comes down, and how far the ladle reaches. */
    static final double BESIDE = 1.2, SPOON = 1.7;
    private static final double PAIR = 4;
    static final float HEALS = 8, ITS_OWN = 8;

    private final List<UUID> taken = new ArrayList<>();
    private boolean teal, answered;
    private int kept, cracks;

    public BogDistiller(EntityType<? extends BogDistiller> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {AMBER, TEAL, DRAW, DRINK, SPILL, BOIL, LADLE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LADEN, false);
    }

    /** Is there something in its glass that is not its own? */
    public boolean isLaden() { return entityData.get(LADEN); }
    @Override protected RawAnimation loop() { return isLaden() ? FULL : IDLE; }

    /** It comes near enough to throw and not nearer. Whoever comes to it gets the ladle. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1, true) {
            @Override
            public void tick() {
                super.tick();
                LivingEntity target = getTarget();
                if (target != null && distanceToSqr(target) < 42 && hasLineOfSight(target)) getNavigation().stop();
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(LADLE);
            }
        });
    }

    // ------------------------------------------------------------------------- the two flasks
    @Override protected int rest() { return answered ? 150 + random.nextInt(40) : 40; }

    @Override protected boolean ready(LivingEntity target) { return !isLaden() && onGround() && distanceToSqr(target) < 13 * 13 && Math.abs(target.getY() - getY()) < 5 && hasLineOfSight(target); }

    /** Half of it: one flask. The second one is always of the other kind. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || isLaden()) return false;
        BogDraught first = first(level, target);
        answered = first != null;
        teal = first != null ? !first.isTeal() : random.nextBoolean();
        acts().start(teal ? TEAL : AMBER);
        return true;
    }

    /** The one that lies there already and waits for its other half. */
    private @Nullable BogDraught first(ServerLevel level, LivingEntity target) {
        for (BogDraught one : level.getEntitiesOfClass(BogDraught.class, target.getBoundingBox().inflate(PAIR, 2.5, PAIR), d -> d.lies() && d.getOwner() == this)) if (one.position().subtract(target.position()).horizontalDistance() < PAIR) return one;
        return null;
    }

    /**
     * The first one comes down beside the victim, on this side or on that, and the second one just as far on the other side: then the victim is in the middle. A puddle always lies in the middle of a block, so it is a block that is looked
     * for; and never one so far from the first that the two would not touch.
     */
    static Vec3 aim(BlockGetter level, Vec3 thrower, Vec3 victim, @Nullable Vec3 first, boolean left) {
        if (first == null) {
            Vec3 way = victim.subtract(thrower).multiply(1, 0, 1), side = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : new Vec3(-way.z, 0, way.x).normalize();
            for (int k = left ? 1 : -1, n = 0; n < 2; n++, k = -k) {
                Vec3 spot = cell(victim.add(side.scale(k * BESIDE)), victim.y);
                if (BogDraught.top(level, spot, 0.7, 1.2) != null) return spot;
            }
            return victim;
        }
        Vec3 opposite = victim.scale(2).subtract(first), best = victim;
        double least = Double.MAX_VALUE;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            Vec3 spot = cell(first.add(x, 0, z), victim.y);
            double apart = spot.subtract(first).horizontalDistance(), off = spot.subtract(opposite).horizontalDistanceSqr();
            if (apart < 1 || apart > BogDraught.TOUCH - 0.1 || off >= least || BogDraught.top(level, spot, 0.7, 1.2) == null) continue;
            least = off;
            best = spot;
        }
        return best;
    }

    private static Vec3 cell(Vec3 at, double y) { return new Vec3(Mth.floor(at.x) + 0.5, y, Mth.floor(at.z) + 0.5); }

    /** Where its right hand is when it lets go. */
    private Vec3 hand() {
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        return position().add(ahead.scale(0.73)).add(-ahead.z * 0.33, 1.7, ahead.x * 0.33);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == AMBER || act == TEAL) {
            if (target != null && gone < LET_GO) Errand.turn(this, target.position());
            if (gone == 8) playSound(ApothecaryLife.TAP.get(), 1, act == TEAL ? 1.15F : 0.95F);
            if (gone != LET_GO || target == null || !target.isAlive()) return;
            BogDraught first = first(level, target);
            playSound(ApothecaryLife.THROW.get(), 1, 1);
            level.addFreshEntity(new BogDraught(level, this, act == TEAL, hand(), aim(level, position(), target.position(), first == null || first.isTeal() == (act == TEAL) ? null : first.position(), random.nextBoolean())));
        } else if (act == DRAW) {
            if (gone == 2) playSound(ApothecaryLife.DRAW.get(), 1.1F, 1);
            if (gone < 30 && gone % 2 == 0) for (UUID id : taken) if (level.getEntity(id) instanceof LivingEntity one) thread(level, one.getBoundingBox().getCenter(), beak(), gone / 2);
        } else if (act == DRINK) {
            if (gone == 14 || gone == 26 || gone == 38) playSound(ApothecaryLife.DRINK.get(), 1, 1);
            if (gone == 46) {                                                                                       // too late. Whoever it belonged to gets over it all the same
                heal(HEALS);
                taken.clear();
                entityData.set(LADEN, false);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.6, getZ(), 6, 0.4, 0.3, 0.4, 0);
            }
        } else if (act == BOIL) {
            if (gone % 14 == 0) playSound(ApothecaryLife.BOIL.get(), 1, 0.9F + gone * 0.004F);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.8, getZ(), 2, 0.3, 0.2, 0.3, 0.06);
        } else if (act == LADLE && gone == 8) for (LivingEntity victim : Blows.before(this, SPOON, 90)) if (hasLineOfSight(victim)) Blows.strike(level, this, victim, 1, position(), 0.4);
    }

    /** Two of its flasks have gone off, and these stood in it. */
    void drawn(ServerLevel level, List<LivingEntity> caught, Vec3 from, boolean keeps) {
        boolean some = false;
        for (LivingEntity one : caught) {
            if (!Blows.strike(level, this, one, 0.8, from, 0)) continue;
            Vec3 now = one instanceof ServerPlayer p ? p.getKnownMovement() : one.getDeltaMovement();
            one.setDeltaMovement(now.x * 0.3, 0.36, now.z * 0.3);                                                       // straight up, and down again where one stood
            one.needsSync = true;
            Blows.chill(one, 4, this);
            if (!keeps || !one.isAlive() || one.hasEffect(Distilled.EFFECT)) continue;
            one.addEffect(new MobEffectInstance(Distilled.EFFECT, WEAK_FOR), this);
            taken.add(one.getUUID());
            some = true;
        }
        if (!some || !isAlive()) return;
        kept = cracks = 0;
        entityData.set(LADEN, true);
        acts().start(DRAW);
    }

    /** It has stood in it itself. */
    void boil(ServerLevel level) {
        giveBack(level);
        playSound(ApothecaryLife.BOIL.get(), 1.4F, 0.8F);
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "own_medicine");
        hurtServer(level, damageSources().magic(), ITS_OWN);
        if (isAlive()) acts().start(BOIL);
    }

    // ------------------------------------------------------------------------- the glass
    private Vec3 beak() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.8)).add(0, 1.75, 0); }

    /** A little warmth on its way from here to there. */
    private static void thread(ServerLevel level, Vec3 from, Vec3 to, int beat) {
        for (int k = 0; k < 4; k++) {
            Vec3 p = from.lerp(to, ((beat * 0.09 + k * 0.25) % 1)).add(0, Mth.sin((float) ((beat * 0.09 + k * 0.25) % 1) * Mth.PI) * 0.5, 0);
            level.sendParticles(new DustParticleOptions(Distilled.COLOR, 1.1F), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!isLaden()) return;
        kept++;
        if (kept % 12 == 0) for (UUID id : taken) if (level.getEntity(id) instanceof LivingEntity one && one.hasEffect(Distilled.EFFECT) && one.distanceToSqr(this) < 24 * 24) thread(level, one.getBoundingBox().getCenter(), beak(), kept / 2);
        if (kept >= KEEPS && !acts().busy() && onGround()) acts().start(DRINK);
    }

    /** What is in the glass goes back to those it came from. */
    private boolean giveBack(ServerLevel level) {
        if (!isLaden()) return false;
        entityData.set(LADEN, false);
        for (UUID id : taken) {
            if (!(level.getEntity(id) instanceof LivingEntity one) || !one.removeEffect(Distilled.EFFECT)) continue;
            one.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60));
            if (one instanceof Player player) WarmthManager.add(player, 10);
            for (int k = 0; k < 6; k++) thread(level, position().add(0, 1.6, 0), one.getBoundingBox().getCenter(), k);
        }
        taken.clear();
        return true;
    }

    /** A blow from behind it cannot see coming, and the glass gives way at once. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(SPILL) || acts().is(BOIL) ? amount * 1.5F : amount);
        if (!hurt || !isAlive() || !isLaden() || source.getDirectEntity() == null) return hurt;
        Vec3 from = source.getSourcePosition() == null ? source.getDirectEntity().position() : source.getSourcePosition(), way = from.subtract(position()).multiply(1, 0, 1).normalize();
        cracks += way.dot(Vec3.directionFromRotation(0, yBodyRot)) < -0.3 ? STRENGTH : 1;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), getX(), getY() + 1.6, getZ(), 8, 0.3, 0.2, 0.3, 0.05);
        if (cracks < STRENGTH) playSound(ApothecaryLife.CRACK.get(), 1, 0.9F + cracks * 0.15F);
        else {
            playSound(ApothecaryLife.SPILL.get(), 1.2F, 1);
            level.sendParticles(new DustParticleOptions(Distilled.COLOR, 1.6F), getX(), getY() + 1.5, getZ(), 26, 0.4, 0.3, 0.4, 0);
            giveBack(level);
            acts().start(SPILL);
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) giveBack(level);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel level) giveBack(level);
        super.remove(reason);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ApothecaryLife.STEP.get(), 0.4F, 1); }
}

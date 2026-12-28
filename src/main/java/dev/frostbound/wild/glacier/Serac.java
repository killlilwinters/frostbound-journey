package dev.frostbound.wild.glacier;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The guides of the glacier piled up ice to mark the way across, set a lantern in the foot and a flag on the top, and tied a rope round it for whoever came last. Then nobody came any more. It still wants to be where the
 * people are, only it never was made for walking.
 *
 * <p>It stands there like any other tower of ice until somebody comes near and the lantern begins to glow. Then it leans back, a crack runs through the ice as far as it is tall ({@link GlacierCrack}), and it falls along
 * it. It bursts: the foot stays, and the three pieces from above ({@link Growler}) shoot away over the ice and come back to stack themselves up again. Whoever strikes one of them drives it off like a curling stone,
 * and it bursts against whatever it hits: a wall, another one, or best of all the foot it belongs to. What is missing makes the tower shorter, and then it does not reach as far.
 *
 * <p>Nothing of this changes a block. The crack, the teeth of ice and the pieces are entities that are never saved, and go with it.
 */
public class Serac extends WildMonster {
    static final Act NOD = Act.moving("attack.nod", 16), TOPPLE = Act.still("attack.topple", 40), HEAVE = Act.still("attack.heave", 26), ALONE = Act.looping("misc.alone", 260, true), STACK = Act.still("misc.stack", 14),
        STRUCK = Act.still("misc.struck", 18);
    /** How tall the pieces are, in sixteenths; HEIGHTS in tools/mobs/wild/aurora_glacier.py. The point at the top is not counted, except when it falls. */
    static final int[] TALL = {14, 13, 12, 10};
    static final int ALL = 0b1110, PIECES = 3;
    /** The tick of its fall on which it makes up its mind where to; from then on one can see it. */
    static final int AIM = 10;
    /** What it costs it when a piece bursts, and when it is hit by one. */
    static final float LOSS = 5, OWN_GOAL = 5;
    private static final int REGROWS = 500;
    private static final EntityDataAccessor<Integer> STANDING = SynchedEntityData.defineId(Serac.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(Serac.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> SLANT = SynchedEntityData.defineId(Serac.class, EntityDataSerializers.FLOAT);

    private final List<Growler> loose = new ArrayList<>();
    private @Nullable GlacierCrack crack;
    private Vec3 way = Vec3.ZERO;
    private int grows = REGROWS;

    public Serac(EntityType<? extends Serac> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 18).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {NOD, TOPPLE, HEAVE, ALONE, STACK, STRUCK}; }

    /** As long as it has no one to go after it does not stir. That is the point of it. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof WaterAvoidingRandomStrollGoal || g instanceof LookAtPlayerGoal || g instanceof RandomLookAroundGoal);
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STANDING, ALL);
        data.define(AWAKE, false);
        data.define(SLANT, 0F);
    }

    // ------------------------------------------------------------------------- how tall it is
    /** Which pieces are on top of the foot, a bit for each. */
    int standing() { return entityData.get(STANDING); }

    boolean has(int piece) { return (standing() & 1 << piece) != 0; }

    boolean awake() { return entityData.get(AWAKE); }

    /** How far the ground rises where it falls, in radians: it comes to lie on it and not in it. */
    float slant() { return entityData.get(SLANT); }

    static double tall(int pieces) {
        double all = TALL[0];
        for (int k = 1; k <= PIECES; k++) if ((pieces & 1 << k) != 0) all += TALL[k];
        return all / 16;
    }

    /** How far it reaches when it lies there. */
    double reach() { return tall(standing()) + (has(3) ? 0.6 : 0.1); }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) { return EntityDimensions.scalable(super.getDefaultDimensions(pose).width(), (float) tall(standing())).withEyeHeight(0.6F); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> what) {
        super.onSyncedDataUpdated(what);
        if (STANDING.equals(what)) refreshDimensions();
    }

    void stands(int pieces) {
        entityData.set(STANDING, pieces);
        refreshDimensions();
    }

    private boolean room(int pieces) {
        AABB up = new AABB(getX() - 0.4, getY() + tall(standing()), getZ() - 0.4, getX() + 0.4, getY() + Math.max(tall(pieces), tall(standing())) + 0.1, getZ() + 0.4);
        return level().noBlockCollision(this, up);
    }

    // ------------------------------------------------------------------------- the fall
    @Override protected int rest() { return 170 + random.nextInt(40); }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = position().subtract(target.position()).horizontalDistance();
        return standing() != 0 && far < reach() + 0.2 && Math.abs(target.getY() - getY()) < 1.6 && hasLineOfSight(target);
    }

    /** There has to be something to fall on, and nothing to fall against. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround() || standing() == 0 || acts().busy()) return false;
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
        if (to.lengthSqr() < 0.01) return false;
        to = to.normalize();
        if (ground(level, to) == null) return false;
        way = to;
        turn();
        entityData.set(SLANT, 0F);
        acts().start(TOPPLE);
        playSound(GlacierLife.GROAN.get(), 1.6F, 1);
        return true;
    }

    /** How high the ground is along this line, every half block, or null if it cannot fall that way: a wall, a hole right before it, or a ceiling. */
    private double @Nullable [] ground(ServerLevel level, Vec3 to) {
        double long_ = reach();
        double[] all = new double[GlacierCrack.STEPS];
        double y = getY();
        for (int k = 0; k < all.length; k++) {
            double d = 0.65 + 0.5 * k;
            all[k] = Double.NaN;
            if (d > long_ + 0.3 || Double.isNaN(y)) continue;
            Vec3 at = position().add(to.scale(d));
            y = Footing.ground(level, at.x, y, at.z, 1, 1);
            if (d < long_ * 0.6 && (Double.isNaN(y) || Math.abs(y - getY()) > 1.6)) return null;
            all[k] = y;
        }
        for (int a = 15; a <= 75; a += 15) for (double r = 1.2; r <= long_; r += 0.8) {
            BlockPos p = BlockPos.containing(getX() + to.x * r * Math.cos(Math.toRadians(a)), getY() + 0.6 + r * Math.sin(Math.toRadians(a)), getZ() + to.z * r * Math.cos(Math.toRadians(a)));
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return null;
        }
        return all;
    }

    private void turn() {
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == TOPPLE) {
            LivingEntity target = getTarget();
            if (gone < AIM && target != null && target.isAlive()) {
                Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.01 && ground(level, to.normalize()) != null) way = to.normalize();
            }
            turn();
            if (gone == AIM) {
                double[] ground = ground(level, way);
                if (ground == null) {
                    acts().stop();
                    return;
                }
                double slant = -0.5;
                for (int k = 0; k < ground.length; k++) if (!Double.isNaN(ground[k])) slant = Math.max(slant, Math.atan2(ground[k] - getY(), 0.65 + 0.5 * k));
                entityData.set(SLANT, (float) slant);
                crack = GlacierCrack.open(level, this, way, ground);
                playSound(GlacierLife.CRACK.get(), 1.2F, 0.9F);
            }
            if (gone == 22) playSound(GlacierLife.GROAN.get(), 1.4F, 1.3F);
            if (gone == 32) playSound(GlacierLife.FALL.get(), 1.4F, 1);
        } else if (act == ALONE) {
            loose.removeIf(Entity::isRemoved);
            if (loose.isEmpty()) acts().stop();
        } else if (act == NOD && gone == 0) playSound(GlacierLife.GRIND.get(), 1, 1.4F);
    }

    /** Somebody has built a wall where the crack runs, or dug the ground away: then it stays up. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (act != TOPPLE || gone <= AIM || ground(level, way) != null); }

    @Override
    protected void letItBe() {
        if (crack != null) crack.discard();
        crack = null;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == TOPPLE) shatter(level);
        else if (act == HEAVE || (act == STACK || act == STRUCK) && !loose.isEmpty()) acts().start(ALONE);
        else if (act == ALONE) for (Growler one : List.copyOf(loose)) one.melt();                                  // whoever has not come back by now is not coming
    }

    private void shatter(ServerLevel level) {
        double long_ = reach();
        int pieces = standing();
        playSound(GlacierLife.CRASH.get(), 2, 1);
        for (LivingEntity one : Blows.around(this, position().add(way.scale(long_ / 2)), long_ / 2 + 1, 2.6)) {
            Vec3 to = one.position().subtract(position());
            double along = to.x * way.x + to.z * way.z, aside = to.x * -way.z + to.z * way.x, wide = one.getBbWidth() / 2;
            if (along < 0.2 || along > long_ + wide || Math.abs(aside) > 0.62 + wide || !clear(one) || !Blows.strike(level, this, one, 1.3, position(), 0)) continue;
            Blows.chill(one, 4, this);
            one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3), this);                                 // it takes a moment to get out from under that
            Vec3 out = new Vec3(-way.z, 0, way.x).scale(aside < 0 ? -0.35 : 0.35);
            Footing.push(level, one, out, Footing.GLIDE * 0.35);
        }
        double at = TALL[0] / 16.0;
        stands(0);
        for (int k = 1; k <= PIECES; k++) {
            if ((pieces & 1 << k) == 0) continue;
            double middle = at + TALL[k] / 32.0;
            at += TALL[k] / 16.0;
            Vec3 place = position().add(way.scale(middle)), off = way.yRot((float) Math.toRadians(k == 1 ? 58 : k == 2 ? -50 : 9));
            double y = Footing.ground(level, place.x, getY(), place.z, 1, 2);
            place = Double.isNaN(y) ? position() : new Vec3(place.x, y + 0.05, place.z);
            Growler one = new Growler(level, this, k, place, off.scale(k == 3 ? 0.5 : 0.42));
            if (!level.noBlockCollision(one, one.getBoundingBox())) one.setPos(position());
            loose.add(one);
            level.addFreshEntity(one);
            level.sendParticles(splinters(), place.x, place.y + 0.4, place.z, 22, 0.4, 0.3, 0.4, 0.15);
        }
        if (crack != null) crack.burst();
        acts().start(HEAVE);
    }

    /** Whoever stands behind a wall has a wall between them and it. */
    private boolean clear(LivingEntity one) {
        return level().clip(new net.minecraft.world.level.ClipContext(position().add(0, 0.9, 0), one.position().add(0, Math.min(0.9, one.getBbHeight() * 0.8), 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    static ParticleOptions splinters() { return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()); }

    // ------------------------------------------------------------------------- the pieces
    List<Growler> loose() { return loose; }

    @Nullable GlacierCrack crack() { return crack; }

    /** Is it this one's turn? What belongs below has to be there first, if it is still coming. */
    boolean waitsFor(int piece) {
        if (acts().is(HEAVE) || acts().is(STACK) || acts().is(STRUCK)) return false;
        for (Growler one : loose) if (!one.isRemoved() && one.piece() < piece) return false;
        return true;
    }

    /** Where the next one goes. */
    Vec3 summit() { return position().add(0, tall(standing()), 0); }

    /** It is up there. False if there is no room for it. */
    boolean take(Growler one) {
        loose.remove(one);
        int more = standing() | 1 << one.piece();
        if (!room(more)) return false;
        stands(more);
        acts().start(STACK);
        playSound(GlacierLife.STACK.get(), 1, 0.8F + 0.1F * one.piece());
        return true;
    }

    /** One of them is no more. */
    void lost(ServerLevel level, Growler one, @Nullable DamageSource by, boolean ownGoal) {
        loose.remove(one);
        if (by != null && isAlive()) super.hurtServer(level, by, ownGoal ? LOSS + OWN_GOAL : LOSS);
        if (ownGoal && isAlive() && !acts().is(TOPPLE)) acts().start(STRUCK);
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        boolean awake = getTarget() != null || acts().busy();
        if (awake != awake()) entityData.set(AWAKE, awake);
        if (acts().busy() || standing() == ALL || !loose.isEmpty()) grows = REGROWS;
        else if (--grows <= 0) {                                                                                  // it snows, and it freezes
            grows = REGROWS;
            int more = standing() | (has(1) ? has(2) ? 1 << 3 : 1 << 2 : 1 << 1);
            if (!room(more)) return;
            stands(more);
            acts().start(STACK);
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + tall(more) - 0.3, getZ(), 24, 0.4, 0.4, 0.4, 0.02);
        }
    }

    /** What is in the lantern is all there is to it. As long as nothing stands above it every blow counts for more. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean bare = !loose.isEmpty();
        boolean hurt = super.hurtServer(level, source, bare ? amount * 1.5F : amount);
        if (hurt) level.sendParticles(splinters(), getX(), getY(0.5), getZ(), bare ? 12 : 6, 0.4, 0.4, 0.4, 0.1);
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(NOD);
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity one) Footing.steady(level, one);
        return hurt;
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(GlacierLife.GRIND.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F); }

    private void gone() {
        for (Growler one : List.copyOf(loose)) one.melt();
        loose.clear();
        if (crack != null) crack.discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        gone();
    }

    /** Dead, unloaded or gone to another dimension. */
    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        for (Growler one : List.copyOf(loose)) one.discard();
        if (crack != null) crack.discard();
    }

    /** The pieces under way are not saved, so they count as standing. */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        int all = standing();
        for (Growler one : loose) if (!one.isRemoved()) all |= 1 << one.piece();
        output.putInt("pieces", all);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        stands(input.getIntOr("pieces", ALL) & ALL);
    }
}

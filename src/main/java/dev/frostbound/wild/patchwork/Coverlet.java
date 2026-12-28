package dev.frostbound.wild.patchwork;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jspecify.annotations.Nullable;

/**
 * At the fair of the hills they tossed people in a blanket: eight at the hem, one in the middle, three times up, and whoever could see over the last hill had a good year before them. When the frost came the eight let go. The
 * blanket is still waiting for the next one.
 *
 * <p>It lies in the snow as a piece of the meadow, three blocks square, and only the seam that goes all the way round gives it away. Whoever steps on it is thrown up, and up again, higher each time, and the fourth time it
 * closes over them. Until then the hem comes up slowly enough to get off; in the air one can steer to the side and land next to it; shears open the seam at once; and it cannot throw anybody while somebody else stands on one
 * of its corners or strikes at the hem. Then it lies there as an ordinary blanket for a while.
 *
 * <p>If nobody comes it rolls itself up, rolls ahead of them, and lies down where they are going to be.
 */
public class Coverlet extends WildMonster {
    static final Act TENSE = Act.still("attack.tense", 18), THROW = Act.still("attack.throw", 16), HIGH = Act.still("attack.throw_high", 19), HIGHER = Act.still("attack.throw_higher", 22), FOLD = Act.still("attack.fold", 16),
        HELD = Act.looping("attack.held", 60, true), OPEN = Act.still("attack.open", 14), LIMP = Act.still("attack.limp", 52), ROLL_UP = Act.still("misc.roll_up", 24), ROLL_OUT = Act.still("misc.roll_out", 18),
        BUMP = Act.still("attack.bump", 14);
    private static final EntityDataAccessor<Boolean> FLAT = SynchedEntityData.defineId(Coverlet.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ROLLED = RawAnimation.begin().thenLoop("misc.rolled");
    private static final EntityDimensions LYING = EntityDimensions.scalable(2.9F, 0.3F).withEyeHeight(0.2F), BUNDLED = EntityDimensions.scalable(1.25F, 1.5F).withEyeHeight(1.2F);
    /** From its middle to its hem, and to where a corner begins. */
    static final double HALF = 1.5, CORNER = 0.7;
    /** The tick of a throw in which everybody leaves the cloth. They come down again in the same tick of the next one. */
    static final int LAUNCH = 6;
    /** The tick in which the roll reaches the middle. */
    private static final int TIPS = 11;
    /** How much room there has to be above it. */
    private static final int ROOM = 3;
    private static final double GRAVITY = 0.08, DRAG = 0.98;

    /** For so long after it has rolled itself up it does not lie down before anybody again, in ticks. */
    private static final int TIRED = 120;

    private int lonely, seizedAt, tired;
    private boolean opening;
    /** How far it has rolled, for whoever draws it. */
    float roll, rollBefore;

    public Coverlet(EntityType<? extends Coverlet> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override protected Act[] repertoire() { return new Act[] {TENSE, THROW, HIGH, HIGHER, FOLD, HELD, OPEN, LIMP, ROLL_UP, ROLL_OUT, BUMP}; }
    @Override protected RawAnimation loop() { return flat() ? IDLE : ROLLED; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FLAT, false);
    }

    /** Does it lie spread out? */
    public boolean flat() { return entityData.get(FLAT); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Goal() {                                                                       // a meadow goes nowhere
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return flat(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || flat() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(BUMP);
            }
        });
    }

    // ------------------------------------------------------------------------- how large it is
    private EntityDimensions now() { return acts() != null && (acts().is(HELD) || acts().is(FOLD) && acts().gone() > 9) ? BUNDLED : flat() ? LYING : getType().getDimensions(); }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return entityData == null || acts() == null ? getType().getDimensions() : now(); }

    private void fit() {
        if (Math.abs(getBbWidth() - now().width()) < 0.01) return;
        Vec3 at = position();
        refreshDimensions();
        setPos(at);
    }

    // ------------------------------------------------------------------------- where it may lie
    /** Level and firm for three blocks each way, with nothing on it but a thin cover of snow, enough air above, and no abyss beside it. */
    static boolean fits(Level level, BlockPos middle) {
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 0, 2))) {
            boolean under = Math.abs(p.getX() - middle.getX()) < 2 && Math.abs(p.getZ() - middle.getZ()) < 2;
            if (!under) {
                if (!ground(level, p)) return false;
                continue;
            }
            BlockState on = level.getBlockState(p);
            if (!on.isAir() && !(on.getBlock() instanceof SnowLayerBlock && on.getValue(SnowLayerBlock.LAYERS) == 1)) return false;
            if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
            for (int k = 1; k < ROOM; k++) if (!level.getBlockState(p.above(k)).getCollisionShape(level, p.above(k)).isEmpty() || !level.getFluidState(p.above(k)).isEmpty()) return false;
        }
        return true;
    }

    /** Whoever comes down next to it finds something to stand on, and it does not burn. */
    private static boolean ground(Level level, BlockPos beside) {
        for (int k = 1; k >= -3; k--) {
            BlockPos p = beside.above(k);
            if (level.getFluidState(p).is(FluidTags.LAVA)) return false;
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) return true;
        }
        return false;
    }

    void lie(BlockPos middle) {
        setPos(Vec3.atBottomCenterOf(middle));
        square(Direction.fromYRot(getYRot()).toYRot());
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        entityData.set(FLAT, true);
        lonely = 0;
        fit();
    }

    private void square(float yaw) {
        setYRot(yaw);
        setXRot(0);
        yBodyRot = yHeadRot = yaw;
    }

    void rise() {
        entityData.set(FLAT, false);
        fit();
    }

    /** It has been here since the day of the fair. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        if (reason != EntitySpawnReason.CONVERSION && fits(level.getLevel(), blockPosition())) lie(blockPosition());
        return result;
    }

    // ------------------------------------------------------------------------- ahead of somebody
    @Override
    protected boolean ready(LivingEntity target) { return !flat() && tired == 0 && onGround() && distanceToSqr(target) < 14 * 14; }

    /** It looks for a level place a few steps ahead of them, rolls there and lies down. */
    @Override
    public boolean perform(ServerLevel level) {
        if (flat()) {
            if (acts().busy() || upon(1.2).isEmpty()) return false;
            acts().start(TENSE);
            return true;
        }
        LivingEntity target = getTarget();
        if (target == null) return false;
        Vec3 goes = target.getDeltaMovement().multiply(1, 0, 1);
        float yaw = goes.lengthSqr() > 0.003 ? (float) (Mth.atan2(goes.z, goes.x) * Mth.RAD_TO_DEG) - 90 : target.getYRot();
        int tries = 0;
        for (int k = 0; k < 12; k++) {
            float to = yaw + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * 30;
            for (int far = 4; far <= 6; far++) {
                BlockPos middle = level(level, BlockPos.containing(target.position().add(Vec3.directionFromRotation(0, to).scale(far)).add(0, 0.1, 0)));
                if (middle == null) continue;
                if (++tries > 6) return false;
                if (goThen(Vec3.atBottomCenterOf(middle), null, 1.35, () -> spread(level, middle))) return true;
            }
        }
        return false;
    }

    private static @Nullable BlockPos level(ServerLevel level, BlockPos p) {
        for (int k : new int[] {0, -1, 1, -2, 2}) if (fits(level, p.above(k))) return p.above(k).immutable();
        return null;
    }

    private void spread(ServerLevel level, BlockPos middle) {
        if (!fits(level, middle)) return;
        lie(middle);
        acts().start(ROLL_OUT);
        playSound(PatchworkLife.SPREAD.get(), 1, 0.9F);
    }

    // ------------------------------------------------------------------------- whoever is on it
    private boolean over(Entity e, double height) {
        double up = e.getY() - getY();
        return Math.abs(e.getX() - getX()) < HALF + 0.1 && Math.abs(e.getZ() - getZ()) < HALF + 0.1 && up > -0.3 && up < height;
    }

    private List<LivingEntity> upon(double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(HALF + 0.6, height + 1, HALF + 0.6), e -> Blows.victim(this, e) && !e.isPassenger() && over(e, height));
    }

    private boolean onCorner(Entity e) { return over(e, 0.6) && Math.abs(e.getX() - getX()) > CORNER && Math.abs(e.getZ() - getZ()) > CORNER; }

    /** Somebody else stands on a corner of it. One alone cannot hold it down: whoever it is just about to throw is no weight. */
    private boolean pinned(List<LivingEntity> those) { return those.size() > 1 && those.stream().anyMatch(this::onCorner) && !those.stream().allMatch(this::onCorner); }

    // ------------------------------------------------------------------------- up, and up, and up
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == TENSE) {
            if (gone == 0) playSound(PatchworkLife.TENSE.get(), 1.2F, 0.8F);
            if (gone == 9) playSound(PatchworkLife.TENSE.get(), 1.2F, 1.05F);
            if (gone % 3 == 0) hem(level, 10);
            if (pinned(upon(1.2))) fail(level);
        } else if (act == THROW || act == HIGH || act == HIGHER) {
            if (gone < LAUNCH && gone % 2 == 0 && pinned(upon(0.6))) fail(level);
            else if (gone == LAUNCH) launch(level, act);
        } else if (act == FOLD) {
            if (gone >= 4 && gone <= 9 && partner() == null) {
                LivingEntity one = upon(gone < 8 ? 0.45 : 1.3).stream().filter(Coverlet::foldable).min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (one != null) seize(level, one);
                else if (gone == 9) fail(level);
            }
        } else if (act == HELD) hold(level, gone);
        else if (act == OPEN && gone == 6) release();
        else if (act == LIMP && gone == 38) playSound(PatchworkLife.SPREAD.get(), 0.7F, 1.4F);
        else if (act == ROLL_UP) {
            if (gone == 1) playSound(PatchworkLife.SPREAD.get(), 1, 1.2F);
            if (gone == TIPS) tip(level);
        }
        else if (act == BUMP && gone == 7) {
            playSound(PatchworkLife.BUMP.get(), 1, 0.9F);
            for (LivingEntity one : Blows.before(this, 2, 110)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.5);
        }
    }

    /** So long that they come down when the next throw begins. */
    private static int flight(Act act) { return act.ticks(); }

    /** Straight up, with next to nothing of their own speed left, never as high as the ceiling, and never so hard that the way down hurts. */
    private void launch(ServerLevel level, Act act) {
        List<LivingEntity> those = upon(1.6);
        boolean any = false;
        for (LivingEntity one : those) {
            double height = Math.min(height(speed(flight(act))), above(level, one) - 0.25);
            if (height < 0.9) continue;                                                                             // not worth it under such a low roof
            any = true;
            Falls.hurt(level, this, one, 0.33);
            if (!one.isAlive()) continue;
            Vec3 was = one.getDeltaMovement();
            one.setDeltaMovement(was.x * 0.25, up(height), was.z * 0.25);
            one.setOnGround(false);
            one.needsSync = true;
            Falls.spare(level, one);
        }
        if (!any) {
            fail(level);
            return;
        }
        playSound(PatchworkLife.THROW.get(), 1.3F, act == THROW ? 0.8F : act == HIGH ? 0.95F : 1.1F);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.6, getZ(), 14, 0.9, 0.1, 0.9, 0.04);
        hem(level, 20);
    }

    /** How much air there is above their head. */
    private static double above(ServerLevel level, LivingEntity one) {
        AABB body = one.getBoundingBox().deflate(0.02);
        double free = 0;
        while (free < 6 && level.noCollision(one, body.move(0, free + 0.25, 0))) free += 0.25;
        return free;
    }

    /** With this speed one is back on the ground after so many ticks. */
    static double speed(int ticks) {
        double v = 0.2;
        for (int k = 0; k < 40 && flies(v) < ticks; k++) v += 0.03;
        return v;
    }

    private static int flies(double v) {
        double y = 0;
        int t = 0;
        do {
            y += v;
            v = (v - GRAVITY) * DRAG;
            t++;
        } while (y > 0 && t < 80);
        return t;
    }

    static double height(double v) {
        double y = 0;
        while (v > 0) {
            y += v;
            v = (v - GRAVITY) * DRAG;
        }
        return y;
    }

    /** The speed that takes one just so high. */
    static double up(double height) {
        double v = 0.2;
        while (v < 1.4 && height(v + 0.01) < height) v += 0.01;
        return v;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == TENSE) acts().start(THROW);                                                                     // whoever has got off by then has got off: it finds out when it throws
        else if (act == THROW) acts().start(HIGH);
        else if (act == HIGH) acts().start(HIGHER);
        else if (act == HIGHER) acts().start(FOLD);
        else if (act == FOLD) {
            if (partner() == null) fail(level);
            else acts().start(HELD);
        } else if (act == HELD) acts().start(OPEN);
        else if (act == OPEN) {                                                                                    // that was all it had in it
            release();
            acts().start(LIMP);
            playSound(PatchworkLife.LIMP.get(), 1, 0.8F);
        } else if (act == LIMP) {
            release();
            acts().start(ROLL_UP);
        } else if (act == ROLL_UP) {
            rise();
            tired = TIRED;
        }
    }

    /** Whoever still stands on it when it rolls itself up gets the roll against their heels and is off it, over the near hem. */
    private void tip(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity one : upon(0.6)) {
            one.setDeltaMovement(ahead.x * 0.32, 0.3, ahead.z * 0.32);
            one.setOnGround(false);
            one.needsSync = true;
            Falls.spare(level, one);
        }
    }

    /** Nobody in it. */
    private void fail(ServerLevel level) {
        release();
        acts().start(LIMP);
        playSound(PatchworkLife.LIMP.get(), 1, 0.8F);
        hem(level, 12);
    }

    // ------------------------------------------------------------------------- folded in
    static boolean foldable(LivingEntity one) { return !one.isPassenger() && !one.isVehicle() && !one.isSleeping() && one.getBbWidth() < 1.1 && one.getBbHeight() < 2.4; }

    public @Nullable LivingEntity partner() { return getFirstPassenger() instanceof LivingEntity one ? one : null; }

    private void seize(ServerLevel level, LivingEntity one) {
        seizedAt = tickCount;
        if (!one.startRiding(this, true, true)) return;
        Falls.spare(level, one);
        playSound(PatchworkLife.FOLD.get(), 1.2F, 0.8F);
    }

    private void hold(ServerLevel level, int gone) {
        LivingEntity one = partner();
        if (one == null || !one.isAlive()) {
            fail(level);
            return;
        }
        if (gone % 20 == 10) {
            Falls.hurt(level, this, one, 0.5);
            playSound(PatchworkLife.FOLD.get(), 0.8F, 1.1F);
        }
        if (gone % 4 == 0) hem(level, 3);
    }

    private void release() {
        LivingEntity one = partner();
        if (one == null) return;
        opening = true;
        one.stopRiding();
        opening = false;
        if (level() instanceof ServerLevel level) Falls.spare(level, one);
    }

    /** One does not get out of it by simply getting up. */
    boolean holds(Entity one) { return isAlive() && !isRemoved() && !opening && (acts().is(HELD) || acts().is(FOLD)) && one instanceof Player p && p.isShiftKeyDown(); }

    void letGo() {
        if (partner() == null) return;
        release();
        if (isAlive()) acts().start(LIMP);
    }

    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) { return new Vec3(0, 0.12 + passenger.getVehicleAttachmentPoint(this).y, 0); }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) { return position().add(0, 0.05, 0); }
    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean canRiderInteract() { return true; }

    // ------------------------------------------------------------------------- shears, friends and blows
    private boolean attacks() { return acts().is(TENSE) || acts().is(THROW) || acts().is(HIGH) || acts().is(HIGHER) || acts().is(FOLD) || acts().is(HELD); }

    /** Shears open every seam. It does not matter who has them, not even if it is somebody inside it. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS) || !flat() || acts().is(LIMP)) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            playSound(PatchworkLife.CUT.get(), 1, 0.9F);
            spawnAtLocation(level, new ItemStack(PatchworkLife.yarn()));
            hurtServer(level, damageSources().playerAttack(player), 9);
            if (isAlive()) fail(level);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        LivingEntity inside = partner();
        boolean hurt = super.hurtServer(level, source, acts().is(LIMP) ? amount * 1.5F : amount);
        if (!hurt || !isAlive() || !flat()) return hurt;
        Entity by = source.getEntity();
        if (attacks()) {
            if (by instanceof LivingEntity friend && friend != inside && !Blows.ownSide(friend) && (inside != null || !over(friend, 8))) fail(level);      // somebody has come to help
        } else if (!acts().busy()) acts().start(ROLL_UP);                                                          // found out
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) release();
        super.die(source);
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (tired > 0) tired--;
        super.customServerAiStep(level);
        fit();
        if (isVehicle() && !acts().is(FOLD) && !acts().is(HELD) && !acts().is(OPEN)) release();
        if (!flat()) return;
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        square(Direction.fromYRot(getYRot()).toYRot());
        if (tickCount % 10 == 0 && !fits(level, BlockPos.containing(getX(), getY() + 0.1, getZ())) && !acts().is(ROLL_UP)) {      // somebody has dug the meadow away from under it, or built on it
            release();
            acts().start(ROLL_UP);
            return;
        }
        if (acts().busy()) return;
        if (!upon(0.5).isEmpty()) {
            acts().start(TENSE);
            return;
        }
        LivingEntity target = getTarget();
        lonely = target != null && target.isAlive() ? lonely + 1 : 0;
        if (lonely > 240 && target != null && distanceToSqr(target) > 16) acts().start(ROLL_UP);                     // they are not coming
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        fit();
        rollBefore = roll;
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        if (!flat()) roll += (float) (((getX() - xo) * ahead.x + (getZ() - zo) * ahead.z) / 0.375);
    }

    private void hem(ServerLevel level, int how) {
        ParticleOptions wool = new BlockParticleOption(ParticleTypes.BLOCK, WoolBlocks.QUILTED_TURF.get(random.nextInt(3)).get().defaultBlockState());
        for (int k = 0; k < how; k++) {
            double along = random.nextDouble() * 3 - 1.5, side = random.nextBoolean() ? 1.45 : -1.45;
            boolean turn = random.nextBoolean();
            level.sendParticles(wool, getX() + (turn ? along : side), getY() + 0.3, getZ() + (turn ? side : along), 1, 0, 0.05, 0, 0.02);
        }
    }

    @Override public boolean isPushable() { return !flat() && super.isPushable(); }
    /** Spread out it does not elbow anybody off itself. */
    @Override protected void doPush(Entity other) { if (!flat()) super.doPush(other); }
    @Override public boolean canBeCollidedWith(@Nullable Entity other) { return false; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return flat() ? null : super.getAmbientSound(); }

    @Override
    public void knockback(double power, double x, double z, DamageSource source, float amount) { if (!flat()) super.knockback(power, x, z, source, amount); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("flat", flat());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(FLAT, input.getBooleanOr("flat", false));
    }
}

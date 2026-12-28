package dev.frostbound.wild.tinsel;

import dev.frostbound.block.DecorLeavesBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It was hung up first every winter and taken in last, and this winter nobody has come to take it in. It hangs from a branch among the tinsel like any other strand. It draws itself up, lashes down, closes round two ankles
 * and hoists whoever they belong to up under the branches, head down. Whoever keeps moving is not where it strikes; then it lies in the snow for a while. A blow from a friend makes it let go, three from the victim do as
 * well, shears are best. And if the branch goes that it hangs from, there is nothing left of it but tinsel.
 *
 * <p>Its place in the world is that of its lower end. It never walks. When nobody is looking it hangs somewhere else.
 */
public class Garland extends WildMonster {
    static final Act GATHER = Act.still("attack.gather", 24), WHIP = Act.still("attack.whip", 10), HOLD = Act.still("attack.hold", 84), LIMP = Act.still("attack.limp", 48), LOSE = Act.still("attack.lose", 16);
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR = SynchedEntityData.defineId(Garland.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** How far to the side it strikes, how long it can get, and how wide the place is that it hits. */
    static final double SIDE = 4.5, LONG = 13, WIDE = 1.1;
    /** The ankles of its victim are so far above its lower end. */
    private static final double ANKLES = 0.4;
    /** So long it takes until whoever it has caught is head down, in ticks: the feet go up first, and the rest comes after. */
    static final int TURN = 7;
    /** When it shakes whoever hangs from it. */
    static final int SHAKES = 32, AGAIN = 62;
    /** So long one is held at least before one can simply wriggle out (sneak), in ticks. */
    private static final int GRIP = 40;

    /** Where its lower end hangs when it is doing nothing. */
    private double rest;
    /** The place it has marked, where its claws come down in it, and where they come from. */
    private Vec3 aim = Vec3.ZERO, claws = Vec3.ZERO, from = Vec3.ZERO;
    private int blows, cut = -1;
    private boolean opening;
    private float hung;

    public Garland(EntityType<? extends Garland> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override protected Act[] repertoire() { return new Act[] {GATHER, WHIP, HOLD, LIMP, LOSE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ANCHOR, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
    }

    // ------------------------------------------------------------------------- the branch
    /** The block it hangs from. */
    public @Nullable BlockPos anchor() { return entityData.get(ANCHOR).orElse(null); }

    /** Leaves or wood, never a ceiling. */
    static boolean holds(LevelReader level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.getBlock() instanceof DecorLeavesBlock;
    }

    private record Place(BlockPos anchor, double rest) {}

    /** A branch near here with nothing but air below it, high enough for a grown man to be hoisted. */
    private static @Nullable Place find(LevelReader level, BlockPos near, RandomSource random, int spread, int tries) {
        for (int go = 0; go < tries; go++) {
            BlockPos foot = Footing.near(level, near.offset(go == 0 ? 0 : random.nextInt(2 * spread + 1) - spread, 0, go == 0 ? 0 : random.nextInt(2 * spread + 1) - spread), 2, 3, 2);
            if (foot == null) continue;
            BlockPos.MutableBlockPos p = foot.mutable();
            for (int k = 1; k < LONG; k++) {
                BlockState s = level.getBlockState(p.move(0, 1, 0));
                if (s.isAir()) continue;
                if (k >= 5 && holds(level, p)) return new Place(p.immutable(), Math.max(foot.getY() + 2.4, p.getY() - 2.8 - random.nextInt(3)));
                break;
            }
        }
        return null;
    }

    private void hang(Place place) {
        entityData.set(ANCHOR, Optional.of(place.anchor));
        rest = place.rest;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        snapTo(place.anchor.getX() + 0.5, rest, place.anchor.getZ() + 0.5, random.nextFloat() * 360, 0);
    }

    /** It comes only where there is something to hang from. */
    static boolean where(EntityType<Garland> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return dev.frostbound.wild.Wild.<Garland>anytime().test(type, level, reason, pos, random) && find(level, pos, random, 3, 6) != null;
    }

    boolean settle(LevelReader level) {
        Place place = find(level, blockPosition(), random, 4, 30);
        if (place != null) hang(place);
        return place != null;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        settle(level);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Somewhere nearer to whoever walks below, but only as long as nobody sees either place. One turns round, and there is one strand more. */
    private void elsewhere(ServerLevel level) {
        Player prey = level.getNearestPlayer(getX(), getY(), getZ(), 20, p -> p instanceof Player one && !one.isCreative() && !one.isSpectator());
        if (prey == null || within(prey) || seen(level, position())) return;
        Place place = find(level, prey.blockPosition(), random, 5, 8);
        if (place != null && place.anchor.distToCenterSqr(position()) < 18 * 18 && !seen(level, new Vec3(place.anchor.getX() + 0.5, place.rest, place.anchor.getZ() + 0.5))) hang(place);
    }

    private boolean seen(ServerLevel level, Vec3 at) {
        for (Player one : level.players()) {
            Vec3 eye = one.getEyePosition(), to = at.add(0, 1.2, 0).subtract(eye);
            if (to.lengthSqr() > 48 * 48) continue;
            if (to.lengthSqr() < 4 || to.normalize().dot(one.getLookAngle()) > 0.1 && Footing.clear(level, eye, at.add(0, 1.2, 0), this)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------- the attack
    private boolean within(LivingEntity one) {
        BlockPos a = anchor();
        return a != null && Mth.square(one.getX() - a.getX() - 0.5) + Mth.square(one.getZ() - a.getZ() - 0.5) < SIDE * SIDE && one.getY() < rest - 0.2 && one.getY() > a.getY() - LONG;
    }

    private static boolean catchable(LivingEntity one) { return !one.isPassenger() && !one.isVehicle() && !one.isSleeping() && one.getBbWidth() < 1 && one.getBbHeight() < 2.2; }

    @Override
    protected boolean ready(LivingEntity target) { return within(target) && catchable(target) && Math.abs(getY() - rest) < 0.3 && Footing.clear(level(), position().add(0, 0.3, 0), target.position().add(0, 0.3, 0), this); }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || isVehicle() || !ready(target)) return false;
        aim = target.position();
        acts().start(GATHER);
        return true;
    }

    /** It draws itself up for somebody. Whether they are still where it strikes is another matter. The branch it looks after itself, whatever it is doing. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (act != GATHER || getTarget() != null && getTarget().isAlive()); }

    public @Nullable LivingEntity victim() { return getFirstPassenger() instanceof LivingEntity one ? one : null; }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == GATHER) {
            LivingEntity target = getTarget();
            if (gone == 0) playSound(TinselLife.GATHER.get(), 1, 1);
            if (gone % 4 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.4, getZ(), 3, 0.3, 0.6, 0.3, 0.01);
            if (gone < 8 && target != null && within(target)) aim = floor(level, target.position());                 // after that it does not change its mind
            if (gone >= 8 && gone % 3 == 0) Blows.ring(level, aim, WIDE, ParticleTypes.SNOWFLAKE, 14);
        } else if (act == WHIP) {
            if (gone == 0) {
                from = position();
                claws = aim;
                playSound(TinselLife.WHIP.get(), 1, 1);
            }
            if (gone < 4) {
                if (gone == 2) claws = caught(aim).map(one -> new Vec3(one.getX(), Math.min(one.getY(), aim.y + 0.5), one.getZ())).orElse(aim);      // straight at the ankles, if there are any
                Vec3 next = position().lerp(claws, 1.0 / (4 - gone));
                if (Footing.clear(level, position().add(0, 0.2, 0), next.add(0, 0.2, 0), this)) setPos(next);
            }
            if (gone == 4) strike(level);
        } else if (act == HOLD) hold(level, gone);
        else if (act == LIMP) {
            if (gone % 12 == 6) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.2, getZ(), 2, 0.4, 0.1, 0.4, 0.01);
        }
    }

    private static Vec3 floor(ServerLevel level, Vec3 at) {
        BlockPos foot = Footing.near(level, BlockPos.containing(at.x, at.y + 0.1, at.z), 0, 3, 1);                   // whoever jumps comes down again
        return foot == null ? at : new Vec3(at.x, Math.min(at.y, foot.getY()), at.z);
    }

    /** Whoever stands in the place it has marked, the nearest to its claws. */
    private Optional<LivingEntity> caught(Vec3 at) { return Blows.around(this, at, WIDE, 1.6).stream().filter(Garland::catchable).min(Comparator.comparingDouble(this::distanceToSqr)); }

    private void strike(ServerLevel level) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()))), getX(), getY() + 0.1, getZ(), 14, 0.5, 0.05, 0.5, 0.08);
        LivingEntity one = position().distanceToSqr(claws) > 1 ? null : caught(aim).orElse(null);
        if (one == null || !Blows.strike(level, this, one, 0.5, position(), 0) && one.isInvulnerableTo(level, damageSources().mobAttack(this)) || !one.isAlive()) {
            acts().start(LIMP);
            return;
        }
        seize(one);
    }

    void seize(LivingEntity one) {
        Vec3 here = position();
        setPos(one.getX(), one.getY(), one.getZ());                                                                        // round the ankles, where they stand
        blows = 0;
        if (!one.startRiding(this, true, true)) {
            setPos(here);
            acts().start(LIMP);
            return;
        }
        Blows.chill(one, 3, this);
        playSound(TinselLife.CATCH.get(), 1, 1);
        acts().start(HOLD);
    }

    /** How far whoever hangs from it is turned over, from 0 to 1. Both sides know it, for both count the ticks. */
    private float over(int gone) {
        if (!acts().is(HOLD)) return 0;
        float t = Math.clamp((gone + 1F) / TURN, 0, 1);
        return t * t * (3 - 2 * t);
    }

    float over(float partialTick) { return Mth.lerp(partialTick, over(acts().gone() - 1), over(acts().gone())); }

    /** How far below its lower end the lower end of whoever hangs from it is: nothing while they stand, nearly all of them when they are head down. */
    private double below(Entity one) {
        if (acts().is(HOLD)) hung = over(acts().gone());                                                           // it lets go only when the act is over, and they are still where they were
        return (one.getBbHeight() - ANKLES) * hung;
    }

    /** Up it goes, as long as there is room for the whole body on the way, and no higher than one can fall. */
    private void hold(ServerLevel level, int gone) {
        LivingEntity one = victim();
        BlockPos a = anchor();
        if (one == null || !one.isAlive() || a == null) {
            letGo();
            return;
        }
        BlockPos ground = Footing.near(level, one.blockPosition(), 0, 5, 1);
        double high = Math.min(a.getY() - 1.7, (ground == null ? getY() - 0.2 : ground.getY() + 2.3) + one.getBbHeight() - ANKLES);
        Vec3 to = new Vec3(a.getX() + 0.5 - getX(), high - getY(), a.getZ() + 0.5 - getZ());
        double turning = (one.getBbHeight() - ANKLES) * (over(gone) - over(gone - 1));                              // first only the ankles, so that the head stays where it is until it is the lowest part
        if (turning > 0) setPos(getX(), getY() + turning, getZ());
        double y = gone < 2 ? 0 : Math.clamp((to.y - turning) * 0.4, -0.1, Math.min(0.26, 0.05 * gone));
        if (free(level, one, new Vec3(0, y, 0))) setPos(getX(), getY() + y, getZ());
        Vec3 aside = new Vec3(Math.clamp(to.x * 0.4, -0.14, 0.14), 0, Math.clamp(to.z * 0.4, -0.14, 0.14));
        if (gone > TURN && aside.lengthSqr() > 1e-4 && free(level, one, aside)) setPos(getX() + aside.x, getY(), getZ() + aside.z);
        if (gone == SHAKES || gone == AGAIN) {
            Blows.strike(level, this, one, 0.35, position(), 0);
            Blows.chill(one, 3, this);
        }
        if (gone % 5 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() - 0.4, getZ(), 2, 0.25, 0.5, 0.25, 0.01);
    }

    private static boolean free(ServerLevel level, LivingEntity one, Vec3 step) { return level.noCollision(one, one.getBoundingBox().deflate(0.02).expandTowards(step)); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GATHER) acts().start(WHIP);
        else if (act == WHIP) acts().start(LIMP);
        else if (act == HOLD) letGo();
    }

    /** Whoever it is comes down as softly as snow. */
    void letGo() {
        LivingEntity one = victim();
        if (one != null) {
            opening = true;
            one.stopRiding();
            opening = false;
            one.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, false, false));
            one.resetFallDistance();
        }
        if (!isAlive()) return;
        playSound(TinselLife.LOSE.get(), 1, 1);
        acts().start(LOSE);
    }

    /** At once it holds too tight for one to simply step out. After two seconds sneaking is enough. */
    boolean holdsTight(Entity one) { return isAlive() && !isRemoved() && !opening && acts().is(HOLD) && acts().gone() < GRIP && one instanceof Player p && p.isShiftKeyDown(); }

    // ------------------------------------------------------------------------- blows and shears
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        LivingEntity one = victim();
        boolean hurt = super.hurtServer(level, source, acts().is(LIMP) ? amount * 1.5F : amount);
        if (hurt && one != null && isAlive() && source.getEntity() != null && (source.getEntity() != one || ++blows >= 3)) letGo();
        return hurt;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS)) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            playSound(TinselLife.CUT.get(), 1, 1);
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            spawnAtLocation(level, new ItemStack(ModBlocks.SILVER_TINSEL_VINE.get()));
            if (victim() != null) letGo();
            hurtServer(level, damageSources().playerAttack(player), 9);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && victim() != null) letGo();
        super.die(source);
    }

    // ------------------------------------------------------------------------- hanging
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        BlockPos a = anchor();
        if (a == null) {
            if (cut >= 0 && onGround() && ++cut > 30) kill(level);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (tickCount % 5 == 0 && !holds(level, a)) {
            fall(level);
            return;
        }
        if (isVehicle() && !acts().is(HOLD)) letGo();
        if (acts().busy() && !(acts().is(LOSE) && acts().gone() > 11)) return;                                       // it does not come down after whoever it has just dropped
        Vec3 home = new Vec3(a.getX() + 0.5, rest, a.getZ() + 0.5), way = home.subtract(position());
        if (way.lengthSqr() > 1e-4) setPos(way.length() < 0.02 ? home : position().add(way.normalize().scale(Math.min(way.length(), Math.min(0.22, 0.02 + way.length() * 0.3)))));      // it is let down and drawn up, slowly
        else if (tickCount % 100 == 0 && !acts().busy()) elsewhere(level);
        if (tickCount % 30 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.6, getZ(), 1, 0.15, 0.4, 0.15, 0);       // no other strand here has rime coming off it
    }

    /** Without a branch it is only tinsel. */
    private void fall(ServerLevel level) {
        if (victim() != null) letGo();
        acts().stop();
        entityData.set(ANCHOR, Optional.empty());
        setNoGravity(false);
        cut = 0;
        Player near = level.getNearestPlayer(this, 12);
        if (near != null) setLastHurtByPlayer(near, 200);
        playSound(TinselLife.LOSE.get(), 1, 0.8F);
    }

    // ------------------------------------------------------------------------- whoever hangs from it
    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) { return new Vec3(0, passenger.getVehicleAttachmentPoint(this).y - below(passenger), 0); }

    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean canRiderInteract() { return true; }

    /** Exactly where they have been hanging. There is room there, or they would not have got there. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 there = position().subtract(0, below(passenger), 0);
        return level().noCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(there).deflate(0.02)) ? there : passenger.position();
    }

    /** Both sides measure anew: the eyes of somebody who hangs head down are at the lower end ({@link TinselLife}). */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        hung = 0;
        passenger.refreshDimensions();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        passenger.refreshDimensions();
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity entity) {}
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }
    @Override public boolean isInWall() { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (anchor() == null) return;
        output.store("anchor", BlockPos.CODEC, anchor());
        output.putDouble("rest", rest);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(ANCHOR, input.read("anchor", BlockPos.CODEC));
        rest = input.getDoubleOr("rest", getY());
        setNoGravity(anchor() != null);
    }
}

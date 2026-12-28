package dev.frostbound.wild.tundra;

import dev.frostbound.block.GiftBlock;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * On the last night a shadow went ahead with the sack, as it did every year. Then the furnaces went out, and nobody called it home. It still goes round, and it still has to fill the sack.
 *
 * <p>It opens the sack in front of it, so that everybody can see how far it will reach, and lunges. Whoever is still standing there is inside, and carried off into the dark, away from their friends; after
 * a few steps it tips them out. The one inside can strike the cloth until it tears, the others can cut it open from behind. If there is a present in front of it, it takes that instead: an old habit. Then
 * the sack is full.
 */
public class Sackbearer extends WildMonster {
    static final Act SWAT = Act.moving("attack.swat", 12), OPEN = Act.still("attack.open", 36), LUNGE = Act.still("attack.lunge", 14), SLING = Act.still("misc.sling", 20), CARRY = Act.looping("misc.carry", 50, false),
        TIP = Act.still("misc.tip", 34), MISS = Act.still("misc.miss", 52), BURST = Act.still("misc.burst", 36);
    private static final EntityDataAccessor<Integer> TEARS = SynchedEntityData.defineId(Sackbearer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LADEN = SynchedEntityData.defineId(Sackbearer.class, EntityDataSerializers.BOOLEAN);
    /** Until when it still turns after its victim; the ticks of the lunge in which the sack is where it has to be; and when somebody falls out of it. */
    static final int AIM = 20, FROM = 3, TO = 10, OUT = 14;
    /** How far the sack reaches altogether, how wide in degrees, and how far it goes forward for that; and how far away nobody is worth opening it for. */
    private static final double REACH = 4.6, WIDE = 64, NEAR = 1.9, STEP = 0.36, LOSES = 12;
    /** So much and the sack is open: a blow from inside counts one, a blow from behind two. Or it has been hurt so much that it lets go. */
    static final int HOLDS = 5;
    private static final float ENOUGH = 10;
    /** Longest time in the sack in ticks, and how far from where it has caught somebody it goes. */
    static final int LONGEST = 98, FARTHEST = 15;

    /** So many ticks somebody is still to be seen while they go into the sack, and while they come out of it. */
    private static final int SWALLOWS = 8, SPITS = 6;
    /** Who is on the way in or out, since when, and from where. Only those who watch keep this. */
    private static final Map<Entity, Passage> PASSING = new WeakHashMap<>();

    /** {@code from} is null for somebody on the way out. */
    private record Passage(@Nullable Vec3 from, long since) {}

    private @Nullable LivingEntity captive;
    private Vec3 caught = Vec3.ZERO;
    private int held, lastBlow;
    private float felt;
    private LivingEntity.@Nullable SwingDescription swung;
    private float aim;

    /** What it has taken instead of somebody, and from where. */
    private @Nullable BlockState gift;
    private @Nullable BlockPos giftAt;
    private int wrap = -1;
    private boolean wrapFull;
    /** For so many ticks it is content. */
    private int content;

    public Sackbearer(EntityType<? extends Sackbearer> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, -1);
        setPathfindingMalus(PathType.LAVA, -1);
        xpReward = 10;
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SWAT, OPEN, LUNGE, SLING, CARRY, TIP, MISS, BURST}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TEARS, 0);
        data.define(LADEN, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return captive == null && super.canUse(); }
            @Override public boolean canContinueToUse() { return captive == null && super.canContinueToUse(); }
        });
    }

    @Override protected int rest() { return 160 + random.nextInt(40); }

    /** How badly the sack is torn, 0 to {@link #HOLDS}. */
    public int tears() { return entityData.get(TEARS); }

    /** Is there a present in it? Then nobody else fits in. */
    public boolean isLaden() { return entityData.get(LADEN); }

    @Nullable LivingEntity captive() { return captive; }

    // ------------------------------------------------------------------------- the sack is opened
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 3 && far < 30 && hasLineOfSight(target);
    }

    @Override public boolean canAttack(LivingEntity target) { return content <= 0 && super.canAttack(target); }

    /** It needs somebody to look at, firm ground and a step of room. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround() || captive != null || isLaden()) return false;
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (!level.noCollision(this, getBoundingBox().move(way.x * 0.7, 0.6, way.z * 0.7))) return false;
        errand().forget();
        acts().start(OPEN);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == OPEN) open(level, gone);
        else if (act == LUNGE) lunge(level, gone);
        else if (act == CARRY) {
            if (captive != null && gone % 11 == 4) playSound(TundraLife.KICK.get(), 0.7F, 0.8F + random.nextFloat() * 0.3F);
            if (captive != null && !errand().busy() && gone > 12 && position().distanceToSqr(caught) > 9) tip();             // it is where it wanted to go
        } else if (act == TIP) {
            if (gone == OUT - 3) playSound(TundraLife.TIP.get(), 1.0F, 0.8F);
            if (gone != OUT || captive == null) return;
            LivingEntity one = captive;
            letOut();
            toss(level, one);
            Blows.chill(one, 4, this);
            level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY() + 0.3, one.getZ(), 16, 0.4, 0.2, 0.4, 0.03);
        } else if (act == MISS && gone == 14) playSound(TundraLife.MISS.get(), 0.9F, 0.7F);
        else if (act == BURST && gone % 9 == 2) cloth(level, 4);
    }

    /** As long as it still aims there has to be somebody to aim at, and not at the other end of the land. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        return super.goesOn(level, act, gone) && (act != OPEN || gone >= AIM || target != null && target.isAlive() && distanceToSqr(target) < LOSES * LOSES);
    }

    /** The two edges of what it can reach are drawn on the ground. Once it has made up its mind they are thick. */
    private void open(ServerLevel level, int gone) {
        LivingEntity target = getTarget();
        if (gone == 0) playSound(TundraLife.UNTIE.get(), 1.2F, 0.7F);
        if (gone < AIM) {
            if (target == null || !target.isAlive()) {
                acts().stop();
                return;
            }
            aim = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        }
        face(aim);
        if (gone == AIM) playSound(TundraLife.UNTIE.get(), 1.2F, 0.5F);
        if (gone < 6 || gone % 3 != 0) return;
        Vec3 feet = position().add(0, 0.12, 0), left = feet.add(Vec3.directionFromRotation(0, aim - (float) WIDE / 2).scale(REACH)), right = feet.add(Vec3.directionFromRotation(0, aim + (float) WIDE / 2).scale(REACH));
        var what = gone < AIM ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD;
        double step = gone < AIM ? 0.8 : 0.45;
        Blows.line(level, feet, left, what, step);
        Blows.line(level, feet, right, what, step);
        Blows.line(level, left, right, what, step);
    }

    private void lunge(ServerLevel level, int gone) {
        face(aim);
        Vec3 way = Vec3.directionFromRotation(0, aim);
        if (gone < FROM || gone > TO || captive != null || isLaden()) return;
        if (gone > FROM && take(level)) return;
        if (Ground.under(level, position().add(way.scale(STEP + 0.4)))) move(MoverType.SELF, way.scale(STEP));
        for (LivingEntity one : Blows.before(this, NEAR, WIDE + 20)) {
            if (!hasLineOfSight(one)) continue;
            if (captive == null && fits(one)) stuff(level, one);
            else if (one != captive) Blows.strike(level, this, one, 0.5, position(), 0.8);
        }
    }

    private static boolean fits(LivingEntity one) { return !one.isPassenger() && !one.isVehicle() && !one.isSleeping() && one.getBbWidth() < 1 && one.getBbHeight() < 2.2F; }

    /** A shield is as good against this as against any blow. */
    private void stuff(ServerLevel level, LivingEntity one) {
        if (!Blows.strike(level, this, one, 0.5, position(), 0) || !one.isAlive()) return;
        caught = position();
        captive = one;
        held = 0;
        felt = 0;
        lastBlow = 0;
        swung = one.getCurrentSwing();
        entityData.set(TEARS, 0);
        if (!one.startRiding(this, true, true)) {
            captive = null;
            return;
        }
        setTarget(null);
        playSound(TundraLife.CATCH.get(), 1.2F, 0.7F);
        cloth(level, 6);
        if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("message.frostbound.in_the_sack"));
    }

    // ------------------------------------------------------------------------- an old habit
    /** Is there a present before it, no farther than the sack reaches, and nothing between? It has it before it has thought about it. Where monsters may not touch anything it only reaches for it. */
    private boolean take(ServerLevel level) {
        Vec3 way = Vec3.directionFromRotation(0, aim), eye = position().add(0, 0.8, 0);
        double least = Math.cos(Math.toRadians(WIDE / 2 + 8));
        for (GooseParcel one : level.getEntitiesOfClass(GooseParcel.class, getBoundingBox().inflate(3))) {
            if (!one.isWhole() || one.position().subtract(position()).multiply(1, 0, 1).normalize().dot(way) < least) continue;
            wrap = one.wrap();
            wrapFull = one.isFull();
            one.discard();
            full(level);
            return true;
        }
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(position()).offset(-3, 0, -3), BlockPos.containing(position()).offset(3, 1, 3))) {
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof GiftBlock) || !state.getValue(GiftBlock.FILLED)) continue;
            Vec3 middle = Vec3.atCenterOf(p), to = middle.subtract(position()).multiply(1, 0, 1);
            if (to.length() > 3 || to.normalize().dot(way) < least) continue;
            var hit = level.clip(new ClipContext(eye, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(p)) continue;
            if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
                gift = state;
                giftAt = p.immutable();
                level.removeBlock(giftAt, false);
                full(level);
            } else acts().start(MISS);
            return true;
        }
        return false;
    }

    private void full(ServerLevel level) {
        entityData.set(LADEN, true);
        content = 600;
        setTarget(null);
        playSound(TundraLife.TAKE.get(), 1.0F, 0.8F);
        cloth(level, 6);
    }

    /** It gives back what is not its own: to whoever has beaten it, or, if it goes as it came, to where it was. */
    private void giveBack(ServerLevel level, boolean where) {
        if (gift != null) {
            if (where && giftAt != null && level.isLoaded(giftAt) && level.getBlockState(giftAt).canBeReplaced()) level.setBlockAndUpdate(giftAt, gift);
            else spawnAtLocation(level, gift.getBlock());
        }
        if (wrap >= 0) {
            GooseParcel one = TundraLife.GOOSE_PARCEL.get().create(level, EntitySpawnReason.TRIGGERED);
            if (one != null) {
                one.snapTo(getX(), getY(), getZ(), getYRot(), 0);
                one.fill(wrap, wrapFull);
                level.addFreshEntity(one);
            }
        }
        gift = null;
        giftAt = null;
        wrap = -1;
        entityData.set(LADEN, false);
    }

    // ------------------------------------------------------------------------- away with it
    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == OPEN) acts().start(LUNGE);
        else if (act == LUNGE) acts().start(captive != null || isLaden() ? SLING : MISS);
        else if (act == SLING && captive != null) {
            acts().start(CARRY);
            away(level, 6, 10);
        } else if (act == SLING) away(level, 8, 14);
        else if (act == CARRY) tip();
        else if (act == TIP || act == BURST) entityData.set(TEARS, 0);                                            // it knots it together again
    }

    void tip() {
        errand().forget();
        acts().start(TIP);
    }

    /** Somewhere dark, as far from everybody else as it gets. If there is nothing of the kind it stays. */
    private void away(ServerLevel level, double least, double most) {
        record Place(Vec3 at, double worth) {}
        List<Place> places = new ArrayList<>();
        for (int k = 0; k < 14; k++) {
            double a = random.nextDouble() * Math.PI * 2, far = least + random.nextDouble() * (most - least);
            Vec3 at = Ground.at(level, getX() + Math.cos(a) * far, getY(), getZ() + Math.sin(a) * far, 3);
            if (at == null) continue;
            double others = 24;
            for (ServerPlayer one : level.players()) if (one != captive && !one.isSpectator()) others = Math.min(others, Math.sqrt(one.distanceToSqr(at)));
            places.add(new Place(at, others - level.getMaxLocalRawBrightness(BlockPos.containing(at)) * 0.3));
        }
        places.sort(Comparator.comparingDouble(Place::worth).reversed());
        for (int k = 0; k < Math.min(3, places.size()); k++) if (goThen(places.get(k).at, null, 1.35, () -> {})) return;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (content > 0) content--;
        for (Entity one : List.copyOf(getPassengers())) if (one != captive) one.stopRiding();                       // saved together with it, and nobody knows any more why
        if (captive == null) return;
        if (!captive.isAlive() || captive.isRemoved() || captive.getVehicle() != this) {                          // teleported, or dead
            captive = null;
            errand().forget();
            if (!acts().is(TIP)) acts().start(MISS);
            return;
        }
        LivingEntity.SwingDescription now = captive.getCurrentSwing();
        held++;
        if (now != swung && now != null && held - lastBlow >= 5) {
            lastBlow = held;
            tear(level, 1);
        }
        swung = now;
        if (captive == null) return;
        if (held >= LONGEST || isInWater() || isInLava() || fallDistance >= 1.5 || position().distanceToSqr(caught) > FARTHEST * FARTHEST && !acts().is(TIP)) burst(level);
    }

    private void tear(ServerLevel level, int much) {
        entityData.set(TEARS, Math.min(HOLDS, tears() + much));
        playSound(TundraLife.RIP.get(), 0.9F, 0.8F + tears() * 0.1F);
        cloth(level, 5);
        if (tears() >= HOLDS) burst(level);
    }

    private void burst(ServerLevel level) {
        entityData.set(TEARS, HOLDS);
        letOut();
        errand().forget();
        cloth(level, 24);
        playSound(TundraLife.RIP.get(), 1.2F, 0.6F);
        acts().start(BURST);
    }

    /** Whoever is in the sack is out of it, whatever it is doing. */
    void letOut() {
        LivingEntity one = captive;
        captive = null;
        if (one == null || one.getVehicle() != this) return;
        one.stopRiding();
        one.fallDistance = 0;
        one.setDeltaMovement(Vec3.ZERO);
    }

    /** They fall a little forward out of it, unless there is an edge. */
    private void toss(ServerLevel level, LivingEntity one) {
        Vec3 way = one.position().subtract(position()).multiply(1, 0, 1).normalize();
        for (double far = 0.6; far < 2; far += 0.6) {
            Vec3 on = one.position().add(way.scale(far));
            if (!Ground.under(level, new Vec3(on.x, getY(), on.z)) || !level.noCollision(one, one.getBoundingBox().move(way.scale(far)))) return;
        }
        one.setDeltaMovement(way.x * 0.16, 0.05, way.z * 0.16);
        one.syncVelocity = true;
    }

    /** Nobody gets out of a sack by ducking. Everything else that takes somebody off a mount works as ever. */
    boolean keeps(Entity one) { return one == captive && one.isAlive() && one.isShiftKeyDown() && isAlive() && !isRemoved() && !level().isClientSide(); }

    private void cloth(ServerLevel level, int count) {
        Vec3 back = position().subtract(Vec3.directionFromRotation(0, yBodyRot).scale(0.5));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WOOL.brown().defaultBlockState()), back.x, getY() + 1.2, back.z, count, 0.3, 0.3, 0.3, 0.05);
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- the one inside
    /** Inside its own outline: where there is room for it there is room for whoever it carries. */
    @Override protected void positionRider(Entity passenger, MoveFunction move) { move.accept(passenger, getX(), getY(), getZ()); }

    @Override
    protected void addPassenger(Entity one) {
        super.addPassenger(one);
        if (level().isClientSide()) PASSING.put(one, new Passage(one.position(), level().getGameTime()));
    }

    @Override
    protected void removePassenger(Entity one) {
        super.removePassenger(one);
        if (level().isClientSide()) PASSING.put(one, new Passage(null, level().getGameTime()));
    }

    /** How much of somebody is to be seen: 1 is everything, 0 is nothing, and in between they are on their way into the sack or out of it. */
    static float seen(Entity one, float partialTick) {
        boolean inside = one.getVehicle() instanceof Sackbearer;
        Passage way = PASSING.isEmpty() ? null : PASSING.get(one);
        if (way == null || inside != (way.from != null)) return inside ? 0 : 1;
        float gone = (one.level().getGameTime() - way.since + partialTick) / (inside ? SWALLOWS : SPITS);
        if (gone < 1) return inside ? 1 - gone * gone : gone * (2 - gone);
        if (!inside) PASSING.remove(one);
        return inside ? 0 : 1;
    }

    /** Where they are to be seen meanwhile: they are drawn off their feet, up over the edge and into the open mouth. */
    @Nullable Vec3 onTheWayIn(Entity one, float seen, float partialTick) {
        Passage way = PASSING.get(one);
        if (way == null || way.from == null) return null;
        Vec3 mouth = getPosition(partialTick).add(Vec3.directionFromRotation(0, yBodyRot)).add(0, 1.1, 0);
        return mouth.lerp(way.from, seen).with(Direction.Axis.Y, Mth.lerp(Math.sqrt(1 - seen), way.from.y, mouth.y));
    }

    /** Tipped out before it, from as high as the mouth of the sack is, and out of a torn sack behind it. If there is no room there, on another side; and if there is none anywhere, where it stands itself. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 middle = position().add(0, 1, 0);
        boolean tips = acts().is(TIP);
        for (int turn : tips ? new int[] {0, 45, -45, 90, -90, 180} : new int[] {180, 90, -90, 0}) {
            Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot + turn).scale(tips && turn == 0 ? 1.25 : 1.05));
            AABB room = passenger.getDimensions(Pose.STANDING).makeBoundingBox(at);
            if (Ground.under(level(), at) && level().noCollision(passenger, room)
                && level().clip(new ClipContext(middle, at.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS)
                return tips && level().noCollision(passenger, room.expandTowards(0, 0.7, 0)) ? at.add(0, 0.7, 0) : at;
        }
        return position();
    }

    /** Otherwise the game would save it with the player and take it along when they leave. */
    @Override public boolean hasExactlyOnePlayerPassenger() { return false; }

    @Override public int getMaxFallDistance() { return captive == null ? super.getMaxFallDistance() : 1; }

    @Override public boolean canBeLeashed() { return false; }

    // ------------------------------------------------------------------------- what it is to be hit
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean open = acts().is(MISS) || acts().is(BURST);
        boolean hurt = super.hurtServer(level, source, open ? amount * 1.5F : amount);
        if (!hurt || !isAlive()) return hurt;
        content = 0;
        if (captive == null) return true;
        Vec3 from = source.getSourcePosition();
        felt += amount;
        if (source.getEntity() instanceof Player && from != null && from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) < 0.2) tear(level, 2);
        if (captive != null && felt >= ENOUGH) burst(level);
        return true;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(SWAT);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void die(DamageSource source) {
        letOut();
        super.die(source);
        if (level() instanceof ServerLevel level) giveBack(level, false);
    }

    @Override
    public void remove(RemovalReason reason) {
        letOut();
        if (reason == RemovalReason.DISCARDED && level() instanceof ServerLevel level) giveBack(level, true);
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("content", content);
        output.storeNullable("gift", BlockState.CODEC, gift);
        output.storeNullable("gift_at", BlockPos.CODEC, giftAt);
        output.putInt("wrap", wrap);
        output.putBoolean("wrap_full", wrapFull);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        content = input.getIntOr("content", 0);
        gift = input.read("gift", BlockState.CODEC).orElse(null);
        giftAt = input.read("gift_at", BlockPos.CODEC).orElse(null);
        wrap = input.getIntOr("wrap", -1);
        wrapFull = input.getBooleanOr("wrap_full", false);
        entityData.set(LADEN, gift != null || wrap >= 0);
    }
}

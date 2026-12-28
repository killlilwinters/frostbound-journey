package dev.frostbound.wild.coral;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * There is no water in the caverns any more, and the jellies have not noticed. They drift about in the air, a few blocks above the reef, each with a little light in it. Now and then they remember a great hall, and what hung in it, and
 * hang themselves up one below the other: {@link Chandelier}.
 *
 * <p>Whoever jumps on one is thrown up again, and it rings. Each has a tone of its own, so that five of them make a tune; and when they form the chandelier one gets up to its top that way.
 */
public class ChandelierJelly extends WildAnimal {
    private static final int LONG = 2000;
    /** It is there and waits for the others, its arms still down. */
    static final Act WAIT = Act.looping("misc.idle", LONG, true);
    static final Act SPREAD = Act.still("misc.spread", 24), HANG = Act.looping("misc.hang", LONG, true), FLARE = Act.still("misc.flare", 16), DUD = Act.still("misc.dud", 48), NUDGE = Act.still("misc.nudge", 28),
        START = Act.still("misc.start", 24), FOLD = Act.still("misc.fold", 24);
    /** What it holds on to: nothing, the one in the middle above it, or the long string. */
    static final int ALONE = 0, RING = 1, LOW = 2;
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(ChandelierJelly.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PLACE = SynchedEntityData.defineId(ChandelierJelly.class, EntityDataSerializers.INT), BOUNCES = SynchedEntityData.defineId(ChandelierJelly.class, EntityDataSerializers.INT);
    private static final RawAnimation DIM = RawAnimation.begin().thenLoop("light.dim"), BRIGHT = RawAnimation.begin().thenLoop("light.lit");
    /** The string grows until it has reached whatever it holds on to, and is drawn in again. */
    private static final RawAnimation[] JOINS = {RawAnimation.begin().thenLoop("join.none"), RawAnimation.begin().thenPlay("join.ring_on").thenLoop("join.ring"), RawAnimation.begin().thenPlay("join.low_on").thenLoop("join.low")},
        PARTS = {JOINS[0], RawAnimation.begin().thenPlay("join.ring_off").thenLoop("join.none"), RawAnimation.begin().thenPlay("join.low_off").thenLoop("join.none")};
    /** How far away the others may be, how many it takes and how many there is room for. */
    private static final double MEET = 10;
    static final int LEAST = 4, MOST = 6;
    /** How fast one goes up again: about three blocks high. */
    private static final double SPRING = 0.82;
    /** Half tones above the lowest note. Whatever one plays on these goes together. */
    private static final int[] TONES = {0, 3, 5, 7, 10, 12, 15};

    @Nullable Chandelier chandelier;
    private long rested;
    /** For whoever draws it: how long ago somebody has jumped on it. */
    int sinceBounce = 100;
    /** And what it held on to last. */
    private int heldOn = ALONE;

    public ChandelierJelly(EntityType<? extends ChandelierJelly> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
    }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.12); }

    @Override protected Act[] repertoire() { return new Act[] {WAIT, SPREAD, HANG, FLARE, DUD, NUDGE, START, FOLD}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LIT, false);
        data.define(PLACE, ALONE);
        data.define(BOUNCES, 0);
    }

    public boolean isLit() { return entityData.get(LIT); }
    void lit(boolean lit) { entityData.set(LIT, lit); }
    int place() { return entityData.get(PLACE); }
    void place(int place) { entityData.set(PLACE, place); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> what) {
        super.onSyncedDataUpdated(what);
        if (what == BOUNCES && tickCount > 1) sinceBounce = 0;
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ReefBlocks.LUMINOUS_KELP.get().asItem()); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<ChandelierJelly>("light", 6, test -> test.setAndContinue(isLit() ? BRIGHT : DIM)));
        controllers.add(new AnimationController<ChandelierJelly>("join", 0, test -> {
            int now = Math.clamp(place(), 0, 2);
            if (now != ALONE) heldOn = now;
            return test.setAndContinue(now == ALONE ? PARTS[heldOn] : JOINS[now]);
        }));
    }

    // ------------------------------------------------------------------------- it floats
    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation way = new FlyingPathNavigation(this, level);
        way.setCanOpenDoors(false);
        return way;
    }

    @Override public void travel(Vec3 input) { travelFlying(input, getSpeed()); }
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof WaterAvoidingRandomStrollGoal);
        goalSelector.addGoal(8, new Wander());
    }

    /** Slowly, from here to there, never far from the others and never high above the ground. */
    private final class Wander extends Goal {
        private int next;

        Wander() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() { return getNavigation().isDone() && random.nextInt(reducedTickDelay(50)) == 0; }
        @Override public boolean canContinueToUse() { return !getNavigation().isDone() && --next > 0; }

        @Override
        public void start() {
            next = 120;
            List<ChandelierJelly> all = level().getEntitiesOfClass(ChandelierJelly.class, getBoundingBox().inflate(MEET, 8, MEET));
            Vec3 middle = Vec3.ZERO;
            for (ChandelierJelly one : all) middle = middle.add(one.position().scale(1.0 / all.size()));
            for (int go = 0; go < 6; go++) {
                double a = random.nextDouble() * Math.PI * 2, far = 1.5 + random.nextDouble() * 4;
                double x = middle.x + Math.cos(a) * far, z = middle.z + Math.sin(a) * far, ground = Drift.floor(level(), x, getY(), z, 1, 7);
                if (Double.isNaN(ground)) continue;
                double y = ground + 1.2 + random.nextDouble() * 2.6;
                if (!level().noCollision(ChandelierJelly.this, getDimensions(getPose()).makeBoundingBox(x, y, z).inflate(0.2))) continue;
                if (getNavigation().moveTo(x, y, z, 0.6)) return;
            }
        }

        @Override public void stop() { getNavigation().stop(); }
    }

    // ------------------------------------------------------------------------- who jumps on it
    /** Players do it on their own computer, or it would come too late; everybody else does it here. That nobody hurts themselves afterward is always decided here. */
    @Override
    public void tick() {
        super.tick();
        if (sinceBounce < 100) sinceBounce++;
        if (!isAlive() || isBaby()) return;
        AABB bell = getBoundingBox();
        AABB top = new AABB(bell.minX - 0.15, bell.maxY - 0.4, bell.minZ - 0.15, bell.maxX + 0.15, bell.maxY + 0.15, bell.maxZ + 0.15);
        for (LivingEntity who : level().getEntitiesOfClass(LivingEntity.class, top, e -> !(e instanceof ChandelierJelly) && e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.isNoGravity() && e.getY() > bell.maxY - 0.45)) {
            boolean player = who instanceof Player;
            if (who instanceof Player p && p.getAbilities().flying) continue;
            if (level() instanceof ServerLevel level) {
                double falls = player ? ((Player) who).getKnownMovement().y : who.getDeltaMovement().y;
                if (falls > -0.03 || who.isSuppressingBounce()) continue;
                Drift.spare(level, who);
                if (sinceBounce > 4) {
                    sinceBounce = 0;
                    entityData.set(BOUNCES, entityData.get(BOUNCES) + 1);
                    playSound(CoralLife.BOUNCE.get(), 0.5F, 1.1F);
                    playSound(CoralLife.TONE.get(), 0.9F, pitch(tone()));
                }
                if (!player) spring(who);
            } else if (player && who.isLocalInstanceAuthoritative() && who.getDeltaMovement().y < -0.03 && !who.isSuppressingBounce()) spring(who);
        }
    }

    private static void spring(LivingEntity who) {
        who.setDeltaMovement(who.getDeltaMovement().x, SPRING, who.getDeltaMovement().z);
        who.resetFallDistance();
        who.needsSync = true;
    }

    private int tone() { return chandelier != null ? chandelier.tone(this) : TONES[Math.floorMod(getId(), TONES.length)]; }

    static int tone(int k) { return TONES[Math.clamp(k, 0, TONES.length - 1)]; }
    static float pitch(int tone) { return (float) Math.pow(2, (tone - 8) / 12.0); }

    // ------------------------------------------------------------------------- the chandelier
    @Override protected int rest() { return Chandelier.REST; }

    @Override protected boolean inTheMood() { return super.inTheMood() && chandelier == null && level().getGameTime() >= rested; }

    private boolean free() { return isAlive() && chandelier == null && !isBaby() && !acts().busy() && !errand().busy() && !isLeashed() && !isInLove() && getLastHurtByMob() == null; }

    @Override
    public boolean perform(ServerLevel level) {
        if (!free()) return false;
        List<ChandelierJelly> all = new ArrayList<>(level.getEntitiesOfClass(ChandelierJelly.class, getBoundingBox().inflate(MEET, 8, MEET), o -> o != this && o.free() && hasLineOfSight(o)));       // not those of the next cave
        if (all.size() < LEAST - 1) return false;
        all.sort(Comparator.comparingDouble(this::distanceToSqr));
        all = new ArrayList<>(all.subList(0, Math.min(MOST - 1, all.size())));
        all.addFirst(this);
        Vec3 middle = Vec3.ZERO;
        for (ChandelierJelly one : all) middle = middle.add(one.position().scale(1.0 / all.size()));
        double low = Drift.floor(level, middle.x, middle.y, middle.z, 0, 8);
        if (Double.isNaN(low)) return false;
        int tried = 0, looked = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(BlockPos.containing(middle.x, low + 0.1, middle.z), 7, 2, 7)) {
            if (++looked > 700) return false;
            if (!Chandelier.fits(level, this, p)) continue;
            if (new Chandelier(all, Vec3.atBottomCenterOf(p)).gather()) return true;
            if (++tried == 3) return false;                                                                        // looking for ways is work
        }
        return false;
    }

    @Override
    protected void letItBe() {
        if (chandelier != null) chandelier.without(this);
    }

    /** Somebody has built something where they hang, or dug the ground away under them. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (chandelier == null || chandelier.fits(level, this)); }

    /** It is over for this one, whatever the reason. */
    void leave(boolean finished) {
        chandelier = null;
        lit(false);
        place(ALONE);
        if (finished) rested = level().getGameTime() + Chandelier.REST;
        if (errand().busy()) {
            errand().forget();
            getNavigation().stop();
        }
        if (acts().busy()) acts().stop();
    }

    /** Whatever it has just done, it goes on hanging there; and when it has folded up it waits until all have. */
    @Override
    public void onActEnd(ServerLevel level, Act act) { if (chandelier != null) acts().start(act == FOLD || act == WAIT ? WAIT : HANG); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && chandelier != null) chandelier.end(false);
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (chandelier != null) chandelier.tick(level, this);
    }

    /** Also when it is only unloaded: remove is not called for that. */
    @Override
    public void onRemoval(RemovalReason reason) {
        if (!level().isClientSide() && chandelier != null) chandelier.end(false);
        super.onRemoval(reason);
    }
}

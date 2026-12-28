package dev.frostbound.wild;

import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A fairy-tale animal. It lives as the animals of the game do: it eats, has young, runs from pain and can be hunted. And now and then, when somebody is there to see it, it does the one thing it is known for:
 * {@link #perform}. {@link #urge} says how often it feels like it, and {@link SceneMemory} whether those who would see it have not seen it too often. It goes away again when nobody is near, unless somebody has fed it.
 *
 * <p>{@link #repertoire} and {@link #registerGoals} are called while the object is still being made: before the fields of the class that extends this one have their values. Constants are fine.
 */
public abstract class WildAnimal extends Animal implements Performer {
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.INT);
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    /** How near somebody has to be for it to be worth the trouble. */
    protected static final double AUDIENCE = 24;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Acts acts = new Acts(this, ACT, repertoire());
    /** Made while the object is: it must not get a value here. */
    private Errand errand;
    private int restLeft = 100;
    /** It has set out for its scene by itself, and nobody has seen anything of it yet: for so many ticks more. */
    private int coming;
    private boolean startled;

    protected WildAnimal(EntityType<? extends WildAnimal> type, Level level) { super(type, level); }

    /** Every act it knows, always in the same order. */
    protected abstract Act[] repertoire();

    /** One in how many seconds with somebody near it feels like it. */
    protected int urge() { return 150; }

    /** Has somebody asked it for this, by what they gave it? Then it does not matter how often they have seen it. */
    protected boolean asked() { return false; }

    /** For how long it has had enough of it, in ticks. */
    protected int rest() { return 2400; }

    @Override public final Acts acts() { return acts; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACT, 0);
    }

    /** 0 swim, 1 panic, 2 walk to the scene and stand still for it, 3 young, 4 food, 5 parents, 8 stroll, 9 and 10 look about: 6 and 7 are free for what this one does besides. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new StandStill(this));
        goalSelector.addGoal(2, errand = new Errand(this));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.15, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /**
     * Walks to where its scene is to be played, and starts it there and only there. False if there is no way: then {@link #perform} returns false too. If it does not get there within ten seconds it lets it be.
     */
    protected boolean goThen(Vec3 spot, @Nullable Vec3 facing, Runnable there) { return errand.begin(spot, facing, 0.7, 1.1, 200, there, this::letItBe); }

    public final Errand errand() { return errand; }

    /** It did not get there, or somebody has frightened it, or something its scene takes is gone. Whatever it has in its paws by now it has to do something with. */
    protected void letItBe() {}

    /** The ground at least: whoever falls has other things to think of. Those who are up in the air on purpose say so by falling slowly or not at all. What else its scenes take is for each one to add. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return isNoGravity() || fallDistance < 1.5; }

    @Override public void brokenOff(ServerLevel level, Act act) { letItBe(); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) acts.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (startled) {
            startled = false;
            if (errand.busy()) errand.stop();
        }
        acts.tick();
        if (coming > 0) {
            coming = acts.busy() ? 0 : coming - 1;
            if (acts.busy()) SceneMemory.seen(this, AUDIENCE);
        }
        if (restLeft > 0) restLeft--;
        else if (tickCount % 20 == 0 && random.nextInt(urge()) == 0 && inTheMood() && (asked() || SceneMemory.due(this, AUDIENCE))) restLeft = ofItself(level) ? rest() : 200;
    }

    /** Nobody has told it to. */
    final boolean ofItself(ServerLevel level) {
        if (!perform(level)) return false;
        coming = SceneMemory.ON_THE_WAY;
        SceneMemory.expected(this, AUDIENCE);
        return true;
    }

    /** Has it time for it, and is anybody looking? */
    protected boolean inTheMood() {
        return !acts.busy() && !errand.busy() && !isBaby() && !isInLove() && getLastHurtByMob() == null && !isLeashed() && level().hasNearbyAlivePlayer(getX(), getY(), getZ(), AUDIENCE);
    }

    /** Pain ends every act and every way to one, whoever or whatever it comes from. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && acts.busy()) acts.stop();
        startled |= hurt;
        return hurt;
    }

    /** Whoever has been fed stays. */
    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        super.usePlayerItem(player, hand, stack);
        setPersistenceRequired();
    }

    @Override public boolean removeWhenFarAway(double distanceSquared) { return !isPersistenceRequired() && !hasCustomName(); }

    @Override public boolean canFreeze() { return false; }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ((EntityType<? extends AgeableMob>) getType()).create(level, EntitySpawnReason.BREEDING);
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return acts.busy() ? null : Wild.voice(this, "ambient"); }
    @Override protected @Nullable SoundEvent getHurtSound(DamageSource source) { return Wild.voice(this, "hurt"); }
    @Override protected @Nullable SoundEvent getDeathSound() { return Wild.voice(this, "death"); }

    /** What it does when it does nothing in particular. */
    protected RawAnimation loop() { return IDLE; }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { acts.controller(controllers, this::loop); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
